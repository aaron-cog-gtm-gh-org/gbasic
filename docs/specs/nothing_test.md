# nothing_test

## 1. Identity & role

Wave 0 example for the explicit nothing value and replacement of a binding. Source: `examples/nothing_test.bas:1-22`.
Java target: `org.gbasic.migration.examples.NothingTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/nothing_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

`nothing` compares equal to itself; it is a value, not an unbound variable or Java null. No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| NOTHING_TEST-R01 | `examples/nothing_test.bas:1-5` | Set `x` to `nothing`; `x = nothing` is true. | Print `nothing`. |
| NOTHING_TEST-R02 | `examples/nothing_test.bas:7-13` | `x != nothing` is false, so line 8 is not executed; the next equality still holds. | Print only `still nothing`. |
| NOTHING_TEST-R03 | `examples/nothing_test.bas:15-22` | Store `hello` in the same binding, then replace it with `nothing`; the comparison is true again. | Print `cleared`, then render the actual value as `nothing`. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| NOTHING_TEST-V01 | NOTHING_TEST-R01, NOTHING_TEST-R02, NOTHING_TEST-R03 | Original assignment sequence; contrast with `x` holding `hello`. | Golden is `nothing`, `still nothing`, `cleared`, `nothing`. Equality to `nothing` is false for text; inequality is true. |

## 8. Open questions, dead code & risks

Line 8 is unreachable in the fixed source run; preserve the guard.
