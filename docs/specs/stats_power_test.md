# stats_power_test

## 1. Identity & role

`examples/stats_power_test.bas` → `org.gbasic.migration.examples.StatsPowerTest`,
batch `wave-2-05-stats`. Fixed noncentral t/F distribution and power-analysis calls, with both one- and two-sided tests. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_power_test.bas:6–7` declares `demo(args)` and loads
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
| R01 | `examples/stats_power_test.bas:10–12` | Call nct_cdf(x,df,ncp) for (2,10,1.5), (0.5,20,2), (−1,15,0.5); latter exercises negative x. | `0.659154`, `0.066604`, `0.072149` after labels. |
| R02 | `examples/stats_power_test.bas:15–16` | Call ncf_cdf(x,df1,df2,ncp) for (2,3,20,5) and (4,4,12,10). | `0.40313`, `0.592422`. |
| R03 | `examples/stats_power_test.bas:19–21, 24–25` | Independent power at effect/n/sides (0.5,30,2), (0.8,20,2), (0.5,30,1); paired at (0.5,30,2), (0.8,15,2); alpha=0.05 throughout. | Independent: `0.477897`, `0.693404`, `0.606025`; paired: `0.753965`, `0.821311`. |
| R04 | `examples/stats_power_test.bas:28–29` | ANOVA with group count/per-group n/Cohen f (3,20,0.25), (4,15,0.4), alpha 0.05. | `0.374431`, `0.708722`. |
| R05 | `examples/stats_power_test.bas:32–34` | Solve minimum per-group n at effect/target/sides (0.5,0.8,2), (0.8,0.9,2), (0.3,0.8,1); alpha 0.05. | `64`, `34`, `139` (not rounded for display). |
| R06 | `examples/stats_power_test.bas:37–39` | Call nct with df=0, ANOVA with k=1, sample-size solver with effect=0. | `guard_nct unknown`, `guard_anova unknown`, `guard_n unknown`. |

## 6. External calls & errors

`nct_cdf`, `ncf_cdf`, `power_ttest`, `power_ttest_paired`, `power_anova`, `sample_size_ttest` are in `stdlib/stats.bas:4938–5091`. Pass alpha and sidedness explicitly where used. Inputs include exact signed integers and exact base-ten fractions; distribution/power outputs are rounded to six places only when printed. No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R06 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_power_test.out`; empty stderr; status 0. |
| V02 | R06 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
