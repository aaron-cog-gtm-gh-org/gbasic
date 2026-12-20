# ari — gBASIC parity contract

## Identity & role

Wave 0 `stdlib/ari.bas` → target `org.gbasic.migration.stdlib.Ari`.
Anchor Relative Identification (ARI) extracts named values and rows from
semi-structured print reports using a specification. Direct consumers
include `stdlib/ari_discover.bas`, `stdlib/ari_advisor.bas`,
`examples/ari_teller_test.bas`, and `examples/ari_delinquency_test.bas`.
The library loads no other library; regex, money, dates and file reads are
core gBASIC operations.

## Entry contract

All arguments are read-only. The four registry exports return ordered money
patterns, date patterns, type dialect keys and builtin types respectively
(`money_patterns`, `date_patterns`, `type_dialects`, `builtin_types`).
`parse(report_text,spec_text)` returns `ok,message,value,lines,diagnostics`;
`inspect(report_text,spec_text)` adds `findings` on success;
`trace(report_text,spec_text)` adds claims, coverage and collision fields;
`clean_grid(report_text,spec_text)` returns preprocessed line text without
requiring a valid root. `import(path,spec_text)` wraps file-read + parse.
`ari_parse_spec(spec_text)` returns the parsed page, root, types and
stray_usings before validation (1235–1370). No global session state.

## Files, keys & record layouts

Only `import` touches a file, opening a gBASIC file reference, reading all
lines and joining with LF (2446–2450); no channels, keys, locks or writes.
Inputs otherwise are strings; specifications use LF indentation, not a
database layout. Page records hold `kind,pattern,drop`; sections hold
`name,repeats,starts,ends,fields,sections,rows,has_rows,row_continue,usings`;
field records hold `name,locator,type,wraps`. User types hold `rules,base`;
rules contain `re,neg,dialect,repl`. Grid records contain `text,line`, with
physical one-based line numbers. Root and nested values are records; a
repeated section is a list of records; a rows block is a frame mapping
field name to its column. Diagnostic rows are `path,reason,line`.
Trace claims contain `path,field,kind,rule,type,text,line,start,length`;
unclaimed rows `line,start,length,text,chars,line_chars`; collision rows
`line,start,length,text,paths`; inspect findings `what,count,hint`.

## Precision, date & quirk notes

Locator and regex spans are zero-based and trace starts/lengths are gBASIC
codepoint indices, not Java UTF-16 offsets. Column endpoints are inclusive;
line spans are half-open. Vertical distances count clean lines, but claims
and diagnostics use the original physical line. First/last means token
position within one span, not the last matching row. US/European separators
are distinguished by the last punctuation; conversion does not strip signs
or punctuation that the recognizer failed to delimit. All money is USD,
using the numeric-to-money modifier, not a float-valued Java money field.
Gregorian leap-year checks apply to the non-ISO paths; ISO delegates date
validation later to the modifier. Invalid four-digit matches do not fall
back to two digits. Unknown indicates no successful conversion; an accepted
no-date sentinel yields nothing and can still claim text.

## Exhaustive business rules & branches

Ranges below refer to `stdlib/ari.bas`. Pattern literals themselves are the
source tables at 165–172, 224–242, 520, 533, and 754–756.

| Rule | Lines | Trigger / algorithm | Outcome |
|---|---|---|---|
| ARI-R01 | 47–122 | count leading ASCII spaces only; trim for blank; unquote only paired outer double quotes or slashes; identify slash-paired token; regex match or literal find; normalize both nothing/unknown misses | normalized match text/start/length/groups or unknown |
| ARI-R02 | 151–172,196–242 | use registry order, not textual earliest across date patterns | date ISO, day-month-name, month-name-day, numeric; only numeric needs dialect. Money match precedence brackets, parentheses, CR, DR, trailing minus, −$, $−, leading minus, $, plain. Builtins date/money/integer/decimal/text; dialect date dmy/mdy and money ledger/statement |
| ARI-R03 | 254–301 | scan dot/comma positions; last comma wins European conversion (strip dots, replace comma with dot), else strip commas; trap number() errors and clear; apply negative by zero minus parsed amount | exact number when possible or unknown |
| ARI-R04 | 304–398 | ASCII digit test false out of bounds; find first digit in span or its start; adjacent digits or digit separated by one dot/comma on either side indicate partial match | reject internal pieces of larger number |
| ARI-R05 | 404–472 | scan each money pattern left-to-right, reject overlaps with earlier accepted spans and partial numeric captures; statement dialect flips CR to positive and DR negative; append only convertible values; choose earliest/latest start | value and full match extent, or unknown |
| ARI-R06 | 487–548 | discard partial numeric matches; choose first/last; integer strips grouping separators; decimal uses grouped decimal recognizers first and only falls back to integer when no whole decimal match, not when matched digits fail to convert | numeric value/extent or unknown |
| ARI-R07 | 550–628,661–673 | left-pad digits under ten; apply USD/date modifiers; month name lookup ignoring case; constrain 1–12 and day ≥1 then ≤ actual month length; Feb 29 iff divisible by 4 except century unless divisible by 400 | typed amount/date, month number or zero, validity flag |
| ARI-R08 | 681–742 | first matching pattern in registry wins, then first match thereof; ISO direct; named month invalid/unknown; numeric explicit dialect or infer day when a > 12, else when b > 12; otherwise ambiguous | ISO text and chosen extent or `unknown-month-name`, `invalid-date`, `ambiguous-date`, `no-date-found` |
| ARI-R09 | 753–773 | numeric YY, DMY-name YY, MDY-name YY in that order; if matching no century report two-digit-year; expand with captured separator and explicit century, parse expanded date while retaining original span | value or propagated reason, no-date-found if no pattern |
| ARI-R10 | 779–825 | trim value span, zero extent for blank, locate first trimmed text otherwise; untyped or explicitly text returns trimmed value immediately; last-value guard looks after chosen extent for whitespace-delimited runs of ≥3 asterisks/hash signs | text extent; overflow indicator |
| ARI-R11 | 841–914 | scoped using equal to a built-in dialect changes dialect; otherwise names a custom type; test ordered custom rules; use first group if present/defined and no replacement, otherwise matched text; apply regex replacement when present; dates return even a failed conversion immediately; numeric failure tries later rules; custom base money becomes USD and other non-date bases return numeric | converted value and whole matched extent or `no-rule-matched` |
| ARI-R12 | 916–971 | built-in money/integer/decimal conversion; missing gives named reason; last + later overflow run refuses; dates first wide then short only on no-date-found; if still unknown and configured sentinel is found, return nothing; other effective types fall through to trimmed text | typed value, known missing date, or exact diagnostic reason |
| ARI-R13 | 979–1019 | split physical report by LF; current pending drop takes priority; test formfeed anywhere or regex page break; break line always removed, set remaining drop to drop−1 | clean grid with original line numbers |
| ARI-R14 | 1027–1126 | default section record; custom rule parser requires initial slash and only recognizes arrow after an unescaped slash, preserving escaped pairs; field uses first colon, strips trailing `as TYPE` then trailing `wraps`; section header regex obtains name, repeats, starts, ends | parsed records, missing returns unknown where explicitly guarded |
| ARI-R15 | 1131–1232 | skip blank/comments, terminate below base indent, find child boundary using indentation ignoring only blank lines; recursively parse nested section; rows assigns only holder fields and optional continuation; append field; parse using century/no date or named type binding; ignore unrecognized lines | section AST and next index |
| ARI-R16 | 1235–1370 | default page none/root unknown; find blocks, parse page break/drop, named type base and actions; `mdy` overwrites `dmy` if both found; record out-of-section using; accepted later section replaces earlier root; ignore unknown top-level lines | parsed spec record |
| ARI-R17 | 1382–1490 | collect stray using errors first, then recursive bindings, then recursive fields/row fields; century exactly two digits, no-date token nonempty; binding key must be builtin and value a listed dialect or declared type; reject unknown nonempty field types | ordered validation strings, including admissible names/dialects derived from registry |
| ARI-R18 | 1497–1583 | optional `within columns A-B` clips line first; direct columns inclusive and clamped at right edge; right/left exclude anchor; between finds first anchor then searches for second only in tail; first/last returns whole work span/type; unrecognized/missing anchors return failure | location span/base and separate anchors |
| ARI-R19 | 1594–1746 | parse up/down distances N, A-B, N-, -N, flush; extract optional horizontal locator only after quoted/slash token; normalize `right flush of`; infer type from first/last only when field has no type; try anchor rows in order, offsets in increasing magnitude from lower to upper, bounds check; failed inner locator falls back to whole target line; skip blank span; first non-unknown conversion wins | physical field location plus vertical/horizontal anchor extents; exhausted gives `anchor-not-found` even if an anchor existed |
| ARI-R20 | 1753–1807 | non-vertical wrapping only for untyped/text; collect trimmed nonempty located pieces across block, join with spaces, report first claim and remaining pieces; anchors attached only from first piece; ordinary path scans rows until success, retaining last nonempty conversion reason on failure | resolved field or `not-found`/conversion reason |
| ARI-R21 | 1811–1903 | empty marker does not match; no markers return full block; ends-only splits at exclusive terminator (nonrepeat first only), adds final tail only with nonblank row; start marker included, stop before next end or next start when no explicit end; repeated starts resume at stop index | ordered half-open slices, or no spans |
| ARI-R22 | 1908–2001 | overlay local usings on inherited; in trace mark section start if matching; for fields append unknown diagnostics at block start, otherwise positive-length field claims, any wrapped pieces and positive-length anchors | record fields and trace metadata |
| ARI-R23 | 2005–2067 | frame columns by row fields; skip start marker line then blank lines; group following consecutive nonblank matching continuation lines; resolve row fields and emit diagnostics at first physical line or claims | rows frame with paths `SECTION.rows[I].FIELD` |
| ARI-R24 | 2069–2115 | for an ends-only child under an anchored parent skip parent's first line; recurse over all repeated spans including none, or first nonrepeated; nonrepeated missing adds diagnostic | repeated list, ordinary record or unknown, with nested diagnostics/claims |
| ARI-R25 | 2136–2248 | space and characters below 32 are blank; count each nonblank source position once based on whether any claim covers it; uncovered runs bridge interior blanks but end at preceding nonblank; share line-wide nonblank count; if no content fraction unknown | content/claimed counts, fraction, ordered unclaimed spans |
| ARI-R26 | 2262–2323 | compare distinct path claim pairs on same line with at least one field claim; use strict half-open overlap; mark involved paths then tally every field claim whose path was marked | collision records and involvement rate (unknown if no field values) |
| ARI-R27 | 2329–2360 | root absent before validation; validation before grid; root missing in report has clean line count; run only first root span even if repeating | exact top-level failure or parse result with independent per-field diagnostics |
| ARI-R28 | 2369–2442 | inspect passes failure through, groups diagnostic paths after replacing numeric indices with empty brackets and includes date/century hints; trace computes coverage/collisions only after successful parse | success-only fields and explanatory strings from 2437/2441; failure zeros/unknowns |
| ARI-R29 | 2446–2462 | import reads lines then joins LF; clean_grid parses page options but bypasses root/validation | parse result or list of remaining line text |

## External calls & error propagation

`_to_amount` locally traps number conversion errors (286–293); other regex,
number, date/money modifier, and file-read errors have no local trap.
`parse` distinguishes `spec has no root section`, a single space join of
validation messages, and `root section not found in report` (2340–2354).
Unknown fields/subsections are diagnostics, not whole-parse failures.
Report root and repeated child claims and extent math are part of the
public parity contract, not debugging-only metadata.

## Test-vector seeds

| Vector | Rules | Fixture | Expected oracle |
|---|---|---|---|
| ARI-V01 | R01–R07,R10,R12 | `tests/ari_book_test.bas` and money/integer/decimal cases in `tests/ari_limitations_test.bas` | fixture's required signed exact results, partial-token refusals, and `report.rows[1].open overflow-after-money` reason |
| ARI-V02 | R07–R12,R15–R17 | date/dialect/custom rules in `tests/ari_using_test.bas`, date cases in `tests/ari_limitations_test.bas` | fixture assertions including `unknown-month-name`, scoped dialect precedence, unknown/invalid dates, two-digit-year and no-date sentinel |
| ARI-V03 | R13–R24,R27,R29 | `examples/ari_teller_test.bas` and `examples/ari_delinquency_test.bas` using their tracked fixtures | exact corresponding `.out` content, plus branch/diagnostic assertions in `tests/ari_limitations_test.bas` |
| ARI-V04 | R22–R28 | `tests/ari_trace_test.bas` thin/full spec, overlaps, pagination and coverage controls | traced spans and counts checked against the fixture's hand-derived assertions, not generated transcripts |
| ARI-V05 | R13,R16–R17,R27–R29 | report starts with a page break then a retained line; no root, missing root marker, stray binding | clean_grid retains line independently of root; parse fails with exact reason and counts lines only for unmatched root |

## Open questions, dead code & risks

Caller patterns in page breaks, section/row markers, locators and custom
types use Java 17 `Pattern`; custom replacements use `Matcher.replaceAll`.
The built-in source regexes already use syntax supported by Java. Caller
PCRE2-only constructs such as branch-reset groups, subroutine recursion,
and `\K` are not translated. Java and PCRE2 can differ in Unicode property
and word-boundary behavior, newline/anchor behavior, and advancement after
an empty match. Java replacement escapes and group references apply;
ordinary `$1`–`$9` captures used by the tracked fixtures work in both.
gBASIC compiles with UTF + MATCH_INVALID_UTF, without UCP, and has a PCRE2
match limit; Java strings do not preserve invalid UTF-8 input and Java's
regex API does not expose an equivalent limit. Output positions still count
codepoints, not UTF-16 units.
