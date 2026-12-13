/*
 * The global element tenavu-audit:config. Why: the runtime initialises it at deployment, so a
 * wrong property stops the deployment rather than a flow. It is declared by the application
 * (no implicit one, which the first execution would create). What can go wrong: the deployment
 * fails with a message that names the property.
 */
package com.tenavu.audit;

import javax.inject.Inject;

import org.mule.runtime.api.component.ConfigurationProperties;
import org.mule.runtime.api.i18n.I18nMessageFactory;
import org.mule.runtime.api.lifecycle.Initialisable;
import org.mule.runtime.api.lifecycle.InitialisationException;
import org.mule.runtime.api.meta.ExpressionSupport;
import org.mule.runtime.extension.api.annotation.Configuration;
import org.mule.runtime.extension.api.annotation.Expression;
import org.mule.runtime.extension.api.annotation.NoImplicit;
import org.mule.runtime.extension.api.annotation.Operations;
import org.mule.runtime.extension.api.annotation.param.Optional;
import org.mule.runtime.extension.api.annotation.param.Parameter;
import org.mule.runtime.extension.api.annotation.param.display.Summary;
import org.slf4j.LoggerFactory;

/** What every audit event of the application shares. */
@Configuration(name = "config")
@NoImplicit
@Operations(AuditOperations.class)
public class TenavuAuditConfig implements Initialisable {

  @Inject
  ConfigurationProperties properties;

  /** Whether {@code userId} is written as given, in place of {@code [REDACTED]}. */
  @Parameter
  @Optional(defaultValue = "false")
  @Expression(ExpressionSupport.NOT_SUPPORTED)
  @Summary("Writes the user id instead of [REDACTED]. Secrets in it are still masked.")
  private boolean releaseUserId;

  private volatile Settings settings;

  @Override
  public void initialise() throws InitialisationException {
    try {
      settings = Settings.of(properties::resolveStringProperty);
    } catch (IllegalArgumentException e) {
      throw new InitialisationException(
          I18nMessageFactory.createStaticMessage("tenavu-audit: " + e.getMessage()), e, this);
    }
    prepare(settings);
  }

  /** Apart so that a test can see that the deployment does it. */
  void prepare(Settings loaded) {
    new AuditWriter(LoggerFactory.getLogger(AuditEvent.LOGGER), LoggerFactory.getLogger(AuditWriter.WARNINGS))
        .prepare(loaded);
  }

  Settings settings() {
    return settings;
  }

  boolean releaseUserId() {
    return releaseUserId;
  }
}
