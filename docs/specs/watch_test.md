# watch_test

## Identity & role
Wave 0 standalone regression example: [`examples/watch_test.gb`](../../examples/watch_test.gb). Multi-target watcher and scoped suppression.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watch_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Registration runs synchronously; suppression skips notifications but does not skip writes or replay them after the block.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watch_test.gb:1–8` | Initialize `a=10,b=20`; register one body on both writing `c=a+b`. | `30` |
| R02 | `examples/watch_test.gb:10–11` | Assign `a=15` and recompute using `b=20`. | `35` |
| R03 | `examples/watch_test.gb:13–17` | Assign `a=100` under suppression; `c` retains the old sum. | `35` |
| R04 | `examples/watch_test.gb:19–20` | Assign `b=5`; callback sees the suppressed write to `a`. | `105` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R02–R04 | Suppress a write; confirm it commits with no callback or replay, then change the other input. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
