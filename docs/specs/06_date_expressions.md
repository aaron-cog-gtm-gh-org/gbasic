# 06_date_expressions

## 1. Identity & Role

`examples/datetime_cookbook/06_date_expressions.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.examples.datetime_cookbook.Example06DateExpressions`. Cookbook recipe 6 shows date-expression records used for selection and matching (enumeration is recipe 7, not invoked here). Called standalone or by the cookbook suite; loads `stdlib/dates.bas` (`examples/datetime_cookbook/06_date_expressions.bas:1-10`).

## 2. Entry Contract

`main(args)` ignores arguments; no stdin, mutations to caller state, or globals. It prints nine LF-terminated lines and exits 0 with empty stderr, as observed natively; exact stdout is the unchanged `examples/datetime_cookbook/06_date_expressions.out`.

## 3. Data Structures / Types

Date modifiers produce DAY-precision civil values. Default calendar is Saturday/Sunday with no holidays; the second calendar adds Christmas. Specs are inline records: `nth` number or `"last"`, `weekday` string, `within` period string, `after` date or `{day:15}`, `on_or_after` or `before` date, and `kind:"business"`. Selection returns a date or UNKNOWN; matching returns boolean. No files/keys/templates besides the library import (`examples/datetime_cookbook/06_date_expressions.bas:9-38`; `stdlib/dates.bas:181-226,593-599,635-771`).

## 4. Precision, Date & Quirk Notes

The anchor supplies the scope, not a lower bound in month/quarter mode. `"last"` is indexed from the end; relative before/after instead walk in the named direction with a positive ordinal. `after` and `before` exclude their bounds, `on_or_after` includes it. Date text is YYYY-MM-DD; booleans render lowercase. UNKNOWN is not NOTHING or an error. No clock, timezone, money, or decimal arithmetic.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| D06-R01 | `examples/datetime_cookbook/06_date_expressions.bas:9-13` | Entry | Load dates by relative source path, make empty-options calendar and Monday anchor 2026-08-17. | No print. |
| D06-R02 | `examples/datetime_cookbook/06_date_expressions.bas:15-16` | August month selections | Count eligible Thursdays forward to 3; count eligible Wednesdays backward to last. | Golden 1–2: 2026-08-20 and 2026-08-26. |
| D06-R03 | `examples/datetime_cookbook/06_date_expressions.bas:17-18` | Component bound and quarter | Resolve `{day:15}` to 2026-08-15, start strictly later and find first Tuesday; search Jul–Sep for first Monday regardless of August anchor. | Golden 3–4: 2026-08-18 and 2026-07-06. |
| D06-R04 | `examples/datetime_cookbook/06_date_expressions.bas:20-23` | Compare the same Monday bound | Inclusive search starts at Aug 17 and matches; strict starts Aug 18 and waits until next Monday. | Golden 5–6: 2026-08-17 and 2026-08-24. |
| D06-R05 | `examples/datetime_cookbook/06_date_expressions.bas:25-29` | Prior business day | Build calendar excluding Dec 25; search backward from Dec 28 exclusively, skipping Sun 27, Sat 26 and holiday Fri 25. | Golden 7: 2026-12-24. |
| D06-R06 | `examples/datetime_cookbook/06_date_expressions.bas:31-34` | No fifth Tuesday | August Tuesdays are 4, 11, 18, 25; ordinal 5 is out of range. Call `is_unknown` on result. | Golden 8: `5th Tuesday       : missing = true`. |
| D06-R07 | `examples/datetime_cookbook/06_date_expressions.bas:36-39` | Predicate, then return | Aug 20 is the third eligible Thursday (6, 13, 20); print boolean. | Golden 9: `is 3rd Thursday?  : true`; normal exit. |

## 6. External Calls & Error Propagation

Use upstream `Dates.calendar`, `Dates.select`, and `Dates.matches`; the day literals use the date modifier and print concatenation uses gBASIC rendering. `dates.select` chooses directional or scoped scanning (`stdlib/dates.bas:693-771`) and passes through UNKNOWN on a miss. `dates.matches` tests eligibility and ordinal (`stdlib/dates.bas:635-690`). No error trap; malformed input errors escape, e.g. `dates.select: nth must be positive when searching from an anchor` (`stdlib/dates.bas:726-729`), not used by the fixed recipe.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
|---|---|---|---|
| D06-V01 | R01–R04 | Run fixed main, optionally with ignored args | Exact golden lines 1–6, including labels/spaces and civil dates in §5. |
| D06-V02 | R05–R07 | Same invocation | Exact golden lines 7–9; no stderr or nonzero exit. |
| D06-V03 | R04, R06, R07 | Direct selector/predicate boundary: `nth:"last",after:2026-08-17`; same predicate as recipe on Aug 27 | First raises positive-ordinal refusal above; second is false (fourth Thursday). Extra upstream vectors; neither branch can be induced via main args. |

## 8. Open Questions, Dead Code & Risks

No dead executable lines or unresolved input/dependencies. Do not promote the explanatory mention of `series` or invalid input into executed cases. Use the existing UNKNOWN singleton and formatter rather than Java null or object stringification.
