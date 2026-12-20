# dates_calendar_test — business-day calendar checks

## Identity and role
Standalone Wave 1 example, `examples/dates_calendar_test.bas:16–131` → `org.gbasic.migration.examples.DatesCalendarTest`. The interpreter/Java launcher is the only caller. The fixture is `examples/dates_calendar_test.out`.

## Entry contract
`main(args)` ignores its CLI string array. No globals or stdin. Normal status 0; output is LF-terminated, preserving the labels' trailing spaces. Failed checks print a mismatch, not a nonzero exit.

## Files, keys and layouts
Line 17 loads `../stdlib/dates.bas`; no data files. Calendar inputs are records with optional weekend names, date-array holidays, observation policy and hours (open/close strings). Lines 77–78 read `hours.open` and `hours.close` from the merged calendar.

## Precision and quirks
`{date}=` parses authored civil values. Calendar holidays ignore time, signed counts are integral, and calendar months clamp at month-end. Comparisons in `check` use rendered strings (so a date can equal a string). There is no wall clock.

## Rules and test-vector seeds
All line references are in `examples/dates_calendar_test.bas`. The table supplies input and expected values for each vector; the fixture supplies the exact printed labels for C02–C10.

| Rule/vector | Lines | Input, computation and expected result |
|---|---|---|
| C01 | 7–14 | If rendered got/want agree, print `ok LABEL`; otherwise print `MISMATCH LABEL: got GOT want WANT`. Return 0 in either case. Equal rendered date/text hits success; unequal boolean values hit mismatch. |
| C02 | 20–30 | Empty calendar: Aug 17 (Mon) is working, Aug 15 (Sat) is not. Add holiday Dec 25 09:30:00: Dec 25 is not working despite lookup at day precision. |
| C03 | 34–44 | From Dec 24 next working day is Dec 28; previous from Dec 28 is Dec 24 (skip Christmas and weekend). Aug 14 +1 → Aug 17, Aug 17 +5 → Aug 24, Aug 17 −1 → Aug 14; Aug 15 +0 stays Aug 15 even though closed. |
| C04 | 47–52 | Count over (start, end]: Aug 17→21 = 4, 17→24 = 5, reverse = −5, same day = 0. |
| C05 | 59–71 | Merge Alice's Christmas and Bob's Fri/Sat/Sun weekend. For each of 14 dates starting Dec 21 compare merged predicate to Alice AND Bob; first or any discrepancy latches false (does not break), otherwise true. Each iteration adds one day. |
| C06 | 74–86 | Merge 9:00–17:00 with 10:00–16:30 → 10:00–16:30; Alice/Bob next day after Dec 23 is Dec 24, working for both. |
| C07 | 92–104 | July 4 holiday: nearest makes July 3 off and July 6 working, next after July 2 is July 6; forward makes July 6 off and July 3 working; no observation leaves July 3 working. |
| C08 | 108–118 | Nearest on Sun Aug 16 blocks Mon Aug 17. Forward on Aug 15 and 16 blocks Aug 17 AND Aug 18; Aug 19 is working. |
| C09 | 121–124 | Jan 31→Feb 28 counts one month and adding one calendar month to Jan 31 yields Feb 28. |
| C10 | 125–130 | June 15, 1990→Aug 17, 2026 counts 36 years, 434 months; Aug 17→24 counts 7 days; Feb 28→Jan 31 counts −1 month. |

## External calls and errors
Calls `calendar`, `is_business_day`, `next_business_day`, `previous_business_day`, `add_business_days`, `business_days_between`, `merge`, and `between` from the loaded module; no error trap or deliberately invalid operand. Fixed fixtures exercise both predicate outcomes and all signed count paths.

## Open questions, dead code and risks
No unresolved calls or dead statements. The failure arm of C01 and the false latch in C05 are guards against regression; specific healthy fixture inputs do not trigger them.
