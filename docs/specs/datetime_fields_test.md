# examples/datetime_fields_test.bas

| | |
|---|---|
| Source | `examples/datetime_fields_test.bas` (`program main(args)` + `function check`) |
| Golden | `examples/datetime_fields_test.out` (31 `ok ...` lines, no stderr) |
| Java | `org.gbasic.migration.examples.DatetimeFieldsTest` |
| Runtime | `GbCalendar.parseDate/field/lens`, `GbDurations.literal/field` |

## Purpose
docs/datetime_design.md §3: dot fields extract numbers from datetimes and durations; lenses truncate; a field finer than the value's precision is `unknown`.

## `check` — identical shape to datetime_arithmetic_test (`ok ` / `MISMATCH label: got X want Y`, returns 0).

## Datetime fields (`datetime_field_value`)
| Field | Available when | Value |
|---|---|---|
| `precision` | always | `year`…`second` |
| `year` | dated | number |
| `month` | dated and ≥ MONTH | 1–12 |
| `day` | dated and ≥ DAY | 1–31 |
| `hour`/`minute`/`second` | precision ≥ HOUR/MINUTE/SECOND | number |
| `weekday` | dated and ≥ DAY | ISO 1=Mon … 7=Sun |
| `dayname` | dated and ≥ DAY | `Monday`…`Sunday` |
| `day_of_year` | dated and ≥ DAY | 1–366 |
| `time` | ≥ HOUR | exact duration since midnight, canonical (`9 hours 30 minutes 45 seconds`) |
| other name | — | error 1003 "datetime has no field 'NAME'" |
Unavailable → `unknown` (Java `GbPrint.Missing.UNKNOWN`), never 0.

## Duration fields (`duration_field_value`)
`years months weeks days hours minutes seconds` return components **as stored** (a literal's weeks stay weeks). `total_seconds` = exact seconds; a month-bearing duration raises "a month has no fixed length; total_seconds requires an exact duration". Other names raise "duration has no field 'NAME'".

## Vectors (each prints `ok <label>`)
`d = 2026-03-15 09:30:45` (a Sunday): year 2026, month 3, day 15, hour 9, minute 30, second 45, precision `second`, weekday 7, dayname `Sunday`; `2026-03-16` weekday 1 and `weekday <= 5` true; day_of_year 74; `2024-12-31` day_of_year 366; time `9 hours 30 minutes 45 seconds`.
`m {month}= d`: year 2026, month 3, `is_unknown(m.day)` true, precision `month`.
`day_only {day}= d`: hour unknown, time unknown, weekday 7.
`r = { at: d }`: `r.at.year` 2026 (field access chains through a record; Java reads the map entry then the field).
`1 year 2 months 3 weeks 4 days 5 hours 6 minutes 7 seconds`: components 1..7 as stored.
`1 hour 30 minutes`.total_seconds 5400; `2 days`.total_seconds 172800.

## Java mapping notes
Numbers are `Long` (gBASIC numbers render without a decimal point when whole). The `m.day` known/unknown checks use identity with `Missing.UNKNOWN` (`is_unknown`).
