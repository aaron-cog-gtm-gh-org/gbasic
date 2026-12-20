# file_overwrite_test

## Identity & role
Wave 0, `examples/file_overwrite_test.gb` → `org.gbasic.migration.examples.FileOverwriteTest`. Standalone byte-position file overwrite exercise, no callers or imports.

## Entry contract
Top-level script, no inputs apart from working directory and prior file state. Normal exit 0; uncaught I/O failure is nonzero.

## Files, keys & record layouts
Only `examples/tmp_file_overwrite_test.txt`. ASCII content, written/read as bytes; no records or channels. No parent creation.

## Precision, date & quirks
Positions are zero-based byte offsets. Empty string at a valid offset is a successful no-op. Exact EOF is allowed and extends the file; an offset beyond EOF raises. All source positions are integers (src/eval.c:15753–15830).

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| FO-R01 | examples/file_overwrite_test.gb:1–7 | File exists / is absent | Delete if present; write `ABCDEFGHIJ` | Initial ten bytes, no stdout |
| FO-R02 | examples/file_overwrite_test.gb:8–9 | Initial write succeeds | Write `xyz` at byte offset 3 without truncating suffix | `true\nABCxyzGHIJ\n` |
| FO-R03 | examples/file_overwrite_test.gb:11–12 | Middle overwrite succeeds | Write zero bytes at offset 0 | `true\nABCxyzGHIJ\n` again |
| FO-R04 | examples/file_overwrite_test.gb:14–15 | Empty overwrite succeeds | Take current byte size, write `KLM` there | `true\nABCxyzGHIJKLM\n` |
| FO-R05 | examples/file_overwrite_test.gb:17–18 | EOF overwrite succeeds | Delete then test existence | `true\nfalse\n`; no file remains |

## External calls & error propagation
`exists`, `delete`, `write`, `overwrite`, `read`, `file_size`, `print`. No catch or retry. A failed operation stops subsequent output and cleanup.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| FO-V01 | R01–R05 | Parent exists, file absent | Tracked golden, file deleted |
| FO-V02 | R01–R05 | Existing longer file | Same golden; stale bytes do not survive and file is deleted |
| FO-V03 | R01 | No parent | No stdout; line 7 write error, no parent created |
| FO-V04 | R01 | File path is a nonempty directory | No stdout; line 4:5 nonrecursive delete refusal, directory intact |

## Open questions, dead code & risks
No dead code. Although the builtin rejects out-of-bounds offsets, the script only supplies in-bounds offsets.
