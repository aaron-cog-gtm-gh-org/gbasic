# examples/datetime_cookbook/02_components.bas

| | |
|---|---|
| Source | `examples/datetime_cookbook/02_components.bas` (`program main(args)`) |
| Golden | `examples/datetime_cookbook/02_components.out` (9 lines, no stderr) |
| Java | `org.gbasic.migration.examples.datetime_cookbook.Example02Components` |
| Runtime | `GbCalendar.parseDate/field/lens`, `GbPrint.format` |

## Purpose
Cookbook recipe 2: dot fields extract numbers, lenses truncate to a coarser datetime, and a field finer than the precision is `unknown`. Field rules are the table in `docs/specs/datetime_fields_test.md`.

## Statement-by-statement (`d {date}= "2026-03-15 09:30:45"`, a Sunday)
| Line | Output |
|---|---|
| 9 | `year 2026, month 3, day 15` |
| 10 | `clock 9:30:45` (numbers, not zero-padded) |
| 14 | `weekday 7 (Sunday)` |
| 15 | `is a workday: false` (`7 <= 5`) |
| 16 | `day of year : 74` |
| 19 | `time of day : 9 hours 30 minutes 45 seconds` |
| 23–25 | blank; `m {month}= d` → `month value      : 2026-03  (precision month)` |
| 26 | `its .day is known: false` (`not is_unknown(m.day)`) |

No branches; the boolean results render as `true`/`false`.
