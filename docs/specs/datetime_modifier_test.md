# datetime_modifier_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_modifier_test.bas) and [stdout oracle](../../examples/datetime_modifier_test.out). Demonstrate the forced second-precision datetime conversion. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Bare comparison distinguishes precision even when stored civil digits coincide.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_modifier_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 6–11 | Always | Read date-only and full text with datetime, filling midnight in the first. Print `2026-05-15 00:00:00`, `2026-05-15 12:05:03`, then `datetime`. |
| R02 | 13–15 | Same civil day | Print `same day via lens`, else nothing. |
| R03 | 17–19 | Full values unequal | Print `different instant`, else nothing. |
| R04 | 21–25 | Midnight datetime unequal to day-precise date | Print `datetime is second-precise, date-only is day-precise`, else nothing. |
| R05 | 27 | Always | Add two hours to midnight, print `2026-05-15 02:00:00`. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. No explicit error trap is used.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus midnight versus day precision and nonmatching day branches. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
