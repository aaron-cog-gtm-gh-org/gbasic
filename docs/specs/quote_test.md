# quote_test

## 1. Identity & Role

[examples/quote_test.bas](../../examples/quote_test.bas), wave 0 / `wave-0-20-text-input`.
Demonstrates generating source string literals and decoding them back to text. Standalone CLI example; no other program calls it.
Java target: `org.gbasic.migration.examples.QuoteTest`.

## 2. Entry Contract

Runs its top-level statements once without parameters or stdin. No shared
globals, by-reference inputs, or state exported to the caller. Each print
writes text followed by LF on stdout, in source order; normal completion
exits zero with no stderr. The Java entry point ignores arguments.

## 3. Files, Keys & Record Layouts

No files, channels, persistent records, locks, or environment dependencies.
The [tracked golden](../../examples/quote_test.out) is a test oracle, not program input.

## 4. Precision, Date & Quirk Notes

`quote` wraps the scalar's display text in double quotes and escapes quote, backslash, LF, CR and tab; other C0 controls use four hex digits (`src/eval.c:20026-20050`, `src/eval.c:23199-23239`). A literal backslash followed by `n` is distinct from LF. `decode` reads serialization escapes; it is not the compiler's source-string lexer.

## 5. Exhaustive Business Rules & Branches

In the output column, comma-separated example results are successive prints
unless stated otherwise; `\n` in a multiline description denotes a line break
unless the rule is explicitly printing escaped source text.

| Rule | Lines | Trigger / calculation | Observable output or state |
| --- | --- | --- | --- |
| R01 | `examples/quote_test.bas:1-4` | Quote ordinary, embedded-quote, Windows-path, and empty strings. | `"hello"`, `"He said \"hi\""`, `"C:\\tmp\\game.bas"`, `""` |
| R02 | `examples/quote_test.bas:5-9` | Quote text containing physical LF, tab, decoded CR, and an existing backslash plus `n`. | Quotes enclose text containing `\n`, `\t`, `\r`, and `\\n`, respectively (one printed line each). |
| R03 | `examples/quote_test.bas:10-11` | Round-trip the two-line text through `decode(quote(...))`. | `round` followed on the next line by `trip "ok" \ done` |
| R04 | `examples/quote_test.bas:13-18` | Compose a `description = ` source line using quoted text; separately decode and print the original. | One assignment line with literal escapes, then `A room called "Hall".` and `Water drips from C:\caves.` on separate lines. |
| R05 | `examples/quote_test.bas:20-22` | Quote number `42`, boolean `true` and `nothing` via scalar display text. | `"42"`, `"true"`, `"nothing"` |

## 6. External Calls & Error Propagation

`decode` is called with a valid serialized string only (`src/eval.c:23384-23471`); no compound decoding or malformed input is invoked. No error handler.

## 7. Test-Vector Seed Table

No records, external inputs, or environment fixtures are seeded.

| Vector | Rules | Input | Expected |
| --- | --- | --- | --- |
| Golden | 01–05 | Run main. | All 16 physical lines of the tracked golden. |
| Escapes | 02–04 | Decode serialized CR, and a double-escaped backslash followed by `n`. | A carriage return and a literal backslash followed by `n`, respectively. |
| Scalars | 01, 05 | Quote empty text, integer 42, `true`, and `nothing`. | Quoted empty text, `42`, `true`, and `nothing`, respectively. |

## 8. Open Questions, Dead Code & Risks

Line 15 prints generated code but does not run it. `decode` is only ported for string literals, not arbitrary serialized values.
