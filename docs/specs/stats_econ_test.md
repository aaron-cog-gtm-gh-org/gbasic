# Econometric diagnostics and finance metrics

## Identity and role

Wave 2 batch 04; standalone `examples/stats_econ_test.bas` → `org.gbasic.migration.examples.StatsEconTest`. Two ADF trend cases (`c` intercept; `ct` intercept + linear trend), residual autocorrelation and ARCH, OLS with a column-array design, heteroskedasticity and HAC, simple returns and risk metrics, and CAPM. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_econ_test.bas:5–6,49`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 6. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. The selected VaR mode is a literal, first `historical` then `normal`. Report the signed drawdown and an unrounded zero-based trough. The return annualization count is exact integer 252.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_econ_test.bas:9` | On reaching this statement | `x: 25 exact decimals, fixed price-like sequence; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_econ_test.bas:10` | On reaching this statement | `ad = stats.adf_test(x, 1, "c")` → `stdlib/stats.bas:6823` | Bind a local value. |
| R03 | `examples/stats_econ_test.bas:11` | On reaching this statement | `print("adf_c stat " + string(round(ad.statistic, 4)) + " p " + string(round(ad.p_value, 4)) + " crit5 " + string(round(ad.crit_5, 3)))` | Emit golden line 1. |
| R04 | `examples/stats_econ_test.bas:12` | On reaching this statement | `adct = stats.adf_test(x, 1, "ct")` → `stdlib/stats.bas:6823` | Bind a local value. |
| R05 | `examples/stats_econ_test.bas:13` | On reaching this statement | `print("adf_ct stat " + string(round(adct.statistic, 4)) + " p " + string(round(adct.p_value, 5)))` | Emit golden line 2. |
| R06 | `examples/stats_econ_test.bas:16` | On reaching this statement | `e: 20 exact decimal residuals; copy every literal at the cited source line.` | Bind a local value. |
| R07 | `examples/stats_econ_test.bas:17` | On reaching this statement | `lb = stats.ljung_box(e, 4)` → `stdlib/stats.bas:6628` | Bind a local value. |
| R08 | `examples/stats_econ_test.bas:18` | On reaching this statement | `print("ljung_box Q " + string(round(lb.statistic, 3)) + " p " + string(round(lb.p_value, 6)))` | Emit golden line 3. |
| R09 | `examples/stats_econ_test.bas:19` | On reaching this statement | `print("durbin_watson " + string(round(stats.durbin_watson(e), 4)))` → `stdlib/stats.bas:6604` | Emit golden line 4. |
| R10 | `examples/stats_econ_test.bas:20` | On reaching this statement | `al = stats.arch_lm(e, 2)` → `stdlib/stats.bas:6654` | Bind a local value. |
| R11 | `examples/stats_econ_test.bas:21` | On reaching this statement | `print("arch_lm stat " + string(round(al.statistic, 4)) + " p " + string(round(al.p_value, 4)))` | Emit golden line 5. |
| R12 | `examples/stats_econ_test.bas:24` | On reaching this statement | `yy: 16 exact decimal responses; copy every literal at the cited source line.` | Bind a local value. |
| R13 | `examples/stats_econ_test.bas:25` | On reaching this statement | `xx: 16 exact decimal predictor values; copy every literal at the cited source line.` | Bind a local value. |
| R14 | `examples/stats_econ_test.bas:26` | On reaching this statement | `reg = stats.ols(yy, [xx])` → `stdlib/stats.bas:606` | Bind a local value. |
| R15 | `examples/stats_econ_test.bas:27` | On reaching this statement | `bp = stats.breusch_pagan(reg.residuals, [xx])` → `stdlib/stats.bas:6708` | Bind a local value. |
| R16 | `examples/stats_econ_test.bas:28` | On reaching this statement | `print("breusch_pagan stat " + string(round(bp.statistic, 4)) + " p " + string(round(bp.p_value, 4)))` | Emit golden line 6. |
| R17 | `examples/stats_econ_test.bas:29` | On reaching this statement | `nw = stats.newey_west(yy, [xx], 2)` → `stdlib/stats.bas:6878` | Bind a local value. |
| R18 | `examples/stats_econ_test.bas:30` | On reaching this statement | `print("newey_west b1 " + string(round(nw.coefficients[1], 4)) + " se1 " + string(round(nw.std_errors[1], 4)))` | Emit golden line 7. |
| R19 | `examples/stats_econ_test.bas:33` | On reaching this statement | `prices: 12 exact decimal prices; copy every literal at the cited source line.` | Bind a local value. |
| R20 | `examples/stats_econ_test.bas:34` | On reaching this statement | `sr = stats.simple_returns(prices)` → `stdlib/stats.bas:6970` | Bind a local value. |
| R21 | `examples/stats_econ_test.bas:35` | On reaching this statement | `print("cumret " + string(round(stats.cumulative_return(sr), 4)))` → `stdlib/stats.bas:7010` | Emit golden line 8. |
| R22 | `examples/stats_econ_test.bas:36` | On reaching this statement | `print("sharpe " + string(round(stats.sharpe_ratio(sr, 0.0, 252), 3)))` → `stdlib/stats.bas:7027` | Emit golden line 9. |
| R23 | `examples/stats_econ_test.bas:37` | On reaching this statement | `print("sortino " + string(round(stats.sortino_ratio(sr, 0.0, 252), 3)))` → `stdlib/stats.bas:7048` | Emit golden line 10. |
| R24 | `examples/stats_econ_test.bas:38` | On reaching this statement | `md = stats.max_drawdown(prices)` → `stdlib/stats.bas:7074` | Bind a local value. |
| R25 | `examples/stats_econ_test.bas:39` | On reaching this statement | `print("maxdd " + string(round(md.max_drawdown, 4)) + " trough " + string(md.trough))` | Emit golden line 11. |
| R26 | `examples/stats_econ_test.bas:40` | On reaching this statement | `print("var_hist " + string(round(stats.value_at_risk(sr, 0.05, "historical"), 4)))` → `stdlib/stats.bas:7106` | Emit golden line 12. |
| R27 | `examples/stats_econ_test.bas:41` | On reaching this statement | `print("var_norm " + string(round(stats.value_at_risk(sr, 0.05, "normal"), 4)))` → `stdlib/stats.bas:7106` | Emit golden line 13. |
| R28 | `examples/stats_econ_test.bas:42` | On reaching this statement | `print("cvar " + string(round(stats.cvar(sr, 0.25), 4)))` → `stdlib/stats.bas:7129` | Emit golden line 14. |
| R29 | `examples/stats_econ_test.bas:45` | On reaching this statement | `asset: 12 exact decimal asset returns; copy every literal at the cited source line.` | Bind a local value. |
| R30 | `examples/stats_econ_test.bas:46` | On reaching this statement | `mkt: 12 exact decimal market returns; copy every literal at the cited source line.` | Bind a local value. |
| R31 | `examples/stats_econ_test.bas:47` | On reaching this statement | `cp = stats.capm(asset, mkt, 0.001)` → `stdlib/stats.bas:7162` | Bind a local value. |
| R32 | `examples/stats_econ_test.bas:48` | On reaching this statement | `print("capm alpha " + string(round(cp.alpha, 5)) + " beta " + string(round(cp.beta, 4)) + " r2 " + string(round(cp.r_squared, 4)))` | Emit golden line 15. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. ADF negative lags or too few observations can return `unknown` (stdlib/stats.bas:6823–6833); both supplied inputs are valid and the script does not print any refusal. The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_econ_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R03 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R05 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R08 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R09 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R11 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R16 | Fixed data and arguments in the cited rule | Emit golden line 6. |
| V07 | R18 | Fixed data and arguments in the cited rule | Emit golden line 7. |
| V08 | R21 | Fixed data and arguments in the cited rule | Emit golden line 8. |
| V09 | R22 | Fixed data and arguments in the cited rule | Emit golden line 9. |
| V10 | R23 | Fixed data and arguments in the cited rule | Emit golden line 10. |
| V11 | R25 | Fixed data and arguments in the cited rule | Emit golden line 11. |
| V12 | R26 | Fixed data and arguments in the cited rule | Emit golden line 12. |
| V13 | R27 | Fixed data and arguments in the cited rule | Emit golden line 13. |
| V14 | R28 | Fixed data and arguments in the cited rule | Emit golden line 14. |
| V15 | R32 | Fixed data and arguments in the cited rule | Emit golden line 15. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
