/*
 * The audit event of contract section 4, as one line of JSON. Why: it is built from a fixed list
 * of fields, each under its own rule, so nothing else of the application can reach it. The line is
 * the whole message and the log4j2 thread context is not touched. What can go wrong: when section 4
 * says there is no audit event, Refused names the parameter and holds no value.
 */
package com.tenavu.audit;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.tenavu.audit.internal.mask.AttributeMasking;
import com.tenavu.audit.internal.mask.TextMasker;

/** Builds the event. */
final class AuditEvent {

  static final String LOGGER = "tenavu.audit";

  private static final String CLIENT_ID = "tenavu.audit.client.id";
  private static final String ACTION = "tenavu.audit.action";
  private static final String RESOURCE_TYPE = "tenavu.audit.resource.type";
  private static final String RESOURCE_ID = "tenavu.audit.resource.id";
  private static final String BUSINESS_KEY = "tenavu.business.key";
  private static final String BODY = "body";
  private static final String USER_ID = "user.id";
  private static final Set<String> OUTCOMES = Set.of("success", "failure", "denied");
  /** Contract section 1, "Size". */
  private static final int MAX_BYTES = 7168;
  private static final int MAX_BODY_CODE_POINTS = 500;
  private static final DateTimeFormatter TIME =
      DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC);

  /** What the application gave; every member may be null. */
  record Input(String action, String resourceType, String outcome, Object resourceId, Object businessKey,
      String clientId, String userId, String message) {
  }

  /** There is no audit event; the message names why and holds no value. */
  static final class Refused extends Exception {

    private static final long serialVersionUID = 1L;

    private Refused(String message) {
      super(message, null, false, false);
    }
  }

  private AuditEvent() {
  }

  static String line(Settings settings, boolean releaseUserId, String correlationId, Input input, Instant now)
      throws Refused {
    String action = name(ACTION, "action", input.action());
    String resourceType = name(RESOURCE_TYPE, "resourceType", input.resourceType());
    if (input.outcome() == null || !OUTCOMES.contains(input.outcome())) {
      throw new Refused("outcome is not success, failure or denied");
    }
    List<String> masked = new ArrayList<>();
    String message = input.message() == null || Values.trim(input.message()).isEmpty() ? null : input.message();
    String body = cut(message == null ? action + " " + resourceType : mask(BODY, message, masked));

    Map<String, Object> event = new LinkedHashMap<>();
    event.put("timestamp", TIME.format(now));
    event.put("severity_text", "INFO");
    event.put("severity_number", 9);
    event.put(BODY, body);
    event.put("otel.event.name", "tenavu.audit");
    event.put("service.name", settings.serviceName());
    put(event, "service.version", settings.serviceVersion());
    event.put("deployment.environment.name", settings.environment());
    event.put("tenavu.contract.version", "1.0");
    event.put("tenavu.correlation_id", correlationId);
    put(event, "tenavu.api.layer", settings.apiLayer());
    put(event, BUSINESS_KEY, identifier(BUSINESS_KEY, input.businessKey(), masked));
    event.put(CLIENT_ID, input.clientId() == null || input.clientId().isEmpty()
        ? "anonymous" : mask(CLIENT_ID, input.clientId(), masked));
    event.put(ACTION, action);
    event.put(RESOURCE_TYPE, resourceType);
    put(event, RESOURCE_ID, identifier(RESOURCE_ID, input.resourceId(), masked));
    event.put("tenavu.outcome", input.outcome());
    if (input.userId() != null && !input.userId().isEmpty()) {
      // A released value passes the floor detectors only: an e-mail used as a user id stays.
      String user = releaseUserId ? TextMasker.floor(input.userId()) : TextMasker.REDACTED;
      event.put(USER_ID, user);
      if (!releaseUserId || !user.equals(input.userId())) {
        masked.add(USER_ID);
      }
    }
    if (!masked.isEmpty()) {
      event.put("tenavu.masked_fields", masked);
    }
    String line = Json.write(event);
    // Nothing of an audit event is dropped for size: it is written as it is, and says so.
    if (line.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
      event.put("tenavu.truncated", true);
      line = Json.write(event);
    }
    return line;
  }

  private static String name(String field, String parameter, String value) throws Refused {
    String name = value == null ? "" : Values.name(value);
    if (name.isEmpty()) {
      throw new Refused(parameter + " is null or has no letter or digit");
    }
    // Both: masking sees what was passed, and normalising must not build what a detector matches.
    if (changes(field, value) || changes(field, name)) {
      throw new Refused(parameter + " holds data that masking would change");
    }
    return name;
  }

  /** A record's identifier is written whole or left out, never masked in part. */
  private static String identifier(String field, Object value, List<String> masked) {
    String identifier = Values.identifier(value);
    if (identifier != null && changes(field, identifier)) {
      masked.add(field);
      return null;
    }
    return identifier;
  }

  private static boolean changes(String field, String value) {
    return !AttributeMasking.mask(Map.of(field, value)).paths().isEmpty();
  }

  private static String mask(String field, String value, List<String> masked) {
    AttributeMasking.Masked result = AttributeMasking.mask(Map.of(field, value));
    masked.addAll(result.paths());
    return (String) result.attributes().get(field);
  }

  /** Cut as exception.message is: the first 500 code points and "...". */
  private static String cut(String text) {
    return text.codePointCount(0, text.length()) <= MAX_BODY_CODE_POINTS ? text
        : text.substring(0, text.offsetByCodePoints(0, MAX_BODY_CODE_POINTS)) + "...";
  }

  private static void put(Map<String, Object> event, String key, Object value) {
    if (value != null) {
      event.put(key, value);
    }
  }
}
