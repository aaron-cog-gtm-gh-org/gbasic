# Normal density, CDF, inverse and standardization

## Identity and role

Wave 2 batch 04; standalone `examples/stats_normal_test.bas` → `org.gbasic.migration.examples.StatsNormalTest`. Standard-normal landmarks, inverse(CDF(1.3)), then a location/scale example with mean 100 and sigma 15. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_normal_test.bas:3–4,26`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 4. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. Functions have explicit location and scale; no implicit defaults. Standardization divides x−mu by sigma; the distribution functions return binary64 values, not exact decimal approximations.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_normal_test.bas:7` | On reaching this statement | `print("pdf0 " + string(round(stats.normal_pdf(0, 0, 1), 9)))` → `stdlib/stats.bas:93` | Emit golden line 1. |
| R02 | `examples/stats_normal_test.bas:8` | On reaching this statement | `print("cdf0 " + string(round(stats.normal_cdf(0, 0, 1), 9)))` → `stdlib/stats.bas:102` | Emit golden line 2. |
| R03 | `examples/stats_normal_test.bas:9` | On reaching this statement | `print("cdf1 " + string(round(stats.normal_cdf(1, 0, 1), 9)))` → `stdlib/stats.bas:102` | Emit golden line 3. |
| R04 | `examples/stats_normal_test.bas:10` | On reaching this statement | `print("cdf196 " + string(round(stats.normal_cdf(1.959963985, 0, 1), 6)))` → `stdlib/stats.bas:102` | Emit golden line 4. |
| R05 | `examples/stats_normal_test.bas:11` | On reaching this statement | `print("q975 " + string(round(stats.normal_quantile(0.975, 0, 1), 6)))` → `stdlib/stats.bas:110` | Emit golden line 5. |
| R06 | `examples/stats_normal_test.bas:12` | On reaching this statement | `print("q500 " + string(round(stats.normal_quantile(0.5, 0, 1), 9)))` → `stdlib/stats.bas:110` | Emit golden line 6. |
| R07 | `examples/stats_normal_test.bas:13` | On reaching this statement | `print("q025 " + string(round(stats.normal_quantile(0.025, 0, 1), 6)))` → `stdlib/stats.bas:110` | Emit golden line 7. |
| R08 | `examples/stats_normal_test.bas:16` | On reaching this statement | `print("roundtrip " + string(round(stats.normal_quantile(stats.normal_cdf(1.3, 0, 1), 0, 1), 9)))` → `stdlib/stats.bas:110`, `stdlib/stats.bas:102` | Emit golden line 8. |
| R09 | `examples/stats_normal_test.bas:19` | On reaching this statement | `print("iq_cdf115 " + string(round(stats.normal_cdf(115, 100, 15), 9)))` → `stdlib/stats.bas:102` | Emit golden line 9. |
| R10 | `examples/stats_normal_test.bas:20` | On reaching this statement | `print("iq_q90 " + string(round(stats.normal_quantile(0.9, 100, 15), 6)))` → `stdlib/stats.bas:110` | Emit golden line 10. |
| R11 | `examples/stats_normal_test.bas:21` | On reaching this statement | `print("z115 " + string(round(stats.zscore(115, 100, 15), 9)))` → `stdlib/stats.bas:122` | Emit golden line 11. |
| R12 | `examples/stats_normal_test.bas:24` | On reaching this statement | `print("badsigma " + string(stats.normal_pdf(0, 0, 0)))` → `stdlib/stats.bas:93` | Emit golden line 12. Result is the literal `unknown`, not an error. |
| R13 | `examples/stats_normal_test.bas:25` | On reaching this statement | `print("badp " + string(stats.normal_quantile(1.5, 0, 1)))` → `stdlib/stats.bas:110` | Emit golden line 13. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. Nonpositive sigma returns unknown before arithmetic; invalid quantile probability returns unknown (stdlib/stats.bas:93–129). The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_normal_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R01 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R02 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R03 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R04 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R05 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R06 | Fixed data and arguments in the cited rule | Emit golden line 6. |
| V07 | R07 | Fixed data and arguments in the cited rule | Emit golden line 7. |
| V08 | R08 | Fixed data and arguments in the cited rule | Emit golden line 8. |
| V09 | R09 | Fixed data and arguments in the cited rule | Emit golden line 9. |
| V10 | R10 | Fixed data and arguments in the cited rule | Emit golden line 10. |
| V11 | R11 | Fixed data and arguments in the cited rule | Emit golden line 11. |
| V12 | R12 | Fixed data and arguments in the cited rule | Emit golden line 12. Result is the literal `unknown`, not an error. |
| V13 | R13 | Fixed data and arguments in the cited rule | Emit golden line 13. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
