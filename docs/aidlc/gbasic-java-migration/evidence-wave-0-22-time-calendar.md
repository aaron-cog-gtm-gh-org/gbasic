# Evidence: gbasic-java-migration — Wave 0 time and calendar (wave-0-22)

## Summary

Migrated eight datetime/duration examples to standalone Java 17, with per-program specs, byte-exact stdout comparisons and branch tests. Four new runtime classes carry gBASIC's civil datetime and duration semantics from `src/eval.c`: `GbCalendar` (ISO parsing with `T`/`Z`/offsets, lenses, exact comparison, arithmetic, fields), `GbDurations` (canonical totals, algebra, scaling, ordering refusals, fields), `GbDateLayout` (`{string "LAYOUT"}` rendering) and `GbTimeError` (error 1003 plus an `on error goto next` helper). Existing runtime classes are unchanged. The original gBASIC sources and goldens are unchanged.

## Traceability

| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket) |
| Plan | [`docs/aidlc/gbasic-java-migration/plan.md`](plan.md), approved by the requesting user |
| Plan changes after approval | None for this batch |
| Branch / tested implementation commit | `devin/java-migration-wave-0-22-time-calendar` / `13679af5c63bbba90d37a26e977d06531ddf5a88` |
| Risk rating | High (approved migration plan); this batch is limited to standalone examples |

## Acceptance criteria

| Criterion | Evidence |
|---|---|
| Convert the eight assigned programs without an interpreter dependency | Standalone JVM journeys J1–J8 below |
| Document source behavior and preserve stdout without rebaselining | Eight specs under `docs/specs/`; eight golden cases in `TimeCalendarGoldenTest` and `DatetimeCookbookGoldenTest` use `GoldenTestSupport.assertStdout` against the unchanged `.out` files |
| Preserve datetime/duration semantics and refusals | `GbCalendarTest`, `GbDurationsTest`, `GbDateLayoutTest`: every precision, malformed vs calendar-invalid text, offsets crossing year/month, lenses, exact ordering, month-end clamping, scaling refusals, month-bearing ordering/`total_seconds` refusals, every layout token width, unknown runs, time-only refusals, `{string}` argument checks |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | Pass: 38 run, 0 failures, 0 errors, 0 skipped | `mvn -B verify` (BUILD SUCCESS) |
| Changed-line coverage | 99.9% (701/702 new production lines; plan minimum 80%) | JaCoCo; the AIDLC hook does not apply without `.aidlc/config.yml` |
| Security scan | Not run: no scanner available | Snyk MCP failed to start (`npx: not found`); no Snyk/Semgrep/Gitleaks CLI on the VM. Manual review below |
| Data-handling scan | Clean | `scan_diff.py` exit 0 |
| Design system / accessibility | Not applicable | No UI changes |
| End-to-end (local) | 8/8 standalone Java journeys passed | Exit 0, empty stderr, byte-exact stdout against the unchanged golden |
| Native gBASIC rerun | 8/8 match | `./gbasic` built from this tree; each program's stdout equals its `.out`, empty stderr |

## Coverage

Output of `python3 <AIDLC plugin root>/hooks/coverage_gate.py check . --markdown`:

```text
. has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

JaCoCo's `java/target/site/jacoco/jacoco.xml` reports 701 covered of 702 executable lines across the twelve new production files. All production changes are new files.

Maven Central returned HTTP 429 (rate limit) and cached 96-byte error bodies as jars; those were deleted and a user-level `~/.m2/settings.xml` mirror (`maven-central.storage-download.googleapis.com`) was used. Repository build settings and dependency versions are unchanged.

```text
[INFO] Tests run: 38, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Security

| Scanner | Version | Critical | High | Medium | Low |
|---|---|---|---|---|---|
| Automated scan not run; Snyk MCP could not start and no scanner CLI was installed | — | Not measured | Not measured | Not measured | Not measured |

Manual review: entry points use fixed example inputs and write only to stdout. No dependencies, network calls, process execution, file I/O, deserialization, authentication or storage were added. Parsers bound their input (≤ 64 characters, as in the source) and raise a typed `GbTimeError` instead of propagating JDK exceptions. No money is handled.

## Data handling

Values are authored dates, times and durations from the example sources. No customer or production data, credentials or telemetry.

```text
data-handling scan: clean (base origin/devin/1797735878-java-migration)
```

## End-to-end validation

| Component | SHA | How it ran |
|---|---|---|
| Eight standalone Java entry points | `13679af5c63bbba90d37a26e977d06531ddf5a88` | Compiled with `javac --release 17`; each ran in its own JVM (OpenJDK 17.0.21) from the home directory with an unused argument, no interpreter |

| Journey | Program | Result |
|---|---|---|
| J1 | `DatetimeArithmeticTest` vs `datetime_arithmetic_test.out` | Pass: exit 0, empty stderr, byte-exact |
| J2 | `Example01DatesAndDurations` vs `01_dates_and_durations.out` | Pass |
| J3 | `Example02Components` vs `02_components.out` | Pass |
| J4 | `Example03DurationAlgebra` vs `03_duration_algebra.out` | Pass |
| J5 | `DatetimeExactComparisonTest` vs `datetime_exact_comparison_test.out` | Pass |
| J6 | `DatetimeFieldsTest` vs `datetime_fields_test.out` | Pass |
| J7 | `DatetimeIsoTest` vs `datetime_iso_test.out` | Pass |
| J8 | `DatetimeLayoutTest` vs `datetime_layout_test.out` | Pass |

Recording: Not applicable; CLI programs checked with exit status and captured output.

## Risk and rollback

Main risk: a divergence from gBASIC's civil arithmetic outside these programs' inputs. Not ported: fractional-second cutting (gBASIC warns 2123 and truncates; `GbCalendar` refuses). Open PR #24 (wave-0-24) edits `GbDateTime`/`GbDuration`; this PR adds new classes only, so they do not conflict textually, but the two datetime layers should be reconciled when both land. Roll back by reverting this batch's commits; no data migration or interpreter change is required.

## AI disclosure

This change was authored by Devin (AI) following the AIDLC workflow. The requesting user approved the plan before implementation. Human code review is required before merge.
