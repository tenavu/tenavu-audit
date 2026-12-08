# Limits

## What the connector does not do

- No map of details, and no values before and after a change.
- No data policy file and no country pack: only the floor and the neutral detectors run.
- No guaranteed delivery, no destination other than log4j2, no signing or ordering of records.
- It returns nothing to the flow.
- It does not detect `denied` by itself, and keeps no business key or client id from an earlier step.
- It reads no client id or user from API Manager policies or tokens.
- No `trace_id` or `span_id`: no supported way to read them on Mule 4.9 was found.

## How it behaves at the edges

- Each execution writes one event: a retry writes another.
- The `clientId` default reads the current attributes (README, "Keep the client id").
- `resourceId` and `businessKey` read from a stream that is not repeatable are left out, not
  consumed.
- Nothing of an event is dropped for size: one over 7168 bytes (a very long client id or name) is
  written whole with `tenavu.truncated`, and a platform may cut that line.

## Not verified

- Only Mule CE 4.9.0, in MUnit. No later runtime, no enterprise runtime, no CloudHub.
- This repository's tests check what the extension declares, not a deployment. That Mule CE 4.9.0
  refuses an application with no `outcome`, with no configuration, with no `tenavu.environment.name`
  or with a `tenavu.api.layer` other than `experience`, `process` or `system` is tested in
  [tenavu-tests](https://github.com/tenavu/tenavu-tests/tree/main/src/it/tenavu-audit), run on
  demand. For the first two, that test skips the check `mule-maven-plugin` makes at build time,
  which refuses them first.
