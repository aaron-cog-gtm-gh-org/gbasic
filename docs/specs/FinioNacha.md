# FinioNacha — US ACH (NACHA 94-byte fixed-width) adapter

## 1. Identity & Role
- **Program:** `finio_nacha` (`stdlib/finio_nacha.bas`, 1195 lines)
- **Target Java class:** `org.gbasic.migration.stdlib.FinioNacha`
- **Wave / Batch:** Wave 1 / `wave-1-04-finance-data-io`
- **Domain:** NACHA ACH 94-byte fixed-width file adapter registered with `finio`.
- **Dependencies:** `finio` (`org.gbasic.migration.stdlib.Finio`), `money` (`org.gbasic.migration.runtime.Money`).
- **Callers:** Consumers registering `FinioNacha.adapter()` in a `Finio.Registry` (source tests: `tests/finio/nacha_test.bas`, `tests/finio/nacha_positions_test.bas`, `tests/finio/foreign_test.bas`).

## 2. Entry Contract
Library module with no global state. Exported functions:
- `layout_file_header()`, `layout_batch_header()`, `layout_entry_detail()`, `layout_addenda()`, `layout_addenda_return()`, `layout_addenda_noc()`, `addenda_layout_for(raw)`, `layout_batch_control()`, `layout_file_control()`, `layout_for(kind)` (`51-212`)
- `record_kinds() -> List<String>`, `record_length() -> int` (`187-190`, `214-216`)
- `return_codes()`, `credit_codes()`, `debit_codes()`, `direction_of(code)` (`233-255`)
- `recognise(text) -> Map<String, Object>` (`276-400`)
- `read_source(src, revision) -> Map<String, Object>` (`479-529`)
- `validate_doc(doc) -> List<Map<String, Object>>` (`741-910`)
- `batch_totals(recs, b) -> Map<String, Object>` (`930-959`)
- `write_doc(doc) -> Map<String, Object>` (`1020-1033`)
- `set_field(doc, record_index, concept, text) -> Finio.Document` (`1038-1070`)
- `registry_entry() -> Map<String, Object>` (`1074-1174`)
- `adapter() -> Finio.Adapter` (`1176-1194`)

## 3. Files, Keys & Record Layouts
All 8 layouts have 0-based byte offsets summing to 94 bytes with complete `finio.coverage`:
- `file_header` (`1`, 13 fields), `batch_header` (`5`, 13 fields), `entry_detail` (`6`, 11 fields), `addenda` (`7` type `05`, 5 fields), `addenda_return` (`7` type `99`, 8 fields), `addenda_noc` (`7` type `98`, 9 fields), `batch_control` (`8`, 11 fields), `file_control` (`9` not all-9s, 8 fields), `padding` (exactly 94 `'9'` bytes).
- Framing: `"lines"` if `\n` is present; `"fixed"` with `record_length: 94` if no `\n` and `byte_count % 94 == 0`.
- Trailing empty record from final newline is excluded (`byte_count(recs[n-1]) == 0` → `n = n - 1`).

## 4. Precision, Date & Quirk Notes
- **Exact USD money construction (`_money`, `664-673`):** Pads digit string on left to at least 3 digits, inserts `'.'` before last 2 digits, parses directly into `Money.of("USD", t)` — zero floating point.
- **Totals in exact integer cents (`batch_totals`, `930-959`):** `cnt`, `hash`, `debit`, `credit` accumulated as exact `long`s.
- **Entry hash (`_hash10`, `965-967`):** Rightmost 10 digits: `total % 10_000_000_000L`.
- **Block count (`906`):** Ceiling of `n / 10`: `(n + 9) / 10`.
- **Short & non-ASCII records (`330-369`, `580-590`, `749-765`):**
  - Records `< 94` bytes (trailing blanks stripped): still recognised (`strong`), fields beyond record end are `unknown` (with `why`), partially truncated fields are `invalid` (with `why`), flagged as `record_length` in `validate_doc`.
  - Records `> 94` bytes but `== 94` UTF-8 codepoints (non-ASCII): still recognised (`strong`), flagged as `non_ascii` in `validate_doc`.
  - Records `> 94` bytes AND `!= 94` codepoints: `recognise` returns `unknown`.
- **Transaction codes (`233-255`):** Explicit tables (credits: `22,23,24,32,33,34,42,43,44,52,53,54,21,31,41,51`; debits: `27,28,29,37,38,39,47,48,49,55,56,26,36,46`); others `"unknown"` and excluded from debit/credit totals with warning `unknown_transaction_code`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| NACHA-R01 | `51-216` | Layouts & `addenda_layout_for`, `layout_for` | Return `Finio.layout` per record kind / addenda type (`05`,`99`,`98`, else `unknown`); unknown `layout_for` throws | Layout list / error |
| NACHA-R02 | `233-255` | `direction_of(code)` | Lookup in `credit_codes` / `debit_codes` | `"credit"`, `"debit"`, or `"unknown"` |
| NACHA-R03 | `276-297` | `recognise`: empty or no `\n` and `total % 94 != 0` | Determine framing (`lines` vs `fixed`/94) | `unknown` or framing set |
| NACHA-R04 | `298-369` | `recognise`: open records, trim trailing empty, count `short`, `over`, `wide` | If `over - wide > 0` → `unknown`; else append width reasons | `unknown` or continue |
| NACHA-R05 | `370-400` | `recognise`: check first byte `'1'`, `_sequence_ok`, header triple `094`/`10`/`1` | First != `'1'` → `unknown`; bad sequence → `possible`; triple match & `short==0 && wide==0` → `exact` (`revision=unknown`); else `strong` (`revision=unknown`) | Recognition map |
| NACHA-R06 | `410-468` | `_sequence_ok(recs, n)` | DFA for `1 (5 (6 7*)* 8)* 9 9*` | `{ ok, message }` |
| NACHA-R07 | `479-562` | `read_source`, `_kind_of` | Classify each record (`9` all-94-nines → `padding`), emit `uninterpreted` loss for `unknown` record types and unknown addenda types (keeping `record_type` + `addenda_type_code`), parse fields, build entities | `{ records, entities, loss }` |
| NACHA-R08 | `569-673` | `_field`, `_is_amount`, `_is_count`, `_all_digits`, `_money` | Offset >= have → `unknown`; partial → `invalid`; blank → `unknown`; amount → exact `Money` + `cents`; count → exact integer; `transaction_code` → attaches `direction` | Field map |
| NACHA-R09 | `675-723` | `_entities` | Group `header`, `batches` (`header`, `entries` with `addenda`, `control`), `control`, `padding_records`; keep unclosed batch | Entity map |
| NACHA-R10 | `741-910` | `validate_doc` | Check record lengths (`record_length`), non-ASCII (`non_ascii`), unknown types (`record_type`), blocking mod 10 (`blocking`), sequence (`record_sequence`), missing `1`/`9`, header declarations (`header_declaration` warning), batch controls (`missing_batch_control`, `batch_entry_count`, `batch_entry_hash`, `batch_debit_total`, `batch_credit_total`, `service_class`), ADV batch 280 (`unsupported_batch_kind`), unknown tx codes (`unknown_transaction_code` warning), file control (`file_batch_count`, `file_entry_count`, `file_entry_hash`, `file_debit_total`, `file_credit_total`, `block_count`) | Flat issue list |
| NACHA-R11 | `930-1008` | `batch_totals`, `_hash10`, `_compare_count`, `_compare_amount`, `_digits` | Sum entry+addenda counts, 8-digit RDFI hash, debit/credit cents; `_digits` throws on overflow | Totals / issues |
| NACHA-R12 | `1020-1033` | `write_doc` | Re-emit `r.raw + term` preserving original terminators (LF/CRLF/none) | `{ text, loss: [] }` |
| NACHA-R13 | `1038-1070` | `set_field` | Validate index, non-padding/unknown, supported addenda, concept exists, `byte_count(text) == spec.length`; splice bytes and re-parse field on copied document | Updated `Finio.Document` |
| NACHA-R14 | `1074-1194` | `registry_entry`, `adapter` | Metadata (`id="aba.nacha"`, `revisions=["unresolved"]`, `byte_fidelity=true`) | Metadata / `Finio.Adapter` |

## 6. External Calls & Error Propagation
- Calls `finio.layout`, `finio.open_text`, `finio.loss_note`, `finio.adapter`.
- `layout_for`, `_digits`, and `set_field` throw descriptive `IllegalArgumentException` on contract violations.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| NACHA-V01 | R01 | All 8 layouts + `tests/finio/nacha_positions.txt` | Every layout has `finio.coverage(lay, 94).complete == true`; all 61 positions match `nacha_positions.txt` |
| NACHA-V02 | R03–R06 | `tests/finio/nacha/` fixtures (LF, CRLF, blocked 94-byte, bad length, bad sequence, non-ASCII, short) | Exact classifications (`exact`, `strong`, `possible`, `unknown`) and framing (`lines` vs `fixed`/94) |
| NACHA-V03 | R07–R11 | `tests/finio/foreign/*.ach` (10 moov-io files: clean, stripped trailing blanks, `extended-ascii.ach`, `adv.ach`, `cor-example.ach`) | All 10 recognised and read; clean files validate with 0 issues; `extended-ascii.ach` flags `non_ascii`; `adv.ach` flags `unsupported_batch_kind`; `cor-example.ach` parses type-98 NOC fields |
| NACHA-V04 | R02, R08 | Loan debit `55`, returns `21`/`26`, unknown `99`, truncated amount field, non-digit amount | `55`→debit, `21`→credit, `26`→debit, `99`→unknown (warning); partial field→`invalid` |
| NACHA-V05 | R12–R13 | `write_doc` round-trip (LF, CRLF, blocked); `set_field` valid rewrite & refusal on wrong byte width / padding / bad index | Byte-for-byte identity on unchanged; updated bytes & re-parsed field on `set_field`; throws on violations |

## 8. Open Questions, Dead Code & Risks
- None. All lines `1..1195` are reachable and mapped.
