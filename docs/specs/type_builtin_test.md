# type_builtin_test

## 1. Identity & role

Wave 0 example for runtime type names and strict kind predicates. Source: `examples/type_builtin_test.bas:1-22`.
Java target: `org.gbasic.migration.examples.TypeBuiltinTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/type_builtin_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

One numeric kind includes the runtime’s integer, decimal and inexact number variants. A false boolean is still boolean, and a numeric-looking string is still string. No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| TYPE_BUILTIN_TEST-R01 | `examples/type_builtin_test.bas:1-7` | Take `type` of integer `55`, string `hello`, boolean `true`, array `[1,2]`, record `{x:1}`, `nothing`, and `unknown`. | Print `number`, `string`, `boolean`, `array`, `record`, `nothing`, `unknown` in order. |
| TYPE_BUILTIN_TEST-R02 | `examples/type_builtin_test.bas:9-14` | Test string on `hello`/`55` (integer), number on `55`/`"55"`, boolean on `true`/`false`. | Print `true false true false true true` on separate lines; no coercion or value truthiness. |
| TYPE_BUILTIN_TEST-R03 | `examples/type_builtin_test.bas:15-18` | Test array on array/record, and record on record/array. | Print `true false true false` on separate lines. |
| TYPE_BUILTIN_TEST-R04 | `examples/type_builtin_test.bas:19-22` | Test nothing on `nothing`/`0`, and unknown on `unknown`/`nothing`. | Print `true false true false` on separate lines. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| TYPE_BUILTIN_TEST-V01 | TYPE_BUILTIN_TEST-R01 | Source literals plus an exact decimal and an inexact number. | The seven names above; both additional number representations also yield `number`. |
| TYPE_BUILTIN_TEST-V02 | TYPE_BUILTIN_TEST-R02, TYPE_BUILTIN_TEST-R03, TYPE_BUILTIN_TEST-R04 | Use the predicate operand pairs exactly as written. | The listed booleans in source order. |

## 8. Open questions, dead code & risks

No external type vocabulary beyond the seven kinds used here is required by this example.
