# array_take_test

## Identity & role
Wave 0 standalone example, [source](../../examples/array_take_test.bas), [stdout oracle](../../examples/array_take_test.out).
No gBASIC callers or loaded modules in this program. First/last removal; local `take_copy(values)` (18–20) receives a private mutable array value and returns its old last element, not the shortened array.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output. An empty array raises invalid-function-call 1003; a stored `nothing` is not emptiness (`src/eval.c:19115–19140`).

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [1–4](../../examples/array_take_test.bas#L1) | Take first | Return `a` and shorten `[a,b,c]` to `[b,c]`; print both. |
| R02 | [6–9](../../examples/array_take_test.bas#L6) | Take last | Return `c` and shorten `[a,b,c]` to `[a,b]`; print both. |
| R03 | [11–16](../../examples/array_take_test.bas#L11) | A real missing element | Remove `nothing` from `[nothing,x]`; if equal to `nothing`, print `nothing taken` (otherwise skip), then print `x`. |
| R04 | [18–25](../../examples/array_take_test.bas#L18) | Function argument | Taking last of `[a,b]` returns `b`, leaving caller unchanged; print `b`, `a,b`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R01–R04 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
