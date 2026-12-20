# hex_literal_test

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/hex_literal_test.bas`](../../examples/hex_literal_test.bas).
Hexadecimal literal and exact-number display example. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

Hex accepts either prefix case and either digit case. Hex literals are integer values; when printed they are rendered as decimal, including inside arrays. Nonzero plain decimal literals are exact decimals. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/hex_literal_test.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 4–11 | Always | Print `FF`, `10`, `00`, `DEADBEEF`, `abcdef`, `ff` in hexadecimal. | 255, 16, 0, 3735928559, 11259375, 255. |
| R02 | 14–17 | Always | Add FF00 and 00FF; AND FF00 and 0FF0; OR F0 and 0F; shift 1 left 4. | 65535, 3840, 255, 16. |
| R03 | 20–23 | Always | Print million, unsigned 32-bit max, 305419896 and exact 0 minus 2000000000. | 1000000, 4294967295, 305419896, -2000000000. |
| R04 | 26–32 | Always | Print three authored decimal numbers, then a three-element numeric array. | `3.14159`, `1.5`, `0.001`, `[1000000000,2000000000,255]`. |

## 6. Calls & error propagation

Only `print` and in-range bitwise builtins. No error handlers or external calls.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R04 | Original program with no args | Byte-exact [stdout](../../examples/hex_literal_test.out), unchanged. |
| V02 | R01–R04 | Signed subtraction, high-bit literal, exact decimal, nested large integers | Full decimal rendering; high-bit value remains positive; decimal kind is preserved. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
