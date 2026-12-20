# lending — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `stdlib/lending.bas` (lines 1–410)
- **Target Java class:** `org.gbasic.migration.stdlib.Lending`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** Loans, amortization schedules, event-fold servicing (`amortized` vs `daily_simple`, two payment waterfalls, rate changes, fees), payoff quotes with per-diem, underwriting ratios (`ltv`, `dti`, `payment_to_income`, `dscr`), and double-entry accounting entry generation
- **Callers:** `tests/lending_test.bas`, downstream lending/portfolio programs
- **Callees:** `stdlib/finance.bas` (`finance.year_fraction`, `finance.periodic`, `finance.pmt`, `finance.schedule`, `finance.accrue`) → `Finance`, `stdlib/dates.bas` (`dates.days_between`) → `Dates`, `stdlib/accounting.bas` (`accounting.entry`) → `Accounting`

## 2. Entry Contract
Exported library functions:
1. `loan(spec)` (`40-84`) → validates loan spec and returns normalized 8-key loan record
2. `period_rate(l)` (`87-89`) → `finance.periodic(l.rate, l.periods_per_year)`
3. `payment(l)` (`94-96`) → `finance.pmt(period_rate(l), l.term, l.principal) * -1`
4. `schedule(l)` (`98-100`) → `finance.schedule(period_rate(l), l.term, l.principal)`
5. `apply(l, events, want_history)` (`230-287`) → folds ordered events over loan `l`, returning servicing state (plus optional `history` list)
6. `payoff(l, events, as_of)` (`292-302`) → returns payoff quote `{ principal, interest, fees, total, per_diem }` as of `as_of`
7. `ltv(loan_amount, value)` (`325-327`) → `_ratio(loan_amount, value)`
8. `dti(monthly_debt, monthly_income)` (`329-331`) → `_ratio(monthly_debt, monthly_income)`
9. `payment_to_income(monthly_payment, monthly_income)` (`333-335`) → `_ratio(monthly_payment, monthly_income)`
10. `dscr(net_operating_income, debt_service)` (`340-342`) → `_ratio(net_operating_income, debt_service)`
11. `entries(chart_v, l, events, accounts)` (`355-408`) → emits origination + per-payment `Accounting.Entry` list without posting them

Internal helpers: `_known_basis`, `_known_waterfall`, `_zero`, `_accrue`, `_periods_at`, `_apply_payment`, `_min_money`, `_one_day_after`, `_ratio`.

## 3. Files, Keys & Record Layouts
- **No file I/O.** Pure in-memory records.
- **Loan record (`80-83`):** `{ principal: Money, rate: GbNumber, term: GbNumber, opened: GbDateTime, basis: String, waterfall: String, day_count: String, periods_per_year: GbNumber (default 12) }`
- **Event record (`108,243-271`):** `{ on: GbDateTime, kind: "payment"|"fee"|"rate_change", amount: Money|GbNumber }` is the normal contract. An absent amount reads as `GbPrint.Missing.UNKNOWN`; explicit `GbPrint.Missing.NOTHING` is distinct. A fee can make `fees_due` text or `unknown` in the state and history.
- **Apply result (`280-285`):** `{ balance, accrued, fees_due, paid_principal, paid_interest, paid_fees, last_accrued_to, rate[, history] }`
- **History item (`276-277`):** `{ on, kind, balance, accrued, fees_due }`
- **Payoff result (`298-301`):** `{ principal, interest, fees, total, per_diem }`
- **Accounts map (`356-360`):** `{ receivable, cash, interest_income, fee_income }` (string account codes)

## 4. Precision, Date & Quirk Notes
- **Amortized period counting (`159-165`):**
  - `_periods_at(l, d)`: `days = dates.days_between(l.opened, d)`; if `days <= 0` returns `0`; else `floor(days / (365 / l.periods_per_year))`.
  - Division `365 / l.periods_per_year` and `days / (...)` in gBASIC are binary64 (`double`) divisions (`GbNumber.calculate(DIV, ...)`), then `floor(...)`.
  - `_accrue` for `"amortized"` (`151-155`): `elapsed = _periods_at(l, to_d) - _periods_at(l, from_d)`; if `elapsed <= 0` returns `_zero(l)`; else `balance * (period_rate(l) * elapsed)`.
- **Payoff accrual note (`297`, `301`):** Notice `payoff` passes the original `l` (not `working` with a post-`rate_change` rate) to `_accrue(l, st.balance, st.last_accrued_to, as_of)` and `_accrue(l, st.balance, as_of, _one_day_after(as_of))`. Preserve this exact native behavior!
- **Underwriting ratios (`315-323`):**
  - Returns `GbPrint.Missing.UNKNOWN` if either argument is not `Money` or if `denominator == 0`.
  - Otherwise computes `number(string(numerator)) / number(string(denominator))` — note `string(money)` uses minor-unit display formatting (`GbPrint.format(money)`), parsed as `GbNumber`, then divided as binary64 (`GbNumber.inexact`).
- **Validation order in `loan(spec)` (`40-79`):** record type → 7 required fields `["principal", "rate", "term", "opened", "basis", "waterfall", "day_count"]` → `principal` is money → `rate` is number >= 0 → `term` is positive integer number → `opened` is datetime → `basis` known → `waterfall` known → `finance.year_fraction(2026-01-01, 2026-02-01, day_count)` probe → optional `periods_per_year` (default `12`).

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `LND-R01` | `40-84` | `loan(spec)` | Validates record, 7 required fields, types, known `basis` (`amortized`/`daily_simple`), known `waterfall` (`fees_interest_principal`/`interest_principal_fees`), probes `day_count` via `finance.year_fraction`, defaults `periods_per_year` to `12`. | Normalized 8-key loan map or exact native error. |
| `LND-R02` | `87-100` | `period_rate`, `payment`, `schedule` | Delegates to `finance.periodic`, `finance.pmt(...) * -1`, `finance.schedule`. | Exact `GbNumber`, `Money`, or `List<Finance.Installment>`. |
| `LND-R03` | `123-165` | `_accrue(l, balance, from_d, to_d)` | If `balance <= 0` returns 0. If `daily_simple`, delegates to `finance.accrue`. If `amortized`, computes `elapsed = _periods_at(l, to_d) - _periods_at(l, from_d)`; if `elapsed <= 0` returns 0, else `balance * (period_rate(l) * elapsed)`. | Exact `Money` interest. |
| `LND-R04` | `171-219` | `_apply_payment` with `fees_interest_principal` | Allocates `amount` to `fees_due`, then `accrued`, then `balance`. Refuses if `left > 0` (`"lending.apply: payment exceeds what is owed by <left> -- an overpayment is a refund, not a negative balance"`). | Updated state map with decremented dues and incremented paid totals. |
| `LND-R05` | `171-219` | `_apply_payment` with `interest_principal_fees` | Allocates `amount` to `accrued`, then `balance`, then `fees_due`. Refuses overpayment with same message. | Updated state map. |
| `LND-R06` | `230-249` | `apply` event validation | Refuses non-array `events` (`"lending.apply expects an array of events"`), missing/non-datetime `e.on` (`"lending.apply: event <i> needs a date"`), or `e.on < at` (`"lending.apply: event <i> is dated before the previous one; events must be in order"`). | Exact error. |
| `LND-R07` | `250-286` | `apply` fold loop | Accrues from `at` to `e.on`, updates `at = e.on`, handles `"payment"`, `"fee"` (`fees_due += amount`), `"rate_change"` (refuses `e.on < l.opened`, updates `working.rate`), else refuses unknown kind (`"lending.apply: unknown event kind <kind> -- use payment, fee or rate_change"`). Appends to `history` if `want_history` is truthy. | State map (with `history` key included only when `want_history` is truthy). |
| `LND-R08` | `292-306` | `payoff(l, events, as_of)` | Calls `apply(l, events, false)`. Refuses `as_of < st.last_accrued_to` (`"lending.payoff: the date is before the last event"`). Computes `extra = _accrue(l, st.balance, st.last_accrued_to, as_of)` and `per_diem = _accrue(l, st.balance, as_of, as_of + 1 day)`. | `{ principal, interest: accrued + extra, fees: fees_due, total, per_diem }`. |
| `LND-R09` | `315-342` | `ltv`, `dti`, `payment_to_income`, `dscr` | Returns `unknown` if either input is not `Money` or denominator is zero; else `number(string(num)) / number(string(den))`. | `GbNumber` (inexact) or `GbPrint.Missing.UNKNOWN`. |
| `LND-R10` | `355-408` | `entries(chart_v, l, events, accounts)` | Checks required roles `["receivable", "cash", "interest_income", "fee_income"]` (`"lending.entries needs an account for <role>"`). Emits origination entry (`"Loan advance"`), then for each prefix `0..i` calls `apply(l, slice, false)`; if `events[i].kind == "payment"`, emits `"Payment received"` entry debiting `cash` and crediting non-zero `principal_part`, `interest_part`, `fee_part`. | `List<Accounting.Entry>`. |

## 6. External Calls & Error Propagation

For public event callers, the native fixture
[`lending_cases.gbas`](../../java/src/test/resources/lending-cookbook/lending_cases.gbas)
records these consequences of the original dynamic operators:

- `LND-R07`: absent kind reads as `unknown`. After date validation and accrual, the kind condition fails with code 1003 at `stdlib/lending.bas:254:13`, `unknown cannot be used as a condition`.
- `LND-R04/R05`: absent payment amount reads as `unknown`. Its first `_min_money` comparison returns `unknown` and the condition fails with code 1003 at `stdlib/lending.bas:222:9`, same message.
- `LND-R07/R08`: a fee with absent or explicitly `unknown` amount yields `unknown` fees in state, history, and payoff; the payoff total is also `unknown`. Either `unknown` operand propagates through fee addition except when the other operand is text, in which case it is rendered as `unknown` and concatenated. A payment that reaches a comparison with unknown fees fails at `222:9`. An explicit `nothing` fee added to Money fails with code 1003 at `258:47`, `cannot use '+' between money and nothing`; adding a number there instead gives the currency-specific plain-number diagnostic.
- `LND-R07/R08`: a rate-change row stores its amount without validating it at assignment. An absent or `unknown` amount produces an `unknown` rate; `nothing` stays `nothing`. This working rate is used by later events; payoff accrual after the last event uses the original loan, not the returned working rate.
- `LND-R04/R05/R07/R08`: with text fees, a later Money payment fails when the waterfall reaches fees, at `stdlib/lending.bas:222:14` (1003, `money comparison requires money values`). In the fees-first waterfall a text payment can instead compare with text fees but fails on subtraction at `stdlib/lending.bas:182:25` (1003, `arithmetic operator '-' expected number but got string`). A quote preserves text in `fees` and concatenates it to the Money subtotal to produce a text `total` at `300`; principal, interest, and per diem stay Money. Fee-only entries emit only the origination; entries including a subsequent refused payment propagate the fold's error (`355-408`).
- Calls `Finance.yearFraction`, `Finance.periodic`, `Finance.pmt`, `Finance.schedule`, `Finance.accrue`, `Dates.daysBetween`, `Accounting.entry`.
- Servicing uses shared runtime operators for record and array reads, conditions, comparisons and arithmetic. Missing dot fields are located refusals, unlike absent bracket fields, which yield `unknown`. Initial zeros come from `principal * 0` (`113:28`), so a numeric principal with no events returns numeric balance, accrued interest and fees. The event-date index (`243:28`) runs before the date comparison, even with `opened: nothing`.
- Money kind comparisons refuse at `254:21` (1003, `money comparison requires money values`). Array fees refuse at `258:47` (1003, `cannot use '+' between money and array`); a EUR fee against USD fees refuses at the same site with `cannot add money in different currencies (USD and EUR)`. A EUR payment against USD dues refuses at `222:14` with `cannot order money in different currencies (EUR and USD)`.
- Servicing preserves the code, source, line, column and message of a Finance refusal. For example, a text rate followed by a fee after a full amortized period refuses at `stdlib/finance.bas:35:13` (2000, `finance.periodic expects the period rate as a number (0.05 is 5%)`). The Accounting call used by `entries` reports located errors for invalid chart access, amounts and dates; the existing typed Accounting entry point is unchanged.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `LND-V01` | `LND-R01`–`LND-R10` | Full port of `tests/lending_test.bas` (33 checks) | All 33 checks pass (payment 888.49, 12-row schedule sum 10000.00, amortized 100.00 vs daily_simple 101.92 diff 1.92, waterfall FIP vs IPF, short-gap accrual, payoff quote 9213.43, LTV/DTI/DSCR + unknown on missing income, 12 accounting entries balanced with receivables == servicing balance, all refusals & controls). |
| `LND-V02` | `LND-R01`, `LND-R06`, `LND-R07`, `LND-R08`, `LND-R10` | Remaining branches: `rate_change` event, `want_history = true`, `payment_to_income`, zero denominator in `_ratio`, `payoff` before last event, missing account role in `entries`, invalid `loan` field types | Exact native outputs and error messages verified against `./gbasic`. |

## 8. Open Questions, Dead Code & Risks
- Line 239 (`rate_now = l.rate`) in `stdlib/lending.bas` is an unused local variable (`DEAD` — `working.rate` is used instead).
- `payoff` uses `l` (initial rate) rather than `working` (post-`rate_change` rate) on lines 297 and 301; preserve exact native behavior.
