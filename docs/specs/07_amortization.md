# 07_amortization

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/money_cookbook/07_amortization.bas`](../../examples/money_cookbook/07_amortization.bas) unless otherwise specified.

Standalone Finance schedule recipe (11–12), args ignored, no files, stdin, or globals. Fixed USD input, cent rendering but fixed-point accumulation with guard digits, exact decimal rate and integer row count. No warnings or caught errors for fixed inputs; status 0.

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| AM-R01 | 14–20 | Loan USD 10000, 12 periods at 0.005. Print header then ordered installment records (period, payment, interest, principal, balance). Render and right-pad to widths 6,10,9,10,10; preserve trailing spaces. |
| AM-R02 | 24–27 | Compare last Money balance to USD zero, print blank and lowercase Boolean. |
| AM-R03 | 29–36 | Sum principal and interest separately as USD Money, compare principal sum exactly to loan, print comparison and interest. |
| AM-R04 | 39–45 | Append ASCII spaces until string reaches width; equal/over-width input is returned untruncated. |

`stdlib/finance.bas:652–682`: validate rate, periods and Money; compute positive PMT, charge balance times periodic rate; on final equal period replace scheduled debit with balance plus interest. Subtract interest from debit and principal from balance; fixed-point guard digits survive display.

| Vector | Rules | Input → expected |
|---|---|---|
| AM-V01 | AM-R01–04 | `examples/money_cookbook/07_amortization.out`: twelve rows; last balance 0.00; both flags true; interest 327.97. |
| AM-V02 | AM-R04 | `pad("abc",5)` → `abc  `; widths 3 or 2 → `abc`. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
