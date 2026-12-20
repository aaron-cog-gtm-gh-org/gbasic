# reflect_test

## 1. Identity & role

`examples/reflect_test.bas` → `org.gbasic.migration.examples.ReflectTest`, Wave 0, batch `wave-0-06-core-builtins`. Demonstrates scope and value reflection with recoverable missing-name lookup. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

Top-level script: no argument binding. Own scope starts empty and holds the script's assignments. No imports or global external state. Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

Scope names are sorted and captured before assigning `vars`; record fields remain in insertion order. String counts are bytes. Arrays are zero-based. Value copies prevent true self-reference; `inspect` reports a shallow descriptor, with recursive eligibility only for `serializable`. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/reflect_test.bas:5–18` | Always | Bind `num=42`, `str="hi"`, `flag=true`, `none=nothing`, `unk=unknown`, `arr=[10,20,30]`, `rec={alpha:1,beta:{deep:2},gamma:[true,false]}`. Snapshot scope before binding `vars`; print each name. | Variables header, then `arr flag none num rec str unk`, one per line. |
| R02 | `examples/reflect_test.bas:21–26` | Always | Describe number kind/category/serializability, string kind/count, and kinds of boolean, nothing and unknown. | `number scalar ser=true`, `string count=2`, `boolean`, `nothing`, `unknown`. |
| R03 | `examples/reflect_test.bas:29–31` | Always | Look up `num` and `rec` by name; print value and kind respectively. | `42`, `record`. |
| R04 | `examples/reflect_test.bas:34–41` | Always | Count record fields; enumerate `alpha,beta,gamma` in order; read `beta` and its `deep` field. | `count=3`, each field on its own line, `beta.count=1`, `2`. |
| R05 | `examples/reflect_test.bas:44–50` | Always | Count `arr`, read indices 0 and 2, then read `gamma` and its index 1. | `count=3`, `10`, `30`, `array count=2`, `false`. |
| R06 | `examples/reflect_test.bas:53–57` | Always | Inspect record and string with descriptors of kind, type, category, serializability, count. Print the specified fields only. | `record record container ser=true count=3`, `string scalar count=2`. |
| R07 | `examples/reflect_test.bas:60–69` | Always | Recursively test record and array serializability; assign the pre-update empty record to `cyc.self`, inspect its kind, and test outer record. | `true`, `true`, cycle header, `record`, `true`. |
| R08 | `examples/reflect_test.bas:72–78` | Missing name on line 74 | Install `on error goto next`. Lookup raises; assignment is not completed. The next statement sees the error, prints `true`, then prints `continued`. If no error, omit `true` (unreachable with this scope and literal). | Recover header, `true`, `continued`; no uncaught error. |

## 6. External calls & error propagation

`reflect.variables/get/kind/category/serializable/count/fields/field/element/inspect`; primitives defined in `src/eval.c:38107–38439`. The only triggered failure is the missing variable; the source catches it via `on error goto next`, with no stderr expected.

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–08 | Run script | `examples/reflect_test.out`, no stderr. |
| V02 | 01,03,08 | Scope helper with keys `z` and `A`, read `A`, then look up `a` | `A,z` in order, named value for `A`, unknown-variable error for `a`. |
| V03 | 04–07 | Traversal helper on an empty record inserted into its replacement snapshot, UTF-8 `é`, and a list of two booleans | Child stays empty; string count is 2; index −1 fails; nested supported data serializes. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code; the no-error branch described in R08 is not reachable under the fixed inputs. Non-executable comments and blank lines do not change output.
