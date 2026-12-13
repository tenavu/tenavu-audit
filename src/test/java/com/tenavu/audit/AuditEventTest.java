/*
 * The audit event and its warnings (specs/audit-event, and the failures of specs/audit-operation).
 * Every line written is checked against the contract's schema.
 */
package com.tenavu.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class AuditEventTest {

  private static final String JWT = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.c2ln";
  private static final String CARD = "4111111111111111";

  private final RecordingLogger events = new RecordingLogger(false);
  private final RecordingLogger warnings = new RecordingLogger(false);
  private boolean releaseUserId;

  /** The parameters of one execution; what a test does not set is not given. */
  private static final class Call {
    String action = "update";
    String resourceType = "order";
    String outcome = "success";
    Object resourceId;
    Object businessKey;
    String clientId;
    String userId;
    String message;
  }

  private void run(Call call) {
    new AuditWriter(events, warnings).write(settings(Map.of()), releaseUserId, "c-1",
        () -> new AuditEvent.Input(call.action, call.resourceType, call.outcome, call.resourceId,
            call.businessKey, call.clientId, call.userId, call.message),
        "main/processors/0");
  }

  private JsonNode event(Call call) {
    run(call);
    assertEquals(List.of(), warnings.messages);
    assertEquals(1, events.messages.size());
    return Contract.validEvent(events.messages.remove(0));
  }

  private String warning(Call call) {
    run(call);
    assertEquals(List.of(), events.messages);
    assertEquals(1, warnings.messages.size());
    assertEquals(org.slf4j.event.Level.WARN, warnings.levels.remove(0));
    return warnings.messages.remove(0);
  }

  static Settings settings(Map<String, String> more) {
    Map<String, String> properties = new java.util.HashMap<>(
        Map.of("app.name", "orders-papi", Settings.ENVIRONMENT, "test"));
    properties.putAll(more);
    return Settings.of(name -> Optional.ofNullable(properties.get(name)));
  }

  private static List<String> masked(JsonNode event) {
    List<String> paths = new ArrayList<>();
    event.path("tenavu.masked_fields").forEach(path -> paths.add(path.asText()));
    return paths;
  }

  @Test
  @DisplayName("Normalised names")
  void normalisedNames() {
    Call call = new Call();
    call.action = "UPDATE";
    call.resourceType = "Purchase Order";
    call.message = " \t ";
    JsonNode event = event(call);
    assertEquals("update", event.get("tenavu.audit.action").asText());
    assertEquals("purchase_order", event.get("tenavu.audit.resource.type").asText());
    assertEquals("success", event.get("tenavu.outcome").asText());
    assertEquals("update purchase_order", event.get("body").asText());
    assertEquals("INFO", event.get("severity_text").asText());
    assertEquals("tenavu.audit", event.get("otel.event.name").asText());
    assertEquals("orders-papi", event.get("service.name").asText());
    assertEquals("c-1", event.get("tenavu.correlation_id").asText());
    assertEquals("anonymous", event.get("tenavu.audit.client.id").asText());
    assertFalse(event.has("tenavu.flow.name"));
    assertFalse(event.has("user.id"));
    assertFalse(event.has("tenavu.masked_fields"));
  }

  @Test
  @DisplayName("Oversized message")
  void oversizedMessage() {
    Call call = new Call();
    call.message = "a".repeat(8000);
    JsonNode event = event(call);
    assertEquals("a".repeat(500) + "...", event.get("body").asText());
    assertFalse(event.has("tenavu.truncated"));
  }

  @Test
  @DisplayName("The body is cut after 500 code points, not UTF-16 units")
  void cut() {
    Call call = new Call();
    String astral = new String(Character.toChars(0x1F600));
    call.message = "a".repeat(499) + astral;
    assertEquals(call.message, event(call).get("body").asText());
    call.message = "a".repeat(499) + astral + "b";
    assertEquals("a".repeat(499) + astral + "...", event(call).get("body").asText());
  }

  @Test
  @DisplayName("Nothing is dropped for size: an event still over 7168 bytes says it was")
  void overTheLimit() {
    Call call = new Call();
    call.clientId = "c".repeat(8000);
    JsonNode event = event(call);
    assertTrue(event.get("tenavu.truncated").asBoolean());
    assertEquals(call.clientId, event.get("tenavu.audit.client.id").asText());
  }

  @Test
  @DisplayName("Logger off")
  void loggerOff() {
    events.info = false;
    run(new Call());
    assertEquals(List.of(), events.messages);
    assertEquals(List.of(), warnings.messages);
  }

  @Test
  @DisplayName("Audit logger off")
  void auditLoggerOff() {
    events.info = false;
    Call call = new Call();
    call.outcome = "ok";
    assertTrue(warning(call).contains("outcome"));
  }

  @Test
  @DisplayName("Unknown outcome")
  void unknownOutcome() {
    Call call = new Call();
    call.outcome = "ok";
    String warning = warning(call);
    assertTrue(warning.contains("outcome"), warning);
    assertFalse(warning.matches("(?s).*\\bok\\b.*"), warning);
  }

  @Test
  @DisplayName("Outcome in capitals")
  void outcomeInCapitals() {
    Call call = new Call();
    call.outcome = "SUCCESS";
    assertFalse(warning(call).contains("SUCCESS"));
  }

  @Test
  @DisplayName("Empty action")
  void emptyAction() {
    for (String action : new String[] {"---", null}) {
      Call call = new Call();
      call.action = action;
      assertTrue(warning(call).contains("action"));
    }
    Call call = new Call();
    call.resourceType = null;
    assertTrue(warning(call).contains("resourceType"));
    call = new Call();
    call.outcome = null;
    assertTrue(warning(call).contains("outcome"));
  }

  @Test
  @DisplayName("Sensitive name")
  void sensitiveName() {
    Call call = new Call();
    call.action = "maria@example.com";
    String warning = warning(call);
    assertTrue(warning.contains("action"), warning);
    assertFalse(warning.contains("maria") || warning.contains("redacted"), warning);
  }

  @Test
  @DisplayName("A failure to write costs one warning without the failure's message")
  void failingAppender() {
    events.failing = true;
    run(new Call());
    assertEquals(1, warnings.messages.size());
    assertFalse(warnings.messages.get(0).contains("synthetic"), warnings.messages.get(0));
  }

  @Test
  @DisplayName("Key that looks like a card number")
  void cardAsBusinessKey() {
    Call call = new Call();
    call.businessKey = CARD;
    JsonNode event = event(call);
    assertFalse(event.has("tenavu.business.key"));
    assertEquals(List.of("tenavu.business.key"), masked(event));
  }

  @Test
  @DisplayName("Secret in the message")
  void secretInMessage() {
    Call call = new Call();
    call.message = "sent Bearer abcdefgh12345678";
    JsonNode event = event(call);
    assertEquals("sent [REDACTED]", event.get("body").asText());
    assertEquals(List.of("body"), masked(event));
  }

  @Test
  @DisplayName("E-mail as resource id")
  void emailAsResourceId() {
    Call call = new Call();
    call.resourceId = "maria@example.com";
    JsonNode event = event(call);
    assertFalse(event.has("tenavu.audit.resource.id"));
    assertEquals(List.of("tenavu.audit.resource.id"), masked(event));
  }

  @Test
  @DisplayName("Resource id value")
  void resourceIdValue() {
    Call call = new Call();
    call.resourceId = new java.math.BigDecimal("1042.0");
    assertEquals("1042", event(call).get("tenavu.audit.resource.id").asText());
    call.resourceId = "x".repeat(129);
    JsonNode event = event(call);
    assertFalse(event.has("tenavu.audit.resource.id"));
    assertEquals(List.of(), masked(event));
  }

  @Test
  @DisplayName("Default")
  void userIdByDefault() {
    Call call = new Call();
    call.userId = "maria";
    JsonNode event = event(call);
    assertEquals("[REDACTED]", event.get("user.id").asText());
    assertEquals(List.of("user.id"), masked(event));
    call.userId = "";
    assertFalse(event(call).has("user.id"));
  }

  @Test
  @DisplayName("Released e-mail")
  void releasedEmail() {
    releaseUserId = true;
    Call call = new Call();
    call.userId = "maria@example.com";
    JsonNode event = event(call);
    assertEquals("maria@example.com", event.get("user.id").asText());
    assertEquals(List.of(), masked(event));
  }

  @Test
  @DisplayName("Released token")
  void releasedToken() {
    releaseUserId = true;
    Call call = new Call();
    call.userId = JWT;
    JsonNode event = event(call);
    assertEquals("[REDACTED]", event.get("user.id").asText());
    assertEquals(List.of("user.id"), masked(event));
  }

  @Test
  @DisplayName("Application identity and API layer")
  void identity() {
    new AuditWriter(events, warnings).write(
        settings(Map.of(Settings.VERSION, "1.4.0", Settings.LAYER, "system")), false, "c-1",
        () -> new AuditEvent.Input("update", "order", "denied", "A-1", "A-1", "abc123", null, null), "x");
    JsonNode event = Contract.validEvent(events.messages.get(0));
    assertEquals("1.4.0", event.get("service.version").asText());
    assertEquals("system", event.get("tenavu.api.layer").asText());
    assertEquals("denied", event.get("tenavu.outcome").asText());
    assertEquals("abc123", event.get("tenavu.audit.client.id").asText());
  }

  @Test
  @DisplayName("Preparing builds an event and writes none")
  void prepareWritesNothing() {
    String line = new AuditWriter(events, warnings).prepare(settings(Map.of()));
    assertTrue(line.contains("\"tenavu.audit.resource.id\":\"PREPARE-1\""), line);
    assertTrue(events.messages.isEmpty());
    assertTrue(warnings.messages.isEmpty());
  }

  @Test
  @DisplayName("A failure while preparing is a warning")
  void prepareNeverFails() {
    assertNull(new AuditWriter(events, warnings).prepare(null));
    assertTrue(events.messages.isEmpty());
    assertEquals(1, warnings.messages.size());
    warnings.failing = true;
    assertNull(new AuditWriter(events, warnings).prepare(null));
  }
}
