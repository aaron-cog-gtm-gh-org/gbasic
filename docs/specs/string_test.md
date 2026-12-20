# string_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/string_test.bas`; Java: `org.gbasic.migration.examples.StringTest`. String literal escape rendering. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/string_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

Escapes are interpreted before execution. `\n` is LF, `\t` is a tab and `\"` is a literal double quote. Blank source lines 3 and 6 are not output. No numeric/date rules.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/string_test.bas:1–2` | Always | Assign `line1`, LF, `line2` to `s`; print. | Two lines: `line1`, then `line2`. |
| R02 | `examples/string_test.bas:4–5` | Always | Assign `tab:`, TAB, `end` to `t`; print. | One line with an actual tab. |
| R03 | `examples/string_test.bas:7–8` | Always | Assign `quote: "hello"` to `u`; print. | One line with literal quotes. |

## 6. External calls & error propagation

None; the lexer processes the fixed valid escapes. The script has no conditional branch.

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| stringTestGolden | R01–R03 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/string_test.out`, status 0, no diagnostic. |

## 8. Open questions, dead code & risks

This program ports the resulting Java literals; the Java port is not a BASIC lexer.
