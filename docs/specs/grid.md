# Grid

## Identity & role
`stdlib/grid.bas` is the sparse spreadsheet/table layer above xlsx and
Frame (loaded locally at line 32). It inspects populated cells, proposes
tables with confidence, and extracts a caller-specified region with provenance.

## Entry contract
`of(wb,sheet_name)` takes an opened workbook; other functions take its
snapshot. Rows are 1-based worksheet rows, columns 0-based. `tables` and
`extract` do not edit the workbook or read any additional files.

## Files, keys & record layouts
The workbook constructor uses xlsx.grid: sheet, parallel rownos/rcols/rvals/
rkinds, first_row, last_row, first_col, last_col, any, merges. Merge records
hold inclusive first_row/first_col/last_row/last_col. A block has inclusive
first_row/last_row. A candidate adds header_row, confidence, notes, frame.
Successful extraction returns ok, message, header_row, first_row, last_row,
frame, rows, dropped, header, notes; drops are {row,label,why}, headers are
{name,col}. Failure returns only ok, message, frame.

## Precision, date & quirk notes
Grid preserves cell values and their workbook kinds without converting
them. Empty string and unknown are blank; a whitespace-only string, zero,
or false is not. A formula contributes its cached value, not its formula.
An empty sheet uses zero extents. Merge declarations take precedence over
the carry_parents flag even if that flag is false.

## Business rules & branches

| Rule | Source lines | Trigger and result |
|---|---|---|
| GRD-R01 | stdlib/grid.bas:56–79 | of forwards to xlsx.grid. Reference helper builds column base 26 from uppercase ASCII then parses remaining row text. |
| GRD-R02 | stdlib/grid.bas:83–178 | Binary search stored rows, scan row's columns; absent value is unknown, absent kind blank. Unknown and empty renderings are excluded from row width/blank. |
| GRD-R03 | stdlib/grid.bas:185–208 | Split inclusive extents into contiguous runs of nonblank rows, including a final run that meets the last row. |
| GRD-R04 | stdlib/grid.bas:212–256 | Header requires at least two filled cells and all filled kinds text. Total regex is case-insensitive and matches standalone total/sub-total/subtotal at the beginning or end (optional trailing colon, spaces), or leading grand total. |
| GRD-R05 | stdlib/grid.bas:260–293 | Report singleton title/not-table or block with no all-text header as confidence none, unknown header/frame, with specific reasons. |
| GRD-R06 | stdlib/grid.bas:294–330 | Choose first qualifying header. High by default; skipped leading rows make medium. Header-like next row or apparent totals after header makes low and adds notes. Do not drop totals in auto tables; append any build notes. |
| GRD-R07 | stdlib/grid.bas:360–395 | Scan label column for starts (substring or regex), before applying explicit header_row. Absent match => false. Select label_col (defaults to first), header_rows (defaults 1), header_row, then first_row (defaults to end of headers +1). |
| GRD-R08 | stdlib/grid.bas:397–451 | Explicit last_row wins; else stop before first blank (default on) or matching ends label, whichever is encountered first. Build with custom drop rule before total rule; default carry true. Rename only paired frame columns from explicit column list, without changing header provenance. |
| GRD-R09 | stdlib/grid.bas:457–526 | For each column in extents, join every nonempty parent with nonempty leaf. If any merges exist, missing parent comes only from a covering merge's top-left; otherwise scan left when carry true. Skip columns without a leaf. |
| GRD-R10 | stdlib/grid.bas:532–559 | A repeated assembled heading gets (2), (3), etc., with source column and exact note. Report physical column provenance even for zero result rows. |
| GRD-R11 | stdlib/grid.bas:560–603 | Iterate inclusive region, checking blank before drop patterns, in order. Label comes from configured label column, unknown when missing. Drop reason is total when its pattern string equals total_pattern, otherwise drop_matching. Keep other rows with the original cell values and record their worksheet rows. |
| GRD-R12 | stdlib/grid.bas:605–615 | Rename columns positionally only for as many names as available; Frame.rename handles collisions. |

## External calls & error propagation
xlsx.grid forwards a missing-sheet error; Frame.from_rows and Frame.rename
do not trap argument errors. Regex/substring matches are not full-cell tests.
No stdout, stderr or exit statements are present in the library itself.

## Test-vector seeds

| Vector | Rules | Input and expected |
|---|---|---|
| GRD-V01 | R01–R04 | South.xlsx reports two merges, row six blank, blocks 1–5 and 7–9, numeric and text cached kinds; missing coordinate returns unknown/blank. |
| GRD-V02 | R04–R06 | Standalone note, numeric-only block, leading title followed by one text header, next all-text row, and total label exercise none/medium/low; ordinary table high. |
| GRD-V03 | R07–R11 | South two-row heads use merges (Warranty stands alone), kept rows 3/4/7, drops 5 total/6 blank/8 total/9 total, and Garza subtotal label retained. |
| GRD-V04 | R08–R12 | Heading Hours twice becomes Hours (2), keeping its 0.5; custom label column regex drops Okafor and sees row six blank. |
| GRD-V05 | R07–R12 | Synthetic unmerged parents carry left unless disabled; starts missing, exclusive ends, explicit region overrides, positional renames and blank leaves. |

## Open questions, dead code & risks
`_split_ref` is still callable but not used by of after the native snapshot
moved to xlsx.grid; `use_drops` is threaded through native helpers but unread.
Automatically guessed tables are advisory, not sanitized. A literal original
name ending in a generated suffix can still collide with that generated name.
