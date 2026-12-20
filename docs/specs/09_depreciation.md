# 09_depreciation

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/money_cookbook/09_depreciation.bas`](../../examples/money_cookbook/09_depreciation.bas) unless otherwise specified.

Standalone Finance demonstration (7–8), args unused, no stdin/files/globals. Cost USD 50000, salvage USD 5000, life exact integer 10 (10–12). Money uses guard digits and cents rendering. No error trap, no warnings or refusals for fixed inputs; status 0.

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| DP-R01 | 14–16 | Print asset heading, blank, and annual straight-line charge. |
| DP-R02 | 18–24 | Print blank/header, then years 1 through 5 inclusive, padding year to 7 spaces minimum and SYD rendered amount to 14 chars minimum before DDB amount. |
| DP-R03 | 28–36 | Sum every SYD charge for years 1 through life as Money (not sum of rendered cents), print blank and compare visually to cost minus salvage on its own line. |
| DP-R04 | 40–41 | Print blank and DDB charge for the tenth year. |
| DP-R05 | 44–50 | Pad by appending spaces, never truncate equal or wider inputs. |

`stdlib/finance.bas:687–739`: validates positive whole periods and Money; SLN divides depreciable base by life; SYD rejects period > life and multiplies base by (life−period+1)/(life×(life+1)/2); DDB iterates book balance with rate 2/life, clipping each charge to book less salvage and then to a minimum of zero.

| Vector | Rules | Input → expected |
|---|---|---|
| DP-V01 | DP-R01–05 | `examples/money_cookbook/09_depreciation.out`: annual 4500.00, first DDB 10000.00, both totals 45000.00, final charge 1342.18. |
| DP-V02 | DP-R05 | `pad("123",4)` → `123 `; widths 3 and 2 leave it unchanged. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
