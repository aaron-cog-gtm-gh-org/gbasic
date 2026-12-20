# 04_what_gets_refused

## Identity & role

Wave 1, batch `wave-1-01-accounting-cookbook`, Recipe 4. Six concrete refusals followed by a good control entry. Source: [`examples/accounting_cookbook/04_what_gets_refused.bas`](../../examples/accounting_cookbook/04_what_gets_refused.bas) (line numbers below). Also run by the accounting cookbook runner.

## Entry contract

`program main()` (14–15, 81) takes no input or meaningful arguments and loads `accounting`. No session globals or in/out parameters; no ledger is posted. Handled refusals and successful control exit 0.

## Files, keys & record layouts

No data files or channels. Chart uses string code keys and code/name/kind string inputs; resolved records add side. Entry inputs are date, memo and line records with string account and Money debit or credit fields (both and neither are deliberate bad cases). A successful entry has normalized lines containing account, signed Money, currency and side.

## Precision, date & quirks

Day-precision ISO `2026-05-01`, exact USD 100.00, USD 60.00 and EUR 100.00 (21–24). Balance by currency in encounter order (`stdlib/accounting.bas:138–155`); USD is the first nonzero total in the mixed case (not a cross-currency add). Error handling is frame-scoped. Each label/read/clear runs at the same level as the raising assignment. `error.message` reads without acknowledging; explicit `error.clear()` clears before another raise (8–13, 26–73).

## Business rules & branches

| Rule | Source lines | Trigger / calculation | Observable result |
| --- | --- | --- | --- |
| 04-R01 | 17–26 | Chart 1000 Cash/asset and 4000 Fees/revenue, initialize date and amounts, arm resume-next. | No output. |
| 04-R02 | 30–34 | Off by forty: USD DR100.00 and CR60.00, net +40.00. | `unbalanced:` then two spaces plus `accounting.entry does not balance in USD: debits minus credits is 40.00`; clear. |
| 04-R03 | 38–42 | Typo: debit account is `1oo0` (letter o twice), absent. | `account not in the chart:` then two spaces plus `accounting.entry: line 1 names account 1oo0, which is not in the chart`; clear. |
| 04-R04 | 45–49 | Both: line 1 supplies both Money sides. | `a line with both sides:` then two spaces plus `accounting.entry: line 1 has both a debit and a credit`; clear. |
| 04-R05 | 51–55 | Neither: line 1 supplies account only. | `a line with neither:` then two spaces plus `accounting.entry: line 1 has neither a debit nor a credit`; clear. |
| 04-R06 | 60–64 | Mixed: USD DR100.00 and EUR CR100.00, first unbalanced currency USD. | `mixed currencies:` then two spaces plus `accounting.entry does not balance in USD: debits minus credits is 100.00`; clear. |
| 04-R07 | 67–71 | Chart with codes 1000 and 1000, names A and B. | `duplicate account code:` then two spaces plus `accounting.chart: duplicate account code 1000`; clear. |
| 04-R08 | 73–81 | Restore stop; Fine uses valid codes, one side per line, same USD amount. Count normalized lines. | Blank line and `and a correct entry is accepted: 2 lines`. |

## Calls & error propagation

Initial `chart` and final `entry` run under stop. R02–R06 `entry` refuses at line normalization (`stdlib/accounting.bas:87–101`) or per-currency totals (138–155). R07 `chart` refuses the duplicate at 64–66. No handlers inside the recipe except main's resume-next mode; each expected refusal resumes at the following print, then clears. All labels are unconditional; the valid control runs outside the handler.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 04-V01 | R01–R08 | No input, exact [stdout](../../examples/accounting_cookbook/04_what_gets_refused.out), status 0; stderr as below. |
| 04-V02 | R02–R08 | Execute each bad chart/entry seed above; require its exact refusal message. The corrected control returns two normalized USD lines of equal and opposite amounts. |

## Native diagnostics, dead code & risks

Lines 1–13, 28–29, 36–37, 44, 57–59, 66, 75–76 are comments. No alternate input or dead executable code. With `GBASIC_PATH=stdlib ./gbasic`, the recipe exits 0 with empty stderr and stdout matching the tracked golden.
