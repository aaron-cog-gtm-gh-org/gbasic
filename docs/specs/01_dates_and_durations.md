# examples/datetime_cookbook/01_dates_and_durations.bas

| | |
|---|---|
| Source | `examples/datetime_cookbook/01_dates_and_durations.bas` (`program main(args)`) |
| Golden | `examples/datetime_cookbook/01_dates_and_durations.out` (11 lines, no stderr) |
| Java | `org.gbasic.migration.examples.datetime_cookbook.Example01DatesAndDurations` |
| Runtime | `GbCalendar.parseDate/plus/minus`, `GbDurations.literal/multiply`, `GbPrint.format` |

## Purpose
Cookbook recipe 1: a datetime carries its precision (year/month/day/minute here) and renders at it; durations are values; adding one follows the accountant's month rule.

## Statement-by-statement
| Line | Statement | Output |
|---|---|---|
| 9–12 | `{date}=` `"2026"`, `"2026-03"`, `"2026-03-15"`, `"2026-03-15 09:30"` | precisions YEAR, MONTH, DAY, MINUTE |
| 14–17 | `print "year value : " + y` … | `year value : 2026`, `month value: 2026-03`, `date value : 2026-03-15`, `minute prec: 2026-03-15 09:30` |
| 20–21 | blank; three literals joined by ` / ` | `durations  : 90 minutes / 2 days / 1 hour 20 minutes` (authored units kept) |
| 26–28 | blank; `jan31 + 1 month` | `Jan 31 + 1 month  = 2026-02-28` |
| 29 | `jan31 + (1 month) * 3` → `3 months` then one clamp | `Jan 31 + 3 months = 2026-04-30` |
| 30–31 | `feb29 + 1 year` | `Feb 29 + 1 year   = 2025-02-28` |
| 32 | `jan31 + 1 month - 1 day` (left-assoc) | `back off month-end: 2026-02-27` |

`string + datetime`/`string + duration` concatenates the value's rendering (Java `GbPrint.format`). No branches, no errors; the program has a single path.
