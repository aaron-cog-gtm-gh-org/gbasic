# Behavioral Specification: `examples/money_cookbook/05_converting_currency.bas`

## 1. Identity & Role

- **Program:** `examples/money_cookbook/05_converting_currency.bas`
- **Target Java Class:** `org.gbasic.migration.examples.money_cookbook.Example05ConvertingCurrency`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** `money_cookbook` (Recipe 5 — Dated FX rates and currency conversion)
- **Callers:** CLI entry point (`program main(args)`), cookbook harness
- **Callees:** Builtin `money.rate`, `money.convert`, `money.rate_on`, `string()`, `error.message`, `error.clear()`, `print` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/money_cookbook/05_converting_currency.out`

## 2. Entry Contract

- **Entry point:** `program main(args)` (`examples/money_cookbook/05_converting_currency.bas:7-50`)
- **Arguments (`args`):** Array of CLI string arguments; unread by program.
- **Globals / State:** Registers FX rates in a session-local FX rate table (`money.rate`), queried by `money.convert` and `money.rate_on`. In Java, encapsulate per-invocation in a `MoneyExchange` instance so tests are isolated and re-entrant.
- **Exit behavior:** Normal termination (exit code 0); prints 9 lines (including 3 blank lines) to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files or channels.
- **FX rate table entry:** `(fromCurrency, toCurrency, rateNumerator, rateDecimalExponent, asOfDate)`
- **`money.rate_on(from, to, date)` return record:**
  - `rate` (`String`): rendered exact decimal text of the effective rate (e.g. `"0.92"`).
  - `as_of` (`GbDateTime` / `LocalDate`): effective date of the rate (e.g. `2026-01-01`).

## 4. Precision, Date & Quirk Notes

- **Rate parsing (`src/eval.c:39535-39574`):** Rates are parsed from decimal text (no `double` intermediary) into signed 64-bit numerator `num` and decimal exponent `dexp` such that `rate = num / 10^dexp`. Must be strictly positive (`num > 0`); `from != to`.
- **Rate lookup (`src/eval.c:39607-39619`):** Finds the entry matching `(from, to)` with `as_of <= when` having the latest `as_of`; ties on the same `as_of` take the most recently registered entry.
- **Exact conversion (`src/eval.c:39626-39662`, `7675-7721`):**
  - Same currency (`from == to`): returns the input `Money` unchanged without requiring any registered rate.
  - Cross currency: computes `units_to = round_half_even(units_from * num * 10^(scale_to - scale_from) / 10^dexp)` in exact arithmetic (`BigInteger` / `BigDecimal` with `RoundingMode.HALF_EVEN`), checked to fit in signed 64-bit `long`.
- **Inversion refusal (`src/eval.c:40192-40212`):**
  - If no `(from, to)` rate is effective on `when`:
    - If a `(to, from)` rate exists on `when`, raises: `"no <FROM> to <TO> rate on that date; a <TO> to <FROM> rate exists, but inverting it would invent a spread"`.
    - Otherwise raises: `"no <FROM> to <TO> rate known on that date"`.
- **Error trapping (`on error goto next` / `if error then` / `error.clear()` / `on error stop`, lines 37-44):** Captures the runtime error raised by `money.convert(e, "USD", jun)` without aborting the program, prints `"the other way: " + error.message`, clears the error, and restores default stop-on-error behavior.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `CONV-R01` | `05_converting_currency.bas:8-11` | Unconditional | Construct `GbDateTime` dates (`DAY` precision): `jan = 2026-01-01`, `jun = 2026-06-01`, `mar = 2026-03-01`, `dec = 2026-12-01`. | None |
| `CONV-R02` | `05_converting_currency.bas:15-17` | Unconditional | Register rates: `USD->EUR "0.92"` as of `2026-01-01`; `USD->EUR "0.95"` as of `2026-06-01`; `USD->JPY "151.25"` as of `2026-01-01`. | None |
| `CONV-R03` | `05_converting_currency.bas:19, 23` | Unconditional | `u = Money.of("USD", "1000.00")`; `convert(u, "EUR", mar)` selects `0.92` (`2026-01-01 <= 2026-03-01`) → `EUR 920.00`. | `on 2026-03-01: 920.00` |
| `CONV-R04` | `05_converting_currency.bas:24` | Unconditional | `convert(u, "EUR", dec)` selects `0.95` (`2026-06-01 <= 2026-12-01`) → `EUR 950.00`. | `on 2026-12-01: 950.00   (June's rate, still current)` |
| `CONV-R05` | `05_converting_currency.bas:27` | Unconditional | `convert(u, "JPY", jan)` selects `151.25` (`2026-01-01 <= 2026-01-01`), shifts scale from `2+4=6` to `0+4=4` → `JPY 151250`. | `in yen:        151250` |
| `CONV-R06` | `05_converting_currency.bas:30-32` | Unconditional | Blank line; `r = rate_on("USD", "EUR", mar)` → `{rate: "0.92", as_of: 2026-01-01}`. | `` (blank line), then `March used rate 0.92 dated 2026-01-01` |
| `CONV-R07` | `05_converting_currency.bas:36-44` | `on error goto next`; `EUR->USD` missing on `jun`, reverse `USD->EUR` exists | `e = Money.of("EUR", "500.00")`; `convert(e, "USD", jun)` raises inversion refusal; `if error` branch taken; prints message; `error.clear()`; `on error stop`. | `` (blank line), then `the other way: no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread` |
| `CONV-R08` | `05_converting_currency.bas:48-49` | Same currency (`USD` -> `USD`) | Blank line; `convert(u, "USD", jun)` returns `u` (`1000.00`) without looking up a rate. | `` (blank line), then `USD to USD:    1000.00` |

- Lines `1-5`, `13-14`, `21-22`, `26`, `29`, `34-35`, `46-47`: Comments only.
- Lines `7`, `50`: `program main(args)` / `end program` plumbing.

## 6. External Calls & Error Propagation

- `money.rate(from, to, rateText, asOf)`: rejects same currency (`"a currency needs no rate against itself"`), non-positive rate (`"an exchange rate must be positive"`), malformed rate text.
- `money.convert(amount, toCurrency, asOf)` & `money.rate_on(from, to, asOf)`: raises inversion-aware missing-rate error when no effective rate exists; caught by `on error goto next` on line 39.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `CONV-V01` | `CONV-R01`..`R08` | `args = []` | Byte-exact match with `examples/money_cookbook/05_converting_currency.out` |
| `CONV-V02` | Lookup & tie-break | Two `USD->EUR` rates on same `as_of` (`"0.91"` then `"0.92"`) | `rate_on` returns `"0.92"` (most recent registration wins) |
| `CONV-V03` | Missing rate (neither direction) | `convert(Money.of("GBP", "10"), "CHF", jan)` | Throws with `"no GBP to CHF rate known on that date"` |
| `CONV-V04` | Before earliest rate | `convert(u, "EUR", 2025-12-31)` | Throws with `"no USD to EUR rate known on that date"` |
| `CONV-V05` | Rate validation | Same currency `"USD"->"USD"`, non-positive `"0"`, `"-1.5"`, invalid text `"abc"` | Throws `IllegalArgumentException` / `NumberFormatException` |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
