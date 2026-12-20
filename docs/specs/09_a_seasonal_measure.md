# 09 — A seasonal measure

## Identity and contract
Wave 3-02, standalone `examples/automation_lab/09_a_seasonal_measure.bas:1–27`. No inputs, channels, layout files, or session state; only UTF-8/LF stdout. Explicit default of the first comparison is siblings; the permutation runs inherit Insight defaults (200 draws, seed 1, alpha .05, max causes and repetitions 1). No explicit error handling.

## Rules
Line numbers refer to `examples/automation_lab/09_a_seasonal_measure.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 09-R1 | 26–84,95–101 | A/B use dec→jan period_over_period, C/D prior_jan→jan versus_last_year, E/F same year-over-year with siblings_permuted. Plant only B/C/E. Print blank line, 66 equals, tag/em dash/text, equals before each; then the literal measured conclusion. |
| 09-R2 | 86–93,103–110 | Frame plus Insight spec: revenue, period, string baseline/current, ordered region/category dimensions, supplied comparison and null as above. |
| 09-R3 | 113–134 | Report rounded observation (0, percentage 1), net t (2), cell count, signs and exact down/up counts with p (5); shares reported or withheld with reason; width and leader z (2), leader separated by ` / `, and strength YES/no. |
| 09-R4 | 142–170 | Best starts at contributor 0, replaced on strictly greater |z|; count all clearing; scan independently for West/Grocery, with one-based rank by mover order. Missing watched cell starts at rank 0 and z unknown; fixed data always contains it. |
| 09-R5 | 182–218 | Iterate regions Northeast, Southeast, Midwest, West; categories Toys, Electronics, Apparel, Grocery, Home, Outdoor; periods prior_dec/prior_jan/dec/jan; days 1–20. Seed 83, index ri×100000+ci×10000+pi×100+d; base level 900+ri×120+ci×40; multiply by exact seasonal index and by 1.03 only for current-year periods. Sigma .35; multiply binary64 result by .55 only for planted West/Grocery/jan. Produce 1920 ordered region/category/period strings + binary64 revenue rows. |
| 09-R6 | 222–258 | December means dec or prior_dec; row pairs Dec/other: Toys 3/.5, Electronics 2/.7, Apparel 1.4/.9, Grocery 1.15/1, Home 1.1/1, otherwise .6/.5. Preserve integer versus decimal kinds in the exact multiplier. |

## Calls and vectors
Loads `stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`; no dependency on month, wall clock or calendar settings. No expected warning/refusal for fixed runs.

| Vector | Rules | Oracle |
|---|---|---|
| 09-V1 | R1–R6 | All six sections in same-stem .out; period-over-period both withheld, year-over-year planted clears in both nulls, quiet clears only under analytic siblings. |
| 09-V2 | R5–R6 | Same data into differing comparisons; paired planted and quiet draws differ only for 20 West/Grocery/jan rows. Check both period branches for every seasonal multiplier and its kind. |
