# 05 — Vintage

**Identity and interface.** Wave 4 standalone `examples/credit_cookbook/05_vintage.bas` (lines below). Fixed in-memory book; no args, stdin, files, globals or adapters. UTF-8/LF stdout, empty stderr, status 0. Civil dates, exact numeric indices/counts, Money, inexact rates.

| Rule | Lines | Behavior |
|---|---|---|
| VT1 | 13–44, 107–128 | Jan/Apr/Jul 1 2026 cohorts A/B/C of 10 USD 12000 loans each. IDs concatenate tag and 1..10. First two pay twice; January alone has two more prepaid loans (VT2); remainder pays 11 installments. Amortized, exact 0.09 rate, 24 terms, fees/interest/principal, 30/360. Observe MBA Jan–Dec first of month. |
| VT2 | 130–138 | Prepaid loans get 4 regular monthly events plus Money payoff total the following month; payoff is computed before appending the event. |
| VT3 | 46–79, 140–147, 158–171 | Original-basis quarter vintage. Print trimmed header and age rows 0..11 iff at least one cohort rate is known. For each cohort find first series point with that age or unknown. Missing ages/rates use `-`; rates multiply by 100 and round to one decimal then native string + %. Pad age to 5 and cells to 10 with two separators. |
| VT4 | 85–93, 149–156 | Compute outstanding-basis quarter vintage. Print Q1 month 9 rates with differing denominators; source gets the outstanding at-risk count by scanning for matching age, returns unknown if absent, and compares rates directly for the final boolean. |
| VT5 | 97–105 | Resume next on omitted basis; print blank line + caught error message, clear and restore stop. |

Layouts: cohort setup `{opened,date; tag,string; prepay,count}`; book `{id,loan,events}`; event `{on,kind,amount}`. Vintage result indexed by cohort name in `series`, each point `{age,rate,at_risk,...}`. Credit and Lending own all analytics and loan math. Other failures propagate; no expected warnings.

**Vectors:** tracked golden: triangle with literal dashes for Q3 past age 5; Q1 age 9 is 20% original, 25% outstanding, at-risk 8, differs true; missing basis refuses. No unresolved dependencies.
