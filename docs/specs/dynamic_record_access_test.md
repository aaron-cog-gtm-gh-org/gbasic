# dynamic_record_access_test

## 1. Identity & role

Source: `examples/dynamic_record_access_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.DynamicRecordAccessTest`.
Standalone CLI regression example; no gBASIC callers. Top-level, no arguments or local callees. Exercises computed record keys and nested lvalues.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/dynamic_record_access_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. String keys are case-sensitive. A missing bracket key reads as `unknown`, which is distinct from a stored value and from `nothing` (docs/ai/UNLEARN.md, “The newer features”). Dot access here is always to an existing field.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/dynamic_record_access_test.bas:1–10` | direction = "north" | Seed Hall with north 2 and south 0; read then replace north via bracket | 2, 3 |
| R02 | `examples/dynamic_record_access_test.bas:11–13` | secret absent | Read bracket miss; insert secret = 5 | unknown, 5 |
| R03 | `examples/dynamic_record_access_test.bas:15–20` | i = 0, direction = "east" | Read Hall east 1 in areas; replace with 4; leave Cellar east 0 | 1, 4 |
| R04 | `examples/dynamic_record_access_test.bas:22–27` | i = 0, direction still "east" | Seed world with two rooms and only north keys; insert Hall east = 3 | 3 |

## 6. Calls & error propagation

No calls except print. There are no traps; missing bracket access is intentionally nonfatal.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–04 | Source literals and indices | Exact same-stem transcript |
| V02 | 02–04 | Same operation with key "North" alongside "north"; modify slot 1 | Miss then insertion; original key and slot 0 unchanged |

## 8. Open questions, dead code & risks

No unresolved source decisions or dead executable lines.
