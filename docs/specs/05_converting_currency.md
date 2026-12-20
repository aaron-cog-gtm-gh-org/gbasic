# Program Behavioral Specification: `05_converting_currency`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program ID** | `05_converting_currency` |
| **Source Path** | `examples/money_cookbook/05_converting_currency.bas` (50 lines, UTF-8 plain text) |
| **Native Golden Output** | `examples/money_cookbook/05_converting_currency.out` (9 lines, 273 bytes, LF-terminated) |
| **Migration Wave** | Wave 0 (POC Slice — Program 5 of 5; `.migration/inventory.md:48`) |
| **Domain** | Money Cookbook — Dated FX rate registration, effective-date lookup, cross-exponent currency conversion, anti-inversion refusal, and same-currency identity passthrough |
| **External `load` Dependencies** | None (`0` `load` directives) |
| **Callers** | Standalone CLI entry point (`./gbasic examples/money_cookbook/05_converting_currency.bas`) and cookbook regression harness |
| **Callees** | Built-in gBASIC runtime intrinsics only: `money.rate`, `money.convert`, `money.rate_on`, `string`, `error.clear` (`src/eval.c:40072-40242`) |
| **Target Java 17 Class** | `com.citi.cosmos.gbasic.money.ConvertingCurrencyProgram` (`CONVENTIONS.md:22`) |

---

## 2. Entry Contract

| Item | Specification |
|---|---|
| **Entry Point** | `program main(args)` (`examples/money_cookbook/05_converting_currency.bas:7-50`) |
| **`args` Parameter** | Command-line argument list; **read-only / unused** by program body (`examples/money_cookbook/05_converting_currency.bas:7-50`). |
| **Global / Runtime State** | Mutates the process-local FX rate table (`fx_rates`, `src/eval.c:39601-39602`) via three `money.rate(...)` calls (`lines 15-17`). Reads built-in ISO 4217 currency table (`USD`, `EUR`, `JPY`; `src/currency_table.h`, mirrored in `MoneyRegistry`). Reads/clears runtime error state (`error`, `error.message`, `error.clear()`) inside `on error goto next` .. `on error stop` (`lines 37-44`). |
| **Java Isolation Contract** | Per `CONVENTIONS.md:24`, `ConvertingCurrencyProgram.execute()` MUST allocate a fresh `MoneyRegistry` and `FxRateTable` per invocation so there is zero cross-run mutable static state. |
| **Standard Input / Output** | Reads no stdin. Emits exactly 9 LF-terminated lines to stdout (`examples/money_cookbook/05_converting_currency.out:1-9`). |
| **Exit Status** | Normal termination (`0`) at `end program` (`line 50`). The only runtime error (`line 39`) is trapped and cleared (`lines 40-43`). |

---

## 3. Files, Keys & Record Layouts

### 3.1 External Data Files / Channels

None. This program opens `0` files, channels, sockets, or databases.

### 3.2 In-Memory FX Rate Table (`fx_rates`, `src/eval.c:39593-39602`)

Populated by `money.rate(from, to, rate_text, as_of)` (`lines 15-17`):

| Field | C Type (`src/eval.c:39593-39599`) | Java Runtime Type (`FxRateTable.RateEntry`) | Semantics |
|---|---|---|---|
| `from` | `unsigned short` (ISO 4217 numeric code) | `String from` (3-letter ISO code) | Source currency code (e.g., `"USD"`) |
| `to` | `unsigned short` (ISO 4217 numeric code) | `String to` (3-letter ISO code) | Target currency code (e.g., `"EUR"`, `"JPY"`) |
| `num` / `dexp` | `long long num`, `int dexp` (`rate = num / 10^dexp`) | `BigDecimal rate`, `String rateText` | Exact decimal rate parsed from decimal text (`money_rate_parts`, `src/eval.c:39535-39574`) |
| `as_of` | `DateTime` (calendar date) | `LocalDate asOf` | Effective date of the quote (inclusive lower bound) |

**Lookup key & ordering (`fx_lookup`, `src/eval.c:39607-39619`):**
- Filter: `r.from == from && r.to == to && r.as_of <= when`.
- Selection: maximum `r.as_of` among matching rows; if multiple rows share the same `as_of`, the **most recently registered** row wins (`>= 0` comparison in append-order scan).

### 3.3 `money.rate_on` Return Record (`src/eval.c:40214-40227`)

Returned to local variable `r` at `examples/money_cookbook/05_converting_currency.bas:31`:

| Field Name | gBASIC Type | Java Runtime Accessor (`FxRateTable.RateEntry`) | Semantics |
|---|---|---|---|
| `r.rate` | `string` (rendered via `money_rate_render`, `src/eval.c:39577-39591`) | `r.rateText()` (`String`) | Exact decimal text of the effective rate (e.g., `"0.92"`) |
| `r.as_of` | `date` (`DateTime`, `src/eval.c:40224`) | `r.asOf()` (`LocalDate`) | Effective date of the matched rate entry (e.g., `2026-01-01`) |

---

## 4. Precision, Date & Quirk Notes

1. **Fixed-Scale Exact Money with Guard Digits (`src/eval.c`, `CONVENTIONS.md:31-36`):**
   - Every `GbMoney` value stores exact scaled units at `storageScale = minorExponent + 4` (`CurrencySpec.GUARD_DIGITS = 4`).
   - Built-in ISO 4217 currencies used by this program:
     - `USD`: `minorExponent = 2`, `storageScale = 6` (`"1000.00"` → `1000.000000`, `1_000_000_000` scaled units).
     - `EUR`: `minorExponent = 2`, `storageScale = 6` (`"500.00"` → `500.000000`, `500_000_000` scaled units).
     - `JPY`: `minorExponent = 0`, `storageScale = 4` (`151250` → `151250.0000`, `1_512_500_000` scaled units).
   - No IEEE-754 `double` or `float` is used anywhere in the program or conversion path.

2. **Cross-Exponent FX Conversion (`fx_apply`, `src/eval.c:39626-39662`; `FxRateTable.convert:58-70`):**
   - Formula: `units_to = round_half_even(units_from * num * 10^(scale_to - scale_from) / 10^dexp)`.
   - Equivalent exact `BigDecimal` calculation: `amount.multiply(rate).setScale(to.storageScale(), RoundingMode.HALF_EVEN)`.
   - For `USD` (`scale_from = 6`) → `JPY` (`scale_to = 4`) at rate `"151.25"` (`num = 15125`, `dexp = 2`):
     `1000.000000 * 151.25 = 151250.0000` (exact at `JPY` storage scale 4; zero rounding error).

3. **Display Formatting (`string(m)` → `GbMoney.format()`, `CONVENTIONS.md:36`):**
   - Rounds `HALF_EVEN` from `storageScale` to `minorExponent` and emits plain decimal text without grouping separators or currency symbols:
     - `920.000000` (`EUR`, exp 2) → `"920.00"`
     - `950.000000` (`EUR`, exp 2) → `"950.00"`
     - `151250.0000` (`JPY`, exp 0) → `"151250"`
     - `1000.000000` (`USD`, exp 2) → `"1000.00"`

4. **Date Literals & Formatting (`{date}=`, `string(date)`):**
   - `jan {date}= "2026-01-01"` parses strict ISO-8601 `YYYY-MM-DD` (`LocalDate.parse(...)`).
   - `string(r.as_of)` formats as ISO-8601 `YYYY-MM-DD` (`GbFormat.formatDate(r.asOf())`).

5. **Effective-On-Or-Before Rate Lookup (`fx_lookup`, `src/eval.c:39607-39619`):**
   - A rate registered for `2026-01-01` remains effective on `2026-03-01` (before `2026-06-01`).
   - A rate registered for `2026-06-01` supersedes `2026-01-01` on `2026-06-01` and remains effective on `2026-12-01`.
   - Querying a date strictly before the earliest registered rate for `(from, to)` raises an error (no backward extrapolation).

6. **Anti-Inversion Refusal (`src/eval.c:40199-40208`, `FxRateTable.lookupOrThrow:84-96`):**
   - gBASIC never computes `1 / rate` for the reverse direction because bid/ask quotes carry a spread.
   - When no `(from, to)` rate is effective on `as_of`, gBASIC checks whether a `(to, from)` rate exists on or before `as_of`:
     - If reverse exists: raises error `1003` (`"money"`): `"no <from> to <to> rate on that date; a <to> to <from> rate exists, but inverting it would invent a spread"`.
     - If reverse does not exist: raises error `1003` (`"money"`): `"no <from> to <to> rate known on that date"`.

7. **Same-Currency Identity Passthrough (`src/eval.c:40185-40189`, `FxRateTable.convert:62-64`):**
   - `money.convert(u, "USD", jun)` short-circuits before any table lookup when `from == to`, returning `u` unchanged even though no `USD -> USD` rate is registered (and `money.rate("USD", "USD", ...)` is itself forbidden).

8. **Error Trapping (`on error goto next` / `if error` / `error.clear()` / `on error stop`, `lines 37-44`):**
   - `on error goto next` suppresses fatal abort on runtime error and records `error` = true and `error.message` = diagnostic text; execution resumes at the next statement.
   - `error.clear()` resets error state; `on error stop` restores fail-fast behavior for subsequent statements (`lines 48-50`).

---

## 5. Exhaustive Business Rules & Branches

Non-executable lines mapped as documentation/formatting only:
- `examples/money_cookbook/05_converting_currency.bas:1-6` — file header comments and blank line.
- `examples/money_cookbook/05_converting_currency.bas:12-14, 18, 20-22, 25-26, 28-29, 33-35, 45-47` — inline explanatory comments and blank separator lines.

Every executable line (`7-11, 15-17, 19, 23-24, 27, 30-32, 36-44, 48-50`) is mapped below:

| Rule ID | Lines (`05_converting_currency.bas`) | Trigger / Condition | Calculation / State Mutation | Observable Output / Effect |
|---|---|---|---|---|
| `05CC-R01` | `7`, `50` | Program invocation `program main(args)` .. `end program` | Initializes fresh execution scope (`MoneyRegistry`, `FxRateTable`, output buffer); exits cleanly after line 49. | Complete 9-line stdout matching `05_converting_currency.out`. |
| `05CC-R02` | `8-11` | Unconditional setup | Parses 4 ISO-8601 date values: `jan = 2026-01-01`, `jun = 2026-06-01`, `mar = 2026-03-01`, `dec = 2026-12-01`. | Local date variables bound for rate registration and lookup. |
| `05CC-R03` | `15` | Unconditional setup | Calls `money.rate("USD", "EUR", "0.92", jan)` — validates currencies, positive decimal text, `from != to`, appends `(USD, EUR, 0.92, 2026-01-01)` to FX table. | FX table contains `USD -> EUR @ 0.92` effective `2026-01-01`; returns `true` (discarded). |
| `05CC-R04` | `16` | Unconditional setup | Calls `money.rate("USD", "EUR", "0.95", jun)` — appends `(USD, EUR, 0.95, 2026-06-01)` to FX table alongside the January quote. | FX table contains both `2026-01-01` (`0.92`) and `2026-06-01` (`0.95`) for `USD -> EUR`. |
| `05CC-R05` | `17` | Unconditional setup | Calls `money.rate("USD", "JPY", "151.25", jan)` — appends `(USD, JPY, 151.25, 2026-01-01)` to FX table. | FX table contains `USD -> JPY @ 151.25` effective `2026-01-01`. |
| `05CC-R06` | `19` | Unconditional setup | Constructs `u {USD}= "1000.00"` via exact text parse (`GbMoney.fromText(USD, "1000.00")`) at storage scale 6 (`1000.000000`). | `u` holds exact `1000.00 USD` (`1_000_000_000` scaled units). |
| `05CC-R07` | `23` | Effective-on-or-before lookup for `mar` (`2026-03-01`) | `money.convert(u, "EUR", mar)` selects latest `USD -> EUR` rate `<= 2026-03-01`, which is `0.92` (`2026-01-01`), ignoring `2026-06-01`. Computes `1000.000000 * 0.92 = 920.000000 EUR`. `string(...)` formats to 2 minor digits (`"920.00"`). | Line 1: `on 2026-03-01: 920.00` |
| `05CC-R08` | `24` | Effective-on-or-before lookup for `dec` (`2026-12-01`) | `money.convert(u, "EUR", dec)` selects latest `USD -> EUR` rate `<= 2026-12-01`, which is `0.95` (`2026-06-01`). Computes `1000.000000 * 0.95 = 950.000000 EUR`. `string(...)` formats `"950.00"`. | Line 2: `on 2026-12-01: 950.00   (June's rate, still current)` |
| `05CC-R09` | `27` | Cross-exponent conversion `USD` (exp 2, scale 6) → `JPY` (exp 0, scale 4) on `jan` (`2026-01-01`) | `money.convert(u, "JPY", jan)` matches exact boundary date `2026-01-01` (`151.25`). Computes `1000.000000 * 151.25 = 151250.0000 JPY` (scale 4). `string(...)` rounds `HALF_EVEN` to 0 minor digits (`"151250"`). | Line 3: `in yen:        151250` |
| `05CC-R10` | `30` | Unconditional layout separator | Prints empty line (`""` + LF). | Line 4: `` (blank line) |
| `05CC-R11` | `31-32` | Rate provenance query `money.rate_on("USD", "EUR", mar)` | Selects effective `USD -> EUR` rate on `2026-03-01`: returns record `r = { rate: "0.92", as_of: 2026-01-01 }`. Concatenates `"March used rate " + r.rate + " dated " + string(r.as_of)`. | Line 5: `March used rate 0.92 dated 2026-01-01` |
| `05CC-R12` | `36` | Unconditional layout separator | Prints empty line (`""` + LF). | Line 6: `` (blank line) |
| `05CC-R13` | `37-39` | Guarded block (`on error goto next`): `e {EUR}= "500.00"`, then `back = money.convert(e, "USD", jun)` | Constructs `e = 500.000000 EUR`. Lookup for `EUR -> USD` on `2026-06-01` finds no direct rate, checks reverse `USD -> EUR` on `2026-06-01` (found: `0.95`), and raises `GbMoneyException` (code `1003`, source `"money"`): `"no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread"`. `back` is not assigned a valid money value. | Runtime error flag set with exact anti-inversion refusal message; control continues to line 40. |
| `05CC-R14` | `40-44` | `if error then` branch is **true** (triggered by `05CC-R13`); false branch not taken in normal run | Prints `"the other way: " + error.message`, invokes `error.clear()` to reset error state, ends `if`, and executes `on error stop` to restore fatal error propagation. | Line 7: `the other way: no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread` |
| `05CC-R15` | `48-49` | Unconditional separator + same-currency conversion `money.convert(u, "USD", jun)` | Prints blank line (`line 48`). `money.convert(u, "USD", jun)` detects `from == to` (`USD == USD`), bypasses FX table lookup entirely, and returns `u` (`1000.000000 USD`). `string(...)` formats `"1000.00"`. | Line 8: `` (blank line)<br>Line 9: `USD to USD:    1000.00` |

---

## 6. External Calls & Error Propagation

### 6.1 Runtime Calls

| Call | Source Line(s) | C Runtime Implementation | Java Runtime Mapping |
|---|---|---|---|
| `money.rate(from, to, rateText, asOf)` | `15-17` | `src/eval.c:40072-40134` | `fxRates.registerRate(from, to, rateText, asOf)` |
| `u {USD}= "1000.00"` / `e {EUR}= "500.00"` | `19`, `38` | `src/eval.c:7426` (`MONEY_EXCESS_REJECT`) | `GbMoney.fromText(registry.get(code), text)` |
| `money.convert(amount, to, asOf)` | `23`, `24`, `27`, `39`, `49` | `src/eval.c:40136-40242` | `fxRates.convert(amount, to, asOf)` |
| `money.rate_on(from, to, asOf)` | `31` | `src/eval.c:40136-40227` | `fxRates.rateOn(from, to, asOf)` |
| `string(money)` | `23`, `24`, `27`, `49` | `money_format` (`HALF_EVEN` to `minorExponent`) | `money.format()` |
| `string(date)` | `32` | `datetime_format` (ISO-8601 `YYYY-MM-DD`) | `GbFormat.formatDate(date)` |
| `on error goto next` / `if error` / `error.clear()` / `on error stop` | `37-44` | `error_action_pending`, `runtime_error_raise` | `try { ... } catch (GbMoneyException e) { ... }` |

### 6.2 Error Propagation Map

| Scope | Lines | Behavior on Error |
|---|---|---|
| Unguarded setup & happy-path conversions | `8-36` | Default `on error stop`: any `GbMoneyException` (unknown currency, malformed/non-positive rate, missing FX rate) aborts execution immediately. |
| Guarded anti-inversion probe | `37-44` | `on error goto next` traps `GbMoneyException` from line 39 (`EUR -> USD` on `2026-06-01`), prints `"the other way: " + e.getMessage()`, clears error, and restores `on error stop`. |
| Post-recovery identity conversion | `48-50` | `on error stop` is active again; `money.convert(u, "USD", jun)` succeeds without error. |

---

## 7. Test-Vector Seed Table

Every Rule ID (`05CC-R01..05CC-R15`) plus boundary/negative edge cases of the underlying FX operations is covered below. Expected values are derived directly from `examples/money_cookbook/05_converting_currency.bas`, `examples/money_cookbook/05_converting_currency.out`, and `src/eval.c:39535-40242`.

| Vector ID | Rules Covered | Inputs & Pre-Seeded FX State | Expected Outputs & State Mutations |
|---|---|---|---|
| `TV-01` | `05CC-R01..R15` (Full Golden) | Default program execution (`ConvertingCurrencyProgram.execute()`) | Byte-exact match with `examples/money_cookbook/05_converting_currency.out` (9 lines, 273 bytes, LF line endings). |
| `TV-02` | `05CC-R01`, `05CC-R02` | Fresh `ConvertingCurrencyProgram` invoked twice sequentially | Both `execute()` calls return identical output; no cross-run FX table leakage or shared mutable state. |
| `TV-03` | `05CC-R03`, `05CC-R04`, `05CC-R05` | Register `(USD, EUR, "0.92", 2026-01-01)`, `(USD, EUR, "0.95", 2026-06-01)`, `(USD, JPY, "151.25", 2026-01-01)` | All three `registerRate` calls return `true`; table resolves each pair/date independently. |
| `TV-04` | `05CC-R06` | `GbMoney.fromText(USD, "1000.00")` | `currency == USD`, `amount == 1000.000000` (scale 6), `scaledUnits == 1_000_000_000L`, `format() == "1000.00"`. |
| `TV-05` | `05CC-R07` | Seed `TV-03` rates; `convert(1000.00 USD, "EUR", 2026-03-01)` | `920.000000 EUR`; `format() == "920.00"`; output line `"on 2026-03-01: 920.00"`. |
| `TV-06` | `05CC-R08` | Seed `TV-03` rates; `convert(1000.00 USD, "EUR", 2026-12-01)` | `950.000000 EUR`; `format() == "950.00"`; output line `"on 2026-12-01: 950.00   (June's rate, still current)"`. |
| `TV-07` | `05CC-R09` | Seed `TV-03` rates; `convert(1000.00 USD, "JPY", 2026-01-01)` | `151250.0000 JPY` (currency `JPY`, minorExponent `0`, storageScale `4`); `format() == "151250"`; output line `"in yen:        151250"`. |
| `TV-08` | `05CC-R10`, `05CC-R12` | Full `execute()` split on `"\n"` | Lines 4, 6, and 8 (1-based) are empty strings `""` (exact blank-line separators). |
| `TV-09` | `05CC-R11` | Seed `TV-03` rates; `rateOn("USD", "EUR", 2026-03-01)` | `rateText() == "0.92"`, `asOf() == LocalDate.of(2026, 1, 1)`; formatted line `"March used rate 0.92 dated 2026-01-01"`. |
| `TV-10` | `05CC-R13`, `05CC-R14` | Seed `TV-03` rates; `e = 500.00 EUR`; `convert(e, "USD", 2026-06-01)` | Throws `GbMoneyException` with exact message `"no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread"`; program traps, prints `"the other way: ..."`, and continues. |
| `TV-11` | `05CC-R15` | Seed `TV-03` rates (no `USD->USD` rate); `convert(1000.00 USD, "USD", 2026-06-01)` | Returns `1000.000000 USD` unchanged without error; `format() == "1000.00"`; output line `"USD to USD:    1000.00"`. |
| `TV-12` | `05CC-R07`, `05CC-R08` (Boundary: exact effective date) | Seed `TV-03` rates; `convert(1000.00 USD, "EUR", 2026-06-01)` and `rateOn("USD", "EUR", 2026-06-01)` | Selects June rate `"0.95"` dated `2026-06-01` → `950.00 EUR` (inclusive boundary `as_of <= when`). |
| `TV-13` | `05CC-R07`, `05CC-R11` (Boundary: date before any rate) | Seed `TV-03` rates; `convert(1000.00 USD, "EUR", 2025-12-31)` | Throws `GbMoneyException`: `"no USD to EUR rate known on that date"` (no reverse rate on that date either). |
| `TV-14` | `05CC-R03`, `05CC-R04` (Boundary: same-date rate correction tie-break) | Register `(USD, EUR, "0.92", 2026-01-01)`, then `(USD, EUR, "0.93", 2026-01-01)`; `rateOn("USD", "EUR", 2026-01-01)` | Later registration wins: `rateText() == "0.93"`, `asOf() == 2026-01-01` (`src/eval.c:39614`). |
| `TV-15` | `05CC-R13` (Boundary: unknown pair with no reverse rate) | Seed `TV-03` rates; `convert(1000.00 USD, "GBP", 2026-06-01)` | Throws `GbMoneyException`: `"no USD to GBP rate known on that date"`. |
| `TV-16` | `05CC-R03` (Negative: self-rate & non-positive rate rejection) | `registerRate("USD", "USD", "1.0", jan)` and `registerRate("USD", "EUR", "0", jan)` and `registerRate("USD", "EUR", "-0.92", jan)` | Throws `GbMoneyException`: `"a currency needs no rate against itself"` / `"an exchange rate must be positive"`. |
| `TV-17` | `05CC-R09` (Boundary: cross-exponent `HALF_EVEN` rounding) | Register `(USD, JPY, "151.255", jan)`; `convert(1.00 USD, "JPY", jan)` | Exact storage `151.2550 JPY` (scale 4); display `format()` rounds `HALF_EVEN` to `"151"` (and `151.5000` rounds to even `"152"`). |

---

## 8. Open Questions, Dead Code & Risks

1. **Dead Code:** None. All 50 lines of `examples/money_cookbook/05_converting_currency.bas` are either active executable statements (`lines 7-11, 15-17, 19, 23-24, 27, 30-32, 36-44, 48-50`) or header/inline comments and blank lines.
2. **Unresolved Dynamic Calls:** None (`0` dynamic `CALL`/`RUN` statements).
3. **Minor Runtime Nuances (Not Triggered by `05_converting_currency.bas`, Noted for Audit Completeness):**
   - **`money.rate_on(X, X, d)` same-currency return shape:** In C (`src/eval.c:40186`), `money.rate_on` on identical currencies returns scalar `value_number(1)`, whereas `FxRateTable.rateOn` (`FxRateTable.java:52-54`) returns `RateEntry(from, to, BigDecimal.ONE, "1", asOf)`. `05_converting_currency.bas` only invokes `money.rate_on` on distinct currencies (`"USD"`, `"EUR"`, `line 31`) and `money.convert` on `"USD"` → `"USD"` (`line 49`), so parity is unaffected.
   - **Trailing zeros in `r.rate`:** In C (`src/eval.c:39577-39591`), `money_rate_render` renders exactly `dexp` fractional digits as authored (e.g., `"0.9200"` renders `"0.9200"`), whereas `FxRateTable.canonicalRateText` (`FxRateTable.java:98-104`) strips trailing zeros. All rates in `05_converting_currency.bas` (`"0.92"`, `"0.95"`, `"151.25"`) have no trailing zeros, so output is identical.
   - **Process-global vs per-execution FX table:** gBASIC's C runtime stores `fx_rates` globally (`src/eval.c:39601`), which is cleared only on process exit. Java's `ConvertingCurrencyProgram` instantiates a fresh `MoneyRegistry` and `FxRateTable` per `execute()` call per `CONVENTIONS.md:24`, preventing cross-test contamination while matching single-process CLI semantics identically.
