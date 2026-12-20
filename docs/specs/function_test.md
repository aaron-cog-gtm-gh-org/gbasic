# function_test

## 1. Identity & Role

- Source: [`examples/function_test.gb`](../../examples/function_test.gb); stdout oracle: [`examples/function_test.out`](../../examples/function_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.FunctionTest`.
- The CLI runs the top-level function demonstration. Its calls are to its own `add`, `greet`, and builtin `print`; no dependency or external caller is declared.

## 2. Entry Contract

No explicit `program` block; the CLI runs lines 9–10 after registering the local functions. `add(a, b)` returns `a + b` (two numeric inputs at the call site); `greet(name)` returns `"Hello, " + name` (text input at the call site). No arguments are read from the CLI, no parameters are mutated, and neither function is a library export. The normal run exits successfully with stdout `5\nHello, Ada\n` and no expected stderr.

## 3. Data, Records & Function Layouts

`a`, `b`, and `name` are function-local input values. There are no records, arrays, or persistent state. The source passes exact integers `2`, `3`, and the text `"Ada"`.

## 4. Precision, Semantics & Quirk Notes

The addition is exact integer arithmetic for the supplied values. The other use of `+` is string concatenation; casing, comma, and space are significant. `.gb` is the original supported extension and must remain the source path used to resolve the golden.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| FT-R01 | `examples/function_test.gb:1-3` | `add(a, b)` is called with numbers | Add `a` and `b` | Return the sum |
| FT-R02 | `examples/function_test.gb:5-7` | `greet(name)` is called with text | Prepend `"Hello, "` to `name` | Return the greeting |
| FT-R03 | `examples/function_test.gb:9-10` | Execute the top-level body | Evaluate `add(2, 3)` then `greet("Ada")`; print each on a line | `5\nHello, Ada\n` |

## 6. External Calls & Error Propagation

Both calls at lines 9–10 feed builtin `print`. The file has no loads, external calls beyond this builtin, explicit failure branches, or traps. Its fixed arguments exercise no arithmetic failure, overflow, or coercion.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| FT-V01 | FT-R01–R03 | CLI run with the original `.gb` source | Success; stdout `5\nHello, Ada\n` |
| FT-V02 | FT-R01 | Body-level calls `add(-2, 2)` and `add(9007199254740992, 1)` | Exact integers `0` and `9007199254740993`; no state changes |
| FT-V03 | FT-R02 | Body-level call `greet("")` | `"Hello, "`, retaining the final space |

## 8. Open Questions, Dead Code & Risks

Lines 4 and 8 are blank; no dead executable code. The local definitions do not import or depend on the similarly named functions of other examples.
