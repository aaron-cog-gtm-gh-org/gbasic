# this_method_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/this_method_test.bas`](../../examples/this_method_test.bas). Regression for sibling dispatch through `this` with an active receiver. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No script parameters. `area()` and `describe()` have no explicit arguments; `scaled(factor)` reads an exact integer factor (10 in the script). These functions read but do not mutate the active receiver. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`box`: label `box`, width 4, height 3, function fields `area`, `describe`, `scaled`. `other`: label `tile`, width 2, height 5, function fields `area`, `describe` only. No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Dimensions and factors are exact integer operands in this example; receiver binding is dynamic, not captured when a function field is populated.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/this_method_test.bas:7–9,21–22` | Invoke `box.area()` | Multiply receiver width by height, `4 * 3`. | `12`. |
| R02 | `examples/this_method_test.bas:11–14,23` | Invoke `box.describe()` | Call sibling `this.area()` on the same receiver and stringify; prefix receiver label and ` area=`. | `box area=12`. |
| R03 | `examples/this_method_test.bas:16–19,24` | Invoke `box.scaled(10)` | Multiply result of implicit-receiver sibling `area()` by explicit factor. | `120`. |
| R04 | `examples/this_method_test.bas:26–29` | Invoke `other.describe()` | Resolve the sibling function against `other`, use width 2 and height 5 and label `tile`. | `tile area=10`. |

## 6. External Calls & Error Propagation

Internal function fields only, plus builtin string/print. No explicit trap or external dependency.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R04 | Run box and tile fixture | `examples/this_method_test.out`. | `thisMethodV01` |
| V02 | R02–R04 | Invoke `describe` and `scaled` on a record with a different `area` function returning 6 | Dispatch goes through that field: label `tile` produces `tile area=6`, scaling by 0 gives `0`, by −3 gives `-18`. | `thisMethodV02` |

## 8. Open Questions, Dead Code & Risks

There is no missing or wrong-arity method call in the executable source.
