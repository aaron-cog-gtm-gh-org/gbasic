# negated_comparison_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Negated comparisons and comparison modifier fixture: [examples/negated_comparison_test.bas](../../examples/negated_comparison_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. No external parameters. `pass through` receives comparison operands and operator read-only and returns `compare(left, operator, right)`. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/negated_comparison_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

Do not turn either operator into an inclusive relation. This fixture covers ordered integers only.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| NEGATED_COMPARISON_TEST-R01 | `examples/negated_comparison_test.bas:5–15` | For `left` = 3, 4, 5 and right 4: `left !>= 4` | Evaluate not-greater-or-equal on ordered integers (less than). | Only `3 !>= 4 true`. |
| NEGATED_COMPARISON_TEST-R02 | `examples/negated_comparison_test.bas:17–27` | For `left` = 3, 4, 5 and right 4: `left !<= 4` | Evaluate not-less-or-equal on ordered integers (greater than). | Only `5 !<= 4 true`. |
| NEGATED_COMPARISON_TEST-R03 | `examples/negated_comparison_test.bas:1–3, 29–38` | Compare `n=3` with 4 using `!>=`; `m=5` with 4 using `!<=` | Pass original operator and operands through modifier; return builtin comparison result. | `modifier !>= true`, then `modifier !<= true`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–03 | Run fixture | Tracked golden |
| V02 | 01–03 | Compare 3, 4, 5 against 4 with each operator, plain and with modifier | `true/false/false` for `!>=`; `false/false/true` for `!<=` (ordered operands). |

## 8. Open Questions, Dead Code & Risks

Prints at lines 10, 14, 18, 22 are unreachable with the literal operands.
