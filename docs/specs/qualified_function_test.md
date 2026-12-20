# qualified_function_test — library-qualified functions

## Identity & role
Wave 0; [examples/qualified_function_test.bas](../../examples/qualified_function_test.bas) demonstrates two same-named functions in distinct inline library scopes. Its only caller is the CLI.

## Entry contract
`demo(args)` does not use its CLI array. Both `add(a,b)` implementations consume two read-only numeric operands at their call sites; no mutated parameters, shared mutable globals, or explicit exit status. Expected exit is 0.

## Files, keys & record layouts
None. `math` and `weirdmath` are defined in the same source, not external files.

## Precision, dates & quirks
The integer fixture stays exact; `a + b + 100` means `(a + b) + 100`. Qualification, not load order, selects the function. No dates, rounding, or slicing.

## Rules & branches
All line ranges are in `examples/qualified_function_test.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| QF-R01 | 1–11, 13–16 | Enter `demo` | Load the two inline namespaces; each provides `add` | No direct output |
| QF-R02 | 2–4, 17 | Call `math.add(2,3)` | Return `2 + 3` | `5` |
| QF-R03 | 8–10, 18–19 | Call `weirdmath.add(2,3)` | Return `(2 + 3) + 100` | `105` |

## Calls & error propagation
Calls are to the two inline functions and print; no error traps or external dependencies.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| QF-V01 | QF-R01–R03 | Empty CLI arguments | Exact `examples/qualified_function_test.out` |
| QF-V02 | QF-R02–R03 | Give each helper operands -2 and 0 | `math` returns -2; `weirdmath` returns 98 |

## Open questions, dead code & risks
None; no ambiguous unqualified call occurs.
