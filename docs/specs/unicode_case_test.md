# unicode_case_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/unicode_case_test.bas`; Java: `org.gbasic.migration.examples.UnicodeCaseTest`. Full Unicode case conversion and folded comparisons. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/unicode_case_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

The case rules use Unicode 16.0.0 full maps, language-independent; the lower map additionally handles contextual final sigma. Caseless compares fully folded text, without accent stripping or normalization. No numeric/date rules.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/unicode_case_test.bas:5–6` | Always | Uppercase and lowercase the ASCII inputs. | `HELLO`, `hello`. |
| R02 | `examples/unicode_case_test.bas:7–8` | Always | Uppercase and lowercase accented inputs. | `CAFÉ`, `café`. |
| R03 | `examples/unicode_case_test.bas:9` | Always | Uppercase `Ω greek ß`, expanding sharp s to two capital letters. | `Ω GREEK SS`. |
| R04 | `examples/unicode_case_test.bas:10–13` | Fold of `Bob` equals fold of `bob` | Assign `name`; print the branch text only if equal. | `caseless ascii match` (true path); no line on false. |
| R05 | `examples/unicode_case_test.bas:14–16` | Fold of `café` equals fold of `CAFÉ` | Print the branch text only if equal. | `non-ascii folded too` (true path); no line on false. |
| R06 | `examples/unicode_case_test.bas:17–19` | Fold of `café` equals fold of `cafe` | Print the indicated warning only if equal; these operands differ. | No line; the true path is unreachable for these fixed inputs. |

## 6. External calls & error propagation

`src/eval.c:2708–2841` maps case using `src/unicode_case.h`; `src/eval.c:48752–48755` dispatches the caseless comparison. No script-level traps.

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| unicodeCaseTestGolden | R01–R06 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/unicode_case_test.out`, status 0, no diagnostic. |
| caseMappingBoundaries | R01–R06 | `Straße`/`STRASSE`, both forms of sigma, `ΟΣ`/`ΟΣΑ`, `café`/`cafe` and a decomposed accent | Full-fold expansions match, sigma lowercases by context and folds without context, accent removal and normalization do not happen. |
## 8. Open questions, dead code & risks

Casing in this port accepts Java Unicode text; it does not expose transformations on arbitrary invalid UTF-8 byte strings.
