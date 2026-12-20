# watcher_cycle_error_test

## Identity & role
Wave 0 standalone regression example: [`examples/watcher_cycle_error_test.bas`](../../examples/watcher_cycle_error_test.bas). Located watcher cycle error and recovery on the next statement.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watcher_cycle_error_test.out). The deliberate error is recovered inside the script.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. The pending marker is cleared before each callback, so a changing self-write requeues it rather than recursing on the Java stack. The limit permits 10000 callbacks per drain; the attempted 10001st is refused and pending work is discarded. The reported line is the outer triggering assignment.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watcher_cycle_error_test.bas:1–9` | Set next-statement error recovery; start `x=0,hits=0`; register body incrementing `hits`; `hits > 1` is false at registration so `x` stays 0. | No output or error, `hits=1`. |
| R02 | `examples/watcher_cycle_error_test.bas:7–11` | Set `x=1`; `hits > 1` now always holds, each body changes `x` and requeues itself; exceed the cap. | Code `1005`, source `watcher`, line 11; `hits=x=10001` after already committed writes. |
| R03 | `examples/watcher_cycle_error_test.bas:13–19` | If an error exists (true in fixture), print message, code, source, and positive-line test; clear it. The false branch prints nothing. | `watcher cycle exceeded 10000 executions in one drain cycle`, `1005`, `watcher`, `true`. |
| R04 | `examples/watcher_cycle_error_test.bas:21–31` | Restore stop-on-error; initialize `y=y_hits=0`; register independent watcher, then mutate `y=1`. No old pending work interferes. | `2` |

## External calls & error propagation
No external calls. `on error goto next` at line 1 applies to the failing assignment at line 11; error access and clearing are local (lines 13–19); `on error stop` restores normal propagation (line 21).

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03, R04 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R01–R04 | Drive the fixture self-loop; assert exact limit, origin, committed writes and subsequent independent notification. |

## Open questions, dead code & risks
The no-error branch at line 13 is not taken by the supplied cyclic fixture.
