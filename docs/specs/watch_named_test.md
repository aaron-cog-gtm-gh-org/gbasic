# watch_named_test

## Identity & role
Wave 0 standalone regression example: [`examples/watch_named_test.bas`](../../examples/watch_named_test.bas). Named watcher registration, handles, replacement and suppression.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watch_named_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Printed arrays are zero-based and strings inside an array display quoted. Watcher handles compare by registration identity even after removal; they do not compare equal to numbers. Registration runs the new body once.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watch_named_test.bas:14–24` | Initialize `a=10,b=0`; register `doubler` on `a`, setting `b=a*2` immediately and after `a=15`. | `20`, `30` |
| R02 | `examples/watch_named_test.bas:26–35` | Read name, target list and handle display; store the same handle as record field `w`; inspect the sole active handle at index 0. | `doubler`, `["a"]`, `<watcher doubler>`, `doubler`, `1`, `doubler` |
| R03 | `examples/watch_named_test.bas:38–43` | Copy the handle to `old`; disable `doubler`, then set `a=50`; disable the dead alias again (no-op). | `b` remains `30` at both prints. |
| R04 | `examples/watch_named_test.bas:46–60` | Register `counter` on `x=1` with `hits += 1`; set `x=2`. Redeclare the same name with `hits += 100`, replacing the old body; set `x=3`. | `2`, `202`, `1` live handle. |
| R05 | `examples/watch_named_test.bas:63–76` | Register anonymous watcher immediately setting `c=x`; set `x=7` (both watchers run). Set `x=9` inside suppression; no body runs and no work is deferred. | `7`, `302`, `302`, `7` |
| R06 | `examples/watch_named_test.bas:80–84` | Alias `counter` as `w2`; compare with alias, dead handle and number; test dead-handle inequality. | `true`, `false`, `true`, `false` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04, R05, R06 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R03–R06 | Inspect handle identity, idempotent removal, replacement and suppressed totals. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
