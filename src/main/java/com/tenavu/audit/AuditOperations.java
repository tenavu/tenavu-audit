/*
 * The one operation, tenavu-audit:audit. Why: it returns nothing, so that it can sit in the middle
 * of a flow without replacing the payload. The required parameters arrive unresolved, so that a
 * null value is a warning here while the XML still demands the attribute.
 */
package com.tenavu.audit;

import org.mule.runtime.api.component.location.ComponentLocation;
import org.mule.runtime.api.metadata.TypedValue;
import org.mule.runtime.extension.api.annotation.dsl.xml.ParameterDsl;
import org.mule.runtime.extension.api.annotation.param.Config;
import org.mule.runtime.extension.api.annotation.param.Optional;
import org.mule.runtime.extension.api.annotation.param.display.Example;
import org.mule.runtime.extension.api.annotation.param.display.Summary;
import org.mule.runtime.extension.api.runtime.parameter.CorrelationInfo;
import org.mule.runtime.extension.api.runtime.parameter.ParameterResolver;
import org.slf4j.LoggerFactory;

/** The operations of the extension. */
public class AuditOperations {

  private final AuditWriter writer = new AuditWriter(LoggerFactory.getLogger(AuditEvent.LOGGER),
      LoggerFactory.getLogger(AuditWriter.WARNINGS));

  /**
   * Writes one audit event (contract section 4) to the logger tenavu.audit: who did what to which
   * record, with what outcome. It changes nothing in the Mule event and never fails the flow: when
   * no event can be written, it writes one warning.
   *
   * @param config the configuration
   * @param action what was done
   * @param resourceType the kind of record it was done to
   * @param outcome success, failure or denied
   * @param resourceId the record's identifier
   * @param businessKey the record the execution is about
   * @param clientId the client application that did it; anonymous when there is none
   * @param userId the end user, written as [REDACTED] unless the configuration releases it
   * @param message the event's body; the action and the resource type when not given
   */
  public void audit(@Config TenavuAuditConfig config, CorrelationInfo correlation, ComponentLocation location,
      @Example("update") @Summary("What was done, written in lowercase snake_case.") ParameterResolver<String> action,
      @Example("order") @Summary("The kind of record, written in lowercase snake_case.") ParameterResolver<String> resourceType,
      @Example("success") @Summary("success, failure or denied.") ParameterResolver<String> outcome,
      // No references: a literal is the value, not the name of an element.
      @Optional @ParameterDsl(allowReferences = false) @Example("#[payload.orderId]")
      @Summary("The record's identifier.") TypedValue<Object> resourceId,
      @Optional @ParameterDsl(allowReferences = false) @Example("#[payload.orderId]")
      @Summary("The record the execution is about.") TypedValue<Object> businessKey,
      @Optional(defaultValue = "#[attributes.headers.client_id]")
      @Summary("The client application. The default is the request header client_id.") String clientId,
      @Optional @Summary("The end user, written as [REDACTED] unless the configuration releases it.") String userId,
      @Optional @Example("Order cancelled") @Summary("The event's body.") String message) {
    // Resolved outside the writer: an expression of the application that fails, fails the step.
    String done = action.resolve();
    String type = resourceType.resolve();
    String result = outcome.resolve();
    writer.write(config.settings(), config.releaseUserId(), correlation.getCorrelationId(),
        () -> new AuditEvent.Input(done, type, result,
            Values.scalar(resourceId), Values.scalar(businessKey), clientId, userId, message),
        location.getLocation());
  }
}
