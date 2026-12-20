# 01_a_loan — loan conventions and schedule
Source: [examples/lending_cookbook/01_a_loan.bas](../../examples/lending_cookbook/01_a_loan.bas). Wave 3, standalone `Example01ALoan`; no parameters, stdin, external files, globals, or adapters. Arguments are unused. Normal exit 0, LF stdout, empty stderr.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| L1 | 8–24 | Load `lending`; create date 2026-01-01 and USD Money 10000.00. Loan record: `principal` Money, `rate` exact decimal 0.12, `term` exact integer 12, `opened` date, string conventions amortized, fees_interest_principal, actual/365. Omit `periods_per_year` (defaults to 12). Print annual rate, frequency, periodic rate (annual divided by frequency), scheduled payment (negated finance PMT). |
| L2 | 26–34 | Compute the finance schedule; select zero-based rows 0 and 11 and read Money fields interest/principal/balance. Final installment clears balance. String renders Money to cents without currency prefix; blank line separates sections. |
| L3 | 39–48 | In resume-next mode call loan with the same fields but no basis. If error is set, print blank line and `refused: ` plus message, clear it, then restore stop mode. No stderr for the caught error. |

**Dependencies and vectors.** `stdlib/lending.bas:41–99` owns validation, frequency and delegation to finance. L1–L3: unchanged sibling `.out` pins 0.12, 12, 0.01, 888.49, first interest/principal 100.00/788.49, last 8.80/879.69, zero balance, and `lending.loan needs a basis`. Probe the refusal separately for the diagnostic fields. Source comments are explanatory only; no dynamic calls or additional paths on CLI.
