# array_cow_test

## Identity & role
Wave 0 standalone example, [source](../../examples/array_cow_test.bas), [stdout oracle](../../examples/array_cow_test.out).
No gBASIC callers or loaded modules in this program. Array and record value semantics. Local functions: `read_first(arr)` reads element zero; `mutate_first(arr)` writes its copy then returns element zero; `make_array()` creates a fresh list; `join_nums(arr)` reads its list.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0. Stderr contains warning [2125] at line 12, column 5: `mutate_first` changes its private copy of `arr` without returning the array. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output. Serialized packets are binary strings, start with `gBS` and version byte 3, and use tagged values, little-endian fixed-width fields and unsigned LEB128 lengths (`src/eval.c:20538–20572`, `src/eval.c:20714–20841`). This batch uses only the demonstrated v3 value kinds.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [7–19](../../examples/array_cow_test.bas#L7) | Helper calls | Return element 0, overwrite element 0 with 42 in a private argument, or return a fresh `[0,0,0]`, respectively. |
| R02 | [21–27](../../examples/array_cow_test.bas#L21) | Join helper | Append decimal text for each item into `parts`; join with comma (no items gives empty text). |
| R03 | [30–33](../../examples/array_cow_test.bas#L30) | Single alias | Mutate b[0]=99; `a=1,2,3 b=99,2,3`. |
| R04 | [36–40](../../examples/array_cow_test.bas#L36) | Three alias bindings | Mutate y[1]=200; `x=10,20,30 y=10,200,30 z=10,20,30`. |
| R05 | [43–47](../../examples/array_cow_test.bas#L43) | Unaliased writes | Set all three array elements; `u=1,2,3`. |
| R06 | [50–54](../../examples/array_cow_test.bas#L50) | Nested arrays | Change copied `[0][0]` to 77; original remains 1 and both `[1][1]` remain 4. |
| R07 | [57–60](../../examples/array_cow_test.bas#L57) | Record in array | Change copied first record's `v` to 55; original remains 1. |
| R08 | [63–66](../../examples/array_cow_test.bas#L63) | Array in record | Change copied `rows[0]` to 88; original remains 1 and `tag` remains `t`. |
| R09 | [69–75](../../examples/array_cow_test.bas#L69) | Read/write function arguments | Read returns 1; mutate returns 42; both caller lists retain first element 1. |
| R10 | [78–81](../../examples/array_cow_test.bas#L78) | Function return | Mutate first result to 9; second result begins at 0. |
| R11 | [84–93](../../examples/array_cow_test.bas#L84) | Bare and assigned append | Both targets grow to `[1,2,3]`; old copies retain `[1,2]`; assigned result contains `[1,2,3]`. |
| R12 | [96–102](../../examples/array_cow_test.bas#L96) | While gi < 10 | Start gi=0; append gi² then increment. At false exit print size 10, item 9 = 81 and item 0 = 0. |
| R13 | [105–112](../../examples/array_cow_test.bas#L105) | Insert and remove | Mutate targets to `[1,2,3,4]` and `[1,3,4]`, retaining aliases `[1,2,4]` and `[1,2,3,4]`. |
| R14 | [115–122](../../examples/array_cow_test.bas#L115) | Sort and reverse | Results are `[1,2,3]`, `[3,2,1]`; aliases stay `[3,1,2]`, `[1,2,3]`. |
| R15 | [125–131](../../examples/array_cow_test.bas#L125) | Iteration copies each record | Add 100 to each local `v` and accumulate: 101+102+103=306; source first `v` remains 1. |
| R16 | [134–137](../../examples/array_cow_test.bas#L134) | Structural equality | Both distinct and assigned arrays compare true, not by identity. |
| R17 | [140–143](../../examples/array_cow_test.bas#L140) | Binary snapshot | Read `[1,[2,3],{k:4}]` from serialized bytes then set first item to 100; length 3, nested item 3 and field `k=4`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R06–R10, R11, R16 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
