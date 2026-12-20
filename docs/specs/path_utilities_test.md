# path_utilities_test

## 1. Identity & Role

`examples/path_utilities_test.gb`, wave 0 / files-paths. Exercises purely lexical path utilities with raw strings and typed references. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. Prints 15 lines, no disk access. Oracle: `examples/path_utilities_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

Uses textual directory /home/matt/ and file /home/matt/archive.tar.gz; neither must exist. No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

Right-hand leading slash does not replace a nonempty left operand. No leading-dot-only extension. Bare dirname is a dot.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| PU-R01 | `examples/path_utilities_test.gb:1-7` | Plain, typed, root and empty left operands | Print /home/matt/test.txt twice, /test.txt and test.txt. |
| PU-R02 | `examples/path_utilities_test.gb:9-12` | Plain and file reference | Print test.txt, archive.tar.gz and /home/matt twice. |
| PU-R03 | `examples/path_utilities_test.gb:14-17` | Ordinary, multiple-dot, absent and dotfile extension | Print txt, gz, [], []. |
| PU-R04 | `examples/path_utilities_test.gb:22-23` | Trailing separator and bare filename | Print archive and a dot. |
| PU-R05 | `examples/path_utilities_test.gb:27` | Absolute-looking right operand | Print a/b (never replaces left). |

## 6. External Calls & Error Propagation

Uses `join_path/file_name/directory_name/extension`; no handler. Malformed arguments such as an embedded NUL raise rather than truncate (`src/eval.c:13828-13995`).

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| PU-V01 | PU-R01–05 | Hardwired paths | Exactly the golden bytes, no files. |
| PU-V02 | PU-R01–05 | Root, empty operands, trailing dot, embedded NUL | Retain root appropriately; no extension after trailing dot; reject embedded NUL. |

## 8. Open Questions, Dead Code & Risks

Comments at 19–21 and 25–26 document quirks; no dead executable code.
