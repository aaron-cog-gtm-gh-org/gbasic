# input_number_integration_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Line input with numeric modifier and increment. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

One read of stdin after flushed `Age: ` prompt. Fixture `41\n` from `tests/run_examples.sh:480–482`. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

`{number}` trims ASCII whitespace and parses signed whole/decimal text exactly when representable; its `strtod` fallback accepts exponent, hex, infinity and NaN spellings and refuses range errors. It parses only up to an embedded NUL (`src/eval.c:19904–19958`). Addition uses exact-number overflow fallback/warning 2112 (`src/eval.c:49660–49727`).

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| input_number_integration_test-R01 | `examples/input_number_integration_test.bas:1–2` | Valid numeric input | Convert before binding age; add exact integer 1 | Prompt and formatted sum + LF |
| input_number_integration_test-R02 | `examples/input_number_integration_test.bas:1` | Input is `nothing` | Modifier rejects non-string/non-number; stop before print | Prompt only; `number modifier expects a number or numeric string`, 1003 |
| input_number_integration_test-R03 | `examples/input_number_integration_test.bas:1` | Blank, invalid or out-of-range numeric text | Modifier rejects invalid string; stop before print | Prompt only; `number modifier expects a valid number string`, 1003 |
| input_number_integration_test-R04 | `examples/input_number_integration_test.bas:2` | Exact integer sum overflows | Degrade to binary and issue 2112 warning | Formatted approximate sum and warning on stderr |

## External calls & error propagation

Uncaught numeric modifier errors cause exit 1; approximation is a warning, not an error.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| input_number_integration_test-V01 | 01 | `41\n` | Byte-exact sibling golden |
| input_number_integration_test-V02 | 01 | ` -2.5 \n`, `4e1`, `41\0extra\n`, `0x1p-1074`, `0x2`, `0e99999999999`, `INFINITY`, `-nan` | After the prompt: `-1.5`, `41`, `42`, `1`, `3`, `1`, `inf`, `-nan`, each with LF |
| input_number_integration_test-V03 | 02–03 | Empty stdin, blank line, `bad`, `1e400`, `1e-400`, `5e-324`, `0x1.3p-1074`, `0x1p1024` | Only prompt, exact reason on stderr and exit 1 |
| input_number_integration_test-V04 | 04 | `9223372036854775807\n` | `Age: 9.223372036854776e+18\n`, sum warning, exit 0 |

The golden oracle is the tracked sibling `examples/input_number_integration_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead code. Age is converted, not validated as a nonnegative integer.
