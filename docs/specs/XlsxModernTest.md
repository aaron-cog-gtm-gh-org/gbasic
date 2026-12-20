# Spec: `XlsxModernTest` (`examples/xlsx_modern_test.bas`)

## 1. Identity & Role
- **Program name:** `XlsxModernTest`
- **Source path:** `examples/xlsx_modern_test.bas` (80 lines)
- **Target Java class:** `org.gbasic.migration.examples.XlsxModernTest`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** Post-2001 Excel function library (`_xlfn.` prefix stripping, `*IFS`, `XLOOKUP`, `XMATCH`, `TEXTJOIN`/`TEXTBEFORE`/`TEXTAFTER`, date/day-count functions, statistics, `AGGREGATE`/`SUBTOTAL`) verified against LibreOffice cached values
- **Callers:** CLI entry point (`program main(args)`), `tests/run_xlsx.sh` / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.open`, `xlsx.sheets`, `xlsx.cell`, `xlsx.cells`, `xlsx.evaluate`, `xlsx.check`, `is_unknown`, `starts_with`, `mid`, `len`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_modern_test.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_modern_test.bas:28-80`)
- **Arguments:** `args` (read-only, unused)
- **Fixture path:** `"examples/fixtures/xlsx/modern.xlsx"`
- **Exit behavior:** Exits 0 after printing 75 lines to stdout.

## 3. Files, Keys & Record Layouts
- **Input file:** `examples/fixtures/xlsx/modern.xlsx` (read-only).
  - Sheet 0: rows `2..7` hold `region` (`A`), `product` (`B`), `amount` (`C`), `DATE(...)` (`D`, 6 formulas); `E2:E57` hold labels; `F2:F57` hold 56 modern Excel formulas (total 62 formula cells on the sheet: `D2:D7` + `F2:F57`).

## 4. Precision, Date & Quirk Notes
- **`_xlfn.` / `_xlws.` prefix stripping (`:21-26`, `:63-67`):** Strip leading `_xlfn.` and `_xlfn._xlws.` (case-insensitive) when dispatching function names; do NOT strip `_xll.` or `_xludf.`. Preserve the original on-disk formula string in `cell.formula` (e.g. `F19` = `_xlfn.CONCAT(A2:A4)`, `F26` = `_xlfn.XMATCH("North",A2:A7)`).
- **Criteria matching (`SUMIFS`, `COUNTIFS`, `AVERAGEIFS`, `MAXIFS`, `MINIFS`, `SUMIF`, `COUNTIF`, `AVERAGEIF`):**
  - Operators `>=`, `<=`, `<>`, `>`, `<`, `=` prefixing numeric or text criteria.
  - Wildcards `*` (any chars), `?` (single char), `~` escape, case-insensitive.
- **Logical & Lookup:** `IFERROR`, `IFNA`, `NA`, `IFS`, `SWITCH`, `XOR`, `XLOOKUP(lookup, lookup_arr, return_arr[, if_not_found])`, `XMATCH(lookup, lookup_arr)`.
- **Text:** `CONCAT`, `CONCATENATE`, `TEXTJOIN(delim, ignore_empty, ...)`, `TEXTBEFORE(text, delim)`, `TEXTAFTER(text, delim)`.
- **Date & Day-count (1900 Excel serial epoch):**
  - `DATE(y, m, d)` normalizes out-of-range months/days (`DATE(2026, 13, 1)` -> `2027-01-01` -> `46388`).
  - `YEAR`, `MONTH`, `DAY`, `EOMONTH(serial, months)`, `EDATE(serial, months)`, `DAYS(end, start)`.
  - `YEARFRAC(start, end, basis)`: basis `0` (US 30/360 NASD), `1` (Actual/Actual), `2` (Actual/360), `3` (Actual/365), `4` (European 30E/360).
  - `NETWORKDAYS(start, end[, holidays])`: inclusive Mon–Fri count.
  - `ISOWEEKNUM(serial)`: ISO-8601 week number (`WeekFields.ISO.weekOfWeekBasedYear()`).
  - `WEEKDAY(serial, [return_type=1])`: type 1 = Sun=1..Sat=7, type 2 = Mon=1..Sun=7, type 3 = Mon=0..Sun=6.
- **Statistics & Aggregation:**
  - `STDEV.S`, `STDEV.P`, `VAR.S`, `VAR.P`, `MEDIAN`, `PERCENTILE.INC`, `QUARTILE.INC`, `RANK.EQ(val, range[, order])`, `SMALL(range, k)`, `LARGE(range, k)`, `AGGREGATE(fn_num, options, range)`, `SUBTOTAL(fn_num, range)`.
- **gBASIC `mid(s, start, count)` (`:54`):** Zero-based in gBASIC (`mid("F19", 1, 2)` -> `"19"`).
- **Double display:** Uses `GbPrint.formatDouble` (shortest round-trip decimal representation, matching `1633.3333333333333`, `0.4583333333333333`, `624.2996075603444`, etc.).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XMT-R01` | `:29-30` | Open fixture | Open `examples/fixtures/xlsx/modern.xlsx`; select `sheet = xlsx.sheets(wb)[0]`. | Loaded workbook and first sheet name. |
| `XMT-R02` | `:32-41` | Print input data table | Loop `r` in `[2..7]`, read `A<r>`, `B<r>`, `C<r>`. | Prints header and 6 data rows. |
| `XMT-R03` | `:43-60` | Evaluate all `F*` formulas | Iterate `xlsx.cells(wb, sheet)`; skip if `is_unknown(c.formula)` or not `starts_with(c.ref, "F")`; extract row via `mid(c.ref, 1, len(c.ref)-1)`, read label from `E<row>` (default `""` if unknown), print `"  " + label + " = " + xlsx.evaluate(wb, sheet, c.ref)`. | Prints 56 labeled formula results matching `xlsx_modern_test.out:10-65`. |
| `XMT-R04` | `:62-67` | Verify raw prefixed spelling | Loop `ref` in `["F19", "F26", "F41"]`, print `cell.formula`. | Prints `_xlfn.CONCAT(A2:A4)`, `_xlfn.XMATCH("North",A2:A7)`, `MONTH(D6)`. |
| `XMT-R05` | `:69-79` | Sheet oracle check | Call `r = xlsx.check(wb, sheet)`; print `agree`, `disagree`, `unsupported`; loop `r.notes` (0 notes expected). | Prints `agree       = 62`, `disagree    = 0`, `unsupported = 0`. |

## 6. External Calls & Error Propagation
- All 62 formulas on sheet 0 must agree with LibreOffice cached values within `xlsx.check`'s tolerance (`1e-9` relative or absolute).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XMT-V01` | `R01-R05` | `examples/fixtures/xlsx/modern.xlsx` | Exact byte match against `examples/xlsx_modern_test.out` (75 lines). |
| `XMT-V02` | `R03,R05` | `xlsx.check(wb, sheet)` | `agree=62, disagree=0, volatileSkipped=0, unsupported=0, notes.isEmpty()`. |
| `XMT-V03` | `R03` | `YEARFRAC` bases `0, 2, 3, 4` and `DATE(2026, 13, 1)` | Exact matches: `0.4583333333333333`, `0.46111111111111114`, `0.4547945205479452`, `0.4583333333333333`, `46388`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Risks:** `YEARFRAC` US 30/360 (`basis=0`) vs Euro 30E/360 (`basis=4`) end-of-month adjustment rules, and `PERCENTILE.INC`/`QUARTILE.INC` linear interpolation.
