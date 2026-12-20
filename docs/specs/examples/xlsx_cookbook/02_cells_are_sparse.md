# Deep Behavioral Specification: `examples/xlsx_cookbook/02_cells_are_sparse.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/02_cells_are_sparse.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example02CellsAreSparse`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** Sparse worksheet cell enumeration, cell kind/value/formula decoding (shared strings, inline strings, numbers, Excel serial dates via styles, booleans, error values), and absent-cell lookup.
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/02_cells_are_sparse.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.cells(sheet)`, `wb.cell(sheet, ref)`, `count(array)`, `is_unknown(val)`, `string(val)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`02_cells_are_sparse.bas:8-32`).
- **Parameters:** `args` (unused).
- **Globals / Environment:** Reads `examples/fixtures/xlsx/basic.xlsx`.
- **Exit code:** `0` on success.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx`, sheet `"Ledger"` (`xl/worksheets/sheet1.xml`), referencing `xl/sharedStrings.xml` and `xl/styles.xml`.
- **Cell record returned by `wb.cells(sheet)` / `wb.cell(sheet, ref)`:**
  - `ref` (String): A1-style reference (e.g. `"A1"`, `"D7"`).
  - `kind` (String): one of `"text"`, `"number"`, `"boolean"`, `"error"`, `"date"`, `"datetime"`, `"time"`, `"duration"`, `"empty"`.
  - `value` (Object): decoded gBASIC value:
    - `"text"` -> `String` (shared string index `t="s"` resolved via `xl/sharedStrings.xml`, or `t="inlineStr"` `<is><t>`, or `t="str"` `<v>`).
    - `"number"` -> numeric value (`1250.5`, `-99.25`, `1151.25`, `2302.5`).
    - `"date"` -> `LocalDate` / `GbDateTime` decoded from Excel serial + `xl/styles.xml` number format (`s="2"` -> `numFmtId="14"` date format; serial `45000` in 1900 system = `2023-03-15`).
    - `"boolean"` -> `Boolean` (`t="b"`, `"1"` -> `true`, `"0"` -> `false`).
    - `"error"` -> `String` (`t="e"`, e.g. `"#DIV/0!"`).
  - `formula` (String or `unknown`): `<f>` element text if present, else `unknown`.
  - `serial` (Double or `unknown`): raw serial number when cell is date/time/duration.
  - `format` (String or `unknown`): number format code from `xl/styles.xml`.
- **Absent cell:** `wb.cell(sheet, ref)` returns `unknown` (`GbPrint.Missing.UNKNOWN` / `null`) when no `<c>` exists at `ref`.

## 4. Precision, Date & Quirk Notes
- **Excel 1900 date serial epoch:** Serial `45000` maps to `2023-03-15` (accounting for Excel's phantom 1900-02-29 leap day: epoch `1899-12-30` for serials > 60).
- **UTF-8 text:** Cell `A3` contains `"café"` (UTF-8 `U+00E9`), and `A2` contains XML-escaped `"Opening &amp; carry"` -> `"Opening & carry"`.
- **Error cells are values:** `A7` (`t="e"`, `<v>#DIV/0!</v>`) is read as `kind="error"`, `value="#DIV/0!"`, NOT thrown as an exception.
- **Number formatting:** `string(c.value)` prints doubles cleanly without trailing `.0` (`1250.5`, `-99.25`, `1151.25`, `2302.5`).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X02-R01` | `02_cells_are_sparse.bas:9-13` | Program entry | Opens `basic.xlsx`, calls `wb.cells("Ledger")` returning 12 populated cells in document order. | `stored cells: 12` followed by blank line. |
| `X02-R02` | `02_cells_are_sparse.bas:15-16` | For each cell `c` in `cells` | Starts `line = "  " + c.ref + " kind=" + c.kind`. | Prefix of each cell line. |
| `X02-R03` | `02_cells_are_sparse.bas:17-19` | `not is_unknown(c.formula)` (true for `B5`, `D7`; false for other 10 cells) | Appends `" formula=" + c.formula` to `line`. | Includes `formula=SUM(B2:B3)` for `B5` and `formula=B5*2` for `D7`. |
| `X02-R04` | `02_cells_are_sparse.bas:20` | For each cell `c` | Prints `line + " value=" + string(c.value)`. | 12 cell lines matching `02_cells_are_sparse.out:3-14`. |
| `X02-R05` | `02_cells_are_sparse.bas:28-31` | Always | Looks up absent cells `wb.cell("Ledger", "C2")` and `wb.cell("Ledger", "A4")`; tests `not is_unknown(...)`. | Blank line, explanation line, `  C2 present = false`, `  A4 present = false`. |

## 6. External Calls & Error Propagation
- No `on error` handler. Invalid workbook path or missing sheet throws runtime error.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X02-V01` | `X02-R01..R05` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/02_cells_are_sparse.out` (18 lines, UTF-8, LF). |
| `X02-V02` | `X02-R05` | `wb.cell("Ledger", "A1")` vs `wb.cell("Ledger", "C2")` | `"A1"` present (`kind="text"`, `value="Account"`); `"C2"` absent (`null`/`unknown`). |
| `X02-V03` | `X02-R03` | Formula vs non-formula cell | `B5` has `formula="SUM(B2:B3)"`; `B2` has `formula=null`/`unknown`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments on lines 1–6, 23–27 are explanatory.
- **Locale safety:** UTF-8 encoding must be forced so `"café"` outputs identical bytes regardless of JVM default charset.
