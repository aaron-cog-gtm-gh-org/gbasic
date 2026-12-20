# examples/datetime_exact_comparison_test.bas

| | |
|---|---|
| Source | `examples/datetime_exact_comparison_test.bas` (top-level statements, no `program main`) |
| Golden | `examples/datetime_exact_comparison_test.out` (16 lines, no stderr) |
| Java | `org.gbasic.migration.examples.DatetimeExactComparisonTest` |
| Runtime | `GbCalendar.parseDate/compare/equalThrough/lens` |
| Inputs / side effects | none; stdout only |

## Purpose
Pins exact datetime equality and ordering: equal fields at different precisions are **not** equal; lenses make coarse comparisons explicit; ordering is by instant then precision; `sort` and `unique` use the same rule.

## Comparison rule (`datetime_compare_exact`)
1. Dated values sort before time-only values (`time_only` 0 < 1).
2. Dated: year, month, day; then hour, minute, second. Fields below the precision are stored as their floor (month 1, day 1, 00:00:00), so `2026` compares as 2026-01-01 00:00:00.
3. Ties broken by precision YEAR < MONTH < DAY < HOUR < MINUTE < SECOND.
`=`/`!=` are `compare == 0` / `!= 0`; `<` is `compare < 0`.

## `a {lens}= b` in a condition
Both operands pass through the lens (`datetime_apply_lens`: precision set to the lens, finer fields zeroed/floored), then compared exactly. A lens finer than an operand's precision raises "<lens> lens requires sufficient date/time precision"; a date lens on a time-only value raises "<lens> lens cannot be applied to a time-only value". `x {day}= y` and `x{day}= y` are the same statement (spacing only); Java uses `GbCalendar.equalThrough(left, right, Precision.DAY)` for both.

## Statement-by-statement
| # | Statement | Branch taken | Output |
|---|---|---|---|
| 1 | three `{date}= "2026-05-15"`; `a=b and b=c and a=c` | true | `transitive equality` |
| 2 | `day_value != timestamp_value` (DAY 2026-05-15 vs SECOND 12:05:03) | true (hour differs) | `same day different precision not equal` |
| 3 | `year_value != day_value` (`2026` vs `2026-05-15`) | true | `same year different precision not equal` |
| 4 | `year != june and day != june` | true | `old non-transitive chain removed` |
| 5–6 | `day_value {day}= timestamp_value` (both spellings) | true | `brace day lens`, `old day lens` |
| 7–8 | `month_value {month}= day_value` (both spellings) | true | `brace month lens`, `old month lens` |
| 9 | `day_value < timestamp_value` | true (00:00 < 12:05:03) | `instant ordering` |
| 10 | `sort([s, d, y, m])` all 2026-01-01 00:00:00 at SECOND/DAY/YEAR/MONTH | precision tiebreak | `2026`, `2026-01`, `2026-01-01`, `2026-01-01 00:00:00` |
| 11 | `unique([d1 DAY, d2 SECOND, d3 DAY])` | d3 = d1 dropped | `2`, `2026-05-15`, `2026-05-15 00:00:00` |

Every `if` here has no `else`; the false branch prints nothing. Java keeps each `if` (the false branches are not reachable with these constants, same as the source).

## Java mapping notes
* `sort` → `List.sort(GbCalendar::compare)` (stable; ties impossible here since all four precisions differ).
* `unique` → first occurrence of each exactly-equal value, in input order (`unique(List)`, unit-tested with a repeated later element).
* `len(...)` printed as a whole number (`2`).
