# Where things are

One operation, `tenavu-audit:audit`, that writes one line and returns nothing. How to use it is on
[tenavu.com](https://tenavu.com/docs/audit/); what it must do is in [`openspec/specs/`](../openspec/specs)
and in section 4 of the
[contract](https://github.com/tenavu/tenavu-contract/blob/main/docs/contract.md#4-audit-event).

## From the step to the line

1. `AuditOperations` receives the parameters. An expression of the application that fails, fails the step.
2. `AuditWriter` asks for the line and writes it. Any failure from here on is one warning, never an error
   of the flow.
3. `AuditEvent` builds the line from a fixed list of fields, and refuses an event that the contract says
   must not exist.
4. The masking checks each value: a text is cleaned, and an identifier is written whole or left out.

## The classes

`src/main/java/com/tenavu/audit/`:

| File | What it does |
|---|---|
| `TenavuAuditExtension` | the public names of the extension |
| `TenavuAuditConfig` | the global element: `releaseUserId`, and the settings every line shares |
| `Settings` | reads and checks the `tenavu.*` properties |
| `AuditOperations` | the operation and its parameters |
| `AuditWriter` | writes the line to `tenavu.audit`, or a warning to `com.tenavu.audit`; at the deployment it builds one made-up line and does not write it |
| `AuditEvent` | the fields of the line, each under its own rule |
| `Values` | reads an identifier without consuming a stream of the application, and writes the names in snake_case |
| `Json` | writes the JSON |
| `internal/mask/` | finds secrets, cards and personal data in a text |

**The masking is a copy.** The detectors came from tenavu-logger (`internal/policy/` there), without its data
policy, and tenavu-errors has the same files as here. There is no shared library: a rule that changes for
the family changes in the contract first, with its vectors, and then in each of the three connectors.

## The contract

`src/test/resources/contract/` has copies of the contract's schema and vectors, from the commit in its file
`commit`. The tests check the lines against these copies and do not fetch the contract. They are not in
the connector's jar.

A merge in the contract changes nothing here until the commit moves, in a pull request of this repository:

1. Put the new commit in `src/test/resources/contract/commit`. It must be on the contract's `main`: the CI
   refuses another one.
2. Run `scripts/contract-files.sh update <folder of tenavu-contract>`. Do not edit the copies by hand.
3. Read what changed in the contract's `docs/contract.md` between the two commits: section 4, and what it takes
   from sections 1 (names, identifiers, size) and 2 (masking).
4. If a rule changed, change the code, with a test in `AuditEventTest` and the spec in `openspec/`.
5. Run `mvn clean verify`.

**A green build is not enough.** Section 4 has no vectors, so the copies do not show a rule that changed there.
A new file of vectors only arrives after you add it to the list in `scripts/contract-files.sh`.

The version that each line carries, `tenavu.contract.version`, is written in `AuditEvent`.

## The tests

| Where | What it shows |
|---|---|
| `src/test/java` | the line, its rules, the vectors of the contract, and what the extension declares |
| `src/test/munit` | the operation in a Mule runtime |
| [tenavu-tests](https://github.com/tenavu/tenavu-tests) | whole applications, on demand, such as one that must not deploy |

`mvn clean verify -Punit` runs only the first row, for a quick answer.
