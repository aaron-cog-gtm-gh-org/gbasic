# dates_lib_test — imported date modifiers

## Identity and role
Standalone Wave 1 example, `examples/dates_lib_test.bas:1–13` → `org.gbasic.migration.examples.DatesLibTest`. The launcher is the only caller. Golden: `examples/dates_lib_test.out`.

## Entry contract
`demo(args)` ignores its CLI string array; no stdin or global state. Prints three LF-terminated lines, no stderr, exit 0.

## Files, keys and layouts
Line 2 loads `../stdlib/dates.bas`; no data files or records.

## Precision and quirks
Line 4 assigns a day-precision literal; `today` is a local variable, never the clock. Imported assign modifiers return day-precision values. Next Monday is strictly later.

## Rules and test-vector seeds
Locations refer to `examples/dates_lib_test.bas`.

| Rule/vector | Lines | Input and computation | Exact output |
|---|---|---|---|
| L01 | 4, 6–7 | Fix 2026-05-15; modifier takes last day of that month. | `2026-05-31` |
| L02 | 9–10 | From the same Friday, advance to next Monday. | `2026-05-18` |
| L03 | 12 | Get the weekday name of the original date, not either derived date. | `Friday` |

## External calls and errors
The end-of-month and next-Monday modifiers delegate to the module's `_end_of_month` and `_next_weekday(value, "Monday")` respectively (`stdlib/dates.bas:95–105`); direct call to `dates.dayname`. No error trap.

## Open questions, dead code and risks
No branches, dead code, unresolved calls or time dependency.
