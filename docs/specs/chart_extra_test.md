# chart_extra_test

## 1. Identity & Role

`examples/chart_extra_test.bas` · Wave 1 · Area, pie, heatmap and sparkline driver calling `stdlib/chart.bas` (7); CLI only.

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

All fixture inputs are inline; only stdout is written.

## 4. Precision, Date & Quirk Notes

Use an exact decimal 0.5. Missing cells and missing series values are not zeros.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/chart_extra_test.bas:10–14` | Always | Pie labels [A&B,c,d,e], values [1,1,1,1], title shares. | Equal quarter slices; escaped A&amp;B. |
| R02 | `examples/chart_extra_test.bas:17` | Always | heatmap labels [x,y], rows [0,0.5] and [unknown,1]. | Four cells, including a gray missing cell. |
| R03 | `examples/chart_extra_test.bas:20` | Always | sparkline([3,1,4,unknown,5,9]). | Axis-less SVG with two runs. |
| R04 | `examples/chart_extra_test.bas:23` | Always | area_xy x=[1,2,3,4,5], y=[2,5,unknown,3,4]. | Two filled runs closed to zero. |

## 6. External Calls & Error Propagation

Calls spec, x, y, title, render, heatmap, sparkline and area_xy; no error traps.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Always; literals in rule | Equal quarter slices; escaped A&amp;B. |
| V02 | R02 | Always; literals in rule | Four cells, including a gray missing cell. |
| V03 | R03 | Always; literals in rule | Axis-less SVG with two runs. |
| V04 | R04 | Always; literals in rule | Two filled runs closed to zero. |

## 8. Open Questions, Dead Code & Risks

The numeric geometry oracle is separate (`tests/chart_oracle_test.bas`); full SVG bytes are pinned by `examples/chart_extra_test.out`.
