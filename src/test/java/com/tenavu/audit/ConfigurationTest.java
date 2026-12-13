/*
 * What stops a deployment: the properties, and what the extension declares so that the runtime
 * refuses an element without outcome or without a configuration. The model is generated from
 * these annotations; tenavu/tenavu-tests shows the refusals with whole applications.
 */
package com.tenavu.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mule.runtime.api.component.ConfigurationProperties;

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

  @Test
  @DisplayName("A deployment prepares the first event and writes none")
  void deploymentPrepares() throws Exception {
    RecordingLogger events = new RecordingLogger(true);
    RecordingLogger warnings = new RecordingLogger(true);
    TenavuAuditConfig config = new TenavuAuditConfig() {
      @Override
      AuditWriter writer() {
        return new AuditWriter(events, warnings);
      }
    };
    config.properties = (ConfigurationProperties) Proxy.newProxyInstance(getClass().getClassLoader(),
        new Class<?>[] {ConfigurationProperties.class}, (proxy, method, arguments) ->
            Optional.ofNullable(Settings.ENVIRONMENT.equals(arguments[0]) ? "test" : null));
    config.initialise();
    assertEquals(List.of("tenavu-audit: the first event is prepared, built and not written"), warnings.messages);
    assertTrue(events.messages.isEmpty());
  }
}
