# watcher_cascade_dedup_test

## Identity & role
Wave 0 standalone regression example: [`examples/watcher_cascade_dedup_test.bas`](../../examples/watcher_cascade_dedup_test.bas). FIFO watcher cascades and deduplication while a watcher is pending.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watcher_cascade_dedup_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Only a pending entry is deduplicated. Work triggered by a callback goes behind already scheduled entries; an empty queue ends the synchronous drain. Separate top-level writes start separate drains.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watcher_cascade_dedup_test.bas:1–14` | Initialize `a=b=b_runs=0`; register A (prints A, increments B twice) and then B (increments `b_runs`, prints B). B was not registered on A's initial run. | `A:0`, `B:2`; `b_runs=1`. |
| R02 | `examples/watcher_cascade_dedup_test.bas:16–18` | Print header, set `a=1`; A increments B twice before pending B runs once reading the final value. | `cascade`, `A:1`, `B:4`, `b_runs:2` |
| R03 | `examples/watcher_cascade_dedup_test.bas:20–23` | Print header, set `b=5` and `b=6` as separate writes. | `top`, `B:5`, `B:6`, `b_runs:4` |
| R04 | `examples/watcher_cascade_dedup_test.bas:25–39` | Initialize `x=y=0`; register X1 (prints X and writes `y=x`, equal at registration), X2 and Y (each prints their value). | `X1:0`, `X2:0`, `Y:0` |
| R05 | `examples/watcher_cascade_dedup_test.bas:41–42` | Print header and set `x=1`; X1 queues Y by changing `y`; pending X2 runs before Y. | `order`, `X1:1`, `X2:1`, `Y:1` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04, R05 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R02–R05 | Queue a dependent twice from the first sibling; confirm it runs once after the second sibling, then on each later top-level write. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
