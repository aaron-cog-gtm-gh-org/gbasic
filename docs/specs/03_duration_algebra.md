# examples/datetime_cookbook/03_duration_algebra.bas

| | |
|---|---|
| Source | `examples/datetime_cookbook/03_duration_algebra.bas` (`program main(args)`) |
| Golden | `examples/datetime_cookbook/03_duration_algebra.out` (15 lines, no stderr) |
| Java | `org.gbasic.migration.examples.datetime_cookbook.Example03DurationAlgebra` |
| Runtime | `GbDurations.literal/add/subtract/multiply/divide/compare/equal/field`, `GbTimeError.trap` |

## Purpose
Cookbook recipe 3: exact parts (weeks…seconds) have a fixed length and order/total; calendar parts (years, months) do not, and gBASIC refuses to pretend. Algebra rules are in `docs/specs/datetime_arithmetic_test.md`.

## Statement-by-statement
| Line | Output |
|---|---|
| 8–12 | `1h + 30m        = 1 hour 30 minutes`, `2h - 30m        = 1 hour 30 minutes`, `45m * 4         = 3 hours`, `1 day / 2       = 12 hours`, `signed          = -1 hour -30 minutes` |
| 14 | blank |
| 15–19 | `90m > 1h        : true`, `25h > 1 day     : true`, `90m = 1h30m     : true`, `1 week = 7 days : true`, `1 month = 30d   : false` |
| 23–27 | `on error goto next`; `x = (1 month) > (30 days)` raises 1003; blank; `refused: a month has no fixed length; compare exact durations or use dates.between`; `error.clear()` |
| 30–31 | `t = 1 hour 30 minutes` → `total_seconds   = 5400` |
| 32–36 | `mth.total_seconds` raises → `refused: a month has no fixed length; total_seconds requires an exact duration` |

## Error handling mapping
`on error goto next` continues at the next statement with `error.message` set. Java: `GbTimeError.trap(statement)` runs the one statement and returns its message (or "" if none was raised); the following prints are unconditional, matching the source. `x` is never assigned when the comparison raises.
