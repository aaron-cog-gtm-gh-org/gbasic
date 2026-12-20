# every_profile — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `examples/acctexport/every_profile.bas` (lines 1–66)
- **Target Java class:** `org.gbasic.migration.examples.acctexport.EveryProfile`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** Accounting export demonstration across multiple target profiles (`qbo.invoices`, `qbo.bank`, `qbd.iif`)
- **Callers:** Standalone CLI program (`GBASIC_PATH=stdlib ./gbasic examples/acctexport/every_profile.bas`)
- **Callees:** `stdlib/acctexport.bas` (`acctexport.bundle`, `acctexport.plan`, `acctexport.render`) → `org.gbasic.migration.stdlib.Acctexport`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/acctexport/every_profile.bas:29-66`) → `public static void main(String[] args)`
- **Arguments:** `args` is accepted and ignored.
- **Globals / Environment:** None. No environment variables or external files read/written.
- **Exit status:** `0` on normal completion.

## 3. Files, Keys & Record Layouts
- **Files:** None read or written. All records are constructed in memory in `month()` (`every_profile.bas:9-27`).
- **Bundle record (`month()`, lines 14–26):**
  - `organization`: `{ name: "Worksplicer Inc.", rounding: "half_up" }`
  - `customers`: 1 customer `{ id: "cus_1", name: "Plain Co", email: "ap@plain.example" }`
  - `invoices`: 1 invoice `{ id: "inv_1", number: "WS-1", customer: "cus_1", issue_date: 2027-02-01, due_date: 2027-02-15, currency: "USD", total: USD 120.00, lines: [{ description: "Team plan, 2 seats", quantity: 2, unit_price: USD 60.00, amount: USD 120.00, category: "subscriptions" }] }`
  - `payments`: 1 payment `{ id: "pay_1", customer: "cus_1", date: 2027-02-03, currency: "USD", amount: USD 120.00, processor: "Stripe", reference: "ch_1", allocations: [{ invoice: "inv_1", amount: USD 120.00 }] }`
  - `fees`: 1 fee `{ id: "fee_1", date: 2027-02-03, currency: "USD", amount: USD 3.78, processor: "Stripe", payment: "pay_1" }`
  - `payouts`: 1 payout `{ id: "po_1", date: 2027-02-05, currency: "USD", amount: USD 116.22, processor: "Stripe", reference: "po_X", payments: ["pay_1"], fees: ["fee_1"] }`

## 4. Precision, Date & Quirk Notes
- **Dates:** Civil dates (`GbDateTime.date(y, m, d)`): `2027-02-01`, `2027-02-15`, `2027-02-03`, `2027-02-05`.
- **Money:** Exact `Money.of("USD", ...)` (`120.00`, `60.00`, `3.78`, `116.22`), zero binary floating-point conversion.
- **Line endings:** Rendered CSV texts (`q.files[0].text`, `c.files[0].text`) contain `\r\n` internally; `print` appends `\n` (`LF`), producing an extra blank line after the trailing `\r\n` of each CSV file text.
- **Error truncation:** `left(error.message, 80)` slices at most 80 UTF-8 characters (code points) from the refusal message and appends `"..."`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `EVP-R01` | `9-27` | `month()` called from `main` | Constructs dates and calls `acctexport.bundle(...)` with 1 customer, 1 invoice, 1 payment, 1 fee, 1 payout. | Returns canonical bundle `b`. |
| `EVP-R02` | `34-38` | Always | Calls `acctexport.plan(b, "qbo.invoices", { region: "us", home_currency: "USD" })`. Iterates `p.unsupported` in order. | Prints `"qbo.invoices: " + p.classification`, then for each `u`: `"  not carried: " + u.type + " " + join(u.ids, ", ")`. |
| `EVP-R03` | `42-45` | Always | Calls `acctexport.render(b, "qbo.invoices", { region: "us", home_currency: "USD", skip: ["payments", "fees", "payouts"] })`. | Prints `q.files[0].text` (CSV with CRLF + trailing LF from `print`), then `"skipped: " + q.manifest.skipped[0].type`. |
| `EVP-R04` | `48-49` | Always | Calls `acctexport.render(b, "qbo.bank", { account: "clearing", currency: "USD", skip: ["invoices"] })`. | Prints `c.files[0].text` (clearing account CSV with gross in, fee and payout out). |
| `EVP-R05` | `53-59` | Always | Calls `acctexport.render(b, "qbd.iif", { home_currency: "USD", mappings: { accounts: { receivable: "Accounts Receivable", undeposited_funds: "Undeposited Funds", bank: "Checking", processor_fees: "Merchant Fees" }, income_accounts: { subscriptions: "Subscription Income" } }, allow_lossy: ["payment_link"] })`. | Prints `"iif: " + string(i.manifest.files[0].rows) + " records, losses accepted: " + i.manifest.accepted_losses[0].kind`. |
| `EVP-R06` | `62-65` | Always (refusal trapped via `on error goto next`) | Calls `acctexport.render(b, "qbd.iif", { home_currency: "USD" })` without required account mappings; traps runtime error and clears error state. | Prints `"refused: " + left(error.message, 80) + "..."`. Exits 0 with empty stderr. |

## 6. External Calls & Error Propagation
- `acctexport.bundle`, `acctexport.plan`, `acctexport.render` (lines 14, 34, 42, 48, 53): errors propagate uncaught (none occur for valid inputs).
- `acctexport.render` (line 63): wrapped in `on error goto next` / `error.clear()`; refusal message is captured and truncated to 80 chars + `"..."`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `EVP-V01` | `EVP-R01`–`EVP-R06` | No args; in-memory month bundle | Exact byte-for-byte match against native `GBASIC_PATH=stdlib ./gbasic examples/acctexport/every_profile.bas` stdout (including CRLF inside CSV blocks), empty stderr, exit 0. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no external dependencies, no open questions.
- Pay attention to exact CRLF inside `q.files[0].text` and `c.files[0].text` plus the trailing LF added by `GbPrint.print`.
