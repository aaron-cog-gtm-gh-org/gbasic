# add_uses_builtins_test

## Identity & role
Wave 0, `examples/add_uses_builtins_test.bas`; a builtin-resolution fixture.
`tests/run_examples.sh:618-622` invokes the *interpreter's* `--add-uses`;
normal execution is a separate contract. No library loads or external callees.

## Entry contract
`examples/add_uses_builtins_test.bas:1,5`: Binds the zero-based CLI argument
array, never reads it and falls through normally. No mutable parameters,
session globals or input.

## Files, keys & record layouts
None. Normal execution writes only stdout. The tool receives a file path
and writes source, not program results.

## Precision, date & quirk notes
The array comprises exact integers. `mean` divides the sum by count; here
binary division is exactly 2. Printing drops the decimal point. The builtin
case conversion maps the three ASCII letters `ada` to `ADA`.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| AB-R01 | 2–3 | Program body | Allocate [1,2,3]; compute (1+2+3)/3 | `2` LF |
| AB-R02 | 4 | After mean | Convert the literal to uppercase | `ADA` LF |
| AB-R03 | 2–4; `tests/run_examples.sh:618-643` | Interpreter `--add-uses` | All called functions are builtins; no import is needed | Unchanged source in `examples/add_uses_builtins_test.out` |

## External calls & error propagation
Only builtin `mean` and `upper`; no handler is declared and no input can
reach an error in these calls.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| AB-V01 | AB-R01–02 | No arguments; repeat with an unused argument | `2\nADA\n` |
| AB-V02 | AB-R03 | Native CLI `--add-uses` | Source bytes unchanged; native-only oracle |

## Open questions, dead code & risks
Do not make the Java program print BASIC source to satisfy a tool golden.
No dead code; the unused parameter is part of entry plumbing.
