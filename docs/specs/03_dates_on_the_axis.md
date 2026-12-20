# 03_dates_on_the_axis — Dates on the x axis

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/03_dates_on_the_axis.bas`](../../examples/chart_cookbook/03_dates_on_the_axis.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`03_dates_on_the_axis.out`](../../examples/chart_cookbook/03_dates_on_the_axis.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:7–19); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

No files or keys. Frame (:11–14) has `day` (four dates) and `users` (integers [120,180,260,410]) aligned by row.

## 4. Precision, date & quirk notes

Date modifier parses ISO day precision. Add explicit day durations of 14, 28 and 42 days to Jan 31: dates become Jan 31, Feb 14, Feb 28 and Mar 14, 2026. The renderer places dates as day offsets from its earliest date and converts ticks to date labels; offsets are not labels.

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :7–14 | Start | Load chart; parse `2026-01-31`; construct the frame with four dates and counts. | No direct output. |
| R02 | :15 | Frame ready | Render a single series `users` on `day`. | SVG includes a tick with the date `2026-02-10` (anchor plus 10 days). |
| R03 | :17–19 | Render returns | Test for `>2026-02-10</text>` and count characters. | `labels are dates: true`, then `1473 chars`. |

## 6. External calls & error propagation

At :8 load `chart` from `../../stdlib/chart.bas`; `line` delegates to render (`stdlib/chart.bas:1542–1544`). `contains`, `string`, `len` and `print` report the probes. No traps; invalid date parsing or frame data is not reachable from CLI inputs.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R03 | Fixed fixture | Exact golden stdout; empty stderr; exit 0. |
| V02 | R01–R03 | Inspect SVG ticks from the fixed fixture | Jan 31 and Feb 10 ticks use dates, not the bare day offset `10`. |

## 8. Open questions, dead code & risks

:1–5 are comments. Restrict the port to the source's civil dates, not timezone-dependent instant conversion.
