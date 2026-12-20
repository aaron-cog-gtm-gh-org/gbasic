# gpdf_metrics — wave 0

## Identity, entry contract and records

Source: `stdlib/gpdf_metrics.bas:4-17`; generated PDF metrics for the built-in WinAnsi text fonts. `stdlib/gpdf.bas:38,133-135,171,451` loads it, checks supported names and measures text. No loads, files, global state, output or formatting side effects. `fonts()` accepts nothing and returns a value array; `widths(font)` reads the name and returns a value array or `unknown`. A width is an exact integer in thousandths of the font size, zero-based by byte; `-1` marks an unavailable glyph. Symbol and ZapfDingbats are not in these tables despite the core-14 description.

## Exact rules

| Rule | Source | Outcome |
|---|---|---|
| G1 | stdlib/gpdf_metrics.bas:17-19 | Return the twelve names in table order below. |
| G2 | stdlib/gpdf_metrics.bas:107-120 | Exact case-sensitive name equality selects the corresponding 256-entry table below, without normalization. Unmatched comparable values return unknown. An unknown argument makes the first condition unknown and raises; money and date/time mismatches raise in the comparison. |
| G3 | stdlib/gpdf_metrics.bas:12-13,21-103 | Preserve every literal index, including every unavailable byte; nothing is computed from a substitute system font. |

| Dispatch line | Font | Table source |
|---|---|---|
| 108 | Helvetica | stdlib/gpdf_metrics.bas:21-26 |
| 109 | Helvetica-Bold | stdlib/gpdf_metrics.bas:28-33 |
| 110 | Helvetica-Oblique | stdlib/gpdf_metrics.bas:35-40 |
| 111 | Helvetica-BoldOblique | stdlib/gpdf_metrics.bas:42-47 |
| 112 | Times-Roman | stdlib/gpdf_metrics.bas:49-54 |
| 113 | Times-Bold | stdlib/gpdf_metrics.bas:56-61 |
| 114 | Times-Italic | stdlib/gpdf_metrics.bas:63-68 |
| 115 | Times-BoldItalic | stdlib/gpdf_metrics.bas:70-75 |
| 116 | Courier | stdlib/gpdf_metrics.bas:77-82 |
| 117 | Courier-Bold | stdlib/gpdf_metrics.bas:84-89 |
| 118 | Courier-Oblique | stdlib/gpdf_metrics.bas:91-96 |
| 119 | Courier-BoldOblique | stdlib/gpdf_metrics.bas:98-103 |

## Test vectors

| Vector | Rules | Input | Expected |
|---|---|---|---|
| G-A | G1–G3 | Every exact name, all 256 bytes | Ordered family list and every literal width from the source table. |
| G-B | G2 | Empty, lowercase, Symbol, ZapfDingbats, nothing; then unknown, money and date/time arguments | Unknown for unmatched comparable values; comparison/condition errors for the last three. |
