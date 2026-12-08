/*
 * The application's identity and API layer (contract section 1). Why: plain Java, so a wrong
 * value is tested without a runtime. What can go wrong: a wrong value throws
 * IllegalArgumentException naming the property, never repeating the value.
 */
package com.tenavu.audit;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** The parsed properties; version and layer null when not set. */
record Settings(String serviceName, String serviceVersion, String environment, String apiLayer) {

  static final String ENVIRONMENT = "tenavu.environment.name";
  static final String VERSION = "tenavu.service.version";
  static final String LAYER = "tenavu.api.layer";

  private static final Set<String> LAYERS = Set.of("experience", "process", "system");

  static Settings of(Function<String, Optional<String>> property) {
    String environment = property.apply(ENVIRONMENT).orElse("");
    if (environment.isEmpty()) {
      throw new IllegalArgumentException(ENVIRONMENT + " is not set");
    }
    String layer = property.apply(LAYER).orElse("");
    if (!layer.isEmpty() && !LAYERS.contains(layer)) {
      throw new IllegalArgumentException(LAYER + " must be experience, process or system");
    }
    String version = property.apply(VERSION).orElse("");
    return new Settings(property.apply("app.name").filter(name -> !name.isEmpty()).orElse("mule-application"),
        version.isEmpty() ? null : version, environment, layer.isEmpty() ? null : layer);
  }
}
