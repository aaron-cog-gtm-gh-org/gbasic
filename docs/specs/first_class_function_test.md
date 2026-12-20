# first_class_function_test

## 1. Identity & Role

- Source: [`examples/first_class_function_test.bas`](../../examples/first_class_function_test.bas); stdout oracle: [`examples/first_class_function_test.out`](../../examples/first_class_function_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.FirstClassFunctionTest`.
- The CLI executes the top-level statements. They call file-local `greet`, `double`, and `apply_twice` (including indirect calls) and builtins `print`, `type`, and `string`. No libraries or external callers are declared.

## 2. Entry Contract

No explicit `program` block or CLI input is read. File-local `greet(name)` returns text; `double(n)` returns the product of `n` and `2`; `apply_twice(f, x)` calls `f` first on `x`, then on that result. The exercised parameter types are text, number, and a unary number-to-number function respectively. No parameter is mutated and no functions are exported through a library. Success writes the eleven UTF-8/LF golden lines to stdout; no stderr is expected on the exercised path and there is no stderr golden.

## 3. Data, Records & Function Layouts

The bare names `greet` and `double` produce function values owned by this file, stored as `g` and `d`. `arr` holds those values in that order; `rec` has the single field `fn: double`. `apply_twice` receives a callable value and data, not a string naming the callable.

## 4. Precision, Semantics & Quirk Notes

A bare function name produces a value rather than running the body. Calls through `g`, `d`, and `f` dispatch to the referenced function. Equality is registered function name plus owning library (no library for these references), not Java object address or a comparison of executable bodies. `type` reports `function`; print and string conversion both use `<function NAME>` here. Arrays are zero-based. The integer inputs and the products in this example are exact. The comment at line 21 mentions truthiness but the code does not branch on it.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| FC-R01 | `examples/first_class_function_test.bas:4-6` | Call `greet(name)` | Concatenate `"hello, "` and `name` | Return combined string |
| FC-R02 | `examples/first_class_function_test.bas:8-10` | Call `double(n)` | Multiply by exact `2` | Return product |
| FC-R03 | `examples/first_class_function_test.bas:13-16` | Evaluate the bare name `greet` | Store it as `g`, read its type and invoke it with `"world"` | `function`, then `hello, world` |
| FC-R04 | `examples/first_class_function_test.bas:18-19` | Evaluate the bare name `double` | Store it as `d` and invoke it with `21` | `42` |
| FC-R05 | `examples/first_class_function_test.bas:22-24` | Compare same or different function references | Test same-name equality, different-name equality, then different-name inequality | `true`, `false`, `true` |
| FC-R06 | `examples/first_class_function_test.bas:27-28` | Render one function directly and one through `string` | Produce the registered-name debug representation in both cases | `<function greet>`, `<function double>` |
| FC-R07 | `examples/first_class_function_test.bas:31-34` | Pass `double` and `5` to `apply_twice` | Invoke the parameter `f(5)`, then invoke `f` on that result (`10`) | `20` |
| FC-R08 | `examples/first_class_function_test.bas:37-40` | Put functions into an array and a record | Read `arr[0]` as a function and `rec.fn` as data, not a call | `function`, `<function double>` |

## 6. External Calls & Error Propagation

Only `type`, `string`, and `print` are builtins here. No files, libraries, traps, or explicit failures. An error in the inner callback propagates before the outer call can be made; the supplied callback/arguments do not trigger that path.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| FC-V01 | FC-R01–R08 | Unmodified CLI run | All eleven golden lines, in order and newline-terminated |
| FC-V02 | FC-R01–R05 | Call the stored greeting with `""`, stored double with `-3`; compare greet with greet and greet with double | Returns `"hello, "` (including the space) and `-6`; equality is true only for the same registered function |
| FC-V03 | FC-R07 | Use a unary callback that records its argument and adds `1`; start at `5` | Call arguments `5`, `6` in order; returns `7` |
| FC-V04 | FC-R07 | Unary callback raises on the first invocation | Failure propagates; no second invocation |
| FC-V05 | FC-R06, FC-R08 | Inspect the array and record values without invoking | Array retains both references in order, `arr[0]` has type `function`, `rec.fn` renders `<function double>` |

## 8. Open Questions, Dead Code & Risks

Lines 1–2, 12, 17, 21, 26, 30, and 36 are comments. There are no dead executable arms. Neither general closure capture nor method receiver binding is exercised by this program.
