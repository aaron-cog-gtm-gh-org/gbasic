# input_birth_year_concat_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Two prompts, greeting, and numeric birth-year concatenation. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

Two reads from the same stdin after flushed prompts. Fixture `Ada\n41\n` from `tests/run_examples.sh:508–510`. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

Uses literal year 2026, not system time or date math. Text addition uses canonical `string()`; age uses `{number}` and subtraction uses exact-number rules (`src/eval.c:19904–19958,49445–49475,49660–49727`).

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| input_birth_year_concat_test-R01 | `examples/input_birth_year_concat_test.bas:1–3` | Every run | Print introductory line, read name, concatenate name (or `nothing`) | `Hello world!\nWhat is your Name? Hello then, ` + name text + LF |
| input_birth_year_concat_test-R02 | `examples/input_birth_year_concat_test.bas:4–6` | Second read converts successfully | Compute `2026 - age`; append result and period to fixed prefix | `How old are you? You were born in ` + canonical number + `.\n` |
| input_birth_year_concat_test-R03 | `examples/input_birth_year_concat_test.bas:4–6` | Second read produces EOF or invalid numeric text | Refuse before subtraction/output | Prior output and age prompt remain; located error 1003; failed exit |
| input_birth_year_concat_test-R04 | `examples/input_birth_year_concat_test.bas:5–6` | Exact integer difference overflows | Degrade to binary and issue 2112 warning | Formatted approximate birth year and warning on stderr |

## External calls & error propagation

No error handler. Numeric failure stops after the second prompt; no reprompt.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| input_birth_year_concat_test-V01 | 01–02 | `Ada\n41\n` | Byte-exact sibling golden |
| input_birth_year_concat_test-V02 | 01–02 | `\n-0.5` | Empty greeting name; birth year `2026.5` |
| input_birth_year_concat_test-V03 | 01,03 | Empty stdin; separately `Ada\nno\n` | Both prompts and greeting (EOF name is `nothing`); only located age error, exit 1 |
| input_birth_year_concat_test-V04 | 04 | `Ada\n-9223372036854775808\n` | Birth year `9.223372036854778e+18`, difference warning, exit 0 |

The golden oracle is the tracked sibling `examples/input_birth_year_concat_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead code. A fractional age is accepted, and the result need not be whole.
