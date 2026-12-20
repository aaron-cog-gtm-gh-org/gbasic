# Consolidate

## Identity & role
Wave 1, `stdlib/consolidate.bas` is the third layer of workbook ingestion:
normalize fields from multiple unrelated source frames to one requested
schema with provenance, auditable mappings and refusal records. Loads Frame
at line 21. Witnesses: `tests/consolidate/g21_test.bas`,
`examples/xlsx_consolidate_test.bas`.

## Entry contract
Read-only values: `normalize_name(s)`, `to_money(v)`, `to_percent(v,scale)`,
`infer_percent_scale(values)`, `to_text(v)`, `to_number(v)`, and
`merge(sources,spec)`; no global state, callbacks, process exit or stdout
directly. Merge returns a record in source field order.

## Files, keys & record layouts
No files. Source rows must supply name and frame. Spec.columns is an ordered
record of canonical names with rules {from (or names), kind, required, scale,
exact}; source_column optionally overrides the provenance field. Mappings map
source name to its canonical-to-physical column record. Refused records have
source, zero-based row, column, canon, value, why in order.

## Precision, date & quirk notes
No date transformations. Number parsing follows gBASIC decimal literal
semantics. `to_money` returns a number, not a currency object. Whole-percent
conversion divides by 100 with gBASIC's inexact division. Missing is unknown;
blank strings are separately distinguished in the refusal list.

## Business rules & branches

| Rule | Source lines | Trigger and result |
|---|---|---|
| CON-R01 | stdlib/consolidate.bas:29–48 | Render/lower input; retain ASCII a–z and 0–9 only, in order. |
| CON-R02 | stdlib/consolidate.bas:59–83 | Scan columns in physical order. Compare against aliases and canonical name (omit canonical only for exact with nonempty aliases); matching is literal string or normalized, respectively. Each matching column appended once. |
| CON-R03 | stdlib/consolidate.bas:88–102 | Single-answer helper searches aliases first (declared order, scanning all columns for each), then canonical; unknown if absent. Not invoked by merge. |
| CON-R04 | stdlib/consolidate.bas:110–146 | Return unknown unchanged and numeric values unchanged. Otherwise trim/render, recognize surrounding parentheses, trailing minus and leading minus in that order (all mark negative, never toggle); strip dollar/comma/regex whitespace. Empty or invalid unsigned digits with optional fractional digits => unknown; otherwise parse and subtract from exact zero if negative. |
| CON-R05 | stdlib/consolidate.bas:156–187 | Return unknown for unknown, invalid string or nonnumeric/nontext. On text detect any percent before removing percent, whitespace and commas; parse optional leading minus and ordinary decimal digits. An explicit percent always divides by 100; other numeric values divide only when scale=whole. |
| CON-R06 | stdlib/consolidate.bas:198–238 | Scan all values: remember any percent sign (even on invalid text), any parseable number, and any absolute value >1. No numeric values => uncertain fraction; otherwise any percent => certain whole, else abs >1 => certain whole, else uncertain fraction. Preserve exact reason text and precedence. |
| CON-R07 | stdlib/consolidate.bas:240–259 | to_text returns unknown unchanged, else trim string rendering. to_number returns unknown/number unchanged, else trim/render then strip commas/regex whitespace and parse only ordinary optionally negative decimal. |
| CON-R08 | stdlib/consolidate.bas:290–343 | Default provenance field source; enumerate rules in spec order. from wins over names when both present. Defaults for exact/required false; collect multi matches, required missing and single mappings. Store mapping even for rejected input. |
| CON-R09 | stdlib/consolidate.bas:344–355 | A duplicate match rejects before missing-required rejection. Emit a source-specific note naming all offending rules and columns; otherwise append source name to accepted and process it. |
| CON-R10 | stdlib/consolidate.bas:359–385 | For mapped percent rules only, default scale infer; record declared override or column-wide inference and note whether certain/ambiguous. |
| CON-R11 | stdlib/consolidate.bas:387–428 | For source rows in order set provenance first; missing canonical mapping yields unknown. Coerce matching value by rule money/percent/number, otherwise text. A result unknown from raw neither unknown nor trim-empty gets an ordered refusal record plus count; percent fallback fraction if no computed scale. |
| CON-R12 | stdlib/consolidate.bas:429–441 | Add source refusal-count note when nonzero. Return ok iff no rejection, Frame.from_rows of accumulated rows, accepted/rejected/notes/mapping/refused. A refusal alone does not reject a source. |

## External calls & error propagation
Frame.columns, Frame.to_rows, Frame.from_rows supply frame shape and ordering;
no catches. Invalid coercions are returned as unknown, not raised by parsers,
because syntax is checked first. Malformed spec/frame values are not silently
fixed.

## Test-vector seeds

| Vector | Rules | Input and expected |
|---|---|---|
| CON-V01 | R01–R04,R07 | Rate (%) => rate; ($1,200.00), 1,200.00-, -1,200.00 => −1200; invalid +/$/exponent => unknown where grammar disallows; known integer and exact decimal are passed or parsed without demotion. |
| CON-V02 | R05–R06 | 5.25% => 0.0525 regardless of scale; bare 5.25 whole vs fraction; no numeric, written percent, magnitude >1 and ambiguous columns have distinct certainty/why. |
| CON-V03 | R08–R12 | Reproduce g21's A: columns Loan/Bal $/Rate/Term, three refused on zero-based row 1 while blank/absent not refused, row zero balance 1500, scale declared whole, partial diagnostic mapping retained. |
| CON-V04 | R02–R03,R08–R12 | Parts and Parts $ together reject in fuzzy mode without killing a second input; exact Parts $ resolves, exact with nonempty aliases excludes canonical fallback; legacy names, custom provenance, optional missing, no-alias exact and ambiguous-inferred percent exercised. |

## Open questions, dead code & risks
No dead executable lines; `_find_column` remains callable but merge uses
multi-match detection. For decimal accuracy, preserve runtime tags on
lexical money values; conversions do not choose a currency or round to cents.
