# 01_a_savings_account

## 1. Identity & Role

- **Source:** [`examples/deposits_cookbook/01_a_savings_account.bas`](../../examples/deposits_cookbook/01_a_savings_account.bas) (lines 1–68)
- **Target Java class:** `org.gbasic.migration.examples.deposits_cookbook.Example01ASavingsAccount`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`), Recipe 1
- **Domain:** Standalone savings-account demonstration contrasting periodic crediting/compounding, separate accrued-but-uncredited interest, simple interest, and deposit/withdrawal events.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/deposits_cookbook/01_a_savings_account.bas`), `tests/run_deposits_cookbook.sh`.
- **Callees:** `stdlib/deposits.bas` (`deposits.account`, `deposits.apply`) → `org.gbasic.migration.stdlib.Deposits`.

## 2. Entry Contract

- `program main()` (`12–57`) takes no CLI arguments, reads no stdin, writes 17 lines to stdout, writes nothing to stderr, and exits 0.
- Local helpers: `ymd(d)` (`59–61`) formats a `GbDateTime` as `YYYY-MM-DD`; `two(n)` (`63–68`) zero-pads integers `< 10` to 2 digits.
- No global state or mutable in/out parameters.

## 3. Files, Keys & Record Layouts

No files or external I/O. In-memory values:
- `opened` (`15`), `year_end` (`24`), `mar` (`46`), `sep` (`47`): civil `GbDateTime` (`{date}`) `"2026-01-01"`, `"2026-12-31"`, `"2026-03-01"`, `"2026-09-01"`.
- `balance` (`16`), `simple` (`39`), `paycheck` (`48`), `rent` (`49`): USD `Money` (`{USD}`) `"10000.00"`, `"500.00"`, `"2500.00"`, `"1800.00"`.
- `acct` (`18–21`): `Deposits.account` record `{ opened, balance, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30 }`.
- `st` (`25`), `active` (`50–51`): `Deposits.apply` result records `{ balance, credited, accrued, available, last_credited }`.

## 4. Precision, Date & Quirk Notes

- Monetary literals (`"10000.00"`, `"500.00"`, `"2500.00"`, `"1800.00"`) are parsed directly into exact USD `Money` (2 minor digits + 4 guard digits).
- `rate: 0.05` (`18`) is an exact decimal (`GbNumber.parse("0.05")`); `crediting: 30` (`21`) is an exact integer (`GbNumber.integer(30)`).
- `string(money)` displays USD rounded to 2 minor digits; equality (`st.available = st.balance + st.accrued`, `34`) and ordering (`active.credited > st.credited`, `56`) compare full fixed-point `Money` values.
- Twelve 30-day crediting periods from `2026-01-01` end on `2026-12-27` (`st.last_credited`); the remaining 4 days through `2026-12-31` remain in `st.accrued` (`5.76`), separate from `st.balance` (`10504.45`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `DC01-R01` | `15–25` | Construct idle savings account and apply empty event list through `2026-12-31`. | `acct = deposits.account({ opened: 2026-01-01, balance: USD 10000.00, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30 })`; `st = deposits.apply(acct, [], 2026-12-31)`. | `st.credited = 504.45`, `st.balance = 10504.45`, `st.last_credited = 2026-12-27`, `st.accrued = 5.76`, `st.available = 10510.21`. |
| `DC01-R02` | `27–34` | Print opening, credited, closing, last crediting date, accrued, available, and `available == balance + accrued`. | Calls `ymd(st.last_credited)` (`59–68`) and `st.available = st.balance + st.accrued`. | Lines 1–8 of `01_a_savings_account.out`. |
| `DC01-R03` | `39–43` | Compare credited interest against simple interest `USD 500.00`. | `st.credited - simple` (`504.45 - 500.00 = 4.45`). | Blank line + lines 10–12 of `01_a_savings_account.out`. |
| `DC01-R04` | `46–56` | Apply March deposit (`2500.00`) and September withdrawal (`1800.00`) through `2026-12-31`. | `active = deposits.apply(acct, [{ on: 2026-03-01, kind: "deposit", amount: 2500.00 }, { on: 2026-09-01, kind: "withdrawal", amount: 1800.00 }], 2026-12-31)`; checks `active.credited > st.credited`. | Blank line + lines 14–17 (`closing balance:  11280.45`, `interest credited 580.45`, `more than idle:   true`). |
| `DC01-R05` | `59–68` | `ymd(d)` / `two(n)` helper formatting. | If `n < 10`, returns `"0" + string(n)`; else returns `string(n)`. Formats `year + "-" + two(month) + "-" + two(day)`. | `"2026-12-27"` for `st.last_credited`. |

## 6. External Calls & Error Propagation

- Calls `deposits.account` (`18`) and `deposits.apply` (`25`, `50`) under default `on error stop`. No error traps; all inputs are valid.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `DC01-V01` | `DC01-R01`–`DC01-R05` | No CLI args. | Stdout byte-identical to [`examples/deposits_cookbook/01_a_savings_account.out`](../../examples/deposits_cookbook/01_a_savings_account.out), empty stderr, exit 0. |
| `DC01-V02` | `DC01-R05` | Helper `ymd` on single-digit month/day (`2026-03-05`) and double-digit (`2026-12-27`). | `"2026-03-05"` and `"2026-12-27"`. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–11`, `23`, `36–38`, `45` are comments. No dead code, no open questions, no side effects beyond stdout.
