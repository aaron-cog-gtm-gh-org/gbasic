# datetime_zone_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_zone_test.bas) and [stdout oracle](../../examples/datetime_zone_test.out). Check that a zoneless datetime denotes UTC unless converted at a zone boundary. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Use a controlled clock for goldens; exact Tokyo delta assumes the second did not tick between the captured UTC and Tokyo samples. Clocks render only to seconds. No fixed host-local offset is assumed.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_zone_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 15–24 | Check equality / mismatch | Return boolean and print `ok` or `MISMATCH` with label, expected and actual. |
| R02 | 28–32 | Current UTC sample is within 2 seconds of initial epoch | Read current UTC, and named UTC read as UTC; record both checks. |
| R03 | 37–38 | Numeric conversion and epoch agree | Record number(u) = to_epoch(u), and implicit versus explicit UTC delta 0. |
| R04 | 42–43 | Local samples read in local zone | Check `now(local)` epoch within 2 seconds, and local conversion of captured UTC reads back to same epoch. |
| R05 | 47–51 | Tokyo civil digits read as UTC | Record difference of 32400 seconds versus captured UTC. |
| R06 | 54–59 | Unknown zone raises, or no error skips check | Resume after `now(Mars/Olympus)` and assert `unknown timezone` fragment; clear. |
| R07 | 62–67 | Exit status 256 raises | Resume after illegal exit and assert `0..255`; clear. A valid exit would not continue. |
| R08 | 69–78 | Each false result / each true result | Increment mismatches only for false; print blank line, number of checks and mismatches. Golden is 9 and 0. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. Expected refusals resume at the following statement through `on error goto next`; messages are observed and the error is cleared as listed.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden with fixed instant and non-UTC local zone; additional DST/local/UTC, invalid zone and exit boundary cases; force a tick to exercise false counting. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Host time can tick or cross a DST overlap between samples; pin the configured test clock, not the printed result.
