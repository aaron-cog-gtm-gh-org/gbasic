# nested_lvalue_test

## 1. Identity & role

Source: `examples/nested_lvalue_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.NestedLvalueTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local callees. Exercises lvalue assignment through arrays, records, dynamic fields and a lens.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/nested_lvalue_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. Indexes start at 0. Dot and bracket paths write the same named field. `trimmed` acts before storing (src/eval.c:18605–18627,53877–53885); it removes surrounding byte whitespace and preserves internal spacing.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/nested_lvalue_test.bas:1–3` | Index 0 | Overwrite torch with lamp | lamp |
| R02 | `examples/nested_lvalue_test.bas:5–8` | i = 0 | Overwrite items[i].location from cellar to inventory | inventory |
| R03 | `examples/nested_lvalue_test.bas:10–17` | index = 0; tested value true after write | Set Hall visited and print only if true | visited |
| R04 | `examples/nested_lvalue_test.bas:19–24` | slot = 0 | Overwrite nested player inventory name via dot | brass key |
| R05 | `examples/nested_lvalue_test.bas:26–28` | field = "name" | Overwrite same name via bracket | silver key |
| R06 | `examples/nested_lvalue_test.bas:30–31` | trimmed on padded text | Strip the two leading and trailing spaces, then store | gold key |

## 6. Calls & error propagation

Only print and the builtin assignment modifier. No handlers; false branch does not print and is unreachable after the source's true assignment.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–06 | Source seed and mutations | Exact same-stem transcript |
| V02 | 03,06 | Visit output for true and false; lens on padded text with embedded spaces/tab | Only true prints; edge whitespace removed, internal whitespace preserved |

## 8. Open questions, dead code & risks

No unresolved source decisions or dead executable lines.
