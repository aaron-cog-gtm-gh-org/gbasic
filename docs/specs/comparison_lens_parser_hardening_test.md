# comparison_lens_parser_hardening_test

## Identity & role
Wave 0, `examples/comparison_lens_parser_hardening_test.bas`. Tests calls in
conditions, builtin brace lenses, the legacy compare modifier, and assignment
modifiers. Called by `tests/run_examples.sh:175`; no library dependencies.

## Entry contract
Top-level statements; no args, input, globals or mutable entry parameters.
Falls through normally, emitting conditional text lines.

## Files, keys & record layouts
None. The same-stem golden covers stdout only.

## Precision, date & quirk notes
The digit string converts to exact integer 18 in *both* conversion paths.
Array/string length conventions are not PRO/5 semantics; the name has three
Unicode code points. Comparison lens and custom modifier both normalize the
two ASCII text operands, not the enclosing comparison outcome.

## Exhaustive business rules & branches
| Rule | Lines (in source above) | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| PH-R01 | 1–3 | Declaration | Register `lowered` as a compare modifier: lower both operands, pass operator to compare | No output |
| PH-R02 | 5–7 | Top level | Set `name=Bob`, `age_text=18` (text), assign converted `age` | No output |
| PH-R03 | 9–11 | `number(age_text) >= 18` | Convert before comparison | `number call` if true |
| PH-R04 | 13–15 | `len(name) > 0` | Count name code points | `len call` if true |
| PH-R05 | 17–19 | Builtin caseless equality to `bob` | Case-insensitive comparison | `brace lens` if true |
| PH-R06 | 21–23 | Legacy no-space modifier equality to `bob` | Compare lowered values via PH-R01 | `old comparison modifier` if true |
| PH-R07 | 25–27 | Converted `age >= 18` | Compare assigned number | `assignment modifier` if true |

## External calls & error propagation
`number`, `len`, `lower`, `compare`, `print`, assignment number conversion
and builtin caseless lens. No traps or library imports.

## Test-vector seeds
| Vector | Rules | Input | Expected |
|---|---|---|---|
| PH-V01 | PH-R01–07 | Fixed source inputs | All five lines in source order (tracked golden) |
| PH-V02 | PH-R03–07 | Internal branch seed: name empty, age text `17` | All five conditions false; empty stdout |

## Open questions, dead code & risks
Java translates the decisions, not the BASIC parser; false edges are reachable
via injected component inputs, not CLI inputs. No dead executable statements.
