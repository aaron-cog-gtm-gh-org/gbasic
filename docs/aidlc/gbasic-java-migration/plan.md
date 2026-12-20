---
ticket: gbasic-java-migration
title: Convert gBASIC stdlib and examples to standalone Java
status: draft
author: Devin (AI-assisted)
approved_by:
approved_at:
risk: high
---

# gbasic-java-migration: Convert gBASIC stdlib and examples to standalone Java

## Context

The migration request targets the programs written in gBASIC, not the
C interpreter. The user asked to apply the Basic Cosmos plugin, organized
as child sessions. The inventory is frozen against the source revision
recorded in [the inventory](../../../.migration/inventory.md). This request
has the repository planning key `gbasic-java-migration`; no external ticket
was linked.

## Acceptance criteria

- [ ] Convert the tracked programs in `stdlib/` and `examples/` to Java
  programs/libraries with no interpreter dependency at runtime. Retain the
  complete per-file progress ledger (544 source units, including 20 `.gb`
  example scripts). No `tests/` fixtures become conversion units.
- [ ] Use the Basic Cosmos inventory, deep-doc, conversion and independent
  parity-audit stages, adapting PRO/5 assumptions to the gBASIC reference.
  Give child sessions explicit per-wave source/spec/target ownership.
- [ ] Preserve business results, exact decimal and money behavior, user-visible
  errors and side effects, and byte-exact relevant stdout goldens. Compare
  stderr, exit status and artifacts where they are part of the contract.
- [ ] Do not report deferred, stubbed or untested behavior as converted.
  Obtain approval for each exceptional target/dependency contract or scope
  change; keep all source units visible until disposition is agreed.

## Questions and answers

| # | Question | Answer | Answered by |
| --- | --- | --- | --- |
| 1 | What should the Java conversion target? | Convert the gBASIC programs (stdlib and examples) to standalone Java, as the plugin intends | User |
| 2 | Start with the six-file accounting/money POC and a Java 17 offline JDK build under `java/`, then provision Maven for the dependency-enabled waves? | Proposed; pending explicit approval. | — |
| 3 | Keep all programs in scope but schedule Qt, G-SQL, web server, JDBC and native/runtime integrations as separate adapter tracks, with explicit parity agreements? | Proposed; pending explicit approval. Do not substitute storage engines, UI behavior or runtime semantics without agreement. | — |
| 4 | Limit fan-out to four child sessions at once, and stop for sign-off after POC and exceptional adapter milestones (notify for other clean waves; stop on failures)? | Proposed; pending explicit approval. | — |

## Approach

Use the file-level load DAG and capability annotations to sequence work.
Freeze the source program paths and parity oracles, translate their
behavior into Java 17 with focused compatibility helpers, and avoid
wrapping the interpreter, substituting unrelated adapters or translating
the entire language runtime. [Conventions](../../../CONVENTIONS.md) define
the exact-number, money, date, program layout, error and IO model. Java
starts offline with the already available JDK; Maven is the proposed
long-term build once it and pinned artifacts are provisioned.

After explicit approval and its recorded commit, begin with the
dependency-closed accounting/money POC from Waves 0 and 1. For each
increment, first fan out deep docs; integrate the docs before assigning
conversion children. Integrate on a wave branch, then assign a fresh
auditor who did not write the port. A failing audit returns to the
owning child; do not advance past an unaudited required dependency.
The POC checkpoint precedes the remainder of Wave 0. Keep deferred
components and their dependants in named tracks, not arbitrarily skipped
dependencies. Subsequent rollout proceeds leaf-first across the full scope.

## Impacted components

| Component / file | Change |
| --- | --- |
| `.migration/{inventory.md,call_graph.json,progress.md}`, `CONVENTIONS.md` | Source inventory, file load graph, progress and shared Java conventions. |
| `docs/specs/`, `docs/audit/` | Per-source behavior specs and independent POC/wave parity reports. |
| `java/src/main/java/`, `java/src/test/`, `java/` build scaffolding | Standalone Java libraries/entry points, parity harness and pinned build. |
| `stdlib/`, `examples/`, `tests/` | Read-only source and oracle inputs; no source replacement. |
| External adapters | Isolate SQLite/Postgres/ODBC, web/network, Qt migration, native tool integrations and G-SQL contract; none required by the POC. |

## Risks and controls

- **Security:** Review filesystem paths and network/XML/workbook inputs;
  do not add service listeners, external processes or new dependencies to
  the POC. Use fixtures and loopback only for integration tests. Review
  authorization and safe defaults before introducing adapters/listeners.
- **Data handling:** Accounting fixtures are the baseline; do not connect
  to production databases, make live service calls for parity, transmit
  financial/customer data, or expose credentials in inputs or logs.
- **Compatibility:** Represent money and exact numeric types explicitly;
  cover scale, overflow, warning and rounding boundaries. Preserve source
  ordering, failures, SQL typed values and transactions only when backed
  by a contract. Treat G-SQL storage and Qt visual/event parity as decisions,
  not interchangeable implementation details. No interpreter API changes.
- **Environment:** JDK 17 is present. Maven/Gradle tooling is not present
  locally; obtain an offline toolchain or approve the JDK-only path.
  Native baseline builds may require Bison and optional module libraries.

## Test strategy

- **Unit:** Exact money/decimal examples, arithmetic and allocation boundaries,
  missing/unknown values, ledger balancing, correction/close refusals and
  rollback, grounded in source behavior.
- **Integration:** Run the POC entry points and compare to unchanged
  `examples/money_test.out` and accounting cookbook `.out` files. Use the
  existing accounting and cookbook suites as supplementary source oracles;
  ensure Java checks run without the interpreter. Add synthetic fixture
  checks for any future adapters.
- **End to end:** Build offline and run standalone Java with explicit
  args, stdout/stderr and isolated side effects; independent parity audit
  covers the POC and each merged wave. For UI tracks, capture interaction
  and screenshot evidence and run design-system checks.
- **Coverage:** At least 80% changed-line coverage by default (no
  `.aidlc/config.yml`), plus explicit source business-rule and parity
  coverage. Provision an offline coverage tool before the PR gate.

## Verification skills

- [ ] test-coverage
- [ ] secure-coding
- [ ] data-handling
- [ ] design-system (UI tracks only)
- [ ] e2e-local-validation
- [ ] evidence-pack before PR

## Tasks

- [ ] 1. Obtain explicit approval for conventions, POC, build and deferral decisions; record approval in a signed commit before production/test changes.
- [ ] 2. Fan out accounting/money POC deep docs; settle Java money/number boundary contracts and fixture commands.
- [ ] 3. Scaffold `java/` and parity harness; convert and integrate the two POC leaves, then the four cookbook callers.
- [ ] 4. Run local standalone checks and independent parity audit; obtain POC sign-off before scaling.
- [ ] 5. Resume Wave 0 and sequence later waves through deep docs, conversion, integration and fresh parity audits. Schedule approved adapter tracks without bypassing dependencies.
- [ ] 6. Roll up outstanding parity/deferral items, run verification skills, assemble evidence and request final sign-off before merging.

## Rollback

Do not replace the existing interpreter or source programs in this
migration. Revert the additive wave commits if needed. Adapter tests use
disposable local fixtures; no production migrations or rollbacks are needed.

## Plan changes

| Date | Change | Reason | Re-approved by |
| --- | --- | --- | --- |
