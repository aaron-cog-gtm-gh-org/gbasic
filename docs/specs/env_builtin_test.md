# env_builtin_test

## 1. Identity & role

`examples/env_builtin_test.bas` → `org.gbasic.migration.examples.EnvBuiltinTest`, Wave 0, batch `wave-0-06-core-builtins`. Shows the distinction between an unset environment variable and a string. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

`demo(args)` ignores CLI arguments (line 1). Reads only the two named variables below and never changes the environment. Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

`env` returns an exact string (including an empty value) or `unknown`, not `nothing`. `is_unknown` is true only for the latter. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/env_builtin_test.bas:1–2` | Every invocation | Look up `GBASIC_ENV_TEST_VALUE`, then print the returned value. | Value text or `unknown` when absent. |
| R02 | `examples/env_builtin_test.bas:3–4` | Every invocation | Look up `GBASIC_ENV_TEST_MISSING` and test whether it is `unknown`; finish. | `true` if absent; `false` if present, including empty. |

## 6. External calls & error propagation

Core `env`, `is_unknown`, `print`. No recovery handler. The native harness exports the first variable and unsets the second (`tests/run_examples.sh:30–31`).

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–02 | First `configured`, second absent | `examples/env_builtin_test.out`. |
| V02 | 01–02 | First absent, second empty | `unknown\nfalse\n`. |
| V03 | 01–02 | First empty, second absent | `\ntrue\n`. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code. Non-executable comments and blank lines do not change output.
