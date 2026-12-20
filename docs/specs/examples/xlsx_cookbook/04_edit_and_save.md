# Deep Behavioral Specification: `examples/xlsx_cookbook/04_edit_and_save.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/04_edit_and_save.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example04EditAndSave`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** In-memory cell mutation (`wb.set`), deterministic ZIP serialization (`wb.save`), round-trip verification (`xlsx.open`), unmodelled part preservation (`wb.part`), and temporary file cleanup.
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/04_edit_and_save.out`.
- **Callees / Builtins:** `xlsx.open`, `wb.cell(sheet, ref)`, `wb.set(sheet, ref, val)`, `wb.save(path)`, `wb.part(name)`, `wb.sheets()`, `is_unknown(val)`, `join(arr, sep)`, `exists(file)`, `delete(file)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`04_edit_and_save.bas:9-45`).
- **Parameters:** `args` (unused).
- **Side effects:** Writes temporary file `examples/tmp_cookbook_edit.xlsx` (resolved relative to repo root), re-opens it, and deletes it before exiting.
- **Exit code:** `0` on success.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx` (11 ZIP parts, including unmodelled `xl/customData/vendor.xml`).
- **Output file:** `examples/tmp_cookbook_edit.xlsx` (deleted at end of run).
- **Cell serialization in `wb.set` (`src/modules/xlsx.c:6969-7066`):**
  - Numeric value (`B2 = 9999.99`): removes `t` attribute, keeps existing `s="1"`, writes `<v>9999.99</v>`.
  - String value (`A1 = "Renamed"`): sets `t="inlineStr"`, writes `<is><t>Renamed</t></is>` (does not mutate `xl/sharedStrings.xml`).
  - Boolean value (`B6 = false`): sets `t="b"`, writes `<v>0</v>`.
  - Re-serializes only `xl/worksheets/sheet1.xml` (compact XML with `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>\n` and no trailing newline); all other 10 ZIP parts are kept verbatim byte-for-byte.
- **Deterministic ZIP container (`src/modules/xlsx.c:1161-1279`):**
  - Version needed / made by = `20`, flags = `0`, fixed DOS time `0x0000`, fixed DOS date `0x0021` (1980-01-01), no extra fields, no data descriptor.
  - Raw DEFLATE (`Z_DEFAULT_COMPRESSION`, nowrap), falling back to STORED (`method = 0`) if compressed length >= uncompressed length.
  - Produces `4049` bytes for this exact edit on `basic.xlsx`.

## 4. Precision, Date & Quirk Notes
- **Byte-exact deterministic output:** Golden line 2 is `wrote 4049 bytes`. Matching gBASIC's exact XML formatting and deterministic ZIP writer (version 20, no extra fields, fixed 1980-01-01 timestamp, zlib default raw deflate) preserves both byte-determinism across runs and the exact `4049` byte count.
- **Cleanup branch:** `if exists(tmp) then delete(tmp) end if` ensures no leftover `examples/tmp_cookbook_edit.xlsx` remains on disk.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X04-R01` | `04_edit_and_save.bas:10-13` | Program entry | Sets `out = "examples/tmp_cookbook_edit.xlsx"`, opens `basic.xlsx`, reads `B2.value` (`1250.5`). | `before: B2 = 1250.5` |
| `X04-R02` | `04_edit_and_save.bas:16-18` | Always | Mutates `"Ledger"` cells: `B2 = 9999.99` (number), `A1 = "Renamed"` (inlineStr), `B6 = false` (boolean). | In-memory `xl/worksheets/sheet1.xml` updated. |
| `X04-R03` | `04_edit_and_save.bas:20-21` | Always | Saves workbook to `out`, returning written byte count `n` (`4049`). | `wrote 4049 bytes` |
| `X04-R04` | `04_edit_and_save.bas:24-28` | Always | Re-opens `out` as `wb2`, reads `A1`, `B2`, `B6` values. | Blank line / `after:  A1 = Renamed` / `after:  B2 = 9999.99` / `after:  B6 = false` |
| `X04-R05` | `04_edit_and_save.bas:31-33` | Always | Checks `not is_unknown(wb2.part("xl/customData/vendor.xml"))` (`true`) and joins `wb2.sheets()` with `", "`. | Blank line / `vendor part still present = true` / `sheets unchanged          = Ledger, Notes & Refs, Formulas, Circular` |
| `X04-R06` | `04_edit_and_save.bas:41-44` | `exists(tmp)` is true | Deletes `examples/tmp_cookbook_edit.xlsx`. | File removed from disk; no stdout. |

## 6. External Calls & Error Propagation
- No `on error` handler. File I/O failures on save/open/delete propagate as runtime errors.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X04-V01` | `X04-R01..R06` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/04_edit_and_save.out` (9 lines, LF); `examples/tmp_cookbook_edit.xlsx` does not exist after run. |
| `X04-V02` | `X04-R03` | Save same edited workbook twice to two temp files | Both files have identical byte arrays (deterministic ZIP). |
| `X04-V03` | `X04-R05` | Compare `wb2.part("xl/customData/vendor.xml")` to original | Byte-for-byte identical to original 125-byte vendor XML. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Test isolation:** In concurrent test runs, `examples/tmp_cookbook_edit.xlsx` is written and deleted; `GoldenTestSupport.assertStdoutAgainst` is `synchronized`, preventing concurrent collisions during Maven tests.
