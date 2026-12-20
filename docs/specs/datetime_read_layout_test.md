# datetime_read_layout_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_read_layout_test.bas) and [stdout oracle](../../examples/datetime_read_layout_test.out). Self-check the read layouts, calendar checks and corresponding renderer. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. The program declares `main(args)` at line 25 and does not read `args`. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Read tokens are case-sensitive by role (M month, m minute); English names are matched without case. Syntax mismatch, first matched-but-invalid layout, and legitimate later matches are distinct. `on error goto next` at line 83 skips the rest of failed assignments and leaves the error message readable until explicitly cleared.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_read_layout_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 16–23 | Stringified actual equals expected / differs | Print `ok` with three spaces or `MISMATCH` with actual and expected; return nothing either way. |
| R02 | 25–46 | First section | Read day-first `07/03/2026` as March 7 and month-first as July 3; short/long names and compact `20260307` as March 7; full time at `14:05:09`; PM `2:05` → `14:05:00`, midnight `12:30 am` → `00:30:00`, noon `12:30 pm` → `12:30:00`; time-only `14:05` keeps minute precision. |
| R03 | 48–57 | Two-digit years | Convert 26, 68, 69, 99 to 2026, 2068, 1969, 1999 respectively; retain input month/day. |
| R04 | 59–67 | Both candidates fit | First layout wins: day-first → March 7, month-first → July 3; bare equality false. |
| R05 | 69–79 | Earlier layouts fail | `03/15` and `15/03` reject month 15 and resolve to March 15; `7 Mar 2026` only fits third layout, yielding March 7. |
| R06 | 81–116 | Trapped invalid layout subjects | Check contradictory Sunday (Saturday actual), unmatched text and listed layouts, January day 32, trailing text, missing year, hour 13 with PM, and non-text input. Check error text fragments at lines 91, 97–98, 103, 106, 109, 112, 115; clear after each refusal. |
| R07 | 118–164 | Calendar validation | Refuse February 29 (2026 and 1900, explain non-leap), February 30 (28 days), April 31 and June 31 (30 days). Accept February 29 in 2024/2000, February 28, April 30 and December 31 in 2026; check exact messages at 134, 138, 142, 146, 157. |
| R08 | 166–179 | Control forms and render | Render ISO date, timestamp with T/Z normalized to space/no Z, and time at second precision; short and long English layouts read and render their original strings. |
| R09 | 181–199 | Malformed data | Assert generic ISO-like date and time sentences for `not a date` and `half past four`; layout-only mismatch mentions `does not fit any of the layouts`. |
| R10 | 201–222 | Recognizable shape with invalid fields | Check exact field faults: month 13 (1–12), hour 25 (0–23), minute 60 / second 61 (0–59), and impossible February 30 in datetime (`date-time`, not `date`). |
| R11 | 224–249 | Weekday and winning error | Wrong weekday names both days; if two layouts fit but fail, name first reading (`02/30/2026` as DD/MM/YYYY gives month 30) and layout count. Later success still wins. One layout does not attach the first-reading clause. Exact text checked at 229, 240, 248. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. Expected refusals resume at the following statement through `on error goto next`; messages are observed and the error is cleared as listed.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus focused checks of the mismatch reporter, POSIX pivot, candidate ordering/fallback, layout refusal and calendar/weekday diagnostic dispatch. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
