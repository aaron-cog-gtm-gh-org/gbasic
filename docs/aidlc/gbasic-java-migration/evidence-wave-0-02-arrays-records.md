# Evidence: gbasic-java-migration — wave 0 arrays and records

## Summary

This batch ports nine array, record, and prototype examples from gBASIC to standalone Java 17, with line-cited behavioral specs and the original stdout goldens unchanged. It adds a shared prototype helper for copy isolation, linked fields, resets, exclusions, overrides, and constructor depth. Maven and packaged CLI checks cover all nine ports.

## Traceability

| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket) |
| Plan | `docs/aidlc/gbasic-java-migration/plan.md` (approved by the requesting user, 2026-12-20) |
| Plan changes after approval | No batch-specific changes; see the approved plan's **Plan changes** for the Maven-first rollout |
| Branch / implementation commit | `devin/java-migration-wave-0-02-arrays-records` / `e052f81f3f844a3a02e4d6f7c4b29965f2b2ef76` (the evidence commit adds only this document) |
| PR base | `devin/1797735878-java-migration` |
| Risk rating | High for the migration as rated in the plan; this batch is limited to standalone, in-memory examples |

## Acceptance criteria

| Criterion | Evidence |
|---|---|
| Port all nine assigned examples with no interpreter dependency at runtime | The packaged Java 17 CLI ran all nine assigned classes; see End-to-end validation. |
| Preserve stdout and exercise source branches | `ArraysRecordsParityTest` has nine unchanged-golden comparisons and ten branch or boundary tests; see the mapping below. |
| Document source behavior without changing the originals | Nine source-cited specs; the implementation diff adds only Java and specs. |

Rules and vectors are local to each spec. Every V01 golden covers the authored program path; the other vectors exercise alternate or boundary paths in [`ArraysRecordsParityTest`](../../../java/src/test/java/org/gbasic/migration/examples/ArraysRecordsParityTest.java).

| Program spec | Authored rules / golden test | Additional vector(s) / test(s) |
|---|---|---|
| [count_builtin_test](../../specs/count_builtin_test.md) | R01–R03 / `countV01Golden` | V02 / `countV02ByteCountAndUnsupportedType` |
| [dynamic_record_access_test](../../specs/dynamic_record_access_test.md) | R01–R04 / `dynamicRecordV01Golden` | V02 / `dynamicRecordV02CaseSensitiveInsertionInSelectedSlot` |
| [has_builtin_test](../../specs/has_builtin_test.md) | R01–R05 / `builtinProbeV01Golden` | V02 / `builtinProbeV02MissingDispatchNamesAndFallback`; V03 / `builtinProbeV03ExactNamesOnly` |
| [keyword_field_test](../../specs/keyword_field_test.md) | R01–R05 / `keywordFieldV01Golden` | V02 / `keywordFieldV02FalseConditionIsSilent` |
| [nested_array_mutation_test](../../specs/nested_array_mutation_test.md) | R01–R03 / `nestedArrayV01Golden` | V02 / `nestedArrayV02RegistrationAndEachMutationNotifyOnce` |
| [nested_lvalue_test](../../specs/nested_lvalue_test.md) | R01–R06 / `nestedLvalueV01Golden` | V02 / `nestedLvalueV02VisitBranchAndTrimLens` |
| [pbi_constructor_depth_test](../../specs/pbi_constructor_depth_test.md) | R01–R08 / `constructorDepthV01Golden` | V02 / `constructorDepthV02LookupAndCheckBranches` |
| [pbi_cow_test](../../specs/pbi_cow_test.md) | R01–R06 / `cowV01Golden` | V02 / `cowV02IndependentCopiesAndBidirectionalLink` |
| [pbi_derive_test](../../specs/pbi_derive_test.md) | R01–R06 / `deriveV01Golden` | V02 / `deriveV02ResetRunsBeforeFreshOverridesAndRecurs` |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | Pass: 26 tests, 0 failures, 0 errors, 0 skipped | `cd java && mvn -B verify`: `BUILD SUCCESS`; 19 tests cover this batch. |
| Changed-line coverage | JaCoCo: 324/325 executable lines (99.7%); AIDLC gate not applicable | Measured across the ten added production source files, above the plan's 80% target. The repo has no `.aidlc/config.yml`. |
| Security scan | Automated scan not run | Snyk MCP and the Snyk, Semgrep, and Gitleaks CLIs were unavailable. The implementation diff was reviewed for applicable secure-coding rules. |
| Data-handling scan | Clean | Ran the plugin diff scan against `origin/devin/1797735878-java-migration`. |
| Design system / accessibility | Not applicable | No UI changes. |
| End-to-end (local CLI) | 9/9 passed | Each packaged class ran in a separate JVM: stdout matched its golden byte-for-byte, stderr was empty, and exit status was 0. |

## Coverage

Output of `python3 "<plugin root>/hooks/coverage_gate.py" check /home/ubuntu/repos/gbasic --markdown`:

```text
/home/ubuntu/repos/gbasic has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

The JaCoCo report at `java/target/site/jacoco/jacoco.xml` recorded 324 covered
of 325 executable lines for the nine example classes and `GbPrototype.java`.
The AIDLC gate did not enforce that measurement.

## Security

| Scanner | Version | Critical | High | Medium | Low |
|---|---|---|---|---|---|
| Snyk MCP, Snyk CLI, Semgrep, Gitleaks | Unavailable | Not measured | Not measured | Not measured | Not measured |

Manual review: the code takes no user input, adds no dependencies, and does
not access external processes, files, networks, or credentials. The builtin
probe checks names only; it does not perform file or cryptographic operations.
No high/critical scanner results can be claimed.

## Data handling

Only public repository examples and synthetic, in-memory fixtures are used.
No restricted or confidential data is read, stored, or logged. No masking
applies. Output of `scan_diff.py /home/ubuntu/repos/gbasic --base origin/devin/1797735878-java-migration`:

```text
data-handling scan: clean (base origin/devin/1797735878-java-migration)
```

## End-to-end validation

| Component | Implementation SHA | How it ran |
|---|---|---|
| Java 17 example JAR | `e052f81f3f844a3a02e4d6f7c4b29965f2b2ef76` | Built with Maven. Ran `java -cp <absolute-jar-path> org.gbasic.migration.examples.<Class> ignored` from outside the repository, with closed stdin and without the environment's launcher-only `JDK_JAVA_OPTIONS` diagnostic. No services or substitutes required. |

| Journey | Steps | Result |
|---|---|---|
| One standalone CLI invocation for each of the nine classes listed above | Start a JVM, capture stdout/stderr and exit status, and compare stdout bytes with the matching checked-in `.out`. | 9/9 byte matches, empty stderr, exit 0 |

Recording: Not applicable — command-line checks only.

## Risk and rollback

Copy and link semantics, watcher notification counts, and constructor ordering
can regress even when data renders correctly. The golden and branch tests
exercise those behaviors independently of the original interpreter. The builtin
probe is deliberately scoped to the names queried by its source program.
To roll back, revert this batch's additive commits; no original source, fixture,
service, or persisted data requires restoration.

## AI disclosure

This change was authored by Devin (AI) following the AIDLC workflow. The plan
was approved by the requesting user before implementation. Human code review
is required before merge.
