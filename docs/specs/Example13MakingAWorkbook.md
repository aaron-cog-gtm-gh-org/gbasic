# Spec: `Example13MakingAWorkbook` (`examples/xlsx_cookbook/13_making_a_workbook.bas`)

## 1. Identity & Role
- **Program name:** `Example13MakingAWorkbook`
- **Source path:** `examples/xlsx_cookbook/13_making_a_workbook.bas` (37 lines)
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example13MakingAWorkbook`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** XLSX workbook creation, typed cell writing, formula recalculation, round-trip persistence
- **Callers:** CLI entry point (`program main(args)`), cookbook runner (`tests/run_xlsx.sh` / `GoldenTestSupport`)
- **Callees / Builtins:** `xlsx.new`, `wb.add_sheet`, `wb.set`, `wb.set_formula`, `wb.recalc`, `wb.save`, `xlsx.open`, `back.cell`, `back.sheets`, `temp_file`, `delete`, `string`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_cookbook/13_making_a_workbook.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_cookbook/13_making_a_workbook.bas:9-37`)
- **Arguments:** `args` (read-only CLI argument list, unused)
- **Globals / Environment:** Temporary directory for `temp_file({ prefix: "summary-" })`
- **Exit behavior:** Exits 0 after printing 6 lines to stdout and deleting the temporary `.xlsx` file (`examples/xlsx_cookbook/13_making_a_workbook.bas:36`)

## 3. Files, Keys & Record Layouts
- **Temporary workbook file:** Created via `temp_file({ prefix: "summary-" })` (`examples/xlsx_cookbook/13_making_a_workbook.bas:28`), written via `wb.save(string(out))` (`:29`), reopened via `xlsx.open(string(out))` (`:30`), and removed via `delete(out)` (`:36`).
- **Sheets created:**
  1. `"Summary"` (initial sheet via `xlsx.new("Summary")`, `:10`)
  2. `"Notes"` (added via `wb.add_sheet("Notes")`, `:11`)
- **Records consumed:**
  - `recalc()` result record: `{ evaluated: long, changed: long, circular: long, unsupported: long }` (`:25-26`)
  - `cell(sheet, ref)` result record: `{ ref: string, kind: string, value: any, style: long, format: string, formula: string|unknown }` (`:32-33`)

## 4. Precision, Date & Quirk Notes
- **Date serialization (`:16`, `:19`):** `{date}"2026-11-13"` and `{date}"2026-11-20"` are written as Excel 1900-epoch serial numbers (days since `1899-12-30` due to Lotus 1-2-3 leap-year bug) with number format `"yyyy-mm-dd"`. On read-back, cells whose format classifies as `XF_DATE` produce `kind = "date"` and ISO `YYYY-MM-DD` display text (`2026-11-13`).
- **Money serialization (`:18`, `:21`):** `{USD}"18240.50"` and `{USD}"17911.00"` are written as numeric values (`18240.5`, `17911`) with default currency number format `#,##0.00 "USD"`. On read-back, `kind = "number"` and `value = 18240.5` (trailing fractional zero trimmed per gBASIC double/number display).
- **Percent format (`:22`):** `0.031` with `{ format: "0.0%" }` classifies as `XF_PERCENT`; read-back produces `kind = "percent"`, `value = 0.031`, `format = "0.0%"`.
- **Formula evaluation (`:23`, `:25`):** `SUM(B2:B3)` evaluates `412 + 398 = 810` (exact integer `810`), updating the cached value (`r.changed = 1`). Default format is `"General"`.
- **Array stringification (`:35`):** `string(back.sheets())` renders JSON-style compact list `["Summary","Notes"]` (via `GbPrint.format`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `EX13-R01` | `:10-11` | Program start | Create workbook with sheet `"Summary"`, add sheet `"Notes"`. | Two sheets in order: `["Summary", "Notes"]`. |
| `EX13-R02` | `:13-15` | Header writes | Set `Summary!A1="Week"`, `B1="Counted"`, `C1="Value"`. | String cells stored in `Summary`. |
| `EX13-R03` | `:16-21` | Typed row writes | Write row 2 (`2026-11-13`, `412`, `USD 18240.50`) and row 3 (`2026-11-20`, `398`, `USD 17911.00`). | Date cells get format `yyyy-mm-dd`; Money cells get format `#,##0.00 "USD"`; integer cells get `General`. |
| `EX13-R04` | `:22` | Custom format option | Write `Summary!D2 = 0.031` with `{ format: "0.0%" }`. | Cell `D2` carries custom format `"0.0%"` (`kind = "percent"` on read-back). |
| `EX13-R05` | `:23-24` | Formula & notes | Set `Summary!B4` formula `SUM(B2:B3)`; set `Notes!A1 = "Counted by the Tuesday team"`. | Formula cell created without prior cached value; note stored in `Notes`. |
| `EX13-R06` | `:25-26` | Workbook recalculation | Call `wb.recalc()`; evaluates `SUM(B2:B3) = 810`, changing 1 cell. | Prints `formulas filled in: 1`. |
| `EX13-R07` | `:28-30` | Save and reopen | Allocate temp file `summary-*`, save ZIP/OOXML workbook, reopen from disk. | Reopened workbook `back` contains persisted sheets, styles, values, and cached formula result. |
| `EX13-R08` | `:31-34` | Inspect 4 cells | Loop `ref` in `["A2", "B4", "C2", "D2"]`; read `back.cell("Summary", ref)`. | Prints 4 lines: `A2  date  2026-11-13  [yyyy-mm-dd]`, `B4  number  810  [General]`, `C2  number  18240.5  [#,##0.00 "USD"]`, `D2  percent  0.031  [0.0%]`. |
| `EX13-R09` | `:35-36` | Sheet list & cleanup | Print sheet names; delete temporary file `out`. | Prints `sheets: ["Summary","Notes"]`; temp file removed from filesystem. |

## 6. External Calls & Error Propagation
- All `xlsx.*` operations raise runtime exceptions on invalid sheet names, invalid cell references, invalid options, or I/O failures.
- No error trapping (`try`/`catch`) is present in the source; any I/O or format error propagates out of `main`.
- Temp file deletion (`:36`) must clean up the created file on normal completion (and in Java, `finally` cleanup ensures no leaked temp files on error).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `EX13-V01` | `R01-R09` | Default `main(new String[0])` | Exact byte match against `examples/xlsx_cookbook/13_making_a_workbook.out` (6 lines); no leftover temp file. |
| `EX13-V02` | `R03,R04,R06,R08` | Inspect persisted workbook before deletion | `Summary!B4` cached value is `810`; `Summary!A2` serial is `46339` (`2026-11-13`); `Notes!A1` is `"Counted by the Tuesday team"`. |
| `EX13-V03` | `R01,R05` | Error path: invalid sheet name or duplicate sheet name | Raises `IllegalArgumentException` with diagnostic message. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments at `:1-7` are documentation only.
- **Risks:** Excel serial date off-by-one if Lotus 1-2-3 1900 leap-day adjustment is omitted (`1899-12-30` base must be used for dates >= `1900-03-01`).
