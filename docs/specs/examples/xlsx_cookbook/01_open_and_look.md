# Deep Behavioral Specification: `examples/xlsx_cookbook/01_open_and_look.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/01_open_and_look.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example01OpenAndLook`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** XLSX workbook inspection (sheet listing, used-range dimensions, ZIP part inventory and lazy `modelled` tracking)
- **Callers:** Standalone CLI program (`program main(args)`), invoked by `tests/run_xlsx_cookbook.sh` / golden oracle `examples/xlsx_cookbook/01_open_and_look.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.sheets()`, `wb.dims(sheet)`, `wb.parts()`, `join(array, sep)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`01_open_and_look.bas:6-27`).
- **Parameters:** `args` (CLI argument array, unused).
- **Globals / Environment:** Reads relative path `examples/fixtures/xlsx/basic.xlsx` from repository root (working directory).
- **Exit code:** `0` on success; non-zero runtime error if fixture file is missing, unreadable, not a valid ZIP, or sheet `"Ledger"` is absent.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx` (ZIP container with 11 OOXML parts in archive order).
- **Workbook handle (`wb`):** Mutable handle referencing retained ZIP parts (`name`, `bytes`, `modelled`).
  - On `xlsx.open(...)`, the reader parses `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, and `xl/sharedStrings.xml`, marking those 3 parts `modelled = true`.
  - `xl/styles.xml` and worksheet parts are parsed lazily; calling `wb.dims("Ledger")` parses `xl/worksheets/sheet1.xml`, flipping its `modelled` flag to `true`, while `xl/styles.xml`, `sheet2.xml`, `sheet3.xml`, `sheet4.xml`, `[Content_Types].xml`, `_rels/.rels`, and `xl/customData/vendor.xml` remain `modelled = false`.
- **Record returned by `wb.dims("Ledger")`:**
  - `first_row`: 1-based integer (`1`)
  - `last_row`: 1-based integer (`7`)
  - `first_col`: 0-based integer (`0`, column A)
  - `last_col`: 0-based integer (`3`, column D)
- **Records returned by `wb.parts()`:** ordered array preserving ZIP entry order, each record having:
  - `name` (String): ZIP entry path
  - `bytes` (exact integer): uncompressed byte length
  - `modelled` (boolean): whether any reader operation has parsed this part

## 4. Precision, Date & Quirk Notes
- **Row/Column indexing bases:** Rows are 1-based (Excel row numbers); columns are 0-based (`A=0, B=1, C=2, D=3`).
- **Lazy `modelled` flag:** Order of operations matters! `wb.parts()` is called *after* `wb.dims("Ledger")`, so `xl/worksheets/sheet1.xml` reports `modelled=true` while `xl/styles.xml` and `sheet2..4.xml` report `modelled=false`.
- **String concatenation:** `+` with exact integers and booleans renders integers without decimals (`1`, `1224`) and booleans as lowercase `true`/`false`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X01-R01` | `01_open_and_look.bas:7` | Program entry | Opens `examples/fixtures/xlsx/basic.xlsx` as workbook handle `wb`; parses `xl/workbook.xml`, `xl/_rels/workbook.xml.rels`, `xl/sharedStrings.xml` (`modelled=true`). | Handle `wb` ready; throws runtime error if file missing/corrupt. |
| `X01-R02` | `01_open_and_look.bas:9` | Always | Calls `wb.sheets()` returning sheet names in workbook declaration order, joins with `", "`. | `sheets: Ledger, Notes & Refs, Formulas, Circular` |
| `X01-R03` | `01_open_and_look.bas:16-17` | Always | Calls `wb.dims("Ledger")`, parsing `xl/worksheets/sheet1.xml` (`modelled=true`), computing min/max populated row (1-based) and column (0-based). | `Ledger rows 1-7, cols 0-3` |
| `X01-R04` | `01_open_and_look.bas:22-26` | Loop over `wb.parts()` (11 entries) | Prints blank line, header line, then for each ZIP part in archive order formats `"  " + p.name + " bytes=" + p.bytes + " modelled=" + p.modelled`. | Blank line, header, and 11 part lines matching `01_open_and_look.out:4-15`. |

## 6. External Calls & Error Propagation
- No `on error` handler; any error in `xlsx.open` (missing file / malformed ZIP) or `wb.dims` (unknown sheet) propagates as an unhandled runtime error.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X01-V01` | `X01-R01..R04` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/01_open_and_look.out` (15 lines, LF). |
| `X01-V02` | `X01-R01` | Missing workbook path | Throws runtime error (`xlsx.open`). |
| `X01-V03` | `X01-R03` | `wb.dims("No Such Sheet")` | Throws runtime error `xlsx: no such sheet: No Such Sheet`. |
| `X01-V04` | `X01-R03` | `wb.dims` on an empty sheet | Returns `{first_row: 0, last_row: 0, first_col: 0, last_col: 0}` (or empty bounds). |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments on lines 1–4, 11–15, 19–21 are documentation only.
- **Path resolution:** Relative path `"examples/fixtures/xlsx/basic.xlsx"` resolves against the repository root (in Maven tests, `gbasic.repo.root` or current working directory).
