# tenavu-audit

A connector for Mule 4 that records who did what to which record, and how it ended, as one line of
JSON. It is part of [tenavu](https://tenavu.com) and needs no other connector of the family.

**How to use it: [tenavu.com/docs/audit](https://tenavu.com/docs/audit/)**, also
[in Portuguese](https://tenavu.com/pt/docs/audit/).

Until 1.0.0 is on Maven Central (`com.tenavu:tenavu-audit-connector`), what exists is `1.0.0-SNAPSHOT`,
to try, and it can change.

## In your application

It needs Mule 4.9 or later and Java 17.
[Add it to your application](https://tenavu.com/docs/audit/install/) has the dependency, the repository
of the snapshots and the property that the deployment requires. Then the configuration, once:

```xml
<tenavu-audit:config name="audit"/>
```

And one step where an action ends:

```xml
<tenavu-audit:audit config-ref="audit" action="update" resourceType="order" outcome="success" resourceId="#[payload.id]"/>
```

## Change the connector

`mvn clean verify` (Java 17, Maven 3.9) runs the unit tests and the MUnit suite on Mule CE, with no
credential.

- [Where things are](docs/architecture.md): the classes, the tests and the contract.
- [Limits](docs/limits.md): what it does not do, where it ran and what was not verified.
- [The contract](https://github.com/tenavu/tenavu-contract/blob/main/docs/contract.md#4-audit-event),
  shared by the three connectors, owns the fields of the line and their rules. A change to them starts
  there.
- [tenavu-tests](https://github.com/tenavu/tenavu-tests) runs whole applications against the connector.
- [How to contribute](https://github.com/tenavu/.github/blob/main/CONTRIBUTING.md).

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

## License

Apache License 2.0, see [LICENSE](LICENSE) and [NOTICE](NOTICE).
