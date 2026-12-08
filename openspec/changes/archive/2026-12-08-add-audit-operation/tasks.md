## 1. Measure first

- [x] 1.1 On Mule CE 4.9.0, measure what a required parameter that evaluates to null does, and the
  `clientId` default with a scheduler source. Verified by a throwaway MUnit run, its result written
  in `design.md`.

## 2. Project

- [x] 2.1 Maven project, `contract-files.sh` pinned to the merge of tenavu-contract#27, CI from
  `tenavu/.github`. Verified by `mvn clean verify` and a green CI run.
- [x] 2.2 README (with the `clientId` limit), `docs/limits.md`, and the Build, Test and CI lines of
  `AGENTS.md`. Verified by `ReadmeSnippetsTest` (unit) and reading them against the spec.

## 3. Event (unit)

- [x] 3.1 `AuditEventTest`: "Normalised names", "Oversized message", "Logger off",
  "Unknown outcome", "Empty action" (`---`), "Audit logger off", "Outcome in capitals", "Sensitive name";
  the cut at 500 and 501 code points, with one outside the Basic Multilingual Plane at the edge.
- [x] 3.2 `AuditEventTest`: "Key that looks like a card number", "Secret in the message",
  "E-mail as resource id", "Resource id value", "Default", "Released e-mail", "Released token".
- [x] 3.3 `ContractVectorsTest`: the attribute masking vectors, and the process stage and business
  key cases of `vectors/trace-points/fields.json`, the latter for `resourceId` too.
- [x] 3.4 `ConfigurationTest`: "No environment name", "Unknown API layer"; and the extension model
  declares `outcome` required with no default ("Missing outcome in the XML") and no implicit
  configuration ("No configuration"). The runtime refusing both is a case for `tenavu-tests`.

## 4. Operation (`src/test/munit/audit-test-suite.xml`, MUnit)

- [x] 4.1 "Refused request", "In the middle of a flow" (also with `outcome` `ok`), "Empty action"
  (null), "From the request", "Passed by the application", "No HTTP source", "Header only",
  "Alone", "Concurrent executions".
