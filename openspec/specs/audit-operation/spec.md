# audit-operation Specification

## Purpose
The `tenavu-audit` configuration and its `audit` operation: what the application passes and what the step does to the flow.

## Requirements

### Requirement: Operation and parameters
The extension SHALL offer `tenavu-audit:audit` with the parameters `action`, `resourceType` and `outcome`, which have no default, and the optional `resourceId`, `businessKey`, `clientId`, `userId` and `message`. `businessKey` and `resourceId` SHALL accept any value as given, for the value rule of section 1 to keep or leave out. Each execution SHALL write at most one event.

#### Scenario: Refused request
- **WHEN** the operation runs with `action` `update`, `resourceType` `order` and `outcome` `denied`
- **THEN** one event is written with those values

#### Scenario: Missing outcome in the XML
- **WHEN** an application leaves `outcome` out of the element
- **THEN** it does not deploy

### Requirement: Explicit configuration
The operation SHALL require a `tenavu-audit:config`, and the configuration SHALL be checked when the application starts. `releaseUserId` SHALL be false by default.

#### Scenario: No configuration
- **WHEN** an application uses the operation and declares no `tenavu-audit:config`
- **THEN** it does not deploy

### Requirement: The message is untouched
The operation SHALL change neither the payload, the attributes nor the variables of the Mule event.

#### Scenario: In the middle of a flow
- **WHEN** a flow with a payload, attributes and a variable runs the operation
- **THEN** all three are the same after it, also when no event could be written

### Requirement: Never fails the flow
When the event cannot be built or written, the operation SHALL write one warning and the flow SHALL go on. A required value that is null, or any case where section 4 says there is no audit event, is such a case. An application expression that itself fails is not covered.

#### Scenario: Unknown outcome
- **WHEN** `outcome` is `ok`
- **THEN** no audit event is written, one warning names `outcome` without `ok`, and the flow goes on

#### Scenario: Empty action
- **WHEN** `action` evaluates to `---` or null
- **THEN** no audit event is written, one warning names `action`, and the flow goes on

### Requirement: The warning
The warning SHALL be plain text at WARN on the logger `com.tenavu.audit`, never on `tenavu.audit`, whatever the level of `tenavu.audit`. It SHALL name the parameter or reason and hold no value passed by the application.

#### Scenario: Audit logger off
- **WHEN** `tenavu.audit` is off and `outcome` is `ok`
- **THEN** the warning is still written

### Requirement: Client id
`clientId` SHALL default to the `client_id` header of the current attributes. When it is null or empty, whether defaulted or passed, `tenavu.audit.client.id` SHALL be `anonymous`.

#### Scenario: From the request
- **WHEN** an HTTP request carries `client_id: abc123` and `clientId` is not set
- **THEN** the event's client id is `abc123`

#### Scenario: Passed by the application
- **WHEN** `clientId` is `batch-job` and the request carries another header
- **THEN** the event's client id is `batch-job`

#### Scenario: No HTTP source
- **WHEN** a scheduler flow runs the operation without `clientId`
- **THEN** the client id is `anonymous` and the flow does not fail

### Requirement: No shared state
The connector SHALL take every value of an event from the current execution and its parameters, and SHALL need neither `tenavu-logger` nor `tenavu-errors`.

#### Scenario: Alone
- **WHEN** an application has only `tenavu-audit`
- **THEN** it deploys and writes events

#### Scenario: Concurrent executions
- **WHEN** many executions run the operation at once with different business keys
- **THEN** each event has the key and correlation id of its own execution
