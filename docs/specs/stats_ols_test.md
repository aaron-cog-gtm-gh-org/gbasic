# stats_ols_test

## 1. Identity & role

`examples/stats_ols_test.bas` → `org.gbasic.migration.examples.StatsOlsTest`,
batch `wave-2-05-stats`. Ordinary least squares with an intercept; the single predictor is a flat array, while the multiple case passes two predictor columns. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_ols_test.bas:4–5` declares `demo(args)` and loads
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
| R01 | `examples/stats_ols_test.bas:8–22` | Fit exact-integer x=1…8 to exact-decimal y (line 9). Print coefficient, R², adjusted R², SE, t, p, n, df, and the first residual/fitted value; round t to 4, p to 8, n/df not at all, others to 6. | `b0 2.064286`, `t1 108.3291`, `p1 0`, `n 8`, `df 6`, `resid0 0.05`, `fit0 5.05`. |
| R02 | `examples/stats_ols_test.bas:25–33` | Fit x1=(1,2,3,4,5,6), x2=(2,1,4,3,6,5) to y2 from line 27. Print intercept and slopes followed by R² (6 places) and df. | `m_b0 -0.383333`, `m_b1 2.183333`, `m_b2 1.016667`, `m_r2 0.998635`, `m_df 3`. |
| R03 | `examples/stats_ols_test.bas:36–38` | Empty response/predictor, n=2 with intercept and one predictor, then mismatched length (3 vs 2). | `empty unknown`, `under unknown`, `mismatch unknown`. |

## 6. External calls & errors

`ols` (`stdlib/stats.bas:606–738`) returns a model record with estimate/diagnostic arrays and exact counts when dimensions and model are valid; the three invalid cases produce the value `unknown`, not a warning or failure. No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R03 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_ols_test.out`; empty stderr; status 0. |
| V02 | R03 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
