# arithmetic_number_modifier_test

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/arithmetic_number_modifier_test.bas`](../../examples/arithmetic_number_modifier_test.bas).
Numeric modifier and subtraction smoke test. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

`{number}` coerces text before evaluation; `2026 - age` is exact integer subtraction. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/arithmetic_number_modifier_test.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 1 | Always | Apply `{number}` to text `42`; assign exact integer 42 to `age`. | No output. |
| R02 | 2–3 | Always after assignment | Subtract `age` from exact integer 2026 and print. | `1984`. |

## 6. Calls & error propagation

No calls beyond the number modifier and `print`. Unhandled modifier failures stop execution; valid fixed input does not fail.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R02 | Original program with no args | Byte-exact [stdout](../../examples/arithmetic_number_modifier_test.out), unchanged. |
| V02 | R01–R02 | Substitute numeric text `-2.5`, then invalid `forty-two` | Exact `2028.5`; invalid modifier text is refused before subtraction. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
