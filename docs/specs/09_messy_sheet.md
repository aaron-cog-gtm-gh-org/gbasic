# Recipe 9 — A messy sheet

## Identity, entry, and data
Wave 2 source `examples/xlsx_cookbook/09_messy_sheet.bas` (all line references). `main(args)` does not inspect args/stdin (L8–53). Loads Grid and Frame (L9–10). Reads `examples/fixtures/xlsx/messy.xlsx`, Report (L12–13), never saves. Grid block record fields are first_row/last_row (one-based, inclusive). Table records also have confidence (text), header_row (number or unknown), and ordered notes (text). The extracted frame has named columns, retaining numeric cell types. Grid.at uses one-based row and zero-based column.

## Rules and formatting
| Rule | Lines | Trigger and behavior |
|---|---|---|
| S09-R01 | 12–19 | Open Report; print block heading and every nonblank run in order as `  rows <first>..<last>`. Blank rows split blocks. |
| S09-R02 | 21–34 | Blank line then automatic-guess heading. Per candidate print `  rows <first>..<last> confidence <level>`; append ` (no header)` if unknown else ` header row <n>`; then each note prefixed by six spaces + `! `. Does not print automatic frame columns or conditionally suppress the manual pass. |
| S09-R03 | 36–44 | Blank line; explicitly extract header row 4, two header rows, drop totals. Merge parents with leaves, skip spacer without leaf, drop subtotal and total labels. Print `spec: ok=<bool> rows <first>..<last>` and ordered joined columns. Bounds are physical, even when some rows within them are dropped. |
| S09-R04 | 46–52 | Blank line; print native sum of extracted Q1 Units and independent raw numeric from row 11, column 1 (B11). Display both; source neither asserts equality nor adjusts either value. |

## Calls and errors
Grid.of/xlsx.open errors propagate before stdout; no explicit handling. Grid confidence, missing headers, and notes are advisory stdout, not stderr. Missing extracted Q1 Units cells produce a located aggregate warning [2111] at L51:40. No fallback spec, shape conversion or external adapter. Normal completion exits 0, with LF after every line.

## Vectors and risks
| Vector | Rules | Input and expected |
|---|---|---|
| S09-V01 | R01–R04 | Fixed fixture: 1..2 none, 4..11 low/header 4 (two-row and totals reasons), 13..13 none (singleton), 15..19 medium/header 16 (skipped rows). Manual columns Region / Q1 Units / Q1 Value / Q2 Units / Q2 Value. Sum and B11 both 340. Byte oracle `examples/xlsx_cookbook/09_messy_sheet.out`. |
| S09-V02 | R04 | Replace B11 only; printed sheet figure changes without altering the extracted sum. |
| S09-V03 | R01 | Missing or unreadable workbook, no printed report. |

No dead executable code; the fixture intentionally exercises both header branches and four notes.
