# dates_select_test — selector, matching and recurring calendar series

## Identity and role
Standalone Wave 1 example, `examples/dates_select_test.bas:18–165` → `org.gbasic.migration.examples.DatesSelectTest`, called only by the launcher. Exact check labels and padding are in `examples/dates_select_test.out`.

## Entry contract
`main(args)` ignores its argument array; no stdin or globals. LF output, exit 0 on normal completion, including reported mismatches or caught refusals.

## Files, keys and layouts
Line 19 loads `../stdlib/dates.bas`; no data files, file keys or channels. Selectors are records with the vocabulary in S13, calendar records use S14, and series bounds use `from` plus either `through` (inclusive) or `count`. Series results are zero-based arrays.

## Precision and quirks
All anchors are authored dates in 2026. Rules use day precision except the stamped board meeting (second precision). Weekday values are ISO numbers (Monday=1). Missing fifth Tuesday is `unknown`, not an error or `nothing`. Before/after are strict unless prefixed with `on_or_`. Modified roll stays within the month. Step/roll do not accumulate drift.

## Rules and test-vector seeds
Locations refer to `examples/dates_select_test.bas`. Lines 19–21 set up the empty calendar (Sat/Sun weekend) and anchor Aug 17. Rows supply fixture vectors; check rendering is defined by S01.

| Rule/vector | Lines | Input, calculation and expected result |
|---|---|---|
| S01 | 9–16 | Equal rendered got/want prints `ok LABEL`; unequal prints `MISMATCH LABEL: got GOT want WANT`. Return 0 either way. Seed with equal date/text and unequal boolean values. |
| S02 | 24–31 | In Aug: third Thu = Aug 20; last or −1st Wed = Aug 26; fifth Tue missing (test `is_unknown`). Q3 first Mon = July 6; year's first Fri = Jan 2; week of Aug 19 last working day = Aug 21. |
| S03 | 34–41 | First Tue after day-of-month 15 = Aug 18; business day before Dec 28 with Dec 25 holiday = Dec 24. Mon on-or-after Aug 17 gives Aug 17, strictly after gives Aug 24; bare Fri picks Aug 21. |
| S04 | 44–46 | Find Oct 31 from Oct 15, then roll: modified → Oct 30, forward → Nov 2. |
| S05 | 49–55 | Third Thu rule matches Aug 20, not Aug 13; business-kind rejects Sat Aug 15. |
| S06 | 58–70 | Monthly third Thursday at 14:00 from Jan 1 through June 30 emits 6 dates, first Jan 15 14:00:00. Iterate all and latch false on any nonmatching third Thursday (expected true). |
| S07 | 73–76 | Exclude Mar 19 from monthly third Thursday Jan–June; leaves 5, no added replacement. |
| S08 | 79–92 | Jan 2 first pay date, six dates stepping two weeks. Feb 13 holiday rolls backward to Feb 12 at index 3; index 4 still Feb 27. Iterate all, latch false on any nonbusiness payday (expected true). |
| S09 | 96–99 | Four monthly dates from Jan 31: index 1 clamps to Feb 28, index 2 returns to Mar 31. |
| S10 | 103–117 | Weekly when Mon/Wed/Fri with no nth emits all candidates. From Aug 17 count 6, first Aug 17, index 3 Aug 24. For each, independently latch false for weekday not 1/3/5 or selector mismatch (expected true). |
| S11 | 120–125 | Monthly day 15 with month array [1,7] emits Jan 15/July 15 only. July date also matches scalar month 7. |
| S12 | 128–130 | Business-day stepping from Dec 23, count 3, Christmas calendar: index 2 Dec 28. |
| S13 | 138–151 | Probe Jan 5 with all selector fields: weekday [Mon], day 5, month 1, kind business, except [Jan 12], nth 1, within month, after and on_or_after Jan 1, before and on_or_before Dec 31, roll forward, at 09:00, every month, when first Mon. Discard Boolean result; no exception means accepted. If error, compare `refused: MESSAGE` against `accepted` (mismatch) then clear error. Seed error branch with an unrecognized field. |
| S14 | 156–164 | Probe calendar with weekend [Sat], holidays [July 4], observe nearest, hours 09:00–17:00. Discard returned calendar; same accepted/refused and clear logic as S13. Seed refusal with a selector-only field (e.g. nth). |

## External calls and errors
`dates.calendar`, `select`, `matches`, `series`, `is_business_day` and the built-ins `is_unknown`, `count`, `string`. `on error goto next` at 144 and 156 resumes after the respective probe on refusal; the next branch reads `error.message` before `error.clear()`. The fixed positive vocabulary probes do not refuse. No other expected errors or warnings.

## Open questions, dead code and risks
No unresolved calls or dead statements. Failing predicate latches and the refusal-reporting arms are regression detectors, not expected golden paths. Vocabulary acceptance is not the same as a true predicate result (145).
