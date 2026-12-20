# program_test — explicit program entry

## Identity & role
Wave 0; [examples/program_test.bas](../../examples/program_test.bas) demonstrates a named CLI program with a declared argument.

## Entry contract
`demo(args)` receives a zero-based array of the CLI strings after the source path (`examples/program_test.bas:1`); it neither reads nor mutates it. No globals, caller besides CLI, or explicit return. Expected exit is 0.

## Files, keys & record layouts
No files, channels, records, or external state.

## Precision, dates & quirks
No computations, dates, or slicing. The greeting is invariant to the arguments.

## Rules & branches
| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| PG-R01 | `examples/program_test.bas:1–3` | Enter `demo` | No mutation or branch | Print `hello from program` and LF |

## Calls & error propagation
Only print at `examples/program_test.bas:2`; no external calls or traps.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| PG-V01 | PG-R01 | Empty CLI arguments | Exact `examples/program_test.out` |
| PG-V02 | PG-R01 | CLI arguments `"ignored"` and `""` | Same output and no argument-dependent behavior |

## Open questions, dead code & risks
None.
