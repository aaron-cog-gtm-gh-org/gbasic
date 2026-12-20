# Spec: `Example09Sparklines`

## 1. Identity & Role

Inline sparkline with a missing observation. Source: [examples/chart_cookbook/09_sparklines.bas](../../examples/chart_cookbook/09_sparklines.bas); target:
`org.gbasic.migration.examples.chart_cookbook.Example09Sparklines`.
Wave 1, batch `wave-1-03-chart-cookbook`. The CLI and cookbook harness invoke it;
the only source library explicitly loaded is `stdlib/chart.bas`.

## 2. Entry Contract

`program main(args)` at `examples/chart_cookbook/09_sparklines.bas:6-12` takes a read-only,
unused argument list. The next line loads `chart` via a source-relative path.
No explicit globals, stdin, or caller-state mutation. Normal return is status 0
with empty stderr; stdout is UTF-8, one LF per print.

## 3. Files, Keys & Record Layouts

`week` is a zero-based array of integers and one `unknown`; chart serializes to stdout only. No file channels, persistent keys, or record templates.

## 4. Precision, Date & Quirk Notes

The missing element consumes an x slot and resets the pen. For sample index `i`, x is `2 + i*(120-4)/(n-1)`, and for observed `v`, y is `22-(v-lo)*20/(hi-lo)`. The observed range is `[1,9]` for this recipe. Coordinates are formatted by the delegated chart renderer (`stdlib/chart.bas:1484-1539`).

## 5. Exhaustive Business Rules & Branches

Line numbers beginning with `:` are relative to `examples/chart_cookbook/09_sparklines.bas`.
All executable recipe statements run in order; there are no local branches or loops.

| Rule ID | Source | Trigger | Calculation / Mutation | Observable result |
| --- | --- | --- | --- | --- |
| 09-R01 | :9-10 | Always | Send `[3,1,4,unknown,5,9,2]` to the 120 × 24 sparkline wrapper. | Seven horizontal slots; range excludes the missing slot at index 3. |
| 09-R02 | :10; `stdlib/chart.bas:1516-1537` | In the delegated renderer, observed value with pen down / pen up, or missing | Emit `L` or `M` respectively for known values; missing resets the pen and emits no command. Emit no path if no known value or if count is at most one. | `M2 17 L21.33 22 L40.67 14.5 M79.33 12 L98.67 2 L118 19.5` for the recipe. |
| 09-R03 | :11 | Always after render | Print full SVG as one line. | Exact tracked SVG plus LF. |

## 6. External Calls & Error Propagation

Calls `chart.sparkline` (`stdlib/chart.bas:1597-1600`), then `print`. No local validation/trap.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| 09-V01 | All recipe rules | Run original literals; pass an unused argument | Byte-exact [stdout](../../examples/chart_cookbook/09_sparklines.out), empty stderr, status 0. |
| 09-V02 | 09-R02 | Call the same delegated chart operation on `[unknown,unknown]` and `[3]` | Both produce the 120 × 24 SVG root with no path. |

## 8. Open Questions, Dead Code & Risks

`:1-4` are comments. The default sparkline wrapper does not add chart axes, labels or a legend. No unreachable executable statements.
