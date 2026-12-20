# FinioCamt — ISO 20022 camt.053 bank-to-customer statement adapter

## 1. Identity & Role
- **Program:** `finio_camt` (`stdlib/finio_camt.bas`, 938 lines)
- **Target Java class:** `org.gbasic.migration.stdlib.FinioCamt`
- **Wave / Batch:** Wave 1 / `wave-1-04-finance-data-io`
- **Domain:** ISO 20022 `camt.053.001.08` XML bank statement adapter registered with `finio`.
- **Dependencies:** `finio` (`org.gbasic.migration.stdlib.Finio`), `xml` (`org.gbasic.migration.runtime.GbXml`), `money` (`org.gbasic.migration.runtime.Money`).
- **Callers:** Consumers registering `FinioCamt.adapter()` in a `Finio.Registry` (source tests: `tests/finio/camt_test.bas`, `tests/finio/camt_totals.bas`).

## 2. Entry Contract
Library module with no global state. Exported functions:
- `namespace_prefix() -> String` (`65-67`)
- `revisions() -> List<String>` (`74-76`)
- `recognise(text) -> Map<String, Object>` (`85-117`)
- `read_source(src, revision) -> Map<String, Object>` (`154-259`)
- `validate_doc(doc) -> List<Map<String, Object>>` (`594-675`)
- `entry_totals(recs, st) -> Map<String, Object>` (`681-740`)
- `balance_of(recs, st, code) -> Map<String, Object> | UNKNOWN` (`759-770`)
- `write_doc(doc) -> Map<String, Object>` (`847-854`)
- `registry_entry() -> Map<String, Object>` (`858-924`)
- `adapter() -> Finio.Adapter` (`926-937`)

## 3. Files, Keys & Record Layouts
- XML parsed with `xml.parse(src.text, { positions: true })`.
- Locations: `finio.location("xml", { path, occurrence [, line, byte_offset, byte_length] })` — `byte_offset = n.byte_start`, `byte_length = n.byte_end - n.byte_start` when present on `n`. Absent elements omit `line`, `byte_offset`, `byte_length`.
- Record kinds in `records`:
  - `group_header` (`BkToCstmrStmt/GrpHdr`, occ 0): `message_id`, `created`, `recipient`.
  - `statement` (`BkToCstmrStmt/Stmt`, occ `si`): `statement_id`, `created`, `account_iban`, `account_other`, `currency`, `owner`, `servicer_bic`, `from_date`, `to_date`.
  - `balance` (`BkToCstmrStmt/Stmt/Bal`, occ `bi`): `code` (`Tp/CdOrPrtry/Cd`), `amount` (`Amt` with `Ccy`), `indicator` (`CdtDbtInd`), `date` (`Dt/Dt`).
  - `summary` (`BkToCstmrStmt/Stmt/TxsSummry`, occ `si`): `total_entries`, `credit_entries`, `credit_sum` (in statement `ccy`), `debit_entries`, `debit_sum` (in statement `ccy`).
  - `entry` (`BkToCstmrStmt/Stmt/Ntry`, occ `ei`): `reference`, `amount`, `indicator`, `status`, `booking_date`, `value_date`, `domain`, `family`, `end_to_end_id`, `account_servicer_ref`, `debtor`, `creditor`, `remittance` (`Ustrd` lines joined with `\n`), `referred_documents` (all-steps list of `Strd/RfrdDocInf/Nb`), `counterparty` (`debtor` if `CRDT`, `creditor` if `DBIT`, else `unknown` at `creditor.location`).
- `entities`: `{ header: idx|UNKNOWN, statements: [{ statement, balances, summary, entries, currency }] }`.

## 4. Precision, Date & Quirk Notes
- All amounts (`Amt`, `Sum`) are parsed directly from decimal text into `Money` (exact fixed-point, no `double`).
- `xml.find_all` with multi-step paths searches only under the first match of earlier steps; `_find_all_steps` (`358-370`) walks every match at each `/` step for `referred_documents`.
- `_txdtls_loss` (`382-405`): if `NtryDtls/TxDtls` has >1 match, emits one `uninterpreted` loss note for the batched entry; for `all[0]`, walks leaf elements and emits an `uninterpreted` loss note for every leaf with non-empty trimmed text whose relative path is not in `_txdtls_interpreted()`.
- `byte_fidelity: false`: `write_doc` re-parses `doc.source.text` and re-serializes via `xml.encode(..., false)` with a `narrowed` loss note explaining byte differences.
- Multi-currency safety: `entry_totals` excludes entries whose currency differs from `st.currency` (setting `usable = false` and adding an `uncountable_entry` issue) so `Money` addition never throws across currencies; `validate_doc` also reports `entry_currency`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| CAMT-R01 | `65-76` | `namespace_prefix` / `revisions` | Constants | `"urn:iso:std:iso:20022:tech:xsd:camt.053.001."` / `["camt.053.001.08"]` |
| CAMT-R02 | `85-94` | `recognise`: empty or missing prefix | Return unknown | `{ classification: "unknown", reasons }` |
| CAMT-R03 | `95-99` | `recognise`: no digits after prefix | `_version_at` returns `unknown` | `{ classification: "possible", reasons }` |
| CAMT-R04 | `100-109` | `recognise`: no `<Document` | `rev = "camt.053.001." + ver` | `{ classification: "possible", revision: rev, reasons }` |
| CAMT-R05 | `110-116` | `recognise`: `<Document` present, `<BkToCstmrStmt` absent/present | `"strong"` if absent, `"exact"` if present | `{ classification: "strong"|"exact", revision: rev, reasons }` |
| CAMT-R06 | `154-259` | `read_source(src, rev)` | Parse XML with positions; extract `GrpHdr`, each `Stmt`, its `Bal`, `TxsSummry`, `Ntry`, `counterparty`, and `_txdtls_loss` | `{ records, entities, loss }` |
| CAMT-R07 | `283-352` | `_xml_loc`, `_text_field`, `_lines_field`, `_list_field` | Build XML location with optional `line`/`byte_offset`/`byte_length`; distinguish absent vs blank vs ok | Field record |
| CAMT-R08 | `358-370` | `_find_all_steps` | Breadth-first expansion across `/` path segments | List of matching element nodes |
| CAMT-R09 | `377-435` | `_txdtls_loss`, `_leaves` | Report batched `TxDtls` (>1) and uninterpreted text-bearing leaf elements under `all[0]` | List of `finio.loss_note` |
| CAMT-R10 | `437-577` | `_number_field`, `_amount_field`, `_sum_field`, `_money`, `_is_decimal`, `_all_digits`, `_text_of` | Exact decimal validation and `Money.of` parsing; `Amt` requires `Ccy` attribute, `Sum` inherits statement `ccy` | Typed field record |
| CAMT-R11 | `594-675` | `validate_doc(doc)` | Per statement: check `OPBD` (`missing_opening_balance`), `CLBD` (`missing_closing_balance`), `entry_totals` (`unusable`), `opening + credits - debits == closing` (`balance_movement`), optional `TxsSummry` counts & sums (`summary_entry_count`, `summary_credit_total`, `summary_debit_total`), per-entry currency (`entry_currency`) and indicator (`missing_indicator`, `unknown_indicator`) | Flat list of issue maps |
| CAMT-R12 | `681-770` | `entry_totals`, `balance_of`, `_zero`, `_why_of` | Sum `CRDT` and `DBIT` entries in `Money`, default missing side to `Money.of(ccy, "0")`; lookup first balance with matching `code` and `amount.status == "ok"` | Totals map / balance map or `UNKNOWN` |
| CAMT-R13 | `772-814` | `_compare`, `_compare_money`, `_flatten` | Compare count or `Money` summary field against computed value | Issue list |
| CAMT-R14 | `847-854` | `write_doc(doc)` | `xml.encode(xml.parse(doc.source.text), false)` + `narrowed` loss note | `{ text, loss }` |
| CAMT-R15 | `858-937` | `registry_entry`, `adapter` | Metadata (`id="iso20022.camt053"`, `state="discovered"`, `byte_fidelity=false`) and `Finio.Adapter` | Metadata / `Finio.Adapter` |

## 6. External Calls & Error Propagation
- Calls `finio.location`, `finio.loss_note`, `finio.describe_location`, `finio.adapter`, `xml.parse`, `xml.find`, `xml.find_all`, `xml.text`, `xml.attr`, `xml.encode`, `money.of`.
- `_money` traps currency/parse errors and returns `UNKNOWN`. XML syntax errors propagate from `GbXml.parse`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| CAMT-V01 | R01–R05 | `tests/finio/camt/statement.xml`, empty, non-camt, no version, no `<Document`, no `<BkToCstmrStmt`, version `001.02` | `exact` (`camt.053.001.08`), `unknown`, `unknown`, `possible`, `possible`, `strong`, `exact` (`camt.053.001.02`, refused by `finio.read_text` as unimplemented revision) |
| CAMT-V02 | R06–R12 | `tests/finio/camt/statement.xml` (multi-statement / multi-currency) | Validates with 0 issues; `OPBD + credits - debits == CLBD` per statement; `counterparty` = `debtor` for `CRDT`, `creditor` for `DBIT`; XML locations include `line`, `byte_offset`, `byte_length` |
| CAMT-V03 | R08–R09 | Entry with multiple `Strd/RfrdDocInf/Nb`, multiple `Ustrd`, multiple `TxDtls`, and uninterpreted `TxDtls` leaves | `referred_documents` has all doc numbers; `remittance` joins with `\n`; `loss` has batched `TxDtls` note + uninterpreted leaf notes |
| CAMT-V04 | R10–R13 | Missing `OPBD`/`CLBD`, balance mismatch, summary mismatch, wrong entry currency, missing/unknown `CdtDbtInd`, missing `Ccy` on `Amt`, invalid decimal | Exact issue codes and `unreadable_entry`/`uncountable_entry` without throwing |
| CAMT-V05 | R14–R15 | `write_doc` on `statement.xml` then re-read via `finio.read_text` | `loss` has 1 `narrowed` note; re-parsed document validates with 0 issues and identical statement balances/totals |

## 8. Open Questions, Dead Code & Risks
- `GbXml.parse(text, Map.of("positions", true))` must supply `line`, `byte_start`, `byte_end` on element maps; verify exact keys in `GbXml.java` during conversion.
- All lines `1..938` are reachable and mapped.
