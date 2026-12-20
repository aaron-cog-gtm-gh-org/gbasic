# 06 — Losses

**Identity and interface.** Wave 4 standalone `examples/credit_cookbook/06_losses.bas` (lines below). No input parameters, stdin, files, globals or adapters. UTF-8/LF stdout, empty stderr, status 0 with supplied data. Civil dates; Money guard digits retained in arithmetic; render USD at two decimals.

| Rule | Lines | Behavior |
|---|---|---|
| LS1 | 12–30, 126–138 | Jan 1 2026 USD 12000 amortized loans, exact 0.09, 24 terms, fees/interest/principal, 30/360. G1–G6 pay 11 times, X1/X2 twice; observe MBA Jan–Dec first of month. |
| LS2 | 35–58 | Copy observations; set X1 charged-off from Oct and X2 from Nov, keeping date, ID, opening date and balance. Replace X1 Dec row again with recovery USD 1500. Tests are separate, evaluated in source order and short-circuit on ID. |
| LS3 | 60–81 | Quarter cohorts in library order, printing count, gross, recovery and net. From first cohort print Money gross minus recovery alongside net, then overall account count (repeated charge-off statuses do not double count). The explanation preceding the equality retains its trailing space. |
| LS4 | 85–103 | Resume next; copy table replacing X2 Nov row with charge-off lacking balance. Call losses with empty spec, print and clear refusal if any. |
| LS5 | 107–124 | Separately copy original loss table to add recovery to X1 Mar without modifying status or balance; call losses with empty spec, print and clear refusal, restore stop. |

Layouts: book `{id,loan,events}`; events `{on,kind,amount}`; observation rows `{id,opened,as_of,status,balance?,recovery?}`. Report reads `{cohorts,by_cohort,count}` and `{count,gross,recoveries,net}` by cohort. No unhandled error expected, and no expected warnings.

**Vectors:** tracked golden: 2 accounts, gross 21987.13, recovery 1500.00, net 20487.13; X2 missing amount refusal, then X1 early recovery refusal. There are no artifact contents to compare.
