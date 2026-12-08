/*
 * The contract's rules for single values: an identifier (section 1, business key, "Value") and a
 * name (section 1, process stage), and reading what an expression gave. Why: plain Java, tested
 * against the contract's vectors. What can go wrong: nothing is thrown; a value the rules refuse
 * gives null, and an identifier is never cut.
 */
package com.tenavu.audit;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.util.JsonRecyclerPools;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.mule.runtime.api.metadata.TypedValue;
import org.mule.runtime.api.streaming.bytes.CursorStream;
import org.mule.runtime.api.streaming.bytes.CursorStreamProvider;

/** Values as an audit event holds them. */
final class Values {

  static final int MAX_CODE_POINTS = 128;
  /** Far more than 128 code points take, escapes and white space included. */
  private static final int MAX_BYTES = 8 * 1024;
  /** What an expression gave that is no scalar: the value rule leaves it out. */
  private static final Object UNUSABLE = new Object();
  // No buffer recycling: Jackson's default would hold the application's classes.
  private static final JsonFactory JSON =
      JsonFactory.builder().recyclerPool(JsonRecyclerPools.nonRecyclingPool()).build();

  private Values() {
  }

  /** A string, boolean or whole number, trimmed, of 1 to 128 code points; null for anything else. */
  static String identifier(Object value) {
    String text = null;
    if (value instanceof CharSequence || value instanceof Boolean) {
      text = value.toString();
    } else if (value instanceof Number number) {
      text = whole(number);
    }
    if (text == null) {
      return null;
    }
    String trimmed = trim(text);
    return trimmed.isEmpty() || trimmed.codePointCount(0, trimmed.length()) > MAX_CODE_POINTS ? null : trimmed;
  }

  /** Without U+0009, U+000A, U+000C, U+000D and U+0020, and no other, at both ends. */
  static String trim(String text) {
    int from = 0;
    int to = text.length();
    while (from < to && isSpace(text.charAt(from))) {
      from++;
    }
    while (to > from && isSpace(text.charAt(to - 1))) {
      to--;
    }
    return text.substring(from, to);
  }

  private static boolean isSpace(char c) {
    return c == ' ' || c == '\t' || c == '\n' || c == '\f' || c == '\r';
  }

  private static String whole(Number value) {
    BigDecimal number;
    try {
      number = value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
    } catch (NumberFormatException e) {
      return null;
    }
    if (number.signum() == 0) {
      return "0";
    }
    number = number.stripTrailingZeros();
    // The digits are counted before they are written: 1e999999999 is never expanded.
    if (number.scale() > 0 || (long) number.precision() - number.scale() > MAX_CODE_POINTS) {
      return null;
    }
    return number.toPlainString();
  }

  /** Lowercase ASCII words joined by one {@code _}; empty when there is no ASCII letter or digit. */
  static String name(String value) {
    StringBuilder out = new StringBuilder(value.length());
    boolean gap = false;
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c >= 'A' && c <= 'Z') {
        c = (char) (c - 'A' + 'a');
      }
      if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9') {
        if (gap && out.length() > 0) {
          out.append('_');
        }
        out.append(c);
        gap = false;
      } else {
        gap = true;
      }
    }
    return out.toString();
  }

  /**
   * The scalar an expression gave, by its media type (a value the runtime types as JSON arrives as
   * JSON text): null when it gave nothing, something no identifier rule accepts when it gave no
   * scalar or one that cannot be read without consuming it.
   */
  static Object scalar(TypedValue<Object> typed) {
    if (typed == null || typed.getValue() == null) {
      return null;
    }
    try {
      Object value = typed.getValue();
      String type = typed.getDataType().getMediaType().getSubType().toLowerCase(Locale.ROOT);
      if (type.equals("json") || type.endsWith("+json")) {
        return parse(text(value, typed));
      }
      if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean) {
        return value;
      }
      return type.equals("plain") ? text(value, typed) : UNUSABLE;
    } catch (IOException | RuntimeException | StackOverflowError e) {
      return UNUSABLE;
    }
  }

  private static String text(Object value, TypedValue<Object> typed) throws IOException {
    if (value instanceof CharSequence chars) {
      return chars.toString();
    }
    Charset charset = typed.getDataType().getMediaType().getCharset().orElse(StandardCharsets.UTF_8);
    if (value instanceof byte[] bytes) {
      return new String(limited(bytes), charset);
    }
    if (value instanceof CursorStreamProvider provider) {
      // A cursor of our own: whoever reads the value next gets another one, from the start.
      try (CursorStream cursor = provider.openCursor()) {
        return new String(limited(cursor.readNBytes(MAX_BYTES + 1)), charset);
      }
    }
    if (value instanceof CursorStream cursor) {
      long position = cursor.getPosition();
      try {
        return new String(limited(cursor.readNBytes(MAX_BYTES + 1)), charset);
      } finally {
        cursor.seek(position);
      }
    }
    // Any other stream would be consumed, and the next step would find it empty.
    throw new IOException(value instanceof InputStream ? "not repeatable" : "not text");
  }

  private static byte[] limited(byte[] bytes) throws IOException {
    if (bytes.length > MAX_BYTES) {
      throw new IOException("too large to be an identifier");
    }
    return bytes;
  }

  private static Object parse(String text) throws IOException {
    try (JsonParser parser = JSON.createParser(text)) {
      JsonToken token = parser.nextToken();
      if (token == null) {
        return null;
      }
      Object value = switch (token) {
        case VALUE_STRING -> parser.getText();
        case VALUE_NUMBER_INT, VALUE_NUMBER_FLOAT -> parser.getDecimalValue();
        case VALUE_TRUE -> Boolean.TRUE;
        case VALUE_FALSE -> Boolean.FALSE;
        case VALUE_NULL -> null;
        default -> UNUSABLE;
      };
      return value != UNUSABLE && parser.nextToken() != null ? UNUSABLE : value;
    }
  }
}
