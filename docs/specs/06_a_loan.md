# 06_a_loan

Wave 2, batch `wave-2-09-mdna`. Line references below are to [`examples/money_cookbook/06_a_loan.bas`](../../examples/money_cookbook/06_a_loan.bas) unless otherwise specified.

Standalone finance demonstration, args ignored (8); Finance load (9). No files, globals, stdin or mutations outside stdout. No catches; all fixed inputs are legal, status 0. USD holds four guard digits beyond cents; display Money at cents and only round NPER to one decimal. Division of exact decimal 0.06 by exact integer 12 is binary64.

| Rule | Lines | Trigger and observable behavior |
|---|---|---|
| AL-R01 | 11–20 | USD 250000, 360 periods, 0.06 / 12. End-timed PMT with zero future value. Negative payment; multiply unformatted Money by integer 360 before rendering total. |
| AL-R02 | 23–26 | Blank, then end-timed PV at same rate of 60 negative USD 2500 rent payments with zero future value; print positive Money followed by ` today`. |
| AL-R03 | 29–33 | Blank, then NPER for USD -2000 outflow and positive principal; print rounded value, preserving the trailing space of the preceding header. |

`stdlib/finance.bas:90–129,146–166`: checks rate/periods/timing before solving; annuity factor `((1+r)^n-1)/r` (n at zero), PMT negates (principal times growth plus balloon) divided by factor; PV negates (payment times factor plus balloon) divided by growth. NPER reads cent-rendered amounts, errors on zero payment or non-repaying ratio, branches to straight division at zero rate, else logs `(a*k-f)/(p+a*k)` divided by log(1+r), k=1/r here.

| Vector | Rules | Input → expected |
|---|---|---|
| AL-V01 | AL-R01–03 | `examples/money_cookbook/06_a_loan.out`: -1498.88, total -539595.47 (not 360 times displayed payment), PV 129313.90, term 196.7. |

The program has no dead executable code, external service calls, or unchecked adapter branch.
