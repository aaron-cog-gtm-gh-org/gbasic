# xml_form4_test — EDGAR Form 4 navigation

## 1. Identity & Role

Wave 0, batch `wave-0-29-xml`. Source: `examples/xml_form4_test.bas`.
Target: `org.gbasic.migration.examples.XmlForm4Test`. The example suite
runs this native-XML demonstration of extracting filing fields and
distinguishing missing paths, missing attributes, and empty text.
Stdout oracle: `examples/xml_form4_test.out`.

## 2. Entry Contract

`program main(args)` does not use or mutate its CLI argument array
(`examples/xml_form4_test.bas:5-49`). No stdin, library exports, or
persistent globals. The program reads one fixture, prints 14 lines and
exits successfully on that fixture, including an intentionally handled
`xml.text` error. No writes or artifacts.

## 3. Files, Keys & Record Layouts

`xml.parse_file` reads repository-relative
`examples/fixtures/edgar/form4_sample.xml` (source line 7), a sequential,
read-only XML document; no keyed file, locks, or retries. Root
`ownershipDocument` holds `documentType`, `issuer`,
`reportingOwner/reportingOwnerId`, and
`nonDerivativeTable/nonDerivativeTransaction` nodes in document order.
The program reads `issuerTradingSymbol`, `rptOwnerCik`, `rptOwnerName`,
and each selected transaction's `securityTitle/value`,
`transactionCoding/transactionCode`, `transactionAmounts/transactionShares/value`,
and optional `transactionAmounts/transactionPricePerShare/value`.
The inline record fixture at source line 37 is `rec` with ordered
attributes `id="42"`, `kind="sale"` and child `n` with text `x`.
XML lookups operate on node records, not database keys.

## 4. Precision, Date & Quirk Notes

The loop uses a zero-based index initialized to exact integer zero; count
and increment stay exact. CIK, share count and price are XML strings
(`0001780525`, `0000320193`, `30104`, `296.42`, etc.), not parsed or
rounded numbers. No date calculation. A missing `value` under the first
transaction's price container is not the same as missing the container
itself (`examples/fixtures/edgar/form4_sample.xml:56-58`).
`xml.text` of a matched empty element is empty; `xml.text(unknown)`
raises (`src/modules/xml.c:911-942`).

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| F4-R01 | `examples/xml_form4_test.bas:5-13` | Entry | Load XML, parse fixture, find each of the four header fields and extract text | `doc_type=4`, `symbol=AAPL`, `owner_cik=0001780525`, `owner_name=Newstead Jennifer` |
| F4-R02 | `examples/xml_form4_test.bas:15-22,29-31` | After headers, then while `i < count(txns)` | Find all nonderivative transactions, print count, initialize `i=0`; for each, extract title, code and shares, print current row and increment. If count is zero or exhausted, skip body | `nonderiv_txn_count=2`, then golden rows 6–7 (two leading spaces per row) |
| F4-R03 | `examples/xml_form4_test.bas:24-29` | Required fields extracted | Find optional price value, set `price=""`; if not unknown replace with text, otherwise leave empty | Transaction 0 `price=[]`; transaction 1 `price=[296.42]`. Other row fields are derived from that row, not from a prior one |
| F4-R04 | `examples/xml_form4_test.bas:34` | Loop complete | Select the first child via `issuer/*` | `wildcard_symbol=0000320193` (first child is `issuerCik`, not ticker) |
| F4-R05 | `examples/xml_form4_test.bas:37-40` | Inline record parsed | Read both present attributes; ask for absent key with and without an explicit default | `attr_id=42 attr_kind=sale`, `attr_missing_unknown=true`, `attr_default=none` |
| F4-R06 | `examples/xml_form4_test.bas:43-44` | Nonexistent path | Check `find` is unknown; count all matches | `find_miss_unknown=true`, `find_all_miss_empty=0` |
| F4-R07 | `examples/xml_form4_test.bas:45-49` | Find `nope`, then use unknown as text input | Arm resume-next; failed assignment resumes at the print; check error message contains exact phrase `xml.text was given unknown`; clear error | `text_of_unknown_raises=true`; no unhandled error |

## 6. External Calls & Error Propagation

Native calls: `xml.parse_file`, `xml.parse`, `xml.find`,
`xml.find_all`, `xml.text`, and `xml.attr`. Builtins: `count`,
`string`, `is_unknown`, `contains`, `print`, and `error.clear`.
File/parse and unexpected extraction failures before line 45 are not caught;
do not turn a missing required field into empty text. The intended failure
at line 46 is domain `xml`, code 5001. A missing optional price is guarded
before calling text and does not raise.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded records | Expected outputs & mutations |
|---|---|---|---|
| F4-V01 | F4-R01–R07 | Run against checked-in Form 4 and inline record | Exact `examples/xml_form4_test.out`; fixture unchanged |
| F4-V02 | F4-R01, R04 | Fixture headers and issuer ordering (fixture lines 2–21) | Golden lines 1–4 and 8; both CIK strings retain leading zeroes |
| F4-V03 | F4-R02, R03 | Fixture transactions (fixture lines 39–109) | Count 2; `  txn0 security=Common Stock code=M shares=30104 price=[]`; `  txn1 security=Common Stock code=F shares=16238 price=[296.42]` |
| F4-V04 | F4-R02 | Supplemental in-memory root with required headers/issuer and empty `nonDerivativeTable` | `nonderiv_txn_count=0`; no `txn` rows; no change to input |
| F4-V05 | F4-R05–R07 | Inline record; missing key and path; pass missing find result to text | Attribute and absence output matches golden lines 9–14; error is cleared at end |

## 8. Open Questions, Dead Code & Risks

Comments at source lines 1–4, 9, 23, 33, 36, and 42 are non-executable.
The checked-in file exercises both price branches; zero transactions
are not exercised in the golden. The price extraction must navigate down
to `value`, not read text from a container with a footnote. Keep fixture
resolution separate from data extraction so tests can supply a fixture root
without altering the program's repository-relative path.
