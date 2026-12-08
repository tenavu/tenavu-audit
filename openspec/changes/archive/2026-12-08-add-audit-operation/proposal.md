## Why

Section 4 of the tenavu contract defines the audit event, and no connector writes it. An application
needs one step that records who did what to which record, with what outcome, without
`tenavu-logger` or `tenavu-errors`.

## What Changes

- A Mule extension, prefix `tenavu-audit`, with one configuration and one operation,
  `tenavu-audit:audit`.
- Parameters: `action`, `resourceType`, `outcome`, and optionally `resourceId`, `businessKey`,
  `clientId` (default: the request header `client_id`), `userId`, `message`.
- Configuration: `releaseUserId`, off by default.
- One line of JSON to the log4j2 logger `tenavu.audit`, following section 4.
- The operation changes nothing in the Mule event and never fails the flow.

Out of scope for 1.0:

- A map of details (`content`), and values before and after a change.
- Data policy files and country packs: only the floor and the neutral detectors run.
- Guaranteed delivery, any destination other than log4j2, signing or ordering of records.
- Returning the event to the flow (`target`).
- Detecting `denied` by itself, and keeping a business key or client id from an earlier step.
- Reading a client id or user from API Manager policies or tokens.
- Publishing, and the three-layer example of the release gate.

## Capabilities

### New Capabilities
- `audit-operation`: the configuration, the operation and what it does to the flow.
- `audit-event`: the event written.

### Modified Capabilities

## Impact

New code in this repository. Depends on tenavu-contract#27 (section 4), whose merge commit is the
pin. No change to `tenavu-logger` or `tenavu-errors`.

## Implicit requirements

- Errors and invalid input: requirement (warning, no event, the flow goes on).
- Limits: requirement (contract size rule; nothing of an audit event is dropped).
- Repetition and idempotency: out of scope; each execution of the operation writes one event, a
  retry writes another.
- Concurrency: requirement (no state between executions).
- Security: requirement (masking, `userId`, warnings without values). The `client_id` header is
  the caller's claim unless something before the flow validated it.
- Logs and observability: requirement (logger and level).

## Documentation

`README.md` and `docs/limits.md` (new), `AGENTS.md`; vault: project tenavu (`_index.md`, ADR-008).
