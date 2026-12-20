# Evidence: gbasic-java-migration — wave-0-04-control-flow

## Summary
Ports the eight control-flow examples of batch `wave-0-04-control-flow` (`.migration/batches.json`) to standalone Java 17 under `org.gbasic.migration.examples`, with one deep spec per program in `docs/specs/`. Adds two runtime classes, `GbError` and `GbErrorState`, for gBASIC's located errors and `on error goto next` / `if error` acknowledgement. Original `.bas`/`.gb`/`.out` files are unchanged.

## Traceability
| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket) |
| Plan | `docs/aidlc/gbasic-java-migration/plan.md` (approved by the requesting user, 2026-12-20) |
| Plan changes after approval | none |
| Branch / base commit | `devin/java-migration-wave-0-04-control-flow` / base `1468b3d1` |
| Risk rating | low for this batch (examples only, no data, no network); plan-level rating high |

## Acceptance criteria
| Criterion | Proven by |
|---|---|
| Each program's Java stdout equals its `.out` byte for byte | `golden()` in each `*TestTest` via `GoldenTestSupport.assertStdout`; e2e run below |
| Every spec rule/branch has a source-derived test | `v0N*` tests citing rule IDs from `docs/specs/*.md` |
| Runtime changes additive | only new files `GbError.java`, `GbErrorState.java`; `git diff` shows no modified files |
| Source and goldens untouched | `git diff --stat` on `*.bas *.gb *.out` is empty |

## Verification
| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | pass (46 run, 0 failed, 0 skipped) | `cd java && mvn -B verify` |
| Changed-line coverage | gate not applicable | repo has no `.aidlc/config.yml`; JaCoCo below |
| Security scan | 0 findings | semgrep below |
| Data-handling scan | clean | below |
| Design system / accessibility | Not applicable: no UI | |
| End-to-end (local) | 8/8 programs byte-identical | below |

## Coverage
`coverage_gate.py check .` → ". has no .aidlc/config.yml; the aidlc coverage gate does not apply." JaCoCo (`java/target/site/jacoco/jacoco.csv`), lines covered / total:

| Class | Lines | Branches |
|---|---|---|
| ConsiderTest | 46/47 | 20/22 |
| DoLoopTest | 41/41 | 15/16 |
| ElseIfTest | 74/75 | 39/40 |
| ErrorTest | 67/81 | 10/18 |
| ForEachTest | 32/32 | 14/14 |
| ForRangeTest | 58/58 | 25/26 |
| GosubAndForCounterTest (+ anonymous classes) | 130/143 | 32/40 |
| GosubTest | 9/9 | 0/0 |
| GbError | 10/10 | 0/0 |
| GbErrorState | 20/20 | 12/12 |

Uncovered lines are I/O-failure fallbacks (`ErrorTest.reason` for permission errors, lock `IOException`) and the `numericCounter` refusal for kinds the source never produces.

## Security
| Scanner | Version | Critical | High | Medium | Low |
|---|---|---|---|---|---|
| semgrep (`p/owasp-top-ten`, `p/secrets`, `p/java`) on the 28 added files | 1.190.0 | 0 | 0 | 0 | 0 |

Snyk MCP could not start on the VM (`npx: not found`); gitleaks is not installed — `p/secrets` covered the secret scan. Filesystem access in `ErrorTest` uses two fixed relative paths from the source, no input-derived paths.

## Data handling
No customer or classified data. Test fixtures are literal strings from the example programs (`"hello"` for the readable-file vector). `scan_diff.py . --base origin/devin/1797735878-java-migration` → `data-handling scan: clean`.

## End-to-end validation
| Service | SHA | How it ran |
|---|---|---|
| Java ports | this branch | `java -cp java/target/classes org.gbasic.migration.examples.<Class>` from the repo root, stdout `cmp` against `examples/<name>.out` |
| Native interpreter (oracle) | base `1468b3d1` | `make`, then `./gbasic examples/<name>` — all 8 goldens reproduce |

| Journey | Steps | Result |
|---|---|---|
| ConsiderTest, DoLoopTest, ElseIfTest, ErrorTest, ForEachTest, ForRangeTest, GosubAndForCounterTest, GosubTest | run main, compare stdout | 8/8 byte-identical; stderr only the JVM's `JDK_JAVA_OPTIONS` note |

## Risk and rollback
- `ErrorTest` creates `examples/tmp_error_lock_test.txt` when run from the repo root, as the source does (gitignored `examples/tmp_*.txt`); tests use a temp directory.
- Rollback: revert the commit; no other wave depends on these classes yet.

## AI disclosure
This change was authored by Devin (AI) following the AIDLC workflow. The plan was approved by the requesting user before implementation. Human code review is required before merge.
