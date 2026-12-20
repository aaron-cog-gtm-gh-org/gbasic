# Spec: `Example10TheSpecLayer`

## 1. Identity & Role

Compose, inspect and wrap a chart spec. Source: [examples/chart_cookbook/10_the_spec_layer.bas](../../examples/chart_cookbook/10_the_spec_layer.bas); target:
`org.gbasic.migration.examples.chart_cookbook.Example10TheSpecLayer`.
Wave 1, batch `wave-1-03-chart-cookbook`. The CLI and cookbook harness invoke it;
the only source library explicitly loaded is `stdlib/chart.bas`.

## 2. Entry Contract

`program main(args)` at `examples/chart_cookbook/10_the_spec_layer.bas:9-26` takes a read-only,
unused argument list. The next line loads `chart` via a source-relative path.
No explicit globals, stdin, or caller-state mutation. Normal return is status 0
with empty stderr; stdout is UTF-8, one LF per print.

## 3. Files, Keys & Record Layouts

In-memory frame `df` with columns `m`, `actual`, `plan`. Spec fields include `kind`, `x`, `y`, `opts`; `s` is reassigned after each builder call. `svg` and `html` are strings only; there is no save/open operation. No file channels, persistent keys, or record templates.

## 4. Precision, Date & Quirk Notes

All authored values are integers. `count(s.y)` counts series. `left(html,15)` takes the first 15 characters (the ASCII doctype). `chart.page` renders again and wraps the fragment; the title is also escaped into HTML metadata (`stdlib/chart.bas:1604-1609`).

## 5. Exhaustive Business Rules & Branches

Line numbers beginning with `:` are relative to `examples/chart_cookbook/10_the_spec_layer.bas`.
All executable recipe statements run in order; there are no local branches or loops.

| Rule ID | Source | Trigger | Calculation / Mutation | Observable result |
| --- | --- | --- | --- | --- |
| 10-R01 | :12-15 | Always | Build `{m:[1,2,3,4], actual:[10,14,9,16], plan:[12,12,12,12]}`; set kind line, x m, and y to actual then plan. | Inspectable spec with two series in that order. |
| 10-R02 | :16-18 | Always | Set title `Actual vs plan`, size 480×240, y bounds 0 and 20, enable markers. | Retain both earlier fields and newly supplied options. |
| 10-R03 | :20-22 | Always | Print spec summary, render, probe for title text immediately before closing SVG text tag. | `spec is data: kind=line x=m series=2`, `title present: true`. |
| 10-R04 | :24-25; `stdlib/chart.bas:1604-1609` | Always; title present in recipe | Wrap fresh render in standalone HTML using title from options; page defaults to `chart` if title absent. Print prefix, ellipsis, and length. | `<!DOCTYPE html> ... 2499 chars of standalone page`. |

## 6. External Calls & Error Propagation

Calls `chart.spec/x/y/title/size/options` (`stdlib/chart.bas:314-351,378-382`), `render` (`:403-436`) and `page` (`:1604-1609`). Builtins are `count`, `string`, `contains`, `left`, `len`, `print`. No trap.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| 10-V01 | All recipe rules | Run original literals; pass an unused argument | Byte-exact [stdout](../../examples/chart_cookbook/10_the_spec_layer.out), empty stderr, status 0. |
| 10-V02 | 10-R01–10-R04 | Inspect actual spec, render and page; derive an untitled spec by clearing options while keeping the frame/axes | Both series persist; SVG is 480×240 with title and markers; HTML contains the same SVG and title metadata. Untitled page uses `<title>chart</title>`. |

## 8. Open Questions, Dead Code & Risks

`:1-7` are comments. The source mentions custom palettes as a use of the spec API, but this recipe leaves the palette at the default. No unreachable executable statements.
