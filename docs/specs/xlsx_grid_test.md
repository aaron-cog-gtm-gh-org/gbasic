# Workbook grid example

## Identity, entry, and data
Wave 2 `examples/xlsx_grid_test.bas` (all line citations below). Standalone `main(args)`, args ignored, loads Grid and Frame (L21–23). Opens read-only `examples/fixtures/xlsx/messy.xlsx`, sheets Report then Clean. No stdin/writes. Blocks have one-based inclusive rows; candidates add header_row (number or unknown), confidence, ordered notes and frame (or unknown). Extract uses options record; result ok is boolean, message text, first/last physical bounds, frame is ordered column arrays. Grid.at row one-based, column zero-based; preserves numeric cell values.

## Rules and display
| Rule | Lines | Trigger and behavior |
|---|---|---|
| XGT-R01 | 25–32 | Open, snapshot Report, print structure heading, then one line per nonblank block in order: `  rows <first>..<last>`. |
| XGT-R02 | 34–52 | Blank line/heading. Per candidate print same bounds plus two spaces and confidence. Append two spaces and either (no header) or header row with its number. List ordered notes at six-space indent with !. Only known frames print a six-space-indented columns line. |
| XGT-R03 | 54–66 | Blank line/heading. Extract header_row 4, header_rows 2, drop_totals true, default last row before blank. Join merged parents with leaves, skip spacer column, exclude subtotal/total rows. Print status and physical bounds, columns, actual row count plus literal parenthetical, then each row's Region and Q1/Q2 Units/Value with source spacing. |
| XGT-R04 | 68–74 | Blank line/heading; print sum of numeric Q1 Units independently of raw cell B11 (grid.at row 11, col 1). No equality assertion or modification. |
| XGT-R05 | 76–82 | Blank line/heading; extract with starts substring Adjustments and explicit header row 16. Print columns and number of data rows. |
| XGT-R06 | 84–89 | Blank line/heading; run auto candidates for Clean, and for each print confidence and frame columns without the earlier optional-frame guard. |
| XGT-R07 | 91–94 | Blank line/heading; starts No Such Section; print false flag and Grid's message; no retry. |

## Errors and dependencies
No error traps: open failure L25:3, first sheet failure L26, Clean failure L86 (after prior output); missing sheets are reported at `stdlib/grid.bas:62:9`. If the Adjustments anchor is missing, the unconditional frame access reaches `stdlib/frame.bas:82:9: keys: argument must be a record` before Clean is accessed. The separate L93 no-match return is printed, not a process failure. Automatic notes are advisory stdout, not stderr; a missing Q1 Units cell produces an aggregate warning [2111] at L73:32. Numeric formatting uses native shortest display, booleans lowercase, all lines LF, exit 0 on regular completion.

## Vectors and risks
| Vector | Rules | Input and expected |
|---|---|---|
| XGT-V01 | R01–R07 | Tracked fixture: block runs 1..2 / 4..11 / 13..13 / 15..19. None/low/none/medium cases with both header branches; spec rows East/West/South/Central, aggregate 340 equals B11, second table Ref/Amount and 3 rows; Clean high; no row matched starts. Exact oracle `examples/xlsx_grid_test.out`. |
| XGT-V02 | R03–R04 | Alter B11, keeping label and first table intact; printed totals differ without changing retained rows. |
| XGT-V03 | R06 | Remove/rename Clean; failure occurs after second-table output and the Clean heading. |

No dead executable code or adapter. Unconditional frame use assumes the intended workbook structure.
