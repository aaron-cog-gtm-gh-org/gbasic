# unknown_test

## 1. Identity & role

Wave 0 example for unknown storage, kind predicates and comparison. Source: `examples/unknown_test.bas:1-23`.
Java target: `org.gbasic.migration.examples.UnknownTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/unknown_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

The two absences have distinct kinds even though operator comparisons involving unknown return an unknown answer. `not is_unknown(x)` negates a boolean, not the stored sentinel. No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| UNKNOWN_TEST-R01 | `examples/unknown_test.bas:1-9` | Assign `unknown`. `is_unknown(x)` is true and its boolean negation is false. | Print `unknown`; line 8 is not executed. |
| UNKNOWN_TEST-R02 | `examples/unknown_test.bas:11-16` | Print the stored value, then print `unknown != nothing`, which propagates unknown. Both strict kind tests are true. | Print `unknown`, `unknown`, then `distinct`. |
| UNKNOWN_TEST-R03 | `examples/unknown_test.bas:18-23` | Store the string `hello`, then overwrite it with `unknown`. The kind predicate on the new value is true. | Print `stored unknown`. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| UNKNOWN_TEST-V01 | UNKNOWN_TEST-R01, UNKNOWN_TEST-R02, UNKNOWN_TEST-R03 | Original assignment sequence; contrast `hello` and `nothing` against the unknown kind predicate, and `unknown` against itself in `!=`. | Golden is `unknown`, `unknown`, `unknown`, `distinct`, `stored unknown`; kind predicate is false for the contrasts, and `unknown != unknown` is `unknown`. |

## 8. Open questions, dead code & risks

Line 8 is unreachable in the fixed source run; preserve the guard.
