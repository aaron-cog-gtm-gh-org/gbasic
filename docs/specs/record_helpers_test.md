# record_helpers_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/record_helpers_test.bas`](../../examples/record_helpers_test.bas). Exercises ordered record enumeration, membership and functional deletion. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No parameters, stdin, session globals, or return value. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

Fresh record literals `{x:1, y:2}`, `{x:1}`, `{}` use exact integers and plain string field names; arrays from `keys` and `values` have aligned ordering. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Key comparison is exact and case-sensitive. Missing membership is `false`; removal on a miss keeps contents and order; neither operation traps on a miss.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/record_helpers_test.bas:1–2` | `keys` on two fields / empty | Collect field names in literal order. | `["x","y"]` / `[]`. |
| R02 | `examples/record_helpers_test.bas:3–4` | `values` on two fields / empty | Collect field values in the same order. | `[1,2]` / `[]`. |
| R03 | `examples/record_helpers_test.bas:5–7` | `has` on a hit, a miss, or an empty record | Return whether the exact name is present. | `true`, `false`, `false`. |
| R04 | `examples/record_helpers_test.bas:8–10` | `remove_key` on a hit, a miss or an empty record | Produce a new value with matching names filtered, leaving others in order. | `{"y":2}`, `{"x":1,"y":2}`, `{}`. |

## 6. External Calls & Error Propagation

`keys`, `values`, `has`, `remove_key`, `print` are builtins. The script supplies valid argument types, does not trap errors and has no external program calls.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R04 | Run the ten literal cases | `examples/record_helpers_test.out`. | `recordHelpersV01` |
| V02 | R03–R04 | Test `X` against an `x` field; remove `x` from `{x:1,y:2}` | `X` missing; result `{y:2}` with original `{x:1,y:2}` unchanged. | `recordHelpersV02` |

## 8. Open Questions, Dead Code & Risks

Builtin invalid argument types and arities are not used by the program.
