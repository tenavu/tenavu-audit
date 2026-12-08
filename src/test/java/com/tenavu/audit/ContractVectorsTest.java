/*
 * The contract's vectors this connector runs, from the pinned commit: attribute masking, the
 * normalising of names (process stage) and the value rule of identifiers (business key), the last
 * also for the resource id.
 */
package com.tenavu.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.tenavu.audit.internal.mask.AttributeMasking;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class ContractVectorsTest {

  private static Object plain(JsonNode node) {
    return Contract.JSON.convertValue(node, Object.class);
  }

  @TestFactory
  Stream<DynamicTest> attributeMasking() {
    return Contract.cases("masking/attributes.json").stream()
        .filter(c -> !c.has("policy") && c.get("input").has("attributes"))
        .map(c -> DynamicTest.dynamicTest(c.get("id").asText(), () -> {
          @SuppressWarnings("unchecked")
          Map<String, Object> input = (Map<String, Object>) plain(c.get("input").get("attributes"));
          AttributeMasking.Masked masked = AttributeMasking.mask(input);
          assertEquals(plain(c.get("expected").get("attributes")), masked.attributes());
          assertEquals(plain(c.get("expected").get("masked_fields")), masked.paths());
        }));
  }

  @TestFactory
  Stream<DynamicTest> names() {
    return rule("process_stage").map(c -> DynamicTest.dynamicTest(c.get("id").asText(), () -> {
      String expected = c.get("expected").get("process_stage").isNull() ? ""
          : c.get("expected").get("process_stage").asText();
      assertEquals(expected, Values.name(c.get("input").get("process_stage").asText()));
    }));
  }

  @TestFactory
  Stream<DynamicTest> identifiers() {
    return rule("business_key").map(c -> DynamicTest.dynamicTest(c.get("id").asText(), () -> {
      Object value = plain(c.get("input").get("business_key"));
      RecordingLogger events = new RecordingLogger(false);
      new AuditWriter(events, new RecordingLogger(false)).write(AuditEventTest.settings(Map.of()), false, "c-1",
          () -> new AuditEvent.Input("update", "order", "success", value, value, null, null, null), "x");
      JsonNode event = Contract.validEvent(events.messages.get(0));
      for (String field : List.of("tenavu.business.key", "tenavu.audit.resource.id")) {
        JsonNode expected = c.get("expected").get("business_key");
        if (expected.isNull()) {
          assertFalse(event.has(field), field);
        } else {
          assertEquals(expected.asText(), event.path(field).asText(), field);
        }
      }
    }));
  }

  /** The cases of one rule; none would be a renamed rule, not a pass. */
  private static Stream<JsonNode> rule(String rule) {
    List<JsonNode> cases = new ArrayList<>(Contract.cases("trace-points/fields.json"));
    cases.removeIf(c -> !c.get("rule").asText().equals(rule));
    assertFalse(cases.isEmpty(), rule);
    return cases.stream();
  }
}
