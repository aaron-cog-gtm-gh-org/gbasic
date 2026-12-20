# datetime_lens_test

## 1. Identity & Role

Wave 0, batch `wave-0-23-time-calendar`. [Source](../../examples/datetime_lens_test.bas) and [stdout oracle](../../examples/datetime_lens_test.out). Demonstrate assignment narrowing and equality against text. Standalone example with no source-level caller or library load.

## 2. Entry Contract

Run once, no required arguments or stdin. No global/session input; the zone example uses the clock and system-local zone. Writes only to stdout for this fixture and completes normally.

## 3. Files, Keys & Record Layouts

No file channels, records or persistent state. The tracked stdout oracle is test input, not program input.

## 4. Precision, Date & Quirk Notes

An assignment lens changes displayed precision; comparison lenses also parse text.

## 5. Exhaustive Business Rules & Branches

All line ranges refer to `examples/datetime_lens_test.bas`. Comments between the cited statements are explanatory, not executable.

| Rule | Lines | Trigger | Observable result |
| --- | --- | --- | --- |
| R01 | 1–4 | Always | Read `2026-05-15 14:30:20`; the year lens narrows assignment to year precision and prints `2026`. |
| R02 | 6–8 | Value matches parsed text `2026-05` through month | Print `same month`; no output on a nonmatch. |
| R03 | 10–12 | Value matches parsed text `2026-05-15` through day | Print `same day`; no output on a nonmatch. |
| R04 | 14–16 | Value matches parsed text `2026-05-15 14` through hour | Print `same hour`; no output on a nonmatch. |
| R05 | 18–20 | Value matches parsed text `2026-05-15 14:30` through minute | Print `same minute`; no output on a nonmatch. |
| R06 | 22–24 | Value matches parsed text `2026-05-15 14:30:20` through second | Print `same second`; no output on a nonmatch. |

## 6. External Calls & Error Propagation

No external programs or services. The operations above are interpreter builtins and operators. No explicit error trap is used.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| V01 | All | Execute the literal fixture as written | Byte-for-byte stdout as linked above, including spacing and order |
| V02 | Conditional and refusal rules above | Neighbor and negative controls for the fixture inputs | Golden plus differing minute text and narrowing checks. |

## 8. Open Questions, Dead Code & Risks

No dynamic callees or commented-out executable code. Scope is the constructs used by this example, not all possible modifier inputs.
