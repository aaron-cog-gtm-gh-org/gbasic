# utf8_bom_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/utf8_bom_test.bas`; Java: `org.gbasic.migration.examples.Utf8BomTest`. Loading a UTF-8 source file that starts with a BOM. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/utf8_bom_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

The leading bytes EF BB BF are an encoding signature, not part of the first token. Ignore exactly that initial signature; Java need not lex the original `.bas` at runtime. No numeric/date rules.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/utf8_bom_test.bas:1–5` | A UTF-8 BOM occurs at the start of the source | Lexer advances three bytes before it starts on the fixture comments. Lines 1–5 have no statements. | No output or diagnostic. |
| R02 | `examples/utf8_bom_test.bas:6` | After successful load | Print the literal with normal trailing LF. | `ran: the byte-order mark was skipped`. |

## 6. External calls & error propagation

`src/lexer.c:675–685` consumes the leading mark. The historical lexer error is documented in source line 4, not an active error trap.

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| utf8BomTestGolden | R01–R02 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/utf8_bom_test.out`, status 0, no diagnostic. |
| originalFixtureBeginsWithBom | R01 | Read the original fixture's first three bytes during test only | `EF BB BF`; regression fixture still exercises the source loading edge. |
## 8. Open questions, dead code & risks

The port compiles only the executable statement, not the BASIC loader. The BOM is checked on the original fixture in tests, not by reading it from the standalone Java main.
