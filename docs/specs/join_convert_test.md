# join_convert_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: Canonical text conversion and joining of simple values. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

No stdin; UTF-8 stdout. The loop over a fixed array prints one line per element. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

Default separator is one space (`src/eval.c:46599–46610`). Joining uses canonical `string()` rendering, distinct from an unrestricted call to `string` on complex values (`src/eval.c:18740–18839,20072–20205`). The date has day precision, the duration retains minutes, and USD renders at two decimal places.

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| join_convert_test-R01 | `examples/join_convert_test.bas:3` | Multiple number representations | Join exact integer, decimal, inexact exponent, large exact integer, and exact decimal sum | `1, 2.5, 1e+20, 9007199254740993, 0.3` |
| join_convert_test-R02 | `examples/join_convert_test.bas:4` | Mixed scalar array | Join text, integer, both booleans, date, 90 minutes and USD using `\|` | `id\|7\|true\|false\|2026-11-28\|90 minutes\|12.50` |
| join_convert_test-R03 | `examples/join_convert_test.bas:5–6` | Empty and singleton arrays | Use no separator for zero or one element; append `<` to empty result | `<`, then `3` |
| join_convert_test-R04 | `examples/join_convert_test.bas:7–8` | Omitted separator / NUL in text | Compare numeric and text joins; compare embedded-NUL join with full expected text | Two `true` lines |
| join_convert_test-R05 | `examples/join_convert_test.bas:9–10` | Three integer IDs | Join with comma-space and prepend label | `ids: 17, 4, 2026` |
| join_convert_test-R06 | `examples/join_convert_test.bas:11–13` | Each of five values then loop exhaustion | Join a singleton with empty separator and compare to `string(x)`; stop after fifth | Five `true` lines |
| join_convert_test-R07 | `examples/join_convert_test.bas:1–2; src/eval.c:18767–18809` | Absence or compound element (documented, not evaluated in script) | Refuse first invalid element at its zero-based index rather than stringify it | 1003; no joined text |

## External calls & error propagation

Calls `join`, `chr`, `string` and scalar modifiers, no external callees. Refusals documented in comments are not executed by the entry point.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| join_convert_test-V01 | 01–06 | No input | Byte-exact sibling golden |
| join_convert_test-V02 | 03–04 | Empty/singleton/default separator; embedded NUL with nonempty separator | ``, `3`, `1 2`, full `a\0b-3` |
| join_convert_test-V03 | 07 | `nothing`, `unknown`, and a record following a valid element | Each refuses at element 1 |

The golden oracle is the tracked sibling `examples/join_convert_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead code; lines 1–2 are non-executable comments. Negative branch vectors reflect `tests/negative_join_element_type.bas:1` and `tests/negative_modifier_join_element_type.bas:1`.
