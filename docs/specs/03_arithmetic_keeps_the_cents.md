# 03_arithmetic_keeps_the_cents

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/money_cookbook/03_arithmetic_keeps_the_cents.bas`](../../examples/money_cookbook/03_arithmetic_keeps_the_cents.bas).
Show retained money guard digits and checked overflow. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

Money stores USD amounts as signed 64-bit counts of millionths. Arithmetic quantizes at six digits with ties to even; display rounds to two while `money.text` emits all six. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 7–12,49–52 | Always | Construct 100 USD and call local `one_dollar()` for 1 USD; divide and multiply back by 3 or 7. | Display 100.00 and 1.00. |
| R02 | 15–19 | Always | Divide one cent by 3 to 0.003333; print that and multiply by 3. | Display 0.00 and 0.01. |
| R03 | 22–24 | Always | Multiply exact USD 50000000000.01 by whole 3. | Display 150000000000.03. |
| R04 | 30–34,49–52 | Always | Call local `one_dollar()` again; divide by 3 then display, transfer and multiply back. | 0.33 on screen; 0.333333 transfer; 1.00 after multiplying back. |
| R05 | 38–47 | Ceiling plus cent exceeds signed 64-bit storage | Construct 9223372036854.77 USD; adding 0.01 raises; report and clear, then restore stop. If addition succeeds skip the diagnostic and its blank line. | `past the ceiling: money value is out of range`. |

## 6. Calls & error propagation

Local `one_dollar()` returns `1.00` USD with no arguments or side effects; `money.text`, `string`, `print` and `error.clear` otherwise. Overflow is recovered only at lines 38–46.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R05 | Original program with no args | Byte-exact [stdout](../../examples/money_cookbook/03_arithmetic_keeps_the_cents.out), unchanged. |
| V02 | R01–R05 | Divide 0.01/3 and 1/3; add one millionth at storage edge | Guard digits survive; 9223372036854.775807 accepted, next micro-unit rejected. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
