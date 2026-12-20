# Evidence: gbasic-java-migration — wave-2-01-finance-cookbook

## Summary and traceability

The nine Wave 2 finance cookbook programs now run as standalone Java 17 entry points. They reuse the existing `Finance`, `Money`, `GbNumber`, `GbDateTime`, `GbError`, and `GbPrint` classes. No shared runtime, dependencies, original `.bas` sources, or `.out` goldens changed.

- Batch: `wave-2-01-finance-cookbook` in [the batch inventory](../../../.migration/batches.json).
- Approved plan: [gbasic-java-migration](plan.md); no plan changes.
- Base: `devin/1797735878-java-migration` (`f88d618b8189937513e1a7ac03e595ea50f088aa`).
- Branch: `devin/java-migration-wave-2-01-finance-cookbook`.

## Source rules and tests

All methods are in `FinanceCookbookTest`. Each golden case also launches a separate JVM in `standaloneStatusAndStderrForV01`.

| Source | Java entry point | Spec and rules | Source-derived tests |
| --- | --- | --- | --- |
| [01_a_loan_payment.bas](../../../examples/finance_cookbook/01_a_loan_payment.bas) | `Example01ALoanPayment` | [01-R01–R03](../../specs/01_a_loan_payment.md) | `recipe01V01Golden`, `recipe01V02GuardDigitsPreservedAcrossTotalAndInterest` |
| [02_the_five_solvers.bas](../../../examples/finance_cookbook/02_the_five_solvers.bas) | `Example02TheFiveSolvers` | [02-R01–R05](../../specs/02_the_five_solvers.md) | `recipe02V01Golden`, `recipe02V02FiveSolversRoundTrip` |
| [03_which_rate.bas](../../../examples/finance_cookbook/03_which_rate.bas) | `Example03WhichRate` | [03-R01–R04](../../specs/03_which_rate.md) | `recipe03V01Golden`, `recipe03V02EffectiveMonotonicityAndNominalInverse` |
| [04_amortization.bas](../../../examples/finance_cookbook/04_amortization.bas) | `Example04Amortization` | [04-R01–R03](../../specs/04_amortization.md) | `recipe04V01Golden`, `recipe04V02ScheduleEndsAtExactZeroAndSumsToLoan` |
| [05_is_it_worth_it.bas](../../../examples/finance_cookbook/05_is_it_worth_it.bas) | `Example05IsItWorthIt` | [05-R01–R04](../../specs/05_is_it_worth_it.md) | `recipe05V01Golden`, `recipe05V02NpvDecreasesWithRateAndIrrIsSilent` |
| [06_real_dates.bas](../../../examples/finance_cookbook/06_real_dates.bas) | `Example06RealDates` | [06-R01–R04](../../specs/06_real_dates.md) | `recipe06V01Golden`, `recipe06V02XnpvAtXirrIsZeroAndDescendingDatesRefused` |
| [07_day_counts.bas](../../../examples/finance_cookbook/07_day_counts.bas) | `Example07DayCounts` | [07-R01–R03](../../specs/07_day_counts.md) | `recipe07V01Golden`, `recipe07V02LeapYearAndUnknownConventionRefusal` |
| [08_when_the_answer_is_not_alone.bas](../../../examples/finance_cookbook/08_when_the_answer_is_not_alone.bas) | `Example08WhenTheAnswerIsNotAlone` | [08-R01–R04](../../specs/08_when_the_answer_is_not_alone.md) | `recipe08V01Golden`, `recipe08V02WarningCaptureBothRootsAndErrorBranches` |
| [09_leases_and_balloons.bas](../../../examples/finance_cookbook/09_leases_and_balloons.bas) | `Example09LeasesAndBalloons` | [09-R01–R04](../../specs/09_leases_and_balloons.md) | `recipe09V01Golden`, `recipe09V02TimingBalloonDefaultsAndInvalidTimingRefusal` |

## Verification

| Check | Result |
| --- | --- |
| `cd java && mvn -B verify` | `BUILD SUCCESS`; `Tests run: 1155, Failures: 0, Errors: 0, Skipped: 0` (including 27 new finance cookbook tests). |
| JaCoCo line coverage | 195/195 (100.0%) executable lines across all nine new classes. |
| Native build | `make` completed cleanly after installing `bison`, `libpcre2-dev`, `pkg-config`, `libxml2-dev`, `libcurl4-openssl-dev`. |
| `./tests/run_finance_cookbook.sh` | `run_finance_cookbook: PASS=27 SKIP=0`. |
| Data handling & security | Synthetic source fixtures only; no files opened, no network, no external dependencies added, no credentials or customer data. |

## End-to-end native parity

Each original `.bas` program was executed with:
`GBASIC_PATH=stdlib ./gbasic examples/finance_cookbook/<source>.bas`

Each Java entry point was executed from a separate temporary working directory without source fixtures or the native interpreter:
`env -u JDK_JAVA_OPTIONS -u JAVA_TOOL_OPTIONS -u _JAVA_OPTIONS java -cp <repo>/java/target/classes org.gbasic.migration.examples.finance_cookbook.<Class>`

Direct byte-for-byte diffs of captured stdout, stderr, tracked `.out` goldens, and exit status found zero differences across all nine recipes:

| Recipe | Stdout bytes matched | Stderr bytes matched | Native and Java exit status |
| --- | ---: | ---: | ---: |
| `01_a_loan_payment` | 124 | 0 | 0 |
| `02_the_five_solvers` | 198 | 0 | 0 |
| `03_which_rate` | 358 | 0 | 0 |
| `04_amortization` | 714 | 0 | 0 |
| `05_is_it_worth_it` | 265 | 0 | 0 |
| `06_real_dates` | 123 | 0 | 0 |
| `07_day_counts` | 351 | 0 | 0 |
| `08_when_the_answer_is_not_alone` | 372 | 0 | 0 |
| `09_leases_and_balloons` | 256 | 0 | 0 |

## Remaining gaps

None. All 9 assigned programs are fully converted with 100% line coverage and byte-exact native parity on stdout, stderr, and exit status. No shared runtime modifications were required.
