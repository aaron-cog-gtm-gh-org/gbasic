# 07_recurring_schedules

## 1. Identity & Role

`examples/datetime_cookbook/07_recurring_schedules.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.examples.datetime_cookbook.Example07RecurringSchedules`. Cookbook recipe 7 enumerates four recurrence rules. Standalone/cookbook-suite entry with relative import of `stdlib/dates.bas` (`examples/datetime_cookbook/07_recurring_schedules.bas:1-10`).

## 2. Entry Contract

`main(args)` ignores args and reads no stdin or global state. Native exits 0 with empty stderr and 24 stdout lines (including three blank lines), matching `examples/datetime_cookbook/07_recurring_schedules.out`.

## 3. Data Structures / Types

Specs have `every` period name or duration, optional nested `when:{nth?, weekday}` where weekday is text or array, optional `at` clock string, or `roll:"backward"`. Bounds are `{from,through}` inclusive or `{from,count}`. Calendars: default weekend and empty holidays, then payroll calendar with Feb 13 excluded. Series returns ordered datetime arrays. No persisted records, channels, files, keys or templates (`examples/datetime_cookbook/07_recurring_schedules.bas:12-47`).

## 4. Precision, Date & Quirk Notes

DAY dates render YYYY-MM-DD; `at` attaches a civil clock and these values render with seconds, including `"9:15"` as `09:15:00`. Period modes use Monday-first weeks and whole calendar months. Stepping uses original start + step×k for each occurrence; a holiday roll changes only output, not the next anchor. Missing `nth` under `when` means every matching day, not one default occurrence (`stdlib/dates.bas:453-456,461-479,601-632,774-827,830-928`). No DST, money or decimal arithmetic.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| D07-R01 | `examples/datetime_cookbook/07_recurring_schedules.bas:9-14` | Entry | Load dates, default calendar, Jan 1 and Jun 30 DAY bounds. | None. |
| D07-R02 | `examples/datetime_cookbook/07_recurring_schedules.bas:16-20` | Monthly board loop | Inclusive period mode; use selector nth=3 Thursday, attach 14:00, print each match until exhausted. | Golden 1–6: Jan 15, Feb 19, Mar 19, Apr 16, May 21, Jun 18, each `board: YYYY-MM-DD 14:00:00`. |
| D07-R03 | `examples/datetime_cookbook/07_recurring_schedules.bas:22-31` | Payroll loop | Holiday Feb 13; emit six dates from Jan 2 every 14 days. Leave business anchors unchanged; roll Feb 13 back to Feb 12 without resetting step. | Golden 7 blank; 8–13 `pay:   ` plus Jan 2, Jan 16, Jan 30, Feb 12, Feb 27, Mar 13 in full date format. |
| D07-R04 | `examples/datetime_cookbook/07_recurring_schedules.bas:33-40` | Weekly standup loop | From Aug 17, enumerate all Mon/Wed/Fri in each week, attach 09:15, stop after five emitted. | Golden 14 blank; 15–19 `standup: ` with Aug 17, 19, 21, 24, 26 at `09:15:00`. |
| D07-R05 | `examples/datetime_cookbook/07_recurring_schedules.bas:42-49` | Monthly billing loop then return | Count four, reference Jan 31 plus k civil months independently: clamp days where requested day doesn't exist. | Golden 20 blank; 21–24 `bill:  ` plus Jan 31, Feb 28, Mar 31, Apr 30. Normal exit. |

## 6. External Calls & Error Propagation

Use `Dates.calendar` and `Dates.series`. `series` validates shape and bounds, dispatches period vs stepping, applies roll/clock at emission, and returns when a bound or cap is met (`stdlib/dates.bas:524-537,601-632,830-928`). In period mode, entries before `from`, UNKNOWN selections, and exceptions do not emit; a day after `through` ends enumeration. This program has no catch; a malformed direct invocation with only `from` raises `dates.series: bounds need through: or count:`, and a zero interval raises `dates.series: every cannot be zero` (lines 842-844,900-903). Neither input arises from main.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
|---|---|---|---|
| D07-V01 | R01–R02 | Fixed main; monthly board through Jun 30 | Exact golden 1–6, six occurrences, no July. Supplemental exact-bound case: through Jan 15 emits Jan 15; through Jan 14 emits none. |
| D07-V02 | R03 | Fixed payroll; Feb 13 holiday | Exact golden 7–13, including Feb 12 then Feb 27 (not Feb 26). |
| D07-V03 | R04 | Fixed weekly weekday array, count five | Exact golden 14–19, no Aug 28; preserves occurrence order. |
| D07-V04 | R05 | Fixed Jan 31 anchor and count four | Exact golden 20–24, restores 31 in March; empty stderr, exit 0. |
| D07-V05 | R02–R05 | Direct series, omit through/count; separately use zero duration and positive count | Refusals in §6; main has no argument-controlled error path. |

## 8. Open Questions, Dead Code & Risks

No executable dead code or unresolved calls. The comment on predicate agreement is not a call to `dates.matches` in this recipe. Translating to cumulative `plusMonths` or rolling the stepping cursor as well as the output date would change results; reuse `Dates.series`.
