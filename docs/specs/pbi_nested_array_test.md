# pbi_nested_array_test

## 1. Identity & Role

Wave 0, batch `wave-0-03-arrays-records`; [`examples/pbi_nested_array_test.bas`](../../examples/pbi_nested_array_test.bas). Self-checks policy-based inheritance (PBI) when copying nested records and arrays. Launched directly; no incoming or outgoing program dependency in the batch inventory.

## 2. Entry Contract

The top-level script takes no inputs. Each run initializes its own global `serials` list; `new_serial()` mutates it by name, and `check(label, got, want)` reads its three arguments without mutating them. Output is stdout, one UTF-8 LF-terminated line per print; the successful fixture ends normally.

## 3. Files, Keys & Record Layouts

`engine` holds exact integer `serial` with a deferred reset and exact integer `rpm` with copy. Container fields are `make` (text), `motor` (engine), `motors` (array of engines), `racks` (array of arrays of engines), and `tags` (array of strings). No files, channels, locks, or external records.

## 4. Precision, Date & Quirk Notes

Array indices are zero-based. Scalar array contents are shared until write (or represented by immutable values); copy recursively re-derives records at every array depth. Reset policy persists on the derived field. The historical comments at lines 1–12 describe the pre-fix behavior, not the oracle.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/pbi_nested_array_test.bas:13–18,27` | Initialize, or evaluate the engine's deferred reset | Start with `[]`; each reset appends `"s"` and returns the new count. Construct `engine` with colon values 0/0 without calling reset. | Prototype construction consumes no serial. |
| R02 | `examples/pbi_nested_array_test.bas:19–25` | `got = want` / otherwise | Compare values; concatenate the label and, for a mismatch, the stringified actual and expected. | `ok   <label>` / `MISMATCH <label>: got <got>, want <want>`. |
| R03 | `examples/pbi_nested_array_test.bas:29–34` | Construct car; derive two cars | Initial nested engine consumes serial 1; copying the motor field resets it independently for each derived car. | `c1.motor.serial=2`, `c2.motor.serial=3`; two `ok` lines. |
| R04 | `examples/pbi_nested_array_test.bas:36–41` | Construct fleet; derive two fleets | Initial array element consumes serial 4; derive element 0 anew for each fleet. | `f1.motors[0].serial=5`, `f2.motors[0].serial=6`; two `ok` lines. |
| R05 | `examples/pbi_nested_array_test.bas:43–48` | Construct depot; derive twice | Nested array element consumes serial 7; recurse through both levels to copy. | `d1.racks[0][0].serial=8`, `d2.racks[0][0].serial=9`; two `ok` lines. |
| R06 | `examples/pbi_nested_array_test.bas:50–58` | Copy a record-free string array, then append `z` to the derived field | Preserve the source array and replace the derived array with an extended value. | Source count 2; derived count 3; two `ok` lines. |
| R07 | `examples/pbi_nested_array_test.bas:60–66` | Derive from previously derived `f1` | Re-apply the reset policy on `f1`'s nested engine instead of flattening it into plain data. | `g1.motors[0].serial=10`; `ok` and `new_serial calls: 10`. |

## 6. External Calls & Error Propagation

No external programs or modules. `append`, `count`, `string` and `print` are builtins. No error trap; the mismatch branch reports text and continues rather than failing the process.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / initial state | Expected | Java test |
| --- | --- | --- | --- | --- |
| V01 | R01–R07 | Unmodified no-arg script | `examples/pbi_nested_array_test.out` (9 success lines and counter 10). | `pbiNestedArrayV01` |
| V02 | R02 | `check("trial", 4, 5)` | `MISMATCH trial: got 4, want 5`. | `pbiNestedArrayV02` |
| V03 | R01, R05–R07 | Build a fresh engine and a mixed nested array with a scalar-only leaf and one derived engine, then derive twice | Prototype serial 0, reset starts at 1; child engines get 2 and 3 in successive derivations. The scalar list remains unchanged. | `pbiNestedArrayV03` |

## 8. Open Questions, Dead Code & Risks

The rules exercise copy/reset, not link/exclude derivation, and do not impose interpreter allocation or timing guarantees on Java.
