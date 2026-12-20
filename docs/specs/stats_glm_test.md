# GLM reporting and family expansion

## Identity and role

Wave 2 batch 04; standalone `examples/stats_glm_test.bas` → `org.gbasic.migration.examples.StatsGlmTest`. Logistic reporting (pseudo-R², odds ratios, confidence intervals, average marginal effects), probit, NB2, proportional-odds ordinal and baseline-category multinomial models. The caller is the CLI; there are no gBASIC program-to-program calls.

## Entry contract

`examples/stats_glm_test.bas:6–7,70`: `demo(args)` receives the CLI argument array but never reads it. No stdin, runtime input, or defaults; all inputs are literals. Normal completion exits 0 with output only on stdout. Additional CLI arguments are ignored. There are no local traps, warning handlers, or source-level failure exits.

## Files, keys and records

The native entry point loads `../stdlib/stats.bas` relative to its source at line 7. Java calls the integrated `Stats` exports. No data files, writes, network, keys, or external artifacts. Record fields and zero-based indexes read below are the only result fields observed. No process state is intentionally changed except stdout.

## Precision and output

Integer tokens are exact integers and dotted tokens are exact decimals. Statistical divisions and transcendental results use binary64. `round(value, places)` is applied only where shown; `string` applies native scalar formatting (including trimmed zeroes, scientific notation when selected, lowercase booleans and `unknown`); concatenate the shown literal spacing and terminate each print with LF. Do not pad to the rounding precision. Use source predictor column order x1, x2. Odds ratio and coefficient interval use explicit level 0.95; report index 1. Probit marginal SEs use expected information. Ordinal coefficients omit the intercept and report cutpoints separately. Multinomial coefficient rows are the non-baseline categories.

## Business rules and branches

| Rule | Source | Trigger | Calculation or mutation | Observable result |
|---|---|---|---|---|
| R01 | `examples/stats_glm_test.bas:9` | On reaching this statement | `x1: 80 exact decimal x1 predictors; copy every literal at the cited source line.` | Bind a local value. |
| R02 | `examples/stats_glm_test.bas:10` | On reaching this statement | `x2: 80 exact decimal x2 predictors; copy every literal at the cited source line.` | Bind a local value. |
| R03 | `examples/stats_glm_test.bas:11` | On reaching this statement | `yb: 80 integer binary outcomes; copy every literal at the cited source line.` | Bind a local value. |
| R04 | `examples/stats_glm_test.bas:12` | On reaching this statement | `yc: 80 integer counts; copy every literal at the cited source line.` | Bind a local value. |
| R05 | `examples/stats_glm_test.bas:13` | On reaching this statement | `yo: 80 integer ordinal outcomes; copy every literal at the cited source line.` | Bind a local value. |
| R06 | `examples/stats_glm_test.bas:14` | On reaching this statement | `ym: 80 integer nominal outcomes; copy every literal at the cited source line.` | Bind a local value. |
| R07 | `examples/stats_glm_test.bas:18` | On reaching this statement | `lg = stats.logistic_regression(yb, [x1, x2])` → `stdlib/stats.bas:1479` | Bind a local value. |
| R08 | `examples/stats_glm_test.bas:19` | On reaching this statement | `print("logit prsq " + string(round(lg.pseudo_r2, 5)))` | Emit golden line 1. |
| R09 | `examples/stats_glm_test.bas:20` | On reaching this statement | `orr = stats.odds_ratios(lg, 0.95)` → `stdlib/stats.bas:1783` | Bind a local value. |
| R10 | `examples/stats_glm_test.bas:21` | On reaching this statement | `print("logit or1 " + string(round(orr[1].odds_ratio, 4)) + " ci " + string(round(orr[1].ci_low, 4)) + " " + string(round(orr[1].ci_high, 4)))` | Emit golden line 2. |
| R11 | `examples/stats_glm_test.bas:22` | On reaching this statement | `ci = stats.conf_int(lg, 0.95)` → `stdlib/stats.bas:1747` | Bind a local value. |
| R12 | `examples/stats_glm_test.bas:23` | On reaching this statement | `print("logit ci1 " + string(round(ci[1].low, 4)) + " " + string(round(ci[1].high, 4)))` | Emit golden line 3. |
| R13 | `examples/stats_glm_test.bas:26` | On reaching this statement | `me = stats.marginal_effects(lg, [x1, x2])` → `stdlib/stats.bas:2020` | Bind a local value. |
| R14 | `examples/stats_glm_test.bas:27` | On reaching this statement | `print("logit ame " + string(round(me.effects[0], 5)) + " " + string(round(me.effects[1], 5)) + " se " + string(round(me.std_errors[0], 5)) + " " + string(round(me.std_errors[1], 5)))` | Emit golden line 4. |
| R15 | `examples/stats_glm_test.bas:31` | On reaching this statement | `pb = stats.probit_regression(yb, [x1, x2])` → `stdlib/stats.bas:2251` | Bind a local value. |
| R16 | `examples/stats_glm_test.bas:32` | On reaching this statement | `print("probit b " + string(round(pb.coefficients[0], 4)) + " " + string(round(pb.coefficients[1], 4)) + " " + string(round(pb.coefficients[2], 4)))` | Emit golden line 5. |
| R17 | `examples/stats_glm_test.bas:33` | On reaching this statement | `print("probit se " + string(round(pb.std_errors[0], 4)) + " " + string(round(pb.std_errors[1], 4)) + " " + string(round(pb.std_errors[2], 4)))` | Emit golden line 6. |
| R18 | `examples/stats_glm_test.bas:34` | On reaching this statement | `print("probit ll " + string(round(pb.log_likelihood, 4)) + " aic " + string(round(pb.aic, 4)))` | Emit golden line 7. |
| R19 | `examples/stats_glm_test.bas:38` | On reaching this statement | `pme = stats.marginal_effects(pb, [x1, x2])` → `stdlib/stats.bas:2020` | Bind a local value. |
| R20 | `examples/stats_glm_test.bas:39` | On reaching this statement | `print("probit ame " + string(round(pme.effects[0], 5)) + " " + string(round(pme.effects[1], 5)) + " se " + string(round(pme.std_errors[0], 5)) + " " + string(round(pme.std_errors[1], 5)))` | Emit golden line 8. |
| R21 | `examples/stats_glm_test.bas:43` | On reaching this statement | `nb = stats.negbinom_regression(yc, [x1, x2])` → `stdlib/stats.bas:2434` | Bind a local value. |
| R22 | `examples/stats_glm_test.bas:44` | On reaching this statement | `print("negbin b " + string(round(nb.coefficients[0], 4)) + " " + string(round(nb.coefficients[1], 4)) + " " + string(round(nb.coefficients[2], 4)))` | Emit golden line 9. |
| R23 | `examples/stats_glm_test.bas:45` | On reaching this statement | `print("negbin se " + string(round(nb.std_errors[0], 4)) + " " + string(round(nb.std_errors[1], 4)) + " " + string(round(nb.std_errors[2], 4)))` | Emit golden line 10. |
| R24 | `examples/stats_glm_test.bas:46` | On reaching this statement | `print("negbin alpha " + string(round(nb.alpha, 4)) + " ll " + string(round(nb.log_likelihood, 4)) + " aic " + string(round(nb.aic, 4)))` | Emit golden line 11. |
| R25 | `examples/stats_glm_test.bas:51` | On reaching this statement | `orl = stats.ordinal_regression(yo, [x1, x2])` → `stdlib/stats.bas:2554` | Bind a local value. |
| R26 | `examples/stats_glm_test.bas:52` | On reaching this statement | `print("ordinal b " + string(round(orl.coefficients[0], 4)) + " " + string(round(orl.coefficients[1], 4)))` | Emit golden line 12. |
| R27 | `examples/stats_glm_test.bas:53` | On reaching this statement | `print("ordinal se " + string(round(orl.std_errors[0], 4)) + " " + string(round(orl.std_errors[1], 4)))` | Emit golden line 13. |
| R28 | `examples/stats_glm_test.bas:54` | On reaching this statement | `print("ordinal cuts " + string(round(orl.cutpoints[0], 4)) + " " + string(round(orl.cutpoints[1], 4)) + " ll " + string(round(orl.log_likelihood, 4)))` | Emit golden line 14. |
| R29 | `examples/stats_glm_test.bas:55` | On reaching this statement | `print("ordinal prsq " + string(round(orl.pseudo_r2, 5)))` | Emit golden line 15. |
| R30 | `examples/stats_glm_test.bas:60` | On reaching this statement | `mn = stats.multinomial_regression(ym, [x1, x2])` → `stdlib/stats.bas:2721` | Bind a local value. |
| R31 | `examples/stats_glm_test.bas:61` | On reaching this statement | `print("mnl cat1 " + string(round(mn.coefficients[0][0], 4)) + " " + string(round(mn.coefficients[0][1], 4)) + " " + string(round(mn.coefficients[0][2], 4)))` | Emit golden line 16. |
| R32 | `examples/stats_glm_test.bas:62` | On reaching this statement | `print("mnl cat2 " + string(round(mn.coefficients[1][0], 4)) + " " + string(round(mn.coefficients[1][1], 4)) + " " + string(round(mn.coefficients[1][2], 4)))` | Emit golden line 17. |
| R33 | `examples/stats_glm_test.bas:63` | On reaching this statement | `print("mnl se1 " + string(round(mn.std_errors[0][0], 4)) + " " + string(round(mn.std_errors[0][1], 4)) + " " + string(round(mn.std_errors[0][2], 4)))` | Emit golden line 18. |
| R34 | `examples/stats_glm_test.bas:64` | On reaching this statement | `print("mnl ll " + string(round(mn.log_likelihood, 4)) + " aic " + string(round(mn.aic, 4)))` | Emit golden line 19. |
| R35 | `examples/stats_glm_test.bas:65` | On reaching this statement | `print("mnl prsq " + string(round(mn.pseudo_r2, 5)))` | Emit golden line 20. |
| R36 | `examples/stats_glm_test.bas:68` | On reaching this statement | `print("guard_ord " + string(stats.ordinal_regression([0, 1], [])))` → `stdlib/stats.bas:2554` | Emit golden line 21. Result is the literal `unknown`, not an error. |
| R37 | `examples/stats_glm_test.bas:69` | On reaching this statement | `print("guard_mnl " + string(stats.multinomial_regression([0, 1], [[1, 2]])))` → `stdlib/stats.bas:2721` | Emit golden line 22. Result is the literal `unknown`, not an error. |

## External calls and error propagation

The stats calls bind or consume the results directly; no catch or retry intervenes. Ordinal with no predictor columns returns unknown (stdlib/stats.bas:2554–2565); multinomial with two outcome levels returns unknown (stdlib/stats.bas:2721–2734). The valid fixed fixtures do not exercise library failures other than the explicitly printed value refusals above.

## Test-vector seeds

Run the fixed standalone entry point, including each printed vector below, both without arguments and with an unused argument. Expected bytes are specified by the unchanged tracked [golden](../../examples/stats_glm_test.out); stderr is empty and exit is 0. No external fixtures are seeded.

| Vector | Rule | Input | Expected stdout |
|---|---|---|---|
| V01 | R08 | Fixed data and arguments in the cited rule | Emit golden line 1. |
| V02 | R10 | Fixed data and arguments in the cited rule | Emit golden line 2. |
| V03 | R12 | Fixed data and arguments in the cited rule | Emit golden line 3. |
| V04 | R14 | Fixed data and arguments in the cited rule | Emit golden line 4. |
| V05 | R16 | Fixed data and arguments in the cited rule | Emit golden line 5. |
| V06 | R17 | Fixed data and arguments in the cited rule | Emit golden line 6. |
| V07 | R18 | Fixed data and arguments in the cited rule | Emit golden line 7. |
| V08 | R20 | Fixed data and arguments in the cited rule | Emit golden line 8. |
| V09 | R22 | Fixed data and arguments in the cited rule | Emit golden line 9. |
| V10 | R23 | Fixed data and arguments in the cited rule | Emit golden line 10. |
| V11 | R24 | Fixed data and arguments in the cited rule | Emit golden line 11. |
| V12 | R26 | Fixed data and arguments in the cited rule | Emit golden line 12. |
| V13 | R27 | Fixed data and arguments in the cited rule | Emit golden line 13. |
| V14 | R28 | Fixed data and arguments in the cited rule | Emit golden line 14. |
| V15 | R29 | Fixed data and arguments in the cited rule | Emit golden line 15. |
| V16 | R31 | Fixed data and arguments in the cited rule | Emit golden line 16. |
| V17 | R32 | Fixed data and arguments in the cited rule | Emit golden line 17. |
| V18 | R33 | Fixed data and arguments in the cited rule | Emit golden line 18. |
| V19 | R34 | Fixed data and arguments in the cited rule | Emit golden line 19. |
| V20 | R35 | Fixed data and arguments in the cited rule | Emit golden line 20. |
| V21 | R36 | Fixed data and arguments in the cited rule | Emit golden line 21. Result is the literal `unknown`, not an error. |
| V22 | R37 | Fixed data and arguments in the cited rule | Emit golden line 22. Result is the literal `unknown`, not an error. |

## Open questions, dead code and risks

No unreachable executable statements, external adapters, or dynamic call targets. The surrounding comments are not executable; numerical reference packages named there are not runtime dependencies.
