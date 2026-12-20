# stats_reliability_test

## 1. Identity & role

`examples/stats_reliability_test.bas` → `org.gbasic.migration.examples.StatsReliabilityTest`,
batch `wave-2-05-stats`. Reliability and agreement statistics on fixed published/reference examples, including missing responses. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_reliability_test.bas:7–8` declares `demo(args)` and loads
`../stdlib/stats.bas`. Arguments and stdin are unused; no caller inputs,
mutable parameters, global session fields or external fixtures are required.
Normal termination is status 0 with empty stderr.

## 3. Files, keys & record layouts

No data files, channels, keys, locks, or persistent writes. The library load
is source resolution only; Java uses the integrated `Stats` class. Numeric
arrays and records are in-memory values (specific fields below).

## 4. Precision & formatting

Preserve authored integer and decimal kinds with `GbNumber`; inexact
statistics use binary64. Explicit `round` is part of the source expression,
followed by native `string` rendering (shortest binary64 text or exact decimal
text, no fixed zero padding). Each label and its values form one LF-terminated
stdout line. No currencies, date conversions or locale-dependent formatting.

## 5. Rules & branches

| Rule | Source lines | Trigger, calculation and order | Observable output |
| --- | --- | --- | --- |
| R01 | `examples/stats_reliability_test.bas:11–13` | Use the integer 8-subject×4-item matrix. Print Cronbach alpha, item count and subject count. | `cronbach alpha 0.962268 items 4 subj 8`. |
| R02 | `examples/stats_reliability_test.bas:16–19` | Use two 15-element integer category vectors. Print Cohen kappa and observed and expected agreement. | `kappa 0.697987 po 0.8 pe 0.337778`. |
| R03 | `examples/stats_reliability_test.bas:22–25` | Use the Shrout–Fleiss 6×4 matrix. Print three individual ICCs and then their average-measure counterparts. | `icc1 0.165742 icc2 0.289764 icc3 0.714841`, `icc1k 0.442797 icc2k 0.620051 icc3k 0.909316`. |
| R04 | `examples/stats_reliability_test.bas:28–31` | Pass the same 4-observer×12-unit integer matrix with explicit unknown ratings to each distance level (nominal, interval, ordinal); print alpha only. | `kripp nominal 0.743421`, `kripp interval 0.849107`, `kripp ordinal 0.815388`. |
| R05 | `examples/stats_reliability_test.bas:34–36` | One-subject matrix for alpha and ICC; unequal rater lengths for kappa. | `guard_cronbach unknown`, `guard_kappa unknown`, `guard_icc unknown`. |

## 6. External calls & errors

`cronbach_alpha`, `cohens_kappa`, `icc`, `krippendorff_alpha` (`stdlib/stats.bas:5093–5432`) return records or unknown; `unknown` ratings are missing cells, not zero. Only estimates and agreement rates round to six places; counts remain exact. No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R05 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_reliability_test.out`; empty stderr; status 0. |
| V02 | R05 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
