# schedule_test

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/schedule_test.bas`](../../examples/schedule_test.bas) unless otherwise specified.

Standalone arithmetic demonstration using Dates and Schedule (16–18); args unused, no stdin/files/globals, status 0 even when a check prints MISMATCH. Calendar is Mon–Fri default with hours 09:00–17:00 (20–21). Dates render in local civil time with seconds and no zone. Durations are exact seconds.

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| ST-R01 | 7–14 | Compare rendered strings (not Java object identity); print `ok <label>` or `MISMATCH <label>: got <got> want <want>` and always return exact integer 0. Preserve label padding. |
| ST-R02 | 24–47 | Three business dates from 2026-08-17. Ordered sessions Opening 90m, Workshop 2h, Panel 45m, QA 90m, Monster 10h, Closing 1h; 15m gap and 12:00–13:00 Lunch. Check counts, rejected name, start times, one-based QA day and Closing order. |
| ST-R03 | 50–75 | For each placed record, resolve duration by name (zero seconds if none, last match wins). Independently mark bad exact span, out of hours (start < 09:00 or end > 17:00), or lunch intersection (start < 13:00 and end > 12:00). Print all three booleans through check. |
| ST-R04 | 78–91 | 20m slots at 10m gaps around lunch, same calendar. Check count, first start, first afternoon start, last end and every exact span. |

`stdlib/schedule.bas:23–87,89–135` refuses no hours; bumps intersecting intervals to break end and rechecks; an end exactly at close fits. Layout keeps order and rolls a session that fits from a fresh open, but reports oversized or remaining sessions as unplaced. Neither program input nor the calendar literal can provoke module refusal.

| Vector | Rules | Input → expected |
|---|---|---|
| ST-V01 | ST-R01–04 | No input: `examples/schedule_test.out` (17 checks); Monster is the only rejection, QA 09:00 next day, Closing 10:45; 14 slots, final end 16:50. |
| ST-V02 | ST-R01 | Direct check helper: number 2 vs text 2 prints ok and returns 0; true vs false prints MISMATCH and returns 0. |
| ST-V03 | ST-R03–04 | Inject malformed rows into the property calculations: start before open, interior lunch intersection, unknown name, short span; exact touching break endpoints is not overlap. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
