# 02_currencies

## 1. Identity & role

Wave 0, batch `wave-0-11-numbers-display`; source [`examples/money_cookbook/02_currencies.bas`](../../examples/money_cookbook/02_currencies.bas).
Minor units, cross-currency operations and historical currency registration. Standalone example, not loaded as a library.

## 2. Entry contract

No inputs or global session keys; any program arguments are unused. On the
fixture path, writes UTF-8 stdout with LF per print, no stderr, and exits 0.

## 3. Files, keys & record layouts

No input/output files, channels, keys, locks, or file records. The tracked
companion `.out` is a test oracle, not a program input.

## 4. Precision, dates & quirks

Currency identifies money independently of the amount. USD/EUR display two places, JPY zero, KWD three. The committed `src/currency_table.h` has 178 ISO entries and excludes ITL; count must not depend on the JVM catalog. No date or indexing conventions are needed.

## 5. Executable rules & branches

Line numbers refer to `examples/money_cookbook/02_currencies.bas`; printed values below are in order.

| Rule | Lines | Trigger | Calculation or state change | Observable result |
| --- | --- | --- | --- | --- |
| R01 | 7–16 | Always | Construct USD/EUR 19.95, JPY 1995, KWD 19.950, then display. | Display preserves the configured minor-unit width and annotation spacing. |
| R02 | 19–25 | Currencies differ on addition | Continue and print the currency-pair message, then clear; if addition succeeds, skip diagnostic. | `USD + EUR : cannot add money in different currencies (USD and EUR)`. |
| R03 | 26–31 | Currencies differ on order | Continue and print the currency-pair message, then clear; if order succeeds, skip diagnostic; restore stop. | `USD < EUR : cannot order money in different currencies (USD and EUR)`. |
| R04 | 36 | Always | Compare the values for equality (currency included). | `USD = EUR : false` without raising. |
| R05 | 40–45 | Always | Register ITL with exponent zero; construct ITL 1000 and print; count ISO entries plus newly registered currencies. | `registered ITL: 1000`; `currencies known: 179`. |

## 6. Calls & error propagation

`money.register` and `money.currencies()` use run-local state in the Java entry point (fresh gBASIC process equivalent). Lines 20–31 recover separately around the two invalid expressions; registration is outside recovery.

## 7. Test-vector seeds

| Vector | Rules | Inputs or setup | Expected output or result |
| --- | --- | --- | --- |
| V01 | R01–R05 | Original program with no args | Byte-exact [stdout](../../examples/money_cookbook/02_currencies.out), unchanged. |
| V02 | R01–R05 | Same and different units; register ITL twice in isolated catalog | Same-unit addition/order succeed; mismatch raises except equality; count increases once, then stays unchanged. |

## 8. Open questions, dead code & risks

No dynamic callees or unresolved external data. Comments, blank lines, and
block delimiters do not produce independent output.
