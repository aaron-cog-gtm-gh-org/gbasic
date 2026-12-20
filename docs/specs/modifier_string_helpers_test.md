# modifier_string_helpers_test

## Identity & role
Wave 0, `examples/modifier_string_helpers_test.bas`. Called by
`tests/run_examples.sh:167`; exercises builtin assignment modifiers.

## Entry contract
No arguments, globals, parameters, external inputs or handlers. Falls
through, printing six lines.

## Files, keys & record layouts
None; tracked same-stem stdout fixture.

## Precision, date & quirk notes
Spans are zero-based when indexed; lengths are exact integers. Default
split skips runs of C whitespace. An explicit separator is a literal
substring and preserves empty fields. String length counts Unicode code
points. See `src/eval.c:18579-18740`.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| MS-R01 | 1–2 | Assign trimmed | Strip two leading and two trailing spaces; leave internal space | joe jones |
| MS-R02 | 4–6 | Assign split with no delimiter | Split apple banana orange into three words; read array length and index 1 | 3, then banana |
| MS-R03 | 8–9 | Assign split with comma | Split literal commas and read index 2 | orange |
| MS-R04 | 11–12 | Assign join | Concatenate the MS-R02 words with comma-space | apple, banana, orange |
| MS-R05 | 14–15 | Assign length | Count code points of abcdef | 6 |

## External calls & error propagation
`trimmed`, `split`, `join`, `length`, `len` and print are builtins.
All fixed operands and indexes are valid. The explicit splitter rejects an
empty separator; omitted split and empty text can instead return no fields.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| MS-V01 | MS-R01–05 | Fixed operands | Tracked golden |
| MS-V02 | MS-R01–03, MS-R05 | Tabs/spaces around words, whitespace only, explicit adjacent/trailing commas, empty delimiter, supplementary code point | Whitespace elided, explicit empties retained, empty delimiter refused, one supplementary scalar counts as one |
| MS-V03 | MS-R04 | No words, a single word, multiple words | Empty text, the word alone, delimiter only between elements |

## Open questions, dead code & risks
No dead executable statements; distinguish empty explicit delimiter from
omitted delimiter.
