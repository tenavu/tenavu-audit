# audit-event Specification

## Purpose
The audit event `tenavu-audit` writes, as section 4 of the tenavu contract defines it, and how it protects its values.

## Requirements

### Requirement: Event of section 4
The event SHALL follow section 4 of the contract and be valid against `schemas/log-event.schema.json`, with Mule's `correlationId` as `tenavu.correlation_id`, and the application identity and API layer of section 1. `trace_id` and `span_id` follow section 1. It SHALL NOT carry `tenavu.flow.name`.

#### Scenario: Normalised names
- **WHEN** `action` is `UPDATE`, `resourceType` `Purchase Order`, `outcome` `success` and `message` is blank
- **THEN** the INFO event has `update`, `purchase_order`, `success` and the body `update purchase_order`

#### Scenario: Outcome in capitals
- **WHEN** `outcome` is `SUCCESS`
- **THEN** no audit event is written

#### Scenario: Sensitive name
- **WHEN** `action` holds an e-mail address
- **THEN** no audit event is written, and none with `redacted` in its place

#### Scenario: No environment name
- **WHEN** `tenavu.environment.name` is absent
- **THEN** the application does not deploy and the error names the property

#### Scenario: Unknown API layer
- **WHEN** `tenavu.api.layer` is `backend`
- **THEN** the application does not deploy and the error names the property

### Requirement: Business key
`businessKey` SHALL be written as `tenavu.business.key` under the value and data rules of section 1, business key. The connector SHALL NOT read it from a header or property by itself.

#### Scenario: Key that looks like a card number
- **WHEN** `businessKey` passes the card number detector
- **THEN** the event has no business key and records it in `tenavu.masked_fields`

#### Scenario: Header only
- **WHEN** the request carries `x-tenavu-business-key` and `businessKey` is not set
- **THEN** the event has no business key

### Requirement: Masking
The floor and the neutral detectors SHALL run on the event's values as section 2 says for values outside `content` and `payload`, with the cases of `vectors/masking/attributes.json` that need no policy. A name or id that masking would change is treated as section 4 says, never written masked in part.

#### Scenario: Secret in the message
- **WHEN** `message` holds a Bearer token
- **THEN** the body has `[REDACTED]` in its place and `body` is in `tenavu.masked_fields`

#### Scenario: Resource id value
- **WHEN** `resourceId` is the number `1042.0`, or text of 129 code points
- **THEN** the event has `1042` in the first case and no resource id in the second

#### Scenario: E-mail as resource id
- **WHEN** `resourceId` is an e-mail address
- **THEN** the event has no resource id and records it in `tenavu.masked_fields`

### Requirement: User id
`userId` SHALL be written as `[REDACTED]` unless the configuration has `releaseUserId="true"`, and left out when null or empty. A released value is masked as section 4 says.

#### Scenario: Default
- **WHEN** `userId` is `maria` and nothing is configured
- **THEN** `user.id` is `[REDACTED]`

#### Scenario: Released e-mail
- **WHEN** `releaseUserId` is true and `userId` is `maria@example.com`
- **THEN** `user.id` is `maria@example.com`

#### Scenario: Released token
- **WHEN** `releaseUserId` is true and `userId` is a JWT
- **THEN** `user.id` is `[REDACTED]`

### Requirement: Logger and size
The event SHALL be one line of JSON at INFO on the log4j2 logger `tenavu.audit`. The size rule of section 1 applies and `body` is cut as section 4 says.

#### Scenario: Oversized message
- **WHEN** `message` alone passes 7168 bytes
- **THEN** the body is its first 500 code points and `...`

#### Scenario: Logger off
- **WHEN** `tenavu.audit` is set above INFO
- **THEN** no line is written and the flow goes on
