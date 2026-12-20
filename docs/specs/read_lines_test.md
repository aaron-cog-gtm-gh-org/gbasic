# read_lines_test

## 1. Identity & Role

`examples/read_lines_test.gb`, wave 0 / files-paths. Probes whole-file line splitting without trimming spaces or creating a phantom line. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. Prints labels and bracketed records; deletes four fixture files after reading. Oracle: `examples/read_lines_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

`examples/tmp_read_lines_{normal,empty,blank,final}.txt` are plain UTF-8 with LF delimiters (or an unterminated last line). No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

An empty file has zero lines, an interior blank line is kept, and a final LF is not an extra line. A CR immediately before a split or EOF is stripped by the builtin.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| RL-R01 | `examples/read_lines_test.gb:1-17` | Each file exists / absent | Bind four refs; delete stale file or skip. |
| RL-R02 | `examples/read_lines_test.gb:19-22` | Always | Write hello/world with final LF, empty bytes, hello/blank/two-padded world with final LF, and unterminated final text. |
| RL-R03 | `examples/read_lines_test.gb:24-29` | Normal and empty content | Print normal with [hello], [world]; print empty: 0. |
| RL-R04 | `examples/read_lines_test.gb:31-39` | Interior empty / unterminated final content | Print blank with [hello], [], [  world  ]; print final with [last line without newline]. |
| RL-R05 | `examples/read_lines_test.gb:41-44` | Successful read and output | Delete all four files. |

## 6. External Calls & Error Propagation

Uses `exists/delete/write/read_lines/len/string`; uncaught file failure stops. `read_lines` skips a UTF-8 BOM (warning 2132) and splits on LF (`src/eval.c:13452-13487,14567-14608`).

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| RL-V01 | RL-R01–05 | Fresh parent and four separately seeded stale names | Golden; all four files removed in both cases. |
| RL-V02 | RL-R02–04 | Missing write parent or missing read target | Raise; never treat a missing input as an empty file. |
| RL-V03 | RL-R03–04 | BOM/CRLF, embedded CR and NUL, trailing LF | Skip BOM, strip only terminal CR per line, preserve interior content, no invented final line. |

## 8. Open Questions, Dead Code & Risks

No dead code. The examples do not request legacy encodings or GB-specific warning policy.
