# 03_which_rate

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 3. Standalone entry point comparing nominal, periodic, and effective annual interest rates across compounding frequencies and demonstrating the `nominal`/`effective` inverse pair. Source: [`examples/finance_cookbook/03_which_rate.bas`](../../examples/finance_cookbook/03_which_rate.bas) (line numbers below).

## Entry contract

`program main()` (5–6, 31) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `quoted`: exact decimal `GbNumber.parse("0.12")` (8).
- `apy`: exact decimal `GbNumber.parse("0.05")` (25).

## Precision, date & quirks

- `quoted` (`0.12`) and `apy` (`0.05`) are exact decimal `GbNumber` values.
- `finance.periodic`, `finance.effective`, and `finance.nominal` return inexact binary64 `GbNumber`.
- Line 13 subtracts exact `quoted` from inexact `finance.effective(quoted, 12)` (`GbNumber.calculate(SUBTRACT, quoted, ...)`), yielding inexact binary64, then `round(..., 6)` rounds half away from zero to 6 decimal places (`0.006825`).
- `round(..., 6)` on `0.12` (18) and `0.05` (30) prints without trailing zeros (`0.12`, `0.05`).

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 03-R01 | 8, 10–13 | Set `quoted = 0.12`. Compute `periodic(quoted, 12)`, `round(effective(quoted, 12), 6)`, and `round(effective(quoted, 12) - quoted, 6)`. | `quoted (nominal, monthly):  0.12`, `  one month of it:          0.01`, `  what it actually earns:   0.126825`, `  the difference:           0.006825`. |
| 03-R02 | 16–21 | Print blank line and header; compute `round(effective(quoted, n), 6)` for `n` in `{1, 4, 12, 365}`. | `yearly:     0.12`, `quarterly:  0.125509`, `monthly:    0.126825`, `daily:      0.127475`. |
| 03-R03 | 24–27 | Set `apy = 0.05`; compute `round(nominal(apy, 12), 6)`. | Blank line, `an advertised APY of 5% is a nominal rate of`, `  0.048889 compounded monthly`. |
| 03-R04 | 30 | Compose `round(effective(nominal(apy, 12), 12), 6)` to verify round-trip inverse. | `  back to APY: 0.05`. |

## Calls & error propagation

- Calls `finance.periodic`, `finance.effective`, `finance.nominal`, `round`, `string`. All run under default `on error stop`.
- Invalid rate (`<= -1`) or non-positive/non-integer compounding frequency raises `GbError` (code 2000) from `stdlib/finance.bas`.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 03-V01 | R01–R04 | No input; stdout matches [`examples/finance_cookbook/03_which_rate.out`](../../examples/finance_cookbook/03_which_rate.out) byte-for-byte, stderr empty, exit 0. |
| 03-V02 | R02–R04 | Verify monotonicity of effective rates (`n=1 < n=4 < n=12 < n=365`) and inverse property `round(effective(nominal(0.05, 12), 12), 6) == 0.05`. |

## Native diagnostics, dead code & risks

Lines 1–4, 15, 23, 29 are comments. No dead executable code or branches.
