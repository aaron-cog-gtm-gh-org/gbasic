# bitwise_test

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/bitwise_test.bas`](../../examples/bitwise_test.bas).
Unsigned 32-bit operations and RGBA packing. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

Values and counts are unsigned 32-bit and 0–31 respectively; results are exact integers. Lines 2–4 describe obsolete display behavior: current rendering does not lose significant digits. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/bitwise_test.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 5–12 | Always | AND, OR, XOR 12 and 10; shift 1 by 8 and 256 right by 4; rotate 123 by 0. | `and 8`, `or 14`, `xor 6`, `shl 256`, `shr 16`, `rot0 123`. |
| R02 | 15–21 | Always | Compare NOT zero, NOT 255, double NOT, shifted high bit, rotated high and low bits, and masked identity to their exact literals. | All seven comparisons print `true` with the source labels. |
| R03 | 24–30 | Always | Pack 18/52/86/120 at bit offsets 24/16/8/0 via shifts and OR; compare to 305419896; unpack via logical shifts and byte masks. | `pack true`; `unpack 18 52 86 120`. |
| R04 | 34–36 | Always | AND maximum with itself and compare to maximum; logical shift high bit right 31 times. | `edge_max true`; `shr31 1`. |

## 6. Calls & error propagation

Bitwise builtins, `string`, and `print` only. No local handler. The mentioned invalid cases at lines 32–33 are not executed by this program; `tests/negative_bitwise_*.err` pins rejection messages.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R04 | Original program with no args | Byte-exact [stdout](../../examples/bitwise_test.out), unchanged. |
| V02 | R01–R04 | Exercise 0, 31, 2^32−1, fractional/negative/out-of-range values and shift 32 | Zero rotates unchanged; big results retain their high bit; invalid arguments raise. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
