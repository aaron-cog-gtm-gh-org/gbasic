# 05_business_calendar — local calendar values and observed holidays

## Identity and role
Wave 1 recipe, `examples/datetime_cookbook/05_business_calendar.bas:9–43` → `org.gbasic.migration.examples.datetime_cookbook.Example05BusinessCalendar`. Launcher only. Fixture: same-stem `.out`.

## Entry contract
Ignores `main(args)`. No stdin/global state. Eight LF-terminated lines, no stderr, exit 0.

## Files, keys and layouts
Line 10 loads `../../stdlib/dates.bas`; no data files. Calendar inputs are empty record, `holidays:[datetime]`, or `holidays:[date], observe:"nearest"` as specified below.

## Precision and quirks
Holiday timestamps normalize to date precision; default weekend is Saturday/Sunday; observed days are established at calendar construction. Day counts are signed over (start, end]. All values are authored civil dates and no clock is read.

## Rules and test-vector seeds
Locations refer to `examples/datetime_cookbook/05_business_calendar.bas`. Dates are in 2026.

| Rule/vector | Lines | Input and calculation | Exact output (one line each) |
|---|---|---|---|
| B01 | 12–16 | Default calendar: Aug 17 Monday works; Aug 15 Saturday does not. | `Monday works : true`; `Saturday not : false` |
| B02 | 20–23 | Add Dec 25 09:30:00 as a holiday; from Dec 24, skip it and the weekend. | `after Dec 24 : 2026-12-28` |
| B03 | 26–27 | Add 5 and −1 business days to Aug 17 in Christmas calendar. | `5 bdays on   : 2026-08-24`; `1 bday back  : 2026-08-14` |
| B04 | 31–32 | Count working days after Aug 17 through Aug 21 within default calendar. | `Mon..Fri     : 4 working days` |
| B05 | 37–42 | Saturday July 4 observes Friday July 3 with nearest; negate predicate for Friday and seek next business day after July 2. | `Jul 3 off    : true`; `after Jul 2  : 2026-07-06` |

## External calls and errors
Calls `dates.calendar`, `is_business_day`, `next_business_day`, `add_business_days`, `business_days_between`. No error traps or invalid input.

## Open questions, dead code and risks
No local control-flow branches, no dead code, no unresolved calls. The fixture exercises different calendars without changing global state.
