# modifier_test

## 1. Identity & role

Wave 0 example for comparison modifier declarations and names. Source: `examples/modifier_test.gb:1-33`.
Java target: `org.gbasic.migration.examples.ModifierTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/modifier_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

The custom `caseless` uses `lower`, rather than the builtin lens’s full case fold. The source passes only ASCII names. Decimal halves round away from zero; a negative place count behaves like zero (`src/eval.c:44900-44932`). No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| MODIFIER_TEST-R01 | `examples/modifier_test.gb:1-3`, `examples/modifier_test.gb:13-17` | Local `caseless` runs for `name{caseless}= …`; lower both string operands, then pass the original `=` operator to `compare`. | `Joe Barnes` and `joe barnes` match → `match`; unequal lowered strings suppress the line. |
| MODIFIER_TEST-R02 | `examples/modifier_test.gb:5-7`, `examples/modifier_test.gb:19-24` | Local `rounded(n)` rounds both exact decimal operands before `compare` with `=`; pass literal `n=2`. | `1.234` and `1.234` become `1.23` and print `rounded match`; unequal rounds suppress it. |
| MODIFIER_TEST-R03 | `examples/modifier_test.gb:9-11`, `examples/modifier_test.gb:26-28` | `rounded to` is one multi-word modifier name, with literal `n=2`. The body rounds both operands as above. | Print `rounded multi-word match` only on equality. |
| MODIFIER_TEST-R04 | `examples/modifier_test.gb:30-33` | Evaluate variable `places=2` as the argument to `rounded`, not as part of the name. | Print `rounded expression match` only on equality. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| MODIFIER_TEST-V01 | MODIFIER_TEST-R01 | Source pair; contrast `Joe Barnes`/`joe smith`. | `match` for source; no line for the contrast. |
| MODIFIER_TEST-V02 | MODIFIER_TEST-R02, MODIFIER_TEST-R03, MODIFIER_TEST-R04 | Source decimals at 2 places; contrast `1.234`/`1.235` at 2 places and `1.234`/`1.233` at 3 places. | Three rounded lines in the golden; `false` for both contrasts. Two-place rounding of `-1.235` equals `-1.24`. |

## 8. Open questions, dead code & risks

The equal numeric operands in the golden cannot distinguish rounding from plain equality; the branch tests exercise unequal operands.
