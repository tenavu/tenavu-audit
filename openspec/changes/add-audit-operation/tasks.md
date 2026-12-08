## 1. Measure first

- [ ] 1.1 On Mule CE 4.9.0, measure what a required parameter that evaluates to null does, and the
  `clientId` default with a scheduler source. Verified by a throwaway MUnit run, its result written
  in `design.md`.

## 2. Project

- [ ] 2.1 Maven project, `contract-files.sh` pinned to the merge of tenavu-contract#27, CI from
  `tenavu/.github`, README, `docs/limits.md`. Verified by `mvn clean verify`.

## 3. Event (`AuditEventTest`, unit)

- [ ] 3.1 Build, normalise and validate: "Normalised names", "Oversized message", "Logger off",
  "Unknown outcome", "Empty action" (`---`).
- [ ] 3.2 Masking, key and user: "Key that looks like a card number", "Secret in the message",
  "E-mail as resource id", "Default", "Released e-mail", "Released token"; the attribute vectors in
  `FloorVectorsTest` (unit).

## 4. Operation (`src/test/munit/audit-test-suite.xml`, MUnit)

- [ ] 4.1 "Refused request", "In the middle of a flow", "Empty action" (null), "From the request",
  "Passed by the application", "No HTTP source", "Header only", "Alone", "Concurrent executions".
- [ ] 4.2 "Missing outcome in the XML" and "No environment name" in `DeploymentFailureTest`
  (integration).
