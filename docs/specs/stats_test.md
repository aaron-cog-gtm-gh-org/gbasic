# stats_test

## 1. Identity & role

`examples/stats_test.bas` → `org.gbasic.migration.examples.StatsTest`, Wave 0, batch `wave-0-06-core-builtins`. Exercises elementary math, distribution summaries, order statistics and paired measures. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

Top-level script with fixed arrays (lines 3 and 24); no argument binding or external state. Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

Reductions and interpolation use binary64. A quantile at a data point returns its original number; an interpolated result is inexact. Six-place rounding is only applied where called and uses binary scaling and half-away-from-zero rounding. Output uses gBASIC shortest number text. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/stats_test.bas:3–7` | Always | Set `xs=[2,4,4,4,5,5,7,9]`. Sum in input order and divide by `n`. Let `S2=Σ(x−mean)²`; print `S2/n` and its square root. | `mean 5`, `pvariance 4`, `pstdev 2`. |
| R02 | `examples/stats_test.bas:8–11` | Always | Print `S2/(n−1)` and its square root, rounded to six places. Let `mk=Σ(x−mean)^k/n`; print `m3/m2^1.5` and `m4/m2²−3`. | `variance 4.571429`, `stdev 2.13809`, `skewness 0.65625`, `kurtosis -0.21875`. |
| R03 | `examples/stats_test.bas:13–17` | Always | Compute square root, exact decimal subtraction `0−3.5` then magnitude, `exp(0)`, natural log of `exp(1)` rounded to six places, and base-ten log. | `sqrt 12`, `abs 3.5`, `exp0 1`, `log 1`, `log10 3`. |
| R04 | `examples/stats_test.bas:18–21` | Always | Use exact decimal `2.7` and `2.1` for floor and ceil; compute power and sign of exact `0−42`. | `floor 2`, `ceil 3`, `pow 1024`, `sign -1`. |
| R05 | `examples/stats_test.bas:24–30` | Always | Bind `ys=[1,3,5,4,6,5,8,9]`; compute max minus min; sort `xs` for quartiles, interpolate at `h=(n−1)p`. IQR is Q3−Q1. Percentile divides its cut by 100. | `range 7`, `iqr 1.5`, `q25 4`, `median_q 4.5`, `q75 5.5`, `p90 7.6`. |
| R06 | `examples/stats_test.bas:31–32` | Always | Accumulate paired centered cross-products `Sxy` and each sum of squares `Sxx`, `Syy`. Print sample covariance `Sxy/(n−1)` and Pearson correlation `Sxy/(sqrt(Sxx)×sqrt(Syy))`, rounded to six places. | `covariance 5.285714`, `correlation 0.955336`. |

## 6. External calls & error propagation

All invoked functions are core; `stdlib/stats.bas` is not loaded. Native definitions are in `src/eval.c:44848–44951` (round), `45607–45731` (quantiles/pairs), `47764–47869` (reductions). All calls are valid for the fixed data and no handlers are installed.

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–06 | Run script | `examples/stats_test.out`. |
| V02 | 05 | Additional quantile helper on unsorted `[9007199254740993,9007199254740992]`, with cuts 0, 0.5, 1 | Exact low and high elements on endpoints, inexact at middle. |
| V03 | 02,05,06 | Empty mean, singleton sample variance, identical-value skewness, out-of-range quantile, mismatched pair lengths, and a constant left correlation input | Each is refused; population variance of a singleton is zero. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code. Non-executable comments and blank lines do not change output.
