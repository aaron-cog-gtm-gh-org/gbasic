# use_test — legacy library import

## Identity & role
Wave 0; [examples/use_test.bas](../../examples/use_test.bas) demonstrates legacy `use` for a qualified function and unqualified exported assignment modifier. Only the CLI invokes `demo`.

## Entry contract
`demo(args)` ignores the argument array. `math.add(a,b)` reads numeric operands; `shout` reads the assignment RHS (`value`) and returns text; the caller assigns its return to local `msg`. No globals or explicit exit status. Expected exit is 0.

## Files, keys & record layouts
None; `math` and `text` are defined inside the source.

## Precision, dates & quirks
The sum uses exact integers in the fixture. `use` makes the inline math namespace and exported, unqualified `shout` available; the modifier transforms the value before storage. No rounding, dates, or slicing.

## Rules & branches
All line ranges are in `examples/use_test.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| US-R01 | 1–16 | Enter `demo` | Import both inline libraries via `use` | No direct output |
| US-R02 | 2–4, 17 | Call `math.add(2,3)` | Add operands | Print `5` |
| US-R03 | 8–10, 19–21 | Assign `"hello"` through `shout` | Uppercase the incoming string, then store it as `msg` | Print `HELLO` |

## Calls & error propagation
Calls the local library function, the modifier (which calls builtin `upper` at line 9), and print. No external calls or traps.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| US-V01 | US-R01–R03 | Original CLI fixture | Exact `examples/use_test.out` |
| US-V02 | US-R02–R03 | Add -2 and 0; apply `shout` to `"aBc 1!"` | Sum -2; `"ABC 1!"` |

## Open questions, dead code & risks
None; the source does not test imports against an external filesystem or a name collision.
