# 07_day_counts

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 7. Standalone entry point comparing the four day-count conventions supported by `finance.year_fraction` (`actual/360`, `actual/365`, `actual/actual`, `30/360`), showing their dollar impact on a USD 1,000,000 balance at 5%, and demonstrating leap-year handling (`2024-01-01` to `2025-01-01`). Source: [`examples/finance_cookbook/07_day_counts.bas`](../../examples/finance_cookbook/07_day_counts.bas) (line numbers below).

## Entry contract

`program main()` (6–7, 33) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `start`: civil `GbDateTime` `"2026-01-31"` (9).
- `finish`: civil `GbDateTime` `"2026-03-31"` (10).
- `balance`: `Money` `{USD}` `"1000000.00"` (19).
- `ly`: civil `GbDateTime` `"2024-01-01"` (28).
- `ly2`: civil `GbDateTime` `"2025-01-01"` (29).

## Precision, date & quirks

- `2026-01-31` to `2026-03-31` is 59 actual days (2026 is not a leap year; Feb has 28 days). Under `30/360` (US 30/360), `d1 = 31` becomes `30`, and `d2 = 31` with `d1 == 30` becomes `30`, giving `30*(3-1) + 30 - 30 = 60` days (`60/360 = 1/6`).
- `finance.year_fraction` returns an inexact binary64 `GbNumber`.
- Lines 22–23 compute `balance * (0.05 * finance.year_fraction(...))`: exact decimal `0.05` multiplied by inexact `year_fraction` yields an inexact `GbNumber`, which then scales `Money` via `Money.multiply(...)` (retaining fixed-point guard digits and banker's rounding).
- `2024-01-01` to `2025-01-01` spans 366 days across leap year 2024: `actual/actual` splits at the year boundary (`366/366 + 0/365 = 1`), formatting as `"1"`, whereas `actual/365` is `366/365 = 1.00273973` when rounded to 8 places.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 07-R01 | 9–16 | Compute `round(finance.year_fraction(start, finish, conv), 8)` for `actual/360`, `actual/365`, `actual/actual`, `30/360`. | `31 Jan 2026 to 31 Mar 2026 is 59 actual days`, followed by `0.16388889`, `0.16164384`, `0.16164384`, `0.16666667`. |
| 07-R02 | 19–23 | Multiply `balance` (`USD 1000000.00`) by `(0.05 * year_fraction(start, finish, conv))` for `actual/360` and `30/360`. | Blank line, header, `  actual/360:     8194.44`, `  30/360:         8333.33`. |
| 07-R03 | 28–32 | Evaluate `year_fraction(ly, ly2, "actual/actual")` (unrounded) and `round(year_fraction(ly, ly2, "actual/365"), 8)` for leap year 2024. | Blank line, `2024 (a leap year) under actual/actual: 1`, `  the same span under actual/365:      1.00273973`. |

## Calls & error propagation

- Calls `finance.year_fraction`, `round`, `string` under default `on error stop`.
- Unknown convention names raise `GbError` (code 2000): `finance.year_fraction: unknown convention "<name>" -- use actual/360, actual/365, actual/actual or 30/360`.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 07-V01 | R01–R03 | No input; stdout matches [`examples/finance_cookbook/07_day_counts.out`](../../examples/finance_cookbook/07_day_counts.out) byte-for-byte, stderr empty, exit 0. |
| 07-V02 | R01–R03 | Verify `actual/actual` on `2024-01-01..2025-01-01` equals `1`, `30/360` vs `actual/360` interest spread is `USD 138.89`, and an invalid convention raises `GbError` naming the 4 valid conventions. |

## Native diagnostics, dead code & risks

Lines 1–5, 18, 25–27 are comments. No dead executable code or conditional branches.
