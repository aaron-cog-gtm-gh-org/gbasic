# 05_a_payoff_quote — dated quote and per diem
Source: [examples/lending_cookbook/05_a_payoff_quote.bas](../../examples/lending_cookbook/05_a_payoff_quote.bas). Wave 3, standalone `Example05APayoffQuote`; no inputs, globals or files. Args unused; exit 0, LF stdout, empty stderr.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| P1 | 9–25 | Loan USD 10000.00, exact decimal annual rate 0.12, integer term 12, opened 2026-01-01, daily_simple, fees_interest_principal, actual/365, frequency default 12. Single `{on,kind,amount}` payment Feb 1 USD 888.49. Request payoff as-of Mar 1. |
| P2 | 27–48 | Print quote's Money fields principal, interest, fees, total, per_diem at cents. Report exact equality of total and parts (heading has trailing space). Quote again Mar 3 from the original loan and events; print later total, its difference, and original per diem × exact integer 2. |
| P3 | 52–60 | Resume next when quoting Jan 10 (before last event); if error is set, print blank line and `refused: ` + message, clear and restore stop mode. |

**Dependencies and vectors.** `stdlib/lending.bas:230–305` replays events, accrues through as_of and computes one more day's accrual without changing the loan. P1–P2: 9213.43 + 84.81 + 0.00 = 9298.24; per diem 3.03, later 9304.30, difference and twice per diem 6.06. P3: `lending.payoff: the date is before the last event`; unchanged sibling `.out` pins layout. Probe error fields separately. No quote persisted.
