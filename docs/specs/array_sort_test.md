# array_sort_test

## Identity & role
Wave 0 standalone example, [source](../../examples/array_sort_test.bas), [stdout oracle](../../examples/array_sort_test.out).
No gBASIC callers or loaded modules in this program. Stable ascending array sort; local `sorted_copy(values)` (46–49) receives a private mutable array value.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output. Sort is stable; neither absence ranks above the other.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [1–5](../../examples/array_sort_test.bas#L1) | Bare exact numbers | Sort `[3,1,2]`; print indices 0–2 as `1`, `2`, `3`. |
| R02 | [7–9](../../examples/array_sort_test.bas#L7) | Assigned strings | Sort banana/apple/orange lexically; print `apple,banana,orange`. |
| R03 | [11–15](../../examples/array_sort_test.bas#L11) | Assigned flags | Sort false before true, keeping repeats; print `false`, `true`, `true`. |
| R04 | [21–26](../../examples/array_sort_test.bas#L21) | First absence guard | Stable sort `[unknown,nothing,unknown]`, length `3`; only if first is unknown print `entry order kept` (otherwise skip). |
| R05 | [27–29](../../examples/array_sort_test.bas#L27) | Second absence guard | Only if second is nothing print `and nothing stayed second`; ordinary nonmatching values skip this print. |
| R06 | [33–34](../../examples/array_sort_test.bas#L33) | Ordinary/absent mixture | Sort `[3,unknown,1,nothing]`; ordinary exact values sort first; equal-ranked absences keep entry order. Stringify and print `1,3,unknown,nothing`. |
| R07 | [36](../../examples/array_sort_test.bas#L36) | Literal | Sort `[b,a,c]`; print `a,b,c`. |
| R08 | [38–44](../../examples/array_sort_test.bas#L38) | Empty/singleton | Bare sorts leave arrays unchanged; print `0`, `solo`. |
| R09 | [46–54](../../examples/array_sort_test.bas#L46) | Function argument | Sort callee copy of `[b,a]`; print base `b,a` and result `a,b`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R04–R06, R08 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
