# Spec: `Example07Pie`

## 1. Identity & Role

Pie shares and legend. Source: [examples/chart_cookbook/07_pie.bas](../../examples/chart_cookbook/07_pie.bas); target:
`org.gbasic.migration.examples.chart_cookbook.Example07Pie`.
Wave 1, batch `wave-1-03-chart-cookbook`. The CLI and cookbook harness invoke it;
the only source library explicitly loaded is `stdlib/chart.bas`.

## 2. Entry Contract

`program main(args)` at `examples/chart_cookbook/07_pie.bas:8-16` takes a read-only,
unused argument list. The next line loads `chart` via a source-relative path.
No explicit globals, stdin, or caller-state mutation. Normal return is status 0
with empty stderr; stdout is UTF-8, one LF per print.

## 3. Files, Keys & Record Layouts

One in-memory frame `spend` with parallel columns `dept` (string labels) and `budget` (exact integers). `svg` is an in-memory string, not a file. No file channels, persistent keys, or record templates.

## 4. Precision, Date & Quirk Notes

Legend percentages are computed from `value / total`, rounded for percentage display; wedges begin at 12 o'clock and proceed clockwise in row order (`stdlib/chart.bas:1222-1226,1295-1324`). The probes are case-sensitive substring checks; `len` is string length, not a count of marks.

## 5. Exhaustive Business Rules & Branches

Line numbers beginning with `:` are relative to `examples/chart_cookbook/07_pie.bas`.
All executable recipe statements run in order; there are no local branches or loops.

| Rule ID | Source | Trigger | Calculation / Mutation | Observable result |
| --- | --- | --- | --- | --- |
| 07-R01 | :11-12 | Always | Build `dept=["Eng","Sales","Ops"]`, `budget=[6,3,1]`; render with the first as labels and the second as shares. Sum is 10. | Three-row pie, legend in input order. |
| 07-R02 | :14 | Always after render | Probe for `Eng 60%` and `Ops 10%` in that order, stringify booleans. | `legend shares: true true` |
| 07-R03 | :15 | Always after probes | Print SVG length and literal suffix. | `815 chars` |
| 07-R04 | :12; `stdlib/chart.bas:1262-1274` | Negative, unknown or all-zero shares, when exercising the chart call with other data | Refuse unknown first, then negative, naming the offending category. After iteration, refuse a zero total. None occurs with the recipe's literals. | The chart signals an error; there is no trap. |

## 6. External Calls & Error Propagation

`chart.pie` wraps `spec`, `x`, `y` and `render` (`stdlib/chart.bas:1582-1584`); negative, unknown and zero-total validation is in `stdlib/chart.bas:1262-1274`. `contains`, `string`, `len` and `print` are builtins.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| 07-V01 | All recipe rules | Run original literals; pass an unused argument | Byte-exact [stdout](../../examples/chart_cookbook/07_pie.out), empty stderr, status 0. |
| 07-V02 | 07-R02 | Probe the summary with an SVG containing only `Ops 10%` | `legend shares: false true`; the booleans are independent. |
| 07-V03 | 07-R04 | Keep the three labels; call the delegated chart operation with `budget=[-1,0,0]`, `[unknown,0,0]`, or `[0,0,0]` | Respectively `chart: category 'Eng' is negative; a pie cannot show a negative share`, `chart: category 'Eng' has an unknown value; a pie needs every share (a missing share misstates the others)`, or `chart: the shares sum to zero; there is nothing to divide`. |

## 8. Open Questions, Dead Code & Risks

`:1-6` describe delegated behavior, not conditional statements in the recipe. No unreachable executable statements.
