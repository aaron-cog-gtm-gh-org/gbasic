# array_insert_remove_test

## Identity & role
Wave 0 standalone example, [source](../../examples/array_insert_remove_test.bas), [stdout oracle](../../examples/array_insert_remove_test.out).
No gBASIC callers or loaded modules in this program. Positional mutations; local `without_first(values)` (18–21) receives a private mutable array value.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [1–3](../../examples/array_insert_remove_test.bas#L1) | Insert at index 1 | Shift `c` right to yield `a,b,c`. |
| R02 | [5–7](../../examples/array_insert_remove_test.bas#L5) | Remove at index 1 | Drop `b`, shift `c` left: `a,c`. |
| R03 | [9–12](../../examples/array_insert_remove_test.bas#L9) | Assign returned arrays | Insert `b` then remove index 0: `b,c`. |
| R04 | [14–16](../../examples/array_insert_remove_test.bas#L14) | Insert exactly at length | Use index 2 for `[a,b]`; append `c`: `a,b,c`. |
| R05 | [18–26](../../examples/array_insert_remove_test.bas#L18) | Callee removes index 0 | Return `[y]` while caller retains `[x,y]`; print `x,y`, `y`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R01–R05 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
