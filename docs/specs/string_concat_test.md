# string_concat_test

## 1. Identity & Role

[examples/string_concat_test.bas](../../examples/string_concat_test.bas), wave 0 / `wave-0-20-text-input`.
Demonstrates text addition/coercion, the `{string}` modifier, the `string` builtin and an arithmetic control. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.StringConcatTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/string_concat_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

`+` concatenates when either operand is text (`src/eval.c:49447-49474`); `string` uses display text (`src/eval.c:20072-20104`). Compound display is compact with quoted keys and insertion order. The final addition is exact integer arithmetic.

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/string_concat_test.bas:1-4` | Concatenate on the right of text, on the left of text, and in a chain with integer `birth_year`. | `Age: 55`, `55 years old`, `You were born in 1984.` |
| R02 | `examples/string_concat_test.bas:5-6` | Concatenate `nothing` and `unknown` separately. | `nothing = nothing`, `unknown = unknown` |
| R03 | `examples/string_concat_test.bas:7-8` | Concatenate an array and then a record in authored field order. | `array = [1,2,3]`, `record = {"name":"Grace","age":35}` |
| R04 | `examples/string_concat_test.bas:10-13` | Assign equivalent compounds using `{string}`, then print the resulting text. | `[1,2,3]`, `{"name":"Grace","age":35}` |
| R05 | `examples/string_concat_test.bas:15-17` | Apply `string` to text, an array and a record. | `hello`, `[1,2]`, `{"name":"Grace"}` |
| R06 | `examples/string_concat_test.bas:18` | Add integers `1` and `2` without a text operand. | `3` |

## 6. External Calls & Error Propagation

No external calls or error handlers. All additive operands support the invoked operation.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–06 | Run main. | All thirteen lines of the tracked golden. |
| AdditionTypes | 01–02, 06 | Evaluate text + exact integer, exact integer + text, text + `nothing`/`unknown`, and exact integer + exact integer. | Return text where either operand is text and an exact integer 3 for integer + integer. |

## 8. Open Questions, Dead Code & Risks

No unresolved calls or unreachable code. Directly printing a compound may look like `string(compound)`, but the modifier assignments must actually store text.
