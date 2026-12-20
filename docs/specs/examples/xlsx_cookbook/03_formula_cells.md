# Deep Behavioral Specification: `examples/xlsx_cookbook/03_formula_cells.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/03_formula_cells.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example03FormulaCells`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** Reading formula text alongside cached values, on-demand formula evaluation (`wb.evaluate`), and distinguishing formula vs literal cells.
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/03_formula_cells.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.cell(sheet, ref)`, `wb.evaluate(sheet, ref)`, `is_unknown(val)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`03_formula_cells.bas:8-29`).
- **Parameters:** `args` (unused).
- **Globals / Environment:** Reads `examples/fixtures/xlsx/basic.xlsx`.
- **Exit code:** `0` on success.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx`, sheet `"Ledger"`.
  - `B2`: `<c r="B2" s="1"><v>1250.5</v></c>` (no `<f>`, `value = 1250.5`).
  - `B3`: `<c r="B3" s="1"><v>-99.25</v></c>`.
  - `B5`: `<c r="B5" s="1"><f>SUM(B2:B3)</f><v>1151.25</v></c>` (`formula = "SUM(B2:B3)"`, `value = 1151.25`, `kind = "number"`).

## 4. Precision, Date & Quirk Notes
- `wb.evaluate("Ledger", "B5")` parses and evaluates `SUM(B2:B3)` against the current sheet cells (`1250.5 + (-99.25) = 1151.25`) without mutating the workbook or its cached `<v>` value.
- A non-formula cell (`B2`) has `formula = unknown`; `not is_unknown(b2.formula)` evaluates to `false`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X03-R01` | `03_formula_cells.bas:9-14` | Program entry | Opens `basic.xlsx`, reads `b5 = wb.cell("Ledger", "B5")`, prints `formula`, `value`, `kind`. | `B5 formula      = SUM(B2:B3)` / `B5 cached value = 1151.25` / `B5 kind         = number` |
| `X03-R02` | `03_formula_cells.bas:17` | Always | Calls `wb.evaluate("Ledger", "B5")` to compute `SUM(B2:B3)` live without mutating workbook. | `B5 evaluated    = 1151.25` |
| `X03-R03` | `03_formula_cells.bas:21-24` | Always | Reads `b2 = wb.cell("Ledger", "B2")`, prints blank line, `not is_unknown(b2.formula)`, and `b2.value`. | Blank line / `B2 has a formula = false` / `B2 value         = 1250.5` |

## 6. External Calls & Error Propagation
- No `on error` handler. Evaluating an unknown sheet raises `xlsx: no such sheet: <name>`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X03-V01` | `X03-R01..R03` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/03_formula_cells.out` (7 lines, LF). |
| `X03-V02` | `X03-R02` | Modify `B2` to `2000` then call `wb.evaluate("Ledger", "B5")` | Returns `1900.75` while `wb.cell("Ledger", "B5").value` remains cached `1151.25` until recalc. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None. Comments on lines 1–6, 16, 19–20, 26–28 are documentation only.
