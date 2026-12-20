# unicode_bytes_test

## 1. Identity & role

Wave 0, batch `wave-0-21-text-input`. Source: `examples/unicode_bytes_test.bas`; Java: `org.gbasic.migration.examples.UnicodeBytesTest`. UTF-8 byte and character operations with a binary-safe string round trip. Invoked standalone by `tests/run_examples.sh`; no gBASIC program callers or loaded libraries.

## 2. Entry contract

No parameters, stdin, globals or external state. Normal exit is 0; only UTF-8 stdout with LF terminators is produced. No `ENTER`, `STBL` or custom exit status.

## 3. Files, keys & record layouts

No runtime application data files, channels, keys, record templates or locks. The sibling `examples/unicode_bytes_test.out` is a test oracle, not an input to the program.

## 4. Precision, date & quirk notes

UTF-8 lengths and offsets are bytes (zero-based); bytes and character codes print as unsigned/exact integers. `chr` accepts Unicode scalar values including U+0000; `code` reads the first codepoint. The `encode` string representation encloses a string in quotes and escapes controls (NUL as `\u0000`); `decode` reverses it. No date math.

## 5. Exhaustive rules & branches

| Rule | Lines | Trigger | Operation | Observable result |
| --- | --- | --- | --- | --- |
| R01 | `examples/unicode_bytes_test.bas:2–3` | Always | Construct U+1F600 with `chr`; read its first codepoint with `code`. | `😀`, `128512`. |
| R02 | `examples/unicode_bytes_test.bas:4–5` | Always | Read the codepoint of `é`; construct codepoint 233. | `233`, `é`. |
| R03 | `examples/unicode_bytes_test.bas:6–7` | Always | Measure the UTF-8 bytes of `café`, and read byte 4 (A9 hex). | `5`, `169`. |
| R04 | `examples/unicode_bytes_test.bas:8` | Always | Assemble bytes 72 and 105 (decimal) in array order. | `Hi`. |
| R05 | `examples/unicode_bytes_test.bas:9–11` | Always | Concatenate `a`, U+0000, and `b`; measure the byte length and read byte 1. | `3`, `0`; embedded NUL is not an end marker. |
| R06 | `examples/unicode_bytes_test.bas:12–14` | Always | Encode then decode `nul`, count its bytes, and compare the result with `nul`. | `3`, `true`. |

## 6. External calls & error propagation

No user-level handler. `chr`, `code`, `byte_at`, `from_bytes` reject invalid operands; all fixture operands succeed (`src/eval.c:43839–43898, 44097–44179`).

## 7. Test-vector seed table

| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| unicodeBytesTestGolden | R01–R06 | Run unchanged fixture, no arguments or seeded data | Byte-exact match to `examples/unicode_bytes_test.out`, status 0, no diagnostic. |
| byteBoundaries | R01–R05 | Empty text for code/byte lookup; U+0000, surrogate, U+110000; bytes 0 and 255; indices -1 and length; integers outside 0–255 | NUL reads as 0, endpoints are unsigned, invalid arguments refused. |
| nulCodec | R05–R06 | `a`, NUL, `b`; quotes, slash escapes, tab, CR, LF, non-ASCII | Encoded NUL spelling is `\u0000`; decoding retains all characters. |
## 8. Open questions, dead code & risks

The Java text codec handles the one-string representation emitted by `encode`, not general gBASIC value notation.
