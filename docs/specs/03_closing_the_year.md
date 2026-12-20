# 03_closing_the_year

## Identity & role

Wave 1, batch `wave-1-01-accounting-cookbook`, Recipe 3. The filename says year, but the recipe closes April 2026 and continues in May. Source: [`examples/accounting_cookbook/03_closing_the_year.bas`](../../examples/accounting_cookbook/03_closing_the_year.bas) (line numbers below). Also run by the accounting cookbook runner.

## Entry contract

`program main()` (7–8, 62) takes no input or meaningful arguments and loads `accounting`. No in/out parameters or session globals. `simple(lg, books, dd, memo, dr, cr, amount)` (64–69) reads the ledger, chart, day suffix, memo, DR code, CR code and decimal amount text; returns a new ledger. Normal exit 0 includes both handled refusals.

## Files, keys & record layouts

No data files or channels. The chart maps string code to code/name/kind/side strings. A ledger has ordered typed entries and an optional closed-through date. Entries have date, memo, and Money lines; input lines name account plus debit or credit, normalized lines store account, signed amount, currency and side. Balance sheet Money fields are assets/liabilities/equity/earnings, with Boolean balanced.

## Precision, date & quirks

The helper parses `2026-04-` + day suffix and exact USD text (65–66). EOM and the May date have day precision. Stop and resume modes belong to the main frame; the second call to `simple` does not absorb its own error. Main observes it at the assignment call site. Assets equality compares Money values, not display strings.

## Business rules & branches

| Rule | Source lines | Trigger / calculation | Observable result |
| --- | --- | --- | --- |
| 03-R01 | 10–20, 64–69 | Chart 1000 Cash/asset, 3000 Capital/equity, 4000 Fees/revenue, 5100 Rent/expense. April 02 Capital DR1000/CR3000 5000.00; 09 A fee DR1000/CR4000 3000.00; 20 The rent DR5100/CR1000 1200.00. Fold each post into the ledger. | Three entries. |
| 03-R02 | 22–25 | Unrestricted statement: assets 5000+3000−1200, equity 5000, earnings 3000−1200. | Before heading, equity 5000.00, earnings 1800.00. |
| 03-R03 | 27–35 | Close through April 30 into 3000; reverse Fees and Rent, credit net 1800 to Capital, append close entry and seal; original unchanged. | Blank line, after heading, equity 6800.00, earnings 0.00, assets unchanged `true`, balanced `true`. |
| 03-R04 | 38–44 | Same cutoff on the sealed ledger: `through <= closed_through` raises. If error, print blank/refusal and clear; false arm skips. | `closing again: accounting.close: the period through 2026-04-30 is already closed`. |
| 03-R05 | 47–52, 64–69 | Forgotten invoice on April 15 DR1000/CR4000 USD 500.00 validates but cannot post (`date <= closed_through`). If error print and clear; false arm skips. Restore stop. | `backdating:    accounting.post: the period through 2026-04-30 is closed; an entry dated 2026-04-15 cannot be added`. |
| 03-R06 | 56–61 | May 03 May fee DR1000/CR4000 USD 750.00 validates and posts because date is later than seal. Compute count(onward)−count(closed). | Blank line, `May still posts: 1 new entry`. |

## Calls & error propagation

`chart`, `ledger`, `entry`, `post`, `balance_sheet`, first `close` run under default stop. The caught close refusal originates at `stdlib/accounting.bas:312–315`, the backdated post at 174–177. Clear each in main before the next operation. Final entry/post run under stop and succeed. `count` and `string` render the delta and report fields.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 03-V01 | R01–R06 | No input, status 0, exact [stdout](../../examples/accounting_cookbook/03_closing_the_year.out); stderr as below. |
| 03-V02 | R01–R06 | Three April entries, four after close; same date repeat and April 15 fail without adding entries; May 03 succeeds (five) with seal unchanged. Assert the move from earnings to equity and constant assets. |

## Native diagnostics, dead code & risks

Lines 1–6, 37, 46, 54–55 are comments; false arms at 40 and 48 are not reached by fixed data. With `GBASIC_PATH=stdlib ./gbasic`, the recipe exits 0 with empty stderr and stdout matching the tracked golden.
