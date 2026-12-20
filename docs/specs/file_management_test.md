# file_management_test

## Identity & role
Wave 0, `examples/file_management_test.gb` → `org.gbasic.migration.examples.FileManagementTest`. Standalone copy/move/list/delete example, no callers or imports.

## Entry contract
Top-level script; no arguments, globals or return value. Uses working-directory-relative fixture. Uncaught I/O failure stops the script; success exits 0.

## Files, keys & record layouts
Existing `examples/file_management_fixture` contains three file references: `phase1_source.txt`, `phase1_copied.txt`, `phase1_moved.txt`. File content is raw UTF-8 `phase one\n`. `files` returns the same six fields as `list` (name, path, type, size, modified, relative) but excludes entries classified as folders; the code uses only path and type. No keyed files or channels.

## Precision, date & quirks
`exists` tests metadata, not readability. `files` is one-level and path-sorted by unsigned bytes. The filter is a lexical `starts_with` on the printed fixture-relative path, not a suffix/extension check. Printing the read content adds LF after its existing LF, leaving a blank line.

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| FM-R01 | examples/file_management_test.gb:1–9 | Entry; source exists / is absent | Bind references; delete source only if present | No stdout |
| FM-R02 | examples/file_management_test.gb:10–12 | Copied file exists / is absent | Delete only if present | No stdout |
| FM-R03 | examples/file_management_test.gb:13–15 | Moved file exists / is absent | Delete only if present | No stdout |
| FM-R04 | examples/file_management_test.gb:17–23 | Cleanup complete | Write source, copy, read copy, move copy to string path, test copied path, read moved | `true\nphase one\n\ntrue\nfalse\nphase one\n\n` |
| FM-R05 | examples/file_management_test.gb:25–31 | Each file record / exhaustion | Print `type + ": " + path` only when path starts with `examples/file_management_fixture/phase1_` | Sorted matching records only; unrelated files not printed |
| FM-R06 | examples/file_management_test.gb:33–36 | Listing completes | Delete source then moved file; query each | `true\ntrue\nfalse\nfalse\n`; copied remains absent |

## External calls & error propagation
`exists`, `delete`, `write`, `copy`, `read`, `move`, `files`, `starts_with`, `print`. Copy retains source, move renames (with cross-device copy/unlink fallback in the interpreter). No catch; failed operations raise with location and stop the sequence.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| FM-V01 | R01–R06 | Existing fixture with README and none of the three generated files | Tracked golden; only the README remains |
| FM-V02 | R01–R06 | Three stale files, matching extra file and matching directory, unrelated file, matching dangling link | Stale files removed; golden plus matching extra `file` and dangling `unknown` lines in order; matching folder hidden; other entries unchanged |
| FM-V03 | R01–R04 | Absent fixture | No stdout, line 17 write error, no implicit parent creation |
| FM-V04 | R01 | Source path is a nonempty directory | No stdout, line 8:5 nonrecursive delete refusal, directory intact |

## Open questions, dead code & risks
No dead code. No absolute paths or modified timestamps in the oracle.
