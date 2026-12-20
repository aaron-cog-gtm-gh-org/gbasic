# while_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Pre-tested WHILE and array indexing fixture: [examples/while_test.bas](../../examples/while_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. No callable functions; loop counters and `items` are local script state. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/while_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

Both loops test before executing their bodies; arrays are zero-based.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| WHILE_TEST-R01 | `examples/while_test.bas:1–5` | `i=0`; continue while `i < 3` | Print counter then increment; stop at `i=3`. | `0`, `1`, `2`. |
| WHILE_TEST-R02 | `examples/while_test.bas:7–11` | `i=5`; test `i < 3` before body | Condition is false on entry; skip `bad`; print `done` after loop. | `done` only. |
| WHILE_TEST-R03 | `examples/while_test.bas:13–18` | `items=["a","b","c"]`; continue while `i < len(items)` | Start at index 0; print current value, increment; stop at length. | `a`, `b`, `c`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–03 | Run fixture | Tracked golden |
| V02 | 01–03 | Count from 0, 2, 3, and 5 to exclusive 3; iterate three items then an empty array | Counters `[0,1,2]`, `[2]`, `[]`, `[]`; elements `[a,b,c]`, `[]`. |

## 8. Open Questions, Dead Code & Risks

Line 9 is dead in the fixed run.
