# 03 — Migration

**Identity and interface.** Wave 4 standalone `examples/credit_cookbook/03_migration.bas` (lines below). No external inputs, adapters, files or persistent state. UTF-8/LF stdout, no stderr, status 0 on fixed fixture. Uses date, string, exact numeric count and USD Money.

| Rule | Lines | Behavior |
|---|---|---|
| MG1 | 18–38, 106–127 | Six Jan 1 2026 loans, USD 12000 each, amortized, exact 0.09, 24 terms, fees/interest/principal, 30/360. L1/L2/L3/L6 have 11 regular payments, L4 has 3. Observe MBA first of every month Jan–Dec. |
| MG2 | 129–137 | L5 has 8 regular payments; add one on month 9 with `lending.payoff` total computed on that date from pre-payoff events. |
| MG3 | 44–59 | Include all rows except L6 after Sep 1 (short-circuit by ID). Migrate Sep 1 to Oct 1 and print total, observed, total minus observed, entered. |
| MG4 | 61–74, 139–145 | For nonempty starting buckets, in library bucket order, print only positive destination counts then positive unobserved count as `(unobserved)`; right-pad from/to to 14 each, no truncation. |
| MG5 | 80–91 | Sum every count for each starting bucket then compare to starting after adding unobserved; print whether zero buckets fail reconciliation. |
| MG6 | 95–104 | Resume next on migration from 2020-01-01. If failure, print blank line + refusal message on stdout, clear error, restore stop. |

Loan book rows `{id, loan, events}`, payment events `{on,kind,amount}`, observed rows `{id,opened,as_of,status,balance}`. Migration result reads `{total,observed,entered,buckets,starting,counts,unobserved}`, with count maps keyed by status and counts nested from-to. Credit/Lending own analytics and financial math. Other errors propagate; no expected warnings.

**Vectors:** tracked golden: 6/5/1/0 totals; 3 current→current, 1 current→paid_off, 1 current→unobserved, 1 dpd_120_plus→same; reconciliation true; absent 2020 observation is refused. No open adapter questions.
