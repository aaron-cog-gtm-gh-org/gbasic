# Spec: `Example11DashboardAxes`

## 1. Identity & Role

Categorical dashboard series, axis formatting and keyed bars. Source: [examples/chart_cookbook/11_dashboard_axes.bas](../../examples/chart_cookbook/11_dashboard_axes.bas); target:
`org.gbasic.migration.examples.chart_cookbook.Example11DashboardAxes`.
Wave 1, batch `wave-1-03-chart-cookbook`. The CLI and cookbook harness invoke it;
the only source library explicitly loaded is `stdlib/chart.bas`.

## 2. Entry Contract

`program main(args)` at `examples/chart_cookbook/11_dashboard_axes.bas:3-41` takes a read-only,
unused argument list. The next line loads `chart` via a source-relative path.
No explicit globals, stdin, or caller-state mutation. Normal return is status 0
with empty stderr; stdout is UTF-8, one LF per print.

## 3. Files, Keys & Record Layouts

Two in-memory frames: `df={month,revenue}` and `rates={month,margin}`; each column is ordered by month. All rendered fragments stay in memory. Regex results are arrays of matched records (`.text` is the matched string); `[0]` selects the first match. No file channels, persistent keys, or record templates.

## 4. Precision, Date & Quirk Notes

Months are strings, not dates. Exact decimal literals `4200.0`, `8100.0`, `6400.0`, `9300.0`, `0.42`, `0.58` are parsed directly as decimals; the dollar prefix does not turn the figures into a money type. `y_scale=100` changes the tick labels, not the plotted values. Automatic left margin sizing uses the formatted label width (`stdlib/chart.bas:650-669`), so labels can indirectly change x positions. `match_all` counts non-overlapping matches; the line adds one for the initial move.

## 5. Exhaustive Business Rules & Branches

Line numbers beginning with `:` are relative to `examples/chart_cookbook/11_dashboard_axes.bas`.
All executable recipe statements run in order; there are no local branches or loops.

| Rule ID | Source | Trigger | Calculation / Mutation | Observable result |
| --- | --- | --- | --- | --- |
| 11-R01 | :8-14 | Always | Render line and bars over `["2026-01","2026-02","2026-03","2026-04"]` and `[4200.0,8100.0,6400.0,9300.0]`; use category band centers for x. | Four x labels and four values. |
| 11-R02 | :15-17 | Always | Count `L[0-9]` matches plus 1 in line, `<rect` in bar, and `>2026-0` in line. | `line points: 4`, `bar rects:   4`, `month labels on the line: 4`. |
| 11-R03 | :20-23 | Always | Render same line with `y_prefix="$", y_decimals=2, title="Revenue"`; probe for `>$4,000.00<`. | `money axis: true`. |
| 11-R04 | :27-31 | Always | Render months January/February with `margin=[0.42,0.58]` and `y_scale=100,y_suffix="%",y_decimals=0`; probe for `>50%<`. | `percent axis: true`. |
| 11-R05 | :36-40 | Always | Render same bar data with `mark_keys=true`. Count `data-key=`; take index 0 of matches for `data-series="[a-z]+" data-key="[0-9-]+"` and print its text. | `keyed marks: 4`; `first bar:   data-series="revenue" data-key="2026-01"`. |

## 6. External Calls & Error Propagation

Calls `chart.line`, `chart.bar` (`stdlib/chart.bas:1542-1544,1558-1560`) and composed `spec/x/y/options/render` calls (`:314-382,403-436`). Builtins: `match_all`, `count`, `string`, `contains`, `print`. No local error handler; absence of the required first key match is not a supported CLI input path.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| 11-V01 | All recipe rules | Run original literals; pass an unused argument | Byte-exact [stdout](../../examples/chart_cookbook/11_dashboard_axes.out), empty stderr, status 0. |
| 11-V02 | 11-R01, 11-R04, 11-R05 | Compare actual line and bar geometry and keyed vs unkeyed bars; render rates with and without percentage formatting with the same fixed left margin | Line points align to bar centers; percentage formatting changes text, not the path when layout is held constant. Only keyed data marks carry attributes, in source row order. |

## 8. Open Questions, Dead Code & Risks

`:1-2,6-7,11-12,19,25-26,33-35` are explanatory comments. The regex probes are deliberately textual rather than a general SVG parser. No unreachable executable statements.
