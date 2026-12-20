# Recipe 8 — Turn a worksheet into a data frame

## Identity, entry, and data
Wave 2 executable `examples/xlsx_cookbook/08_sheet_to_frame.bas` (line references below use this path). `main(args)` ignores all arguments (L7–36); no stdin or environment settings beyond native stdlib resolution. Loads Grid and Frame (L8–9). Opens the fixed relative `examples/fixtures/xlsx/messy.xlsx` read-only (L11); no output artifacts. The Clean worksheet has one-based physical rows, with header cells Item / Qty / Price; these frame columns hold text / numbers / numbers respectively. A frame is an ordered record of named column arrays; `shape()[0]` is its data-row count. Blank is not a numeric zero.

## Rules and formatting
| Rule | Lines | Trigger and behavior |
|---|---|---|
| S08-R01 | 11–15 | Open workbook, select Clean, and extract with header row 1; Grid defaults to one header row and ends before the first blank row. |
| S08-R02 | 17–23 | Print `ok = <bool>`, `columns: <name joined with " \| ">`, and `rows: <count>`, then blank line. Iterate actual frame rows in order as two spaces + Item + two spaces + qty and numeric Qty + two spaces + @ and numeric Price. |
| S08-R03 | 25–28 | Blank line then `total units = <sum>`; sum typed Qty, not a parsed display string. Display numbers without redundant zeroes, booleans lowercase. |
| S08-R04 | 30–35 | After blank line run extraction on same grid with starts substring `No Such Anchor` and header row 1. Missing anchor yields ok=false even with explicit header; only print the flag, then exit 0. |

## Calls and errors
Workbook open and sheet snapshot have no local error trap. Missing file stops before stdout at L11:3 with `xlsx.open: cannot read examples/fixtures/xlsx/messy.xlsx`; missing Clean reaches `stdlib/grid.bas:62:9: xlsx: no such sheet: Clean`. Grid's false response is data rather than stderr. The L28:26 aggregate warns [2111] on absent cells, skips only absences, and yields unknown when all cells are absent. A present nonnumeric cell causes a located refusal after the rows have printed. All stdout uses LF.

## Vectors and risks
| Vector | Rules | Input and expected |
|---|---|---|
| S08-V01 | R01–R04 | Original fixture: bolt/10/0.25, nut/20/0.1, washer/5/0.05; sum 35; starts refusal. Exact oracle `examples/xlsx_cookbook/08_sheet_to_frame.out`. |
| S08-V02 | R01–R04 | Change numeric Qty; table and sum follow the value. Seed No Such Anchor as an Item; the printed flag changes to true. |
| S08-V03 | R01 | Remove file / Clean in isolated fixture; before-output failure. |

No adapter, dead executable code or application persistence; depends on workbook numeric kinds and Grid defaults.
