# GARCH(1,1) volatility fit

## Identity and role

Wave 2 batch 04; standalone `examples/stats_garch_test.bas` → `org.gbasic.migration.examples.StatsGarchTest`. Fit a fixed sample with the library's constant-mean Gaussian likelihood optimizer; print fitted parameters, persistence and log-likelihood. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_garch_test.bas:7–8,20`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 8. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. The fixed decimal series is not randomly generated. Optimizer options and starting parameters belong to stats.garch_fit (stdlib/stats.bas:6544–6555).

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_garch_test.bas:10` | On reaching this statement | `r: 300 exact decimal observations, in source order; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_garch_test.bas:14` | On reaching this statement | `g = stats.garch_fit(r)` → `stdlib/stats.bas:6539` | Bind a local value. |
| R03 | `examples/stats_garch_test.bas:15` | On reaching this statement | `print("garch mu " + string(round(g.mu, 3)) + " omega " + string(round(g.omega, 3)) + " alpha " + string(round(g.alpha, 3)) + " beta " + string(round(g.beta, 3)))` | Emit golden line 1. |
| R04 | `examples/stats_garch_test.bas:16` | On reaching this statement | `print("garch persist " + string(round(g.persistence, 3)) + " llf " + string(round(g.llf, 2)))` | Emit golden line 2. |
| R05 | `examples/stats_garch_test.bas:19` | On reaching this statement | `print("guard " + string(stats.garch_fit([1, 2, 3])))` → `stdlib/stats.bas:6539` | Emit golden line 3. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. The 3-element probe is below the minimum length of 8 and returns unknown before starting the optimizer (stdlib/stats.bas:6539–6544). The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_garch_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R03 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R04 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R05 | Fixed data and arguments in the cited rule | Emit golden line 3. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
