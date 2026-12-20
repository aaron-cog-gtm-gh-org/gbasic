# input_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Unmodified line input and greeting. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

One read of stdin; `Name: ` prompt stdout without LF; one greeting line follows. Fixture `Ada\n` from `tests/run_examples.sh:424–426`. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

LF terminates the input; one trailing CR is removed even without LF. Blank input is empty text, EOF is `nothing`, and other bytes including NUL are retained (`src/eval.c:44504–44555`, `tests/run_core.sh:396–421`). Text `+` uses `string()` so EOF renders as `nothing` (`src/eval.c:49445–49475,20072–20096`).

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| input_test-R01 | `examples/input_test.bas:1` | Every run | Flush the prompt and read a line | `Name: ` immediately; preserve name byte content |
| input_test-R02 | `examples/input_test.bas:2` | Name is text (including blank) | Concatenate fixed greeting prefix with input | `Hello ` + name + LF |
| input_test-R03 | `examples/input_test.bas:1–2` | Immediate EOF | Concatenate with the canonical rendering of `nothing` | `Name: Hello nothing\n` |

## External calls & error propagation

Only `input`/`print` and text concatenation. No source error handler; none of these values causes a language error.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| input_test-V01 | 01–02 | `Ada\n` | Byte-exact sibling golden |
| input_test-V02 | 01–02 | Blank line, final line without LF, CRLF and embedded NUL/raw bytes | Prompt + literal greeting prefix + input contents + LF, removing only input line ending |
| input_test-V03 | 01,03 | Empty stdin | `Name: Hello nothing\n` |

The golden oracle is the tracked sibling `examples/input_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead code. A bare CR inside a line is content, not a line break.
