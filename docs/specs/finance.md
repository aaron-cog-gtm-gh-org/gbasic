# finance — wave 1

## Identity and entry
`stdlib/finance.bas:22–29` exports time-value, cash-flow, day-count, amortization and depreciation functions. Its only load is `dates`. No main, files, global inputs or by-reference outputs; arguments are gBASIC values, and passing arrays does not mutate them.

## Types, precision and callers
Rates are period ratios unless explicitly annual; amounts are currency-tagged Money, and ordinary zero is accepted only where a companion Money supplies the currency. Input arrays are zero-based. Preserve per-operation guard-digit quantization rather than rounding whole schedules to payable cents. Native growth/log/exp/division are inexact; display often rounds them separately. Native root searches convert Money via `number(string(m))`, which uses printed minor-unit text rather than guard-digit text. Callers include the finance cookbook and lending/deposit libraries.

## Branches
| Rule | Lines | Conditions and observable result |
|---|---|---|
| FIN-R01 | 33–55, 76–107 | Reject nonnumber or rate ≤ -1 before periods or timing, except rate-less solvers. Reject nonnumber, fractional or nonpositive period count. Literal timing must be end/begin; flag 0/1. Growth is 1 at zero rate, otherwise pow(1+r,n). An exact base and exact integer exponent retain their kind as long as the power fits; integer power overflow warns at 55:9, decimal power overflow falls back silently. Annuity is n at zero, else (growth−1)/r×(1+r×flag), subtracting 1 before converting any exact difference to binary64. |
| FIN-R02 | 111–143, 223–239 | Two Money operands pass unchanged; one Money plus numeric zero makes same-currency zero; two nonmoney operands or a nonzero nonmoney operand refuse with distinct text. PMT = −(pv×growth+fv)/annuity; PV = −(payment×annuity+fv)/growth; FV = −(pv×growth+payment×annuity). Pairing does not itself validate common currency. |
| FIN-R03 | 146–172 | Validate rate, timing, payment/present pair and balloon. Convert all Money through displayed text. Refuse zero payment; at r=0 use −(p+f)/a. Otherwise k=(1+r×flag)/r, denominator p+a×k, numerator a×k−f; refuse zero denominator or nonpositive quotient, else ln(quotient)/ln(1+r). |
| FIN-R04 | 177–215 | Validate periods/timing before operands. TVM rate residual p×growth + a×annuity + f, or p+a×n+f at zero. Refuse same-sign residual endpoints -0.999999 and 10. Otherwise 200 bisections; nonpositive product moves upper bound, positive product moves lower and its residual. |
| FIN-R05 | 253–287 | Periodic divides nominal by periods; effective raises 1+periodic to periods and subtracts 1; nominal raises 1+effective to 1/periods, subtracts 1 and multiplies by periods. Continuous is ln(1+effective), inverse is exp(rate)−1 with numeric-only input. |
| FIN-R06 | 302–391 | Require two datetimes. Actual/360 and /365 divide signed civil day count. Actual/Actual divides each partial year by its true Gregorian length and adds one per whole intervening year. 30/360 moves the starting 31 or February month-end to 30; moves ending February month-end to 30 only if both are February month-ends; ending 31 moves if adjusted start is 30. Unknown convention refuses. |
| FIN-R07 | 404–434 | Accrue checks rate then Money before day-count; refuses negative fraction, otherwise Money×(rate×fraction). NPV checks rate and nonempty array, seeds sum as first value×0, discounts starting at offset one; validates each flow before its addition. |
| FIN-R08 | 454–490, 505–582 | IRR converts flows to printed minor-unit numbers, rejecting nonempty/type errors. Count sign flips excluding zero and warn if more than one. Scan 400 intervals over [-0.999999,10], checking the left endpoint for exact zero before sign crossing; refuse missing bracket. Bisect 200 times with the same nonpositive-product rule as rate. |
| FIN-R09 | 592–640 | Dated calls check nonempty, equal lengths, Money and datetime element types and nondecreasing dates (equal allowed). Offset is civil days since first divided by 365. XNPV discounts Money at offset zero onward; XIRR shares the numeric IRR search and warning. |
| FIN-R10 | 652–682 | Validate inputs, derive positive payment as minus PMT, then for each period compute balance×rate interest, principal=due−interest, balance=balance−principal. Final due is balance+interest to clear it. Rows contain period, payment, interest, principal, balance in order. |
| FIN-R11 | 687–735 | Validate life and period (where present), then Money operands; SYD also refuses period>life before checking money. SLN divides cost−salvage by life. SYD multiplies it by (life−period+1)/(life×(life+1)/2). DDB iterates through the requested period, capping book×2/life at book−salvage and flooring at zero. It does not refuse period>life. |

## Diagnostics
Validation uses explicit errors; arithmetic can additionally fail on currency mismatch, division by zero or range overflow. Validate native Money scalars in evaluation order, including nonfinite scalars, out-of-range scalars even on zero Money, and divisors that become zero at native scalar precision. Compute successful Money results with decimal factors and fixed-point rounding. Native warning is not a refusal; the caller's warning policy may capture or escalate it. No internal catch.

## Intentional divergences: exact Money and binary64 transcendental rounding
For `fv(rate, 1, 0, USD 0.000001)`, native binary growth rounds all three rates to the same tie. Java keeps growth and Money arithmetic decimal and rounds the actual product at the USD six-decimal guard precision:

| Exact rate | Native `money.text` | Java `Money.text()` |
|---|---|---|
| `0.49999999999999999` | `-0.000002` | `-0.000001` |
| `0.5` | `-0.000002` | `-0.000002` |
| `0.50000000000000001` | `-0.000002` | `-0.000002` |

`pv(0.00000000000000001, 12, USD -100.00)` prints native `0.00` and
Java `1200.00`; decimal growth keeps the annuity factor from collapsing
to zero. This difference also affects successful `fv` and `pmt` calls
at tiny rates (see W1-F8 / W1-F11 in progress). On non-Money results, Java and native glibc transcendental
functions can differ in their last binary64 digit (see W1-F7 in progress).

## Test seeds
| Vector | Rules | Input and expected behavior |
|---|---|---|
| FIN-V01 | R01–R04 | USD250000, monthly 0.005, 360 periods: payment −1498.88, begin payment −1491.42; rate and periods recover to shown precision. USD120 over 12 at zero → −10.00. Invalid rate, timing, period and pairing reject. |
| FIN-V02 | R05–R07 | Nominal .12 monthly effective .126825 to six places; Jan 31–Mar 31 2026 are 59 actual days vs sixty 30/360. Reverse accrue rejects; zero-rate NPV of [USD50,USD75] is USD125.00. |
| FIN-V03 | R08–R09 | USD[-1000,5000,-6000] has two sign changes and returns the first root, 1 to displayed precision. Same-sign series refuses; descending dates refuse; equal dates have offset zero. |
| FIN-V04 | R10–R11 | At zero rate USD10 over 3 periods yields guard-digit payments 3.333333, 3.333333, 3.333334; final balance zero. USD100 cost / USD20 salvage / 4 life: SLN 20.00, SYD first 32.00, DDB fourth 0.00. |
| FIN-V05 | R01–R05, R10–R11 | Whole periods do not narrow to int32. At 2147483648 periods, periodic(0.12) returns 5.587935447692871e-11, effective(0.12) returns 0.12749672254382816, and SLN(USD1000, USD200) returns 0.00. PMT(0.005, USD250000) refuses the nonfinite growth at 117:26; schedule propagates that same refusal. |
| FIN-V06 | R01–R03, R05, R08–R10 | At exact rate 0.00000000000000001, one exact integer period with USD250000 yields PMT −250000.00 and a single schedule row. At 2 or 12 periods, growth no longer fits as an exact decimal and PMT refuses the zero annuity divisor at 117:59. NPER refuses division by the zero logarithm of growth at 166:35. Dated IRR and NPV also refuse a discount factor that underflows to zero at 487:37 and 629:40 respectively. Native numeric overflow without a refused operation, e.g. from_continuous(1000), can return infinity. |
| FIN-V07 | R02, R07, R09, R11 | SLN with life 9223372036854775806 and XNPV at 10% from 2026-01-01 to 2500-01-01 refuse out-of-range Money divisors at 692:33 and 629:40. FV at rate 0.005 over 10000 periods with USD -100 payment refuses the out-of-range growth multiplier at 141:26, even with zero present value. |
| FIN-V08 | R01–R02, R07 | PMT at integer rate 1 over 64 periods and NPV at integer rate 3037000500 with two flows emit [2112] at 55:9 before refusing the out-of-range Money factor. |

## Risks
The schedule comment about payable units does not reflect the executable path: it stores Money with guard digits. Actual/Actual code does not normalize reverse cross-year pairs; preserve its literal calculation. IRR's fixed interval grid and continuous rate approximations are not general root guarantees.
