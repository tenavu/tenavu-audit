## Context

The sibling `tenavu-errors` already writes one contract event from a Java SDK extension, with the
floor and neutral detectors and the contract's files copied at a pinned commit. This connector
follows the same layout. No code is shared between connectors (ADR-001).

## Decisions

- **Public names**, as the sibling's: artifact `com.tenavu:tenavu-audit-connector`, extension
  `Tenavu Audit`, namespace `http://tenavu.com/schema/mule/tenavu-audit`, Java package
  `com.tenavu.audit`.
- **One void operation, `audit`.** In the Mule SDK an operation that returns a value replaces the
  payload when it has no `target`. An audit step in the middle of a flow must not do that, and a
  void operation has no `target`. A returning operation can be added later without breaking anyone.
- **`clientId` is a parameter with the default `#[attributes.headers.client_id]`.** It is visible
  in the model and replaceable. Rejected: remembering the header from the start of the request,
  which needs a source listener and memory per execution. **Limit:** after a step that replaces
  `attributes`, the default reads the new ones. After an HTTP request without `target` that is the
  response, so the event says `anonymous`, or the response's `client_id` header if the backend echoes
  it: a wrong actor. The README says to keep the value in a variable or give those steps a `target`.
- **`outcome` has no default.** A forgotten parameter must not record a success.
- **The configuration is explicit** (`@NoImplicit`): an implicit one would be created at the first
  execution, and its checks would then fail a flow instead of the deployment.
- **Required parameters reach the operation unresolved** (`ParameterResolver`), so that a null
  value is the connector's to handle and the XML still demands the attribute.
- **Never failing the flow** covers what the connector does. An application expression that itself
  fails, fails as in any Mule step.
- **`userId`** is written whole only with `releaseUserId`; the floor detectors still run.

## Measured (task 1.1, Mule CE 4.9.0, MUnit 3.6.3, 2026-12-08)

- A required `ParameterResolver<String>` given `#[null]`, a missing variable or a missing attribute
  reaches the operation: `resolve()` returns null and nothing is thrown.
- In a scheduler flow `attributes` is null: the `clientId` default is null and nothing fails.
- A value selected from a JSON payload arrives plain in a `String` parameter, and as a repeatable
  JSON stream in a `TypedValue<Object>` one (`resourceId`, `businessKey`), which is parsed.

The decisions above hold.

## Risks

- log4j2 may drop or delay lines and the connector cannot see it. The README says so: a company
  that needs a durable trail routes `tenavu.audit` to an appender that gives it.
