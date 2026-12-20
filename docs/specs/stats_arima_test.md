# stats_arima_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Autoregressive fits, differenced forecasts and conditional sum of squares.
`examples/stats_arima_test.bas:7` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/stats_arima_test.bas:42`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/stats_arima_test.bas:8` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/stats_arima_test.out` is an output oracle, not an input.
There is no error trap; the listed invalid statistical inputs return the
value `unknown`, not a runtime error. No located arithmetic warning is
expected on the fixed fixture (stderr is compared separately).

## Types, precision and formatting

Source decimal literals are exact decimal and whole literals exact integers;
use zero-based arrays and named result record fields. Non-Money division,
statistical transforms and other inexact results are binary64.
Rounded fields use six places unless explicitly unrounded.
Each print emits a UTF-8 line ending in LF; `string(round(...))` rounds once
(half away from zero) and uses gBASIC numeric display, not fixed-width
padding. `unknown` and booleans have lowercase spelling. Keep labels,
spacing and print order byte-exact.

## Rules and test vectors

Each vector runs the original in-source fixture at its cited lines (including
earlier setup it uses). The output row(s) in the last column refer to the exact
bytes of `examples/stats_arima_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| ARIMA-R1 / V1 | `examples/stats_arima_test.bas:10–15` | Fit AR(1) to the 40 exact-decimal samples at line 10; print constant, phi, sigma², unrounded n and separately AIC/BIC. | 1–2 |
| ARIMA-R2 / V2 | `examples/stats_arima_test.bas:18–24` | Fit AR(2) on the same series, print constant and both phi (including negative phi[1]) and criteria; recursively forecast four steps and print in order. | 3–5 |
| ARIMA-R3 / V3 | `examples/stats_arima_test.bas:27–30` | Fit ARIMA(1,1,0): difference once then AR(1); print constant/phi and forecast three levels. | 6–7 |
| ARIMA-R4 / V4 | `examples/stats_arima_test.bas:36–37` | Fit ARMA(1,1) via CSS, not exact MLE. Print constant, phi, theta and SSE; short series has weak MA identification, with theta >1 not clipped. | 8 |
| ARIMA-R5 / V5 | `examples/stats_arima_test.bas:40–41` | Refuse AR on two observations with order 3; refuse ARIMA on three with p=5,d=q=0. Print `guard_ar unknown` then `guard_fit unknown`. | 9–10 |

## Deliberate exclusions and risks

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Optimizer outputs can be sensitive to numerical order; compare rendered bytes, not a tolerance.
