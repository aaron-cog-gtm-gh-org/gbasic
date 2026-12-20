# Wave 0 Independent Parity Audit — `aaron-cog-gtm-gh-org/gbasic`

## Verdict

**`PASS`**

All 5 Wave 0 money cookbook programs (`01_exact_by_construction` through `05_converting_currency`) and the shared Wave 0 Java 17 money runtime pass independent completeness, static, test-quality, and hands-on execution checks with **0 HIGH** and **0 MEDIUM** findings. Every Java program's `main()` stdout matches its committed native gBASIC `.out` golden file byte-for-byte, and all 65 JUnit 5 tests pass (`unset JDK_JAVA_OPTIONS && mvn -B test`).

---

## Audit Metadata & Execution Environment

| Field | Value |
|---|---|
| **Audited Branch** | `origin/devin/1797785408-gbasic-money-migration` (HEAD `63725d2f`) |
| **Audit Date** | 2026-12-20 |
| **Auditor Role** | Independent fresh session (did not author Java code, specs, or tests; no application code or tests modified) |
| **Build & Test Command** | `unset JDK_JAVA_OPTIONS && mvn -B test` in `java/` (JDK 17, Maven 3.6.3; GCS Maven Central mirror configured in `~/.m2/settings.xml` outside repo) |
| **JUnit 5 Result** | **65 run, 0 failures, 0 errors, 0 skipped** (`BUILD SUCCESS`) |
| **Native Oracle** | Committed byte-exact native `.out` golden files in `examples/money_cookbook/*.out` (`bison` and `libpcre2-dev`/`pkg-config` are not installed on this VM, so `./gbasic` was not rebuilt; direct comparison performed against committed `.out` goldens and C runtime source `src/eval.c` + `src/currency_table.h`) |

---

## 1. Completeness Check (`.migration/inventory.md` & `CONVENTIONS.md`)

### 1.1 Wave 0 Programs (5 Expected / 5 Implemented)

| # | Program ID | Basic Source | Golden `.out` | Deep-Doc Spec | Java Class | JUnit Test Class | Entry Contract (`execute` / `run` / `main`) | Stubs / `TODO` / `double` Misuse | Status |
|---:|---|---|---|---|---|---|---|---|---|
| 1 | `01_exact_by_construction` | `examples/money_cookbook/01_exact_by_construction.bas` (60 lines) | `01_exact_by_construction.out` (383 B) | `docs/specs/01_exact_by_construction.md` | `ExactByConstructionProgram.java` | `ExactByConstructionProgramTest.java` (11 tests) | Complete; fresh `MoneyRegistry` | None (intentional binary64 drift loop in `accumulateDoubleDrift` permitted per `CONVENTIONS.md:30` for `01_exact_by_construction.bas:29-35`) | **COMPLETE** |
| 2 | `02_currencies` | `examples/money_cookbook/02_currencies.bas` (45 lines) | `02_currencies.out` (274 B) | `docs/specs/02_currencies.md` | `CurrenciesProgram.java` | `CurrenciesProgramTest.java` (13 tests) | Complete; fresh `MoneyRegistry` | None | **COMPLETE** |
| 3 | `03_arithmetic_keeps_the_cents` | `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` (52 lines) | `03_arithmetic_keeps_the_cents.out` (342 B) | `docs/specs/03_arithmetic_keeps_the_cents.md` | `ArithmeticKeepsTheCentsProgram.java` | `ArithmeticKeepsTheCentsProgramTest.java` (8 tests) | Complete; fresh `MoneyRegistry`; includes `oneDollar()` | None | **COMPLETE** |
| 4 | `04_splitting_a_bill` | `examples/money_cookbook/04_splitting_a_bill.bas` (39 lines) | `04_splitting_a_bill.out` (218 B) | `docs/specs/04_splitting_a_bill.md` | `SplittingABillProgram.java` | `SplittingABillProgramTest.java` (10 tests) | Complete; fresh `MoneyRegistry` | None | **COMPLETE** |
| 5 | `05_converting_currency` | `examples/money_cookbook/05_converting_currency.bas` (50 lines) | `05_converting_currency.out` (274 B) | `docs/specs/05_converting_currency.md` | `ConvertingCurrencyProgram.java` | `ConvertingCurrencyProgramTest.java` (18 tests) | Complete; fresh `MoneyRegistry` + `FxRateTable` | None | **COMPLETE** |

### 1.2 Shared Wave 0 Runtime (`java/src/main/java/com/citi/cosmos/gbasic/runtime/`)

- `CurrencySpec.java`, `GbMoney.java`, `GbMoneyException.java`, `MoneyRegistry.java`, `MoneyAllocator.java`, `FxRateTable.java`, `GbFormat.java` — all implemented with real `BigDecimal`/`BigInteger`/`LocalDate` logic, zero stubs, zero `TODO`/`FIXME`/`UnsupportedOperationException`.
- Mechanical verification of `MoneyRegistry.java` against `src/currency_table.h`: **178 / 178** built-in ISO 4217 currency codes match with **0** missing codes, **0** extra codes, and **0** exponent mismatches.
- Mechanical scan across `java/src/` for `double`/`float`/`Double`/`Float`: only 3 files match — `ExactByConstructionProgram.java` (lines 41, 91–92, intentional binary64 drift demo), `GbFormat.java` (lines 28–32, `formatDouble` helper), and `ExactByConstructionProgramTest.java` (line 79, drift test). Zero `float`/`double` used for any monetary value, FX rate, allocation, or currency calculation.

---

## 2. Hands-On Case Results Table

Every golden-file execution (`java -cp java/target/classes <Program>` compared with `cmp -s` against `examples/money_cookbook/<id>.out`) and every JUnit 5 test suite was executed directly:

| Case ID | Source | Outcome | Diff & Basic `file:line` |
|---|---|---|---|
| `G01` (`ExactByConstructionProgram.main()` vs `01_exact_by_construction.out`) | golden | **PASS** | 0-byte diff (383 / 383 bytes, 12 LF lines) |
| `G02` (`CurrenciesProgram.main()` vs `02_currencies.out`) | golden | **PASS** | 0-byte diff (274 / 274 bytes, 11 LF lines) |
| `G03` (`ArithmeticKeepsTheCentsProgram.main()` vs `03_arithmetic_keeps_the_cents.out`) | golden | **PASS** | 0-byte diff (342 / 342 bytes, 13 LF lines) |
| `G04` (`SplittingABillProgram.main()` vs `04_splitting_a_bill.out`) | golden | **PASS** | 0-byte diff (218 / 218 bytes, 8 LF lines) |
| `G05` (`ConvertingCurrencyProgram.main()` vs `05_converting_currency.out`) | golden | **PASS** | 0-byte diff (274 / 274 bytes, 9 LF lines) |
| `J01` (`ExactByConstructionProgramTest` — `TV01`–`TV11`, `R01`–`R12`) | spec + golden | **PASS** | 11 / 11 passed |
| `J02` (`CurrenciesProgramTest` — `TV-01`–`TV-13`, `02_CURRENCIES-R01`–`R18`) | spec + golden | **PASS** | 13 / 13 passed |
| `J03` (`ArithmeticKeepsTheCentsProgramTest` — `TV01`–`TV08`, `03-R01`–`03-R11`) | spec + golden | **PASS** | 8 / 8 passed |
| `J04` (`SplittingABillProgramTest` — `TV01`–`TV10`, `04_splitting_a_bill-R01`–`R11`) | spec + golden | **PASS** | 10 / 10 passed |
| `J05` (`ConvertingCurrencyProgramTest` — `TV-01`–`TV-17` + `main()`, `05CC-R01`–`R15`) | spec + golden | **PASS** | 18 / 18 passed |
| `J06` (`GbMoneyRuntimeTest` — shared runtime invariants) | spec | **PASS** | 5 / 5 passed |

**Summary:** 5 / 5 golden-file CLI cases **PASS**; 65 / 65 JUnit 5 tests **PASS**; 0 **FAIL**; 0 **UNTESTED**.

---

## 3. Audit Findings by Severity

### HIGH (0)

None.

### MEDIUM (0)

None.

### LOW (6 — Shared Runtime / Minor Structural Nuances, Zero Wave 0 Parity Impact)

1. **`CurrencySpec` exponent upper bound and code-format validation narrower/looser than C runtime**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/runtime/CurrencySpec.java:16-21`
   - **C / Basic:** `src/eval.c:39736-39755` (exercised with `"ITL", 0` at `examples/money_cookbook/02_currencies.bas:41`)
   - **Detail:** C `money.register` allows `minorExponent` in `0..8` and enforces `2..6` uppercase ASCII letters (`A`–`Z`). Java `CurrencySpec` restricts `minorExponent` to `0..6` and only checks `!code.isBlank()`. Wave 0 only uses exponents `0, 2, 3` and valid uppercase codes, so parity is unaffected; future waves registering exponent `7`/`8` or testing invalid currency-code error messages should align `CurrencySpec` with `src/eval.c:39736-39755`.

2. **`MoneyAllocator` omits upper part-count cap (`1_000_000`) and uses slightly different error wording for invalid count/empty weights**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/runtime/MoneyAllocator.java:18-20,31-33`
   - **C / Basic:** `src/eval.c:39963-39966,39975-39978` (valid specs only in `examples/money_cookbook/04_splitting_a_bill.bas:11,25,27,38`)
   - **Detail:** C rejects `parts > 1_000_000` and emits `"money.allocate expects a whole part count of 1 or more"` / `"money.allocate needs at least one weight"`, whereas Java omits the `1_000_000` ceiling and throws `"money.allocate part count must be positive"` / `"money.allocate weights must not be empty"`. Already documented in `docs/specs/04_splitting_a_bill.md:182`. No impact on Wave 0.

3. **`FxRateTable.rateOn` same-currency return shape and trailing-zero canonicalization**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/runtime/FxRateTable.java:52-54,98-104`
   - **C / Basic:** `src/eval.c:39577-39591,40185-40189` (`examples/money_cookbook/05_converting_currency.bas:15-17,31,49`)
   - **Detail:** For identical currencies `money.rate_on(X, X, d)`, C returns scalar number `1` while Java returns `RateEntry(..., BigDecimal.ONE, "1", asOf)`. Also, `canonicalRateText` strips trailing fractional zeros (e.g., `"0.9200"` → `"0.92"`), whereas C `money_rate_render` preserves authored fractional places `dexp`. Already documented in `docs/specs/05_converting_currency.md:194-195`. All Wave 0 rates (`"0.92"`, `"0.95"`, `"151.25"`) have no trailing zeros and `rate_on` is only called on distinct currencies (`USD`/`EUR`).

4. **`GbMoney` same-currency checks compare `code` only, not `minorExponent`**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/runtime/GbMoney.java:120,133,170,189`
   - **C / Basic:** `src/eval.c:49491-49492` (`examples/money_cookbook/02_currencies.bas:21,26,36`)
   - **Detail:** C checks both `currency` and `exponent` on binary money operations; Java checks `currency.code().equals(other.currency.code())`. If a currency were re-registered with a different exponent mid-execution and old/new instances were combined, Java's `add`/`subtract` would throw `ArithmeticException` from `RoundingMode.UNNECESSARY` instead of `GbMoneyException`. Not triggered in Wave 0.

5. **`GbMoney.fromText` delegates to `new BigDecimal(trimmed)`, permitting scientific notation**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/runtime/GbMoney.java:48`
   - **C / Basic:** `src/eval.c:7426` (`examples/money_cookbook/01_exact_by_construction.bas:9,19,20,42,52`)
   - **Detail:** C's `money_parse_decimal` parses plain decimal digits only and rejects exponent notation (`1e2`), whereas `new BigDecimal("1e2")` accepts it. All Wave 0 inputs are plain decimal strings, so parity is unaffected.

6. **Minor `try` block boundary around `e {EUR}= "500.00"` in `ConvertingCurrencyProgram`**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/money/ConvertingCurrencyProgram.java:58-63`
   - **Basic:** `examples/money_cookbook/05_converting_currency.bas:37-44`
   - **Detail:** In Basic, `e {EUR}= "500.00"` (line 38) sits inside `on error goto next` (line 37) before `back = money.convert(e, "USD", jun)` (line 39). In Java, `GbMoney.fromText(registry.get("EUR"), "500.00")` is placed immediately before the `try` block. Because `"500.00"` is a valid constant for built-in `EUR`, it cannot throw and runtime behavior is identical.

---

## 4. Spec Discrepancies

| # | Spec File & Line(s) | Discrepancy | Ground Truth (`Basic` / `.out` / `src/eval.c`) | Severity |
|---|---|---|---|---|
| 1 | `docs/specs/05_converting_currency.md:9,169` | States `examples/money_cookbook/05_converting_currency.out` is `273 bytes`. | Actual golden file size is **`274 bytes`** (verified via `wc -c` and exact match with `ConvertingCurrencyProgram` stdout). | **LOW** |
| 2 | `docs/specs/02_currencies.md:75` | States binary `+` and `-` across different currencies raise `"cannot add money in different currencies (<LEFT> and <RIGHT>)"`. | `src/eval.c:49497-49498` emits `"cannot add ..."` for `+` and `"cannot subtract ..."` for `-`. Java `GbMoney.subtract` (`GbMoney.java:135`) already matches C (`"cannot subtract ..."`), and `02_currencies.bas` only invokes `+`. | **LOW** |

---

## 5. Test Quality & Anti-Tautology Audit

All 6 test classes (`65` tests total) were inspected line-by-line:
- **No tautologies:** Every test asserts concrete expected values derived directly from `.bas` source, `.out` golden files, and `src/eval.c` (e.g., exact scaled units `19_950_000L`, `150_000_000_000_030_000L`, `Long.MAX_VALUE` boundary `9223372036854.775807`, exact binary64 drift `"9.999999999999831"`, exact error message strings, exact allocation arrays `[7.70,7.70,7.69,7.69,7.69,7.69,53.84]`, exact currency count `178` → `179`).
- **No mocking away logic under test:** Zero mocks or stubs in any test file.
- **Complete Rule ID coverage:** Every Rule ID in all 5 specs (`R01–R12`, `02_CURRENCIES-R01–R18`, `03-R01–R11`, `04_splitting_a_bill-R01–R11`, `05CC-R01–R15`) is explicitly covered by dedicated JUnit tests plus a byte-exact golden-file regression test reading the committed `.out` file from disk.
- **Isolation verified:** `CurrenciesProgramTest`, `ArithmeticKeepsTheCentsProgramTest`, and `ConvertingCurrencyProgramTest` explicitly assert deterministic idempotency across repeated `execute()` calls (confirming no cross-run mutable state).
