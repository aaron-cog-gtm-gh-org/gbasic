# 05_bars — Grouped and stacked bars

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/05_bars.bas`](../../examples/chart_cookbook/05_bars.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`05_bars.out`](../../examples/chart_cookbook/05_bars.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:10–32); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

No files or keys. Frames have `q`: [Q1,Q2,Q3,Q4], `earned`: [1.2,1.5,±0.4,1.75], and `paid`: [0.5,0.5,0.5,0.6], aligned by row. Grouped uses −0.4; stacked uses +0.4.

## 4. Precision, date & quirk notes

All authored y values are exact decimals. Both default domains include zero. Grouped bars start individually at zero and permit negatives; stacked bars accumulate each row in `earned`, `paid` order and refuse negatives.

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :10–19 | Start | Load chart; construct grouped data and render with `q` and two series. | Negative Q3 `earned` rectangle extends below zero; `grouped: 2251 chars`. |
| R02 | :21–31 | After grouped output | Construct positive frame; create `bar` spec; select x and ordered y; set `stacked: true`; render. | Eight segments in four stacks; `stacked: 2272 chars`. |
| R03 | :18,:30 | Renderer receives repeated categories or a stack with negatives (library boundary; not fixed fixtures) | Refuse rather than guess aggregation or overlap stacks. | Chart error names duplicate category or directs users to grouped bars. |

## 6. External calls & error propagation

At :11 load `chart` from `../../stdlib/chart.bas`. `bar` delegates to spec/x/y and render (`stdlib/chart.bas:1558–1560`); `render` dispatches bar specs to `_render_bar` (`stdlib/chart.bas:403–424,845ff`). `len`, `string` and `print` report both sizes; no file output or local traps.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R02 | Fixed fixtures | Exact golden stdout; empty stderr; exit 0. |
| V02 | R03 | Reuse grouped data with stacked enabled; then grouped with duplicate `Q1` | `chart: stacked bars with negative values are refused (a naive stack overlaps); use grouped bars`; `chart: category 'Q1' appears twice; aggregate before charting`. |

## 8. Open questions, dead code & risks

:1–8 describe library behavior; no CLI input selects the refusal paths.
