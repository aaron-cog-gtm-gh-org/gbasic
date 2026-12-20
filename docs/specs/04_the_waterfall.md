# 04_the_waterfall — short payment allocation
Source: [examples/lending_cookbook/04_the_waterfall.bas](../../examples/lending_cookbook/04_the_waterfall.bas). Wave 3, standalone `Example04TheWaterfall`; no inputs, globals, files or adapters. Args unused; exit 0, LF stdout, empty stderr.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| W1 | 11–37 | Two amortized loans of USD 10000.00, exact annual rate 0.12, integer term 12, opened 2026-01-01, actual/365 and default frequency 12; only the waterfall differs (fees_interest_principal vs interest_principal_fees). Fold same records `{on,kind,amount}`: Jan 15 fee USD 50.00 then Feb 1 payment USD 120.00, no history. |
| W2 | 39–59 | Print each fold's paid fees, interest, principal and outstanding interest/fees. Print exact equality of component sums and inequality of balances. Money is rendered at cents, lowercase booleans, em dashes in headers. |
| W3 | 63–71 | Resume next for a separate singleton USD 99999.00 payment on Feb 1 on the fees-first loan (no original fee). If error is present, print blank line and `refused: ` plus error.message, clear it, restore stop mode. |

**Dependencies and vectors.** `stdlib/lending.bas:171–286`. W1–W2: cents vectors fees/interest/principal 50/70/0 vs 0/100/20; still owed 30/0 vs 0/50; both totals 120, unequal balances. W3: excess 89899.00; unchanged sibling `.out` pins the exact refusal text and stream. Probe error fields separately. No posted payment or refund side effect.
