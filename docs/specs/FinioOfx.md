# FinioOfx — Open Financial Exchange adapter

Source: [stdlib/finio_ofx.bas](../../stdlib/finio_ofx.bas), wave 1,
batch `wave-1-05-finance-data-io`. Loads `finio` (48–50); callers include
the finance adapter registry and [native OFX suite](../../tests/finio/ofx_test.bas).
The library has no globals, direct file access, or console output. It consumes
original source bytes; neither dialect is rewritten or passed to an XML parser.

## Interface and layouts

| Export (source lines) | Read-only inputs → result (field order) |
|---|---|
| `dialects`, `revisions` (52–63) | No arguments → `sgml, xml`; implemented versions `102, 200, 203, 211`. |
| `recognise` (67–104) | Byte string → `classification, [revision], [dialect], reasons`; possible results put dialect before reasons and omit revision. |
| `scan` (156–227) | Byte string → ordered events. Close: `kind,name,path,at`; open: `kind,name,path,occurrence,at`; leaf: `kind,name,path,occurrence,value,raw,at`. |
| `read_source` (292–338) | Finio source and revision (ignored here; Finio dispatch checks it) → `records, entities, loss`. |
| `validate_doc` (517–641) | Document with records and entities → ordered issues; fields are `code,severity,record,[concept],message,[found],[expected]`. |
| `write_doc` (690–692) | Document with retained source → `text,loss` (original bytes and empty list). |
| `registry_entry`, `adapter` (696–760) | No args → metadata, then a Finio adapter bound to recognition/read/validate/write, both fidelity flags true. |

Records: `index,kind,element,path,occurrence,fields,first_child`. Fields are
keyed by element name, and contain `status,value,raw,location`, with amount
fields adding `currency[,why]`. Location is `kind:"xml",path,occurrence`
(no byte position in that record). Entity record: `signon,statements`;
each statement: `statement,transactions,balances,account,status,period`.
Indices, path occurrences and scan offsets are zero-based. Loss is always
empty. No arithmetic validation against balances: OFX has no control total.

## Line-cited rules

All line references below refer to `stdlib/finio_ofx.bas`.

| Rule | Lines | Trigger → action and result |
|---|---|---|
| R01 | 52–104 | Empty → unknown with empty-source reason. Search case-sensitively anywhere for `<?OFX` before considering `OFXHEADER:`. PI without literal `<OFX>` → possible XML; with it → exact XML. No PI or header → unknown. SGML header without root → possible; with root and DATA other than OFXSGML → strong; with expected DATA → exact. Missing header values remain empty strings. |
| R02 | 106–147 | Header takes first global key hit, scans to CR/LF/end, then trims. PI searches from its start for literal `VERSION=` (not bounded by PI), skips one leading double quote, reads to double quote, ASCII space, question mark or end; does not trim. |
| R03 | 156–227, 255–281 | Find next `<` then next `>`; stop quietly if absent. Skip instructions/declarations whose first tag byte is ?/!. Closing name trimmed; pop and emit only when equal to top (unmatched closes ignored). Opening name is entire trimmed tag, including attributes or slash. Read original bytes until next < or EOF. Assign per-path occurrence to every opening, regardless of classification. Nonblank trimmed payload → leaf. Blank → leaf if exact closer is absent or next tag; else aggregate and push. Open/close paths have no leading slash for close, but root opening path begins with slash. No entity unescaping or synthetic closes at EOF. |
| R04 | 292–338, 458–497 | Open collector for SONRS, STMTRS/CCSTMTRS, STMTTRN, LEDGERBAL/AVAILBAL, BANKACCTFROM/CCACCTFROM, STATUS or BANKTRANLIST; capture record count as first_child. Every CURDEF leaf updates document-wide currency, even outside collectors; no reset at statement boundaries. Assign leaves to innermost collector; repeat field overwrites previous value. Only close matching top collector emits in close order. Other elements are not emitted as records. |
| R05 | 361–408, 657–682 | Non-TRNAMT/BALAMT → ok text, including blank. Amount: blank → unknown value/currency; ASCII digits with optional leading sign and at most one dot, at least one digit, no exponent; otherwise invalid with decimal explanation. Valid decimal with blank CURDEF → invalid without currency. Money constructor refusal (unknown currency, overflow or unsupported precision) caught and cleared, preserving CURDEF and reporting currency not known. Otherwise ok exact money; retain original raw bytes and path/occurrence in every branch. |
| R06 | 419–456 | Last signon wins. Each statement consumes descendants in the half-open interval [first_child,index). Append transaction/balance indices in close order, last account and period win, first status wins. Missing singular entries are unknown. |
| R07 | 517–542 | Iterate every status first. Missing CODE → status_missing_code. Any string other than literal 0 → status_not_ok with location and optional MESSAGE suffix (even empty). |
| R08 | 552–578 | Union all attached indices, count unattached transactions, emit one unmodelled_statement at first orphan with count as text. No per-transaction checks for orphans. |
| R09 | 579–615, 643–648 | For each statement reset seen FITIDs. Missing → missing_fitid; each repeat including empty string → duplicate_fitid; unique first occurrence recorded. Then missing TRNAMT → missing_amount, non-ok → amount_not_decimal with original raw text and field why or default empty reason. |
| R10 | 616–655 | If period and posted/start/end fields exist and each has 8+ bytes, compare leading eight bytes lexically; below start or above end → warning posted_outside_period. Bounds inclusive; no date validation or timezone conversion. |
| R11 | 690–760 | Write retained text unchanged (including alternate encodings, line endings and dialect); no originating a statement. Metadata records FDX sources and licence caveats, lookup status, MIT foreign fixtures and periodic review. Known revisions also include 103, 151, 160 and 202; never imply these are implemented. No write-classifier callback. |

Finite exact currency storage is delegated to Money; Java's currency inventory
comes from its runtime rather than the native table and registration state.
Dates remain text, including OFX timezone suffixes. Java decodes field values
as UTF-8 but keeps their untrimmed input bytes separately, even when invalid
UTF-8 is encountered. Recognition strength does not imply revision support.
Validation issues are returned, not stderr warnings; the library does not set a
process exit status. The Finio dispatcher raises unsupported revisions before
calling the reader, with a stackless exception located at `stdlib/finio.bas:859:9`.
No executable dead code; the unknown kind fallback
(486) is unreachable through the current collector whitelist.

## Test-vector seeds

| Vector | Rules | Input → oracle |
|---|---|---|
| O01 | R01–R02 | Generated SGML/XML fixtures → exact versions 102/211. Empty, CSV, missing root, unexpected DATA, missing version, PI before SGML fallback → exact reasons and classification. Unsupported 999 → Finio refusal. |
| O02 | R03–R04 | Empty element with/without matching immediate close, repeated path, multibyte value before tag, comment/PI, attributed/self-closing tag and truncated tag → literal events/byte offsets. Incomplete collector never emitted. |
| O03 | R04–R06 | SGML/XML fixture → same hierarchy and money; account/status/period indices and later CURDEF; test missing currency, unsupported currency and amount syntax/scale. |
| O04 | R07–R10 | Nonzero and missing status, duplicate/missing IDs, invalid/missing amount, orphan, outside/inclusive period → native issue order, messages and locations. |
| O05 | R11 | Both dialects and byte sequences containing non-UTF-8 → identical write bytes. Registry metadata → known/implemented mismatch intentional and correct callback wiring. |
