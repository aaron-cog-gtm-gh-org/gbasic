# stats_robust_se_test

## 1. Identity & role

`examples/stats_robust_se_test.bas` → `org.gbasic.migration.examples.StatsRobustSeTest`,
batch `wave-2-05-stats`. OLS with four covariance estimators on the same fixed 50 observations. Called by the CLI, not another program.

## 2. Entry contract

`examples/stats_robust_se_test.bas:4–5` declares `demo(args)` and loads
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
| R01 | `examples/stats_robust_se_test.bas:7–9, 17–18` | Use the three exact-decimal columns in source order; make a predictor-column array [x1,x2], response y, and fit HC0 (unadjusted squared residual weights). | `HC0 se 0.278 0.18839 0.1643`. |
| R02 | `examples/stats_robust_se_test.bas:19–20` | Same data, HC1 (degrees-of-freedom multiplier). | `HC1 se 0.28673 0.19431 0.16947`. |
| R03 | `examples/stats_robust_se_test.bas:21–22` | Same data, HC2 (divide by 1−leverage). | `HC2 se 0.29101 0.19779 0.17194`. |
| R04 | `examples/stats_robust_se_test.bas:23–26` | Same data, HC3 (divide by squared 1−leverage); print its SEs, then HC0 intercept and slopes and HC3 normal-distribution p values for the two slopes. | `HC3 se 0.30475 0.20773 0.17999`, `coef 0.88455 0.71842 -0.55276`, `HC3 p 0.00054 0.00213`. |
| R05 | `examples/stats_robust_se_test.bas:29` | Fit two y values and one predictor of length two with HC1 (no residual degrees of freedom). | `guard unknown`. |

## 6. External calls & errors

`ols_robust` (`stdlib/stats.bas:1871–1977`) constructs the design matrix
with an intercept and solves the normal equations. It computes the
requested sandwich covariance and returns a record with coefficient/SE/p
arrays, or `unknown` when the fit is underdetermined. Rounded displayed
estimates use five places. Lines 11–16 are comments, not numeric inputs.
No errors are caught or warnings expected on these fixed paths.

## 7. Test-vector seeds

| Vector | Rules | Input | Oracle |
| --- | --- | --- | --- |
| V01 | R01–R05 | Run with no arguments and no stdin. | Exact stdout from `examples/stats_robust_se_test.out`; empty stderr; status 0. |
| V02 | R05 | Exercise the explicit refusals above, in order. | The exact labeled `unknown` lines above, without a fatal error or warning. |

## 8. Open questions, dead code & risks

No adapter or environment-dependent branch is taken. Blank lines and comments
are not executable; there are no dynamically resolved callees.
