# Categorical OLS predictors

## Identity and role

Wave 2 batch 04; standalone `examples/stats_glm_factors_test.bas` → `org.gbasic.migration.examples.StatsGlmFactorsTest`. Sort observed categories, omit the first level in treatment coding; compare an additive fit with a fit including both x1-by-factor interactions. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_glm_factors_test.bas:6–7,35`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 7. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. Library order is reference, then B and C indicator columns for the A/B/C fixture; fits have intercept at coefficient index 0. Interaction multiplies corresponding numeric values, not labels.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_glm_factors_test.bas:9` | On reaching this statement | `x1: 60 exact decimal predictor values; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_glm_factors_test.bas:10` | On reaching this statement | `g: 60 strings in {A,B,C}; copy every literal at the cited source line.` | Bind a local value. |
| R03 | `examples/stats_glm_factors_test.bas:11` | On reaching this statement | `y: 60 exact decimal responses aligned with predictors; copy every literal at the cited source line.` | Bind a local value. |
| R04 | `examples/stats_glm_factors_test.bas:14` | On reaching this statement | `d = stats.dummy_code(g)` → `stdlib/stats.bas:1810` | Bind a local value. |
| R05 | `examples/stats_glm_factors_test.bas:15` | On reaching this statement | `print("levels " + d.levels[0] + " " + d.levels[1] + " " + d.levels[2] + " ref " + d.reference)` | Emit golden line 1. |
| R06 | `examples/stats_glm_factors_test.bas:19` | On reaching this statement | `m = stats.ols(y, [x1, d.columns[0], d.columns[1]])` → `stdlib/stats.bas:606` | Bind a local value. |
| R07 | `examples/stats_glm_factors_test.bas:20` | On reaching this statement | `print("main b " + string(round(m.coefficients[0], 4)) + " x1 " + string(round(m.coefficients[1], 4)) + " B " + string(round(m.coefficients[2], 4)) + " C " + string(round(m.coefficients[3], 4)))` | Emit golden line 2. |
| R08 | `examples/stats_glm_factors_test.bas:21` | On reaching this statement | `print("main r2 " + string(round(m.r_squared, 4)))` | Emit golden line 3. |
| R09 | `examples/stats_glm_factors_test.bas:26` | On reaching this statement | `xB = stats.interaction(x1, d.columns[0])` → `stdlib/stats.bas:1850` | Bind a local value. |
| R10 | `examples/stats_glm_factors_test.bas:27` | On reaching this statement | `xC = stats.interaction(x1, d.columns[1])` → `stdlib/stats.bas:1850` | Bind a local value. |
| R11 | `examples/stats_glm_factors_test.bas:28` | On reaching this statement | `mi = stats.ols(y, [x1, d.columns[0], d.columns[1], xB, xC])` → `stdlib/stats.bas:606` | Bind a local value. |
| R12 | `examples/stats_glm_factors_test.bas:29` | On reaching this statement | `print("intr b " + string(round(mi.coefficients[0], 4)) + " x1 " + string(round(mi.coefficients[1], 4)) + " B " + string(round(mi.coefficients[2], 4)) + " C " + string(round(mi.coefficients[3], 4)))` | Emit golden line 4. |
| R13 | `examples/stats_glm_factors_test.bas:30` | On reaching this statement | `print("intr x1B " + string(round(mi.coefficients[4], 4)) + " x1C " + string(round(mi.coefficients[5], 4)) + " r2 " + string(round(mi.r_squared, 4)))` | Emit golden line 5. |
| R14 | `examples/stats_glm_factors_test.bas:33` | On reaching this statement | `print("guard_dummy " + string(stats.dummy_code(["A", "A"])))` → `stdlib/stats.bas:1810` | Emit golden line 6. Result is the literal `unknown`, not an error. |
| R15 | `examples/stats_glm_factors_test.bas:34` | On reaching this statement | `print("guard_intr " + string(stats.interaction([1, 2], [1])))` → `stdlib/stats.bas:1850` | Emit golden line 7. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. Fewer than two distinct labels and unequal interaction lengths return unknown (stdlib/stats.bas:1810–1826,1850–1854). The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_glm_factors_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R05 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R07 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R08 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R12 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R13 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R14 | Fixed data and arguments in the cited rule | Emit golden line 6. Result is the literal `unknown`, not an error. |
| V07 | R15 | Fixed data and arguments in the cited rule | Emit golden line 7. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
