# Deep Behavioral Specification: `examples/xlsx_cookbook/07_recalc_after_an_edit.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/07_recalc_after_an_edit.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example07RecalcAfterAnEdit`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** Dependency-ordered worksheet recalculation (`wb.recalc(sheet)`), cached value persistence in worksheet XML, and circular reference detection without aborting healthy cells.
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/07_recalc_after_an_edit.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.cell(sheet, ref)`, `wb.set(sheet, ref, val)`, `wb.recalc(sheet)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`07_recalc_after_an_edit.bas:9-31`).
- **Parameters:** `args` (unused).
- **Globals / Environment:** Reads `examples/fixtures/xlsx/basic.xlsx`, sheets `"Ledger"` and `"Circular"`.
- **Exit code:** `0` on success.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx`:
  - Sheet `"Ledger"`:
    - `B2 = 1250.5`, `B3 = -99.25`
    - `B5`: `<f>SUM(B2:B3)</f><v>1151.25</v>`
    - `D7`: `<f>B5*2</f><v>2302.5</v>`
    - After `wb.set("Ledger", "B2", 1000)` and `wb.recalc("Ledger")`:
      - Topological order evaluates `B5` first (`1000 + (-99.25) = 900.75`), then `D7` (`900.75 * 2 = 1801.5`).
      - Both cached `<v>` elements are updated in `xl/worksheets/sheet1.xml`.
  - Sheet `"Circular"` (`xl/worksheets/sheet4.xml`):
    - `A1`: `<f>B1+1</f><v>0</v>` (in cycle `A1 <-> B1`)
    - `B1`: `<f>A1+1</f><v>0</v>` (in cycle `A1 <-> B1`)
    - `A2`: `<v>5</v>`
    - `B2`: `<f>A2*3</f><v>15</v>` (healthy, acyclic; evaluates to `15`, unchanged)
- **Result record returned by `wb.recalc(sheet)`:**
  - `evaluated` (long): count of non-circular formula cells evaluated (`2` for `"Ledger"`, `1` for `"Circular"`).
  - `changed` (long): count of evaluated cells whose new value differed from their previous cached value (`2` for `"Ledger"`, `0` for `"Circular"`).
  - `circular` (long): count of formula cells belonging to or depending on a circular dependency (`0` for `"Ledger"`, `2` for `"Circular"`).
  - `unsupported` (long): count of formula cells skipped due to unsupported functions (`0` here).

## 4. Precision, Date & Quirk Notes
- **Topological sort & cycle detection (`src/modules/xlsx.c:5467-5495`):**
  - 3-color DFS (`0` unvisited, `1` visiting, `2` visited).
  - If a dependency is in state `1` (currently on recursion stack) or already marked `circular`, the dependent cell is also marked `circular`.
  - Circular cells are skipped (not evaluated, counted in `circular`), while acyclic cells on the same sheet still evaluate normally.
- **Persistence:** `wb.recalc` writes updated cached `<v>` (and appropriate `t` attribute for string/bool/error) back into the sheet's XML part so subsequent `wb.cell(...)` and `wb.save(...)` see the recomputed values.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X07-R01` | `07_recalc_after_an_edit.bas:10-13` | Program entry | Opens `basic.xlsx`, prints description and initial values `B2=1250.5`, `B5=1151.25`, `D7=2302.5`. | Lines 1–2 of `07_recalc_after_an_edit.out`. |
| `X07-R02` | `07_recalc_after_an_edit.bas:16-24` | Always | Sets `"Ledger"` `B2 = 1000`, calls `r = wb.recalc("Ledger")`, prints counts (`evaluated=2 changed=2 circular=0`), updated values (`B2=1000 B5=900.75 D7=1801.5`), and explanation lines. | Lines 3–8 of `07_recalc_after_an_edit.out`. |
| `X07-R03` | `07_recalc_after_an_edit.bas:28-30` | Always | Calls `c = wb.recalc("Circular")`; detects cycle `A1 <-> B1` (`circular=2`) and evaluates healthy `B2` (`evaluated=1`). | Blank line + `Circular sheet: evaluated=1 circular=2`. |

## 6. External Calls & Error Propagation
- No `on error` handler. Unknown sheet raises `xlsx: no such sheet: <name>`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X07-V01` | `X07-R01..R03` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/07_recalc_after_an_edit.out` (10 lines, LF). |
| `X07-V02` | `X07-R02` | Call `wb.recalc("Ledger")` a second time with no edits | `evaluated=2`, `changed=0`, `circular=0`. |
| `X07-V03` | `X07-R03` | Edit `"Circular"` `A2 = 10`, then `wb.recalc("Circular")` | `evaluated=1`, `changed=1`, `circular=2`, and `wb.cell("Circular", "B2").value` becomes `30`. |
| `X07-V04` | `X07-R02` | Whole-workbook `wb.recalc()` | Evaluates across all sheets without error. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Line 12 note:** The comment in line 12 says "D7 sits ABOVE B5 in sheet order" (in `basic.xlsx` `D7` is on row 7 and `B5` on row 5, though the dependency graph handles any row order regardless). We preserve the exact printed string byte-for-byte.
