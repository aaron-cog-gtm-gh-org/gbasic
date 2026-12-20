# ExploratoryParserConditionDisambiguation — `examples/scratch/exploratory_parser_condition_disambiguation.bas`

## 1. Identity
| | |
|---|---|
| Source | 38 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.scratch.ExploratoryParserConditionDisambiguation` |
| Role | Parser probe: a function call inside an `if` condition, a `{modifier}=` comparison, and a function and a compare modifier both named `overlap`, are each parsed as what they are |
| Callers / callees | none / builtins `len`, `starts_with`, `number`, `compare`, `lower`, `print` |
| Golden | none tracked; baseline from `./gbasic`: `java/src/test/resources/baselines/scratch/exploratory_parser_condition_disambiguation.out` |

## 2. Interface
Top-level script (no `program main`), no arguments, globals `name = "Bob"` (:1), `age_text = "18"` (:2). Exit 0.

## 3. Files
None.

## 4. Behaviour
| Line | Condition | Value | Prints |
|---|---|---|---|
| :4-6 | `len(name) > 0` | 3 > 0 | `len call` |
| :8-10 | `starts_with(name, "B")` | true | `starts_with call` |
| :12-14 | `number(age_text) >= 18` | exact 18 ≥ 18 | `number call` |
| :16-18 | `modifier lowered for compare` → `compare(lower(left), operator, lower(right))` | declaration | — |
| :20-22 | `name{lowered}= "bob"` | `compare("bob", "=", "bob")` | `lowered modifier` |
| :24-26 | `function overlap(value)` returns its argument | declaration | — |
| :28-30 | `modifier overlap for compare` → `compare(left, operator, right)` | declaration | — |
| :32-34 | `overlap(name) = "Bob"` — the FUNCTION | `"Bob" = "Bob"` | `overlap function` |
| :36-38 | `name{overlap}= "Bob"` — the MODIFIER | plain compare | `overlap modifier` |

The point under test: a function and a modifier may share a name; `name(...)` is a call and `x{name}=` is a modifier application.

## 5. gBASIC semantics
- A compare modifier receives `left`, `operator` (the operator text, here `=`) and `right`, and returns the comparison's truth.
- String `=` is case-sensitive; `lower` folds case.
- `number("18")` is an exact integer; `>=` compares numerically.
- Java models a compare modifier as `CompareModifier.compare(left, operator, right)`; `compare` implements `= != < <= > >=` (strings by codepoint, numbers via `GbNumber.compare`, NaN unordered).

## 6. External calls and errors
None raised on this input. `compare` with an operator other than the six raises (Java `GbError`); booleans order only under `=`/`!=`.

## 7. Test vectors
| ID | Case | Expect |
|---|---|---|
| EPCD-V01 | the program | 6 lines, baseline file |
| EPCD-R04 | `lowered`: `"BOB" = "bob"` true; `overlap` modifier `"Bob" = "bob"` false | branch test |
| EPCD-R03 | `compare` with 17/18 under each operator; NaN; string order | branch test |

## 8. Risks
- `lower` uses `Locale.ROOT` Unicode lowering; the interpreter lowered `É` to `é` (observed). Other scripts are unverified.
