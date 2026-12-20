# Frame — Wave 0, stdlib/frame.bas

## Entry, layout and precision

Library at 24–926; no loaded gBASIC libraries or persistent globals. A frame
is an ordered record of column names to sequences; row count comes from the
first column (zero with no columns). An empty frame and zero rows with
known columns are distinguishable. All functions return new values or the
original value and do not mutate caller inputs. Predicates and aggregators
are callbacks; callback errors propagate. `read_csv` and `write_csv`
take explicit file paths. `show` prints, then returns its input.
The line ranges below refer to `stdlib/frame.bas`.

| Rule | Lines | Trigger, calculation and effect |
|---|---|---|
| FR1 | 27–109 | Count columns by keys and rows by first column; row lookup creates a record in column order. Both unknown and nothing are absent. Empty-like preserves column names. columns/shape return ordered names and [rows,columns]; dtypes uses the first present cell or the literal type unknown. |
| FR2 | 113–157, 266–289 | head copies each column through the lesser of its length and the number of nonnegative integer indices below n. to_rows (no shape) constructs rows, from_rows returns {} when empty and otherwise uses exactly row zero's names, reading missing fields as unknown and ignoring later extra fields. |
| FR3 | 59–65, 145–264 | With a shape, refuse any nonshape first. Match exact names first; unmatched fields match ignoring case, spaces and underscores; exact columns cannot be stolen. Reject a column used by two fields or two loose columns for one field (1003, frame). Perform one shape lock on the matched keys, warning once for each dropped column (2126) and absent field (2127). Preserve defaults or nothing for unmatched fields. For each row convert matched cells, naming the one-based row when conversion refuses and retaining error code/source. conform returns the shape's declared columns, including with zero rows. |
| FR4 | 292–334 | select keeps requested existing columns in request order; drop retains existing nonlisted columns in original order; rename maps existing names and writes in original order, so later writes win a collision. |
| FR5 | 338–369 | filter retains only predicate-true rows and all column names, even with zero retained. with_column computes once for every original row; replace named field in place or append a new one (own new frame). |
| FR6 | 372–449, 510–597 | coerce preserves either absence; typename number keeps numbers, otherwise trims formatted value and parses only a plain decimal, writing unknown if invalid. Every other typename stringifies. fill_missing uses fallback for either absence in specified column; drop_missing discards any row with at least one absent cell. Decimal scanner permits one optional leading sign and at most one dot and requires at least one ASCII digit; no exponent. ID scanner accepts signed digit-only strings, considers more than one digit starting with zero or more than 15 digits ID-like. |
| FR7 | 456–507 | dedupe on zero rows retains columns; otherwise unique deep-equality rows keep their first occurrence. sort_by with zero rows keeps columns, with missing single sort column and no options keeps order. Delegate sort gate to native comparator, stable, with missing last, and descending global or on selected keys. |
| FR8 | 611–651 | Numeric grouping key uses its binary double encoding when exactly equal to the double; otherwise preserves exact representation. Nested keys are serialized unchanged. summarize creates by column and aggregator columns, returns empty columns without callbacks when there are no rows, otherwise groups in first-seen order, passes each selected subframe to callbacks in aggregator order, and appends key and results. |
| FR9 | 659–706 | Inner join builds left columns followed by right non-key; each output-name collision adds one `_right`. With either side empty return empty output columns. Otherwise native join pairs by signature as FR8, in left order and right order within each match, gathering values for every pair. |
| FR10 | 725–803 | Untyped CSV opens stream, first record supplies trimmed names; no records → {}. Any subsequent field-count mismatch raises path and physical start line. Inference ignores whitespace-empty cells, which become unknown. Column numeric only if it has a nonempty cell and all such cells are plain decimals and not ID-like. Parse numeric from trimmed form; leave nonnumeric original text untouched. Repeated names overwrite from left to right. |
| FR11 | 805–839 | Shaped CSV reader returns shape-declared fields after conversion of current records; builtin reports field mismatch and conversion failures with file coordinates. Writer builds rows, uses ordered header names, empty missing cells and CSV quoting, and returns path. |
| FR12 | 843–925 | Width max of header and all formatted nonmissing cell text by codepoint; missing renders blank. Print padded header, equally wide hyphen rule, then each padded row; two spaces between columns. Empty frame prints two empty lines. |

## Calls and error propagation

Builtin shape lock and `csv.records`/`csv.write` own conversion, CSV
parsing and IO errors. `_frame.group`, `take`, `join_index`, `order`
and `order_by` in `src/modules/frame_native.c` are native implementations
behind grouping, row gathering and sorting. No catches except shape validation
and row error contextualization. The BASIC `_sig` helper (611–616) is not
called by summarize or join; its native counterpart is.

## Source-derived test vectors

| Rules | Seed | Expected |
|---|---|---|
| FR1–FR2, FR4 | columns `b=[nothing,2], a=["x","y"]`; request [a,b,missing] | shape [2,2], dtypes b:number and a:text, new frame ordered a,b. |
| FR3 | Shape field invoice_date; columns Invoice Date only, then also invoice date | Single loose variant accepted, two loose columns refused; with absent defaulted field use default. |
| FR5–FR7 | Two identical rows and one row with absent cell; coerce `"1e2"` and `".2"` | Dedupe keeps first and different row; drop_missing removes absent row; coerce yields unknown and exact 0.2. |
| FR8–FR9 | Keys integer 3, inexact 3, and integer 9007199254740993; right repeats 3 twice | First two group together; large key stays distinct. Join emits four matching rows in left/right order. |
| FR10–FR11 | Header id,amount,note; rows `001, 1.20 ,"a,b"` and `002,,test` | IDs are text; first amount is exact 1.2, second unknown; comma is one cell. A short row raises its physical line. |
| FR12 | One header a, one missing cell | Bytes `a\n-\n \n` and unchanged frame. |

Existing witnesses: `tests/run_frame.sh` and `examples/stats_frame_test.bas`.
