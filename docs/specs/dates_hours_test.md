# dates_hours_test — elapsed and added business time

## Identity and role
Standalone Wave 1 example, `examples/dates_hours_test.bas:21–83` → `org.gbasic.migration.examples.DatesHoursTest`. The launcher is the only caller. Exact labels and spaces: `examples/dates_hours_test.out`.

## Entry contract
Ignores `main(args)`; no stdin/globals. Output uses LF. Normal exit 0. `check` reports mismatches without changing status.

## Files, keys and layouts
Line 22 loads `../stdlib/dates.bas`; no data files. Calendar configuration: `hours:{open:"9:00",close:"17:00"}` with optional `holidays:[date]` (lines 23, 46–47).

## Precision and quirks
All clocks are fixed civil datetimes at second precision; durations are exact days-and-smaller values, compared canonically for the law (71), textually for `check` (13). Working window includes open, excludes close; an addition that uses exactly all remaining time lands AT close.

## Rules and test-vector seeds
Locations below refer to `examples/dates_hours_test.bas`. All dates are in 2026. Each row is a fixture vector; use tracked stdout for exact labels.

| Rule/vector | Lines | Input, calculation and expected result |
|---|---|---|
| H01 | 12–19 | Compare `string(got)` against `string(want)`; print `ok LABEL` on equality, otherwise `MISMATCH LABEL: got GOT want WANT`; return 0. Equal rendered timestamp/text and different duration/text seed the two arms. |
| H02 | 23–34 | Aug 17 13:00 +4h → 17:00; 15:00 +4h → Aug 18 11:00; 09:00 +8h → 17:00; 10:00 +8h → Aug 18 10:00. |
| H03 | 37–41 | Aug 17 06:00 +1h and Aug 15 11:00 +1h both → Aug 17 10:00; Aug 15 11:00 +0h → Aug 17 09:00. |
| H04 | 44–52 | Aug 14 16:00 +4h → Aug 17 12:00; Dec 24 15:00 +4h with Christmas blocked → Dec 28 11:00; Aug 17 10:00 −2h → Aug 14 16:00. |
| H05 | 55–64 | Between Aug 17 13:00 and itself +4h, Aug 17 15:00 and Aug 18 11:00, Aug 14 15:00 and Aug 17 11:00, or Aug 15 08:00 and Aug 17 13:00 → `4 hours`. Equal endpoints → `0 seconds`; Aug 17 11:00→Aug 14 15:00 → `-4 hours`. |
| H06 | 67–75 | For each of 1h, 4h, 90m, 20h measured from Aug 17 10:30, take the business-time difference to the result of adding n; latch false if any duration differs from n, finish all and check true. |
| H07 | 78–82 | Monday 10:00 and 09:00 pass working-time predicate; Monday 17:00 and Saturday 11:00 fail. |

## External calls and errors
Calls `calendar`, `add_business_hours`, `business_hours_between`, `is_business_time` in the loaded module. No traps, no invalid arguments and no expected stderr.

## Open questions, dead code and risks
No unresolved calls or dead statements. H01 mismatch and H06 law-failure latch are designed to expose regressions rather than to execute on healthy inputs.
