# 01_exact_by_construction

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/money_cookbook/01_exact_by_construction.bas`](../../examples/money_cookbook/01_exact_by_construction.bas).
Exact money construction, arithmetic, and authored precision refusal. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

USD stores six decimal places and displays two. The comments about numbers predate exact decimals: the numeric loop is binary because a point-authored zero (`0.0`) remains inexact (`include/gb_decimal.h:56–60`); `0.01` alone is exact. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/money_cookbook/01_exact_by_construction.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 7–16 | Always | Construct 19.95 USD from text and from numeric literal; compare currency and value. | Both display `19.95`; equality is `true`. |
| R02 | 19–27 | Loop while i < 1000 | Start at USD zero; add exact USD cent and increment i; at 1000 exit and print after blank line. | Stored and displayed 10.00. |
| R03 | 29–35 | Loop while i < 1000 | Reset i; add 0.01 to the inexact seed at every iteration; exit at 1000. | `the same in numbers   = 9.999999999999831   <- not 10`. |
| R04 | 41–44 | Always | Construct 3.459 USD, display and scale by 10. | 3.46 at display precision; 34.59 for ten gallons. |
| R05 | 50–59 | Authored text exceeds six places | Continue to `if error`, report exact precision error and clear it; restore stop, compute literal product 19.95 × 1.08 and convert to USD. | Precision diagnostic on stdout, then `computed 19.95*1.08 : 21.55`. If no error is pending the diagnostic is skipped. |

## 6. Calls & error propagation

Currency modifier, `string`, `print` and `error.clear` only. Lines 51–57 recover solely around the authored amount; the later calculation is outside that recovery.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R05 | Original program with no args | Byte-exact [stdout](../../examples/money_cookbook/01_exact_by_construction.out), unchanged. |
| V02 | R01–R05 | Loop counts 0/1/1000; `1.234567` versus `1.23456789`; 3.459 USD | Zero/exact cent/exact ten; six places accepted, eight rejected; 3.46 on screen and 34.59 when scaled. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
