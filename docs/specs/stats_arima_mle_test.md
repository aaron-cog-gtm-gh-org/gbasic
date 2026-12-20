# stats_arima_mle_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Exact ARMA maximum likelihood and equivalent undifferenced ARIMA.
`examples/stats_arima_mle_test.bas:10` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_arima_mle_test.bas:35`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_arima_mle_test.bas:11` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/stats_arima_mle_test.out` is an output oracle, not an input.
There is no error trap; the listed invalid statistical inputs return the
value `unknown`, not a runtime error. No located arithmetic warning is
expected on the fixed fixture (stderr is compared separately).

## Types, precision and formatting

Source decimal literals are exact decimal and whole literals exact integers;
use zero-based arrays and named result record fields. Non-Money division,
statistical transforms and other inexact results are binary64.
Rounded fields use the places specified below.
Each print emits a UTF-8 line ending in LF; `string(round(...))` rounds once
(half away from zero) and uses gBASIC numeric display, not fixed-width
padding. `unknown` and booleans have lowercase spelling. Keep labels,
spacing and print order byte-exact.

## Rules and test vectors

Each vector runs the original in-source fixture at its cited lines (including
earlier setup it uses). The output row(s) in the last column refer to the exact
bytes of `examples/stats_arima_mle_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| ARIMA_MLE-R1 / V1 | `examples/stats_arima_mle_test.bas:13–20` | Fit ARMA(1,1) to the exact-decimal 100-point vector on line 13; print constant, phi[0], theta[0] (3), sigma² (4), log likelihood, AIC and BIC (3). | 1–3 |
| ARIMA_MLE-R2 / V2 | `examples/stats_arima_mle_test.bas:24–25` | Forecast three steps from fitted ARMA and original series, print in order (4). | 4 |
| ARIMA_MLE-R3 / V3 | `examples/stats_arima_mle_test.bas:28–31` | Fit ARIMA(1,0,1) to same series (q>0 reaches exact MLE); print same parameters (3) and three-step forecast (4). | 5–6 |
| ARIMA_MLE-R4 / V4 | `examples/stats_arima_mle_test.bas:34` | Length-three integer series with p=q=1 is refused: print `guard unknown`; no exception is caught or expected. | 7 |

## Deliberate exclusions and risks

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Optimizer outputs can be sensitive to numerical order; compare rendered bytes, not a tolerance.
