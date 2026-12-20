# Spec: `XlsxCrosssheetTest` (`examples/xlsx_crosssheet_test.bas`)

## 1. Identity & Role
- **Program name:** `XlsxCrosssheetTest`
- **Source path:** `examples/xlsx_crosssheet_test.bas` (60 lines)
- **Target Java class:** `org.gbasic.migration.examples.XlsxCrosssheetTest`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** Cross-sheet formula references (`'Rate Table'!B2`, whole-column ranges `A:B`, lookup/aggregate functions) and oracle comparison against LibreOffice-cached values
- **Callers:** CLI entry point (`program main(args)`), `tests/run_xlsx.sh` / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.open`, `xlsx.cell`, `xlsx.cells`, `xlsx.evaluate`, `xlsx.check`, `is_unknown`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_crosssheet_test.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_crosssheet_test.bas:34-60`)
- **Arguments:** `args` (read-only, unused)
- **Fixture path:** `"examples/fixtures/xlsx/crosssheet.xlsx"` (resolved relative to repo root / working directory)
- **Exit behavior:** Exits 0 after printing 38 lines to stdout.

## 3. Files, Keys & Record Layouts
- **Input file:** `examples/fixtures/xlsx/crosssheet.xlsx` (read-only).
  - Sheet 1: `'Rate Table'` — `A1:B4` (`East/10`, `North/20`, `South/30`, `West/40`) and `A6:C7` (`a/b/c`, `1/2/3`).
  - Sheet 2: `Calc` — `A1="South"`, plus 13 formula cells `A2:A14` referencing `'Rate Table'`.
- **Records consumed:**
  - `xlsx.cell(wb, sheet, ref)` -> `.value`
  - `xlsx.cells(wb, sheet)` -> list of cell records with `.ref`, `.formula`
  - `xlsx.check(wb, sheet)` -> `{ agree, disagree, volatile_skipped, unsupported, notes }`

## 4. Precision, Date & Quirk Notes
- **Quoted sheet names:** `'Rate Table'!B2` and `'Rate Table'!A1:B4` require unquoting single-quoted sheet names (with `''` -> `'` escaping).
- **Whole-column ranges:** `'Rate Table'!A:B`, `'Rate Table'!A:A`, `'Rate Table'!B:B` span rows `1..sheet.lastRow` (not 1,048,576 empty rows) for performance and exact semantics:
  - `COUNTA('Rate Table'!A:A)` = 6 (`East`, `North`, `South`, `West`, `a`, `1`).
  - `AVERAGE('Rate Table'!B:B)` = `(10 + 20 + 30 + 40 + 2) / 5 = 20.4` (skips string `"b"` in `B6`).
- **Lookup functions:**
  - `VLOOKUP(lookup, range, col_idx, [range_lookup=TRUE])`: exact match (`0`/`FALSE`) case-insensitive string equality; approximate match (`1`/`TRUE`, omitted) returns largest value `<= lookup` in ascending column (`VLOOKUP(25, 'Rate Table'!B1:B4, 1)` = `20`); missing exact match returns `#N/A`.
  - `HLOOKUP`, `MATCH(..., 0)`, `INDEX(range, row[, col])`, `ISNA(...)`, `IF(...)`, `SUMIF(...)`.
- **External workbook refs (`[4]CurveFetch!$D$8`):** Not present in `crosssheet.xlsx`, but per design (`:12-20`) external workbook references must be reported as unsupported/unavailable, never guessed.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XCS-R01` | `:35` | Open fixture | Open `examples/fixtures/xlsx/crosssheet.xlsx`. | Loaded workbook handle `wb`. |
| `XCS-R02` | `:37-40` | Loop `r` in `[1,2,3,4]` | Print header and read `'Rate Table'!A<r>` and `'Rate Table'!B<r>`. | Prints `== the referenced sheet ==` and 4 rows (`A1=East  B1=10` .. `A4=West  B4=40`). |
| `XCS-R03` | `:42-50` | Iterate `xlsx.cells(wb, "Calc")` | Skip cells where `is_unknown(c.formula)` (`A1="South"`). For each formula cell, print formula and `xlsx.evaluate(wb, "Calc", c.ref)`. | Prints `== every cross-sheet formula, computed by us ==` and 13 formula/value pairs (`20`, `100`, `30`, `20`, `20`, `2`, `4`, `30`, `20`, `6`, `20.4`, `30`, `missing`). |
| `XCS-R04` | `:52-59` | Sheet oracle check | Call `r = xlsx.check(wb, "Calc")` comparing computed vs LibreOffice cached values. | Prints `agree       = 13`, `disagree    = 0`, `unsupported = 0`. |

## 6. External Calls & Error Propagation
- Missing fixture file or missing sheet name raises an exception.
- `VLOOKUP` returning `#N/A` is a formula error value (not a Java exception), caught by `ISNA(...)` inside `A14`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XCS-V01` | `R01-R04` | `examples/fixtures/xlsx/crosssheet.xlsx` | Exact byte match against `examples/xlsx_crosssheet_test.out` (38 lines). |
| `XCS-V02` | `R03` | Evaluate `Calc!A14` (`IF(ISNA(VLOOKUP("Nowhere",...)),"missing","found")`) | Returns `"missing"`; direct `VLOOKUP("Nowhere",...)` returns `#N/A`. |
| `XCS-V03` | `R03` | Evaluate whole-column `AVERAGE('Rate Table'!B:B)` and `COUNTA('Rate Table'!A:A)` | Returns `20.4` and `6`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments `:1-32`, `:54-55` are documentation.
- **Risks:** `VLOOKUP` approximate match when lookup value is between sorted entries (`25` between `20` and `30` -> `20`), and `INDEX` with 2 args on a 1-column range (`INDEX('Rate Table'!B1:B4, 3)` -> `30`).
