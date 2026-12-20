# datetime_lens_operator_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_lens_operator_test.bas) and [stdout oracle](../../examples/datetime_lens_operator_test.out). Compare timestamp buckets with every comparison spelling. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

Each lens compares both operands only down through the selected component, not isolated fields.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_lens_operator_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 1–15 | Always | Read fourteen ISO civil strings with inferred second precision; retain base and its same/next/previous bucket neighbors. |
| R02 | 16–18 | day `=` is true for 23:59:59 the same day | Print `day equals`; otherwise print nothing. |
| R03 | 19–21 | day `<` is true for the following midnight | Print `day less`; otherwise print nothing. |
| R04 | 22–24 | day `<=` is true for same-day equality | Print `day less or equal`; otherwise print nothing. |
| R05 | 25–27 | day `>` is true for the previous day at 23:59:59 | Print `day greater`; otherwise print nothing. |
| R06 | 28–30 | day `>=` is true for same-day equality | Print `day greater or equal`; otherwise print nothing. |
| R07 | 31–33 | day `!=` is true for the next day | Print `day not equal`; otherwise print nothing. |
| R08 | 34–36 | day `!<` is true for same-day equality | Print `day not less`; otherwise print nothing. |
| R09 | 37–39 | day `!>` is true for same-day equality | Print `day not greater`; otherwise print nothing. |
| R10 | 41–43 | month `=` is true for May 31 | Print `month equals`; otherwise print nothing. |
| R11 | 44–46 | month `<` is true for June 1 | Print `month less`; otherwise print nothing. |
| R12 | 48–50 | year `=` is true for December 31, 2026 | Print `year equals`; otherwise print nothing. |
| R13 | 51–53 | year `<` is true for January 1, 2027 | Print `year less`; otherwise print nothing. |
| R14 | 55–57 | hour `=` is true for 14:59:59 | Print `hour equals`; otherwise print nothing. |
| R15 | 58–60 | hour `<` is true for 15:00:00 | Print `hour less`; otherwise print nothing. |
| R16 | 62–64 | minute `=` is true for 14:30:59 | Print `minute equals`; otherwise print nothing. |
| R17 | 65–67 | minute `<` is true for 14:31:00 | Print `minute less`; otherwise print nothing. |
| R18 | 69–71 | second `=` is true for the identical timestamp | Print `second equals`; otherwise print nothing. |
| R19 | 72–74 | second `<` is true for 14:30:21 | Print `second less`; otherwise print nothing. |
| R20 | 76–78 | bare `!=` is true for same day but different time | Print `bare exact unchanged`; otherwise print nothing. |
| R21 | 80–82 | unspaced day `=` is true for same-day equality | Print `old day lens still works`; otherwise print nothing. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. No explicit error trap is used.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus reversed/equal cases for all operator spellings and adjacent buckets. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
