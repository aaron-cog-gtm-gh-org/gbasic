# gosub_test — deep spec

## 1. Identity & Role
- Source: `examples/gosub_test.gb` (15 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — `gosub` / bare `return` inside a function.
- Callers: none. Callees: `print`. Java target: `org.gbasic.migration.examples.GosubTest`. Oracle: `examples/gosub_test.out`.

## 2. Entry Contract
Top-level script; no arguments/stdin/env. Exit 0; stderr empty.

## 3. Files, Keys & Record Layouts
None.

## 4. Precision, Date & Quirk Notes
- `gosub L` jumps to label `L:` in the same function; a bare `return` comes back to the statement after the `gosub` (:2-3).
- `return true` at :4 ends `process` before the labelled subroutines, so they run only via `gosub`.
- `print true` displays `true`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| GOSUB-R01 | :2, :6-8 | `gosub setup` | prints, bare return to :3 | `setup` |
| GOSUB-R02 | :3, :10-12 | `gosub finish` | prints, bare return to :4 | `finish` |
| GOSUB-R03 | :4, :15 | function returns true | top level prints it | `true` |

## 6. External Calls & Error Propagation
None; no error reachable.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R03 | script | bytes of `examples/gosub_test.out` |
| V01 | R01-R03 | `process()` | stdout `setup\nfinish\n`, returns true |

## 8. Open Questions, Dead Code & Risks
None.
