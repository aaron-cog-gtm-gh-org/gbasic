# examples/datetime_arithmetic_test.bas

| | |
|---|---|
| Source | `examples/datetime_arithmetic_test.bas` (79 lines, `program main(args)` + `function check`) |
| Golden | `examples/datetime_arithmetic_test.out` (36 lines, all `ok ...`, no stderr) |
| Java | `org.gbasic.migration.examples.DatetimeArithmeticTest` |
| Runtime | `GbCalendar.parseDate/plus/minus/between`, `GbDurations.literal/add/subtract/multiply/divide/compare/equal` |
| Inputs / side effects | none; `args` unused; stdout only |

## Purpose
Self-checking test of docs/datetime_design.md §4: the accountant's month rule (years/months first, day clamped, then exact parts), datetime − datetime, duration algebra, and duration comparison.

## `function check(label, got, want)` (lines 11–18)
* Compares `string(got) = string(want)` — the **rendered text** of both sides, so a datetime is compared with an ISO string and a boolean with `true`/`false`.
* Equal → prints `ok ` + label. Unequal → `MISMATCH ` + label + `: got ` + string(got) + ` want ` + string(want) (no comma). Returns 0 (assigned to `x`, unused).
* Java: `check(String, Object, Object)` with `GbPrint.format` as `string()`; both branches tested (`TimeCalendarGoldenTest.selfCheckingHelpersReportMismatchesNamingBothSides`).

## Semantics exercised (src/eval.c)
* `{date}= "YYYY-MM-DD"` → datetime at DAY precision; `"YYYY-MM-DD hh:mm:ss"` → SECOND precision. Renders at its precision.
* `dt + duration` (`add_duration_to_datetime`, sign +1): `dm = years*12 + months`; month index `year*12 + month-1 + dm` re-split with floor; day clamped to `days_in_month`; then `day += weeks*7 + days`, `hour/minute/second +=`, `normalize_datetime`; precision promoted to SECOND only if hours/minutes/seconds nonzero. `dt - duration` is the same with sign −1 (Java: `minus` = `plus(negate(d))`, identical because every component is negated before the month step).
* Clamping is lossy: `(Jan31 + 1 month) - 1 month` = `2026-01-28` (pinned).
* `dt - dt` → exact duration `duration_from_totals(0, timegm(a) - timegm(b))`: civil seconds, no zone. Negative differences render every component negative (`-1 day -1 hour -30 minutes`) because C/Java division truncates toward zero.
* Duration literals keep authored units (`90 minutes` stays `90 minutes`); every arithmetic result is canonical via `duration_from_totals(months, seconds)` → years, months, days, hours, minutes, seconds (weeks never produced).
* `duration * n` / `n * duration` / `duration / n`: totals scaled; months must stay whole ("cannot scale a duration with months or years by a non-integer"), seconds must stay whole ("that duration would be %.10g seconds, ..."), `/ 0` → "division by zero". Not reached by this program but implemented and unit-tested.
* Ordering `< <= > >=` on two durations: if either has nonzero months → error 1003 "a month has no fixed length; compare exact durations or use dates.between"; else compare total seconds.
* Equality `= !=`: `(months, seconds)` totals equal. `1 month = 30 days` is false (months ≠ seconds).
* `contains(array, value)` uses the same equality (Java: `GbDurations.equal` over the list).

## Line-by-line vectors (all from the golden; every line prints `ok <label>`)
| Label | Expression | Want |
|---|---|---|
| Jan31 + 1 month | `2026-01-31 + 1 month` | `2026-02-28` (clamp) |
| Jan31 + 1 month + 1 day | left-assoc: clamp then +1 day | `2026-03-01` |
| Feb29 + 1 year | `2024-02-29 + 1 year` | `2025-02-28` |
| Mar31 + 1 month | | `2026-04-30` |
| Feb01 + 1 month | | `2026-03-01` |
| Mar31 - 1 month | | `2026-02-28` |
| Jan31 + 13 months | literal `1 year 1 month` (13 months as one step) | `2027-02-28` |
| (Jan31+1mo)-1mo | | `2026-01-28` |
| dt - dt | `2026-03-15 10:00:00 - 2026-03-14 08:30:00` | `1 day 1 hour 30 minutes` |
| dt - dt (negative) | reversed | `-1 day -1 hour -30 minutes` |
| dt - itself | | `0 seconds` |
| 1h + 30m / 2h - 30m | | `1 hour 30 minutes` |
| 45m * 4 / 4 * 45m | commutative | `3 hours` |
| 1 day / 2 | | `12 hours` |
| 30m - 2h | | `-1 hour -30 minutes` |
| 1mo + 1mo / 7mo + 7mo | | `2 months` / `1 year 2 months` |
| (1 month) * 3 | | `3 months` |
| (1 month) + (2 days) | | `1 month 2 days` |
| ordering: 90m>1h, 1h<90m, 2h>90m, 25h>1 day, 1 week>=7 days, 59m<=1h | | `true` |
| equality: 90m=1h30m, 1yr=12mo, 1wk=7d, 3wk=21d, 1mo!=30d | | `true` |
| 1mo=30d, 1mo=31d | | `false` |
| contains([30m,1h,90m], 60m) / (…, 2h) | | `true` / `false` |

## Java mapping notes
* Each gBASIC `x = check(...)` becomes a statement call; the returned 0 is discarded as in the source.
* `literal("…")` reproduces an authored duration literal (unit words singular/plural; repeated unit rejected at construction time).
* Branches not reached by the golden (MISMATCH) are unit-tested directly.
