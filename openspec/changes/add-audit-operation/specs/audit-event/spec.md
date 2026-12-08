## Purpose
The audit event `tenavu-audit` writes, as section 4 of the tenavu contract defines it, and how it protects its values.

## ADDED Requirements

### Requirement: Event of section 4
The event SHALL follow section 4 of the contract and be valid against `schemas/log-event.schema.json`, with Mule's `correlationId` as `tenavu.correlation_id`, the application identity and API layer of section 1, and no other field.

#### Scenario: Normalised names
- **WHEN** `action` is `UPDATE`, `resourceType` `Purchase Order`, `outcome` `SUCCESS` and no message is given
- **THEN** the INFO event has `update`, `purchase_order`, `success` and the body `update purchase_order`

#### Scenario: No environment name
- **WHEN** `tenavu.environment.name` is absent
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
The floor and the neutral detectors SHALL run on the event's values as section 2 says for values outside `content` and `payload`, with the cases of `vectors/masking/attributes.json` that need no policy. A value masking leaves invalid for a required field means no event.

#### Scenario: Secret in the message
- **WHEN** `message` holds a Bearer token
- **THEN** the body has `[REDACTED]` in its place and `body` is in `tenavu.masked_fields`

#### Scenario: E-mail as resource id
- **WHEN** `resourceId` is an e-mail address
- **THEN** it is written `[REDACTED]`

### Requirement: User id
`userId` SHALL be written as `[REDACTED]` unless the configuration has `releaseUserId="true"`. A released value SHALL pass the floor detectors only.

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
The event SHALL be one line of JSON at INFO on the log4j2 logger `tenavu.audit`. The size rule of section 1 applies and no field of an audit event is dropped for it.

#### Scenario: Oversized message
- **WHEN** `message` alone passes 7168 bytes
- **THEN** the event is written whole with `tenavu.truncated` true

#### Scenario: Logger off
- **WHEN** `tenavu.audit` is set above INFO
- **THEN** no line is written and the flow goes on
