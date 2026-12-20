# multiline_string_test

## 1. Identity & Role

[examples/multiline_string_test.bas](../../examples/multiline_string_test.bas), wave 0 / `wave-0-20-text-input`.
Demonstrates multiline literals across scalar, record, array and function contexts. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.MultilineStringTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/multiline_string_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

Physical newlines inside quotes are data, including the newline immediately before the closing quote on line 19. Escaped newlines, quotes and backslashes still decode. Array offsets are zero-based.

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/multiline_string_test.bas:1-4` | Assign and print the description. | `You are in a stone hall.\nWater drips from the ceiling.\nA passage leads north.` |
| R02 | `examples/multiline_string_test.bas:6-11` | Build a record with name `Hall` and a multiline description; read only `description`. | `A square room.\nThe walls are damp.` |
| R03 | `examples/multiline_string_test.bas:13-16` | Assign two strings to an array; print offsets 0, then 1. | `first\nsecond`, then `third` |
| R04 | `examples/multiline_string_test.bas:18-20` | Concatenate the LF-terminated header with `body`. | `Header:\nbody` |
| R05 | `examples/multiline_string_test.bas:22-27` | Call the local identity function `echo(text)` with a two-line literal; print its return. | `Function line one.\nFunction line two.` |
| R06 | `examples/multiline_string_test.bas:29-30` | Interpret the authored newline, quote, and backslash escapes; print decoded text. | `escape still works:\nquote: "ok"\\done` |

## 6. External Calls & Error Propagation

`echo` takes one read-only string by value and returns it unchanged (`examples/multiline_string_test.bas:22-27`); no error handler or external calls.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–06 | Run main without arguments. | All 14 LF-terminated lines in the tracked golden. |
| Echo | 05 | Pass empty text and a string containing LF to the identity function. | Empty text and the original two-line text, respectively. |

## 8. Open Questions, Dead Code & Risks

No unreachable code or unresolved calls. The Java literals spell retained LFs explicitly so source indentation cannot change them.
