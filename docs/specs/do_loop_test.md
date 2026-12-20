# do_loop_test — deep spec

## 1. Identity & Role
- Source: `examples/do_loop_test.bas` (95 lines; :1-19 comments), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — the post-test loop `do ... until c`.
- Callers: none. Callees: `print` only. No `load`.
- Java target: `org.gbasic.migration.examples.DoLoopTest`. Oracle: `examples/do_loop_test.out` (8 lines).

## 2. Entry Contract
- `program main(args)` (:21-95); `args` is never read. No stdin/env. Exit 0, stderr empty.

## 3. Files, Keys & Record Layouts
None.

## 4. Precision, Date & Quirk Notes
- `do BODY until C`: BODY runs, then C is evaluated; the loop STOPS when C is true. The body always runs at least once (:51-54).
- `a !< b` is `not (a < b)` (:35).
- `continue` inside `do` goes to the `until` test; `break` leaves the loop (:66-75).
- String `+` number appends the number's display text: integers print as plain digits (`"i=" + 3` → `i=3`).
- `loop` is an ordinary identifier (:93); `until` is reserved.
- All values are small exact integers (≤ 101); no overflow, no warning 2112 reachable.
- `for a = 1 to 3` at :80 reuses `a` from :41 (the counter is an ordinary variable).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| DOLOOP-R01 | :23-27 | i from 0 | i += 1 until i >= 3 → 3 passes | `until           : i=3` |
| DOLOOP-R02 | :32-36 | j from 0 | j += 1 until `j !< 3` (j >= 3) | `negated compare : j=3` |
| DOLOOP-R03 | :41-47 | a=0,b=0 | a+=1, b+=2 until not(a<3 and b<3): pass1 (1,2) continue; pass2 (2,4) b<3 false → stop | `compound        : a=2 b=4` |
| DOLOOP-R04 | :51-55 | n=100, `until true` | body once: n=101 | `always runs once: n=101` |
| DOLOOP-R05 | :58-62 | m=100, `until not false` | body once: m=101 | `same, negated   : m=101` |
| DOLOOP-R06 | :64-76 | k from 0, `until false` | k=1 append; k=2 `continue` (skip); k=3,4 append; k=5 `break` | `break/continue  : 1 3 4 ` (trailing space) |
| DOLOOP-R07 | :79-87 | `for a = 1 to 3`, inner do until b >= a | inner runs a times: total 1+2+3 | `nested in for   : 6` |
| DOLOOP-R08 | :93-94 | loop = 2 | loop + 3 | `loop is a name  : 5` |

## 6. External Calls & Error Propagation
None. No error handling; no runtime error reachable.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R08 | whole program | bytes of `examples/do_loop_test.out` |
| V06 | R06 | `breakContinue()` | `"1 3 4 "` |

## 8. Open Questions, Dead Code & Risks
- No dead code. All loops are fully determined by literals, so the golden is the complete oracle; only R06 is extracted for an additional unit check.
