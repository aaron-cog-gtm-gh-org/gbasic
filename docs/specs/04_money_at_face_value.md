# 04_money_at_face_value — Money at face value

## 1. Identity & role

Wave 1, batch `wave-1-02-chart-cookbook`; standalone chart cookbook example. Source: [`examples/chart_cookbook/04_money_at_face_value.bas`](../../examples/chart_cookbook/04_money_at_face_value.bas) (all `:line` references below refer to this file). Called by the CLI and `tests/run_chart_cookbook.sh`. Golden: [`04_money_at_face_value.out`](../../examples/chart_cookbook/04_money_at_face_value.out). Library: `stdlib/chart.bas`; Java counterpart: `org.gbasic.migration.stdlib.Chart`.

## 2. Entry contract

`program main(args)` (:8–19); the CLI argument list is read-only and unused. No globals, stdin reads, or environment overrides. Normal completion writes newline-terminated stdout, empty stderr, exit 0.

## 3. Files, keys & record layouts

No files or keys. Frame (:14) has `month` (exact integers [1,2,3]) and `balance` (USD money values) aligned by row.

## 4. Precision, date & quirk notes

The exact decimal literals at :11–13 are tagged as USD with no binary conversion. `_plottable` in `stdlib/chart.bas:145–153` feeds the money's numeric face value into the axis. A `1,250` tick uses a grouping separator, not a currency prefix.

## 5. Exhaustive business rules & branches

| Rule ID | Lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| R01 | :8–14 | Start | Load chart, construct USD amounts 1200.50, 1350.25, 1180.75 and build the frame. | None. |
| R02 | :15 | Frame ready | Render one balance series against numeric month. | SVG includes `>1,250</text>`. |
| R03 | :17–19 | Render returns | Test for the grouped tick, print that boolean and the SVG character count. | `separated axis label: true`, then `1889 chars`. |

## 6. External calls & error propagation

At :9 load `chart` from `../../stdlib/chart.bas`; `line` delegates to render (`stdlib/chart.bas:1542–1544`). `contains`, `string`, `len` and `print` report the probes. The fixed chart cannot trigger the validation failure described in the comments; no local error trap.

## 7. Test-vector seeds

| Vector | Rules | Inputs / seeded state | Expected result |
|---|---|---|---|
| V01 | R01–R03 | Fixed USD fixture | Exact golden stdout; empty stderr; exit 0. |
| V02 | R02 | Substitute text for one balance at chart boundary only | Chart refuses text y values and names `balance`. Native uses the type word `string` (`stdlib/chart.bas:541`); the upstream Java Chart uses `text`. This path is unreachable from the recipe CLI. |

## 8. Open questions, dead code & risks

:1–6 are comments. Text refusal refers to the plotted y column; do not infer that a categorical x axis is refused.
