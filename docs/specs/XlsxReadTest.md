# Spec: `XlsxReadTest` (`examples/xlsx_read_test.bas`)

## 1. Identity & Role
- **Program name:** `XlsxReadTest`
- **Source path:** `examples/xlsx_read_test.bas` (69 lines)
- **Target Java class:** `org.gbasic.migration.examples.XlsxReadTest`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** XLSX ZIP container retention, part tree inspection (`parts`, `part`), sparse cell reading (`dims`, `cells`, `cell`), `r:id`-based sheet resolution, and workbook handle reference semantics
- **Callers:** CLI entry point (`program main(args)`), `tests/run_xlsx.sh` / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.open`, `type`, `xlsx.sheets`, `join`, `xlsx.parts`, `xlsx.part`, `is_unknown`, `xlsx.dims`, `xlsx.cells`, `count`, `xlsx.cell`, `string`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_read_test.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_read_test.bas:17-69`)
- **Arguments:** `args` (read-only, unused)
- **Fixture path:** `"examples/fixtures/xlsx/basic.xlsx"`
- **Exit behavior:** Exits 0 after printing 45 lines to stdout.

## 3. Files, Keys & Record Layouts
- **Input file:** `examples/fixtures/xlsx/basic.xlsx` (read-only, 11 ZIP parts).
  - Sheets: `Ledger`, `Notes & Refs`, `Formulas`, `Circular`.
  - Unmodelled vendor part: `xl/customData/vendor.xml` (125 bytes, retained verbatim).
- **Records consumed:**
  - `xlsx.parts(wb)` -> list of `{ name: string, bytes: long, modelled: boolean }` in ZIP entry order.
  - `xlsx.part(wb, name)` -> UTF-8 string of part bytes, or `unknown` if absent.
  - `xlsx.dims(wb, sheet)` -> `{ cells: boolean, first_row: long, last_row: long, first_col: long, last_col: long }` (rows 1-based, cols 0-based).
  - `xlsx.cells(wb, sheet)` / `xlsx.cell(wb, sheet, ref)` -> `{ ref, kind, style, formula, value, format }`.

## 4. Precision, Date & Quirk Notes
- **`type(wb)` (`:19`):** Returns `"workbook"`.
- **`modelled` flag timing (`:27-29`):** Right after `xlsx.open`, ONLY `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, and `xl/sharedStrings.xml` have `modelled = true`. `xl/styles.xml` and `xl/worksheets/sheet*.xml` are parsed lazily on first cell/dims access, so at `:27` they are `modelled = false`.
- **0-based columns in `dims` (`:39`):** `Ledger` cells span `A1`..`D7`, producing `first_row=1, last_row=7, first_col=0, last_col=3` (`used rows 1-7, cols 0-3`).
- **Sparse cells (`:40-47`):** Only present `<c>` elements are returned (12 cells on `Ledger`; row 4 and col C are absent, not blank). Includes shared strings with `&` XML entity (`Opening & carry`) and UTF-8 (`café`), inline string (`Total`), formula+cached (`B5`, `D7`), date serial (`A6` -> `2023-03-15`), boolean (`B6` -> `true`), error (`A7` -> `#DIV/0!`).
- **Reference semantics (`:66-68`):** Assigning `other = wb` aliases the same workbook handle (`other == wb` is `true`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XRT-R01` | `:18-20` | Open & header | Open `basic.xlsx`; print `type(wb)` and `join(xlsx.sheets(wb), " | ")`. | Prints `handle kind = workbook` and `sheets      = Ledger | Notes & Refs | Formulas | Circular`. |
| `XRT-R02` | `:22-29` | Inspect part tree | Loop `p` in `xlsx.parts(wb)`; print name, byte length, `modelled`. | Prints 11 part lines matching `xlsx_read_test.out:5-15`. |
| `XRT-R03` | `:31-34` | Raw part read & absent part | Print `xlsx.part(wb, "xl/customData/vendor.xml")` and `is_unknown(xlsx.part(wb, "xl/nope.xml"))`. | Prints raw vendor XML verbatim and `absent part = true`. |
| `XRT-R04` | `:36-47` | Sparse sheet dims & cells | Call `dims` and `cells` on `"Ledger"`; for each cell, print `ref`, `kind`, `style`, `formula` (or `"-"` if unknown), `value`. | Prints `used rows 1-7, cols 0-3`, `cell count  = 12`, and 12 cell lines. |
| `XRT-R05` | `:49-55` | Formula cell dual state | Read `b5 = xlsx.cell(wb, "Ledger", "B5")`. | Prints `formula = SUM(B2:B3)` and `cached  = 1151.25`. |
| `XRT-R06` | `:57-63` | `r:id` sheet resolution | Iterate `xlsx.cells(wb, "Notes & Refs")`. | Prints `  A1 = second sheet`. |
| `XRT-R07` | `:65-68` | Handle identity | `other = wb`; print `other == wb`. | Prints `same handle = true`. |

## 6. External Calls & Error Propagation
- Missing workbook file raises an I/O exception; missing sheet name raises `IllegalArgumentException`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XRT-V01` | `R01-R07` | `examples/fixtures/xlsx/basic.xlsx` | Exact byte match against `examples/xlsx_read_test.out` (45 lines). |
| `XRT-V02` | `R02,R03` | Verify `xl/customData/vendor.xml` survives `save()` + `open()` | Reopened workbook still has identical 125-byte `xl/customData/vendor.xml`. |
| `XRT-V03` | `R04` | `xlsx.cell(wb, "Ledger", "C4")` (absent sparse cell) | Returns `null` / `GbPrint.Missing.UNKNOWN`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Risks:** Preserving ZIP entry order in `parts` (`LinkedHashMap<String, Part>`) and keeping `xl/styles.xml` and worksheet parts `modelled = false` until lazily parsed.
