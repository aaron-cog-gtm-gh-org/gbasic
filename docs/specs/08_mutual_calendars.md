# 08_mutual_calendars

## 1. Identity & Role

`examples/datetime_cookbook/08_mutual_calendars.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.examples.datetime_cookbook.Example08MutualCalendars`. Cookbook recipe 8 intersects availability by combining calendar constraints. Standalone/cookbook-suite entry; loads `stdlib/dates.bas` by relative path (`examples/datetime_cookbook/08_mutual_calendars.bas:1-10`).

## 2. Entry Contract

`main(args)` ignores args; no stdin, globals, or mutable caller state. Native stdout equals ten LF-terminated lines in `examples/datetime_cookbook/08_mutual_calendars.out`; stderr empty, exit 0.

## 3. Data Structures / Types

Each calendar has ordered `weekend` strings, `holidays` DAY dates, and `hours:{open,close}` text. Alice uses default weekend, Christmas holiday and 09:00–17:00; Bob uses explicit Friday, Saturday, Sunday, no holidays, and 10:00–16:30. Merged weekend is an ordered array, not a sorted set; hours retain the original selected strings. Series uses `{every:"business day"}`, `{from,count}`, and a DAY datetime array. No data files, channels, keys, or templates (`examples/datetime_cookbook/08_mutual_calendars.bas:12-30`).

## 4. Precision, Date & Quirk Notes

Calendar merge unions weekend and holidays in first-seen order, intersects hours by max open / min close, and does not reject an empty intersection. Hours are not part of `is_business_day`. Exclusive next business day differs from series start, which is inclusive if already business. Print arrays compactly with quoted string elements and no spaces after commas; render booleans as `true`, daynames capitalized (`stdlib/dates.bas:344-379,905-925`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| D08-R01 | `examples/datetime_cookbook/08_mutual_calendars.bas:9-14` | Entry | Load dates; create Christmas date and Alice/Bob calendars with constraints in §3. | None. |
| D08-R02 | `examples/datetime_cookbook/08_mutual_calendars.bas:16-18` | Merge | Copy Saturday/Sunday from Alice; append Bob's Friday, skip duplicate weekend entries, retain Christmas; choose Bob's later open and earlier close. | Golden 1–2: `merged weekend : ["saturday","sunday","friday"]` and `merged window  : 10:00 to 16:30`. |
| D08-R03 | `examples/datetime_cookbook/08_mutual_calendars.bas:20-25` | First later mutual day | From Wed Dec 23, search strictly forward; Dec 24 qualifies. Check against Alice and Bob separately. | Golden 3–5: `mutual day     : 2026-12-24`, then each `works for ...: true`. |
| D08-R04 | `examples/datetime_cookbook/08_mutual_calendars.bas:27-32` | Enumerate four mutual days, then return | Emit Dec 23 first; after Dec 24 skip Fri 25 (holiday and Bob's weekend), Sat 26 and Sun 27; continue Monday and Tuesday. Extract each `.dayname`. | Golden 6 blank; 7–10 `slot day: ` plus 2026-12-23 (Wednesday), 24 (Thursday), 28 (Monday), 29 (Tuesday), each with full date. Normal exit. |

## 6. External Calls & Error Propagation

Use upstream `Dates.calendar`, `merge`, `nextBusinessDay`, `isBusinessDay`, and `series`. `dates.merge` handles missing hours by skipping that input's constraint (`stdlib/dates.bas:361-378`); dayname is datetime property access, not a locale-dependent formatter. No trap or error path exposed by main. Calendar construction rejects unknown spec fields but copies hours as supplied; consumers parse clock texts where needed (`stdlib/dates.bas:189-197,262-265,361-372`).

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
|---|---|---|---|
| D08-V01 | R01–R02 | Fixed Alice/Bob calendars | Exact golden 1–2; merged holidays still contain Dec 25. |
| D08-V02 | R03–R04 | Fixed Wed Dec 23 | Exact golden 3–10; next vs first-in-series differ by one day; native exit 0 and no stderr. |
| D08-V03 | R02–R04 | Direct upstream checks using fixed calendars | Dec 25 is false for both and merge; merging [] produces empty weekend/holidays and no hours. Two valid calendars with 09:00–10:00 and 11:00–12:00 give merged hours 11:00–10:00 without error. No empty calendars/invalid windows are injectable via main. |

## 8. Open Questions, Dead Code & Risks

No dead executable lines or unresolved calls. Do not sort the weekend array, choose UTC dates, convert working-window strings to formatted minute values, or confuse mutual business-day eligibility with the hours intersection.
