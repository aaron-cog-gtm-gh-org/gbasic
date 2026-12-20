# for_each_test — deep spec

## 1. Identity & Role
- Source: `examples/for_each_test.bas` (37 lines), wave 0, batch `wave-0-04-control-flow`.
- Domain: language example — `for each`, the older `for x in`, record `keys`/`values`, `break`/`continue`.
- Callers: none. Callees: `print`, `keys`, `values`, `string`. Java target: `org.gbasic.migration.examples.ForEachTest`. Oracle: `examples/for_each_test.out` (19 lines).

## 2. Entry Contract
Top-level script; no arguments/stdin/env. Exit 0; stderr empty.

## 3. Files, Keys & Record Layouts
- Record `player = {name:"Ada", score:10}` (:14): ordered fields `name` (string) then `score` (integer). Java: `LinkedHashMap` preserving that order.

## 4. Precision, Date & Quirk Notes
- `for each x in arr` and `for x in arr` (:9) iterate the same way, in index order (zero-based arrays).
- `keys(r)` / `values(r)` return arrays in field (declaration) order (:16, :21).
- `string(10)` → `10`; `string("Ada")` → `Ada` (Java: `GbPrint.format`).
- Loops end with `end for` here; `for each` copies are values (arrays are not mutated).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| FOREACH-R01 | :1-6 | items = ["lamp","key","coin"] | one pass per element | header, `lamp`, `key`, `coin` |
| FOREACH-R02 | :8-11 | same items, `for item in` | identical iteration | header, `lamp`, `key`, `coin` |
| FOREACH-R03 | :13-23 | player record | keys in order; `key + ": " + string(player[key])`; values in order | `name: Ada`, `score: 10`; `Value: Ada`, `Value: 10` |
| FOREACH-R04 | :25-37 | numbers = [1..5] | num = 3 → `continue`; num = 5 → `break` | `Number: 1`, `Number: 2`, `Number: 4`, then `Done` |

## 6. External Calls & Error Propagation
Builtins only; no error reachable (all keys exist).

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected |
|---|---|---|---|
| V00 golden | R01-R04 | script | bytes of `examples/for_each_test.out` |
| V03 | R04 | [1,2,3,4,5]; [4,3,6]; [5,1] | `Number: 1/2/4`; `Number: 4/6`; nothing (break first) |

## 8. Open Questions, Dead Code & Risks
None.
