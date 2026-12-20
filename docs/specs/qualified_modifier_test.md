# qualified_modifier_test — library-qualified comparison modifiers

## Identity & role
Wave 0; [examples/qualified_modifier_test.bas](../../examples/qualified_modifier_test.bas) compares text through two exported modifiers named `caseless` in different inline libraries. Only the CLI invokes the program.

## Entry contract
`demo(args)` ignores the argument array. A comparison modifier receives read-only `left`, `operator`, and `right`; `stricttext` ignores `operator` and always uses equality. The fixture uses string inputs and the equality operator. No mutable globals or explicit exit status. Expected exit is 0.

## Files, keys & record layouts
None. Both libraries are local definitions.

## Precision, dates & quirks
`text.caseless` lowercases both operands and delegates to the requested comparison. Despite its name, `stricttext.caseless` does not case-fold. Neither modifies the original string. No numeric math, dates, or slicing.

## Rules & branches
All line ranges are in `examples/qualified_modifier_test.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| QM-R01 | 1–17 | Enter `demo` | Define/load both namespaces; assign `name = "Joe"` | No direct output |
| QM-R02 | 2–4, 19–21 | Lowercased operands compare equal | `"joe" = "joe"` is true for fixture | Print `text match` |
| QM-R03 | 2–4, 19–21 | Lowercased operands compare unequal | Equality returns false | Skip `text match` (not reached by original inputs) |
| QM-R04 | 8–10, 23–26 | Original strings are unequal | `"Joe" = "joe"` is false for fixture | Skip `strict match` |
| QM-R05 | 8–10, 23–26 | Original strings are equal | Equality returns true | Print `strict match` (not reached by original inputs) |

## Calls & error propagation
Same-file comparison modifiers call `lower` and `compare` at line 3; the two true arms use print. No external calls or traps.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| QM-V01 | QM-R01, QM-R02, QM-R04 | Original CLI fixture: `Joe` vs `joe` | Exact `examples/qualified_modifier_test.out` |
| QM-V02 | QM-R02, QM-R05 | Compare `joe` with `joe` in the body | Both print arms, in source order |
| QM-V03 | QM-R03, QM-R04 | Compare `Jo` with `joe` in the body | Neither print arm |

## Open questions, dead code & risks
The two untaken arms are input-dependent, not dead modifier behavior. No other comparison operator is called by this program.
