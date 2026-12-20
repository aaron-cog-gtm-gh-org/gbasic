# helper_functions_test

## 1. Identity & Role

- Source: [`examples/helper_functions_test.bas`](../../examples/helper_functions_test.bas); stdout oracle: [`examples/helper_functions_test.out`](../../examples/helper_functions_test.out).
- Wave 0, batch `wave-0-13-scope-functions`; target: `org.gbasic.migration.examples.HelperFunctionsTest`.
- The CLI runs a demonstration of array and record helpers. Only builtins are called; no library is loaded and no external caller is declared.

## 2. Entry Contract

The file has top-level statements but no explicit `program`, local functions, or exports. There are no CLI arguments, input reads, or file operations. Success prints twenty UTF-8/LF lines (including a blank line) exactly as in the golden, with no expected stderr.

## 3. Data, Records & Function Layouts

- `inventory`: mutable-by-operation array initially `["lamp", "key"]`; `empty`: a separate empty array.
- `items`: array of ordered records, first `{name: "lamp", location: "cellar"}`, then `{name: "key", location: "kitchen"}`. Both fields contain strings; only `name` is used for the successful lookup.
- `words`: `["take", "brass", "key"]`, unchanged by join, first, and rest; `tail`: `["brass", "key"]`. `empty_tail` and `one_tail` are empty arrays.

## 4. Precision, Semantics & Quirk Notes

Array indices and counts are exact zero-based indices and exact nonnegative counts respectively. `remove_value` removes only the first equal element and updates an assignable path in place; a miss preserves that path's contents. `find_by` skips records without the requested field and ignores non-record elements. An empty join result is the string `""`, not `nothing`, so printing it produces just LF. `first` does not remove anything. `rest` returns a fresh array without the first element rather than mutating the source.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| HF-R01 | `examples/helper_functions_test.bas:1-5` | Initialize inventory and empty array | Test lamp hit, coin miss, and empty-array miss | `true`, `false`, `false` |
| HF-R02 | `examples/helper_functions_test.bas:7-9` | Remove existing lamp from assignable `inventory` | Remove first match; array becomes `["key"]` | Print length `1` and element zero `key` |
| HF-R03 | `examples/helper_functions_test.bas:10-12` | Remove absent coin from same path | No match; preserve `["key"]` | Print length `1` and `key` again |
| HF-R04 | `examples/helper_functions_test.bas:14-15` | Create records, then find `name = "key"` | Skip nonmatching first record; return index of second | `1` |
| HF-R05 | `examples/helper_functions_test.bas:16-17` | Search absent field, then present field with no matching value | No matching record in either case | `nothing`, `nothing` |
| HF-R06 | `examples/helper_functions_test.bas:19-22` | Join `words` from starts `0`, `1`, and `5` with separator `" "` | Join full array, join suffix, and return empty string for out-of-range start | `take brass key`, `brass key`, blank line |
| HF-R07 | `examples/helper_functions_test.bas:24-25` | Read the head of `words` and of `empty` | Return first element for nonempty; return `nothing` for empty | `take`, `nothing` |
| HF-R08 | `examples/helper_functions_test.bas:27-30` | Take rest of `words` | Return a new two-element suffix, preserve `words` | `2`, `brass`, `key` |
| HF-R09 | `examples/helper_functions_test.bas:32-35` | Take rest of empty and singleton arrays | Both yield empty arrays | `0`, `0` |

## 6. External Calls & Error Propagation

Builtins: `contains`, `remove_value`, `len`, `find_by`, `join_from`, `first`, `rest`, and `print`. Misses, empty arrays, and valid integer starts outside the array are normal results, not caught errors. There is no error trap. For example, `remove_value`, `first`, and `rest` refuse a non-array input, and `find_by` refuses a non-array first argument or non-string field name (1003, `invalid function call`). `join_from` requires an array and numeric index and applies the runtime's array-index validation before checking bounds; the example passes valid integer indices and a string separator.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs / State | Expected Outputs & Mutations |
|---|---|---|---|
| HF-V01 | HF-R01–R09 | Run the original source | Byte-exact twenty-line golden, notably blank line 13 and `nothing` on lines 9, 10, and 15 |
| HF-V02 | HF-R01–R03 | Start with `["lamp", "lamp", "key"]`; remove `"lamp"`, then missing `"coin"`; also try removing from `[]` | One lamp remains, later miss unchanged; empty stays empty |
| HF-V03 | HF-R04, HF-R05 | Search `"key"` under `name` in `[{}, {name: "key"}, {name: "key"}]`, in a one-record array containing the key, and in `[]` | First matches at `1` and `0`; empty returns `nothing` |
| HF-V04 | HF-R06 | Three words, starts `-1`, `2`, `3`, and `5` | `""`, `"key"`, `""`, `""`; no mutation |
| HF-V05 | HF-R07–R09 | Call `first` and `rest` with `[]`, `["solo"]`, and the original three words | Heads `nothing`, `"solo"`, `"take"`; tails `[]`, `[]`, `["brass", "key"]`; original arrays unchanged |
| HF-V06 | HF-R02, HF-R04, HF-R06–R09 | Use a number where an array is required; separately use a non-string field name in `find_by` and a nonnumber start in `join_from` | Each mismatched call raises 1003; no successful result |

## 8. Open Questions, Dead Code & Risks

Blank lines separate demonstrations; no dead executable code. Replacing the array-update calls with pure functions whose return values are ignored would change lines 8–12. Do not collapse the blank join line into a missing-value result.
