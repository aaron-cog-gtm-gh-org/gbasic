# array_unique_test

## Identity & role
Wave 0 standalone example, [source](../../examples/array_unique_test.bas), [stdout oracle](../../examples/array_unique_test.out).
No gBASIC callers or loaded modules in this program. Stable duplicate removal; local `unique_copy(values)` (24–27) receives a private mutable array value.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output. Deduplication uses structural equality, not the three-valued `=` expression.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [1–3](../../examples/array_unique_test.bas#L1) | Bare strings | Drop later occurrences from `[a,b,a,c,b]`, print `a,b,c`. |
| R02 | [5–10](../../examples/array_unique_test.bas#L5) | Assigned exact numbers | Drop later repeats from `[1,2,1,3,2]`, print `3`, `1`, `2`, `3`. |
| R03 | [12–17](../../examples/array_unique_test.bas#L12) | First absence guard | Deduplicate `[nothing,unknown,nothing,unknown]` into two different absences; print `2`; only if first is `nothing` print `nothing`. |
| R04 | [18–20](../../examples/array_unique_test.bas#L18) | Second absence guard | Only if second is unknown print `unknown`; otherwise skip. |
| R05 | [22](../../examples/array_unique_test.bas#L22) | Literal | Deduplicate `[x,y,x]`; print `x,y`. |
| R06 | [24–32](../../examples/array_unique_test.bas#L24) | Function argument | Deduplicate callee's `[a,a,b]`; print base `a,a,b`, return `a,b`. |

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
