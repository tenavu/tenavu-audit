/*
 * One flat event as JSON over jackson-core. Why: no data binding is bundled. An event holds only
 * strings, numbers, booleans and lists of strings.
 */
package com.tenavu.audit;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.util.JsonRecyclerPools;

import java.io.IOException;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/** Writes the line. */
final class Json {

  private static final JsonFactory FACTORY =
      JsonFactory.builder().recyclerPool(JsonRecyclerPools.nonRecyclingPool()).build();

  private Json() {
  }

  static String write(Map<String, Object> event) {
    StringWriter out = new StringWriter();
    try (JsonGenerator generator = FACTORY.createGenerator(out)) {
      generator.writeStartObject();
      for (Map.Entry<String, Object> entry : event.entrySet()) {
        generator.writeFieldName(entry.getKey());
        Object value = entry.getValue();
        if (value instanceof List<?> list) {
          generator.writeStartArray();
          for (Object element : list) {
            generator.writeString(String.valueOf(element));
          }
          generator.writeEndArray();
        } else if (value instanceof Integer number) {
          generator.writeNumber(number);
        } else if (value instanceof Boolean bool) {
          generator.writeBoolean(bool);
        } else {
          generator.writeString(String.valueOf(value));
        }
      }
      generator.writeEndObject();
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
    return out.toString();
  }
}
