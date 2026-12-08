/*
 * The contract's vectors this connector runs, from the pinned commit: floor, attribute masking, the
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
import java.util.Set;
import java.util.stream.Stream;

import com.tenavu.audit.internal.mask.AttributeMasking;
import com.tenavu.audit.internal.mask.TextMasker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class ContractVectorsTest {

  /** Cases that need more than the floor detectors over one string, and why. */
  private static final Set<String> NOT_OF_THE_MESSAGE = Set.of(
      // Floor names of fields.
      "floor-secret-names-removed", "floor-allow-does-not-exempt-floor", "floor-cvv-removed",
      "floor-names-complete", "floor-cannot-be-lowered", "floor-company-cannot-be-lowered",
      "floor-name-folding-ascii",
      // A number, a key.
      "floor-pan-json-number", "floor-pan-as-key",
      // A policy's action; neutral detectors (IBAN and phone).
      "floor-pci-class-redact-limits-detector", "floor-touching-spans-stay-apart");

  @TestFactory
  @DisplayName("Floor vectors over one string, as a released user id gets them")
  Stream<DynamicTest> floorVectors() {
    List<DynamicTest> tests = new ArrayList<>();
    for (JsonNode vector : Contract.cases("masking/floor.json")) {
      String id = vector.get("id").asText();
      if (NOT_OF_THE_MESSAGE.contains(id)) {
        continue;
      }
      String where = vector.get("input").has("content") ? "content" : "attributes";
      vector.get("input").get(where).fields().forEachRemaining(field -> {
        String input = field.getValue().asText();
        String expected = vector.get("expected").get(where).get(field.getKey()).asText();
        tests.add(DynamicTest.dynamicTest(id + " " + field.getKey(),
            () -> assertEquals(expected, TextMasker.floor(input))));
      });
    }
    assertEquals(44, tests.size(), "the cases this test runs");
    return tests.stream();
  }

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
