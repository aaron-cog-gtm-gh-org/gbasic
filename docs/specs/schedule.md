# schedule

## 1. Identity & Role

`stdlib/schedule.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.stdlib.Schedule`. An import-only library for cutting appointment slots and packing ordered sessions into caller-selected days. It does not manage bookings (`stdlib/schedule.bas:4-21`). Callers include `examples/schedule_test.bas:36-37,78` and datetime cookbook recipes 09 and 10. Its only loaded library is sibling `dates.bas`.

## 2. Entry Contract

| Export | Positional, read-only parameters | Return |
|---|---|---|
| `slots(day, spec, cal)` | Civil date (reassigned through the day lens), slot-spec record, calendar record (`stdlib/schedule.bas:64-74`) | Ordered array of slot records; empty if nothing fits (`stdlib/schedule.bas:80-86`). |
| `layout(plan, days, cal)` | Plan record, ordered array of civil dates, calendar record (`stdlib/schedule.bas:89-106`) | Record of scheduled sessions and unplaced names; values are not written back to the arguments (`stdlib/schedule.bas:113-134`). |

No main, command-line processing, stdin, stdout, global state or exit status owned by the library. Errors escape to the caller. Both exports check the presence of calendar hours first, even for empty inputs.

## 3. Data Structures / Types

| Value | Shape and use |
|---|---|
| Calendar | `hours: {open, close}`; values go to `dates.at` as clock strings or durations. No read of holidays or weekend fields (`stdlib/schedule.bas:23-28,65-68,90,104-105`). |
| Slot spec | `length` duration; optional `gap` duration (defaults to zero) and `breaks` array (`stdlib/schedule.bas:69-84`). |
| Plan | `sessions: [{name, length}]` (normally text and duration), optional `gap` and `breaks`; `name` is copied without conversion (`stdlib/schedule.bas:91-95,109-123,131`). |
| Break | `{at, length}`: a time to resolve onto each civil day and a duration. A supplied break name or other extra field is ignored. Internal shape `{bs, be}` is start and end datetime (`stdlib/schedule.bas:30-42`). |
| Outputs | Slot `{starts, ends}` datetimes; scheduled record `{name, starts, ends, day}` with one-based position in input `days`, not day-of-month. Layout outer record `{scheduled, unplaced}` keeps these key orders (`stdlib/schedule.bas:83,99-103,113,134`). |

No files, channels, keys, templates, storage, or side effects.

## 4. Precision, Date & Quirk Notes

- `{day}=` discards finer time precision. `dates.at` attaches the time through duration addition; ordinary nonzero clock offsets here render with seconds, but midnight as a zero time addition retains DAY precision (`stdlib/dates.bas:461-479`). No timezone conversion or monetary/decimal arithmetic. Preserve native date/duration operations rather than using a Java floating-point time grid.
- Break overlap is strict at both endpoints: ending at break start or starting at break end is allowed. Slot/session end exactly at close is allowed. Gap is applied after a placement only; a collision restarts the session at break end without an extra gap (`stdlib/schedule.bas:44-58,78-84,110-115`).
- Input arrays use zero-based indexing, but the day loop runs 1 through count inclusive. No business-day filtering, date sorting/deduplication, or automatic choice of dates: the calendar is used for its hours only. Breaks are consumed in caller order, resolved anew for each selected day (`stdlib/schedule.bas:30-39,64-74,99-107`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| SCH-R01 | `stdlib/schedule.bas:20-28,65,90` | Import; then either export starts | Load sibling dates; test `has(cal,"hours")`. Missing raises; present returns the field unmodified. | Exact refusal in §6, or continue with that hours record. |
| SCH-R02 | `stdlib/schedule.bas:30-42` | Resolve breaks for a day | Start empty; return it when breaks absent; otherwise iterate even if array is empty; resolve each start with `dates.at(dd,b.at)` and append end `bs+b.length`. | Same-order intervals, no sort or clipping. |
| SCH-R03 | `stdlib/schedule.bas:44-62` | Find start for a proposed span | `c=cur,moved=true,guard=0`. At most 50 passes; reset moved false, increment guard and visit every interval. When `c < be && c+length > bs`, set `c=be` and moved true; otherwise leave state. Repeat only after a move and below cap. | Return final start, even if still colliding after the last permitted pass. |
| SCH-R04 | `stdlib/schedule.bas:64-77` | Initialize slots | Truncate day; compute open/close, default gap to zero or use supplied value; resolve breaks; empty output and zero guard. Each attempt increments guard, up to 2,000. | Slots start from opening; no weekend/holiday test. |
| SCH-R05 | `stdlib/schedule.bas:78-87` | Each slot candidate | Bump start and add requested length. If end is strictly later than close, return prior slots; else append start/end and set cursor to end plus gap. At cap return accumulated array. | Exact close is accepted; oversized first candidate returns empty; non-progress can produce 2,000 entries. |
| SCH-R06 | `stdlib/schedule.bas:89-107` | Initialize layout / start each day | Pick supplied gap or zero; read sessions, initialize outputs and session index zero. For each one-based day position, break if all sessions consumed, else truncate that date, resolve window and breaks, reset cursor to opening. | Honors supplied order or skips day setup if no sessions remain. |
| SCH-R07 | `stdlib/schedule.bas:108-115` | Unconsumed session fits at cursor | Read current session without consuming it yet. Bump start; compute end. If end at/before close, append record for this day; advance cursor by gap after end and increment session index. | Session stays whole; result order follows input. |
| SCH-R08 | `stdlib/schedule.bas:116-126` | Candidate end after close | Bump again from opening using this day's breaks. If fresh end is also after close, append its name to `unplaced`, increment index, and leave cursor unchanged; otherwise break this day's inner loop without incrementing index. | Oversized session does not block later sessions; a session that can fit fresh is retried whole on next day. |
| SCH-R09 | `stdlib/schedule.bas:127-136` | Inner loop ends; outer loop exhausts or breaks | Move to next supplied day if applicable. Append names of any remaining sessions in order; return outer record. | No days means all sessions unplaced; no sessions means both arrays empty (with hours present). |

## 6. External Calls & Error Propagation

- `load dates from "dates.bas"` (`stdlib/schedule.bas:21`) is the only import. `dates.at` at lines 38, 67-68, 104-105 performs the day lens and time conversion described in §4. Port using upstream `Dates.at`. Builtins `has`, `append`, `count`, indexing/member access, and datetime arithmetic are used at the cited rule sites. There are no traps or recovery paths.
- Missing hours raises `schedule: the calendar has no hours: { open:, close: } window` at `stdlib/schedule.bas:25:13`. Native `tests/negative_schedule_no_hours.bas` exits 1 with empty stdout and stderr matching its `.err`, including the loader path `tests/../stdlib/schedule.bas`. Other missing or invalid fields or invalid arithmetic are delegated to gBASIC operations; there is no schedule-specific diagnostic for them.

## 7. Test-Vector Seed Table

Unless indicated: day is Mon 2026-08-17, window 09:00–10:00, all time endpoints below render with seconds, and input records remain unchanged.

| Vector | Rules | Inputs | Expected |
|---|---|---|---|
| SCH-V01 | R01 | `slots(mon,{length:20 minutes},dates.calendar({}))` | Exact refusal in §6; native negative fixture. Test layout with missing hours too, even with empty arrays. |
| SCH-V02 | R02–R05 | Sat 2026-08-15, length 30m, omit gap and breaks; repeat on a marked holiday | Two slots 09:00–09:30 and 09:30–10:00 on the supplied day; no business-day filter (Saturday case observed natively). |
| SCH-V03 | R03–R05 | Length 61m; separately zero seconds | Empty for 61m; 2,000 identical 09:00–09:00 entries for zero, no warning. Both observed natively. |
| SCH-V04 | R02–R05 | Length 15m, breaks in this unsorted input order: 09:30–09:45 then 09:15–09:35 | 09:00–09:15 (exact touch), then 09:45–10:00 (bump on first scan, then earlier-in-array break on rescan). Native probe. |
| SCH-V05 | R02–R08 | `examples/schedule_test.bas:20-48,77-91`: 09:00–17:00, lunch 12:00–13:00; six convention sessions with 15m gap, then 20m slots with 10m gap | Five scheduled, `["Monster"]` unplaced; Workshop 13:00, QA on day 2 at 09:00, Closing 10:45. Slots: 14, indexes 0/6 start 09:00/13:00, last ends 16:50. Tracked fixture stdout matches natively. |
| SCH-V06 | R06–R09 | Sessions empty with one day; one A (30m) with no days; then A (30m), B (45m) with only Monday | Both empty; then only A unplaced; then A on day 1 09:00–09:30 and B unplaced. Native probe. |
| SCH-V07 | R02–R05 | 09:00–17:00, length 1m, 51 adjacent one-minute breaks supplied in reverse order starting with 09:50–09:51 down to 09:00–09:01 | First pass advances to 09:01; pass 50 to 09:50. First slot is 09:50–09:51 despite the remaining break, observed natively with no warning. |

## 8. Open Questions, Dead Code & Risks

No unreachable executable code or unresolved call targets found. Source has no validation for positive length/gap, sorted/nonoverlapping breaks, or a coherent hours window; do not add those restrictions silently. The caps are early returns, not errors. The fresh-day check is on the *current* day with its resolved breaks, not a search of future dates. Preserve this distinction, field order, and one-based day numbering. Upstream runtime date/duration support and `Dates.at` cover the observed arithmetic; the packing algorithm and located missing-hours refusal are new library behavior, not new generic runtime capabilities.
