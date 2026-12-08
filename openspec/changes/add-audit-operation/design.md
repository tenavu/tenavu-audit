## Context

The sibling `tenavu-errors` already writes one contract event from a Java SDK extension, with the
floor and neutral detectors and the contract's files copied at a pinned commit. This connector
follows the same layout. No code is shared between connectors (ADR-001).

## Decisions

- **One void operation, `audit`.** In the Mule SDK an operation that returns a value replaces the
  payload when it has no `target`. An audit step in the middle of a flow must not do that, and a
  void operation has no `target`. A returning operation can be added later without breaking anyone.
- **`clientId` is a parameter with the default `#[attributes.headers.client_id]`.** It is visible
  in the model and replaceable. Rejected: remembering the header from the start of the request,
  which needs a source listener and memory per execution. **Limit:** an earlier step that replaces
  `attributes` (an HTTP request without `target`) makes the default give `anonymous`; the README
  says to keep the value in a variable or give those steps a `target`.
- **`outcome` has no default.** A forgotten parameter must not record a success.
- **Never failing the flow** covers what the connector does. An application expression that itself
  fails, fails as in any Mule step.
- **`userId`** is written whole only with `releaseUserId`; the floor detectors still run.

## Risks

- A null result of a required parameter may be rejected by the runtime before the operation runs.
  Task 1.1 measures it first; if so, the three parameters are optional in the model and checked by
  the connector, and this design is updated before going on.
- log4j2 may drop or delay lines and the connector cannot see it. The README says so: a company
  that needs a durable trail routes `tenavu.audit` to an appender that gives it.

## Open Questions

- Whether a released `userId` skips the neutral detectors (an e-mail used as user id) must be said
  in section 4 of the contract. This design assumes it does.
