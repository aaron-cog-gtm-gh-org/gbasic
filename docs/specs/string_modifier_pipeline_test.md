# string_modifier_pipeline_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/string_modifier_pipeline_test.bas`; Java: `org.gbasic.migration.examples.StringModifierPipelineTest`. Assignment modifier composition. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/string_modifier_pipeline_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

Trim uses byte-oriented ASCII whitespace (space and U+0009–000D), not Unicode whitespace. Split takes a nonempty literal delimiter and retains empty fields; join inserts its separator only between fields. No numeric/date rules.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/string_modifier_pipeline_test.bas:1` | Always | Assign two spaces, `apple,banana,orange`, two spaces to `raw`. | None. |
| R02 | `examples/string_modifier_pipeline_test.bas:2` | Always | Assign the result of trimming both ends of `raw` to `clean`. | `clean` is `apple,banana,orange`. |
| R03 | `examples/string_modifier_pipeline_test.bas:3` | Always; each comma ends a field, no match ends the scan | Split `clean` on literal comma into `words`. | `["apple","banana","orange"]`. |
| R04 | `examples/string_modifier_pipeline_test.bas:4–5` | Always | Join `words` with ` \| ` into `line`, then print it. | `apple \| banana \| orange` plus LF. |

## 6. External calls & error propagation

Modifiers dispatch to the builtins in `src/eval.c:53877–53931`; the fixed operands are valid. `split` raises 1003 for an empty explicit separator (`src/eval.c:18661–18682`).

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| stringModifierPipelineTestGolden | R01–R04 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/string_modifier_pipeline_test.out`, status 0, no diagnostic. |
| pipelineBoundaries | R02–R04 | `\t,apple,, \r`, comma and ` \| `; all-space text; multichar `.*` delimiter; empty delimiter | ` \| apple \|  \| `; one empty field for empty text; treat `.*` literally; empty delimiter refused. |

## 8. Open questions, dead code & risks

The Java pipeline exposes only the explicit-separator string form.
