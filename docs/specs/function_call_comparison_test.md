# function_call_comparison_test

## 1. Identity & Role

- Source: [`examples/function_call_comparison_test.bas`](../../examples/function_call_comparison_test.bas); stdout oracle: [`examples/function_call_comparison_test.out`](../../examples/function_call_comparison_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.FunctionCallComparisonTest`.
- The CLI exercises builtin and file-local calls in comparison expressions, plus one builtin and one source-defined compare modifier. No external callers or libraries are declared.

## 2. Entry Contract

Top-level statements run without an explicit `program` block. No CLI arguments, stdin, files, or external state are read. File-local `foo(x)` returns its argument without changing it. File-local `rounded(n) for compare` accepts the number of places and implicitly receives `left`, `operator`, and `right`; it returns their comparison after rounding. There are no library exports. The normal run exits successfully with the seven stdout golden lines and no expected stderr.

## 3. Data, Records & Function Layouts

`words` starts as `[]` and is reassigned to `["lamp"]`; `scores` is `[80, 90, 70]`. `x` receives exact integer `1` from `foo`. `name` is `"Joe"`. `amount` and `expected` are exact decimal literals `1.234` and `1.23`. No records or collections beyond these arrays are constructed.

## 4. Precision, Semantics & Quirk Notes

Array indices are zero-based: `find(words, "lamp")` returns exact `0`, which is not `nothing`; `find(words, "key")` returns `nothing`. `mean` uses binary arithmetic, but the values here produce exactly `80`; the comparison is inclusive. `caseless` compares folded string values, not variable names; the example uses only ASCII, while the builtin's documented semantics are full Unicode case folding. The custom modifier rounds both operands and delegates with the original operator. Exact decimal `round` rounds ties away from zero.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| CC-R01 | `examples/function_call_comparison_test.bas:1-4` | Start with empty `words` | Compute `len(words) = 0` | If true, print `empty`; otherwise no line |
| CC-R02 | `examples/function_call_comparison_test.bas:6-9` | Replace `words` with `["lamp"]`; search for `"lamp"` | Index `0` is not `nothing` | If missing, print `missing`; the supplied hit skips the line |
| CC-R03 | `examples/function_call_comparison_test.bas:10-12` | Search same array for `"key"` | A miss equals `nothing` | If missing, print `key missing`; otherwise no line |
| CC-R04 | `examples/function_call_comparison_test.bas:14-17` | Initialize scores and compare mean | `(80 + 90 + 70) / 3 = 80`; test `>= 80` | On true, print `good`; otherwise no line |
| CC-R05 | `examples/function_call_comparison_test.bas:19-21` | Call `foo(x)` | Return `x` unchanged | Return only |
| CC-R06 | `examples/function_call_comparison_test.bas:23-25` | Compare `foo(1)` with `1` | Exact numeric equality is true | On true, print `user function comparison ok`; otherwise no line |
| CC-R07 | `examples/function_call_comparison_test.bas:27-28` | Assign and then print a call result | Assign exact `1` to `x` | `1` |
| CC-R08 | `examples/function_call_comparison_test.bas:30-33` | Compare `"Joe"` and `"joe"` under `caseless` | Fold both operands before equality | On true, print `modifier ok`; otherwise no line |
| CC-R09 | `examples/function_call_comparison_test.bas:35-37` | Comparison selects `rounded(n)` | Call `round(left, n)` and `round(right, n)`, then `compare` using `operator` | Return the comparison result |
| CC-R10 | `examples/function_call_comparison_test.bas:39-43` | Compare `1.234` and `1.23` with `n = 2` | Both values round to `1.23`; equality is true | On true, print `parameterized modifier ok`; otherwise no line |

## 6. External Calls & Error Propagation

Builtins: `len` (line 2), `find` (7, 10), `mean` (15), `round` and `compare` (36), and `print` in the active output sites. `caseless` is applied as a compare modifier, not as a function call. No traps: an empty array passed to `mean` or a nonnumber passed to `round` raises 1003 (`invalid function call`); the fixed run does neither. `compare` receives a valid operator string from the modifier context, and neither modifier changes its operands.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| CC-V01 | CC-R01–R10 | Original run | Exactly `empty\nkey missing\ngood\nuser function comparison ok\n1\nmodifier ok\nparameterized modifier ok\n` |
| CC-V02 | CC-R01–R03 | At the predicates, substitute nonempty `words` for the length check, `[]` for the lamp search and `["key"]` for the key search | Length test false; lamp misses and prints `missing`; key hits at zero and its missing message is skipped |
| CC-V03 | CC-R04 | Separately use `[79]`, `[81]`, and `[]` | Skip `good`; print `good`; raise 1003 without printing `good`, respectively |
| CC-V04 | CC-R05–R07 | Call `foo(2)` and compare with `1`; separately call and store `foo(1)` | First guard false; second test stores and prints `1` |
| CC-V05 | CC-R08 | Compare `"Joe"` against `"JANE"` under `caseless` | False, so no modifier line |
| CC-V06 | CC-R09, CC-R10 | At two places compare `1.224 = 1.23` and `1.235 > 1.234`; then test `-1.235 = -1.24` | False (skip the line); true (`1.24 > 1.23`); true (negative tie away from zero) |
| CC-V07 | CC-R09 | Nonnumber operand at a rounded comparison | `round` raises 1003; comparison does not supply a boolean result |

## 8. Open Questions, Dead Code & Risks

The body at line 8 is not reached for the fixed `"lamp"` hit, but is reachable for a miss (CC-V02). All other unexecuted predicate outcomes are alternate-input cases, not production branches seen in the golden. Do not use truthiness for a search result or assume all comparisons use plain equality.
