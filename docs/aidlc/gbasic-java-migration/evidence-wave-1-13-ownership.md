# Evidence: gbasic-java-migration — Wave 1 ownership (wave-1-13-ownership)

## Summary

Migrated seven examples to standalone Java 17 with per-program specs, byte-exact stdout goldens, and stderr/exit-status branch tests: `OwnershipStakesTest`, `PersistTest`, `LoadFromTest`, `UseFromTest`, `QualifiedFunctionValueTest`, `UseSearchTest`, `KeywordStabilityTest`. They reuse the upstream `Ownership`, `Persist`, `Dates`, `Tools`, `Heartbeat` and `LibraryTest` classes. No runtime or stdlib classes were added or changed. The original gBASIC sources and goldens are unchanged.

## Traceability

| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket) |
| Plan | [`docs/aidlc/gbasic-java-migration/plan.md`](plan.md), approved by the requesting user |
| Plan changes after approval | None for this batch |
| Branch | `devin/java-migration-wave-1-13-ownership` |
| Risk rating | High (approved migration plan); this batch is limited to standalone examples |

## Acceptance criteria

| Criterion | Evidence |
|---|---|
| Convert the seven assigned programs without an interpreter dependency | Standalone JVM journeys below |
| Document source behavior; preserve stdout without rebaselining | Seven specs under `docs/specs/`; seven `GoldenTestSupport.assertStdout` cases against the unchanged `.out` files |
| Match native stderr and exit status | Warning 2103 (`UseSearchTestTest`), ownership refusals at `ownership.bas:227/230/235` (`OwnershipStakesTestTest`), persist filesystem failures at `persist.bas:44/61/73` and `persist_test.bas:23` (`PersistTestTest`), each compared to the native interpreter's text and exit 1 |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | Pass: 841 run, 0 failures, 0 errors, 0 skipped | `cd java && mvn -B verify` (BUILD SUCCESS) |
| Changed-line coverage | 95.8% (182/190 new production lines; plan minimum 80%) | JaCoCo; uncovered: `main` exit branches and two unreachable `IOException` reason fallbacks |
| Security scan | Not run: no scanner CLI on the VM | Manual review below |
| Data-handling scan | Clean | `scan_diff.py --base origin/devin/1797735878-java-migration` exit 0 |
| Design system / accessibility | Not applicable | No UI changes |
| End-to-end (local) | 7/7 standalone Java runs from the repo root | Exit 0, stdout byte-equal to `.out`, stderr byte-equal to native |
| Native gBASIC rerun | 7/7 match | `make` (after installing `bison`, `libpcre2-dev`, `libxml2-dev`), `GBASIC_PATH=stdlib ./gbasic examples/<p>.bas`: stdout equals `.out`; stderr empty except `use_search_test` (warning 2103, same bytes as Java) |
| Native error-path diffs | 9/9 match, 1 documented difference | Persist: home is a file, unwritable parent, `settings.json`/`broken.json`/`notes.txt.tmp` as directories. Ownership: missing fixture, no submissionType, `13F-HR`. Malformed XML: same location prefix and exit 1; message text is libxml2's natively and StAX's in Java (spec OST-R12) |

## Coverage

```text
. has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

## Security

Manual review: no new dependencies, network, process execution, deserialization of untrusted input, or authentication. `PersistTest` writes only beneath its literal `/tmp/gbasic_persist_example` (injectable for tests); `OwnershipStakesTest` reads two tracked fixtures. Failures print one native-style `runtime error at …` line and exit 1; no stack traces. Exact decimals (`percent`) stay `GbNumber` DECIMAL/BigDecimal; no double or float on these paths.
