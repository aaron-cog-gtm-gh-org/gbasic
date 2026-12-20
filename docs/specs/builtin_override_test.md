# builtin_override_test

## 1. Identity & Role

- Source: [`examples/builtin_override_test.bas`](../../examples/builtin_override_test.bas); stdout oracle: [`examples/builtin_override_test.out`](../../examples/builtin_override_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.BuiltinOverrideTest`.
- The CLI invokes the `demo` program. It calls its own `mean` and the builtin `print`; it neither loads a library nor calls the statistical builtin `mean`.

## 2. Entry Contract

`program demo(args)` receives CLI arguments but never reads or mutates them. Its local `mean(values)` takes one value and returns the exact integer `123`; it does not read or mutate its parameter. The file exports no library API. A normal run exits successfully and writes exactly `123\n` to stdout. At normal diagnostic settings the interpreter's registration path emits a nonfatal override note (2102) to stderr identifying the local `mean` and stating that unqualified calls in this file use it; stderr is not part of the supplied stdout golden.

## 3. Data, Records & Function Layouts

The sole call argument is the three-element array of exact integers `[1, 2, 3]`. `values` is a local parameter, not a shared or output slot. No records, data files, or mutable globals are used.

## 4. Precision, Semantics & Quirk Notes

A local definition shadows a same-named builtin for the unqualified call in its file. The argument array is constructed, but no sum, division, conversion, or validation of its elements occurs in the local body. `123` is an exact integer literal; builtin statistical semantics do not apply here.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| BO-R01 | `examples/builtin_override_test.bas:1-4` | Load and run `demo`; register its local declaration | Bind `mean(values)` in this program in preference to the builtin with the same name | Nonfatal note 2102 at the definition in normal diagnostic mode |
| BO-R02 | `examples/builtin_override_test.bas:2-4` | The local one-argument function is called | Ignore `values`; return exact `123` | Return value `123`, no output from the body |
| BO-R03 | `examples/builtin_override_test.bas:6-7` | Execute the entry body | Construct `[1, 2, 3]`, call local `mean`, then print its result and finish | `123\n`, successful exit |

## 6. External Calls & Error Propagation

The only builtin invoked by the body is `print` at line 6. There are no explicit error branches, traps, input reads, or file operations. The collision note is not an error or warning and does not affect exit status (see `src/eval.c`, `runtime_note_at` and the local-function note in registration).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| BO-V01 | BO-R01–R03 | No CLI arguments; default diagnostic settings | stdout `123\n`, not the builtin result `2\n`; success. Stderr note 2102 identifies the local override. |
| BO-V02 | BO-R01–R03 | Add an unused CLI argument | Same stdout and success; argument is ignored. |
| BO-V03 | BO-R02 | Direct body-level test with `[]` as `values` | Returns `123`, with no mutation or empty-array error; the statistical builtin is not involved. |

## 8. Open Questions, Dead Code & Risks

Line 5 is blank. `args` and `values` are unused, but their enclosing entry and function run. The golden does not establish exact stderr path/column rendering; the note contract above is from the interpreter implementation.
