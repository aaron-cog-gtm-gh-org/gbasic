# Recipe 10 — Merge several sheets

## Identity, entry, and files
Wave 2 `examples/xlsx_cookbook/10_consolidate_many_sheets.bas` (line citations below). Standalone `main(args)`, all args ignored; no stdin. Loads Grid, Consolidate and Frame (L7–10). Read-only `examples/fixtures/xlsx/tapes.xlsx` from current directory; no file writes. Workbook sheet order is the source order. Each source record is ordered name (sheet name text), frame (columnar, preserving cell types).

## Rules and rendering
| Rule | Lines | Trigger and behavior |
|---|---|---|
| S10-R01 | 12–19 | Open workbook; for each sheet in wb.sheets() extract with header_row 1 (default one header row, stop at first blank). Print sheet name + colon/space + columns separated by space-pipe-space; append source record. |
| S10-R02 | 21–32 | Map, in order: loan_id text, required, aliases Loan # / Note ID / loan_number; balance numeric money, required, aliases Balance / Principal / Amount; rate percent, optional, aliases Int Rate / Interest Rate / Rate (%). Prefix provenance column tape. No explicit scale. Consolidate normalizes heading punctuation/case, drops a source lacking required columns, and records decisions in source order. |
| S10-R03 | 33–42 | Blank line then print ok, accepted, rejected using fixed alignment and comma-space joins. The parenthetical `(false: a source was rejected)` is literal even if flag is true. Blank line then decision heading; each ordered note receives two spaces. |
| S10-R04 | 44–53 | Blank line then provenance heading. For each merged frame row print two spaces, tape, two spaces, loan_id, `  balance `, balance, `  rate `, fractional rate. No extra rounding or currency glyph. |

## Precision, calls, and errors
Consolidate's money here is a number, not the currency-tagged Money type. Rates inherit native exact/inexact kinds; whole-percent division produces binary64. Written % or values exceeding 1 imply whole; sub-1 unmarked columns report ambiguity and assume fraction. Rejects and notes are report data and do not set a failure exit status. xlsx.open or Grid errors are not caught. Empty iteration produces no rows/notes; output headings are unconditional. LF line endings, exit 0 on completion.

## Vectors and risks
| Vector | Rules | Input and expected |
|---|---|---|
| S10-V01 | R01–R04 | Tracked four tapes: CU_A inferred whole, CU_B ambiguous fraction, CU_C written percent, CU_D rejected for balance. Accepted order A/B/C, six rows in worksheet order. Exact `examples/xlsx_cookbook/10_consolidate_many_sheets.out`. |
| S10-V02 | R02–R04 | Add Balance to CU_D; accepted grows, rejected empty, ok=true despite literal explanatory suffix. |
| S10-V03 | R01 | Missing input aborts before stdout. |

No adapter or dead executable code.
