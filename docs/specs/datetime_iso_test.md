# examples/datetime_iso_test.bas

| | |
|---|---|
| Source | `examples/datetime_iso_test.bas` (`program main( args )` + `function check`) |
| Golden | `examples/datetime_iso_test.out` (8 section headers, blanks, 21 `ok   ...` lines, no stderr) |
| Java | `org.gbasic.migration.examples.DatetimeIsoTest` |
| Runtime | `GbCalendar.parseDateTime`, `GbTimeError.trap` |

## Purpose
ISO 8601's `T` separator, `Z`, and numeric offsets, which `datetime_strip_zone` normalises before the one strict scanner runs. An offset denotes an instant and is converted to **UTC** civil time.

## `check` (returns `nothing`)
`ok   ` + label (three spaces) or `MISMATCH label: got X, want Y` (**with** a comma — differs from the other self-checking files).

## Parsing algorithm (`parse_date_value_why`)
1. Empty text or ≥ 64 chars → generic refusal.
2. If length ≤ 10, or char 10 is not space/`T`: no zone handling (so `2026-03-07`'s `-07` is never an offset).
3. Else char 10 becomes a space. If length > 11 and the last char is `Z`/`z`: drop it (offset 0).
4. Else scan right-to-left from the end down to index 12 for `+`/`-`. The first found must be followed by exactly `HH`, `HHMM` or `HH:MM` with HH ≤ 23 and MM ≤ 59, otherwise the whole parse fails. Offset = ±(HH·3600 + MM·60), the suffix is removed.
5. Strict scan: `YYYY`, `-MM`, `-DD`, ` hh`, `:mm`, `:ss`; precision is the last part present; anything else (wrong separator, wrong length, trailing text) fails with no reason.
6. Calendar check (`date_parts_fault`) names a reason (e.g. "February 2026 has 28 days").
7. Nonzero offset: civil value − offset seconds, precision kept.
`{datetime}` then forces SECOND precision. Failures: reason present → "`TEXT` is not a real date-time -- REASON"; otherwise "datetime modifier expects an ISO-like date-time string" (error 1003).

## Vectors
| Label | Input | Result |
|---|---|---|
| T parses / agrees with space | `2026-03-07T14:05:09` / `… 14:05:09` | `2026-03-07 14:05:09`, equal |
| Z is a no-op / with a space / +00:00 | `…T14:05:09Z`, `… 14:05:09Z`, `…+00:00` | `2026-03-07 14:05:09` |
| +02:00 goes BACK | | `2026-03-07 12:05:09` |
| -05:00 goes FORWARD | | `2026-03-07 19:05:09` |
| +0200, +02 | | same as `+02:00` |
| crosses a year | `2026-01-01T00:30:00+02:00` | `2025-12-31 22:30:00` |
| and a month | `2026-03-01T00:30:00+02:00` | `2026-02-28 22:30:00` |
| minute / hour precision | `…T14:05Z`, `…T14Z` | `2026-03-07 14:05:00`, `2026-03-07 14:00:00` |
| bare date / month / year | `2026-03-07`, `2026-03`, `2026` | midnight at SECOND precision |
| refusals | `2026-03-07Z`, `…+99:00`, `…+` (bare sign), `…09x`, `2026-03-07X14:05:09` | message contains `ISO-like` |

The refusals run under `on error goto next`; each `check` reads `error.message` then `error.clear()`. Java: `GbTimeError.trap(() -> parseDateTime(text))` returns the message ("" when nothing was raised, which would print MISMATCH, as gBASIC would).

## Not ported (outside this program's inputs)
A fractional second (`…:09.5`) is cut and warned (2123) by gBASIC's `{datetime}`/`{time}`; the Java parser refuses it instead. No program in this wave uses one.
