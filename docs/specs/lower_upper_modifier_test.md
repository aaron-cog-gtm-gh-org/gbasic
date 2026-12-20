# lower_upper_modifier_test

## 1. Identity & Role

[examples/lower_upper_modifier_test.bas](../../examples/lower_upper_modifier_test.bas), wave 0 / `wave-0-20-text-input`.
Exercises assignment-time text modifier aliases. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.LowerUpperModifierTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/lower_upper_modifier_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

Trimming removes leading/trailing C whitespace; case conversion preserves embedded spaces. Modifiers transform the incoming value before assignment and do not persist as a lock (`src/eval.c:53870-53905`). The example uses ASCII only.

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/lower_upper_modifier_test.bas:1-2` | Assign `Joe Jones` via `lowered`. | `joe jones` |
| R02 | `examples/lower_upper_modifier_test.bas:4-5` | Assign `abc` via `uppered`. | `ABC` |
| R03 | `examples/lower_upper_modifier_test.bas:7-9` | Assign `  LOOK  ` via `trimmed`; read that result (`LOOK`) back through `lowered`. | `look` |
| R04 | `examples/lower_upper_modifier_test.bas:13-18` | Assign `both spellings`, `WORK NOW`, and `  and trim  ` via `upper`, `lower`, and `trim`, respectively. | `BOTH SPELLINGS`, `work now`, `and trim` |

## 6. External Calls & Error Propagation

`trim`/`trimmed`, `lower`/`lowered`, and `upper`/`uppered` dispatch to the same respective builtins. All operands are strings; no refusal is reached.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–04 | Run main without arguments. | All six lines in the tracked golden. |
| Command | 03 | Apply the trim/lower sequence to padded or unpadded uppercase text. | Both variants yield `look`. |

## 8. Open Questions, Dead Code & Risks

Lines 11–12 are historical commentary, not a current missing-modifier error. No dead executable code.
