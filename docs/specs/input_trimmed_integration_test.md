# input_trimmed_integration_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Line input with ASCII trim modifier. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

One read of stdin after flushed `Name: ` prompt. Fixture `  Joe Jones  \n` from `tests/run_examples.sh:452–454`. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

`{trimmed}` removes only ASCII whitespace (space or HT through CR) at either end; preserves internal whitespace, NUL and non-ASCII whitespace (`src/eval.c:18605–18628,53878–53885`).

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| input_trimmed_integration_test-R01 | `examples/input_trimmed_integration_test.bas:1` | `input` returns text | Read after the prompt, then trim ASCII edge whitespace | Name content retained between trimmed edges |
| input_trimmed_integration_test-R02 | `examples/input_trimmed_integration_test.bas:2` | Conversion succeeds, even if name is empty | Concatenate prefix/suffix brackets | `Name: [` + trimmed bytes + `]\n` |
| input_trimmed_integration_test-R03 | `examples/input_trimmed_integration_test.bas:1–2` | EOF (`nothing`) | Trim refuses; line 2 does not execute | Only prompt on stdout; runtime error 1003 `trim expects a string`; nonzero exit |

## External calls & error propagation

Uncaught `{trimmed}` error on EOF; no retry or fallback.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| input_trimmed_integration_test-V01 | 01–02 | `  Joe Jones  \n` | Byte-exact sibling golden |
| input_trimmed_integration_test-V02 | 01–02 | Whitespace-only; ASCII edges around a UTF-8 NBSP or NUL | `Name: []\n`; retain non-ASCII spaces/NUL |
| input_trimmed_integration_test-V03 | 03 | Empty stdin | Prompt only, located line 1 refusal and exit 1 |

The golden oracle is the tracked sibling `examples/input_trimmed_integration_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead code. It is not Java `String.trim()` (which removes NUL) or Unicode `strip()`.
