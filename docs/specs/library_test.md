# library_test

## 1. Identity & Role

- Source: [`examples/library_test.bas`](../../examples/library_test.bas); stdout oracle: [`examples/library_test.out`](../../examples/library_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.LibraryTest`.
- Declares the library namespace `math` and its export `add`. The migration call graph resolves `examples/use_search_test.bas:2` (`use math`) to this file; that example calls `math.add(10, 5)` on line 4. This library has no upstream loads or callees.

## 2. Entry Contract

Direct CLI execution loads the declarations only: no explicit `program`, no argument or stdin reads, successful exit, zero stdout bytes, and no expected stderr. The qualified export is `math.add(a, b)`; its untyped parameters are read inputs and it returns `a + b`. The migrated class must expose the corresponding callable independently of its silent standalone entry.

## 3. Data, Records & Function Layouts

Namespace `math` contains one stateless, two-parameter definition. `a` and `b` are function-local input values; there are no arrays, records, globals, or persistent data. The known external call supplies exact integers `10` and `5`.

## 4. Precision, Semantics & Quirk Notes

An external caller loads the library and qualifies the function with `math` in the known caller. Declaring a library and an export does not invoke the function or print anything. Addition follows gBASIC `+`; the known integer call yields exact `15`, and exact decimal inputs are not converted to binary just to add.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| LT-R01 | `examples/library_test.bas:1-5` | Direct CLI execution or library load | Register `math.add`; do not execute the function body as a top-level statement | No stdout; direct run succeeds |
| LT-R02 | `examples/library_test.bas:2-4` | Invoke the registered two-argument export | Return the result of `a + b`; mutate neither argument | No stdout of its own; call with `10, 5` returns `15` |

## 6. External Calls & Error Propagation

The file has no outgoing function calls, I/O, or traps. `+` is the language operator, not a library call. The known caller prints the return value itself, not as a side effect of `math.add`. There is no explicit validation, error handler, or fallback for unsupported operands inside the export.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| LT-V01 | LT-R01 | Run the original source as a standalone file | Success and zero bytes of stdout; no line separator |
| LT-V02 | LT-R01, LT-R02 | In a caller, resolve the library export and supply `10, 5` | Return exact `15`, no stdout emitted by the export |
| LT-V03 | LT-R02 | Call with `-5, 5` and separately with `0.1, 0.2` | Exact `0` and exact decimal `0.3` respectively; no state changes |

## 8. Open Questions, Dead Code & Risks

No dead source. The export is not exercised by the standalone golden, so a separate call-level test is required. Other examples also declare a library named `math`; they are not dependencies of this file and should not be substituted for its export.
