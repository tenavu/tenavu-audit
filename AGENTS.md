# tenavu-audit: project context

A Mule 4 extension that writes audit events following the tenavu common contract: who did what to
which record, and with what outcome. Mule developers add it to an application as a Maven dependency.
Nothing is implemented yet: the first change is in `openspec/changes/`.

## Technology

Stack: Mule 4, Mule SDK for Java, Java 17, Maven, MUnit, GitHub Actions
Standards: none
Delivery: B package (Maven Central, `com.tenavu`)
Model: 2 release PR
Integration branch: `main`
Data: none
Spec: OpenSpec, see openspec/
Tracker: Linear brunosouzas, team SW, label mulesoft
Approver: brunosouzas
Docs: AGENTS.md; external: brain vault 10-personal/projects/mulesoft/tenavu/
Article: none

- Build: not applicable until the first change is implemented
- Test: `openspec validate --all --strict`
- CI: none yet; it comes with the implementation, from the reusable workflows of `tenavu/.github`
- Whole-application tests are in `tenavu/tenavu-tests`, not here: no `src/it`
- Run locally: not applicable
- Deliver and verify: nothing is released before the whole family is ready; a merge into `main`
  delivers nothing

## Rules for this repository

- The behaviour shared by the family is owned by `tenavu/tenavu-contract`. A spec here references
  it by section and never restates it; a gap in the contract is changed there first, in its own
  pull request.
- Open source only: the build and every test run on Mule CE from public repositories, with no
  credential, licence or enterprise artifact.
- The version stays `1.0.0-SNAPSHOT` until the release process removes it, tags and deploys to
  Maven Central.
- No `parent` POM shared with the other connectors; repeated CI and release steps are reusable
  workflows in `tenavu/.github`.
- Public names (XML prefix, operations, parameters, Java packages, event fields) are settled in
  OpenSpec before the first publication: Maven Central releases cannot be removed.
