# duration_sign_scale_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/duration_sign_scale_test.bas) and [stdout oracle](../../examples/duration_sign_scale_test.out). Exercise fieldwise duration negation and whole-second scaling. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Compare via total months and total seconds; fieldwise unary negation leaves shape intact. Scaling tolerates relative floating error 1e-9 but rejects real fractional values; calendar is checked before seconds.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/duration_sign_scale_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 12–20 | Negation and addition | Negate hour, 90 minutes, year+days and compound month/day/hour/minute/second without reshaping. Zero stays zero, double negative returns 3 weeks, variable negation is -45 minutes; 1 day plus -6 hours becomes 18 hours. |
| R02 | 22–34 | Each sample / any comparison false | For seven signed and calendar shapes compare negation with subtraction from zero, and double negation with original. Print `differs:` or `twice differs:` and mark false for any failure; final summary true. |
| R03 | 35–39 | Other types | Unknown survives negation; subtract a day from March 10, print March 9; USD 2.50 negates to -2.50. |
| R04 | 42–49 | Integral results | Print 30 minutes, 20 minutes, 1 second, 3 minutes, 1 hour, 1 minute 30 seconds, 2 months and 6 hours in operation order. |
| R05 | 50–62 | Fractional results | Reject 2.5 seconds, 3600/7 (514.2857143 seconds), .06 seconds and 2.5 months; use seconds-specific or months-specific message, print with source expression and clear each error. |
| R06 | 64–65 | Explicit rounding | Round 3600/7 to 514; scale one second and print `8 minutes 34 seconds`. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. Expected refusals resume at the following statement through `on error goto next`; messages are observed and the error is cleared as listed.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus duration shape versus equality, sign cancellation, seconds/calendar refusals and integral calendar/fixed scaling. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
