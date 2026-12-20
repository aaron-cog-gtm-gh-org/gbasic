# Spec: `XlsxMacroSheetTest` (`examples/xlsx_macro_sheet_test.bas`)

## 1. Identity & Role
- **Program name:** `XlsxMacroSheetTest`
- **Source path:** `examples/xlsx_macro_sheet_test.bas` (68 lines)
- **Target Java class:** `org.gbasic.migration.examples.XlsxMacroSheetTest`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** Partless VBA/macro sheets (`r:id=""`) reading as empty sheets while preserving exact sheet names (including trailing spaces) and unaffected sibling sheets
- **Callers:** CLI entry point (`program main(args)`), `tests/run_xlsx.sh` / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.open`, `xlsx.sheets`, `xlsx.cells`, `xlsx.cell`, `xlsx.evaluate`, `xlsx.dims`, `xlsx.check`, `xlsx.recalc`, `count`, `contains`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_macro_sheet_test.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_macro_sheet_test.bas:18-68`)
- **Arguments:** `args` (read-only, unused)
- **Fixture path:** `"examples/fixtures/xlsx/macro_sheet.xlsx"`
- **Exit behavior:** Exits 0 after printing 31 lines to stdout.

## 3. Files, Keys & Record Layouts
- **Input file:** `examples/fixtures/xlsx/macro_sheet.xlsx` (read-only).
  - Sheets declared in `xl/workbook.xml`:
    1. `"Data"` -> `xl/worksheets/sheet1.xml` (3 cells: `A1=3`, `A2=4`, `B1=A1+A2` cached `7`)
    2. `"Module1"` -> partless (`r:id=""` or no relationship target)
    3. `"VBACode "` -> partless (note trailing space!)
    4. `"After"` -> `xl/worksheets/sheet2.xml` (1 cell: `A1="reached"` inline string)

## 4. Precision, Date & Quirk Notes
- **Partless sheets (`:14-16`, `:39-48`):** A `<sheet>` entry in `xl/workbook.xml` whose `r:id` is empty or missing from `xl/_rels/workbook.xml.rels` is still listed in `xlsx.sheets(wb)`. Read operations treat it as an empty sheet:
  - `xlsx.cells(wb, "Module1")` -> `[]` (count `0`)
  - `xlsx.cell(wb, "Module1", "A1")` -> `unknown` (`GbPrint.Missing.UNKNOWN`)
  - `xlsx.evaluate(wb, "Module1", "A1")` -> `unknown`
  - `xlsx.dims(wb, "Module1")` -> `{ cells: false, first_row: 0, last_row: 0, first_col: 0, last_col: 0 }`
  - `xlsx.check(wb, "Module1")` -> `{ agree: 0, disagree: 0, volatile_skipped: 0, unsupported: 0, notes: [] }`
  - `xlsx.recalc(wb, "Module1")` -> `{ evaluated: 0, changed: 0, circular: 0, unsupported: 0 }`
- **Exact sheet-name matching (`:51-54`):** Trailing whitespace in `"VBACode "` is significant; names are never trimmed.
- **Write refusal on partless sheets (`:14-16`):** Calling `xlsx.set` / `xlsx.set_formula` on a partless sheet must raise an error explaining that the sheet has no worksheet part.
- **Absent sheet names (`:57-61`):** Querying a name not in `xlsx.sheets(wb)` (e.g., `"Nope"`) raises `"xlsx: no such sheet: Nope"`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMS-R01` | `:19` | Open fixture | Open `examples/fixtures/xlsx/macro_sheet.xlsx`. | Workbook with 4 sheets (2 real, 2 partless). |
| `XMS-R02` | `:21-24` | List sheets | Loop `s` in `xlsx.sheets(wb)` printing `"  [" + s + "]"`. | Prints `[Data]`, `[Module1]`, `[VBACode ]`, `[After]`. |
| `XMS-R03` | `:26-36` | Sum cells across all sheets | Loop `s` in `xlsx.sheets(wb)`, count `xlsx.cells(wb, s)`, accumulate `total`. | Prints `Data -> 3 cells`, `Module1 -> 0 cells`, `VBACode  -> 0 cells`, `After -> 1 cells`, `total cells across every sheet = 4`. |
| `XMS-R04` | `:38-48` | Query partless `"Module1"` | Call `cells`, `cell("A1")`, `evaluate("A1")`, `dims`, `check`, `recalc`. | Prints `0`, `unknown`, `unknown`, `false`, `agree 0, disagree 0`, `evaluated 0, changed 0`. |
| `XMS-R05` | `:50-54` | Trailing space sheet | Call `count(xlsx.cells(wb, "VBACode "))`. | Prints `cells in [VBACode ] = 0`. |
| `XMS-R06` | `:56-61` | Absent sheet check | Call `contains(xlsx.sheets(wb), "Nope")`. | Prints `sheet [Nope] present = false`. |
| `XMS-R07` | `:63-67` | Real sheets intact | Inspect `Data!B1` formula/evaluation and `After!A1` value. | Prints `A1+A2`, `7`, `reached`. |

## 6. External Calls & Error Propagation
- `xlsx.set` on `"Module1"` or `xlsx.cells` on `"Nope"` raises `IllegalArgumentException` (covered in branch tests).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMS-V01` | `R01-R07` | `examples/fixtures/xlsx/macro_sheet.xlsx` | Exact byte match against `examples/xlsx_macro_sheet_test.out` (31 lines). |
| `XMS-V02` | `R04` | `wb.set("Module1", "A1", 1)` | Raises `IllegalArgumentException` mentioning no worksheet part / macro or module sheet. |
| `XMS-V03` | `R06` | `wb.cells("Nope")` | Raises `IllegalArgumentException` `"xlsx: no such sheet: Nope"`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Risks:** Ensuring `sheet.name` is never `.trim()`med when reading `<sheet name="..."/>` from `xl/workbook.xml`.
