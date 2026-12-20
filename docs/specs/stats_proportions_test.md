# stats_proportions_test

## 1. Identity & role

`examples/stats_proportions_test.bas` → `org.gbasic.migration.examples.StatsProportionsTest`,
batch `wave-2-05-stats`. Fixed z tests, A/B convenience, stage funnel, RFM ranking and cohort retention. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_proportions_test.bas:6–7` declares `demo(args)` and loads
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
| R01 | `examples/stats_proportions_test.bas:10–11` | One-sample z test for 30 successes/200 under exact p0=0.1; print z, two-sided p and interval endpoints. | `prop1 z 2.357023 p 0.018422 ci 0.100513 0.199487`. |
| R02 | `examples/stats_proportions_test.bas:14–15` | Two-sample test (45/100 vs 30/100); print z, p, difference and interval. | `prop2 z 2.19089 p 0.02846 diff 0.15 ci 0.01743 0.28257`. |
| R03 | `examples/stats_proportions_test.bas:18–19` | A/B records have numeric successes/n (120/1000,150/1000); print relative lift, variant−control, p and boolean significance. | `ab lift 0.25 diff 0.03 p 0.04964 sig true`. |
| R04 | `examples/stats_proportions_test.bas:22–28` | Use counts 1000,600,350,200. Walk returned list to exhaustion in zero-based stage order. Print stage/count, conversion relative to prior, cumulative relative to first, dropoff; first stage ratios=1 and dropoff=0. | Four `funnel` lines; first `funnel 0 count 1000 conv 1 cum 1 drop 0`, last `funnel 3 count 200 conv 0.571429 cum 0.2 drop 0.428571`. |
| R05 | `examples/stats_proportions_test.bas:31–38` | Use all nine records in input order with integer customer/day/amount. Walk returned rows to exhaustion; print customer, days since last transaction relative to latest day in input, frequency, numeric aggregate amount, composite RFM. | Four rows in customer order 1…4 with scores 221,112,311,323. |
| R06 | `examples/stats_proportions_test.bas:41–54` | Use all nine customer/cohort/period records. Walk cohort rows to exhaustion; construct one line per row, looping over each retention list until its length. Period 0 includes all enrolled; count distinct customers per period over cohort size; absent trailing period renders 0. | `cohort 0 size 3 ret 1 0.666667 0.333333`, `cohort 1 size 2 ret 1 0.5 0`. |
| R07 | `examples/stats_proportions_test.bas:57–59` | One-sample test with n=0, funnel with empty steps, RFM with empty transactions. | `guard_prop1 unknown`, `guard_funnel unknown`, `guard_rfm unknown`. |

## 6. External calls & errors

`prop_test_1`, `prop_test_2`, `ab_test`, `rfm`, `funnel`, `cohort_retention` are in `stdlib/stats.bas:5434–5716`. Records are in-memory, amounts are exact numbers (not Money), and the precision for displayed statistics and ratios is six places. Fields explicitly not rounded include counts, IDs, RFM scores, and boolean significance. No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R07 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_proportions_test.out`; empty stderr; status 0. |
| V02 | R07 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
