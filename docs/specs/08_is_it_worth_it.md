# 08_is_it_worth_it

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/money_cookbook/08_is_it_worth_it.bas`](../../examples/money_cookbook/08_is_it_worth_it.bas) unless otherwise specified.

Standalone Finance appraisal, no args used (7–8), no stdin/files/globals. Exact decimal authored rates, Money amounts with guard digits, IRR returns number then uses binary64 multiplication by exact 100, rounded once for display. Fixed runs emit no warnings, status 0 even after the trapped error.

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| IW-R01 | 11–19 | Five period-1-onward USD 15000 returns. Discount 10%, print worth, USD 50000 outlay, and fixed-point worth minus outlay. |
| IW-R02 | 23–27 | Period 0 negative USD 50000 then five savings; print percent to 2 rounding places. |
| IW-R03 | 30–32 | Again discount savings at 5%, then 20%; both lines retain prefix spacing. |
| IW-R04 | 37–39 | Negative USD 50000 followed by positive USD 1; print percent to 3 places near lower limit, not refusal. |
| IW-R05 | 43–50 | Trap next-statement error only around the all-positive two-flow IRR. On failure print `all-positive flows: ` plus bare message to stdout, clear, and restore stop. If no exception, no diagnostic line. |

`stdlib/finance.bas:420–433,454–457,505–548`: NPV discounts each Money flow by its period growth; IRR uses minor-unit rendered values as numbers and scans the rate interval [-0.999999,10] in 400 steps then bisects a bracket. Same-sign positive flows cannot bracket; mixed multiple signs may warn in the general API, but no input here has multiple changes.

| Vector | Rules | Input → expected |
|---|---|---|
| IW-V01 | IW-R01–05 | `examples/money_cookbook/08_is_it_worth_it.out`: 56861.80 / 50000.00 / 6861.80; 15.24%, 64942.15 / 44859.18, -99.998%, then `finance.irr: no rate between -100% and 1000% makes these flows break even`; empty stderr and status 0. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
