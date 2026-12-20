# add_uses_test

## Identity & role
Wave 0, `examples/add_uses_test.bas`; intentionally missing load declarations.
`tests/run_examples.sh:562-616` invokes the interpreter's `--add-loads` and
`--add-uses` against it. Neither command runs the program.

## Entry contract
`examples/add_uses_test.bas:1,5`: Declares an unused CLI argument array. No
mutable parameters, session globals, or stdin. Unmodified source fails before
printing any result. There is no same-stem runtime golden.

## Files, keys & record layouts
No data-file operations. Tool commands insert statements in source emitted
to stdout; they do not write that source back to disk.

## Precision, date & quirk notes
The arguments to `add` are exact integers 2 and 3; this call is unbound.
`shout` is an assignment modifier, not a function; no implicit load occurs.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| AU-R01 | 1–2 | Normal invocation | First statement requires unresolved `add` | Located failure and no stdout |
| AU-R02 | 3–5 | Only if first statement returns | Apply unresolved `shout` and print its result | DEAD on the unmodified fixture |
| AU-R03 | 1–5; `tests/run_examples.sh:564-587` | Native `--add-loads` | Insert `load math` then `load text` and a blank line following declaration | `examples/add_loads_test.out:1-8` |
| AU-R04 | 1–5; `tests/run_examples.sh:592-615` | Native `--add-uses` | Same insertion with `use` spelling | `examples/add_uses_insert_test.out:1-8` |

## External calls & error propagation
`add` is an unresolved call in the unmodified program; `shout` can be
provided by `examples/libs/text.bas:1-5` but the program does not load it.
There is no error handler. The tool suggestion is not an implicit dependency.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| AU-V01 | AU-R01–02 | Unchanged program; no arguments | Status 1, empty stdout, and stderr: `runtime error at examples/add_uses_test.bas:2:5: undefined function: add -- no function, library function or builtin of that name is in scope at this call (has_builtin("add") asks without raising)` + LF |
| AU-V02 | AU-R03 | Native `--add-loads` | Original tool golden `examples/add_loads_test.out` |
| AU-V03 | AU-R04 | Native `--add-uses` | Original tool golden `examples/add_uses_insert_test.out` |

## Open questions, dead code & risks
No equivalent Java *program* tool golden; migrating native source rewriting
would be a separate tool contract (`.migration/inventory.md:124-127`).
Do not silently apply suggestions and report a successful Java execution.
