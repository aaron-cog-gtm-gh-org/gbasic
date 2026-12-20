# renamed_own_lines_test — program-owned function name

## Identity & role
Wave 0; [examples/renamed_own_lines_test.bas](../../examples/renamed_own_lines_test.bas) shows that a local function can own the name `lines` after the builtin was renamed.

## Entry contract
The CLI runs the top-level statement; no declared CLI arguments or shared globals. `lines(t)` reads a string and returns a new array of strings without mutating `t`. Expected exit is 0.

## Files, keys & record layouts
No file reading despite the name; no channels or records.

## Precision, dates & quirks
The delimiter is literal LF, not Java's general definition of a line break. The explicit-separator split preserves empty segments, including the final segment and the sole segment of empty input (`src/eval.c:18661–18734`). No numeric computation or dates.

## Rules & branches
| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| RL-R01 | `examples/renamed_own_lines_test.bas:2–5` | Invoke the program-owned `lines("a\nb")` | `split` consumes the LF delimiter and returns `["a","b"]` | Print the resulting array followed by LF |
| RL-R02 | `examples/renamed_own_lines_test.bas:2–4`; `src/eval.c:18713–18728` | Split another string with leading, adjacent, or trailing LF, or with no LF | Keep all segments; do not strip CR | New ordered array including empty segments where applicable |

## Calls & error propagation
Calls the local `lines` and builtin `split` and print. No traps or external calls. A non-string is not exercised; the builtin rejects it at `src/eval.c:18662–18666`.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| RL-V01 | RL-R01 | CLI with no args | Exact `examples/renamed_own_lines_test.out` |
| RL-V02 | RL-R02 | `"\na\r\n\n"`, and `""` | `["","a\r","",""]` and `[""]` |

## Open questions, dead code & risks
Line 1 is explanatory only. No line-ending normalization in the source.
