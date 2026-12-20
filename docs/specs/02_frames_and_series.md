# 02_frames_and_series — A frame with two series

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/02_frames_and_series.bas`](../../examples/chart_cookbook/02_frames_and_series.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`02_frames_and_series.out`](../../examples/chart_cookbook/02_frames_and_series.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:9–24); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

No file operations. Frame fields (:12–16) are positional lists aligned by row: `q` [1,2,3,4,5,6], `revenue` [1200,1500,unknown,2100,2400,2650], `cost` [900,950,1000,1100,1150,1300].

## 4. Precision, date & quirk notes

All present cells are exact integers. `unknown` means missing, not zero. The renderer starts a new path run after a missing observation and automatically includes a legend for two series.

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :9–17 | Start | Load chart, construct the six rows, render `q` against ordered y columns `revenue`, `cost`. | Two colored paths; revenue breaks at Q3; cost is continuous. |
| R02 | :21 | After render | Test literal substring `>cost</text>`; stringify the boolean. | `two series:  true` (two spaces after colon). |
| R03 | :22–24 | After R02 | Test literal substring ` M` (mid-path restart); print it and SVG character count. | `gap in path: true`, then `2036 chars`. |

## 6. External calls & error propagation

At :10 load `chart` from `../../stdlib/chart.bas`; `chart.line` delegates to spec, x/y selectors, and render (`stdlib/chart.bas:1542–1544`). `contains`, `string`, `len`, and `print` are pure probes/output for this input. No local traps; no reachable chart refusal with the fixed frame.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R03 | Fixed fixture, with any ignored CLI args | Exact golden stdout; empty stderr; exit 0. |
| V02 | R01–R03 | Inspect the chart built by the recipe | Cost legend present; revenue path M twice and cost path M once. |

## 8. Open questions, dead code & risks

:1–7 and :19–20 are comments; the nan equivalence is commentary (no nan cell in this recipe).
