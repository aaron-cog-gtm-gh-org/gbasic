# Finio pain.001 — Wave 2

## Accepted Java diagnostic difference

For malformed markup `<a &>`, run from the repository root:
`GBASIC_PATH=stdlib ./gbasic java/src/test/resources/wave-2-08-diagnostics.bas finio_pain001.bad-markup`.
Native and Java both exit 1 with empty stdout and locate the error at
`stdlib/finio_pain001.bas:82:5`. Native libxml2 says
`xml: Extra content at the end of the document (line 1, column 4)`.
Java 17 StAX prints the following diagnostic instead:

```text
runtime error at stdlib/finio_pain001.bas:82:5: xml: ParseError at [row,col]:[1,4]
Message: Element type "a" must be followed by either attribute specifications, ">" or "/>". (line 1, column 4)
```

`AutomationLabDiagnosticsTest.painMalformedMarkupReportsAcceptedStaxDiagnostic`
pins the Java result. Parser-specific text for this case is an accepted divergence.

## Identity and entry
`stdlib/finio_pain001.bas:42–538`; ISO 20022 SEPA credit-transfer adapter. Uses Finio, FinioIso20022 and the native XML API. Exports revisions, recognise, read_source, validate_doc, scheme_limits, classify_write, write_doc, registry_entry and adapter; block_total is the named helper at line 228. Accepts raw source/Finio document values, not file paths. No direct stdout, external connection, file opens/writes or global state. The framework may write returned bytes.

## Records and rules

| Rule | Lines | Contract |
|---|---|---|
| PAIN-01 | 46–77 | Advertise pain.001.001.03. Recognise bytes: empty/no declared namespace/other family return unknown with reasons; matching family declares revision, absent literal `<Document` gives possible, absent literal `<CstmrCdtTrfInitn` gives strong, both exact. No XML parse for recognition. |
| PAIN-02 | 81–137 | Parse input and use relative paths under CstmrCdtTrfInitn. Optional GrpHdr record first, then each PmtInf record followed by its CdtTrfTxInf records. Each has zero-based index and occurrence local to group, kind, relative source path and fields. Return records, entities {header (unknown if missing),blocks[{payment_info:index,transactions:[indexes]}]}, empty loss. Revision argument does not change parse. |
| PAIN-03 | 152–226 | Missing header/no blocks produce errors first. For each block append amount and currency problems, validate row count always, and check CtrlSum only when block usable. Accumulate usable blocks only; mismatch currency across blocks invalidates group sum and adds mixed_currency_message. For each block's transactions require readable EndToEndId and creditor IBAN. Finally check message count and, only if usable and total known, group sum. Flatten helper issue arrays one level preserving order. |
| PAIN-04 | 228–309 | Unreadable amount or mixed block currency marks unusable and adds a located issue. First readable amount supplies currency and total; later same-currency amounts add as Money, never binary64. Count compares exact native number equality; unreadable count carries raw, mismatch carries parsed value. Sum converts stated decimal via iso.money_of; missing, invalid decimal and wrong amount have different fields/messages. Format expected/found money at 2 places, not necessarily the currency minor scale. |
| PAIN-05 | 330–413 | Limits 70 creditor/debtor name, 140 remittance, 35 E2E/instruction/payment info/message ids. Measure Unicode characters of ok fields only. Report losses in header/block/transaction field order, with record/concept/length/limit/why. Readable non-EUR amount is impossible regardless of losses. |
| PAIN-06 | 415–455 | Representable text or impossible reasons then losses, joined by semicolon-space. Direct writer refuses impossible; otherwise returns original bytes, one narrowed loss note per loss, does not truncate or originate any XML. Framework independently refuses lossy without override. |
| PAIN-07 | 458–538 | Registry identity iso20022.pain001 and source/review metadata verbatim; adapter connects recognition, read, validation, classification and writer, declares byte and semantic fidelity. |

### Field layout
Header, lines 90–96: message_id/MsgId, created/CreDtTm, number_of_transactions/NbOfTxs (number), control_sum/CtrlSum, initiating_party/InitgPty/Nm.
Payment_info, lines 103–114: payment_info_id/PmtInfId, payment_method/PmtMtd, batch_booking/BtchBookg, number_of_transactions/NbOfTxs (number), control_sum/CtrlSum, service_level/PmtTpInf/SvcLvl/Cd, requested_execution_date/ReqdExctnDt, debtor/Dbtr/Nm, debtor_iban/DbtrAcct/Id/IBAN, debtor_bic/DbtrAgt/FinInstnId/BIC, charge_bearer/ChrgBr.
Transaction, lines 120–127: instruction_id/PmtId/InstrId, end_to_end_id/PmtId/EndToEndId, amount/Amt/InstdAmt (Money and Ccy), creditor/Cdtr/Nm, creditor_iban/CdtrAcct/Id/IBAN, creditor_bic/CdtrAgt/FinInstnId/BIC, remittance/RmtInf/Ustrd. Otherwise fields are text status/value/raw/location records from ISO helpers. BICFI is not implicitly equivalent to BIC here.

### Vectors and error propagation
`./tests/run_finio_pain001.sh`: local corpus including multiple blocks, broken count/sum, mixed currency, scheme losses and foreign samples. Seed recognition with empty/XML with no namespace/wrong family/matching revision at all confidence levels; read two blocks and check index/occurrence; break both counts and both sums and assert sequencing; mixed currency with missing E2E/IBAN; names at 70 and 71 Unicode code points, USD+overlength taking impossible precedence and direct-writer refusal, lossy allow/refuse and byte-identical re-emission including line endings. Malformed XML parse and Money overflow propagate from dependencies; not validation records invented by the adapter.
