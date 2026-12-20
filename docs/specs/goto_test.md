# goto_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Function-local GOTO fixture: [examples/goto_test.gb](../../examples/goto_test.gb), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. One local function, `normalize(x)`, reads numeric `x` without mutating it. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/goto_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Results go to stdout; the builtin-shadowing note `[2102]` goes to stderr.

## 4. Precision, Date & Quirk Notes

The label belongs to the function, not the top level. An early Java return preserves this forward jump with no side effects.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| GOTO_TEST-R01 | `examples/goto_test.gb:1–7` | `x < 0` | Jump to `negative:`; return integer 0. | Caller gets 0. |
| GOTO_TEST-R02 | `examples/goto_test.gb:1–7` | `x >= 0` | Do not jump; return original `x`. | Caller gets `x`, including at 0. |
| GOTO_TEST-R03 | `examples/goto_test.gb:9–10` | Top-level execution | Call `normalize` for 5, then -3. | Two lines: `5`, `0`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–02 | `normalize(-3)`, `normalize(0)`, `normalize(5)` | 0, 0, 5 |
| V02 | 03 | Run fixture | Tracked stdout golden and native stderr note `[2102]` at `examples/goto_test.gb:1:1` |

## 8. Open Questions, Dead Code & Risks

None.
