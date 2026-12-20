# unknown_nothing_distinction_integration_test

## 1. Identity & role

Wave 0 example for comparison propagation versus array membership. Source: `examples/unknown_nothing_distinction_integration_test.bas:1-7`.
Java target: `org.gbasic.migration.examples.UnknownNothingDistinctionIntegrationTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/unknown_nothing_distinction_integration_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

Membership’s treatment of unknown as equal to itself is intentional (`src/eval.c:18513-18533`); the comparison operator propagates it (`src/eval.c:48456-48462`). No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R01 | `examples/unknown_nothing_distinction_integration_test.bas:1-3` | Set `x=unknown` and `y=nothing`; `x != y` propagates `unknown` rather than comparing identities. | Print `unknown`. |
| UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R02 | `examples/unknown_nothing_distinction_integration_test.bas:4` | Array membership uses same-value equality, not the propagating comparison. `[unknown]` does not contain `nothing`. | Print `false`. |
| UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R03 | `examples/unknown_nothing_distinction_integration_test.bas:5-7` | Ask strict kind predicates and combine their boolean results with `and`. | Print `distinct` only when `x` is unknown and `y` is nothing. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-V01 | UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R01, UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R02, UNKNOWN_NOTHING_DISTINCTION_INTEGRATION_TEST-R03 | Original `unknown`/`nothing`; contrast actual membership of `unknown`, and swap the two values for the kind guard. | Golden is `unknown`, `false`, `distinct`; `[unknown]` contains `unknown`, and swapped values fail the guard. |

## 8. Open questions, dead code & risks

The `and` operands here are boolean predicates. It is not an example of using `unknown` directly as a condition.
