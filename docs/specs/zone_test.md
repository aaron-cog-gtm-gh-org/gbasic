# zone_test

## 1. Identity & Role

`examples/zone_test.bas`, wave 0 (`wave-0-24-time-calendar`), target `org.gbasic.migration.examples.ZoneTest`. Named-zone conversion, exact offsets and DST resolution example. Direct entry; only its own `check` helper is called.

## 2. Entry Contract

`main(args)` ignores args (line 20). Internal `check(label,got,want)` reads its arguments and returns integer `0`; caller overwrites `x` after each check, never reads it; a mismatch is stdout, not a failing process status. No `ENTER`, `STBL` or explicit exit code.

## 3. Files, Keys & Record Layouts

No files, channels, keys or templates. There are three temporary resolution records (`examples/zone_test.bas:53,59,66`), with fields described in §6.

## 4. Precision, Date & Quirk Notes

Civil datetimes are zone-less. `to_zone` treats input as UTC; `from_zone` reads it as local wall time in the named zone. Named `zone_offset(dt,zone)` for this API takes civil local input (naive epoch minus chosen UTC epoch), not the UTC instant form used by one-arg `zone_offset`. The printed offsets in the example are away from transitions. Preserve hour-or-finer precision metadata. Labels retain trailing spaces byte-for-byte.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| ZONE-R01 | `examples/zone_test.bas:11-18` | Each `check` | Compare `string(got)` with `string(want)`; print `ok ` + label for equality, else `MISMATCH ` + label + `: got ` + rendered got + ` want ` + rendered want; return `0` either way. | One stdout line per call. |
| ZONE-R02 | `examples/zone_test.bas:21-29` | Summer `2026-08-17 12:00:00`, winter `2026-01-15 12:00:00` | `to_zone` in order: NY summer −4h, NY winter −5h, Berlin summer +2h, Kolkata +5:30, UTC identity. | Civil results same dates at `08:00:00`, `07:00:00`, `14:00:00`, `17:30:00`, `12:00:00`, respectively; golden lines 1–5. |
| ZONE-R03 | `examples/zone_test.bas:32-34` | NY `2026-08-17 08:00:00` | Convert to UTC and convert that UTC result back to NY. | `2026-08-17 12:00:00`; round-trip equals `ny`; golden 6–7. |
| ZONE-R04 | `examples/zone_test.bas:37-39` | Fixed summer/winter dates | Compute named offsets for NY summer, NY winter and Kolkata summer. | `-4 hours`, `-5 hours`, `5 hours 30 minutes`; golden 8–10. |
| ZONE-R05 | `examples/zone_test.bas:45-48` | Chicago civil `2026-10-15 14:00:00`, `2026-11-19 14:00:00` | Convert each with the offset in effect on that date. | Same dates at UTC `19:00:00`, `20:00:00`; golden 11–12. |
| ZONE-R06 | `examples/zone_test.bas:52-55` | NY `2026-03-08 02:30:00` (gap) | Resolve; then convert gap to UTC and back, shifting forward by the gap duration. | `nonexistent`, `2026-03-08 03:30:00`; golden 13–14. |
| ZONE-R07 | `examples/zone_test.bas:58-63` | NY `2026-11-01 01:30:00` (overlap) | Check kind, earlier, later and default UTC mapping. | `ambiguous`, UTC `05:30:00`, `06:30:00`, `05:30:00` on Nov 1; golden 15–18. |
| ZONE-R08 | `examples/zone_test.bas:66-68` | NY Aug civil input | Check normal kind and equal selected UTC values from the two primitives. | `unique`, both UTC `2026-08-17 12:00:00`; golden 19–20. |
| ZONE-R09 | `examples/zone_test.bas:71-72` | NY `2026-08-17 08:00` at minute precision | Convert to UTC and render without adding seconds. | `2026-08-17 12:00`; golden 21. |

## 6. External Calls & Error Propagation

Builtins `to_zone`, `from_zone`, `zone_offset`, `zone_resolve`, `string`, `print`, plus the date assignment. `zone_resolve` returns the ordered record `{kind,utc,earlier,later}` with datetime values for the last three fields (`src/eval.c:9895-9914`). For unique, all three agree; an overlap chooses the earlier of the two valid candidates; a gap supplies both hypothetical instants and chooses the later one (shift forward, `src/eval.c:4282-4309`). No traps. Named forms reject invalid zones, all-day and time-only values (`src/eval.c:9826-9867`). `GbDateTime` and `GbDuration` provide representation; add zone conversion using named Java zone rules, including the three resolution cases and canonical signed exact offsets.

## 7. Test-Vector Seed Table

No seeded files or global state.

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| ZONE-V01 | ZONE-R01–R09 | Execute fixed examples with a different host timezone as a control. | Byte-exact `examples/zone_test.out`, including trailing spaces. |
| ZONE-V02 | ZONE-R01 | `check("probe", 12, "13")` and `check("probe", 12, "12")`. | `MISMATCH probe: got 12 want 13` and `ok probe`; each returns 0. |
| ZONE-V03 | ZONE-R02–R09 | Direct zone primitive with an invalid IANA name, an all-day date, or a time-only value. | Datetime error 1003 (bad zone or no instant), not a UTC fallback. |

## 8. Open Questions, Dead Code & Risks

The 2026 IANA rules are required; no maintenance of a private daylight-saving table. Do not compare arbitrary Java object identity in `check`; it deliberately compares text. No dead executable lines.
