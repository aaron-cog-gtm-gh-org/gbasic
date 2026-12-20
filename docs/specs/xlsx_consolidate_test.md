# Workbook consolidation example

## Identity, entry, and files
Wave 2 `examples/xlsx_consolidate_test.bas` (line citations below), standalone `main(args)`, ignores all args/stdin. L20–23 load Grid, Consolidate and Frame. Opens `examples/fixtures/xlsx/tapes.xlsx` read-only (L25), uses workbook-ordered sheet names. Each Grid extraction supplies frame from header row 1 (one header row, default blank stop). Source records contain name (text), frame (ordered columns). No saving or other side effects apart from stdout.

## Rules and formatting
| Rule | Lines | Trigger and behavior |
|---|---|---|
| XCT-R01 | 25–34 | Open, print introductory heading; iterate all workbook sheets. Extract each using header_row: 1, print two spaces then sheet name, colon-space, pipe-joined frame columns; append source record. |
| XCT-R02 | 36–52 | Merge ordered loan_id (required text aliases Loan # / Note ID / loan_number), balance (required money-number aliases Balance / Principal / Amount), rate (optional percent aliases Int Rate / Interest Rate / Rate (%)); source_column tape. Print the consolidating heading, aligned ok/accepted/rejected, including unconditional status parenthetical, and indented notes in merge order. Reject any source missing a required column; ambiguity is noted, not rejected. |
| XCT-R03 | 54–61 | Blank line/heading; print ordered output columns, then each accepted row as two spaces + tape + two spaces + loan_id + `  balance ` + balance + `  rate ` + fractional rate. |
| XCT-R04 | 63–70 | Blank line/heading; print each loan id followed by space-arrow-space then native round(rate * 100, 3) and literal %. Display has no forced fractional digits. Multiply keeps native numeric kinds where representable; binary64 rates use native round. |
| XCT-R05 | 72–92 | Blank line/heading; filter sources for exact CU_B name, preserving order. Re-merge only those sources with legacy names aliases (Note ID required text, Interest Rate percent declared fraction). Print that merge's notes only. |
| XCT-R06 | 94–103 | Blank line/heading; run to_money on integral 1500, dollar/comma text, parentheses negative, trailing-minus negative, comma integer, nonnumeric n/a. Print literal labels/spaces and converted results 1500, 1500, -1200, -1200, 9000, unknown. |
| XCT-R07 | 105–110 | Blank line/heading; compare normalized Rate (%)/rate, Int. Rate/int rate, Loan #/loan; print lowercase boolean results. |

## Precision and errors
Money conversion in this program returns a plain number, not Money. Inference is per source column: marked % or a magnitude above one infers whole; unmarked sub-one values are ambiguous and assumed fractional. The native XLSX snapshot uses binary64 and retags whole values through 2^53 as exact integers; text is parsed as exact when representable by Consolidate. Native inexact round at L69 casts the scaled result to a signed long long; on Linux/x86-64 a positive scaled overflow uses INT64_MIN (e.g. raw rate 9223372036854775808 prints `-9223372036854776%`). Unknown rate instead raises `round expects a number` at L69:39 after printing the merged rows. No local catch; unreadable file stops at L25:3 before stdout. Normal partial rejection is reported to stdout with exit 0; no app-issued stderr. LF endings.

## Vectors and risks
| Vector | Rules | Input and expected |
|---|---|---|
| XCT-V01 | R01–R07 | Tracked tapes: A/B/C accepted, D missing balance; four decision notes, six full rows, rates 5.25/4.875/4.75/5.25/6/6.5%, legacy note declared fraction; all three equality comparisons true. Byte oracle `examples/xlsx_consolidate_test.out`. |
| XCT-V02 | R02–R05 | Change CU_B rate to exact decimal near 1; check column scale, regular/fraction-declared reports, and exact display. Substitute a source missing optional rate to exercise unknown rate. |
| XCT-V03 | R01 | Missing file: before-output native refusal. |

No dead executable code, adapter, or dependency on unspecified callers.
