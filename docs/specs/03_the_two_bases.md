# 03_the_two_bases — amortized versus daily-simple accrual
Source: [examples/lending_cookbook/03_the_two_bases.bas](../../examples/lending_cookbook/03_the_two_bases.bas). Wave 3, standalone `Example03TheTwoBases`; no inputs, globals or files; no local error handler. Args unused; exit 0, LF stdout, empty stderr.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| B1 | 13–33 | Build two convention records differing only in basis (amortized/daily_simple): opened 2026-01-01, USD 10000.00, exact annual decimal 0.12, 12 integer periods, default frequency 12, fees_interest_principal, actual/365. Build singleton payment arrays with `on` date, `kind` payment, `amount` USD 888.49, on either Feb 1 or Jan 27. |
| B2 | 35–50 | Fold both bases at 31 days and at 26 days, no history. Whole-period accrual uses balance × periodic rate; daily accrual uses current balance × annual rate × year fraction; loan calculation/receipt precede reporting. Print interest for each pair, with Money difference daily minus amortized on the due date. |
| B3 | 58–68 | Report strict early daily interest < due daily interest, then the two due-date balances and their inequality; Money at cents, booleans lowercase, sections blank-line-separated. |

**Dependencies and vectors.** `stdlib/lending.bas:112–169,230–286` and finance day counts. B1–B3: unchanged sibling `.out`; 31 days gives interest 100.00 vs 101.92 and balances 9211.51 vs 9213.43; 26 days gives 0.00 vs 85.48. No mutation outside local state.
