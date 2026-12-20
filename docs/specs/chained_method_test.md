# chained_method_test

## Identity & role
Wave 0 standalone example, [source](../../examples/chained_method_test.bas), [stdout oracle](../../examples/chained_method_test.out).
No gBASIC callers or loaded modules in this program. Dispatch record methods on field, index and function expressions. `area()` and `label()` have an implicit receiver; `make_box(n)` reads an exact numeric side; `bump()` mutates outer record `counter.n`.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. The counter is run-local state, initialized each time.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [6–13](../../examples/chained_method_test.bas#L6) | Receiver dispatch | Area returns `this.w * this.h`; label returns `this.tag + "=" + string(this.area())`. |
| R02 | [16–18](../../examples/chained_method_test.bas#L16) | Field receiver | `outer.inner` has w=4, h=3, tag=r; print `12`, `r=12`. |
| R03 | [21–22](../../examples/chained_method_test.bas#L21) | Indexed receiver | First box has w=2, h=5; print `10`. |
| R04 | [25–31](../../examples/chained_method_test.bas#L25) | Call result receiver | Factory places n in both dimensions and tag `sq`; side 6 prints `36`, side 3 prints `sq=9` via nested dispatch. |
| R05 | [34–40](../../examples/chained_method_test.bas#L34) | Side effect of evaluating receiver | Initialize `counter.n=0`; each bump increments it and returns w=10,h=1,tag=x; dispatch evaluates bump once and prints `10`, `1`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R01, R04–R05 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
