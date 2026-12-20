# watch_path_test

## Identity & role
Wave 0 standalone regression example: [`examples/watch_path_test.bas`](../../examples/watch_path_test.bas). Watchers on a root record and two distinct descendant paths.
Invoked directly; no other program calls or loads.

## Entry contract
No arguments, stdin, or caller/global state. Normal completion exits successfully and writes LF-terminated stdout to the tracked [golden](../../examples/watch_path_test.out). No diagnostic is expected.

## Files, keys & layouts
No channels, persistent records, keys, or file side effects. Any records/arrays below are in memory.

## Precision, date & quirk notes
No dates, rounding, or precision modes; fixture arithmetic is exact integer arithmetic. Registration is immediate. A change matches on either direction of the dot-component prefix, not a substring; multiple matching registrations run in declaration order. Parenthesized and bare watch syntax have the same notification behavior.

## Exhaustive rules & branches
| Rule | Source | Trigger and state change | Observable result |
|---|---|---|---|
| R01 | `examples/watch_path_test.bas:1–18` | Create `state.value="Ready"` and `state.nested.text="A"`; register the root, value and nested watchers in order. Each prints its label, with value and nested also printing the current field. | `root`, `value`, `Ready`, `nested`, `A` |
| R02 | `examples/watch_path_test.bas:20` | Assign `state.value="Busy"`; root and value match, nested does not. | `root`, `value`, `Busy` |
| R03 | `examples/watch_path_test.bas:21` | Assign `state.nested.text="B"`; root and nested match, value does not. | `root`, `nested`, `B` |

## External calls & error propagation
No external calls or error trap; the listed operations are source-language constructs or builtins.

## Test-vector seeds
All seeds are phases of the no-input fixture above, starting from the preceding rule's state. Outputs listed in the rule table are separate lines unless part of a joined value.

| Vector | Rules | Seed/check |
|---|---|---|
| V01 | R01, R02, R03 | Run the complete script from empty state; match the tracked stdout bytes. |
| V02 | R02–R03 | Change a parent and then a sibling; assert matching callbacks and order. |

## Open questions, dead code & risks
No unreachable executable statements or unresolved calls in this fixture.
