# ownership — gBASIC parity contract

## Identity & role

Wave 0 `stdlib/ownership.bas` → `org.gbasic.migration.stdlib.Ownership`.
Local SEC 13F holdings and 13D/G events; used by `examples/ownership_13f_test.bas`,
`examples/ownership_stakes_test.bas` and the unstructured-stake negative.
Loads built-in `xml` (30); does not acquire SEC filings.

## Entry contract

| Export | Ordered read-only inputs | Result |
|---|---|---|
| `report_13f` | XML path or file reference; filing date ISO string | frame of holdings |
| `delta` | prior and current holdings frames | ordered quarter-over-quarter frame |
| `stake` | XML path or file reference; filing date ISO string | one beneficial ownership event |
| `stakes` | list of event records | events frame in caller order |

No globals, exit statuses or network. Java uses Path or caller-owned InputStream.

## Files, keys & record layouts

File I/O is strictly read-only. `report_13f` looks for local name
`infoTable` anywhere in XML, materializes one subtree at a time, and
reads `nameOfIssuer`, `cusip`, `value`, `shrsOrPrnAmt/sshPrnamt` (58–71).
Frame columns are `issuer,cusip,value,shares` (72–77).
`delta` matches on exact string CUSIP; outputs
`cusip,issuer,status,prior_shares,shares,delta_shares,prior_value,value,delta_value` (153–163).
`stake` produces `form,amended,filer,percent,issuer_name,issuer_cik,cusip,event_date,filed`
in assignment order; `stakes` uses `filer,form,percent,filed,amended,issuer_cik,issuer_name,cusip,event_date`.
The following local-name paths are relative to the document element:

| Field | Path candidates in order |
|---|---|
| submission type (228) | headerData/submissionType |
| filer (245–248) | formData/coverPageHeaderReportingPersonDetails/reportingPersonName; formData/reportingPersons/reportingPersonInfo/reportingPersonName |
| percent (249–256) | formData/coverPageHeaderReportingPersonDetails/classPercent; formData/reportingPersons/reportingPersonInfo/percentOfClass |
| issuer name (258) | formData/coverPageHeader/issuerInfo/issuerName |
| issuer CIK (259–262) | formData/coverPageHeader/issuerInfo/issuerCik; formData/coverPageHeader/issuerInfo/issuerCIK |
| CUSIP (263–266) | formData/coverPageHeader/issuerInfo/issuerCusip; formData/coverPageHeader/issuerInfo/issuerCusips/issuerCusipNumber |
| event date (267–270) | formData/coverPageHeader/eventDateRequiresFilingThisStatement; formData/coverPageHeader/dateOfEvent |

## Precision, date & quirk notes

CUSIPs and CIKs remain strings, retaining zeros. Filed date comparison is
lexicographic and cutoff inclusive for whole dollars. Stake percent, when
absent, is the literal string `unknown` (not the missing-value sentinel).
Value-only changes do not affect status. XML text is ASCII-whitespace trimmed
after combining descendants. Namespace prefixes do not participate in path
comparisons.

## Exhaustive business rules & branches

Ranges below refer to `stdlib/ownership.bas`.

| Rule | Lines | Trigger | Calculation | Output |
|---|---|---|---|---|
| OWNERSHIP-R01 | 34–39 | filed before 2023-01-03 vs at/after | multiply numeric value by 1000 vs leave unchanged | whole dollars |
| OWNERSHIP-R02 | 58–78 | next matching start element or EOF | consume whole subtree before resuming; convert value and shares with number; close reader at EOF | four columns in document order, empty when no match |
| OWNERSHIP-R03 | 42–51,91–133 | current CUSIP missing in prior, or first match | new gets prior zeros and current deltas; match subtracts prior amounts and tests shares-only equality | current entries in current order (including duplicates); current issuer |
| OWNERSHIP-R04 | 135–164 | prior CUSIP absent from current | append after all current rows with prior issuer; current zeros and negated deltas | `exited` rows in prior order |
| OWNERSHIP-R05 | 203–217 | first path whose first match has nonempty text, or all absent/empty | check alternatives in order; do not search another match of the same path if the first is empty | text or empty string |
| OWNERSHIP-R06 | 226–244 | no submission type; type contains neither token; otherwise | refuse first two, prefer 13D when both tokens present; amended if contains /A | two exact errors below or form and amendment |
| OWNERSHIP-R07 | 245–273 | each alternative; percent missing or found | read path table above; parse nonempty percent; copy filed unchanged | event with empty absent strings and literal `unknown` percent |
| OWNERSHIP-R08 | 281–299 | empty or nonempty input rows | allocate all columns; append row's fields in caller order | event frame, unknown for a missing row field |

## External calls & error propagation

`xml.reader/skip_to/subtree/find/text/close` handle streaming holdings; `xml.parse_file`
and `xml.find/text` read stake. Missing required holdings nodes raise from
`xml.text(unknown)`; invalid XML, missing files and numeric conversion errors
propagate. Stake explicitly raises `ownership.stake: not a structured 13D/13G filing (no headerData/submissionType; pre-2025 text filings are out of scope)`
or `ownership.stake: submissionType 'TYPE' is not a Schedule 13D or 13G`.
No traps or retries; external XML entity expansion is not allowed.

## Test-vector seeds

| Vector | Rules | Input | Expected |
|---|---|---|---|
| OWNERSHIP-V01 | R05–R08 | two tracked Trinity documents plus a synthetic change in filing form | unchanged `examples/ownership_stakes_test.out` |
| OWNERSHIP-V02 | R01–R04 | adjacent holdings at cutoff and one day before; current has a new, changed and value-only row; a prior ticker exits | 1000× before cutoff; current-first statuses new/changed/unchanged then exited |
| OWNERSHIP-V03 | R02,R05–R08 | empty XML, missing holdings field, missing or invalid form, missing percent, duplicate matching nodes | holdings empty or exact categorized refusal; stake percent literal unknown; first matching path text; empty frame retains columns |

## Open questions, dead code & risks

The acquisition wrappers and other members of multi-person filings are
explicitly out of scope at 22–28 and 188–198. Standard Java XML rejects
DOCTYPEs entirely rather than exposing the interpreter's libxml2
DTD/diagnostic machinery; no tested filing needs a DOCTYPE.
