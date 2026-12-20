# file_counts_test

## Identity & role
Wave 0, `examples/file_counts_test.bas` → `org.gbasic.migration.examples.FileCountsTest`. Standalone regression for file bytes, codepoints and lines. No imports; only local helper `check`.

## Entry contract
`program main(args)` (line 31) ignores its CLI argument array. `check(label, got, want)` receives values, does not mutate them, and returns `nothing`; callers discard it. No globals or explicit exit code.

## Files, keys & record layouts
Under process-relative `examples`: `tmp_file_counts.txt` receives UTF-8 `héllo world\n`, `tmp_file_counts_ascii.txt` receives `abc\n`, and `tmp_file_counts_empty.txt` receives no bytes. Write creates/truncates; all three files are deleted at the end. No open channels, keys or typed records.

## Precision, date & quirks
Counts are exact integers. `file_size` reads metadata; `line_count` counts LF bytes plus a final unterminated line, if any (src/eval.c:14629–14639). `char_count` uses the lenient codepoint walker: a structurally matching lead/continuation sequence counts once, and an unrecognized or truncated lead consumes one byte (src/eval.c:2664–2692,2881–2894). `len` counts codepoints in the read text; `byte_count` counts its raw byte extent. `string` renders numbers and lowercase booleans like `print`; labels keep trailing spaces.

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| FC-R01 | examples/file_counts_test.bas:22–29 | Rendered values equal | Print `ok   ` + label and return nothing | One LF-terminated success line |
| FC-R02 | examples/file_counts_test.bas:22–29 | Rendered values unequal | Print `MISMATCH ` + label + `: got ` + got + `, want ` + want; return nothing | One LF-terminated mismatch line; no failure status |
| FC-R03 | examples/file_counts_test.bas:31–40 | Entry | Build é from bytes 195,169; write accented text plus LF; check byte, character and line totals | 13, 12, 1 respectively |
| FC-R04 | examples/file_counts_test.bas:46,51–53 | First counts complete | Check inequality, re-read, compare both totals to content counts | `true`, 12=12, 13=13 |
| FC-R05 | examples/file_counts_test.bas:58–62 | UTF-8 checks complete | Write ASCII control; check bytes, codepoints, equality | 4, 4, `true` |
| FC-R06 | examples/file_counts_test.bas:65–74 | ASCII checks complete | Write empty control; check three zero totals, delete files in accent/ASCII/empty order | Three success lines, no fixture files remain |

## External calls & error propagation
Calls `from_bytes`, `chr`, `write`, `file_size`, `char_count`, `line_count`, `read`, `len`, `byte_count`, `delete`, `string`, `print` and local `check`. File failures raise 1004 with no trap; no finally-cleanup, so earlier writes/prints may survive failure.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| FC-V01 | R01,R03–R06 | Writable parent; old longer contents in all three targets | Exact tracked golden and all three paths removed |
| FC-V02 | R01–R02 | Direct local helper: label `fixture `, got 12, want `12`; then got 12, want 13 | `ok   fixture \nMISMATCH fixture : got 12, want 13\n` |
| FC-V03 | R03 | Missing parent | No stdout; line 36 write fails and no parent is created |

## Open questions, dead code & risks
Historical comments at lines 1–20, 34, 42–45, 48–50, 55–57, and 64 are non-executable. The shipped fixture does not trigger the mismatch branch.
