# cookbook_econ_test — behavioral specification

## Identity and interface

Wave 2, batch 03. Returns, CAPM and risk recipes for fixed price/return vectors; companion to `docs/cookbook_econometrics_finance.md`.
`examples/cookbook_econ_test.bas:5` declares standalone `demo(args)`; the argument array is not read,
so no CLI values or stdin are required. Fixtures are authored in the source
(no external records, defaults for CLI values, or mutable parameters).
Execution returns normally at `examples/cookbook_econ_test.bas:104`, with status 0. No exported functions.

## Dependencies, files and error propagation

`examples/cookbook_econ_test.bas:6` loads `stdlib/stats.bas` by path relative to the source.
`stdlib/stats.bas` supplies the algorithms, domain checks and result fields
named below; Java delegates them to `org.gbasic.migration.stdlib.Stats`.
The program has no file channels, schemas, environment reads, network calls
or writes beyond stdout and no process-global state changes.
The tracked `examples/cookbook_econ_test.out` is an output oracle, not an input.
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
bytes of `examples/cookbook_econ_test.out`; the full invocation must match that file, with empty
stderr, status 0, and no filesystem artifacts.

| Rule / vector | Source | Trigger, computation and observable result | Golden lines |
| --- | --- | --- | --- |
| ECON-R1 / V1 | `examples/cookbook_econ_test.bas:9–12` | 12 decimal prices: compute adjacent simple and log returns and compounded simple returns. Print first simple/log returns and cumulative return (4 places). | 1 |
| ECON-R2 / V2 | `examples/cookbook_econ_test.bas:15–17` | Use risk-free return 0 and 252 periods for Sharpe/Sortino (3); use the price series for drawdown, historical VaR at .05 and CVaR at .25 (4). | 2–3 |
| ECON-R3 / V3 | `examples/cookbook_econ_test.bas:20–23` | Fit asset and market decimal-return pairs with risk-free .001; print CAPM alpha (5), beta and R² (3). | 4 |
| ECON-R4 / V4 | `examples/cookbook_econ_test.bas:26–32` | Fit decimal `yy` on one `xx` column; compare slope and OLS standard error to lag-2 Newey–West standard error (4); use the OLS residuals and `xx` for Breusch–Pagan p (4). | 5–6 |
| ECON-R5 / V5 | `examples/cookbook_econ_test.bas:35–44` | Run constant-trend, lag-1 ADF on fixed decimal levels and on their first differences; print p-values (3/4). Compute ACF and PACF to lag 3 on the differences; print lag 1 (3). No conditional differencing. | 7–8 |
| ECON-R6 / V6 | `examples/cookbook_econ_test.bas:47–59` | Fit ARIMA(1,1,0) to levels and forecast 3 steps; print phi (3), AIC (2), first forecast (3). Test the fixed return vector for lag-2 ARCH and fit GARCH; print p (4) and persistence (3). Compute Ljung–Box at lag 4 and Durbin–Watson on OLS residuals (3). | 9–11 |
| ECON-R7 / V7 | `examples/cookbook_econ_test.bas:64–75` | From `i=0` while `i<200`, append exact `.001*(i mod 7−3)` and 1.5× that value. At exit add .04 to asset index 150. Estimate with event=150, pre=1, post=1, estimation=120; print beta (3), CAR (4), and unrounded window length. | 12 |
| ECON-R8 / V8 | `examples/cookbook_econ_test.bas:78–82` | Eight integer outcomes with four treatment/post cells (two observations each); default spec `{}`. Print DiD ATT and difference in means (4) and the saturated boolean. | 13 |
| ECON-R9 / V9 | `examples/cookbook_econ_test.bas:87–103` | From `i=0` while `i<60`, use `z=i mod 2`, `w=.1*(i mod 7−3)`, `x=1+2*z+w+.05*(i mod 5−2)`, `y=3+1.5*x+2*w`; preserve exact arithmetic and append in order. Fit IV (default spec) and OLS to those same observations. Print IV estimate/OLS slope (4), first-stage F (1), weak flag, Wu–Hausman p (4), overidentified count (unrounded). | 14–15 |

## Deliberate exclusions and risks

Comments are not executable. No alternate CLI, adapter, file-record, or date
path exists. Optimizer outputs can be sensitive to numerical order; compare rendered bytes, not a tolerance.
