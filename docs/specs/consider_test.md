# consider_test — deep spec

## 1. Identity & Role
- Source: `examples/consider_test.bas` (82 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — the `consider` (match-one-subject) block.
- Callers: none (top-level script). Callees: builtin `print` only. No `load`.
- Java target: `org.gbasic.migration.examples.ConsiderTest`. Oracle: `examples/consider_test.out` (12 lines).

## 2. Entry Contract
- Top-level script, no `program main`, no arguments read, no stdin, no environment.
- Exit status 0; stderr empty (checked against the interpreter built from this tree).
- gBASIC, not PRO/5: no ENTER/STBL/CALL. Output only to stdout, one LF-terminated line per `print`.

## 3. Files, Keys & Record Layouts
None. No file, database or network I/O.

## 4. Precision, Date & Quirk Notes
- `consider S` / `if V then` arms compare S = V with gBASIC `=`: strings are case-sensitive byte equality (`"A" = "a"` is false); numbers compare by value; booleans by value.
- Only the FIRST matching arm runs (`consider_test.bas:33-36`); later arms with an equal value are skipped.
- An `else` arm runs only when no arm matched. Without `else`, an unmatched subject does nothing (`:77-82`).
- `break` inside a `consider` leaves the consider block only — even inside a `while`, the loop continues (`:56-62`).
- Statements after `break` in the same arm are unreachable (`:46`, `:58`) — DEAD.
- All numbers are small integer literals (exact integers); no arithmetic can overflow.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| CONSIDER-R01 | :1-9 | command = "look" | arm 1 matches | `look` |
| CONSIDER-R02 | :11-19 | command = "inventory" | arm 1 fails, arm 2 matches | `inventory` |
| CONSIDER-R03 | :21-29 | command = "dance" | no arm matches → `else` | `unknown` |
| CONSIDER-R04 | :31-39 | command = "same"; arms 1 and 2 both "same" | first match wins | `first` (never `second`) |
| CONSIDER-R05 | :41-50 | command = "stop" | arm prints, `break` exits consider (:46 DEAD); `else` not run | `before break`, then `after consider` (:50) |
| CONSIDER-R06 | :52-64 | `while i < 2`, i = 0,1; `consider i` with arm `0` + `break` | i=0: arm 0 + break (exits consider only, :58 DEAD); i=1: else; `i = i + 1` each pass | `zero`, `loop continues`, `other`, `loop continues` |
| CONSIDER-R07 | :66-74 | choice = 2 | arm `1` fails, arm `2` matches | `two` |
| CONSIDER-R08 | :76-82 | flag = true, arms `false`, `true`, no else | arm `true` matches | `true` |

## 6. External Calls & Error Propagation
No calls besides `print`. No `on error`; no runtime error reachable (all subjects and values are literals).

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R08 | whole script | bytes of `examples/consider_test.out` |
| V01 | R01-R03 | command "look"/"inventory"/"dance"/"LOOK" | `look` / `inventory` / `unknown` / `unknown` (case-sensitive) |
| V02 | R04 | "same", "other" | `first`; `none` |
| V03 | R05 | "stop", "go" | `before break`; `not stop` |
| V04 | R06 | i = 0, 1 | `zero`; `other` |
| V05 | R07 | 1, 2, 3 | `one`; `two`; `number unknown` |
| V06 | R08 | true, false | `true`; `false` |

## 8. Open Questions, Dead Code & Risks
- DEAD: `:46` (`print("after break")`) and `:58` (`print("after inner break")`) follow a `break`; Java cannot express them (unreachable-statement error), so they are cited in comments only.
- Mixed-kind subjects (string vs number) are not exercised; the Java helpers are typed per block, so that comparison is out of scope.
