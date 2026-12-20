# worksplicer_month — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `examples/acctexport/worksplicer_month.bas` (lines 1–83)
- **Target Java class:** `org.gbasic.migration.examples.acctexport.WorksplicerMonth`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** Accounting export end-to-end example (validation, general bundle + SHA-256 manifest, Xero invoices refusal and mapped export, Xero bank statement, optional save to disk)
- **Callers:** Standalone CLI program (`GBASIC_PATH=stdlib ./gbasic examples/acctexport/worksplicer_month.bas [out_dir]`)
- **Callees:** `stdlib/acctexport.bas` (`acctexport.bundle`, `acctexport.validate`, `acctexport.render`, `acctexport.save`) → `org.gbasic.migration.stdlib.Acctexport`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/acctexport/worksplicer_month.bas:15-83`) → `public static void main(String[] args)`
- **Arguments:**
  - `args` empty: runs in describe-only mode (no files written to disk).
  - `args[0]` present (`out_dir`): saves the rendered `"general"` bundle files and manifest into `args[0]` via `acctexport.save(r, args[0])`.
- **Globals / Environment:** None.
- **Exit status:** `0` on normal completion.

## 3. Files, Keys & Record Layouts
- **Input files:** None. All records constructed in memory (`worksplicer_month.bas:18-46`).
- **Output files (when `args[0]` supplied):** 13 files written by `acctexport.save(r, args[0])` (12 CSVs + `manifest.json`).
- **Bundle record (`worksplicer_month.bas:29-46`):**
  - `organization`: `{ name: "Worksplicer Inc.", rounding: "half_up" }`
  - `customers`: `[{ id: "cus_1001", name: "Łódź Print House", email: "ap@lodzprint.example", address: { line1: "ul. Piotrkowska 1", city: "Łódź", postal_code: "90-001", country: "PL" } }]`
  - `invoices`: `[{ id: "inv_2027_0001", number: "WS-2027-0001", customer: "cus_1001", issue_date: 2027-02-01, due_date: 2027-02-01, currency: "USD", total: USD 147.00, memo: "Team plan, January 2027", lines: [{ id: "li_1", description: "Team plan, per seat\nJanuary 2027", quantity: 3, unit_price: USD 49.00, amount: USD 147.00, category: "subscriptions", item: "TEAM-SEAT", service_from: 2027-01-01, service_to: 2027-01-31 }], external: { billing_system: "sub_77" } }]`
  - `payments`: `[{ id: "pay_9001", customer: "cus_1001", date: 2027-02-03, currency: "USD", amount: USD 147.00, method: "card", reference: "ch_3Q", processor: "Stripe", allocations: [{ invoice: "inv_2027_0001", amount: USD 147.00 }] }]`
  - `fees`: `[{ id: "fee_9001", date: 2027-02-03, currency: "USD", amount: USD 4.56, processor: "Stripe", payment: "pay_9001", description: "card processing fee" }]`
  - `payouts`: `[{ id: "po_501", date: 2027-02-05, currency: "USD", amount: USD 142.44, processor: "Stripe", reference: "po_1Q", payments: ["pay_9001"], fees: ["fee_9001"] }]`

## 4. Precision, Date & Quirk Notes
- **UTF-8:** Customer name `"Łódź Print House"` and city `"Łódź"` contain non-ASCII UTF-8 characters; SHA-256 digests in the manifest depend on exact UTF-8 byte encoding.
- **Embedded newline:** Line description contains `\n` (`"Team plan, per seat\nJanuary 2027"`), quoted inside CSV.
- **Money:** Exact `Money.of("USD", ...)` (`49.00`, `147.00`, `4.56`, `142.44`).
- **Truncation:** `left(f.sha256, 12)` prints the first 12 hex characters; `left(error.message, 95)` prints the first 95 characters + `"..."`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `WSM-R01` | `18-46` | Always | Constructs dates, USD moneys, and calls `acctexport.bundle(...)`. | Canonical bundle `b`. |
| `WSM-R02` | `48-49` | Always | Calls `v = acctexport.validate(b)`. | Prints `"valid: " + string(v.ok)`. |
| `WSM-R03` | `52-59` | Always | Calls `r = acctexport.render(b, "general", { batch_id: "worksplicer-2027-02" })`. Loops `r.manifest.files` and `r.manifest.totals`. | Prints `"general: batch " + r.batch_id + ", " + string(count(r.files)) + " files"`, per-file `"  " + f.name + "  rows " + string(f.rows) + "  sha256 " + left(f.sha256, 12)`, and per-total `"  total " + t.type + " " + t.currency + " " + t.amount`. |
| `WSM-R04` | `63-67` | Always (`on error goto next`) | Calls `acctexport.render(b, "xero.invoices", { skip: ["payments", "fees", "payouts"] })` without mappings; traps refusal, clears error, restores `on error stop`. | Prints `"xero without mappings: " + left(error.message, 95) + "..."`. |
| `WSM-R05` | `68-72` | Always | Calls `acctexport.render(b, "xero.invoices", { skip: ["payments", "fees", "payouts"], mappings: { accounts: { subscriptions: "200" }, tax_types: { none: "Tax Exempt (0%)" } }, allow_lossy: ["service_period"] })`. | Prints `"xero: " + x.files[0].name + ", accepted losses: " + string(count(x.manifest.accepted_losses))`. |
| `WSM-R06` | `75-77` | Always | Calls `acctexport.render(b, "xero.bank", { account: "bank", currency: "USD", skip: ["invoices"] })`. | Prints `"bank statement:"` then `s.files[0].text`. |
| `WSM-R07` | `79-82` | `count(args) > 0` | Calls `paths = acctexport.save(r, args[0])`. | Writes all 13 files to `args[0]` and prints `"wrote " + string(count(paths)) + " files to " + args[0]`. |
| `WSM-R08` | `79-82` | `count(args) == 0` | Skips `acctexport.save`. | No files written; no `"wrote ..."` line printed. |

## 6. External Calls & Error Propagation
- `acctexport.render` at line 64: error trapped by `on error goto next`, cleared with `error.clear()`, then `on error stop` restores default propagation.
- `acctexport.save` at line 80: IO errors propagate if `args[0]` cannot be written.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `WSM-V01` | `WSM-R01`–`WSM-R06`, `WSM-R08` | No args | Byte-exact stdout match vs native `GBASIC_PATH=stdlib ./gbasic examples/acctexport/worksplicer_month.bas`, empty stderr, exit 0, no files created. |
| `WSM-V02` | `WSM-R01`–`WSM-R07` | `args = [tempDir]` | Byte-exact stdout match vs native with same `out_dir`, plus all 13 written files byte-identical to native output. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no open questions.
- SHA-256 hashes in `r.manifest.files` must match native byte-for-byte, proving identical CSV generation and UTF-8 encoding.
