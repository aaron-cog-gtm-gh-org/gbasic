# Codebase Inventory — `aaron-cog-gtm-gh-org/gbasic`

Generated mechanically from `.migration/call_graph.json` across 100% of BASIC source files (`*.bas`, `*.gbas`, `*.gb`) in the repository.

## 1. Source Readability & Encoding

- **Total BASIC source files:** `1,952`
- **Format:** 100% plain-text UTF-8 detokenized gBASIC source (`0` binary/tokenized files, `0` non-UTF-8 files).
- **Native oracle:** `./gbasic` built from C11 source on this machine (`GBASIC_PATH=stdlib ./gbasic <file>`).

## 2. 100% Program Coverage Arithmetic

Every BASIC file in the repository belongs to exactly one bucket:

| Bucket | Count | Description |
|---|---:|---|
| `domain_examples` | 477 | Application examples and cookbooks under `examples/` |
| `shared_utilities` | 67 | Standard library modules under `stdlib/` |
| `test_bench_tooling` | 1,406 | Regression tests (`tests/`: 1,376), benchmarks (`bench/`: 15), tooling (`tools/`: 13), `research/` (1), `packaging/` (1) |
| `orphan_or_root` | 2 | Unreferenced root scratch files (`_cal.bas`, `temp.bas`) — flagged as orphan candidates, not dropped |
| **Total** | **1,952** | `477 + 67 + 1406 + 2 = 1952` (100% reconciled) |

## 3. Unresolved Dynamic Calls (Headline Risk)

- Mechanical scan detected `169` dynamic `CALL`/`RUN` pattern hits (primarily in test/tooling files and narrative text; full sample in `.migration/call_graph.json`).
- **Wave 0 POC slice impact:** `0` unresolved dynamic calls and `0` external `load` dependencies.

## 4. Leaf-First Migration Wave Schedule

| Wave | Scope | Dependencies | Notes |
|---|---|---|---|
| **Wave 0 (POC Slice — First 5 Programs)** | `examples/money_cookbook/01`–`05` + shared `runtime/` (`GbMoney`, `MoneyRegistry`, `FxRateTable`, `MoneyAllocator`, `GbFormat`) | None (zero `load` directives; pure money runtime + golden `.out` files) | Self-contained banking/financial vertical slice |
| **Wave 1** | Remaining `examples/money_cookbook/06`–`09` + `examples/datetime_cookbook/` | Wave 0 runtime + `stdlib/finance.bas` | Loans, amortization, NPV/IRR, depreciation, dates |
| **Wave 2** | `stdlib/` leaf utilities (`accounting.bas`, `finance.bas`, `dates.bas`, `deposits.bas`, `lending.bas`) | Wave 0–1 runtime | Choke-point shared financial libraries |
| **Wave 3** | Domain cookbooks (`accounting_cookbook/`, `finio_cookbook/`, `xlsx_cookbook/`) | Wave 2 stdlib | Higher-level financial workflows |
| **Wave 4+** | Remaining `examples/`, `stdlib/` modules, and UI/server examples | Wave 0–3 | Full repository migration |

## 5. Wave 0 POC Slice — Selected First 5 Programs

All 5 programs are zero-dependency leaf programs with verified byte-exact native `.out` golden files:

| # | Program ID | Source Path | Golden Path | Lines | Target Java Class |
|---:|---|---|---|---:|---|
| 1 | `01_exact_by_construction` | `examples/money_cookbook/01_exact_by_construction.bas` | `examples/money_cookbook/01_exact_by_construction.out` | 60 | `com.citi.cosmos.gbasic.money.ExactByConstructionProgram` |
| 2 | `02_currencies` | `examples/money_cookbook/02_currencies.bas` | `examples/money_cookbook/02_currencies.out` | 45 | `com.citi.cosmos.gbasic.money.CurrenciesProgram` |
| 3 | `03_arithmetic_keeps_the_cents` | `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` | `examples/money_cookbook/03_arithmetic_keeps_the_cents.out` | 52 | `com.citi.cosmos.gbasic.money.ArithmeticKeepsTheCentsProgram` |
| 4 | `04_splitting_a_bill` | `examples/money_cookbook/04_splitting_a_bill.bas` | `examples/money_cookbook/04_splitting_a_bill.out` | 39 | `com.citi.cosmos.gbasic.money.SplittingABillProgram` |
| 5 | `05_converting_currency` | `examples/money_cookbook/05_converting_currency.bas` | `examples/money_cookbook/05_converting_currency.out` | 50 | `com.citi.cosmos.gbasic.money.ConvertingCurrencyProgram` |
