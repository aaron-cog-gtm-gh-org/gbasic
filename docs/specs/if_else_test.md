# if_else_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Block IF/ELSE fixture: [examples/if_else_test.bas](../../examples/if_else_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. No callable functions; `x` is assigned 2. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/if_else_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

Equality uses `=`; the nested ELSE clauses belong to their respective IFs.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| IF_ELSE_TEST-R01 | `examples/if_else_test.bas:1–5` | Literal `true` | Take THEN, not ELSE. | `true branch` |
| IF_ELSE_TEST-R02 | `examples/if_else_test.bas:7–11` | Literal `false` | Take ELSE, not THEN. | `false branch` |
| IF_ELSE_TEST-R03 | `examples/if_else_test.bas:13–22` | `x > 1`; nested `x = 2` | The outer ELSE prints `bad` when false; when true, the inner ELSE prints `bad` unless `x = 2`. | `nested true` for 2; otherwise `bad`. |
| IF_ELSE_TEST-R04 | `examples/if_else_test.bas:24–32` | `x < 1`; nested `x = 2` in ELSE | The outer THEN prints `bad` when true; otherwise the inner ELSE prints `bad` unless `x = 2`. | `nested else` for 2; otherwise `bad`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–04 | Run fixture with assigned `x = 2` | Tracked golden |
| V02 | 03–04 | Evaluate nested decisions at `x = 0`, `1`, `2`, `3` | Both lines `bad` except for 2, which prints `nested true`, then `nested else`. |

## 8. Open Questions, Dead Code & Risks

`bad` arms on lines 4, 8, 18, 21, 25, and 30 are dead in the fixed entry point; the variable-based paths have alternate branch vectors.
