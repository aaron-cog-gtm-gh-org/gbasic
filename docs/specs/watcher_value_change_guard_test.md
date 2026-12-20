# watcher_value_change_guard_test

## Identity & role
Wave 0 standalone regression example: [`examples/watcher_value_change_guard_test.bas`](../../examples/watcher_value_change_guard_test.bas). Unchanged scalar and structural assignments do not notify.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watcher_value_change_guard_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Array element order matters; record field insertion order does not determine equality. Nested comparisons are recursive and do not coerce booleans to numbers. The array indices are zero-based. Every final hit count includes one registration plus one real change.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watcher_value_change_guard_test.bas:1–9` | Register on number 5; assign 5, 6, 6. Repeats suppressed; 5→6 notifies. | `2` |
| R02 | `examples/watcher_value_change_guard_test.bas:11–19` | Register on text Ada; assign Ada, Grace, Grace. Repeats suppressed; Ada→Grace notifies. | `2` |
| R03 | `examples/watcher_value_change_guard_test.bas:21–29` | Register on boolean true; assign true, false, false. Repeats suppressed; true→false notifies. | `2` |
| R04 | `examples/watcher_value_change_guard_test.bas:31–39` | Register on `[1,"two",true]`; assign a distinct equal list, then one ending false twice. Only the first element-value change notifies. | `2` |
| R05 | `examples/watcher_value_change_guard_test.bas:41–50` | Register on `{name:"Ada",age:36}`; assign equal record with swapped field order; assign name Ada; set age 37 twice. Only first age write notifies. | `2` |
| R06 | `examples/watcher_value_change_guard_test.bas:52–65` | Register on record with `info={city:"London",active:true}`, `items=[{name:"lamp",scores:[1,2]}]`; reorder info keys, repeat city, reorder `items[0]` fields; set `items[0].scores[1]` to 3 twice. Only actual deep score change notifies. | `2` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04, R05, R06 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R01–R06 | Compare distinct equal nested records/arrays and a genuine leaf change; confirm only the latter notifies. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
