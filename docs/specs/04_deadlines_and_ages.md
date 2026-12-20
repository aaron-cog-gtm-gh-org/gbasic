# 04_deadlines_and_ages — elapsed time versus calendar distance

## Identity and role
Wave 1 recipe, `examples/datetime_cookbook/04_deadlines_and_ages.bas:8–34` → `org.gbasic.migration.examples.datetime_cookbook.Example04DeadlinesAndAges`. No caller except the launcher. Fixture: same-stem `.out`.

## Entry contract
`main(args)` ignores arguments; no stdin/global state. Seven LF-terminated lines, no stderr, exit 0.

## Files, keys and layouts
Line 9 loads `../../stdlib/dates.bas`; no data files or records.

## Precision and quirks
Subtraction returns an exact duration with signed day/hour/minute/second components. Division of two fixed durations returns their numeric ratio. `dates.between` measures completed calendar units, respecting the rule that one month after Jan 31 clamps to Feb 28. The variable `today` is a fixed date.

## Rules and test-vector seeds
Locations refer to `examples/datetime_cookbook/04_deadlines_and_ages.bas`.

| Rule/vector | Lines | Input and calculation | Exact output (one line each) |
|---|---|---|---|
| D01 | 11–14 | Subtract Mar 14 08:30 from Mar 15 10:00, 2026; then reverse. | `exact gap    : 1 day 1 hour 30 minutes`; `backwards    : -1 day -1 hour -30 minutes` |
| D02 | 18–22 | Deadline Sep 30 minus today Aug 17, 2026; divide by 1 day, then use `between` with days. | `days left    : 44`; `same, direct : 44` |
| D03 | 25–27 | June 15, 1990 to Aug 17, 2026: whole years and months. | `age in years : 36`; `age in months: 434` |
| D04 | 31–33 | Jan 31 to Feb 28, 2026: month distance after clamp. | `Jan31->Feb28 : 1 month(s)` |

## External calls and errors
Calls `dates.between` for days, years and months; arithmetic uses fixed durations for subtraction/division. No traps or invalid inputs.

## Open questions, dead code and risks
No branches, dead code or unresolved calls. Do not substitute a live clock for the authored date.
