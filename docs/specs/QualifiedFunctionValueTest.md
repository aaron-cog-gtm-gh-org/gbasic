# QualifiedFunctionValueTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); top-level statements (no `program` block) in `examples/qualified_function_value_test.bas:13-69`; Java target `org.gbasic.migration.examples.QualifiedFunctionValueTest`. Proves a qualified library function `lib.fn` is a first-class value: called, typed, passed as a callback, stored in a record and an array, and shadowed by a same-named variable. Callee library `examples/libs/heartbeat.bas` (Java `org.gbasic.migration.examples.libs.Heartbeat`, spec `docs/specs/Heartbeat.md`); runtime `GbFunction` for function values. Builtins `append`, `type`, `string`, `count`.

## 2. Entry Contract

No arguments read. Local functions `check(label, expected, actual)` (`:17-24`, returns boolean, prints one line) and `run_twice(cb)` (`:26-28`, returns `cb(10) + "/" + cb(20)`). State: `results` array of booleans (`:15`), `bad_count` (`:60`). Exit 0.

## 3. Files, Keys & Record Layouts

No files. `reg = { beat: heartbeat.tick, name: heartbeat.label }` (`:39`); `table = [heartbeat.tick, heartbeat.tick]` (`:50`); shadow record `heartbeat = { tick: "I am a record field" }` (`:57`). Stdout pinned by `examples/qualified_function_value_test.out` (11 lines, final two `checks: 8`, `mismatches: 0`).

## 4. Precision, Date & Quirk Notes

`expected = actual` compares strings here (every expected literal is a string; every actual is a string on the shipped path). `type(f)` is `"function"`. `cb(10) + "/" + cb(20)` is string concatenation. Calling straight out of a subscript (`table[0](7)`) does not parse natively, hence `beat_fn` (`:42-52`); `reg.beat(3)` calls a field as a method. The shadowing at `:57` reassigns the name `heartbeat` for the rest of the file; the library is no longer reachable by that name afterwards.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| QFV-R01 | `:13` | start | load `heartbeat` | none |
| QFV-R02 | `:18-21` | `expected = actual` | print, return true | `ok   LABEL` (three spaces) |
| QFV-R03 | `:22-23` | not equal | print, return false | `MISMATCH LABEL: expected 'E', got 'A'` (string() of each) |
| QFV-R04 | `:31` | — | `heartbeat.tick(1)` | `ok   qualified call` |
| QFV-R05 | `:34-36` | — | `f = heartbeat.tick`; `type(f)`; `f(2)` | `ok   qualified name is a function value`, `ok   the value calls` |
| QFV-R06 | `:26-28,37` | — | callback twice | `ok   passes as a callback` |
| QFV-R07 | `:39-41` | — | record of function values; `reg.beat(3)`, `reg.name()` | `ok   stores in a record`, `ok   a second one, no arguments` |
| QFV-R08 | `:50-52` | — | array element bound then called | `ok   stores in an array` |
| QFV-R09 | `:57-58` | — | variable shadows library | `ok   a variable shadows the library` |
| QFV-R10 | `:60-65` | each `false` in results | `bad_count += 1` | none |
| QFV-R11 | `:67-69` | — | — | blank line, `checks: 8`, `mismatches: 0` |

## 6. External Calls & Error Propagation

No error handling; with the tracked library no call fails. A wrong-arity call to a function value would raise error 1003 natively (`docs/specs/Heartbeat.md` HB-R04); unreachable here.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| QFV-V01 | R01-R11 | none | golden |
| QFV-V02 | R02 | `check("lbl","a","a")` | `ok   lbl`, true |
| QFV-V03 | R03 | `check("lbl","tick 1", 1)` | `MISMATCH lbl: expected 'tick 1', got '1'`, false |
| QFV-V04 | R05-R07 | `TICK`, `LABEL`, `run_twice(TICK)` | type `function`, library `heartbeat`, `tick 2`, `heartbeat`, `tick 10/tick 20` |

## 8. Open Questions, Dead Code & Risks

R03 and the `bad_count` increment are unreachable on the shipped path but tested directly. Java models the shadow (R09) as a separate local record because Java has no dynamic name rebinding; observable output is identical.
