# gosub_and_for_counter_test — deep spec

## 1. Identity & Role
- Source: `examples/gosub_and_for_counter_test.bas` (168 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — `gosub` return points inside blocks (DOGFOOD 10) and `for` counters assigned in the body (DOGFOOD 11).
- Callers: none. Callees: `print`, `string`. Java target: `org.gbasic.migration.examples.GosubAndForCounterTest`. Oracle: `examples/gosub_and_for_counter_test.out` (33 lines).

## 2. Entry Contract
`program main()` (:155-168), no arguments. No stdin/env. Exit 0; stderr empty.

## 3. Files, Keys & Record Layouts
None.

## 4. Precision, Date & Quirk Notes
- `gosub L` comes back to the statement after it, even inside `if`/`while`/`for` (:9-10, :23-24, :36).
- A subroutine shares its function's locals (`n`, `t`, `k`).
- A valued `return` inside a subroutine returns from the FUNCTION (:56). Running off the end of the function inside a subroutine ends the function with `nothing` (:81-83), printed as `nothing`.
- `goto` inside a subroutine stays in the function body (:68-71); `:69` is skipped.
- `break` inside a subroutine is NOT a break of the loop around the `gosub`: it is a runtime error, message `break outside loop`, code 1003, source `invalid control flow`, at :96:5 (code/source/column observed with the interpreter).
- `on error goto next` (:87, :145) is set inside the function. `if error then` tests and acknowledges the error. A second error while one is unacknowledged stops the program (observed with the interpreter) — not reachable here because each error is tested first.
- `for` counter semantics: at `next` the counter is stepped; when the stepped value passes the limit the loop ends and the counter keeps the last value the body saw. A body assignment to the counter moves the loop. `continue` goes to the step.
- Exact decimal counter (:134): 0, 0.25, 0.5→0.625 (assigned), 0.875; 1.125 > 1 ends; `x = 0.875` is true.
- A counter the body made text is refused at the step: message `the for counter i must stay a number, and the loop's body made it string`, code 1003, source `invalid operation`, at :146:5 (the `for` statement; observed). Under `goto next` the whole `for` statement is abandoned and :149 runs.
- `string(n)` of an integer is plain digits. Warning 2112 unreachable (tiny values).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| GOSUBFOR-R01 | :7-17, :156 | in_if | gosub s inside if; return to :10 | `in s`, `inside the if, after the gosub`, `after the if` (return 0 discarded into x) |
| GOSUBFOR-R02 | :20-30, :157 | while n < 3 with gosub bump | n += 1 per pass | `pass 1..3`, then `3` |
| GOSUBFOR-R03 | :33-45, :158 | for k 1..3, gosub add → gosub add_once | t += k | `6` |
| GOSUBFOR-R04 | :49-57, :159 | s does `return 42` | function returns 42; :52 skipped | `42` |
| GOSUBFOR-R05 | :59-73, :160 | s: n=1, goto back (skip :69), n=11, return; n += 100 | 111 | `111` |
| GOSUBFOR-R06 | :75-83, :161 | tail runs off the function end | function returns nothing; :78 skipped | `in tail`, `nothing` |
| GOSUBFOR-R07 | :86-97, :162 | for i 1..2, gosub s → break refused | caught, `if error` prints each pass; return i = 2 | `pass 1 refused: break outside loop`, `pass 2 ...`, `2` |
| GOSUBFOR-R08 | :100-106, :163 | i = i + 3 in body | passes see 4, 8, 12; 13 > 10 ends; i = 12 | `4`,`8`,`12`,`12` |
| GOSUBFOR-R09 | :109-118, :164 | i = 2 and tries < 4 → i -= 1 | tries: i=1(1), 2(2)→1, 2(3)→1, 2(4), 3(5) | `5` |
| GOSUBFOR-R10 | :121-130, :165 | step -1; i = 8 → i = 4, continue | prints 10, 9, 3, 2, 1; i = 1 | `10`,`9`,`3`,`2`,`1`,`1` |
| GOSUBFOR-R11 | :133-141, :166 | exact decimal counter | see §4 | `0`,`0.25`,`0.625`,`0.875`,`true` |
| GOSUBFOR-R12 | :144-153, :167 | i = "two" in body | refused at step, caught, printed | `refused: the for counter i must stay a number, and the loop's body made it string`, `0` |

## 6. External Calls & Error Propagation
- Errors raised: R07 (`break outside loop`, 1003, `invalid control flow`), R12 (1003, `invalid operation`). Both under function-local `on error goto next`, both acknowledged by `if error then`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R12 | program | bytes of the `.out` |
| V01 | R01-R03 | in_if, in_while, in_for | stdout as R01/R02; returns 3, 6 |
| V02 | R04-R06 | returns_value, goes_to, runs_off | 42 (no stdout); 111; `in tail` + nothing |
| V03 | R07 | breaks | two refusal lines, returns 2; error fields 1003 / invalid control flow |
| V04 | R08-R11 | skip_ahead, go_back, down, decimal | as rules |
| V05 | R12 | to_text; numeric counter helper with 7 and with a boolean | refusal line, 0; 7; boolean is outside this program (IllegalArgumentException) |

## 8. Open Questions, Dead Code & Risks
- DEAD: `:52` / `:78` (`print "not printed"`), `:69` (`n = n + 1000`, skipped by goto), `:53`/`:54` after the function already returned via R04. They are cited, not ported as live code paths beyond the explicit skip structure.
- The type name in the R12 message for kinds other than string is not exercised; the Java refuses other kinds rather than guessing a name.
