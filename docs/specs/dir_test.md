# dir_test

## Identity & role
Wave 0, `examples/dir_test.gb` → `org.gbasic.migration.examples.DirTest`. Standalone demonstration of directory enumeration, with no program callers or imports.

## Entry contract
Top-level script; no arguments, global inputs or return value. Paths resolve from the process working directory. Normal exit is 0; an uncaught I/O error exits nonzero.

## Files, keys & record layouts
Read-only, one-level listing of `examples`. No channels, keys or record writes. `list` returns records with `name` (basename), `path` (supplied directory + name), `type` (file, folder, other or unknown), `size` (bytes or unknown), `modified` (UTC datetime or unknown), and `relative` (here, basename); only `name` is used.

## Precision, date & quirks
Sort by path in unsigned byte order, not by enumeration or locale (src/eval.c:16480–16487,16754–16767). Includes hidden entries, ignores `.` and `..`, and does not descend. No numeric or date calculation is used.

## Exhaustive business rules & branches
| Rule | Source | Trigger | Operation | Observable |
|---|---|---|---|---|
| DIR-R01 | examples/dir_test.gb:1–3 | Entry | Bind the directory reference and call `list` without a pattern | Ordered immediate entries; missing/unreadable directory raises |
| DIR-R02 | examples/dir_test.gb:5–7 | Each record / exhaustion | Print its name with LF; finish when none remain | One line per record; no output for empty list |

## External calls & error propagation
Only `list` and `print`. Unreadable named directory raises file operation 1004 at line 3; there is no handler or partial output.

## Test-vector seed table
| Vector | Rules | Seed | Expected |
|---|---|---|---|
| DIR-V01 | R01–R02 | `examples/z.txt`, `examples/a-folder/child`, `examples/.hidden`, `examples/😀`, `examples/` | `.hidden\na-folder\nz.txt\n\n😀\n`; no file changes |
| DIR-V02 | R01–R02 | Empty `examples` | Empty stdout, success |
| DIR-V03 | R01 | No `examples` | Empty stdout, located listing error |

## Open questions, dead code & risks
No tracked golden: repository contents vary, so use the source's controlled listing instead. No dead code.
