# watcher_mutator_notification_test

## Identity & role
Wave 0 standalone regression example: [`examples/watcher_mutator_notification_test.bas`](../../examples/watcher_mutator_notification_test.bas). Array-mutator results, snapshot semantics and path notifications.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watcher_mutator_notification_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Array indices are zero-based. Mutators update their target first; their returned arrays are snapshots independent of later writes. `take_first` and `take_last` return removed scalar values. A structurally unchanged mutation sends no notification.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watcher_mutator_notification_test.bas:1–8` | Create `state.items=[b,c]`, register callback appending its comma-joined value to events, then discard registration event. | Initially logs `b,c`, then clears log. |
| R02 | `examples/watcher_mutator_notification_test.bas:10–13` | Append d, prepend a, insert x at index 2, then remove at index 2; each changes the list and returns its new snapshot. | Events and returns in order: `b,c,d`; `a,b,c,d`; `a,b,x,c,d`; `a,b,c,d`. |
| R03 | `examples/watcher_mutator_notification_test.bas:14–15` | Take first element a, then last element d. | Events `b,c,d`, `b,c`; scalar returns `a`, `d`. |
| R04 | `examples/watcher_mutator_notification_test.bas:16–20` | Reverse, sort, append duplicate b, unique preserving first occurrences, remove the first match for b. | Events `c,b`; `b,c`; `b,c,b`; `b,c`; `c`. Stored reverse/sort/unique/remove returns `c,b`; `b,c`; `b,c`; `c`. |
| R05 | `examples/watcher_mutator_notification_test.bas:22–33` | Print pipe-joined events, then count and saved returns in original call order omitting unsaved append. | 11 events; outputs from R02–R04 remain intact despite later calls. |
| R06 | `examples/watcher_mutator_notification_test.bas:35–40` | Reverse/sort/unique singleton `[c]` and remove absent value `missing`. | No added events; prints `true`. |
| R07 | `examples/watcher_mutator_notification_test.bas:42–49` | Initialize separate root list `[m]`; registration increments `root_hits`, reset to zero; insert n at index 1. | `1` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04, R05, R06, R07 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R02–R07 | Check changed and unchanged mutators against callback snapshots and their exact return values. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
