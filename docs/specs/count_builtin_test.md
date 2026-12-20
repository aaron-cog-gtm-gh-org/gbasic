# count_builtin_test

## 1. Identity & role

Source: `examples/count_builtin_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.CountBuiltinTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local callees. Demonstrates the three accepted `count` kinds.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/count_builtin_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. `count` gives an exact integer. String counts are UTF-8 byte counts up to the first NUL, not character counts (src/eval.c:44362-44387). Array indices are zero-based; the record uses named keys.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/count_builtin_test.bas:1`, `examples/count_builtin_test.bas:4` | Text | Count bytes for "hello" and empty text | 5, 0 |
| R02 | `examples/count_builtin_test.bas:2`, `examples/count_builtin_test.bas:5` | Array | Count [1,2,3] and [] | 3, 0 |
| R03 | `examples/count_builtin_test.bas:3`, `examples/count_builtin_test.bas:6` | Record | Count keys of {x:1,y:2} and {} | 2, 0 |

## 6. Calls & error propagation

Calls `count` then `print` on every line. An unsupported value raises 1003; all authored inputs are supported.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–03 | Six literals in source order | 5, 3, 2, 0, 0, 0 on separate lines |
| V02 | 01–03 | Direct probes: "é😀", "ab\0cd", number 1 | 6 bytes, 2 bytes, invalid-type refusal respectively |

## 8. Open questions, dead code & risks

No unresolved source decisions or dead executable lines.
