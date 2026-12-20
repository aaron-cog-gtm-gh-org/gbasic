# while_break_continue_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. WHILE control transfers fixture: [examples/while_break_continue_test.bas](../../examples/while_break_continue_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. No callable functions; each loop initializes its counter independently. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/while_break_continue_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

The first check is before increment; the other two check after increment. CONTINUE retests the WHILE guard.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| WHILE_BREAK_CONTINUE_TEST-R01 | `examples/while_break_continue_test.bas:1–8` | Unconditional WHILE, `i=3` breaks | Start at 0; test before printing and incrementing. | `0`, `1`, `2`, no `3`. |
| WHILE_BREAK_CONTINUE_TEST-R02 | `examples/while_break_continue_test.bas:10–17` | `i < 5` before increment, `i=3` after increment | Continue at 3, otherwise print; stop after printing 5. | `1`, `2`, `4`, `5`. |
| WHILE_BREAK_CONTINUE_TEST-R03 | `examples/while_break_continue_test.bas:19–31` | Unconditional WHILE; after increment, `i < 2`, else `i=4`, else remaining | Continue at 1; break at 4; print at 2 and 3. | `2`, `3`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–03 | Run fixture | Tracked golden |
| V02 | 01–03 | Trace each loop independently | Stop before 3; skip 3 but reach 5; skip 1 and stop before 4, respectively. |

## 8. Open Questions, Dead Code & Risks

None.
