# 06_histogram — Histogram bins and whole counts

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/06_histogram.bas`](../../examples/chart_cookbook/06_histogram.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`06_histogram.out`](../../examples/chart_cookbook/06_histogram.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:7–18); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

No file operations. The only series (:10) is [0.1,0.3,0.2,0.25,−0.1,0.15,0.4,0.18,0.22,unknown]. The fixed-bin frame at :14 has one field `r` containing that list.

## 4. Precision, date & quirk notes

Parse authored decimals exactly. `_render_hist` skips unknown/non-finite values, uses min/max, and computes equal-width bins; the maximum belongs to the last bin, and the y ticks are whole (`stdlib/chart.bas:1072–1124`). Auto bins = max(1, ceil(sqrt(9))) = 3; explicit bins = 4. Counts by bin are [1,5,3] or [1,1,5,2].

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :7–12 | Start | Load chart; pass returns directly to `histogram_xy` without a bins override. | Skips the tenth cell; prints `auto bins: 1918 chars`. |
| R02 | :14–18 | After auto output | Build a histogram spec, select `r`, supply `bins: 4`, and render when counting characters. | Prints `fixed bins: 2017 chars`. |

## 6. External calls & error propagation

At :8 load `chart` from `../../stdlib/chart.bas`. `histogram_xy` wraps the list as `value`; explicit spec selects `r` instead (`stdlib/chart.bas:1562–1572`). `len`, `string` and `print` report the lengths. No local traps; the only missing cell is a skipped observation.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R02 | Fixed list | Exact golden stdout; empty stderr; exit 0. |
| V02 | R01–R02 | Inspect both rendered results | Three and four nonempty bar rectangles respectively; no fractional y-axis tick; removing the unknown leaves auto SVG unchanged. |

## 8. Open questions, dead code & risks

:1–5 are comments. No nan appears in the fixture; the source's explicit bins override is an integer.
