# Spec: `Example14AReadableReport` (`examples/xlsx_cookbook/14_a_readable_report.bas`)

## 1. Identity & Role
- **Program name:** `Example14AReadableReport`
- **Source path:** `examples/xlsx_cookbook/14_a_readable_report.bas` (39 lines)
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example14AReadableReport`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** Styled XLSX report generation (bold, fill, number formats, column widths, freeze panes, auto-filter)
- **Callers:** CLI entry point (`program main(args)`), cookbook runner / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.new`, `wb.set`, `wb.set_formula`, `wb.column_widths`, `wb.freeze`, `wb.filter`, `wb.save`, `xlsx.open`, `back.cell`, `temp_file`, `delete`, `string`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_cookbook/14_a_readable_report.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_cookbook/14_a_readable_report.bas:9-39`)
- **Arguments:** `args` (read-only CLI argument list, unused)
- **Globals / Environment:** Temporary directory for `temp_file({ prefix: "invoices-" })`
- **Exit behavior:** Exits 0 after printing 4 lines to stdout and deleting the temporary `.xlsx` file (`:38`).

## 3. Files, Keys & Record Layouts
- **Temporary workbook file:** Created via `temp_file({ prefix: "invoices-" })` (`:31`), saved (`:32`), reopened (`:33`), deleted (`:38`).
- **Sheet:** `"Invoices"` (`:11`).
- **Sheet metadata mutated:**
  - `column_widths("Invoices", [22, 12, 14])` (`:27`): emits `<cols>` with custom widths for columns 1..3.
  - `freeze("Invoices", 1, 0)` (`:28`): emits `<sheetViews><sheetView><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/>...</sheetView></sheetViews>`.
  - `filter("Invoices", "A1:C4")` (`:29`): emits `<autoFilter ref="A1:C4"/>`.
- **Style options on `set`/`set_formula`:** `{ bold: boolean, fill: "RRGGBB"|"none", format: string }`.

## 4. Precision, Date & Quirk Notes
- **Formula without `recalc` (`:26`, `:34-37`):** `C5` is written with `set_formula("Invoices", "C5", "SUBTOTAL(109,C2:C4)", { format: usd, bold: true })` and `recalc()` is NOT called before `save()`. On read-back, `back.cell("Invoices", "C5")` has `kind = "number"` and `format = "#,##0.00 \"USD\""`.
- **Money formatting (`:10`, `:15-17`, `:22`):** `{USD}"1840.00"`, `{USD}"312.40"`, `{USD}"5096.75"` automatically acquire format `#,##0.00 "USD"` and numeric kind `"number"`.
- **Date formatting (`:15-17`, `:21`):** `{date}"2026-11-20"`, `{date}"2026-11-27"`, `{date}"2026-12-01"` acquire format `yyyy-mm-dd` and `kind = "date"`.
- **Header cell (`:13`):** `"Supplier"` with `{ bold: true, fill: "D9D9D9" }` keeps default format `"General"` and `kind = "text"`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `EX14-R01` | `:10-11` | Program init | Set `usd = "#,##0.00 \"USD\""`; create workbook with sheet `"Invoices"`. | Workbook with empty `"Invoices"` sheet. |
| `EX14-R02` | `:12-14` | Header loop (`i = 0..2`) | For `h` in `["Supplier", "Due", "Amount"]`, write `A1`, `B1`, `C1` with `{ bold: true, fill: "D9D9D9" }`. | Styled header cells with bold font and `FFD9D9D9` solid fill. |
| `EX14-R03` | `:15-23` | Data row loop (`i = 0..2`) | Write rows 2..4 (`n = i + 2`): supplier string in `A`, date in `B`, USD money in `C`. | 9 typed cells written with date/money styles. |
| `EX14-R04` | `:24` | Total label | Write `Invoices!B5 = "Total"` with `{ bold: true }`. | Bold text cell `B5`. |
| `EX14-R05` | `:26` | Subtotal formula | Write `Invoices!C5` formula `SUBTOTAL(109,C2:C4)` with `{ format: usd, bold: true }`. | Formula cell styled bold with USD number format. |
| `EX14-R06` | `:27-29` | Sheet layout metadata | Set column widths `[22, 12, 14]`, freeze `(1, 0)`, auto-filter `"A1:C4"`. | `<cols>`, `<sheetViews>` freeze pane, `<autoFilter>` serialized in `sheet1.xml`. |
| `EX14-R07` | `:31-33` | Save & reopen | Save to temp file `invoices-*`, reopen as `back`. | Persisted `.xlsx` parsed back into `back`. |
| `EX14-R08` | `:34-38` | Inspect 4 cells & cleanup | Loop `ref` in `["A1", "B2", "C3", "C5"]`, print `ref + "  " + c.kind + "  [" + c.format + "]"`; delete temp file. | Prints 4 lines matching `14_a_readable_report.out`; deletes temp file. |

## 6. External Calls & Error Propagation
- `set` / `set_formula` validate option keys (`format`, `bold`, `fill`), hex fill colors (6 hex digits or `"none"`), and sheet/ref validity, raising errors on invalid input.
- `column_widths`, `freeze`, `filter` validate sheet existence and positive/non-negative parameters.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `EX14-V01` | `R01-R08` | Default `main(new String[0])` | Exact byte match against `examples/xlsx_cookbook/14_a_readable_report.out` (4 lines); temp file deleted. |
| `EX14-V02` | `R02,R05,R06` | Inspect saved `xl/worksheets/sheet1.xml` & `xl/styles.xml` | Contains `<cols>` with widths 22/12/14, `<pane ySplit="1"...state="frozen"/>`, `<autoFilter ref="A1:C4"/>`, bold font, `FFD9D9D9` fill, and `SUBTOTAL(109,C2:C4)` evaluating to `7249.15` if recalculated. |
| `EX14-V03` | `R02` | Invalid fill color `"ZZZ"` or unknown option | Raises `IllegalArgumentException`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments `:1-7`, `:25` are documentation.
- **Risks:** Ensuring `styles.xml` allocates distinct `cellXfs` entries when combining `numFmtId`, `fontId` (bold), and `fillId` (`D9D9D9`), so `A1`, `B2`, `C3`, and `C5` each resolve to their exact number format code on reopen.
