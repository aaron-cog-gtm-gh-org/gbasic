# 07_to_the_ledger — servicing reconciled to accounting
Source: [examples/lending_cookbook/07_to_the_ledger.bas](../../examples/lending_cookbook/07_to_the_ledger.bas). Wave 3, standalone `Example07ToTheLedger`; no inputs, globals, files or adapters. Args unused; exit 0, LF stdout, empty stderr, no local error handler.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| G1 | 11–35 | Load lending/accounting; chart rows `{code,name,kind}`: 1000 Cash asset, 1200 Loans receivable asset, 4100 Interest income revenue, 4200 Fee income revenue. Role record maps receivable→1200, cash→1000, interest_income→4100, fee_income→4200. Loan: opened 2026-01-01, principal USD 10000.00, exact annual decimal 0.12, integer term 12/default frequency 12, amortized, fees_interest_principal, actual/365. |
| G2 | 37–48, 73–78 | Create 11 records `{on: date, kind: payment, amount: USD 888.49}`, Feb–Dec 1 inclusive. `two` prefixes zero for months <10. Emit journal entries (advance then receipts); post each in order into a fresh ledger, reassigning the returned ledger each time. |
| G3 | 50–70 | Print count and description; read debit-positive balances and balance sheet with no date cutoff, replay servicing without history. Compare receivable 1200 with loan balance and negated interest revenue 4100 with paid interest using exact Money equality. Print sheet balanced; Money displays cents, boolean lowercase, report sections separated by blank lines. |

**Dependencies and vectors.** `stdlib/lending.bas:230–286,355–408` and `stdlib/accounting.bas` produce and post balanced entries; dependency refusals propagate unhandled. G1–G3: unchanged sibling `.out` pins 12 entries, 778.92 and 552.31 reconciliations, balanced true. Inspect local entries for origination debit receivables/credit cash, payment debit cash and allocated credits, and fee-only/empty events in dependency probes. No output file or external ledger mutations.
