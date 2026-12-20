# Deep Behavioral Specification: `examples/xlsx_cookbook/05_what_writing_refuses.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/05_what_writing_refuses.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example05WhatWritingRefuses`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** Deliberate refusal semantics and error messages for `wb.set` and `wb.cells` under `on error goto next`.
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/05_what_writing_refuses.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.set(sheet, ref, value)`, `wb.cells(sheet)`, `on error goto next`, `error.message`, `error.clear()`, `print`, `GbDuration` (`2 months`). No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`05_what_writing_refuses.bas:7-35`).
- **Parameters:** `args` (unused).
- **Globals / Environment:** Reads `examples/fixtures/xlsx/basic.xlsx`.
- **Exit code:** `0` (all 3 errors are trapped via `on error goto next` and cleared).

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx`.
  - `"Ledger"` cell `B5`: formula cell (`<f>SUM(B2:B3)</f><v>1151.25</v>`).
  - `"Ledger"` cell `Z99`: does not exist yet (would be created if value were valid, but `2 months` is rejected before writing).
  - `"No Such Sheet"`: not in `xl/workbook.xml`.

## 4. Precision, Date & Quirk Notes
- **Exact refusal messages (`src/modules/xlsx.c`):**
  1. Formula overwrite (`xlsx.c:6965`):
     `xlsx.set: refusing to overwrite a formula cell; the formula would recalculate and revert the value`
  2. Calendar duration (`xlsx.c:6207` + `6999`):
     `xlsx.set: a duration of months or years has no length in days, so no cell can hold it`
  3. Unknown sheet (`xlsx.c:6575`):
     `xlsx: no such sheet: No Such Sheet`
- **Error trapping:** In gBASIC, `on error goto next` catches the error from the failing statement, populates `error.message`, and continues at the next statement; `error.clear()` resets the error state. In Java, each protected call is wrapped in a `try { ... } catch (XlsxException e)` block that captures `e.getMessage()`.
- **No partial mutation on refusal:** Refused `wb.set` calls must not mutate the sheet XML (in particular, `Z99` must not be created when `2 months` is refused, and `B5` must retain its formula).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X05-R01` | `05_what_writing_refuses.bas:8-10` | Program entry | Opens `basic.xlsx` and enables `on error goto next`. | Workbook ready. |
| `X05-R02` | `05_what_writing_refuses.bas:16-18` | `wb.set("Ledger", "B5", 1)` on a cell containing `<f>` | Refuses write; sets `error.message`; clears error. `B5` remains unchanged. | `overwrite a formula cell: xlsx.set: refusing to overwrite a formula cell; the formula would recalculate and revert the value` |
| `X05-R03` | `05_what_writing_refuses.bas:25-27` | `wb.set("Ledger", "Z99", 2 months)` where duration has non-zero `months` or `years` | Refuses write; sets `error.message`; clears error. `Z99` is not created. | `a value no cell holds:    xlsx.set: a duration of months or years has no length in days, so no cell can hold it` |
| `X05-R04` | `05_what_writing_refuses.bas:32-34` | `wb.cells("No Such Sheet")` where sheet name is absent from `xl/workbook.xml` | Refuses read; sets `error.message`; clears error. | `unknown sheet:            xlsx: no such sheet: No Such Sheet` |

## 6. External Calls & Error Propagation
- All 3 `xlsx` calls intentionally raise `XlsxException`, caught locally and printed with aligned label prefixes.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X05-V01` | `X05-R01..R04` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/05_what_writing_refuses.out` (3 lines, LF). |
| `X05-V02` | `X05-R02` | Inspect `wb.cell("Ledger", "B5")` after refused `set` | Formula `SUM(B2:B3)` and cached value `1151.25` remain intact. |
| `X05-V03` | `X05-R03` | `wb.set("Ledger", "Z99", new GbDuration(1, 0, 0, 0, 0, 0, 0))` (1 year) vs `new GbDuration(0, 0, 0, 1, 12, 0, 0)` (exact duration) | `1 year` refused with same message; `1 day 12 hours` succeeds (serial `1.5`) and creates `Z99`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Macro sheet edge case:** As noted in line 29–31 comment and `xlsx.c:6581`, a sheet listed in `xl/workbook.xml` with no worksheet part returns an empty cell list rather than `"no such sheet"`.
