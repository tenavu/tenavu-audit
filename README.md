# tenavu-audit

Audit events for Mule 4, part of the tenavu family: a Mule extension (Java SDK) with one operation
that records who did what to which record, and with what outcome, as one line of JSON following
section 4 of the
[tenavu contract](https://github.com/tenavu/tenavu-contract/blob/0b762c0/docs/contract.md#4-audit-event)
(commit `0b762c0`, the pin of the files copied here). That section owns the event's fields and their
rules; this page says how to use them. It needs no other tenavu connector.

**Status: nothing is published.** Build it from source. What it does not do, and what was not
verified, is in [docs/limits.md](docs/limits.md).

## Installing

Needs Mule 4.9 or later and Java 17. After `mvn clean install` here, add to the application's
`pom.xml`:

```xml
<dependency>
  <groupId>com.tenavu</groupId>
  <artifactId>tenavu-audit-connector</artifactId>
  <version>1.0.0-SNAPSHOT</version>
  <classifier>mule-plugin</classifier>
</dependency>
```

Declare the configuration once (it is required) and use the operation where something worth
recording happened:

```xml
<tenavu-audit:config name="audit"/>
```

```xml
<tenavu-audit:audit config-ref="audit" action="update" resourceType="order" outcome="success" resourceId="#[payload.id]"/>
```

Set `tenavu.environment.name` in a properties file or as a system property: without it the
application does not deploy. `tenavu.service.version` and `tenavu.api.layer` (`experience`,
`process` or `system`) are optional; another layer stops the deployment.

## The operation

`tenavu-audit:audit` returns nothing: the payload, the attributes and the variables stay as they
were.

| Parameter | Required | What it is |
|---|---|---|
| `action` | yes | what was done (`update`) |
| `resourceType` | yes | the kind of record (`order`) |
| `outcome` | yes | `success`, `failure` or `denied`, exactly; there is no default |
| `resourceId` | no | the record's identifier, written whole or left out |
| `businessKey` | no | the record the execution is about; only what you pass, never a header |
| `clientId` | no | the client application; the default is the request header `client_id` |
| `userId` | no | the end user, `[REDACTED]` unless released |
| `message` | no | the event's body; without it, the action and the resource type |

The configuration has one setting, `releaseUserId` (default `false`). With `true`, `userId` is
written as given, with only the secret and card detectors on it.

**It never fails the flow.** When there is no event to write (a name that is empty or holds personal
data or a secret, an unknown outcome, a required value that is null), one warning on the logger
`com.tenavu.audit` names the parameter, without its value. An expression of yours that fails still
fails, as in any step.

**Keep the client id.** The default of `clientId` reads the current attributes. After a step that
replaces them, such as an HTTP request without `target`, it reads that step's: the event then says
`anonymous`, or, if the backend echoes a `client_id` header, names the wrong actor. Keep the value in
a variable at the start of the flow and pass it, or give those steps a `target`. The header is also
only the caller's claim unless something before the flow validated it (API Manager's client ID
enforcement does).

## The log

One line of JSON at INFO on the log4j2 logger `tenavu.audit`, so it can go to an appender of its
own:

```xml
<AsyncLogger name="tenavu.audit" level="INFO">
  <AppenderRef ref="audit"/>
</AsyncLogger>
```

Each line also goes to the appenders of the root logger. Do not add `additivity="false"` on
CloudHub: in a test on CloudHub 2.0 (Mule 4.9.17), that setting on tenavu-logger's `tenavu.logger`,
with a console appender of its own, removed every event from Runtime Manager with no error; it was
not tested on `tenavu.audit`.

The connector cannot see a line that log4j2 drops or delays. A company that needs a durable trail
routes `tenavu.audit` to an appender that gives it.

## Dependencies

The connector brings one library into your application, with no Maven dependencies of its own:

| Library | Version | Licence | Used for |
|---|---|---|---|
| [`com.fasterxml.jackson.core:jackson-core`](https://central.sonatype.com/artifact/com.fasterxml.jackson.core/jackson-core) | 2.23.0 | Apache-2.0 | reading and writing JSON |

The `jackson-core` jar also carries code from other projects, under their own licences: a copy of
FastDoubleParser (MIT, with parts under the Boost Software License 1.0) and of Schubfach (MIT). Its
licence files are in the jar's `META-INF/`.

A test of the build fails when this table differs from what Maven resolves for the connector. The
Mule runtime provides the rest (the Mule and SDK APIs, `mule-core`, SLF4J).

## Building

`mvn clean verify` (Java 17, Maven 3.9) runs the unit tests and the MUnit suite on Mule CE, with no
credential.

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
