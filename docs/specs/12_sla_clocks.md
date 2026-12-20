# 12_sla_clocks

## 1. Identity & Role

`examples/datetime_cookbook/12_sla_clocks.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.examples.datetime_cookbook.Example12SlaClocks`. Cookbook recipe 12 computes deadlines and elapsed working time in a civil calendar. Standalone/cookbook-suite entry with search-path `load dates` (`examples/datetime_cookbook/12_sla_clocks.bas:1-12`).

## 2. Entry Contract

`main(args)` ignores args; no stdin, mutable caller state or globals. Native stdout matches all seven LF-terminated lines in `examples/datetime_cookbook/12_sla_clocks.out`, with one blank line, empty stderr, exit 0.

## 3. Data Structures / Types

Calendar `{hours:{open:"9:00",close:"17:00"}}`, default Saturday/Sunday weekend; holiday calendar adds DAY-precision 2026-12-25. Arrivals and deadlines are second-precision civil datetimes; fixed work budgets and elapsed working time are exact durations. Arrivals form an ordered array of four. Dates' `.dayname` is capitalized text. No files, channels, keys or templates beyond library load (`examples/datetime_cookbook/12_sla_clocks.bas:10-34`).

## 4. Precision, Date & Quirk Notes

Working time counts only overlap with each working window. Starting on a nonbusiness day or at/after close when adding forward starts at next business open; equality at close while consuming the last of the remaining budget returns that close, not tomorrow. Separately, being at close does not satisfy the business-time predicate. Use signed exact elapsed seconds, not floating-point hours or UTC conversions (`stdlib/dates.bas:963-982,997-1061`). The explanatory exact-close case and round-trip law are not explicitly asserted in this main.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| D12-R01 | `examples/datetime_cookbook/12_sla_clocks.bas:9-12` | Entry | Load dates; set 09:00–17:00 calendar. | None. |
| D12-R02 | `examples/datetime_cookbook/12_sla_clocks.bas:14-22` | Loop over 4 arrivals | Add exactly 4 working hours each. Mon Aug 17 09:30 stays in window; Mon Aug 17 15:00 uses 2h Mon + 2h Tue; Fri Aug 14 16:00 uses 1h Fri + 3h Mon; Sat Aug 15 11:00 starts at Mon 09:00. End loop after 4. | Golden 1–4 due at Aug 17 13:30 Monday, Aug 18 11:00 Tuesday, Aug 17 12:00 Monday, Aug 17 13:00 Monday, each with seconds and exact `in … (weekday)  ->  due … (weekday)` framing. |
| D12-R03 | `examples/datetime_cookbook/12_sla_clocks.bas:24-28` | Elapsed time across weekend | Fri Aug 14 15:00–17:00 plus Mon Aug 17 09:00–11:00; weekend contributes zero. | Golden 5 blank; 6 `opened Friday 15:00, closed Monday 11:00 = 4 hours of work time`. |
| D12-R04 | `examples/datetime_cookbook/12_sla_clocks.bas:30-35` | Add across holiday and weekend, then return | Thu Dec 24 15:00 consumes 2h to close; skip Fri Christmas and weekend; consume 2h from Mon opening. | Golden 7 `Christmas Eve 15:00 + 4 business hours = 2026-12-28 11:00:00`; normal exit. |

## 6. External Calls & Error Propagation

Use upstream `Dates.calendar`, `addBusinessHours` and `businessHoursBetween`. The first arithmetic routine checks hours, rejects calendar months/years, handles positive/zero and negative traversal, and errors when its 10,000-day search is exhausted. The elapsed routine intersects each day's interval with `[a,b]`, negates for reversed endpoints and caps its scan at 10,000 civil days (`stdlib/dates.bas:946-950,971-1062`). No recipe catch or exposed invalid input. Missing hours is `dates: business-hours arithmetic needs a calendar with hours: { open:, close: }`; a one-month direct input produced `dates: business-hours arithmetic needs an exact duration; a month has no fixed length` at `stdlib/dates.bas:1000:13`, exit 1.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
|---|---|---|---|
| D12-V01 | R01–R02 | Fixed four arrivals, default weekend | Exact golden 1–4; native weekday names and exact work budgets in §5. |
| D12-V02 | R03–R04 | Fixed elapsed and Christmas runs | Exact golden 5–7; status 0, stderr empty. |
| D12-V03 | R02–R03 | Direct add 4 hours to Mon Aug 17 13:00; direct elapsed from start to result | Due exactly at Mon 17:00:00, elapsed `4 hours`; observed in native probe. |
| D12-V04 | R02–R03 | Direct add 1 month to Mon Aug 17 13:00 with hours; separately use a valid duration and calendar without hours | Exact §6 refusals. First observed natively; neither is injectable via main args. |

## 8. Open Questions, Dead Code & Risks

No dead executable code or unresolved call targets. Keep the 17:00 deadline on the same day when the final budget fits exactly. Do not calculate by adding wall-clock hours, use a holiday-free calendar for Christmas Eve, or round elapsed values through decimal hours.
