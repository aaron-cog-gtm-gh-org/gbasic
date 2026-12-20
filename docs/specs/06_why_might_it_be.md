# 06 — Why might it be

## Identity and contract
Wave 3-02, standalone `examples/automation_lab/06_why_might_it_be.bas:1–19`. Argv ignored; only visible side effect is the UTF-8/LF report. No files, persistent state, stdin, IO layouts, or exception traps. “Next test” is a text discriminator, not an action or statement of cause.

## Rules
Line numbers refer to `examples/automation_lab/06_why_might_it_be.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 06-R1 | 97–125 | Same ordered 4 regions ×3 stores ×5 categories as 02. Exact cell index starts at 0 and advances after each category; day 1–60, period integer 0–1. Lognormal seed 4242, index p×100000+cell×100+d, median 1000, sigma exact .5; apply .4 only to current Northeast-2/Outdoor. Build 7,200 region/store/category/period/revenue rows and compare 0/1, period_over_period, siblings, with three ordered dimensions. |
| 06-R2 | 19–23,87–95 | Print leader joined by ` -> ` and count only contributors whose Boolean clears is true. |
| 06-R3 | 25–48 | Construct hypothesis records (name string, predicts record, discriminator string) in given order: Northeast-2 supply by store; Outdoor by category; Northeast shock by region; stock-out and competitor each predict store Northeast-2 AND category Outdoor. Use all five exact source names and discriminator strings; call Insight.weigh on the finding and array. |
| 06-R4 | 50–84,127–133 | Preserve returned order. Truncate each name to 46 then pad to 48; pad predicted/hit/over to 9/4/5; round agreement to 2. Print agreement definition, every indistinguishable pair with each name up to 44, leader up to 50, separability, next test, and first hypothesis's explains Boolean followed by a period. |

## Calls, precision and vectors
Loads `stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`, `stdlib/reasoning.bas`. Row fields are strings, exact integer period and binary64 revenue; displayed agreement is numeric, not probability. Truncation and padding apply to ASCII candidate names. Fixed inputs have no designed diagnostic.

| Vector | Rules | Oracle |
|---|---|---|
| 06-V1 | R1–R4 | Same-stem .out: one clearing cell, two indistinguishable top predictions, leader not separable, `explains: false.` |
| 06-V2 | R3–R4 | Equal store/category predictions tie despite different discriminator text; compare hit/predicted/over and rank against the fixed transcript. |
| 06-V3 | R3 | Use 02's seed-77 quiet finding: no cell clears. Upstream refuses with code 2000 at `stdlib/insight.bas:575:13`, before matching any hypothesis. This is a helper probe, not a public CLI argument. |
