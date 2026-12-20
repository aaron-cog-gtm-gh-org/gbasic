# chr_code_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Character and codepoint demonstration. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

No stdin; UTF-8 stdout. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

`chr` makes one Unicode scalar, not a byte/UTF-16 code unit. `code` returns the first codepoint, not a whole-string encoding. `chr(0)` is valid.

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| chr_code_test-R01 | `examples/chr_code_test.bas:1–2` | ASCII scalar arguments | Construct characters and concatenate the three on line 2 | `n`, `ABC` |
| chr_code_test-R02 | `examples/chr_code_test.bas:3–5` | Nonempty text | Read first codepoint, with `chr` around the result on line 5 | `110`, `65`, `Z` |
| chr_code_test-R03 | `examples/chr_code_test.bas:6–7` | Non-ASCII scalar arguments | Encode U+00E9; round-trip U+00C8 | `é`, `200` |
| chr_code_test-R04 | `examples/chr_code_test.bas:8–9` | Space | Decode or construct U+0020 and compare with literal space | `32`, `true` |
| chr_code_test-R05 | `src/eval.c:43839–43899` | Builtin text boundary (not called with invalid data in the script) | Encode scalar 0 through U+10FFFF except surrogates; reject invalid scalars and empty text | U+0000 / U+10FFFF round-trip; invalids refuse |

## External calls & error propagation

`chr`/`code`: type, empty input, or invalid scalar errors use code 1003; all authored calls are valid.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| chr_code_test-V01 | 01–04 | No input | Byte-exact sibling golden |
| chr_code_test-V02 | 05 | NUL, U+1F600, U+10FFFF, negative, surrogate, past ceiling, empty | Valid scalars round-trip; invalid calls refuse |

The golden oracle is the tracked sibling `examples/chr_code_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead lines. Tests exercise valid UTF-8 text; Java's typed helpers do not take malformed UTF-8 byte sequences.
