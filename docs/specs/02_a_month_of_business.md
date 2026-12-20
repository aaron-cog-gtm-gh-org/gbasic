# 02_a_month_of_business

## Identity & role

Wave 1, batch `wave-1-01-accounting-cookbook`, Recipe 2. A consultancy's nine January transactions feed three statements. Source: [`examples/accounting_cookbook/02_a_month_of_business.bas`](../../examples/accounting_cookbook/02_a_month_of_business.bas) (line numbers below). Also run by the accounting cookbook runner.

## Entry contract

`program main()` (6–7, 59) takes no input or meaningful arguments and loads `accounting`. No session globals/in-out parameters. The local `simple(lg, books, dd, memo, dr, cr, amount)` (62–67) reads a ledger and chart, day suffix, memo, debit and credit code strings, and decimal amount text in that order. Returns a new ledger without mutating the arguments. Success exits 0.

## Files, keys & record layouts

No data files or channels. Chart key = string `code`; inputs have string `name` and `kind`; values add `side`. Ledger has entries and closed-through date; each entry has date, memo and normalized Money lines. Input line records use `account` string plus Money `debit` or `credit`. Balance map keys are account codes and values are signed Money. Reports provide the Money and Boolean fields named below; trial balance also contains per-code rows.

## Precision, date & quirks

ISO date at day precision; the helper concatenates `2026-01-` and a two-digit suffix (63). The income interval is inclusive (43–45; `stdlib/accounting.bas:276–288`); `nothing` means no cutoff (33, 52). USD string amounts are exact Money and render to two digit minor units; no source rounding of individual entries.

## Business rules & branches

| Rule | Source lines | Trigger / calculation | Observable result |
| --- | --- | --- | --- |
| 02-R01 | 9–22 | Chart: 1000 Cash, 1100 Receivables, 1500 Equipment (assets); 2000 Payables (liability); 3000 Owner capital (equity); 4000 Consulting fees (revenue); 5100 Rent, 5200 Supplies, 5300 Wages, 5400 Depreciation (expenses); new unsealed ledger. | No output. |
| 02-R02 | 23–31, 62–67 | Post Jan 01 Owner capital DR1000/CR3000 20000.00; 03 Buy equipment DR1500/CR1000 6000.00; 05 Invoice a client DR1100/CR4000 12000.00; 10 Pay the rent DR5100/CR1000 2000.00; 15 Client pays part DR1000/CR1100 8000.00; 18 Supplies on credit DR5200/CR2000 1500.00; 22 Pay wages DR5300/CR1000 4500.00; 25 Pay the supplier DR2000/CR1000 1000.00; 31 Depreciation DR5400/CR1500 100.00. Each iteration of this straight-line sequence takes the prior returned ledger. | Nine balanced entries; no immediate output. |
| 02-R03 | 33–36 | Cash = 20000−6000−2000+8000−4500−1000; receivables = 12000−8000; equipment = 6000−100. | Labeled 14500.00, 4000.00, 5900.00 in order. |
| 02-R04 | 38–41 | Trial balance sums positive balances into debits, magnitudes of negatives into credits. DR=24400+8100; CR=500+20000+12000. | Blank line, 32500.00 on both sides, `true`. |
| 02-R05 | 43–50 | Jan 1 through Jan 31; revenue 12000, expenses 2000+1500+4500+100, net difference. | Blank line, January heading, 12000.00, 8100.00, 3900.00. |
| 02-R06 | 52–58 | Unrestricted balance sheet. Assets sum three asset accounts; payable normal balance 1500−1000; equity 20000; earnings 12000−8100. Compare assets to liabilities + equity + earnings. | Blank line, 24400.00/500.00/20000.00/3900.00 (not yet closed), `true`. |

## Calls & error propagation

`chart`, `ledger`, `balances`, `trial_balance`, `income_statement`, `balance_sheet` and each local helper's `entry` then `post` run under default stop. No source-level conditional, loop or exception handler. All nine fixed entries are valid. `string` formats Money and lowercase booleans.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 02-V01 | R01–R06 | No input, status 0, exact [stdout](../../examples/accounting_cookbook/02_a_month_of_business.out); stderr as below. |
| 02-V02 | R02, R05 | Fixture ledger has nine ordered dates/memos, Jan 31 depreciation included at a Jan 31 finish. With Jan 30 finish the only excluded transaction is depreciation: expenses 8000.00, net 4000.00. |

## Native diagnostics, dead code & risks

Lines 1–5, 61 are comments. With `GBASIC_PATH=stdlib ./gbasic`, the recipe exits 0 with empty stderr and stdout matching the tracked golden.
