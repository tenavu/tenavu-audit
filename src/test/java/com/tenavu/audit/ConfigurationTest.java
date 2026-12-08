/*
 * What stops a deployment: the properties, and what the extension declares so that the runtime
 * refuses an element without outcome or without a configuration. The model is generated from
 * these annotations; tenavu/tenavu-tests shows the refusals with whole applications.
 */
package com.tenavu.audit;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.util.Arrays;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ConfigurationTest {

  private static void refused(Map<String, String> properties, String named) {
    IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
        () -> Settings.of(name -> Optional.ofNullable(properties.get(name))));
    assertTrue(e.getMessage().startsWith(named), e.getMessage());
    assertFalse(e.getMessage().contains("backend"), e.getMessage());
  }

  @Test
  @DisplayName("No environment name")
  void noEnvironmentName() {
    refused(Map.of(), Settings.ENVIRONMENT);
    refused(Map.of(Settings.ENVIRONMENT, ""), Settings.ENVIRONMENT);
  }

  @Test
  @DisplayName("Unknown API layer")
  void unknownApiLayer() {
    refused(Map.of(Settings.ENVIRONMENT, "test", Settings.LAYER, "backend"), Settings.LAYER);
  }

  @Test
  @DisplayName("Missing outcome in the XML")
  void outcomeIsRequired() {
    Method audit = Arrays.stream(AuditOperations.class.getMethods())
        .filter(m -> m.getName().equals("audit")).findFirst().orElseThrow();
    for (String required : new String[] {"action", "resourceType", "outcome"}) {
      Parameter parameter = Arrays.stream(audit.getParameters())
          .filter(p -> p.getName().equals(required)).findFirst().orElseThrow();
      assertFalse(parameter.isAnnotationPresent(
          org.mule.runtime.extension.api.annotation.param.Optional.class), required);
    }
  }

  @Test
  @DisplayName("No configuration")
  void noImplicitConfiguration() {
    assertTrue(TenavuAuditConfig.class
        .isAnnotationPresent(org.mule.runtime.extension.api.annotation.NoImplicit.class));
  }
}
