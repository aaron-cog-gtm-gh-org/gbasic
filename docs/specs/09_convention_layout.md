# 09_convention_layout

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/datetime_cookbook/09_convention_layout.bas`](../../examples/datetime_cookbook/09_convention_layout.bas) unless otherwise specified.

Standalone convention planner, args ignored (10), no stdin or file IO, status 0. Loads Dates and Schedule (11–12). Civil date starts 2026-08-17, Mon–Fri business calendar 09:00–17:00; generate three dates including Monday (14–16).

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| CL-R01 | 18–31 | Layout ordered named sessions Opening keynote 90m, Workshop A 2h, Panel 45m, Deep dive 90m, All-day marathon 10h, Closing 1h. Exact durations, gap 15m, lunch noon–13:00. |
| CL-R02 | 32–34 | Print scheduled records in order: `day <one-based day>  <start> .. <end>  <name>`; dates have seconds. |
| CL-R03 | 35–37 | After all scheduled records emit each rejected name as `UNPLACED: <name> (fits in no working day)`. Empty lists produce no lines. |

`stdlib/schedule.bas:47–61,89–135` starts bumped sessions exactly when an intersecting break ends, accepts the close boundary, rolls a whole session forward if it fits a fresh day, and reports a session too long for a fresh day without moving the cursor. No error handler; literals are valid.

| Vector | Rules | Input → expected |
|---|---|---|
| CL-V01 | CL-R01–03 | Fixed program: `examples/datetime_cookbook/09_convention_layout.out`; workshop 13:00 Monday, Deep dive 09:00 Tuesday, Closing follows despite marathon rejection, and reject prints last. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
