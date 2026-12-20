# Inferential statistics

## Identity and role

Wave 2 batch 04; standalone `examples/stats_inference_test.bas` → `org.gbasic.migration.examples.StatsInferenceTest`. Hypothesis tests, effect size, confidence interval, one-way ANOVA, contingency tests, rank tests, multiple-comparison correction and logistic/Poisson fits. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_inference_test.bas:7–8,82`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 8. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. The t-test variants are one-sample, pooled, Welch and paired (pre minus post). Report Welch's fractional df rounded like its test statistic, but the other df fields without extra rounding. Keep p-adjustment outputs in input order.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_inference_test.bas:10` | On reaching this statement | `xs = [5.1, 4.9, 6.2, 5.7, 5.5, 6.1, 4.8, 5.9]` | Bind a local value. |
| R02 | `examples/stats_inference_test.bas:11` | On reaching this statement | `a = [23, 25, 21, 30, 28, 26]` | Bind a local value. |
| R03 | `examples/stats_inference_test.bas:12` | On reaching this statement | `b = [19, 22, 20, 18, 24, 21]` | Bind a local value. |
| R04 | `examples/stats_inference_test.bas:13` | On reaching this statement | `pre = [120, 118, 130, 125, 122]` | Bind a local value. |
| R05 | `examples/stats_inference_test.bas:14` | On reaching this statement | `post = [115, 116, 128, 119, 121]` | Bind a local value. |
| R06 | `examples/stats_inference_test.bas:15` | On reaching this statement | `g1 = [1, 2, 3, 4, 5, 6]` | Bind a local value. |
| R07 | `examples/stats_inference_test.bas:16` | On reaching this statement | `g2 = [2, 4, 6, 8, 10, 12]` | Bind a local value. |
| R08 | `examples/stats_inference_test.bas:17` | On reaching this statement | `g3 = [1, 3, 5, 7, 9, 11]` | Bind a local value. |
| R09 | `examples/stats_inference_test.bas:20` | On reaching this statement | `r1 = stats.t_test_1sample(xs, 5.0)` → `stdlib/stats.bas:850` | Bind a local value. |
| R10 | `examples/stats_inference_test.bas:21` | On reaching this statement | `print("t1 stat " + string(round(r1.statistic, 6)) + " df " + string(r1.df) + " p " + string(round(r1.p_value, 6)))` | Emit golden line 1. |
| R11 | `examples/stats_inference_test.bas:22` | On reaching this statement | `r2 = stats.t_test_2sample(a, b)` → `stdlib/stats.bas:867` | Bind a local value. |
| R12 | `examples/stats_inference_test.bas:23` | On reaching this statement | `print("t2 stat " + string(round(r2.statistic, 6)) + " df " + string(r2.df) + " p " + string(round(r2.p_value, 6)))` | Emit golden line 2. |
| R13 | `examples/stats_inference_test.bas:24` | On reaching this statement | `r3 = stats.t_test_welch(a, b)` → `stdlib/stats.bas:893` | Bind a local value. |
| R14 | `examples/stats_inference_test.bas:25` | On reaching this statement | `print("welch stat " + string(round(r3.statistic, 6)) + " df " + string(round(r3.df, 6)) + " p " + string(round(r3.p_value, 6)))` | Emit golden line 3. |
| R15 | `examples/stats_inference_test.bas:26` | On reaching this statement | `r4 = stats.t_test_paired(pre, post)` → `stdlib/stats.bas:919` | Bind a local value. |
| R16 | `examples/stats_inference_test.bas:27` | On reaching this statement | `print("paired stat " + string(round(r4.statistic, 6)) + " df " + string(r4.df) + " p " + string(round(r4.p_value, 6)))` | Emit golden line 4. |
| R17 | `examples/stats_inference_test.bas:30` | On reaching this statement | `print("cohend " + string(round(stats.cohens_d(a, b), 6)))` → `stdlib/stats.bas:941` | Emit golden line 5. |
| R18 | `examples/stats_inference_test.bas:31` | On reaching this statement | `ci = stats.confidence_interval(xs, 0.95)` → `stdlib/stats.bas:831` | Bind a local value. |
| R19 | `examples/stats_inference_test.bas:32` | On reaching this statement | `print("ci mean " + string(round(ci.mean, 6)) + " lo " + string(round(ci.lower, 6)) + " hi " + string(round(ci.upper, 6)))` | Emit golden line 6. |
| R20 | `examples/stats_inference_test.bas:35` | On reaching this statement | `av = stats.anova_oneway([g1, g2, g3])` → `stdlib/stats.bas:958` | Bind a local value. |
| R21 | `examples/stats_inference_test.bas:36` | On reaching this statement | `print("anova F " + string(round(av.statistic, 6)) + " dfb " + string(av.df_between) + " dfw " + string(av.df_within) + " p " + string(round(av.p_value, 6)))` | Emit golden line 7. |
| R22 | `examples/stats_inference_test.bas:39` | On reaching this statement | `gof = stats.chi_square_gof([18, 22, 20, 25, 15], [20, 20, 20, 20, 20])` → `stdlib/stats.bas:1012` | Bind a local value. |
| R23 | `examples/stats_inference_test.bas:40` | On reaching this statement | `print("gof stat " + string(round(gof.statistic, 6)) + " df " + string(gof.df) + " p " + string(round(gof.p_value, 6)))` | Emit golden line 8. |
| R24 | `examples/stats_inference_test.bas:41` | On reaching this statement | `ind = stats.chi_square_independence([[10, 20, 30], [6, 9, 17]])` → `stdlib/stats.bas:1040` | Bind a local value. |
| R25 | `examples/stats_inference_test.bas:42` | On reaching this statement | `print("indep stat " + string(round(ind.statistic, 6)) + " df " + string(ind.df) + " p " + string(round(ind.p_value, 6)) + " e00 " + string(round(ind.expected[0][0], 6)))` | Emit golden line 9. |
| R26 | `examples/stats_inference_test.bas:45` | On reaching this statement | `mw = stats.mann_whitney(a, b)` → `stdlib/stats.bas:1170` | Bind a local value. |
| R27 | `examples/stats_inference_test.bas:46` | On reaching this statement | `print("mw U " + string(round(mw.u, 6)) + " p " + string(round(mw.p_value, 6)))` | Emit golden line 10. |
| R28 | `examples/stats_inference_test.bas:47` | On reaching this statement | `wil = stats.wilcoxon(pre, post)` → `stdlib/stats.bas:1216` | Bind a local value. |
| R29 | `examples/stats_inference_test.bas:48` | On reaching this statement | `print("wil stat " + string(round(wil.statistic, 6)) + " p " + string(round(wil.p_value, 6)))` | Emit golden line 11. |
| R30 | `examples/stats_inference_test.bas:49` | On reaching this statement | `kw = stats.kruskal_wallis([g1, g2, g3])` → `stdlib/stats.bas:1270` | Bind a local value. |
| R31 | `examples/stats_inference_test.bas:50` | On reaching this statement | `print("kw H " + string(round(kw.statistic, 6)) + " df " + string(kw.df) + " p " + string(round(kw.p_value, 6)))` | Emit golden line 12. |
| R32 | `examples/stats_inference_test.bas:53` | On reaching this statement | `pvals = [0.01, 0.04, 0.03, 0.005, 0.2]` | Bind a local value. |
| R33 | `examples/stats_inference_test.bas:54` | On reaching this statement | `bf = stats.bonferroni(pvals)` → `stdlib/stats.bas:1324` | Bind a local value. |
| R34 | `examples/stats_inference_test.bas:55` | On reaching this statement | `print("bonf " + string(round(bf[0], 6)) + " " + string(round(bf[1], 6)) + " " + string(round(bf[2], 6)) + " " + string(round(bf[3], 6)) + " " + string(round(bf[4], 6)))` | Emit golden line 13. |
| R35 | `examples/stats_inference_test.bas:56` | On reaching this statement | `bh = stats.benjamini_hochberg(pvals)` → `stdlib/stats.bas:1342` | Bind a local value. |
| R36 | `examples/stats_inference_test.bas:57` | On reaching this statement | `print("bh " + string(round(bh[0], 6)) + " " + string(round(bh[1], 6)) + " " + string(round(bh[2], 6)) + " " + string(round(bh[3], 6)) + " " + string(round(bh[4], 6)))` | Emit golden line 14. |
| R37 | `examples/stats_inference_test.bas:60` | On reaching this statement | `yl = [0, 0, 0, 1, 0, 1, 1, 1, 1, 1]` | Bind a local value. |
| R38 | `examples/stats_inference_test.bas:61` | On reaching this statement | `x1 = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]` | Bind a local value. |
| R39 | `examples/stats_inference_test.bas:62` | On reaching this statement | `lr = stats.logistic_regression(yl, x1)` → `stdlib/stats.bas:1479` | Bind a local value. |
| R40 | `examples/stats_inference_test.bas:63` | On reaching this statement | `print("logit coef " + string(round(lr.coefficients[0], 6)) + " " + string(round(lr.coefficients[1], 6)))` | Emit golden line 15. |
| R41 | `examples/stats_inference_test.bas:64` | On reaching this statement | `print("logit se " + string(round(lr.std_errors[0], 6)) + " " + string(round(lr.std_errors[1], 6)))` | Emit golden line 16. |
| R42 | `examples/stats_inference_test.bas:65` | On reaching this statement | `print("logit z " + string(round(lr.z_values[0], 6)) + " " + string(round(lr.z_values[1], 6)))` | Emit golden line 17. |
| R43 | `examples/stats_inference_test.bas:66` | On reaching this statement | `print("logit p " + string(round(lr.p_values[0], 6)) + " " + string(round(lr.p_values[1], 6)))` | Emit golden line 18. |
| R44 | `examples/stats_inference_test.bas:67` | On reaching this statement | `print("logit ll " + string(round(lr.log_likelihood, 6)) + " conv " + string(lr.converged))` | Emit golden line 19. |
| R45 | `examples/stats_inference_test.bas:70` | On reaching this statement | `yp = [1, 2, 1, 3, 4, 5, 4, 6, 7, 8]` | Bind a local value. |
| R46 | `examples/stats_inference_test.bas:71` | On reaching this statement | `xp = [1, 2, 3, 4, 5, 6, 7, 8, 9, 10]` | Bind a local value. |
| R47 | `examples/stats_inference_test.bas:72` | On reaching this statement | `pr = stats.poisson_regression(yp, xp)` → `stdlib/stats.bas:1571` | Bind a local value. |
| R48 | `examples/stats_inference_test.bas:73` | On reaching this statement | `print("pois coef " + string(round(pr.coefficients[0], 6)) + " " + string(round(pr.coefficients[1], 6)))` | Emit golden line 20. |
| R49 | `examples/stats_inference_test.bas:74` | On reaching this statement | `print("pois se " + string(round(pr.std_errors[0], 6)) + " " + string(round(pr.std_errors[1], 6)))` | Emit golden line 21. |
| R50 | `examples/stats_inference_test.bas:75` | On reaching this statement | `print("pois z " + string(round(pr.z_values[0], 6)) + " " + string(round(pr.z_values[1], 6)))` | Emit golden line 22. |
| R51 | `examples/stats_inference_test.bas:76` | On reaching this statement | `print("pois p " + string(round(pr.p_values[0], 6)) + " " + string(round(pr.p_values[1], 6)))` | Emit golden line 23. |
| R52 | `examples/stats_inference_test.bas:77` | On reaching this statement | `print("pois ll " + string(round(pr.log_likelihood, 6)) + " conv " + string(pr.converged))` | Emit golden line 24. |
| R53 | `examples/stats_inference_test.bas:80` | On reaching this statement | `print("guard_anova " + string(stats.anova_oneway([[1, 2, 3]])))` → `stdlib/stats.bas:958` | Emit golden line 25. Result is the literal `unknown`, not an error. |
| R54 | `examples/stats_inference_test.bas:81` | On reaching this statement | `print("guard_t " + string(stats.t_test_1sample([5], 0)))` → `stdlib/stats.bas:850` | Emit golden line 26. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. One group and one sample element return unknown (stdlib/stats.bas:958–962,850–854); one-sample zero standard error is another callee refusal, not reached by the example. The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_inference_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R10 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R12 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R14 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R16 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R17 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R19 | Fixed data and arguments in the cited rule | Emit golden line 6. |
| V07 | R21 | Fixed data and arguments in the cited rule | Emit golden line 7. |
| V08 | R23 | Fixed data and arguments in the cited rule | Emit golden line 8. |
| V09 | R25 | Fixed data and arguments in the cited rule | Emit golden line 9. |
| V10 | R27 | Fixed data and arguments in the cited rule | Emit golden line 10. |
| V11 | R29 | Fixed data and arguments in the cited rule | Emit golden line 11. |
| V12 | R31 | Fixed data and arguments in the cited rule | Emit golden line 12. |
| V13 | R34 | Fixed data and arguments in the cited rule | Emit golden line 13. |
| V14 | R36 | Fixed data and arguments in the cited rule | Emit golden line 14. |
| V15 | R40 | Fixed data and arguments in the cited rule | Emit golden line 15. |
| V16 | R41 | Fixed data and arguments in the cited rule | Emit golden line 16. |
| V17 | R42 | Fixed data and arguments in the cited rule | Emit golden line 17. |
| V18 | R43 | Fixed data and arguments in the cited rule | Emit golden line 18. |
| V19 | R44 | Fixed data and arguments in the cited rule | Emit golden line 19. |
| V20 | R48 | Fixed data and arguments in the cited rule | Emit golden line 20. |
| V21 | R49 | Fixed data and arguments in the cited rule | Emit golden line 21. |
| V22 | R50 | Fixed data and arguments in the cited rule | Emit golden line 22. |
| V23 | R51 | Fixed data and arguments in the cited rule | Emit golden line 23. |
| V24 | R52 | Fixed data and arguments in the cited rule | Emit golden line 24. |
| V25 | R53 | Fixed data and arguments in the cited rule | Emit golden line 25. Result is the literal `unknown`, not an error. |
| V26 | R54 | Fixed data and arguments in the cited rule | Emit golden line 26. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
