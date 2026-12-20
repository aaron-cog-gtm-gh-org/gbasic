# split_join_test

## 1. Identity & Role

[examples/split_join_test.bas](../../examples/split_join_test.bas), wave 0 / `wave-0-20-text-input`.
Demonstrates trimming, two splitting modes, array length/indexing, and two joining modes. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.SplitJoinTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/split_join_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

Default split drops runs of ASCII whitespace and emits nonempty tokens. Explicit separator split is literal, preserves empty fields, and refuses a zero-length separator (`src/eval.c:18661-18737`); these modes are not interchangeable. `join` defaults to one space (`src/eval.c:46599-46612`).

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/split_join_test.bas:1` | Trim `  joe jones  `. | `joe jones` |
| R02 | `examples/split_join_test.bas:3-7` | Split `apple banana orange` on whitespace; read length and offsets 0–2. | `3`, then `apple`, `banana`, and `orange` on their own lines. |
| R03 | `examples/split_join_test.bas:9-12` | Split `apple,banana,orange` on comma; read offsets 0–2. | `apple`, `banana`, and `orange` again. |
| R04 | `examples/split_join_test.bas:14-15` | Join original words with the default separator, then `, `. | `apple banana orange`, then `apple, banana, orange`. |

## 6. External Calls & Error Propagation

No user functions, imports, external calls or error handlers. `join` receives only text elements.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–04 | Run main. | All ten lines of the tracked golden. |
| Whitespace | 01–02 | Trim and split text with leading/trailing and repeated ASCII whitespace; split whitespace-only text. | Surrounding whitespace is trimmed; split produces only the words in order, or no elements for whitespace-only input. |
| Separators | 03–04 | Split `,apple,,` on comma and join with `\|`; split on an empty explicit separator. | Fields are empty, `apple`, empty, empty; join returns `\|apple\|\|`. Empty separator refuses. |

## 8. Open Questions, Dead Code & Risks

No dead calls. Literal and whitespace splits are ported; regex separators are outside the example.
