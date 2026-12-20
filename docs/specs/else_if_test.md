# else_if_test — deep spec

## 1. Identity & Role
- Source: `examples/else_if_test.bas` (144 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — `else if` chains, inline rungs, nested form, `consider` on a value.
- Callers: none. Callees: `print`, `append`, `count`, `string`. Java target: `org.gbasic.migration.examples.ElseIfTest`. Oracle: `examples/else_if_test.out` (21 lines).

## 2. Entry Contract
Top-level script; no arguments/stdin/env. Exit 0; stderr empty.

## 3. Files, Keys & Record Layouts
- `results` (:17): array of booleans, one per `check` call, appended in call order. Java: `List<Boolean>`.

## 4. Precision, Date & Quirk Notes
- `else if` desugars to nested `if` (comment :10-13); one `end if` closes the chain. Inline `if c then stmt` / `else if c then stmt` / `else stmt` (:63-65) behave the same.
- String `=` is case-sensitive equality (interpreter: `"A" = "a"` is false).
- `check` (:19-26): returns from inside the `if`; the MISMATCH line is reached only when expected ≠ actual (never in this script).
- `string(count(results))` → `18`; `string(bad)` → `0`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| ELSEIF-R01 | :20-23 | expected = actual | return true | `ok   <label>` |
| ELSEIF-R02 | :24-25 | expected ≠ actual | return false | `MISMATCH <label>: expected '<e>', got '<a>'` |
| ELSEIF-R03 | :30-40 | esc n/t/r/other | newline/tab/return/literal | via check :42-45 |
| ELSEIF-R04 | :48-56 | n=1→one, n=2→two, else unchanged "none" | | :58-59 |
| ELSEIF-R05 | :62-66 | inline chain n=1/2/other | one/two/many | :68-70 |
| ELSEIF-R06 | :72-78 | inline start, block rung; n=1 one, n=2 two, else falls to :77 | other | :80-81 |
| ELSEIF-R07 | :85-95 | nested else/if: 1 one, 2 two, else many | | :97-98 |
| ELSEIF-R08 | :102-111 | consider esc: "n" newline, "t" tab, else literal | | :113-114 |
| ELSEIF-R09 | :117-129 | a=1: b=1 "11", b=2 "12", else "1x"; a=2 "2x"; else "xx" | | :131-133 |
| ELSEIF-R10 | :135-140 | each v in results; `not v` | bad += 1 | — |
| ELSEIF-R11 | :142-144 | end | | blank line, `checks: 18`, `mismatches: 0` |

## 6. External Calls & Error Propagation
Builtins only; no error reachable.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01, R03-R11 | script | bytes of `examples/else_if_test.out` |
| V01 | R01, R02 | check("x","a","a"); check("x","a","A") | `ok   x`/true; `MISMATCH x: expected 'a', got 'A'`/false |
| V02 | R03-R09 | every rung incl. unexercised ones: mixed(1)=one, nested(1)=one, considered("n")=newline, grid(1,1)=11, grid(3,3)=xx | as listed in rules |

## 8. Open Questions, Dead Code & Risks
- R02 and the `"11"`/`"xx"` rungs of `grid`, `mixed(1)`, `nested(1)`, `considered("n")` are not reached by the script; they are reachable code (not DEAD) and covered by V01/V02.
