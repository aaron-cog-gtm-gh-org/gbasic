# 02_servicing — replay and payment conservation
Source: [examples/lending_cookbook/02_servicing.bas](../../examples/lending_cookbook/02_servicing.bas). Wave 3, standalone `Example02Servicing`; no inputs, globals, files or persistence. Arguments unused. Exit 0, LF stdout, empty stderr; no local error handler.

| Rule | Source lines | Contract and observable behavior |
|---|---|---|
| S1 | 11–37 | Loan: USD 10000.00, exact annual decimal 0.12, integer term 12, opened 2026-01-01; amortized, fees_interest_principal, actual/365, frequency omitted (12). Event array rows are records `{on: date, kind: string, amount: Money}`: 02-01 payment 888.49; 03-15 fee 25.00 then payment 888.49 on the same day; 04-01 payment 400.00; 05-01 payment 1400.00 (all 2026). Preserve array order. |
| S2 | 39–54, 70–83 | Replay with history=true; print header and the history's date, kind, balance, accrued, fees_due in encounter order. Pad month/day when <10, otherwise leave unchanged. Right-pad kind to 12, Money balance to 10, accrued to 8; strings already at/above width stay intact. Money displayed at cents. After a blank line print cumulative principal/interest/fees and balance. |
| S3 | 56–67 | Start USD 0; include only kind=payment in received. Print received, sum of paid_principal/paid_interest/paid_fees, and exact Money equality (lowercase boolean). |

**Dependencies and vectors.** `stdlib/lending.bas:230–286` owns fold, history and refusal paths. S1–S3: unchanged sibling `.out`; same-day fee appears before payment, and totals 3279.46 + 272.52 + 25.00 = 3576.98, balance 6720.54. Malformed array/row or missing fields are dependency probes, not CLI inputs. No artifacts or hidden incremental state.
