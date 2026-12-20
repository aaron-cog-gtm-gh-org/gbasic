# chart_test

## 1. Identity & Role

`examples/chart_test.bas` · Wave 1 · Phase 1 line and scatter driver calling `stdlib/chart.bas` (11); CLI only.

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

No files; aligned inline column arrays and SVG stdout.

## 4. Precision, Date & Quirk Notes

Construct dates at day precision and add 14/28 civil days. Parse USD amounts at full precision; use inexact NaN, not zero.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/chart_test.bas:13–23` | Always | x=m=[1,2,3,4,5,6]; revenue=[1200,1500,unknown,2100,2400,2650], cost=[900,950,1000,1100,NaN,1300]; title R&D <units> "q", size 480×280. | Two legends/series; each non-finite entry makes a gap; title XML-escaped. |
| R02 | `examples/chart_test.bas:27–35` | Always | Day column starts at 2026-01-31 and adds 14 and 28 days; balances USD 1200.50,1350.25,1180.75. | Date tick labels and face-value balances. |
| R03 | `examples/chart_test.bas:38` | Always | scatter_xy([1,2,3,4],[4,3,5,1]). | Four scatter circles. |
| R04 | `examples/chart_test.bas:41` | Always | line_xy([],[]). | Axes plus No data note, no error. |

## 6. External Calls & Error Propagation

Calls spec, x, y, title, size, render, line, scatter_xy and line_xy. No traps.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Always; literals in rule | Two legends/series; each non-finite entry makes a gap; title XML-escaped. |
| V02 | R02 | Always; literals in rule | Date tick labels and face-value balances. |
| V03 | R03 | Always; literals in rule | Four scatter circles. |
| V04 | R04 | Always; literals in rule | Axes plus No data note, no error. |

## 8. Open Questions, Dead Code & Risks

Goldens are in `examples/chart_test.out`; interactively displaying SVG is not part of the entry contract.
