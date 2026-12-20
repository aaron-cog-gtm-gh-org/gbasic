# loop_syntax_test

## 1. Identity & Role

Wave 0, batch `wave-0-05-control-flow`. Loop syntax, compound assignment, missing-value fallback fixture: [examples/loop_syntax_test.bas](../../examples/loop_syntax_test.bas), run as a standalone script by the examples suite. No upstream gBASIC programs are invoked.

## 2. Entry Contract

No command-line arguments or stdin. Only ambient input: `env("GBASIC_NO_SUCH_VAR")` at line 160. Absent is `unknown`; present, even empty, is the string value. Local `check(label, expected, actual)` reads inputs and returns Boolean. No external mutable parameters or PRO/5 STBL state. The golden run completes normally with no stderr; stdout is UTF-8, one LF per printed line, in [the tracked golden](../../examples/loop_syntax_test.out).

## 3. Files, Keys & Record Layouts

No files, channels, keys, or I/O templates. The in-memory record at line 136 has a numeric `count` field. Output is stdout only.

## 4. Precision, Date & Quirk Notes

`next` and `loop` remain identifiers here. Money remains exact; date addition uses calendar days; division compares numerically (integer 6 equals the inexact quotient). `string` preserves trailing spaces in the pair checks.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source lines | Trigger | Calculation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| LOOP_SYNTAX_TEST-R01 | `examples/loop_syntax_test.bas:10–19, 196–205` | For each actual versus expected, then for each verdict | On equality print `ok` plus three spaces and label, return true; otherwise print `MISMATCH <label>: expected '<expected>', got '<actual>'` and return false. Count each false; emit total and bad count. | Baseline `checks: 32`, `mismatches: 0`; if environment value differs from `fallback` its check fails. |
| LOOP_SYNTAX_TEST-R02 | `examples/loop_syntax_test.bas:21–45` | Three counted loops from 1 through 3 and FOR EACH over `a,b,c` | Accumulate with named `next`, bare `next`, `end for`, and named next over elements, respectively. | `123`, `123`, `123`, `abc` determine verdicts. |
| LOOP_SYNTAX_TEST-R03 | `examples/loop_syntax_test.bas:47–58` | Assign to ordinary identifiers `next`, `loop` | Increment 41 once; assign string literal respectively. | 42 and `loop`. |
| LOOP_SYNTAX_TEST-R04 | `examples/loop_syntax_test.bas:60–72` | `x=1..4`, `y=4..1`; `y=x` | Continue outer loop on equality; otherwise append digits plus space. | `14 13 12 24 23 34 ` |
| LOOP_SYNTAX_TEST-R05 | `examples/loop_syntax_test.bas:74–82` | `x,y=1..3`; `x=2 and y=2` | Break outer loop on both conditions; otherwise append pair. | `11 12 13 21 ` |
| LOOP_SYNTAX_TEST-R06 | `examples/loop_syntax_test.bas:84–92` | `x=1..2`, `y=1..3`; `y=2` | Break inner loop only; otherwise append pair. | `11 21 ` |
| LOOP_SYNTAX_TEST-R07 | `examples/loop_syntax_test.bas:94–104` | `x=1..3`, inner WHILE `n<5`; `n=2` after increment | Start `n=0` per outer iteration; continue outer loop on equality; otherwise append pair. | `11 21 31 ` |
| LOOP_SYNTAX_TEST-R08 | `examples/loop_syntax_test.bas:106–117` | Start `n=10`; apply `+=5`, `-=3`, `*=2`, `/=4` | Rewrite with same binary operators; division remains inexact number. | 15, 12, 24, 6 (numeric equality). |
| LOOP_SYNTAX_TEST-R09 | `examples/loop_syntax_test.bas:119–134` | String, date, money, and duration targets | Concatenate `ab`+`cd`; add 3 calendar days to 2026-08-25; add exact USD 10.50 and 5.25; multiply 3-day duration by 2. | `abcd`, `2026-08-28`, `15.75`, `6 days`. |
| LOOP_SYNTAX_TEST-R10 | `examples/loop_syntax_test.bas:136–155` | Field, array index, modified name, repeated updates | Increment count 1 by 41; update zero-based `arr[1]` from 20 by 5; concatenate before uppercasing; add 1 twice from 0. | 42, 25, `ABCD`, 2. |
| LOOP_SYNTAX_TEST-R11 | `examples/loop_syntax_test.bas:157–169` | Default falls back on `unknown` and `nothing`, not falsy values | Absent environment uses `fallback`; present env string stays. Keep `real`; fallback for explicit `nothing` and the `nothing` returned by an array find miss (`src/eval.c:45950–45964`); a hit returns its zero-based index. Keep false, zero and empty. | `fallback`, `real`, `gave`, -1, 1, false, 0, empty baseline. |
| LOOP_SYNTAX_TEST-R12 | `examples/loop_syntax_test.bas:171–194` | Nested FOR EACH over `[1,2,3]`; break if `x=2 and y=2`, continue if `y=2` | Navigate to outer named loop with break/continue respectively; otherwise append pairs. The historical leak motivates this fixture, not a Java resource contract. | `11 12 13 21 ` and `11 21 31 `. |

## 6. External Calls & Error Propagation

No external program calls or exercised error handlers; local functions and builtins are covered above.

## 7. Test-Vector Seed Table

No seeded file records.

| Vector | Rules (suffixes) | Input / setup | Expected |
| --- | --- | --- | --- |
| V01 | 01–12 | Run with environment variable absent | Tracked golden |
| V02 | 01, 11 | Run with environment variable set to empty or present nonempty (not `fallback`) | Single mismatch at line-160 check with actual env text; 32 checks, 1 mismatch. |
| V03 | 02–10, 12 | Observe intermediate checked values from each group | Exactly the values and trailing spaces in the rule table (rather than only the success labels). |
| V04 | 11 | Compare absence, `nothing`, `unknown`, real, false, zero, empty, and a find hit at index 0 | Fallback only on absence/missing; present values including index 0 survive. |

## 8. Open Questions, Dead Code & Risks

Header comments (1–8, 47–49, 53–56, 144–145, 150–151, 166, 171–177) are explanatory only. Baseline does not exercise mismatch; a present nonmatching environment value does.
