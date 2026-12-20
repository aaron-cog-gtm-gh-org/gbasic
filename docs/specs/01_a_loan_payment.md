# 01_a_loan_payment

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 1. Standalone entry point demonstrating a monthly mortgage payment, total paid, and total interest for a 30-year USD loan using `stdlib/finance.bas`. Source: [`examples/finance_cookbook/01_a_loan_payment.bas`](../../examples/finance_cookbook/01_a_loan_payment.bas) (line numbers below). Also exercised by `tests/run_finance_cookbook.sh`.

## Entry contract

`program main()` (7–8, 24) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. All values are scalar locals:
- `principal`: `Money` locked to `{USD}`, initialized from literal string `"250000.00"` (10).
- `monthly`: `GbNumber` (inexact binary64) returned by `finance.periodic(0.06, 12)` (14).
- `payment`: `Money` (USD) returned by `finance.pmt(monthly, 360, principal)` (16).

## Precision, date & quirks

- `principal {USD}= "250000.00"` (10) parses decimal text directly into fixed-point USD `Money` (2 minor digits + 4 guard digits = 6 decimal places), without binary float conversion.
- `0.06` (14) is an exact decimal literal (`GbNumber.parse("0.06")`); `12` (14) and `360` (16, 22–23) are exact integers. `finance.periodic(0.06, 12)` performs binary64 division and returns `GbNumber` inexact `0.005`.
- `payment` retains all 4 USD guard digits internally (`-1498.8763...`). When displayed via `string(payment)` (18), it renders rounded to 2 minor digits (`-1498.88`), whereas `payment * 360` (22–23) multiplies the full guard-digit `Money` value (`-539595.47`, NOT `-1498.88 * 360 = -539596.80`).
- Sign convention: cash received (`principal`) is positive; cash paid (`payment`, `payment * 360`, `payment * 360 + principal`) is negative.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 01-R01 | 10, 14, 16–18 | Set `principal = USD 250000.00`, `monthly = finance.periodic(0.06, 12)`, `payment = finance.pmt(monthly, 360, principal)` (default `fv = 0`, `timing = "end"`). Print header and formatted monthly payment. | `250,000 at 6% nominal over 30 years`, then `  monthly payment: -1498.88`. |
| 01-R02 | 22 | Multiply full-precision `payment` by exact integer `360` (`Money.multiply(GbNumber.integer(360))`). | `  paid in total:   -539595.47`. |
| 01-R03 | 23 | Add `principal` to `payment * 360` (`Money.add(principal)`). | `  interest:        -289595.47`. |

## Calls & error propagation

- `finance.periodic(0.06, 12)` (14) and `finance.pmt(monthly, 360, principal)` (16) run under default `on error stop`; no error or warning handlers are installed.
- Invalid inputs to `finance.periodic` (e.g., `rate <= -1` or `periods < 1`) or `finance.pmt` (e.g., non-Money amount) raise `GbError` (code 2000) from `stdlib/finance.bas`.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 01-V01 | R01–R03 | No input; stdout matches [`examples/finance_cookbook/01_a_loan_payment.out`](../../examples/finance_cookbook/01_a_loan_payment.out) byte-for-byte, stderr empty, exit 0. |
| 01-V02 | R01–R03 | Verify guard-digit preservation: `payment.toString()` is `"-1498.88"`, `payment.multiply(GbNumber.integer(360)).toString()` is `"-539595.47"` (not `"-539596.80"`), and `total.add(principal).toString()` is `"-289595.47"`. |

## Native diagnostics, dead code & risks

Lines 1–6, 12–13, 20–21 are comments. No dead executable code, no branches, no external files or side effects beyond stdout.
