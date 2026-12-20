# datetime_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_test.gb) and [stdout oracle](../../examples/datetime_test.out). Contrast inferred precisions with day/month comparison lenses. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Precision is part of exact identity but does not enter a lens comparison.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_test.gb`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 1–3 | Always | Read May 15 at day precision, May 15 12:05:03 at second precision, May 2026 at month precision. |
| R02 | 5–7 | Day and timestamp differ exactly | Print `different precision` or skip. |
| R03 | 9–11 | Day fields agree | Print `same day` or skip. |
| R04 | 13–15 | Month and day differ exactly | Print `different month precision` or skip. |
| R05 | 17–19 | Month fields agree | Print `same month` or skip. |
| R06 | 21–25 | May 16 sorts after May 15 | Print `later` or skip. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. No explicit error trap is used.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus exact-equal, reverse ordering and differing month cases. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
