# split_find_join_integration_test

## 1. Identity & Role

[examples/split_find_join_integration_test.bas](../../examples/split_find_join_integration_test.bas), wave 0 / `wave-0-20-text-input`.
Exercises the `{split}` assignment modifier followed by array `find` and conditional `join`. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.SplitFindJoinIntegrationTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/split_find_join_integration_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

The modifier uses default whitespace splitting (`src/eval.c:53907-53916`); array `find` returns the first exact zero-based index, or `nothing`, not `-1` (`src/eval.c:45945-45960`). Zero also passes the guard.

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/split_find_join_integration_test.bas:1` | Assign `apple banana orange` through `{split}`. | Array `apple`, `banana`, `orange` in that order. |
| R02 | `examples/split_find_join_integration_test.bas:2-3` | `find(words, "banana")` is not `nothing` (index 1 for the authored array). | Print `apple, banana, orange`. |
| R03 | `examples/split_find_join_integration_test.bas:2-4` | If `find` returns `nothing`, skip the body. | No stdout. Only reachable in an alternate input vector for the extracted operation. |

## 6. External Calls & Error Propagation

No external calls; only `split`, `find`, `join` and `print`. No error handlers.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–02 | Run main. | `apple, banana, orange` plus LF. |
| HitAtZero | 02 | Search a split `banana apple banana` for `banana`. | Prints `banana, apple, banana` plus LF. |
| Miss | 03 | Search a split `apple orange` for `banana`. | No stdout. |

## 8. Open Questions, Dead Code & Risks

The fixed entry point always hits. Alternate vectors exercise the same guard without adding CLI input.
