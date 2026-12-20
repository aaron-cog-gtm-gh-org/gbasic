# args_test

## 1. Identity & role

`examples/args_test.bas` → `org.gbasic.migration.examples.ArgsTest`, Wave 0, batch `wave-0-06-core-builtins`. Demonstrates the CLI argument binding. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

`main(args)` gets a read-only zero-based array of trailing CLI argument strings, excluding the script path (lines 1–4). No args means an empty array, not `nothing`. Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

`count` is an exact integer. Index zero is evaluated only when the array is nonempty. Empty strings are still arguments. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/args_test.bas:4–5` | Every invocation | Bind CLI arguments and convert array length to text. | `argc: N`. |
| R02 | `examples/args_test.bas:6–8` | `N > 0` | Read `args[0]` and append it without quoting; otherwise skip. | `first: <arg0>` or no line. |
| R03 | `examples/args_test.bas:9–12` | Every invocation | Iterate once per argument in order (zero times if empty); finish. | `arg: <arg>` per item. |

## 6. External calls & error propagation

`count`, `string`, `print`; no error handler.

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–03 | No arguments | `examples/args_test.out`. |
| V02 | 01–03 | `""`, `"two words"` | `argc: 2\nfirst: \narg: \narg: two words\n`. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code. Non-executable comments and blank lines do not change output.
