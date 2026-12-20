# Spec: `Example08Heatmap`

## 1. Identity & Role

Fixed-domain correlation heatmap. Source: [examples/chart_cookbook/08_heatmap.bas](../../examples/chart_cookbook/08_heatmap.bas); target:
`org.gbasic.migration.examples.chart_cookbook.Example08Heatmap`.
Wave 1, batch `wave-1-03-chart-cookbook`. The CLI and cookbook harness invoke it;
the only source library explicitly loaded is `stdlib/chart.bas`.

## 2. Entry Contract

`program main(args)` at `examples/chart_cookbook/08_heatmap.bas:10-26` takes a read-only,
unused argument list. The next line loads `chart` via a source-relative path.
No explicit globals, stdin, or caller-state mutation. Normal return is status 0
with empty stderr; stdout is UTF-8, one LF per print.

## 3. Files, Keys & Record Layouts

In-memory spec data: `rows` and `cols` are the same ordered list of labels, `matrix` is a row-major array of arrays. Options record supplies `heat_min` and `heat_max`. No chart is written to disk. No file channels, persistent keys, or record templates.

## 4. Precision, Date & Quirk Notes

`0.62` and `-0.18` are exact decimal literals; diagonal `1` and bounds `-1,1` are integers. `unknown` is a distinct missing sentinel, not zero. Fixed bounds make `1` the hot endpoint; the color fraction `(value-lo)/(hi-lo)` is clamped to `[0,1]` by the renderer (`stdlib/chart.bas:1451-1465`).

## 5. Exhaustive Business Rules & Branches

Line numbers beginning with `:` are relative to `examples/chart_cookbook/08_heatmap.bas`.
All executable recipe statements run in order; there are no local branches or loops.

| Rule ID | Source | Trigger | Calculation / Mutation | Observable result |
| --- | --- | --- | --- | --- |
| 08-R01 | :13-20 | Always | Make labels `price,volume,spread`; matrix `[[1,0.62,-0.18],[0.62,1,unknown],[-0.18,unknown,1]]`. Construct a heatmap spec and set bounds to -1 and 1. | In-memory spec with both axes in the same order. |
| 08-R02 | :21; `stdlib/chart.bas:1446-1471` | Iterate 9 cells inside render | Known cells use the diverging palette and, by default, text of the value. Unknown cells take the separate gray rectangle branch with no value text. | Three hot diagonal cells; two gray cells. |
| 08-R03 | :23-25 | Always after render | Search for hot color `#b2182b` and gray color `#eeeeee`; stringify booleans; print length. | `diagonal is the hot stop: true`, `missing cells are gray:   true`, `2148 chars`. |

## 6. External Calls & Error Propagation

Calls `chart.spec`, `chart.options`, `chart.render` (`stdlib/chart.bas:314-321,378-382,403-413`) and builtins `contains`, `string`, `len`, `print`. Render selects heatmap before checking for an x column; there is no trap.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| 08-V01 | All recipe rules | Run original literals; pass an unused argument | Byte-exact [stdout](../../examples/chart_cookbook/08_heatmap.out), empty stderr, status 0. |
| 08-V02 | 08-R01, 08-R02 | Inspect the actual rendered fixed matrix, not just the summary | Exactly three hot fills, two gray fills and seven cell value texts; known intermediate cells are not endpoint colors. |

## 8. Open Questions, Dead Code & Risks

`:1-8` are explanatory comments. In particular, this program calls `spec`/`options`/`render`, not the convenience `chart.heatmap` named in the comment. No unreachable executable statements.
