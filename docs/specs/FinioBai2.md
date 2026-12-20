# FinioBai2 — BAI2 cash management balance reporting adapter

## 1. Identity & Role
- **Program:** `finio_bai2` (`stdlib/finio_bai2.bas`, 805 lines)
- **Target Java class:** `org.gbasic.migration.stdlib.FinioBai2`
- **Wave / Batch:** Wave 1 / `wave-1-04-finance-data-io`
- **Domain:** BAI2 delimited/variable-length cash management balance and transaction report adapter registered with `finio`.
- **Dependencies:** `finio` (`org.gbasic.migration.stdlib.Finio`).
- **Callers:** Consumers registering `FinioBai2.adapter()` in a `Finio.Registry` (source tests: `tests/finio/bai2_test.bas`, `tests/finio/bai2_totals.bas`).

## 2. Entry Contract
Library module with no global state. Exported functions:
- `record_codes() -> List<String>` (`50-52`)
- `record_kind(code) -> String` (`54-80`)
- `recognise(text) -> Map<String, Object>` (`84-142`)
- `read_source(src, revision) -> Map<String, Object>` (`238-288`)
- `validate_doc(doc) -> List<Map<String, Object>>` (`557-623`)
- `account_total(recs, account) -> Map<String, Object>` (`648-674`)
- `write_doc(doc) -> Map<String, Object>` (`714-727`)
- `registry_entry() -> Map<String, Object>` (`731-791`)
- `adapter() -> Finio.Adapter` (`793-804`)

## 3. Files, Keys & Record Layouts
- Framing: `terminated` with `record_terminator: "/"`.
- Record codes: `"01"` (`file_header`), `"02"` (`group_header`), `"03"` (`account_identifier`), `"16"` (`transaction_detail`), `"49"` (`account_trailer`), `"88"` (`continuation`), `"98"` (`group_trailer`), `"99"` (`file_trailer`), else `"unknown"`.
- Locations: `finio.location("delimited", { row, column })`.
- Record structures:
  - `01`: `sender_id`(1), `receiver_id`(2), `file_creation_date`(3), `file_creation_time`(4), `file_id`(5), `physical_record_length`(6, count), `block_size`(7, count), `version_number`(8).
  - `02`: `ultimate_receiver_id`(1), `originator_id`(2), `group_status`(3), `as_of_date`(4), `as_of_time`(5), `currency_code`(6), `as_of_date_modifier`(7).
  - `03`: `customer_account_number`(1), `currency_code`(2), `summaries` repeating from field 3: `(type_code, amount, item_count, funds_type)` stepping by `4 + _funds_extra(f, j + 3, row)`.
  - `16`: `type_code`(1), `amount`(2), `funds_type`(3), then `after = 4 + _funds_extra(f, 3, row)`: `bank_reference_number`(after), `customer_reference_number`(after+1), `text`(rest from `after + 2`, commas preserved, from `r.raw`).
  - `49`: `account_control_total`(1, amount), `number_of_records`(2, count).
  - `98`: `group_control_total`(1, amount), `number_of_accounts`(2, count), `number_of_records`(3, count).
  - `99`: `file_control_total`(1, amount), `number_of_groups`(2, count), `number_of_records`(3, count).
  - `88`: `continues` set to index of parent record; its fields `[1..]` are appended to the parent record's field array.

## 4. Precision, Date & Quirk Notes
- **Slash folding (`_fold`, `155-183`):** `finio.open_text` splits on `/` or `\n`. A piece `i > 0` whose preceding terminator `terminators[i - 1]` is `"/"` and whose first comma-delimited code is NOT in `record_codes()` is folded back onto `out[k].text` with `"/" + piece`, incrementing `folded`. Pieces following `\n` (not `"/"`) are never folded (so block-padding lines like `111111111111111` stay separate `unknown` records).
- **Signed minor-unit amounts (`_amount_field`, `311-338`):** Optional leading `'-'` or `'+'` followed by non-empty ASCII digits; stored as exact integer (`long` / `GbNumber`) in minor units (`cents`). No `double` arithmetic.
- **Funds-type extra fields (`_funds_extra`, `360-379`):** `"S"` → `3`, `"V"` → `2`, `"D"` → `1 + nd * 2` if `f[idx+1]` is a valid count else `1`, anything else → `0`.
- **Uninterpreted records (`_counted`, `636-646`):** Records with `kind == "unknown"` are excluded from account/group/file record counts (so block padding does not cascade into 3 false count errors).
- **Byte-fidelity write (`write_doc`, `714-727`):** Re-emits each `r.raw + (i < count(src.terminators) ? src.terminators[i] : "")`. Note: `i` indexes `doc.records` directly against `src.terminators` (matching source lines `717-725`).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| BAI-R01 | `50-80` | `record_codes` / `record_kind` | Map 8 known codes or `"unknown"` | List of 8 codes / kind string |
| BAI-R02 | `84-94` | `recognise`: empty text or 0 folded records | Return unknown | `{ classification: "unknown", reasons: [...] }` |
| BAI-R03 | `95-100` | `recognise`: first record code != `"01"` | Return unknown with terminated framing | `{ classification: "unknown", framing: "terminated", record_terminator: "/", reasons: [...] }` |
| BAI-R04 | `101-119` | `recognise`: last record code != `"99"` | Count known/unknown codes | `{ classification: "possible", framing: "terminated", record_terminator: "/", reasons }` |
| BAI-R05 | `120-138` | `recognise`: ends with `"99"`, field 8 trimmed == `"2"` | `"strong"` if `unknown_codes > 0`, else `"exact"` | `{ classification: "exact"|"strong", revision: "2", framing: "terminated", record_terminator: "/", reasons }` |
| BAI-R06 | `139-141` | `recognise`: ends with `"99"`, version != `"2"` | Return strong without revision | `{ classification: "strong", framing: "terminated", record_terminator: "/", reasons }` |
| BAI-R07 | `155-183` | `_fold(raw, terminators)` | Fold piece onto previous record iff `count(out)>0 && terminators[i-1]=="/" && !known(code)` | List of `{ text, folded }` |
| BAI-R08 | `188-223` | `_split_fields` / `_rest_from` | Split on ASCII `,` preserving trailing empty fields; `_rest_from(t, index)` returns slice after `index`-th comma or `""` | Field list / raw rest string |
| BAI-R09 | `238-288` | `read_source(src, rev)` | Fold, classify records, emit `uninterpreted` loss for `unknown` (`left(raw, 40)`), attach `88` continuation fields `[1..]` to preceding non-continuation/non-unknown record, parse fields, build entities | `{ records, entities, loss }` |
| BAI-R10 | `294-350` | `_text_field`, `_amount_field`, `_count_field` | Missing index → `unknown` with `why`; blank → `unknown`; non-digit/bad sign → `invalid`; valid → `ok` (exact integer `cents` for amounts) | Field record with `delimited` location |
| BAI-R11 | `360-379` | `_funds_extra` | `S`→3, `V`→2, `D`→`1+2*nd` (or `1` if invalid count), else `0` | Extra field count |
| BAI-R12 | `397-489` | `_fields_from` | Parse fields per record kind; `03` skips summaries with `tc.status != "ok"` while still advancing `4 + _funds_extra`; `16` reads `text` via `_rest_from(t, after + 2)` | Field map |
| BAI-R13 | `492-542` | `_entities(records)` | Build `header`, `groups` (`header`, `accounts`, `trailer`), `trailer`; keep unclosed account/group at EOF | `{ header, groups, trailer }` |
| BAI-R14 | `557-623` | `validate_doc(doc)` | Check missing `01`/`99`, `unknown` record codes, missing `98`/`49` trailers, and 3-level control totals & counts (account: control total + record count; group: control total + account count + record count; file: control total + group count + record count) | Flat list of issue maps |
| BAI-R15 | `636-674` | `_counted` / `account_total` | Count non-`unknown` records in `[first..last]`; sum all `ok` summary amounts + `ok` transaction amounts, count `invalid` as `unreadable` | Count / `{ total, amounts, unreadable }` |
| BAI-R16 | `676-704` | `_compare` / `_flatten` | Report unreadable or mismatched control field with `finio.describe_location` on mismatch | Issue list |
| BAI-R17 | `714-727` | `write_doc(doc)` | Concatenate `r.raw + term` for each record | `{ text, loss: [] }` |
| BAI-R18 | `731-804` | `registry_entry` / `adapter` | Build verified registry metadata and `Finio.Adapter` (`id="bai2"`, `revisions=["2"]`, `byte_fidelity=true`) | Metadata / `Finio.Adapter` |

## 6. External Calls & Error Propagation
- Calls `finio.open_text`, `finio.location`, `finio.loss_note`, `finio.describe_location`, `finio.adapter`.
- No internal error trapping; malformed files are preserved and reported via `loss` and `validate_doc`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| BAI-V01 | R02–R06 | `tests/finio/bai2/statement.bai`, CSV string, empty string, missing `99`, version `"1"`, unknown record code | `exact` (`rev="2"`, `framing="terminated"`, `term="/"`), `unknown`, `unknown`, `possible`, `strong` (no rev), `strong` (`rev="2"`) |
| BAI-V02 | R07–R15 | `tests/finio/bai2/{statement,packed,continued}.bai` | All three yield identical `groups=1`, `tx=4`, `total=9780000`, `issues=0`; record 8 text is `"FX USD/EUR SETTLEMENT"`, amount `275000` |
| BAI-V03 | R09–R16 | `tests/finio/foreign_bai2/spec-section3.txt` and other foreign samples (`sample2`, `sample5-issue113`, etc.) | `spec-section3.txt` validates with 0 issues (`account_total = 72000000`); block padding stays `unknown` and excluded from `_counted` |
| BAI-V04 | R10–R12 | Negative amount `-3500`, positive `+4350000`, invalid `12X`, funds types `S`, `V`, `D` (valid & invalid count) | Exact signed integer `cents`; `invalid` on `12X`; exact offset shift for `S`/`V`/`D` |
| BAI-V05 | R14–R17 | Mismatched totals/counts, missing trailers, `write_doc` round-trip on `statement.bai` | Expected issue codes (`missing_file_header`, `missing_file_trailer`, `missing_group_trailer`, `missing_account_trailer`, `record_code`, `*_control_total`, `*_count`); `write_doc` reproduces `statement.bai` bytes |

## 8. Open Questions, Dead Code & Risks
- Line `484-487`: `_fields_from` handles `kind == "continuation"`, though `read_source` skips calling `_fields_from` for `continuation` (`line 270`); kept in Java helper for completeness.
- Line `579`: `file_records = 0` is initialized and unused in `validate_doc` (`DEAD`).
- Line `721`: When folding occurs, `doc.records` has fewer entries than `src.terminators`; `write_doc` indexes `src.terminators[i]` directly (source behavior preserved).
