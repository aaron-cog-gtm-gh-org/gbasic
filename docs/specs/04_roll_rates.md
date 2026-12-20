# 04 — Roll rates

**Identity and interface.** Wave 4 standalone `examples/credit_cookbook/04_roll_rates.bas` (lines below). No arguments/input/files/adapters/globals. UTF-8/LF stdout, empty stderr, status 0. Counts exact; rate division binary64; balances USD Money; civil dates.

| Rule | Lines | Behavior |
|---|---|---|
| RR1 | 17–35, 79–96 | C1–C8 pay 11 times; D1/D2 pay 3/4. Loans open Jan 1 2026 at USD 12000, exact 0.09, 24 terms, amortized, fees/interest/principal, 30/360. Generate monthly due events and observe MBA on each first Jan–Dec. |
| RR2 | 38–49 | Remove C7/C8 only after Sep 1 (ID OR short-circuit before date AND). Request Sep→Oct roll rates then counts independently. |
| RR3 | 51–68 | Print starting current, stayed and unobserved rates. Contrast survivor denominator (starting minus unobserved) and full starting denominator. |
| RR4 | 71–77, 98–103 | Print charged-off control: zero starting, unknown roll rate, is_unknown true, comparison to zero itself unknown. Format unknown as literal `unknown`; otherwise multiply by 100, round to one decimal then native string + %. |

Book and event record layouts match Credit.observe; output indexes `starting` and `unobserved` by status, `rates`/`counts` by from then to status. No local error trap; errors propagate and no warnings expected.

**Vectors:** tracked golden: 8 current, 75% stayed, 25% unobserved; 6/6 gives 100% contrasted with 6/8; empty charged-off bucket tests unknown propagation. No unresolved dependencies.
