# parser_hardening_test

## 1. Identity & role

Wave 0 example for comparison/assignment modifier syntax and substring find. Source: `examples/parser_hardening_test.bas:1-32`.
Java target: `org.gbasic.migration.examples.ParserHardeningTest`. The gBASIC example
runner invokes it (`tests/run_examples.sh`); it loads no user library.

## 2. Entry contract

Standalone execution; no arguments or stdin read, no pass-by-reference
parameters or external globals. Normal completion after the last statement
with status 0. The tracked stdout oracle is `examples/parser_hardening_test.out`
(UTF-8, one LF after each printed line).

## 3. Files, keys & record layouts

No file channels, durable records, or IO beyond stdout. Any collections in the
rules below are in-memory literals or results.

## 4. Precision, date & quirk notes

Find's offset is a Unicode codepoint index, not a Java UTF-16 offset (`src/eval.c:45932-45942`). Decimal rounding is half away from zero; source case inputs are ASCII. No date calculations.

## 5. Exhaustive rules & branches

| Rule ID | Source | Trigger and action | Observable result |
| --- | --- | --- | --- |
| PARSER_HARDENING_TEST-R01 | `examples/parser_hardening_test.bas:9-11` | Find string `zz` in `banana`. A miss produces `nothing`, not an index. | Print `missing` on absence. |
| PARSER_HARDENING_TEST-R02 | `examples/parser_hardening_test.bas:13-16`, `examples/parser_hardening_test.bas:28-29` | Find first `na` in `banana`; 0-based codepoint index 2 is not `nothing`. Repeat the search for the stored result. | Print `found`, then `2` after the modifier checks. |
| PARSER_HARDENING_TEST-R03 | `examples/parser_hardening_test.bas:17-20` | Builtin `caseless` compares `Joe` and `joe`. | Print `caseless` only on equality. |
| PARSER_HARDENING_TEST-R04 | `examples/parser_hardening_test.bas:1-3`, `examples/parser_hardening_test.bas:22-26` | Local `rounded(n)` compares both operands after rounding; use `n=2`, `1.234`, `1.23`. | Print `rounded` only if their rounded values are equal. |
| PARSER_HARDENING_TEST-R05 | `examples/parser_hardening_test.bas:5-7`, `examples/parser_hardening_test.bas:31-32` | Apply the local assignment modifier `split(sep)` with separator `,`. Its body returns the incoming value unchanged; it does not call a splitter. | Replace the previous index binding and print the text `a,b,c`, not an array. |

## 6. Calls & error propagation

Only the gBASIC builtins and, where defined, the local modifier bodies described
in the rules. No external program call, library load, or error trap. All
operands in the source are valid and the fixed run has no diagnostic output.

## 7. Test-vector seed table

No pre-seeded files or session state. Contrast cases exercise the named source
operation independently of the fixed standalone input.

| Vector ID | Rules | Inputs | Expected result |
| --- | --- | --- | --- |
| PARSER_HARDENING_TEST-V01 | PARSER_HARDENING_TEST-R01, PARSER_HARDENING_TEST-R02 | Source searches plus `find("banana", "ba")` and `find("🍌na", "na")`. | Miss is `nothing`; hits are exact codepoint indexes `2`, `0`, and `1`. |
| PARSER_HARDENING_TEST-V02 | PARSER_HARDENING_TEST-R03, PARSER_HARDENING_TEST-R04 | Source matches plus `Joe`/`Joey` and `1.234`/`1.235` at 2 places. | Match branches print `caseless` and `rounded`; both contrasts fail. |
| PARSER_HARDENING_TEST-V03 | PARSER_HARDENING_TEST-R05 | Apply `split` with `,` to `a,b,c`; also use `\|` on `a\|b`. | Unchanged strings `a,b,c` and `a\|b`. |

## 8. Open questions, dead code & risks

The formal `sep` is intentionally unused. The “hardening” role is a syntax regression in gBASIC, not a general parser requirement in Java.
