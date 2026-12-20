# Balanced and repeated experimental design

## Identity and role

Wave 2 batch 04; standalone `examples/stats_expdesign_test.bas` → `org.gbasic.migration.examples.StatsExpdesignTest`. Two-way balanced ANOVA, repeated-measures ANOVA, Friedman tie correction and ordered Tukey comparisons. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_expdesign_test.bas:6–7,39`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 7. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. Tukey iteration is the sole local conditional control flow: i runs from zero through len(tk)-1, accessing and emitting one record each pass, then exits. No sorting/reordering in the caller.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_expdesign_test.bas:10` | On reaching this statement | `cells: 2 × 3 × 3 array of exact integers, A × B × replicate; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_expdesign_test.bas:11` | On reaching this statement | `aw = stats.anova_twoway(cells)` → `stdlib/stats.bas:4605` | Bind a local value. |
| R03 | `examples/stats_expdesign_test.bas:12` | On reaching this statement | `print("twoway A f " + string(round(aw.a.statistic, 6)) + " p " + string(round(aw.a.p_value, 6)))` | Emit golden line 1. |
| R04 | `examples/stats_expdesign_test.bas:13` | On reaching this statement | `print("twoway B f " + string(round(aw.b.statistic, 6)) + " p " + string(round(aw.b.p_value, 6)))` | Emit golden line 2. |
| R05 | `examples/stats_expdesign_test.bas:14` | On reaching this statement | `print("twoway AB f " + string(round(aw.interaction.statistic, 6)) + " p " + string(round(aw.interaction.p_value, 6)))` | Emit golden line 3. |
| R06 | `examples/stats_expdesign_test.bas:17` | On reaching this statement | `rm: 5 × 3 array of exact integers, subject × condition; second row includes a tie; copy every literal at the cited source line.` | Bind a local value. |
| R07 | `examples/stats_expdesign_test.bas:18` | On reaching this statement | `ra = stats.anova_repeated(rm)` → `stdlib/stats.bas:4742` | Bind a local value. |
| R08 | `examples/stats_expdesign_test.bas:19` | On reaching this statement | `print("rm f " + string(round(ra.statistic, 6)) + " df1 " + string(ra.df1) + " df2 " + string(ra.df2) + " p " + string(round(ra.p_value, 6)) + " peta " + string(round(ra.partial_eta2, 6)))` | Emit golden line 4. |
| R09 | `examples/stats_expdesign_test.bas:22` | On reaching this statement | `fr = stats.friedman(rm)` → `stdlib/stats.bas:4822` | Bind a local value. |
| R10 | `examples/stats_expdesign_test.bas:23` | On reaching this statement | `print("friedman stat " + string(round(fr.statistic, 6)) + " df " + string(fr.df) + " p " + string(round(fr.p_value, 6)))` | Emit golden line 5. |
| R11 | `examples/stats_expdesign_test.bas:26` | On reaching this statement | `groups: 3 groups, each with 5 exact integers; copy every literal at the cited source line.` | Bind a local value. |
| R12 | `examples/stats_expdesign_test.bas:27` | On reaching this statement | `tk = stats.tukey_hsd(groups)` → `stdlib/stats.bas:4868` | Bind a local value. |
| R13 | `examples/stats_expdesign_test.bas:28` | On reaching this statement | `i = 0` | Bind a local value. |
| R14 | `examples/stats_expdesign_test.bas:29` | Continue only when i < len(tk) | `while i < len(tk)` | Enter row body or stop iterating and proceed to guards. |
| R15 | `examples/stats_expdesign_test.bas:30` | Within each Tukey iteration | `row = tk[i]` | Bind a local value. |
| R16 | `examples/stats_expdesign_test.bas:31` | Within each Tukey iteration | `print("tukey " + string(row.group1) + "-" + string(row.group2) + " md " + string(round(row.mean_diff, 6)) + " padj " + string(round(row.p_adj, 6)) + " ci " + string(round(row.ci_low, 6)) + " " + string(round(row.ci_high, 6)) + " reject " + string(row.reject))` | Emit output rows 6–8, one per pair. |
| R17 | `examples/stats_expdesign_test.bas:32` | Within each Tukey iteration | `i = i + 1` | Bind a local value. |
| R18 | `examples/stats_expdesign_test.bas:33` | On reaching this statement | `end while` | Return to the loop condition. |
| R19 | `examples/stats_expdesign_test.bas:36` | On reaching this statement | `print("guard_twoway " + string(stats.anova_twoway([ [ [1, 2], [3, 4] ] ])))` → `stdlib/stats.bas:4605` | Emit golden line 9. Result is the literal `unknown`, not an error. |
| R20 | `examples/stats_expdesign_test.bas:37` | On reaching this statement | `print("guard_rm " + string(stats.anova_repeated([ [1, 2, 3] ])))` → `stdlib/stats.bas:4742` | Emit golden line 10. Result is the literal `unknown`, not an error. |
| R21 | `examples/stats_expdesign_test.bas:38` | On reaching this statement | `print("guard_tukey " + string(stats.tukey_hsd([ [1, 2, 3] ])))` → `stdlib/stats.bas:4868` | Emit golden line 11. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. The one-A-level, one-subject and one-group inputs reach the first size refusal of each callee (stdlib/stats.bas:4605–4609, 4742–4746, 4868–4872). `unknown` is a value, not a warning or error. The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_expdesign_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R03 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R04 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R05 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R08 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R10 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R16 | Three groups in source order: pairs 0-1, 0-2, 1-2 | Emit output rows 6–8, one per pair. |
| V07 | R19 | Fixed data and arguments in the cited rule | Emit golden line 9. Result is the literal `unknown`, not an error. |
| V08 | R20 | Fixed data and arguments in the cited rule | Emit golden line 10. Result is the literal `unknown`, not an error. |
| V09 | R21 | Fixed data and arguments in the cited rule | Emit golden line 11. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
