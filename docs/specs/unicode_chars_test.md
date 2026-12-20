# unicode_chars_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/unicode_chars_test.bas`; Java: `org.gbasic.migration.examples.UnicodeCharsTest`. Codepoint counting, slicing, search, replacement and literals. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/unicode_chars_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

The count/search/slice operations use zero-based Unicode codepoints, not bytes, UTF-16 units or grapheme clusters. Left/right clamp the count to 0…length; `mid` clamps start to 0…length, and count to the remaining length. No money/date math.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/unicode_chars_test.bas:2–3` | Always | Count codepoints and separately UTF-8 bytes of `café`. | `4`, `5`. |
| R02 | `examples/unicode_chars_test.bas:4–7` | Always | Take first three, last two, at offset 3 count 1, and at offset 1 count 3 of `héllo`, respectively (the first three calls operate on `café`). | `caf`, `fé`, `é`, `éll`. |
| R03 | `examples/unicode_chars_test.bas:8–9` | Always | Reverse by codepoint. | `éfac`, `b😀a`. |
| R04 | `examples/unicode_chars_test.bas:10–11` | Needle found, then needle missing | Find first literal `llo` in `héllo`; compare the miss for `z` with `nothing`. | `2`, `true`. |
| R05 | `examples/unicode_chars_test.bas:12` | Always | Replace the first two codepoints of `café` with `XX`, retaining the tail. | `XXfé`. |
| R06 | `examples/unicode_chars_test.bas:14–16` | Start inside, at end, and beyond end | Take the slice from the supplied offset through the end; compare the last two results with empty string. | `éllo`, `true`, `true`. |
| R07 | `examples/unicode_chars_test.bas:17–20` | Always | Use `\u{...}` to construct U+1F600 and U+00E9; display emoji, count it, compare an escaped spelling of `café`, and count `a😀b`. | `😀`, `1`, `true`, `3`. |

## 6. External calls & error propagation

No source handlers. Builtin slice implementation: `src/eval.c:46385–46520`; find: `src/eval.c:45920–45946`.

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| unicodeCharsTestGolden | R01–R07 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/unicode_chars_test.out`, status 0, no diagnostic. |
| codePointBoundaries | R01–R07 | `a😀b`, decomposed accent, empty strings, negative/oversize bounds, zero-length replacement range, emoji/literal/missing needles | Character counts are by codepoint, negative slicing clamps, oversized counts stop at the end, zero-count replacement inserts, found index is a codepoint offset and a miss is `nothing`. |
## 8. Open questions, dead code & risks

Comments at lines 1 and 13 are not executable. The Java port represents source escapes as compiled Java literals or codepoints, not a BASIC lexer.
