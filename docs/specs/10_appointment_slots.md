# 10_appointment_slots

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/datetime_cookbook/10_appointment_slots.bas`](../../examples/datetime_cookbook/10_appointment_slots.bas) unless otherwise specified.

Standalone slot grid, args ignored (8), no reads/writes except stdout, no stdin, no booking state or warnings for the literals, status 0. Uses Dates and Schedule (9–10).

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| AS-R01 | 12–15 | Civil Monday 2026-08-17, hours 09:00–17:00; 20m exact slot duration, 10m gap, 12:00–13:00 break. |
| AS-R02 | 17–20 | Print `<count> bookable slots on <date>:` then each row in grid order as two spaces, timestamp, ` .. `, timestamp. Date on heading has no time; rows include seconds. |

`stdlib/schedule.bas:23–87` defaults omitted gap to zero; rejects a missing hours window. It moves start to break end on strictly overlapping intervals, and stops when a candidate ends strictly past close (or at its 2000-slot guard). No handler here; valid literals exercise overlap and over-close stop, not validation refusal.

| Vector | Rules | Input → expected |
|---|---|---|
| AS-V01 | AS-R01–02 | `examples/datetime_cookbook/10_appointment_slots.out`: 6 slots before lunch, 8 after, first at 09:00, afternoon at 13:00, end at 16:50. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
