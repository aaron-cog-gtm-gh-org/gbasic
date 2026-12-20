# watch_symmetric_path_test

## Identity & role
Wave 0 standalone regression example: [`examples/watch_symmetric_path_test.bas`](../../examples/watch_symmetric_path_test.bas). Symmetric watcher path matching and unchanged-write filtering.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watch_symmetric_path_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Hit order is registration order, and state is updated before callbacks. Records compare deeply; `join` on an empty hit array prints a blank line. Counters accumulate after the one initial reset.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watch_symmetric_path_test.bas:1–43` | Initialize `state={value:{inner:"A"},other:"O"}`, a separate `namespace={value:"N"}`, hit log, and counters. Register five callbacks (`state`, `value`, `inner`, `other`, `namespace`); each increments its counter and appends its label once. Clear all registration effects. | No stdout; log empty, counters zero. |
| R02 | `examples/watch_symmetric_path_test.bas:45–51` | Change only `state.value.inner` to B; both ancestors match and unrelated paths do not. | `state,value,inner`; counters `(1,1,1,0,0)`. |
| R03 | `examples/watch_symmetric_path_test.bas:53–60` | Clear log, replace `state.value` with `{inner:"C"}`; descendant `inner` matches as well. | `state,value,inner`; `(2,2,2,0,0)`. |
| R04 | `examples/watch_symmetric_path_test.bas:62–69` | Clear log, assign `state.other="P"`; the value subtree does not match. | `state,other`; `(3,2,2,1,0)`. |
| R05 | `examples/watch_symmetric_path_test.bas:71–81` | Clear log, replace `state` with `{value:{inner:"D"},other:"Q"}`; every state descendant matches but namespace still does not. | `state,value,inner,other`; `(4,3,3,2,0)`. |
| R06 | `examples/watch_symmetric_path_test.bas:83–93` | Clear log, repeat the same root record assignment; deep equality suppresses all calls. | Blank line; `(4,3,3,2,0)`. |
| R07 | `examples/watch_symmetric_path_test.bas:95–102` | Set `state.items=["x"]`; register items callback, reset its hit counter, append `"y"`; a changed in-place mutator notifies the same dot path. | `1` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04, R05, R06, R07 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R02–R07 | Drive leaf, ancestor, sibling, root and equal-root writes; check exact hit sequence and comparable-prefix boundary. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
