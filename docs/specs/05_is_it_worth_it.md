# 05_is_it_worth_it

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 5. Standalone entry point evaluating a capital investment (USD 50,000 outlay followed by five annual USD 15,000 savings) using `finance.npv` at 10%, 5%, and 20% and `finance.irr` for break-even comparison. Source: [`examples/finance_cookbook/05_is_it_worth_it.bas`](../../examples/finance_cookbook/05_is_it_worth_it.bas) (line numbers below).

## Entry contract

`program main()` (6–7, 33) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `spent`: `Money` `{USD}` `"-50000.00"` (10).
- `saved`: `Money` `{USD}` `"15000.00"` (11).
- `flows`: `List<Money>` of 6 elements `[spent, saved, saved, saved, saved, saved]` (12).
- `later`: `List<Money>` of 5 elements `[saved, saved, saved, saved, saved]` (16).

## Precision, date & quirks

- `finance.npv(rate, later)` discounts `later[0..4]` at periods `1..5` (Excel `NPV` convention); period-0 `spent` is added outside `npv` via `Money.add(spent)` (19, 26, 27).
- `spent * -1` (18) multiplies `Money` by exact integer `-1`, yielding `USD 50000.00`.
- `round(finance.irr(flows) * 100, 2)` (22) multiplies inexact `GbNumber` IRR by exact integer `100` and rounds half away from zero to 2 decimal places (`15.24`), concatenated with `"%"`.
- `finance.irr(flows) > 0.10` (31) and `> 0.20` (32) compare inexact `GbNumber` against exact decimal `GbNumber` (`GbNumber.compare(...) == Order.GREATER`), rendering lowercase `"true"` / `"false"`.
- `flows` has exactly one sign change (`-50000` -> `+15000`), so `finance.irr(flows)` emits no warning.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 05-R01 | 10–12, 16–19 | Compute `npv(0.10, later)`, `spent * -1`, and `npv(0.10, later) + spent`. | `savings are worth today: 56861.80`, `the machine costs:       50000.00`, `net at 10%:              6861.80`. |
| 05-R02 | 21–22 | Compute `round(finance.irr(flows) * 100, 2)`. | Blank line, `internal rate of return: 15.24%`. |
| 05-R03 | 25–27 | Compute net present value at 5% and 20% (`npv(r, later) + spent`). | Blank line, `net at 5%:  14942.15`, `net at 20%: -5140.82`. |
| 05-R04 | 30–32 | Compare `finance.irr(flows)` against `0.10` and `0.20`. | Blank line, `worth doing at a 10% cost of capital: true`, `worth doing at 20%:                   false`. |

## Calls & error propagation

- Calls `finance.npv`, `finance.irr`, `round`, `string` under default `on error stop`.
- `finance.irr` raises `GbError` (code 2000) if flows are empty, non-Money, or have no root in `(-100%, 1000%]`; warns (code 2100) if sign changes > 1 (not triggered here).

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 05-V01 | R01–R04 | No input; stdout matches [`examples/finance_cookbook/05_is_it_worth_it.out`](../../examples/finance_cookbook/05_is_it_worth_it.out) byte-for-byte, stderr empty, exit 0. |
| 05-V02 | R01–R04 | Verify NPV decreases with discount rate (`npv(0.05) > npv(0.10) > 0 > npv(0.20)`), IRR is silent (0 warnings) and strictly between `0.10` and `0.20`. |

## Native diagnostics, dead code & risks

Lines 1–5, 9, 14–15, 24, 29 are comments. No dead executable code or conditional branches.
