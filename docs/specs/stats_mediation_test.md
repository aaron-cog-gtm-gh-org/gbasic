# Mediation and moderated slopes

## Identity and role

Wave 2 batch 04; standalone `examples/stats_mediation_test.bas` → `org.gbasic.migration.examples.StatsMediationTest`. OLS paths a, b, direct and total effects; indirect a×b and indirect/total proportion, bootstrap percentile interval, then simple slopes of x by w. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_mediation_test.bas:6–7,36`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 7. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. The other observable process effect is reseeding/consuming the shared statistics RNG.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. `seed(42)` resets the process RNG, then 2,000 resamples consume draws; the guard prints `unknown` without drawing. Slopes use mean(w) and sample SD(w) with n−1 divisor, evaluated in low/mid/high order.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_mediation_test.bas:9` | On reaching this statement | `x: 80 exact decimal x predictor values; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_mediation_test.bas:10` | On reaching this statement | `m: 80 exact decimal mediator values; copy every literal at the cited source line.` | Bind a local value. |
| R03 | `examples/stats_mediation_test.bas:11` | On reaching this statement | `y: 80 exact decimal mediation outcomes; copy every literal at the cited source line.` | Bind a local value. |
| R04 | `examples/stats_mediation_test.bas:12` | On reaching this statement | `w: 80 exact decimal moderator values; copy every literal at the cited source line.` | Bind a local value. |
| R05 | `examples/stats_mediation_test.bas:13` | On reaching this statement | `yw: 80 exact decimal moderation outcomes; copy every literal at the cited source line.` | Bind a local value. |
| R06 | `examples/stats_mediation_test.bas:17` | On reaching this statement | `seed(42)` | Reset native statistical RNG; no output. |
| R07 | `examples/stats_mediation_test.bas:18` | On reaching this statement | `med = stats.mediation(y, x, m, 2000)` → `stdlib/stats.bas:2146` | Bind a local value. |
| R08 | `examples/stats_mediation_test.bas:19` | On reaching this statement | `print("med a " + string(round(med.a, 5)) + " b " + string(round(med.b, 5)))` | Emit golden line 1. |
| R09 | `examples/stats_mediation_test.bas:20` | On reaching this statement | `print("med cdir " + string(round(med.c_direct, 5)) + " ctot " + string(round(med.c_total, 5)))` | Emit golden line 2. |
| R10 | `examples/stats_mediation_test.bas:21` | On reaching this statement | `print("med indirect " + string(round(med.indirect, 5)) + " prop " + string(round(med.prop_mediated, 5)))` | Emit golden line 3. |
| R11 | `examples/stats_mediation_test.bas:22` | On reaching this statement | `print("med ci " + string(round(med.boot_low, 4)) + " " + string(round(med.boot_high, 4)))` | Emit golden line 4. |
| R12 | `examples/stats_mediation_test.bas:26` | On reaching this statement | `mw = mean(w)` | Bind a local value. |
| R13 | `examples/stats_mediation_test.bas:27` | On reaching this statement | `sw = stdev(w)` | Bind a local value. |
| R14 | `examples/stats_mediation_test.bas:28` | On reaching this statement | `ss = stats.simple_slopes(yw, x, w, [mw - sw, mw, mw + sw])` → `stdlib/stats.bas:2104` | Bind a local value. |
| R15 | `examples/stats_mediation_test.bas:29` | On reaching this statement | `print("mod intr " + string(round(ss.interaction_coef, 5)) + " p " + string(round(ss.interaction_p, 5)))` | Emit golden line 5. |
| R16 | `examples/stats_mediation_test.bas:30` | On reaching this statement | `print("mod lo w " + string(round(ss.slopes[0].w, 4)) + " slope " + string(round(ss.slopes[0].slope, 5)) + " se " + string(round(ss.slopes[0].se, 5)))` | Emit golden line 6. |
| R17 | `examples/stats_mediation_test.bas:31` | On reaching this statement | `print("mod mid slope " + string(round(ss.slopes[1].slope, 5)) + " se " + string(round(ss.slopes[1].se, 5)))` | Emit golden line 7. |
| R18 | `examples/stats_mediation_test.bas:32` | On reaching this statement | `print("mod hi slope " + string(round(ss.slopes[2].slope, 5)) + " se " + string(round(ss.slopes[2].se, 5)))` | Emit golden line 8. |
| R19 | `examples/stats_mediation_test.bas:35` | On reaching this statement | `print("guard_med " + string(stats.mediation([1, 2], [1, 2], [1, 2], 10)))` → `stdlib/stats.bas:2146` | Emit golden line 9. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. Two observations are rejected before regression or RNG use (stdlib/stats.bas:2146–2150). Bootstrap uses joint resampling of all three columns; successful indirect effects are sorted and indexed by floor(0.025×(n−1)) and floor(0.975×(n−1)) (stdlib/stats.bas:2167–2197). The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_mediation_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R08 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R09 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R10 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R11 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R15 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R16 | Fixed data and arguments in the cited rule | Emit golden line 6. |
| V07 | R17 | Fixed data and arguments in the cited rule | Emit golden line 7. |
| V08 | R18 | Fixed data and arguments in the cited rule | Emit golden line 8. |
| V09 | R19 | Fixed data and arguments in the cited rule | Emit golden line 9. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
