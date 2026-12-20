# duration_modifier_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/duration_modifier_test.bas) and [stdout oracle](../../examples/duration_modifier_test.out). Convert whole numeric seconds, rendered text and already typed durations. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Text preserves authored fields, whereas numeric conversions normalize to days/hour/minute/second. Calendar and fixed totals are separate.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/duration_modifier_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 9–16 | Whole signed seconds | 15552000 renders 180 days and compares equal to scaling one second by n; total_seconds matches n. ±90 render signed minute/seconds, 0 renders `0 seconds`. |
| R02 | 19–25 | Duration text and round-trip | Preserve `2 hours 30 minutes` (9000 seconds), `24 hours`, `1 month 3 days`. The text of `1 year + 2 weeks + 5 seconds` reads equal by totals. |
| R03 | 28 | Already typed | 45 minutes passes through unchanged. |
| R04 | 31–43 | Trapped refusal | 2.5 is not whole seconds, parsecs is an unknown unit, `1.5 hours` has a non-integral part, boolean is unsupported. Print prefixed errors; clear each. |
| R05 | 45 | Explicit round | Round 2.5 to 3, convert and print `3 seconds`. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. Expected refusals resume at the following statement through `on error goto next`; messages are observed and the error is cleared as listed.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus numeric/text equivalence, calendar versus fixed and individual invalid modifier inputs. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
