# nested_array_mutation_test

## 1. Identity & role

Source: `examples/nested_array_mutation_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.NestedArrayMutationTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local functions. Demonstrates two in-place array mutations notifying a watched record field.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/nested_array_mutation_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. The watch body runs once at registration and after every authored mutation (docs/ai/UNLEARN.md:452–456); incrementing changes does not mutate watched items. Indices are zero-based.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/nested_array_mutation_test.bas:1–8` | Register after state creation | Start items=["first"], changes=0; run watcher | changes=1; no output |
| R02 | `examples/nested_array_mutation_test.bas:10–12` | Append second through state.items lvalue | Items become ["first","second"]; watcher increments | 2, second; changes=2 |
| R03 | `examples/nested_array_mutation_test.bas:14–17` | take_first on same nonempty lvalue | Remove and return first; watcher increments | first, 1, 3 |

## 6. Calls & error propagation

Calls `append`, `take_first`, `count` and `print`; no traps. Empty removal and invalid targets are outside the source path.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–03 | Source state and operations | Exact same-stem transcript |
| V02 | 01–03 | Inspect same state after registration, append, and removal | Counters 1, 2, 3; remaining item second |

## 8. Open questions, dead code & risks

No unresolved source decisions or dead executable lines.
