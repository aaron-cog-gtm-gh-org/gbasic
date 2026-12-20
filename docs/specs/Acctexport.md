# Acctexport — accounting export bundles, validation, planning, and target profiles

## 1. Identity & Role
- **Program:** `acctexport` (`stdlib/acctexport.bas`, 1810 lines)
- **Target Java class:** `org.gbasic.migration.stdlib.Acctexport`
- **Wave / Batch:** Wave 1 / `wave-1-04-finance-data-io`
- **Domain:** Generates validated accounting export files and SHA-256 manifests for 7 target profiles (`general`, `qbo.invoices`, `qbo.bank`, `xero.invoices`, `xero.credit_notes`, `xero.bank`, `qbd.iif`).
- **Dependencies:** `finio` (`org.gbasic.migration.stdlib.Finio`), `money` (`org.gbasic.migration.runtime.Money`, `MoneyCurrencies`), `datetime` (`GbDateTime` / `LocalDate`), `csv`, `json_encode`, `sha256`/`hex_encode`, atomic file write.
- **Callers:** Accounting export workflows (source tests: `tests/acctexport/acctexport_test.bas`, `tests/acctexport/axfixture.bas`, `tests/acctexport/emit.bas`, `tests/acctexport/check_layouts.py`).

## 2. Entry Contract
Library module with no global mutable state (currency exponents resolved from `MoneyCurrencies`). Exported functions:
- `bundle(spec) -> Map<String, Object>` (`272-318`)
- `validate(b) -> Map<String, Object>` (`344-488`)
- `profiles() -> List<String>` (`679-681`)
- `plan(b, profile_id [, options]) -> Map<String, Object>` (`752-800`)
- `render(b, profile_id [, options]) -> Map<String, Object>` (`1546-1616`)
- `save(result, dir [, options]) -> List<String>` (`1687-1720`)
- `registry_entry(profile_id) -> Map<String, Object>` (`1737-1808`)

## 3. Files, Keys & Record Layouts
- **Closed record schemas (`_fields`, `256-268`):** `organization`, `customer`, `address`, `invoice`, `credit_note`, `line`, `payment`, `allocation`, `refund`, `fee`, `payout`. Any unknown key is refused with `"acctexport.bundle: ..."`.
- **7 profiles & generated files:**
  1. `general`: `customers.csv`, `invoices.csv`, `invoice_lines.csv`, `credit_notes.csv`, `credit_note_lines.csv`, `payments.csv`, `payment_allocations.csv`, `refunds.csv`, `fees.csv`, `payouts.csv`, `payout_items.csv`, `external_references.csv`, `README.txt` (options: `line_end` default `\r\n`, `bom` default `false`).
  2. `qbo.invoices`: `qbo_invoices_001.csv`, ... (chunked before 101st invoice or >1,000 rows; 12 columns for `us`, 13 with `ItemTaxCode` for `ca`/`uk`/`au`/`other`; default date format `MM/DD/YYYY` for `us` else `DD/MM/YYYY`).
  3. `qbo.bank`: `qbo_bank_<account>.csv` (`Date,Description,Amount`; default `DD/MM/YYYY`).
  4. `xero.invoices`: `xero_sales_invoices_001.csv`, ... (29 columns; chunked when `count(chunk) > 0 && count(chunk) + count(rows) > 500`; `DD/MM/YYYY`).
  5. `xero.credit_notes`: `xero_credit_notes_001.csv`, ... (same 29 columns; negative `UnitAmount` prefixed with `"-"`).
  6. `xero.bank`: `xero_bank_<account>.csv` (`Date,Amount,Payee,Description,Reference`; default `DD/MM/YYYY`).
  7. `qbd.iif`: `qbd.iif` (tab-separated ASCII, CRLF, `M/D/YYYY`; optional `!CUST` block; `!TRNS`/`!SPL`/`!ENDTRNS` for `INVOICE`, `CREDIT MEMO`, `PAYMENT`, `DEPOSIT`).
- **Manifest (`_finish`, `1619-1682`):** `manifest.json` containing `manifest: "gbasic.acctexport/1"`, `batch_id` (caller's or `"ax-" + left(sha256_hex(digest), 16)`), `profile`, `profile_version: "1"`, `organization`, `date_format`, `files` (with `sha256` & `bytes`), `counts`, `totals` (per type & sorted currency), `records`, `skipped`, `accepted_losses`, `status: "generated"`, `note`.
- **Atomic save (`save`, `_put`, `1687-1730`):** Refuses non-existent `dir` or existing destination file unless `{ overwrite: true }`; writes temp file in `dir` and atomically replaces target.

## 4. Precision, Date & Quirk Notes
- **Exact Money & rounding (`_round`, `140-192`):** Performed on decimal text without `double`. `half_up` rounds exact halves away from zero (including negative amounts: `-0.345` → `-0.35`); `half_even` rounds exact halves to even kept digit (`-0.345` → `-0.34`, `0.335` → `0.34`).
- **Minor-unit vs full precision:** `_amount(m)` renders at currency's minor-unit exponent; `_full(m)` renders every significant digit beyond minor unit with trailing zeros trimmed (and trailing `.` trimmed for 0-exponent currencies). `_at_minor(m)` verifies `Money.of(ccy, _amount(m)).equals(m)`.
- **Xero discount percentage (`_xero_percent`, `913-926`):** Computes `pct` rounded to 2 decimal places (`BigDecimal`, half-away-from-zero) and verifies exact round-trip `gross * pct / 100 == disc`; returns `unknown` if not exact.
- **IIF ASCII guard (`_iif_bad_text`, `1028-1040`):** Rejects any byte `< 32` or `> 126` (tabs, newlines, non-ASCII) or `34` (`"`).
- **Statement sorting (`_movements`, `1347`):** Sorts by `(date, order[kind], id)` where `payments=1, refunds=2, fees=3, payouts=4`.
- **IIF fee skip (`1591-1600`):** When `profile == "qbd.iif"` and `"fees"` is in `skip`, fees inside a payout are kept because they are lines of the deposit.
- **Quirk in `_render_general` line 1121:** `_pick(is_unknown(disc), "", disc)` passes the `Money` value `disc` directly (which `csv.line` formats as minor-unit text `Money.toString()`).
- **Intentional divergence — exact `BigDecimal` quantities above int64 mantissa:** Native `./gbasic` degrades decimal quantities whose unscaled mantissa exceeds 64-bit signed integer range (e.g. `1000000000000.00499949`) to IEEE-754 `double` (`1000000000000.005`), causing `unit_price * quantity` (`USD 1.00`) to round `half_up` to `USD 1000000000000.01` and reject `USD 1000000000000.00`. Per `CONVENTIONS.md` (no `double` on `Money` paths), Java keeps decimal quantities exact as `BigDecimal` and applies native's two-step Money rounding (`gross` quantized to `minorDigits + 4` with `HALF_EVEN`, then invoice rounding to `minorDigits` with `mode`), so `1000000000000.00499949 * USD 1.00` quantizes to `1000000000000.004999` and rounds `half_up` to `USD 1000000000000.00`, while representable inputs like `0.00499999 * USD 1.00` match native (`0.005000` → `USD 0.01`).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| AX-R01 | `51-85` | `_refuse`, `_closed`, `_get`, `_list` | Refuse non-record / unknown field / non-array with `"acctexport.<what>: <why>"` | Validated record/list or exception |
| AX-R02 | `97-192` | `_exponent`, `_zero`, `_full`, `_amount`, `_at_minor`, `_round` | Exact currency exponent lookup, decimal formatting, and `half_up`/`half_even` rounding | String / `Money` / `boolean` |
| AX-R03 | `201-234` | `_iso`, `_date_as` | Format `YYYY-MM-DD`, `DD/MM/YYYY`, `MM/DD/YYYY`, `M/D/YYYY`; refuse unknown format | Date string or exception |
| AX-R04 | `272-318` | `bundle(spec)` | Validate closed fields on bundle, organization, customers (+ address), invoices/credit_notes (+ lines), payments (+ allocations), refunds, fees, payouts | Normalized bundle map |
| AX-R05 | `344-488` | `validate(b)` | Check org name & rounding (`half_up`/`half_even`), unique non-empty ids per kind, customer names, documents (`_check_document`) + unique numbers per kind, credit_note `applies_to` & currency, payment allocations (existence, positive money, currency, customer, `allocated <= pay.amount`), invoice over-application (`left_of < 0`), refunds (XOR `payment`/`credit_note`, existence, currency, cumulative `<= payment.amount`), fees (`_check_cash`, optional payment link), payouts (`_check_payouts`) | `{ ok, problems }` |
| AX-R06 | `491-591` | `_check_document` | Validate header fields, dates (`due_date >= issue_date`), non-empty lines, line description/quantity!=0/money/currency/non-negative discount & tax, `_at_minor` & `_round(unit_price*qty - discount, mode) == amount`, service period dates (`service_to >= service_from`), `sum == total`, `total >= 0` | Problem list |
| AX-R07 | `594-673` | `_check_cash`, `_check_payouts` | Validate date, currency, positive minor-unit money; payouts check unique inclusion across all payouts (`payments`/`refunds`/`fees`), existence, currency, and `payments - refunds - fees == amount` when any item listed | Problem list |
| AX-R08 | `679-744` | `profiles`, `_carries`, `_options_for`, `_check_profile`, `_opts` | Validate profile id and closed option keys per profile | Profile / options map or exception |
| AX-R09 | `752-800` | `plan(b, profile_id, options)` | Validate bundle, collect `unsupported` record kinds (+ IIF refunds & loose fees), run profile planner, classify `impossible` (if `impossible` or `missing` non-empty) > `lossy` (if `losses` non-empty) > `representable` | Plan map |
| AX-R10 | `848-1040` | `_plan_qbo_invoices`, `_plan_xero`, `_plan_statement`, `_plan_iif` | Check required options (`region`, `home_currency`, `account`, `currency`, `processor`), required `mappings` (`tax_codes`, `accounts`, `tax_types`, `income_accounts`), currency constraints, row limits (>1000), US tax refusal, IIF ASCII/quote & refund/empty-payout refusals, and lossy conditions (`tax_recomputed`, `discount_folded`, `service_period`, `discount_percent`, `payment_link`) | Updated plan state |
| AX-R11 | `1044-1536` | `_render_general`, `_render_qbo_invoices`, `_render_statement`, `_render_xero`, `_render_iif` | Format RFC 4180 CSV (optional UTF-8 BOM, configurable line endings) or tab-separated CRLF IIF, chunking QBO (100 invoices / 1000 rows) and Xero (500 rows) without splitting an invoice, recording manifest entries | `{ files, records, date_format }` |
| AX-R12 | `1546-1682` | `render`, `_finish` | Run `plan`; refuse invalid bundle, unskipped unsupported types, missing mappings, impossible items, unaccepted losses; apply `skip` (preserving IIF payout fees); render; compute SHA-256 per file, deterministic `batch_id`, counts, totals, manifest JSON | Export result map |
| AX-R13 | `1687-1730` | `save`, `_put` | Validate `overwrite` option and directory existence; check collisions before writing any file; atomic write of each file + `manifest.json` | List of written paths |
| AX-R14 | `1737-1808` | `registry_entry(profile_id)` | Build profile registry metadata and validate via `finio.check_registry_entry` | Registry entry map |

## 6. External Calls & Error Propagation
- Calls `finio.check_registry_entry`.
- Refusals in `bundle`, `render`, `save`, `_date_as`, `_exponent` throw `IllegalArgumentException` with message `"acctexport.<what>: <why>"`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| AX-V01 | R01, R04 | `bundle` with unknown key `amout`, non-record, non-array | Throws `"acctexport.bundle: ..."` naming bad key |
| AX-V02 | R02, R05–R07 | Rounding edges (`0.335`, `0.345`, `-0.345`) under `half_up` vs `half_even`; negative total; mismatched total/discount/currency/allocations/payouts/refunds/fees/duplicate ids & numbers | Exact `problems` list matching `tests/acctexport/acctexport_test.bas` |
| AX-V03 | R08–R12 | Full fixture rendered under all 7 profiles (`general`, `qbo.invoices` US & UK, `qbo.bank` bank & clearing, `xero.invoices`, `xero.credit_notes`, `xero.bank`, `qbd.iif`) | Exact headers, row counts, chunking, signs, date formats, deterministic `batch_id`, SHA-256 manifest, `skipped` & `accepted_losses` |
| AX-V04 | R10, R12 | Refusal paths: missing options/mappings, foreign currency on single-currency profile, US tax, IIF non-ASCII/quote/tax/refund/empty payout, unaccepted lossy kind, unskipped unsupported kind | Throws `"acctexport.render: ..."` with exact reason |
| AX-V05 | R13–R14 | `save` to temp dir (new, collision refused, `overwrite: true`, missing dir, bad option); `registry_entry` for all 7 profiles | Files + `manifest.json` written atomically; all 7 registry entries pass `Finio.checkRegistryEntry` |

## 8. Open Questions, Dead Code & Risks
- Line `776-778`: In `plan`, for `qbd.iif`, `"refunds"` is NOT in `_carries("qbd.iif")` (`696-698`), so lines `760-764` already append `{ type: "refunds", ... }` to `unsupported`, and lines `776-778` append it a second time when `count(b.refunds) > 0` (exact source behavior preserved).
- Line `1807`: `finio.check_registry_entry(base)` in gBASIC returns `base` (in Java `Finio.checkRegistryEntry` returns `boolean`, so `Acctexport.registryEntry` calls `Finio.checkRegistryEntry(base)` and returns `base`).
