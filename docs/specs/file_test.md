# file_test

## Identity & role
Wave 0, `examples/file_test.gb` → `org.gbasic.migration.examples.FileTest`. Standalone file read/write/append exercise, no callers or imports.

## Entry contract
Top-level script, no argument or return contract. Normal exit 0; uncaught I/O failure exits nonzero.

## Files, keys & record layouts
`examples/tmp_file_test.txt`, relative to the working directory. Plain UTF-8 bytes, no records or channels. **Left on disk** after appending; there is no cleanup in the program.

## Precision, date & quirks
`file_size` is the exact byte count, and `line_count` counts LF plus a nonempty unterminated last line. Print adds a LF after the read string, which already ends in LF.

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| FT-R01 | examples/file_test.gb:1–7 | Entry | Bind file, create/truncate, write `line one\nline two\n`; print exists, size, lines, contents | `true\n18\n2\nline one\nline two\n\n` |
| FT-R02 | examples/file_test.gb:9–10 | First write/read completes | Append `line three\n` and count lines | `3\n`; all three lines remain on disk |

## External calls & error propagation
`write`, `exists`, `file_size`, `line_count`, `read`, `append`, `print`. No traps; I/O errors are located, stop execution, and may leave earlier writes intact.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| FT-V01 | R01–R02 | Existing parent, target absent | Exact tracked golden; artifact is `line one\nline two\nline three\n` |
| FT-V02 | R01–R02 | Longer old text on target | Same golden and artifact; no stale suffix |
| FT-V03 | R01 | No parent | No stdout; line 3 write error, no parent created |

## Open questions, dead code & risks
No dead code. The shell suite removes the output during its own teardown; the program itself never does.
