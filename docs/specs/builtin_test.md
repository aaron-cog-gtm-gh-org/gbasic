# builtin_test

## 1. Identity & role

`examples/builtin_test.bas` → `org.gbasic.migration.examples.BuiltinTest`, Wave 0, batch `wave-0-06-core-builtins`. Demonstrates collection length, mean, uppercase and decimal rounding. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

`demo(args)` binds an unused argument array (line 1). Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

`len` is exact, `mean` uses binary division, and the literal `1.235` is exact decimal. `round` with two places rounds ties away from zero. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/builtin_test.bas:1–3` | Always | Bind unused args, assign `[1,2,3]` and obtain its length. | `3`. |
| R02 | `examples/builtin_test.bas:4` | Always | Add scores in order and divide by the count. | `2`. |
| R03 | `examples/builtin_test.bas:5` | Always | Uppercase literal `ada`. | `ADA`. |
| R04 | `examples/builtin_test.bas:6–7` | Always | Round exact `1.235` to scale 2 and finish. | `1.24`. |

## 6. External calls & error propagation

Core `len`, `mean`, `upper`, `round`, `print`. No script-level handlers and no failure inputs.

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–04 | No arguments | `examples/builtin_test.out`. |
| V02 | 01–04 | A trailing argument | Same bytes; arguments are unused. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code. Non-executable comments and blank lines do not change output.
