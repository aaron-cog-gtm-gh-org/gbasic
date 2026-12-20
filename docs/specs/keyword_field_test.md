# keyword_field_test

## 1. Identity & role

Source: `examples/keyword_field_test.bas`; wave 0, arrays/records.
Target: `org.gbasic.migration.examples.KeywordFieldTest`.
Standalone CLI regression example; no gBASIC callers. Explicit `program main(args)` (lines 10–32); ignores argument array. Exercises keyword spellings as record keys.

## 2. Entry contract

No input is read, and no parameters or external globals are mutated. Standard
output is LF-terminated UTF-8; the source golden is `examples/keyword_field_test.out`.
Normal completion has status 0 and no stderr; no explicit exit.

## 3. Files, keys & record layouts

No data files, channels, locks, or serialized records. In-memory field layouts
and their key accesses are listed below.

## 4. Precision, dates & quirks

No date or monetary operations. Fields use exact key strings and are not parsed as control flow after a dot. Concatenation inserts no separators except in explicit literals.

## 5. Exhaustive rules & branches

| Rule | Source | Trigger | Evaluation / mutation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/keyword_field_test.bas:11–12` | Always | Read end/on/to/as/in/error mapped to 1 through 6 | 123456 |
| R02 | `examples/keyword_field_test.bas:14–15` | Always | Read function/program/library/modifier/watch/watchers mapped to 1 through 6 | 123456 |
| R03 | `examples/keyword_field_test.bas:17–18` | Always | Read step/unknown/unwatch/spawn/export/consider mapped to 1 through 6 | 123456 |
| R04 | `examples/keyword_field_test.bas:21–26` | Always | Replace end with 9; read nested on.to.error, then bracket end | assigned 9, nested deep; bracket agrees: 9 |
| R05 | `examples/keyword_field_test.bas:29–32` | 1 = 1 | Print iff equality holds; no else | control flow intact |

## 6. Calls & error propagation

Only `string` conversion and `print`; no traps.

## 7. Test vectors

| Vector | Rule(s), local IDs | Inputs / seed | Expected |
| --- | --- | --- | --- |
| V01 | 01–05 | Source records and true condition | Exact same-stem transcript |
| V02 | 05 | Direct control-flow probe 1 and 2 | No control-flow line |

## 8. Open questions, dead code & risks

Commentary at lines 1–9,20,25,28 is not executable. The false arm is unreachable at the authored call site.
