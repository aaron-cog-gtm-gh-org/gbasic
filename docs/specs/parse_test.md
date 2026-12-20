# parse_test

## 1. Identity & role

Wave 0 example for assignment and comparison modifiers with array aggregates. Source: `examples/parse_test.gb:1-19`.
Java target: `org.gbasic.migration.examples.ParseTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/parse_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

The money literal is decimal before assignment; the USD modifier is not a print format. Numeric mean divides in binary64, whereas the odd median and extrema keep exact operands (`docs/reference.md:10211-10230`). The source’s comparisons are ASCII, a subset of the builtin `caseless` Unicode folding (`docs/reference.md:1403-1410`). No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| PARSE_TEST-R01 | `examples/parse_test.gb:1-6` | Assign name and construct a USD Money value from exact `19.95`; compare `Joe Barnes` and `joe barnes` under builtin `caseless`. | Match prints `19.95` (USD minor digits); a mismatch prints no balance. |
| PARSE_TEST-R02 | `examples/parse_test.gb:8-11` | Use `[88,91,91,74,100]`. Count elements; fold exact addition for sum; accumulate and divide in binary64 for mean. | Print `5`, `444`, `88.8`. |
| PARSE_TEST-R03 | `examples/parse_test.gb:12` | Order the scores numerically and return the original middle value on an odd count. | Print exact `91`. On even counts, divide the sum of the central pair by two. |
| PARSE_TEST-R04 | `examples/parse_test.gb:13-17` | Count occurrences by numeric value; mode returns the sorted list of most-frequent values if any repeat, and `first` takes its first element. | Print `[91]`, then `91`; tied modes stay a list, and no repeat returns `unknown`. |
| PARSE_TEST-R05 | `examples/parse_test.gb:18-19` | Read the least and greatest values in numeric order, not recomputed values. | Print exact `74` and `100`. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| PARSE_TEST-V01 | PARSE_TEST-R01 | Source name pair, then compare `Joe Barnes`/`joe smith`. | USD `19.95` on the source match; no balance on mismatch. |
| PARSE_TEST-V02 | PARSE_TEST-R02, PARSE_TEST-R03, PARSE_TEST-R05 | Source scores and the even list `[4,1,2,3]` for median. | Source count `5`, sum `444`, mean `88.8`, median `91`, min `74`, max `100`; even median `2.5`. |
| PARSE_TEST-V03 | PARSE_TEST-R04 | Source scores; also `[2,2,1,1]` and `[1,2,3]`. | `[91]` and `91` from the source, `[1,2]` for the tie, `unknown` if all unique. |

## 8. Open questions, dead code & risks

Lines 13–15 are explanatory comments, not executable; do not restore the old scalar mode.
