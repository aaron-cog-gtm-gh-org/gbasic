# on_error_goto_next_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Frame-scoped error handling fixture: [examples/on_error_goto_next_test.bas](../../examples/on_error_goto_next_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. `unarmed()` and `armed()` take no parameters. No return from `unarmed` after the raise; `armed` returns string `fallback`. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/on_error_goto_next_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. Output is stdout only.

## 4. Precision, Date & Quirk Notes

`number("abc")` raises code 1003, source `invalid conversion` (`src/eval.c:43332`). `error.source` only inspects; it cannot replace bare `error`. An already-pending raise is not overwritten by absorbing a new raise.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| ON_ERROR_GOTO_NEXT_TEST-R01 | `examples/on_error_goto_next_test.bas:14–18` | Unarmed callee attempts `number("abc")` | Abandon `y` assignment and unwind frame. | No `3a: NOT PRINTED`, no `returned`. |
| ON_ERROR_GOTO_NEXT_TEST-R02 | `examples/on_error_goto_next_test.bas:20–27` | Armed callee attempts same conversion | Abandon `y` assignment; mark the frame pending; bare `error` consumes pending and takes fallback return. | `fallback`; no caller error. |
| ON_ERROR_GOTO_NEXT_TEST-R03 | `examples/on_error_goto_next_test.bas:29–39` | Armed top-level attempts first conversion | `x` remains unassigned; pending resumes at next statement. Bare `error` acknowledges, but source remains readable. | `1: fell through; source=invalid conversion` |
| ON_ERROR_GOTO_NEXT_TEST-R04 | `examples/on_error_goto_next_test.bas:41–47` | Assign `n=5` before second failing assignment | Do not replace destination; acknowledge next error. | `2: n still 5` |
| ON_ERROR_GOTO_NEXT_TEST-R05 | `examples/on_error_goto_next_test.bas:49–55` | Assign `r="initial"`; invoke unarmed callee on assignment RHS | Callee raises to top frame, caller assignment is abandoned, top-level check acknowledges. | `3b: r still initial` |
| ON_ERROR_GOTO_NEXT_TEST-R06 | `examples/on_error_goto_next_test.bas:57–63` | Invoke armed callee on assignment RHS | Callee acknowledges its own error and returns; caller's bare error is false. | `4: armed() returned fallback` (no line 61). |

## 6. External Calls & Error Propagation

No external calls. An unarmed frame propagates; the first armed frame without a pending error resumes after the abandoned statement. See R01–R06 for attribution and acknowledgment.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–06 | Run fixture | Tracked golden |
| V02 | 01–02, 05–06 | Call each callee separately, then route each through an armed frame | Unarmed raises code 1003/source `invalid conversion`; armed returns `fallback`; only unarmed sets caller pending. |
| V03 | 03–04 | Raise in armed frame; inspect source before/after bare acknowledgment; raise again (including with an error still pending) | Details do not acknowledge; bare query true once per absorbed raise; following unacknowledged raise escapes. |

## 8. Open Questions, Dead Code & Risks

Lines 16–17, 26, and 61 are dead in the fixture. No return-with-pending path is exercised.
