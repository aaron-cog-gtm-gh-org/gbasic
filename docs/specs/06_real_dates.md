# 06_real_dates

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 6. Standalone entry point demonstrating dated cash-flow valuation (`finance.xirr`, `finance.xnpv`) on irregular dates (Actual/365 from the first date, matching Excel) and contrasting with even-period `finance.irr`. Source: [`examples/finance_cookbook/06_real_dates.bas`](../../examples/finance_cookbook/06_real_dates.bas) (line numbers below).

## Entry contract

`program main()` (6–7, 35) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `f0..f4`: `Money` `{USD}` values (`-10000.00`, `2750.00`, `4250.00`, `3250.00`, `2750.00`) (9–13).
- `t0..t4`: civil `GbDateTime` (`{date}`) values (`2008-01-01`, `2008-03-01`, `2008-10-30`, `2009-02-15`, `2009-04-01`) (14–18).
- `flows`: `List<Money>` `[f0, f1, f2, f3, f4]` (20).
- `when`: `List<GbDateTime>` `[t0, t1, t2, t3, t4]` (21).
- `at_root`: `Money` (USD) from `finance.xnpv(finance.xirr(flows, when), flows, when)` (28).

## Precision, date & quirks

- Dates `2008-01-01`..`2009-04-01` span leap year 2008 (Feb has 29 days, so `2008-01-01` to `2008-03-01` is 60 actual days), discounted by Actual/365 (`days / 365`).
- `finance.xirr(flows, when)` and `finance.irr(flows)` return inexact binary64 `GbNumber`.
- `round(finance.xirr(flows, when) * 100, 4)` (23) and `round(finance.irr(flows) * 100, 4)` (34) multiply by exact integer `100` and round half away from zero to 4 decimal places (`37.3363`, `11.5413`).
- `finance.xnpv(finance.xirr(flows, when), flows, when)` (28) evaluates at the exact unrounded XIRR root, displaying `0.00` (USD minor units).
- `flows` has one sign change (`-10000` -> `+2750`), so neither `xirr` nor `irr` emits a warning.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 06-R01 | 9–23 | Build 5 USD flows and 5 ascending dates. Compute `round(finance.xirr(flows, when) * 100, 4)`. | `xirr:          37.3363%`. |
| 06-R02 | 24 | Compute `finance.xnpv(0.09, flows, when)`. | `xnpv at 9%:    2086.65`. |
| 06-R03 | 28–29 | Evaluate `at_root = finance.xnpv(finance.xirr(flows, when), flows, when)`. | `xnpv at xirr:  0.00   <- zero, by definition`. |
| 06-R04 | 33–34 | Print blank line; compute `round(finance.irr(flows) * 100, 4)` treating the same flows as evenly spaced. | Blank line, `as if evenly spaced: 11.5413%`. |

## Calls & error propagation

- Calls `finance.xirr`, `finance.xnpv`, `finance.irr`, `round`, `string` under default `on error stop`.
- `finance.xnpv` and `finance.xirr` raise `GbError` (code 2000) if `flows` and `when` differ in length, contain non-date entries, or have descending dates.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 06-V01 | R01–R04 | No input; stdout matches [`examples/finance_cookbook/06_real_dates.out`](../../examples/finance_cookbook/06_real_dates.out) byte-for-byte, stderr empty, exit 0. |
| 06-V02 | R01–R04 | Verify `xnpv(xirr(flows, when), flows, when).toString()` is `"0.00"`, `xirr` (`37.3363%`) differs from even-period `irr` (`11.5413%`), and descending dates are refused with `finance.xirr expects the dates in ascending order`. |

## Native diagnostics, dead code & risks

Lines 1–5, 26–27, 31–32 are comments. No dead executable code or conditional branches.
