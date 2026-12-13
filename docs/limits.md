# Limits

## What the connector does not do

- No map of details, and no values before and after a change.
- No data policy file and no country pack: only the floor and the neutral detectors run.
- No guaranteed delivery, no destination other than log4j2, no signing or ordering of records.
- It returns nothing to the flow.
- It does not detect `denied` by itself, and keeps no business key or client id from an earlier step. The
  business key is only what you pass, never a header, also when tenavu-logger adopts the one it received.
- It reads no client id or user from API Manager policies or tokens.
- No `trace_id` or `span_id`: no supported way to read them on Mule 4.9 was found.

## How it behaves at the edges

- Each execution writes one event: a retry writes another.
- An expression of the application that fails, fails the step: only what the connector does with the
  values never fails the flow.
- The `clientId` default reads the current attributes
  ([Keep it at the start](https://tenavu.com/docs/audit/who-did-it/#keep-it-at-the-start)).
- `resourceId` and `businessKey` read from a stream that is not repeatable are left out, not
  consumed.
- Nothing of an event is dropped for size: one over 7168 bytes (a very long client id or name) is
  written whole with `tenavu.truncated`, and a platform may cut that line.
- The first request after a start takes longer than the next ones. At the deployment the connector builds one
  made-up event and does not write it, so that its classes are loaded by then. If this step fails, one
  warning is written and the application deploys. What it is worth together with `tenavu-logger`'s is in
  [its performance page](https://github.com/tenavu/tenavu-logger/blob/main/docs/performance.md#the-first-request-with-the-first-event-prepared-at-the-deployment);
  it was not measured alone.

## Where it ran

- In this repository's tests: Mule CE 4.9.0, in MUnit.
- By hand on CloudHub 2.0, Mule 4.9.17 and Java 17, on 13 December 2026:
  [tenavu-examples](https://github.com/tenavu/tenavu-examples), with a declined payment, and the
  three APIs of [tenavu-tests/layers](https://github.com/tenavu/tenavu-tests/tree/main/layers),
  where the process and system APIs wrote audit events with the outcomes `success`, `failure` and
  `denied`.
- By hand on CloudHub 2.0, Mule 4.13.2, the same day: an audit line sent by a Log4j appender reached
  another application.

## Not verified

- No Mule version other than 4.9.0, 4.9.17 and 4.13.2, and no enterprise runtime outside
  CloudHub 2.0.
- No commercial log tool, and not the volume of a real application.
- This repository's tests check what the extension declares, not a deployment. That Mule CE 4.9.0
  refuses an application with no `outcome`, with no configuration, with no `tenavu.environment.name`
  or with a `tenavu.api.layer` other than `experience`, `process` or `system` is tested in
  [tenavu-tests](https://github.com/tenavu/tenavu-tests/tree/main/src/it/tenavu-audit), run on
  demand. For the first two, that test skips the check `mule-maven-plugin` makes at build time,
  which refuses them first.
