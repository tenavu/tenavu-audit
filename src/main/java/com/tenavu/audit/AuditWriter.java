/*
 * Writes the event, or one warning, and never fails. Why: an audit step must not break the flow it
 * records, and the warning goes to a logger of its own so that turning tenavu.audit off hides no
 * mistake. What can go wrong: log4j2 may drop or delay a line, which cannot be seen here.
 */
package com.tenavu.audit;

import java.time.Instant;
import java.util.function.Supplier;

import org.slf4j.Logger;

/** One execution of the operation. */
final class AuditWriter {

  static final String WARNINGS = "com.tenavu.audit";

  private final Logger events;
  private final Logger warnings;

  AuditWriter(Logger events, Logger warnings) {
    this.events = events;
    this.warnings = warnings;
  }

  /**
   * @param input read here, so that a value that cannot be read costs a warning and not the flow
   * @param location where the operation is, for the warning
   */
  void write(Settings settings, boolean releaseUserId, String correlationId, Supplier<AuditEvent.Input> input,
      String location) {
    try {
      String line = AuditEvent.line(settings, releaseUserId, correlationId, input.get(), Instant.now());
      events.info("{}", line);
    } catch (AuditEvent.Refused e) {
      warn(location, e.getMessage());
    } catch (RuntimeException | StackOverflowError e) {
      // The class only: the message of a failure can quote the data.
      warn(location, "it could not be built or written (" + e.getClass().getName() + ")");
    }
  }

  private void warn(String location, String reason) {
    warnings.warn("tenavu-audit: no audit event written at {}: {}", location, reason);
  }
}
