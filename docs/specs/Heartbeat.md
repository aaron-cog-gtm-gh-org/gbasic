# Heartbeat

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); library `heartbeat` in `examples/libs/heartbeat.bas:4-12`; Java target `org.gbasic.migration.examples.libs.Heartbeat`. `examples/qualified_function_value_test.bas:13` loads it from a separate file and exercises qualified calls and function values (`examples/qualified_function_value_test.bas:25-54`). The only callee is builtin `string` (`examples/libs/heartbeat.bas:6`).

## 2. Entry Contract

- `heartbeat.tick(n)`: one required, untyped, read-only value parameter; returns a string prefixed by `"tick "` (`examples/libs/heartbeat.bas:5-7`).
- `heartbeat.label()`: zero parameters; returns the constant string `"heartbeat"` (`examples/libs/heartbeat.bas:9-11`).
- Both are qualified function values as well as callable exports; neither mutates an argument, receiver, or global. No main or independent process exit code.

## 3. Files, Keys & Record Layouts

No data files, keys, stdout, or fixed record layouts. If `n` is an array or record, `string(n)` renders its contents; it does not store or mutate them (`examples/libs/heartbeat.bas:6`; `docs/reference.md:10961-10972`).

## 4. Precision, Date & Quirk Notes

`+` on the two strings at `examples/libs/heartbeat.bas:6` concatenates; it is not numeric addition. The exact prefix has one ASCII space and is retained even for empty input. Use canonical gBASIC conversion, not arbitrary Java `toString()`: top-level strings remain unquoted, numbers retain gBASIC display, booleans and missing values use their gBASIC spellings, and structured values use gBASIC rendering. Date, duration, money, and function inputs use their existing conversion, not calculations in this library (`src/eval.c:20072-20273`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| HB-R01 | `examples/libs/heartbeat.bas:4-12` | Library loaded | Register `tick` and `label` without running them | No stdout; qualified calls and function values available |
| HB-R02 | `examples/libs/heartbeat.bas:5-7` | `tick` called with one argument and conversion succeeds | Compute `string(n)`, then concatenate after `"tick "` | String result; no state change |
| HB-R03 | `examples/libs/heartbeat.bas:9-11` | `label` called with zero arguments | Return literal | `"heartbeat"` |
| HB-R04 | `examples/libs/heartbeat.bas:5,9` | Call reaches runtime with wrong arity | Refuse entry into function body | Runtime error 1003 |

## 6. External Calls & Error Propagation

`string(n)` follows `docs/reference.md:10961-10972` and `src/eval.c:20072-20318`. Its array/record branch uses display mode, not strict JSON: current gBASIC value kinds have display forms, including nested functions and handles (`src/eval.c:20447-20465`). Do not invent a type refusal for an ordinary value. Runtime arity enforcement is at `src/eval.c:18355-18394`. The library executes no `load` and has no exception traps.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| HB-V01 | HB-R01, HB-R02 | Load; invoke qualified `tick(1)`; store `tick` as a callback and call it with 10 then 20 | `"tick 1"`, `"tick 10"`, `"tick 20"`; library calls themselves write no stdout |
| HB-V02 | HB-R02 | `tick("")`, `tick("a b")`, `tick(1.25)`, `tick(nothing)`, `tick(unknown)` | `"tick "`, `"tick a b"`, `"tick 1.25"`, `"tick nothing"`, `"tick unknown"` |
| HB-V03 | HB-R02 | `tick([1,"x"])` | `tick [1,"x"]`, including the quotes around the nested string |
| HB-V04 | HB-R01, HB-R03 | Pass `label` as a zero-argument function value and invoke it | `"heartbeat"` |
| HB-V05 | HB-R04 | Call a stored `tick` function value with zero arguments | Error 1003; no result from the body |

## 8. Open Questions, Dead Code & Risks

`examples/libs/heartbeat.bas:1-3` is commentary; line 8 is blank; no dead executable code. No sibling golden. The caller exercises numeric inputs and function-value behavior. The base Java formatter covers basic values but not every source handle/function kind; do not infer full `string` parity from the numeric fixtures.
