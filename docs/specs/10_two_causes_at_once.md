# 10 — Two causes at once

## Identity and contract
Wave 3-02 standalone `examples/automation_lab/10_two_causes_at_once.bas:1–19`. No args, stdin, files, globals or external side effects. Output uses UTF-8/LF; native refusal is caught and printed in the report, not a nonzero exit.

## Rules
Line numbers refer to `examples/automation_lab/10_two_causes_at_once.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 10-R1 | 21–36,118–138 | For others 0,1,2,4 use siblings, max_causes=1, draws=200. Search contributors for Northeast/Outdoor, return first or nothing (present in fixed inputs). Print others, watched change, null mean/sd, and z rounded 0/0/0/2 with widths 6/14/9/7/4, then FOUND or nothing by clears. |
| 10-R2 | 38–57,141–161 | Compare others/max_causes (1,2),(2,3),(4,5), with siblings_permuted and 200 draws. Report watched z and threshold rounded 2, padded 9; exact others and max_causes padded 6/10; same clears verdict. Pad by adding spaces until minimum width. |
| 10-R3 | 59–70 | Scoped on error goto next for look(2,3,"siblings",200), then conditionally print two spaces plus error.message and clear it; restore stop mode. Trimming with analytic siblings is intentionally refused by Insight; no diagnostic on stderr for caught refusal. |
| 10-R4 | 72–107,109–116 | Print fixed closing interpretation. Spec uses revenue/period, integer 0/1, region/category, period_over_period, explicit null/max_causes/draws; alpha/repetitions/seed implicit. |
| 10-R5 | 168–200 | Four standard regions × ordered Outdoor, Apparel, Home, Grocery, Electronics, Toys × days 1–30 × integer periods 0,1. Seed 4242; ri×100000+ci×10000+d×10+p; median 1000, sigma .5. Northeast/Outdoor always broken plus first others in [Southeast/Apparel, Midwest/Home, West/Grocery, Southeast/Toys, Midwest/Electronics]. Apply .25 in period 1 only if broken. Return frame of 1440 rows (region/category strings, integer period, binary64 revenue). |

## Calls and vectors
Loads `stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`. Native emits a [2102] note on stderr at `examples/automation_lab/10_two_causes_at_once.bas:141:1`: local `compare` shares a built-in name. The caught refusal is code 2000 at `stdlib/insight.bas:250:13` and adds only the caught message to stdout. Caller-supplied others is an internal integer, not an argv contract.

| Vector | Rules | Oracle |
|---|---|---|
| 10-V1 | R1–R5 | Same-stem .out: watched change −25728 in all four runs, clears first two; trimmed z about −5.5, threshold reaches 6.46 on last run so it stops clearing. |
| 10-V2 | R3 | Native/Java refusal for 2,3,siblings,200; compare structured diagnostic and caught stdout, zero exit and no added stderr for the refusal. |
| 10-V3 | R2–R4 | Helper probes: max_causes=2147483648 refuses before calibration at `stdlib/insight.bas:235:13`; 199 permutation draws refuses at `stdlib/insight.bas:278:17`; fixed 200 is accepted. |
