# find_test

## Identity & role

Wave 0, batch `wave-0-19-text-input`: First-hit text and array search demonstration. Standalone entry point, exercised by `tests/run_examples.sh`; no gBASIC library loads or program calls.

## Entry contract

No stdin; UTF-8 stdout. No arguments, global session keys, or pass-by-reference results. Normal exit is 0.

## Files, keys & record layouts

No opened files, record schemas, keys, or locking. Only standard streams.

## Precision, date & quirk notes

Indices are exact, zero-based codepoint indices for text and zero-based element positions for arrays. A miss returns `nothing`, not `0` or `-1`.

## Exhaustive rules & branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| find_test-R01 | `examples/find_test.bas:1, 7` | Text match / empty needle | Find the first `na` in `banana`; empty needle matches at the start | `2`, then `0` |
| find_test-R02 | `examples/find_test.bas:3–5` | Text miss | `find("banana", "zz") = nothing` is true; a found index would skip the body | `missing` |
| find_test-R03 | `examples/find_test.bas:9–10` | Array hit | Search the assigned three-element array for `banana` | `1` |
| find_test-R04 | `examples/find_test.bas:12–14` | Array miss | `pear` is absent; print only if the result is `nothing` | `missing array` |
| find_test-R05 | `src/eval.c:45921–45964` | Builtin search boundaries | Return first matching position or `nothing` for empty array | Unicode prefix counts codepoints; duplicate array elements return the first |

## External calls & error propagation

`find`'s builtin errors include invalid argument types (1003); the script uses valid types. Its IFs have fixed operands, so the skip outcomes cannot occur in this entry point.

## Test-vector seed table

| Vector ID | Rule numbers (above) | Input / seed | Expected |
| --- | --- | --- | --- |
| find_test-V01 | 01–04 | No input | Byte-exact sibling golden |
| find_test-V02 | 01–05 | Search after U+1F600, first duplicate, empty text/array, miss and index zero | Index counts codepoints; first duplicate wins; `nothing` differs from index zero |

The golden oracle is the tracked sibling `examples/find_test.out`; there are no seeded file records.

## Open questions, dead code & risks

No dead statements. Typed text search covers valid UTF-8; array search port is scoped to text elements used here.
