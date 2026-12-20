# Java Migration Conventions (`CONVENTIONS.md`)

## 1. Platform & Build

- **Java version:** Java 17 (`maven.compiler.release=17`)
- **Build tool:** Maven 3.6.3+ in `java/` (`mvn -B test`)
- **Module layout:**
  - `java/pom.xml`
  - `java/src/main/java/com/citi/cosmos/gbasic/runtime/` — shared Wave 0 gBASIC money/formatting runtime
  - `java/src/main/java/com/citi/cosmos/gbasic/money/` — migrated Wave 0 money cookbook programs
  - `java/src/test/java/com/citi/cosmos/gbasic/money/` — JUnit 5 source-derived branch & golden-file tests
  - `docs/specs/<PROGRAM_ID>.md` — dense `file:line`-cited behavioral specs (`program-deep-doc`)
  - `docs/audit/<WAVE>_audit.md` — independent parity audit report (`parity-audit`)

## 2. Program → Class Naming & Entry Point

- Each migrated program maps to a `public final class <PascalCaseName>Program` in `com.citi.cosmos.gbasic.<domain>`:
  - `01_exact_by_construction.bas` → `ExactByConstructionProgram`
  - `02_currencies.bas` → `CurrenciesProgram`
  - `03_arithmetic_keeps_the_cents.bas` → `ArithmeticKeepsTheCentsProgram`
  - `04_splitting_a_bill.bas` → `SplittingABillProgram`
  - `05_converting_currency.bas` → `ConvertingCurrencyProgram`
- Every program class MUST expose:
  - `public String execute()` (and/or `public void run(PrintStream out)`) that produces the exact stdout of the gBASIC program without global mutable cross-run state (use fresh `MoneyRegistry` / `FxRateTable` per execution).
  - `public static void main(String[] args)` that writes `execute()` directly to `System.out` (no extra trailing newline beyond what gBASIC emits).

## 3. Numeric Precision & Money Semantics (Mandatory)

- **Never** use `double` or `float` for monetary values, FX rates, allocations, or currency calculations.
  - Exception: when a gBASIC program *explicitly* demonstrates IEEE-754 binary64 drift (e.g., `approx = 0.0; approx = approx + 0.01` in `01_exact_by_construction.bas`), mirror that exact `double` loop and cite the Basic `file:line`.
- All monetary values MUST use `GbMoney` (`com.citi.cosmos.gbasic.runtime.GbMoney`), which models gBASIC's exact C runtime (`src/eval.c`):
  - Backed by `BigDecimal` + exact `long` scaled-unit range check (`Long.MIN_VALUE + 1 .. Long.MAX_VALUE` at `storageScale = minorExponent + 4` guard digits).
  - `GbMoney.fromText(currency, decimalText)` — rejects excess decimal places past `storageScale` with `GbMoneyException("<CODE>: money text has more decimal places than the currency can store (<CODE> stores <scale>)")`.
  - `GbMoney.fromLiteral(currency, exactDecimal)` — exact parse of a numeric literal.
  - `GbMoney.fromComputed(currency, value)` — rounds excess precision `RoundingMode.HALF_EVEN` to `storageScale`.
  - `GbMoney.format()` (`string(m)`) — rounds `HALF_EVEN` to `minorExponent` digits for display.
  - `GbMoney.toFullText()` (`money.text(m)`) — renders all `storageScale` digits without rounding away guard digits.
  - Cross-currency `+`, `-`, `<`, `<=`, `>`, `>=` throw `GbMoneyException` with exact gBASIC messages (`cannot add money in different currencies (A and B)`, `cannot order money in different currencies (A and B)`).
  - `equals` / `GbMoney.sameValue(a, b)` returns `false` across different currencies without throwing.

## 4. Error Trapping (`on error goto next` / `if error`)

- Map gBASIC `on error goto next` blocks to explicit `try { ... } catch (GbMoneyException e) { ... }` around each guarded operation, preserving exact `error.message` text and clearing/continuing control flow.

## 5. Testing & Golden-File Parity

- Every Rule ID in `docs/specs/<PROGRAM_ID>.md` must have at least one JUnit 5 test derived from the Basic source and spec (never derived by running the Java code).
- Every program MUST include a byte-exact golden-file regression test reading `../examples/money_cookbook/<PROGRAM_ID>.out` (resolved relative to `java/` or repo root) and asserting `assertEquals(expectedGolden, program.execute())`.
- Keep changes strictly scoped to your program's files (spec, Java class, JUnit test) so parallel Wave 0 PRs merge with zero conflicts.
