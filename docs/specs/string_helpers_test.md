# string_helpers_test

## 1. Identity & Role

[examples/string_helpers_test.bas](../../examples/string_helpers_test.bas), wave 0 / `wave-0-20-text-input`.
Exercises literal replacement, prefix/suffix checks and repetition. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.StringHelpersTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/string_helpers_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

Replacement matches non-overlapping literal occurrences from left to right (`src/eval.c:43575-43667`), not a regular expression. Prefix/suffix checks are case-sensitive and an empty needle matches (`src/eval.c:43670-43759`). Repetition uses nonnegative integer counts (`src/eval.c:43764-43825`).

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/string_helpers_test.bas:1-2` | Replace each `l` of `hello` with `x`, then each `o` of `hello world` with `0`. | `hexxo`, `hell0 w0rld` |
| R02 | `examples/string_helpers_test.bas:3` | Replace missing `x` in `abc`. | `abc` unchanged. |
| R03 | `examples/string_helpers_test.bas:4-6` | Test `hello` against prefixes `he`, `lo`, and empty. | `true`, `false`, `true` |
| R04 | `examples/string_helpers_test.bas:7-9` | Test `hello` against suffixes `lo`, `he`, and empty. | `true`, `false`, `true` |
| R05 | `examples/string_helpers_test.bas:10-11` | Repeat `ha` three times and `x` once. | `hahaha`, `x` |
| R06 | `examples/string_helpers_test.bas:12` | Repeat `test` zero times. | An empty printed line, not a skipped print. |

## 6. External Calls & Error Propagation

No external calls or handlers; all authored strings are valid and all authored counts are in range.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–06 | Run main. | All twelve lines of the tracked golden, including the terminal blank line. |
| Replace | 01–02 | Replace `aa` with `x` in `aaaaa`, look for absent `x` in `abc`, and try an empty search string. | `xxa`, `abc`, and refusal, respectively. |
| Affixes | 03–04 | Check matching, nonmatching, and empty prefixes and suffixes of `hello`. | `true`, `false`, `true` for each predicate. |
| Repeat | 05–06 | Repeat `ha` three times, `x` once, and `test` zero times. | `hahaha`, `x`, and empty text. |

## 8. Open Questions, Dead Code & Risks

No dead code. Regex replacement and out-of-range native sizes are not exercised.
