# modifier_escape_test

## Identity & role
Wave 0, `examples/modifier_escape_test.bas`. The original checks that the
modifier and literal scanners agree on string escapes; comments at lines
1–20 identify the three scanner stages. Caller: `tests/run_examples.sh:74`.

## Entry contract
Lines 46,101 bind an ignored CLI argument array and delimit normal
fallthrough. `codes` and `report` take values, not references; no globals,
stdin input or loads. The only side effect is stdout.

## Files, keys & record layouts
No data files. `report` prints the label (including source padding), a space,
`clause=[<bytes>] literal=[<bytes>] identical=<boolean>`, then LF.
Each byte is unsigned and decimal; commas have no surrounding spaces.

## Precision, date & quirk notes
Byte count and index are exact integers; they are not UTF-16 units or
code-point counts. Unicode scalar escapes become UTF-8 before reporting.
Variable and literal split separators are the same newline value.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| ME-R01 | 22–36 | `codes(s)` | Start empty at i=0; while i<byte_count(s), append comma iff i>0, append byte_at(s,i), increment | Return decimal byte list; empty returns empty |
| ME-R02 | 38–44 | `report(label,clause,literal)` | Encode both inputs, compare encoded strings, concatenate fields | Print report and return nothing |
| ME-R03 | 47–52 | Startup and first case | Pair [a,b]; header; join and literal concatenate with newline | Bytes 97,10,98 |
| ME-R04 | 54–61 | Tab, quote, backslash | Join and literal concatenate separately for each | Bytes 97,(9, 34, or 92 respectively),98 |
| ME-R05 | 63–67 | Unicode scalars U+263A and U+1F600 | Same two routes | Bytes 97,226,152,186,98 and 97,240,159,152,128,98 |
| ME-R06 | 69–76 | Plain, mixed and all-four separators | Same two routes | Interior bytes 112,108,97,105,110; 120,10,121,9,122; 113,34,114,92,115,10,116 |
| ME-R07 | 78–88 | Newline split | Form three lines, split on inline and stored newline; compare counts; index first and last | Counts 3 and 3; agree=true; first=one last=three |
| ME-R08 | 90–96 | Quote/backslash splits | Split a,b joined by each literal separator | Both counts 2 |
| ME-R09 | 98–101 | Consecutive newline separator | Report both paths with two newlines | Bytes 97,10,10,98 |

## External calls & error propagation
`byte_count`, `byte_at`, `count`, print; assignment join and split. No
handlers or reachable errors. All indexing remains inside source bounds.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| ME-V01 | ME-R01–09 | Fixed literals | Entire tracked byte golden |
| ME-V02 | ME-R01–02 | Empty, single and multibyte strings; compare empty to nonempty | No comma in a one-byte report, empty list for empty input, unsigned UTF-8, identical=false for unlike inputs |
| ME-V03 | ME-R03–09 | Decode the same escapes or use an already-decoded separator | Identical output; literal separators never interpreted as regex |

## Open questions, dead code & risks
No dead executable code. Java can preserve two decoding paths at the
behavior boundary, but its execution does not exercise gBASIC scanner
classification; leave the native regression active.
