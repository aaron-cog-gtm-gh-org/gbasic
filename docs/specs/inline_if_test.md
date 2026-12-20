# inline_if_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Mixed inline/block IF and control transfers fixture: [examples/inline_if_test.bas](../../examples/inline_if_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. `choose(flag)` and `jump(flag)` read a Boolean; `announce()` and `run_subroutine()` have no parameters. These are local functions. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/inline_if_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

GOTO has no return site; GOSUB's bare RETURN resumes after the call. The first `else` after line 20 belongs to the inner IF despite indentation.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| INLINE_IF_TEST-R01 | `examples/inline_if_test.bas:1` | Literal `true` | Execute inline print. | `inline then` |
| INLINE_IF_TEST-R02 | `examples/inline_if_test.bas:3–5` | Literal `false` | Skip block THEN; take inline ELSE. | `block then, inline else` |
| INLINE_IF_TEST-R03 | `examples/inline_if_test.bas:7–8` | Literal `false` | Skip inline THEN; take inline ELSE. | `inline then and else` |
| INLINE_IF_TEST-R04 | `examples/inline_if_test.bas:10–13` | Literal `false` | Skip inline THEN; take block ELSE. | `inline then, block else` |
| INLINE_IF_TEST-R05 | `examples/inline_if_test.bas:15–17` | Literal `true` | Initialize `x=0`; inline assignment changes `x` to 7. | `7` |
| INLINE_IF_TEST-R06 | `examples/inline_if_test.bas:19–22` | Outer `true`, inner `false` | ELSE attaches to nearest IF, so runs inside the outer THEN. | `else matches nearest if` |
| INLINE_IF_TEST-R07 | `examples/inline_if_test.bas:24–29` | Literal `true` | Call `announce`; print then return without a value. | `inline call` |
| INLINE_IF_TEST-R08 | `examples/inline_if_test.bas:31–37` | Flag true / false | Return `yes` / `no`; call in that order. | `yes`, then `no` |
| INLINE_IF_TEST-R09 | `examples/inline_if_test.bas:39–47` | Flag true / false | True jumps to `selected:`; false returns before label. | `inline goto` / `bad`; only true is printed at entry. |
| INLINE_IF_TEST-R10 | `examples/inline_if_test.bas:49–58` | Literal `true` | GOSUB prints and returns to the next statement; function then returns `subroutine done`. | `inline gosub` precedes `subroutine done`. |
| INLINE_IF_TEST-R11 | `examples/inline_if_test.bas:60–66` | `i < 4` before increment; then `i=2` or `i=4` | Start at 0; increment before checks; continue at 2 and break at 4. | `loop 1`, then `loop 3`. |
| INLINE_IF_TEST-R12 | `examples/inline_if_test.bas:68–74` | Three literal `false` conditions | No load, raise, or handler installation; final print runs. | `after inline if`. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–12 | Run fixture | Tracked golden, including print order |
| V02 | 08–09 | Trace true and false for `choose` / `jump` | `yes`, `no` / `inline goto`, `bad` |
| V03 | 10–11 | Call subroutine fixture and trace loop | Subroutine prints then returns; iterations 2 and 4 are not printed. |

## 8. Open Questions, Dead Code & Risks

Lines 4, 7 (THEN), 10 (THEN), 20 (THEN), and 70–72 (THEN actions) are dead. The last three are parser coverage only: no runtime Java dependency on the unused library.
