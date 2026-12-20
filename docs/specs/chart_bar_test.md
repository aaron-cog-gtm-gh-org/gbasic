# chart_bar_test

## 1. Identity & Role

`examples/chart_bar_test.bas` · Wave 1 · Bar and histogram driver calling `stdlib/chart.bas` (8); no callers other than CLI.

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

No file input/output other than stdout: data frames are records of aligned column arrays.

## 4. Precision, Date & Quirk Notes

USD is face value; enter 1.75 and all decimal literals exactly. `unknown` and NaN are distinct missing samples.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/chart_bar_test.bas:10–16` | Always | Build q=[Q1,Q2,Q3,Q4], eps=[1.2,1.5,-0.4,USD 1.75], div=[0.5,0.5,0.5,0.6]; render grouped. | First SVG; Q3 EPS points downward from zero. |
| R02 | `examples/chart_bar_test.bas:18–29` | Always | Construct stacked spec with y_min=0 but replace it without rendering; build new frame with EPS [1.2,1.5,0.4,1.75], set only stacked=true. | Second SVG; uses the replacements, not a negative-stack refusal. |
| R03 | `examples/chart_bar_test.bas:31` | Always | Pass [1,2,2,3,3,3,4,4,5,9] to histogram_xy; default bin count follows sqrt(sample count). | Third SVG. |
| R04 | `examples/chart_bar_test.bas:33–36` | Always | Set x=r in [0,1,2,3,unknown,NaN]; specify two bins. | Fourth SVG; only four finite observations count. |
| R05 | `examples/chart_bar_test.bas:38` | Always | Call bar_xy with [a&b,c] and [3,4]. | Fifth SVG contains escaped category a&amp;b. |

## 6. External Calls & Error Propagation

Calls bar, spec, x, y, options, render, histogram_xy and bar_xy. Nothing is caught.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Always; literals in rule | First SVG; Q3 EPS points downward from zero. |
| V02 | R02 | Always; literals in rule | Second SVG; uses the replacements, not a negative-stack refusal. |
| V03 | R03 | Always; literals in rule | Third SVG. |
| V04 | R04 | Always; literals in rule | Fourth SVG; only four finite observations count. |
| V05 | R05 | Always; literals in rule | Fifth SVG contains escaped category a&amp;b. |

## 8. Open Questions, Dead Code & Risks

The negative stacked case is discussed at 22 but never rendered. SVG comparison is byte-for-byte against `examples/chart_bar_test.out`.
