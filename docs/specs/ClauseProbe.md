# ClauseProbe

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); library `clause_probe` in `examples/libs/clause_probe.bas:7-15`; Java target `org.gbasic.migration.examples.libs.ClauseProbe`. `examples/clause_recognition_test.bas:45` explicitly loads the separate file; its qualified calls at `examples/clause_recognition_test.bas:103-105,124-134` exercise literal and nested arguments. Neither export calls another function or imports a library.

## 2. Entry Contract

- `clause_probe.kind(x)`: one required, untyped, unused value parameter; always returns the string `"record"` (`examples/libs/clause_probe.bas:8-10`).
- `clause_probe.one(x)`: one required, untyped, read-only value parameter; returns the supplied value, with its original kind and content (`examples/libs/clause_probe.bas:12-14`).
- No main, process return code, globals, receivers, or by-reference parameter updates.

## 3. Files, Keys & Record Layouts

No data files, keys, record schema, or stdout. Despite its spelling, `"record"` is text, not a constructed record (`examples/libs/clause_probe.bas:9`). A record passed to `one` uses ordinary gBASIC value/copy semantics, not a new schema or shared mutable alias (`docs/ai/RULES.md:195-224`).

## 4. Precision, Date & Quirk Notes

No arithmetic, rounding, or date operations. `one` preserves exact/inexact numeric tags, empty text, and the distinction between `nothing` and `unknown`; it does not stringify or inspect its argument (`examples/libs/clause_probe.bas:13`). The source is a separate parser fixture on purpose (`examples/libs/clause_probe.bas:1-6`); Java does not need to replicate the source parser.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| CP-R01 | `examples/libs/clause_probe.bas:7-15` | Library loaded | Register the library and its two functions; do not execute their bodies on load | Qualified functions become callable; no stdout |
| CP-R02 | `examples/libs/clause_probe.bas:8-10` | Call `kind` with one argument | Ignore the bound argument; return literal text | `"record"` |
| CP-R03 | `examples/libs/clause_probe.bas:12-14` | Call `one` with one argument | Return the bound value unchanged | Same kind and content as input |
| CP-R04 | `examples/libs/clause_probe.bas:8,12` | Required argument count is not one | Refuse call before body execution | Runtime diagnostic 1003 if the call reaches runtime arity checking |

## 6. External Calls & Error Propagation

The loading path is supplied by the caller at `examples/clause_recognition_test.bas:45`. Neither body has builtins, loads, traps, or an explicit failure; runtime arity checks are owned by `src/eval.c:18355-18394`. Ignoring the bound argument does not suppress errors evaluating the caller's argument expression.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| CP-V01 | CP-R01, CP-R02 | Load; call `kind(1)` and `kind("q")` | Both return `"record"`; library itself writes no stdout |
| CP-V02 | CP-R02, CP-R03 | `kind(one(1))` | Inner result exact integer `1`; outer result `"record"` |
| CP-V03 | CP-R03 | `one("")`, `one(nothing)`, `one(unknown)`, `one(1.25)` | Empty string, nothing, unknown, and exact decimal `1.25`, respectively |
| CP-V04 | CP-R04 | Call `one` with zero arguments through a runtime-resolved call | Error 1003, no return from function body |

## 8. Open Questions, Dead Code & Risks

No dead executable code. `examples/libs/clause_probe.bas:1-6` is commentary; line 11 is blank. No sibling golden; caller checks and direct return values are the source oracles. The residual parser ambiguity noted at `examples/clause_recognition_test.bas:135-137` is not behavior of either export.
