# 01_first_entries

## Identity & role

Wave 1, batch `wave-1-01-accounting-cookbook`, Recipe 1. The standalone entry point demonstrates account sides, a successful post, and a refused unbalanced entry. Source: [`examples/accounting_cookbook/01_first_entries.bas`](../../examples/accounting_cookbook/01_first_entries.bas) (line numbers below). The accounting cookbook runner also executes it.

## Entry contract

`program main()` (7–8, 50) takes no input or meaningful arguments and loads `accounting`. No session globals or in/out parameters. Success (including the handled refusal) exits 0; see the native diagnostics section.

## Files, keys & record layouts

No program data files or channels. The in-memory chart keys are string codes; inputs have `code`, `name`, `kind` strings; the library adds string `side`. The ledger has an entries array and a nullable closed-through date. An entry has date, memo string and a lines array. A supplied line has a string `account` and exactly one Money field named `debit` or `credit`; the normalized line holds account, signed Money, currency and side.

## Precision, date & quirks

The date lock parses ISO day `2026-03-01` (24). USD locks convert the literal strings directly to exact Money (25, 39); amounts are not binary floats. `string(money)` in the library prints two USD digits. `post` returns a new ledger; the caller's assignment at 27 is material (34–35).

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 01-R01 | 10–19 | Chart 1000 Cash/asset, 3000 Capital/equity, 4000 Fees/revenue, 5100 Rent/expense. Read kind and inferred side for 1000 and 4000. | `cash is a  asset, normally debit`, then `fees are a revenue, normally credit`. |
| 01-R02 | 24–32 | Empty ledger; validate and post Owner puts money in, DR 1000 and CR 3000 at USD 5000.00 each on March 1. | Blank line, `entries posted: 1`. |
| 01-R03 | 38–49 | Arm frame handler; attempt Typo with the same debit but credit USD 4000.00. Net is USD +1000.00; no entry is returned or posted. Bare `error` true prints blank line plus refusal and clears; if false, skip both prints/clear. Restore stop mode. | `refused: accounting.entry does not balance in USD: debits minus credits is 1000.00`. |

## Calls & error propagation

`accounting.chart` and `ledger`, `entry`, `post` in R01–R02 are under default stop. R03 `accounting.entry`'s per-currency validation (`stdlib/accounting.bas:138–155`) raises into the main frame; lines 44 and 47 acknowledge and clear without a crash diagnostic. `count` uses the returned ledger and `string` formats its size.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 01-V01 | R01–R03 | No input, exact original [stdout](../../examples/accounting_cookbook/01_first_entries.out), status 0; stderr as below. |
| 01-V02 | R02–R03 | Use the two fixture lines on a fresh ledger; original stays empty, result has one entry with opposite signed USD amounts. Substitute the short credit to exercise refusal; the successful ledger still has one entry. |

## Native diagnostics, dead code & risks

Lines 1–6, 17, 21–23, 34–37 are comments. The false arm at 44 is not reached on the fixed fixture. With `GBASIC_PATH=stdlib ./gbasic`, the recipe exits 0 with empty stderr and stdout matching the tracked golden.
