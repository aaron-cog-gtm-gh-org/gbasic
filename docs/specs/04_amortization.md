# 04_amortization

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 4. Standalone entry point generating a 12-period amortization schedule for a USD 10,000 loan at 0.5% per period, printing each row, and verifying that the final balance is zero and principal components sum exactly to the original loan. Source: [`examples/finance_cookbook/04_amortization.bas`](../../examples/finance_cookbook/04_amortization.bas) (line numbers below).

## Entry contract

`program main()` (5–6, 33) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files or channels.
- `rows`: 0-based `List<Finance.Installment>` of length 12 returned by `finance.schedule(0.005, 12, loan)` (9). Each `Installment` record has fields:
  - `period`: `long` (`1..12`)
  - `payment`: `Money` (USD)
  - `interest`: `Money` (USD)
  - `principal`: `Money` (USD)
  - `balance`: `Money` (USD)

## Precision, date & quirks

- `loan {USD}= "10000.00"` (8) is fixed-point USD `Money`.
- `0.005` (9) is an exact decimal `GbNumber.parse("0.005")`; `12` (9) is exact integer `12`.
- `loan * 0` (21, 25–26) produces exact USD zero `Money` (`Money.multiply(GbNumber.integer(0))`).
- Equality `rows[11].balance = loan * 0` (21) and `total_principal = loan` (31) compares `Money` values at full guard-digit precision (`Money.compareTo(...) == 0` / `equals`). Both evaluate to `true` because `finance.schedule` adjusts the final payment to `balance + interest` so `principal = balance` and `balance = 0`.
- `string(true)` renders lowercase `"true"`.
- Notice spacing in line 13–14: `string(r.period) + "       " + string(r.payment) + "   " + string(r.interest) + "      " + string(r.principal) + "    " + string(r.balance)` (7, 3, 6, 4 spaces respectively; no column-width padding, so periods 10–12 shift right by 1 character).

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 04-R01 | 8–9, 11–15 | Build `loan = USD 10000.00` and `rows = finance.schedule(0.005, 12, loan)`. Print header line and iterate `for each r in rows` (12 iterations), printing period, payment, interest, principal, balance separated by fixed literal spaces. | Header plus 12 schedule rows (periods 1..12, final balance `0.00`). |
| 04-R02 | 20–21 | Print blank line; check `rows[11].balance = loan * 0`. | `final balance is exactly zero:   true`. |
| 04-R03 | 25–32 | Accumulate `total_principal` and `total_interest` starting from `loan * 0` across all 12 rows. Check `total_principal = loan` and print both checks. | `principal parts sum to the loan: true`, `total interest paid:             327.97`. |

## Calls & error propagation

- Calls `finance.schedule(0.005, 12, loan)` under default `on error stop`.
- `finance.schedule` raises `GbError` (code 2000) for invalid rate (`<= -1`), invalid periods (`< 1` or non-integer), or non-Money present value.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 04-V01 | R01–R03 | No input; stdout matches [`examples/finance_cookbook/04_amortization.out`](../../examples/finance_cookbook/04_amortization.out) byte-for-byte, stderr empty, exit 0. |
| 04-V02 | R01–R03 | Verify all 12 rows: `rows.size() == 12`, `rows.get(11).balance().units() == 0`, exact sum of `principal` equals `loan` (zero guard-digit drift), and `totalInterest.toString()` is `"327.97"`. |

## Native diagnostics, dead code & risks

Lines 1–4, 17–19, 23–24 are comments. No dead executable code or conditional branches.
