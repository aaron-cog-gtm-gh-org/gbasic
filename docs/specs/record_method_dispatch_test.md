# record_method_dispatch_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/record_method_dispatch_test.bas`](../../examples/record_method_dispatch_test.bas). Regression for record reads, immutable-value updates, nesting, and method dispatch with an implicit receiver. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

No CLI parameters are read. `greet()` has no explicit arguments and reads the active record receiver; it does not mutate it. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`person` contains `name` (text), `address` (record with `city` text), and later `hello` (reference to `greet`). No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

The function assigned as `hello` is not immediately invoked. When it is called, `this.name` resolves on the updated `person`, not on the original literal.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/record_method_dispatch_test.bas:8–10` | Before assignments | Read `name` and nested `address.city`. | `ada`, `london`. |
| R02 | `examples/record_method_dispatch_test.bas:12–15` | Perform both assignments | Replace `name` with `grace`, and nested `city` with `baltimore`. | `grace`, `baltimore`. |
| R03 | `examples/record_method_dispatch_test.bas:4–6,17–18` | Store `greet` under `hello`, then invoke the field | Bind the receiver to `person`, concatenate `hi ` and its current `name`. | `hi grace`. |

## 6. External Calls & Error Propagation

Local `greet()` and builtin printing only. There is no missing field, non-function method or error handler in the original execution.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R03 | Run source fixture | `examples/record_method_dispatch_test.out`. | `recordMethodDispatchV01` |
| V02 | R02–R03 | Update a record, attach greeting; invoke on that record and after changing just its name | Old data remains `ada`/`london`; updated city is `baltimore`; responses reflect `grace` then `ada`. | `recordMethodDispatchV02` |

## 8. Open Questions, Dead Code & Risks

No old GTK/gi behavior is implied by lines 1–3; the current script is headless.
