# 02 — Explain change

## Identity and contract
Wave 3-02; `examples/automation_lab/02_explain_change.bas:1–24` is the standalone cross-check of recipe 01's drill-down, not a causal attribution. `main()` has no inputs or defaults; argv is ignored. It reads no stdin, files, environment, or clock and writes only the UTF-8/LF report. No file layouts, traps or explicit exits. CLI success is zero.

## Rules
All line references below are to `examples/automation_lab/02_explain_change.bas`.

| Rule | Lines | Behavior |
|---|---|---|
| 02-R1 | 14–24 | Print A heading and report seed integer 4242, plant true; print blank line and B heading and report seed 77, plant false. |
| 02-R2 | 55–80 | Traverse Northeast, Southeast, Midwest, West; stores 1–3 named `region-number`; categories Outdoor, Apparel, Home, Grocery, Electronics; days 1–30; periods 0,1. Start exact index at 0, increment once before each day and once before each period draw. Draw binary64 revenue with `fake.lognormal(seed,index,1000,0.5)`. Multiply by exact decimal 0.55 only for plant=true, period 1, Northeast-2/Outdoor. Append 3,600 ordered rows `{region:string,store:string,category:string,period:integer,revenue:number}`. |
| 02-R3 | 26–32 | Build frame and call `insight.explain_change` with revenue, period, integer keys 0/1, dimensions region/store/category in that order, `period_over_period`, `siblings`. No override of library alpha, repetitions, max causes, draws, or permute seed (0.05/1/1/200/1). |
| 02-R4 | 34–53 | Print change rounded 0 and percentage (fraction ×100) rounded 1; exact search size; width and z rounded 2, requested alpha, calibration method and leader joined with ` -> `. Print one verdict based on strength.clears, then Boolean shares_reportable and the reason only if false. Return nothing. |

## Calls, precision and vectors
Loads `stdlib/fake.bas`, `stdlib/frame.bas`, `stdlib/insight.bas`; no local error handler, no designed warning/refusal for the fixed populations. `string(round(...))` does not pad trailing decimal zeros. No Money or dates.

| Vector | Rules | Oracle |
|---|---|---|
| 02-V1 | R1–R4 | Fixed A finds Northeast-2/Outdoor, fixed B finds no established cell; all 21 lines from the unchanged tracked same-stem .out. |
| 02-V2 | R2 | Same seed with and without planting: only 30 current rows differ; first row uses index 2, second index 3. |
