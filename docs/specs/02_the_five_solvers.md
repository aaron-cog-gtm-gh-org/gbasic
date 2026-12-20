# 02_the_five_solvers

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 2. Standalone entry point demonstrating all five time-value-of-money solvers (`pmt`, `rate`, `nper`, `pv`, `fv`) solving the single TVM equation `pv*(1+r)^n + pmt*((1+r)^n - 1)/r + fv = 0` for each unknown. Source: [`examples/finance_cookbook/02_the_five_solvers.bas`](../../examples/finance_cookbook/02_the_five_solvers.bas) (line numbers below).

## Entry contract

`program main()` (7–8, 32) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `principal`: `Money` `{USD}` `"250000.00"` (10).
- `monthly`: `GbNumber` (inexact) from `finance.periodic(0.06, 12)` (11).
- `payment`: `Money` (USD) from `finance.pmt(monthly, 360, principal)` (14).
- `recovered`: `GbNumber` (inexact) from `finance.rate(360, payment, principal)` (19).
- `saving`: `Money` `{USD}` `"-500.00"` (29).

## Precision, date & quirks

- `finance.rate(360, payment, principal)` (19) and `finance.nper(monthly, payment, principal)` (23) operate on the displayed minor-unit values of `Money` inputs (`stdlib/finance.bas` uses `money.toString()`), returning inexact `GbNumber`.
- `round(recovered * 12, 6)` (20) multiplies `recovered` by exact integer `12` (yielding inexact `GbNumber`) and rounds half away from zero to 6 decimal places (`0.06`). `GbPrint.format` strips trailing fractional zeros, printing `0.06`.
- `round(finance.nper(monthly, payment, principal), 2)` (23) rounds to 2 decimal places (`360.00`), formatted without trailing zeros as `360`.
- `finance.pv(monthly, 360, payment)` (26) uses full guard-digit `payment`, recovering `250000.00` exactly.
- `finance.fv(monthly, 120, saving)` (31) uses default `pv = 0`, `timing = "end"`; negative `saving` yields positive future value `81939.67`.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 02-R01 | 10–11, 14–15 | Compute `monthly = finance.periodic(0.06, 12)` and `payment = finance.pmt(monthly, 360, principal)`. | `payment for 250,000 over 360:   -1498.88`. |
| 02-R02 | 19–20 | Solve `recovered = finance.rate(360, payment, principal)`, annualize by `* 12`, round to 6 places. | `rate recovered from it (x12):   0.06`. |
| 02-R03 | 23 | Solve `finance.nper(monthly, payment, principal)`, round to 2 places. | `periods at that payment:        360`. |
| 02-R04 | 26 | Solve `finance.pv(monthly, 360, payment)` (default `fv = 0`, `timing = "end"`). | `present value of the payments:  250000.00`. |
| 02-R05 | 29–31 | Set `saving = USD -500.00`, print blank line, solve `finance.fv(monthly, 120, saving)`. | Blank line, then `500/month for 10 years at 6%:   81939.67`. |

## Calls & error propagation

- Calls `finance.periodic`, `finance.pmt`, `finance.rate`, `finance.nper`, `finance.pv`, `finance.fv`, `round`, `string`. All run under default `on error stop`.
- `finance.rate` raises `GbError` (code 2000) if no root exists in `(-100%, 1000%]`; `finance.nper` raises `GbError` (code 2000) if payment is zero or never repays PV.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 02-V01 | R01–R05 | No input; stdout matches [`examples/finance_cookbook/02_the_five_solvers.out`](../../examples/finance_cookbook/02_the_five_solvers.out) byte-for-byte, stderr empty, exit 0. |
| 02-V02 | R01–R05 | Verify solver round-trip consistency: `pmt` -> `rate * 12` rounds to `0.06`, `nper` rounds to `360`, `pv` equals `USD 250000.00` (display), `fv` for `-500.00` over 120 months is `81939.67`. |

## Native diagnostics, dead code & risks

Lines 1–6, 13, 17–18, 22, 25, 28 are comments. No dead executable code or branches.
