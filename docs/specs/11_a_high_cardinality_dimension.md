# 11 — A high-cardinality dimension

## Identity and contract
Wave 3-02 standalone `examples/automation_lab/11_a_high_cardinality_dimension.bas:1–18`. No arguments, stdin, IO layouts, files, environmental fields, external actions or designed diagnostic. Output is UTF-8/LF, exit zero for all three fixed cuts.

## Rules
Line numbers refer to `examples/automation_lab/11_a_high_cardinality_dimension.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 11-R1 | 19–42 | Print survey heading, build cuts 24/240/1200 in order with per_cell=12000/n (binary64 division), quiet collapse cell −1 and fraction 1, planted cell 0 and fraction .25. Reuse each pair of findings in both tables. |
| 11-R2 | 44–88 | Print power table with one line per cut and then the literal measured interpretation; no assertions based on explanatory prose. |
| 11-R3 | 91–126 | Count quiet contributors that clear; default planted z=0/no, replace z and optionally YES for S0. For each clearing non-S0 overwrite the suffix with its label, so last wins. Print n/per_cell/width/quiet count/z with minimum widths 5/8/9/9/9. Round width and z to 2; no fixed decimal suffix. |
| 11-R4 | 128–144 | Use quiet search.detectable: typical_cell and change rounded to 0 and padded 20 and 12; share×100 rounded to 0, formatted as percent of a cell. |
| 11-R5 | 146–175 | Build 24,000 rows per survey: c=0..n−1, d=1..per_cell inclusive, p=0/1. SKU string S+c, period exact integer, binary64 revenue from Fake seed 4242, index c×100000+d×10+p, median 1000 and sigma exact .7. Apply frac only current in selected cell. Insight spec revenue/period, keys 0/1, only sku dimension, period_over_period, siblings. |

## Calls and vectors
Loads `stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`. Power describes detectability, not causal association. Exact numeric counts and indices in the experiment stay below signed overflow.

| Vector | Rules | Oracle |
|---|---|---|
| 11-V1 | R1–R5 | Same-stem .out: cuts 24/240 detect S0, 1200 does not and names S838. Smallest detectable share rounds to 18/53/147 percent. |
| 11-V2 | R5 | Independent cuts each keep 12000 rows per period; only selected SKU/period rows differ in planted pair. |
