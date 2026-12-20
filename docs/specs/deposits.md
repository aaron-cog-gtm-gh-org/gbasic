# deposits — Wave 2 Behavioral Specification

## 1. Identity & Role
- **Source:** `stdlib/deposits.bas` (lines 1–302)
- **Target Java class:** `org.gbasic.migration.stdlib.Deposits`
- **Wave / Batch:** Wave 2 (`wave-2-07-acctexport`)
- **Domain:** Deposit accounts, balance-method interest calculation (`daily`, `average_daily`, `minimum`), periodic crediting/compounding, tiered rates/interest, and certificates of deposit with early-withdrawal penalties
- **Callers:** `tests/deposits_test.bas`, downstream banking/deposit programs
- **Callees:** `stdlib/finance.bas` (`finance.accrue`) → `Finance.accrue`, `stdlib/dates.bas` (`dates.days_between`) → `Dates.daysBetween`

## 2. Entry Contract
Exported library functions:
1. `account(spec)` (`29-60`) → validates and normalizes deposit account record
2. `apply(acct, events, through)` (`161-206`) → folds crediting periods and deposit/withdrawal events through date `through`, returning `{ balance, credited, accrued, available, last_credited }`
3. `tiered_rate(tiers, balance, mode)` (`218-233`) → returns tier rate under `"whole"` mode (refuses other modes)
4. `tiered_interest(tiers, balance, start, finish, convention)` (`237-254`) → computes bracketed `"portion"` interest as exact `Money`
5. `certificate(spec)` (`258-269`) → validates `account(spec)` plus `term_days` and `penalty_days`
6. `matures(cert)` (`271-273`) → `cert.opened + (cert.term_days * 1 days)`
7. `redeem(cert, as_of)` (`282-300`) → computes redemption `{ principal, interest, penalty, early, proceeds, principal_reduced }`

Internal helpers: `_known_method(m)` (`22-24`), `_runs(acct, events, start, finish)` (`74-100`), `_after(balance, e)` (`102-115`), `_period_interest(acct, events, start, finish)` (`118-152`).

## 3. Files, Keys & Record Layouts
- **No file I/O.** Pure in-memory records.
- **Account record (`56-59`):** `{ opened: GbDateTime, balance: Money, rate: GbNumber, day_count: String, balance_method: String, crediting: GbNumber }`
- **Event record (`79-115`):** `{ on: GbDateTime, kind: "deposit"|"withdrawal", amount: Money }`
- **Apply result (`204-205`):** `{ balance: Money, credited: Money, accrued: Money, available: Money, last_credited: GbDateTime }`
- **Tier record (`210`, `228`, `240`):** `{ from: Money, rate: GbNumber }` (lowest `from` first)
- **Certificate record (`265-268`):** Account fields + `{ term_days: GbNumber, penalty_days: GbNumber }`
- **Redeem result (`296-299`):** `{ principal: Money, interest: Money, penalty: Money, early: boolean, proceeds: Money, principal_reduced: boolean }`

## 4. Precision, Date & Quirk Notes
- **Money arithmetic:** All balances, interest, penalties, slices, and weighted balances use exact `Money` arithmetic (no `double` intermediary).
  - `acct.balance * 0` creates a zero `Money` in the account's currency.
  - `weighted / days` (`150`): `Money.divide(GbNumber.integer(days))` keeps exact guard-digit rounding matching native `Money / number`.
  - `r.balance * span` (`148`): `Money.multiply(GbNumber.integer(span))`.
- **Date arithmetic:** `at + (acct.crediting * 1 days)` (`173`) and `cert.opened + (cert.term_days * 1 days)` (`272`), `cert.opened + (cert.penalty_days * 1 days)` (`293`) add exact calendar days (`GbDateTime.plusDays` / `GbDuration.days(...)`).
- **Event window boundary in `apply` vs `_runs`:**
  - In `_runs(acct, events, start, finish)` (`80-94`): stops if `e.on > finish`; processes if `e.on >= start` (if `e.on > at`, emits run `[at, e.on]` with current balance and sets `at = e.on`, then updates `balance = _after(balance, e)`). After loop, if `finish > at`, emits final run `[at, finish]`.
  - In `apply` (`185-189`, `199-203`): rolls forward `balance` for events with `e.on > at and e.on <= finish` (strictly greater than `at`, less than or equal to `finish`). Note: an event with `e.on == acct.opened` on period 1 is applied inside `_runs` (`e.on >= start`) for interest calculation, whereas `apply`'s balance rollover checks `e.on > at and e.on <= finish` — preserve this exact condition!
- **Validation order in `account(spec)` (`30-55`):** checks record type → required fields in order `["opened", "balance", "rate", "day_count", "balance_method", "crediting"]` → `balance` is money → `rate` is number >= 0 → `opened` is datetime → `balance_method` is known → `crediting > 0` and `crediting == floor(crediting)`.
- **Loop guard (`171-172`):** `guard < 100000` caps crediting iterations.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `DEP-R01` | `29-60` | `account(spec)` | Validates record, 6 required fields, types (`money`, `number >= 0`, `datetime`), known `balance_method` (`daily`/`average_daily`/`minimum`), positive integer `crediting`. | Normalized 6-key account map or exact native refusal message. |
| `DEP-R02` | `74-100` | `_runs(acct, events, start, finish)` | Segments `[start, finish]` by events in `[start, finish]`, ignoring events `< start` and breaking at `> finish`; applies `_after` at each event date. | List of `{ start, finish, balance }` runs. |
| `DEP-R03` | `102-115` | `_after(balance, e)` | `"deposit"` adds `e.amount`; `"withdrawal"` refuses if `e.amount > balance` else subtracts `e.amount`; any other `kind` refused. | New `Money` balance or exact error (`"deposits: a withdrawal of <amt> exceeds the balance of <bal>"` or `"deposits: unknown event kind <kind> -- use deposit or withdrawal"`). |
| `DEP-R04` | `118-130` | `_period_interest` with `daily` (or 0 runs) | If 0 runs returns zero money. Under `"daily"`, sums `finance.accrue(r.balance, acct.rate, r.start, r.finish, acct.day_count)` across all runs. | Exact `Money` interest. |
| `DEP-R05` | `131-139` | `_period_interest` with `minimum` | Finds minimum `r.balance` across runs; calls `finance.accrue(lowest, acct.rate, start, finish, acct.day_count)`. | Exact `Money` interest. |
| `DEP-R06` | `140-152` | `_period_interest` with `average_daily` | Computes `days = dates.days_between(start, finish)`; if `days <= 0` returns zero money; sums `r.balance * span` over runs; calls `finance.accrue(weighted / days, acct.rate, start, finish, acct.day_count)`. | Exact `Money` interest. |
| `DEP-R07` | `161-167` | `apply` input validation | Refuses non-array `events` (`"deposits.apply expects an array of events"`) or `through < acct.opened` (`"deposits.apply: the date is before the account opened"`). | Exact error. |
| `DEP-R08` | `168-192` | `apply` crediting loop | Advances `at` by `acct.crediting` days while `at < through`, `guard < 100000`, and `finish <= through`. Computes `earned = _period_interest(...)`, adds `earned` to `balance` and `credited`, rolls `balance` through events in `(at, finish]`. | Compounded `balance`, `credited`, updated `at`. |
| `DEP-R09` | `193-206` | `apply` partial tail period | Computes `pending = _period_interest(working, events, at, through)`, rolls `balance` through events in `(at, through]`. | `{ balance, credited, accrued: pending, available: balance + pending, last_credited: at }`. |
| `DEP-R10` | `218-233` | `tiered_rate(tiers, balance, mode)` | Refuses non-array/empty `tiers` or `mode != "whole"`. Starts at `tiers[0].rate`; updates `rate = t.rate` for each tier where `balance >= t.from`. | Selected tier rate (`GbNumber`). |
| `DEP-R11` | `237-254` | `tiered_interest(tiers, balance, start, finish, convention)` | For each tier `i`: if `balance > tiers[i].from`, sets `ceiling = min(balance, tiers[i+1].from)` (when `i+1 < count`), `slice = ceiling - floor_amt`, adds `finance.accrue(slice, tiers[i].rate, start, finish, convention)`. | Total bracketed `Money` interest. |
| `DEP-R12` | `258-273` | `certificate(spec)` & `matures(cert)` | Validates `account(spec)` then checks `term_days` and `penalty_days` present. `matures` returns `cert.opened + term_days days`. | 8-key certificate map; maturity `GbDateTime`. |
| `DEP-R13` | `282-300` | `redeem(cert, as_of)` | Refuses `as_of < cert.opened`. Computes `earned = finance.accrue(balance, rate, opened, as_of, day_count)`. If `as_of < matures(cert)`, `early = true` and `penalty = finance.accrue(balance, rate, opened, opened + penalty_days days, day_count)`; else `early = false`, `penalty = 0`. Never clamps penalty at `earned`. | `{ principal, interest: earned, penalty, early, proceeds: principal + earned - penalty, principal_reduced: penalty > earned }`. |

## 6. External Calls & Error Propagation
- Delegates day-count simple interest to `Finance.accrue` and civil day spans to `Dates.daysBetween`.
- All refusals throw `GbRuntimeException` with exact native messages (no raw Java exceptions).

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| `DEP-V01` | `DEP-R01`–`DEP-R13` | Full port of `tests/deposits_test.bas` (24 checks) | All 24 checks pass (`daily` 28.77, `minimum` 4.11, `average_daily` == `daily`, 30-day compounding > 500.00, pending accrued > 0, tiers whole vs portion, CD early redeem interest 42.47 / penalty 123.29 / proceeds 9919.18 / principal_reduced true, maturity penalty 0.00, refusals & controls). |
| `DEP-V02` | `DEP-R01`, `DEP-R07`, `DEP-R10`, `DEP-R12`, `DEP-R13` | All remaining validation refusals: non-record spec, missing each required field, non-money balance, negative rate, non-datetime opened, non-integer/zero crediting, non-array events, `through < opened`, empty tiers, `tiered_rate` with `"portion"`, missing `term_days`/`penalty_days`, `redeem` with `as_of < opened` | Exact native error strings matching native `./gbasic` caller. |
| `DEP-V03` | `DEP-R02`, `DEP-R03`, `DEP-R08` | Multi-period deposit + withdrawal events across crediting boundaries | Events before period window not replayed; exact parity with native `./gbasic`. |

## 8. Open Questions, Dead Code & Risks
- No dead code, no open questions.
- Note `account()` does not call `finance.year_fraction` to validate `day_count` eagerly (unlike `lending.loan`); invalid `day_count` is refused when `finance.accrue` runs. Preserve this exact behavior.
