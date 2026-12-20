# 09_leases_and_balloons

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 9. Standalone entry point demonstrating optional `fv` and `timing` arguments on `finance.pmt`: payments in arrears (`"end"`) vs in advance (`"begin"`), a balloon balance still owed at term end, saving toward a future target, and verifying equivalence between short-form defaults and explicit trailing arguments. Source: [`examples/finance_cookbook/09_leases_and_balloons.bas`](../../examples/finance_cookbook/09_leases_and_balloons.bas) (line numbers below).

## Entry contract

`program main()` (7–8, 40) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr.

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `monthly`: `GbNumber` (inexact) from `finance.periodic(0.06, 12)` (10).
- `principal`: `Money` `{USD}` `"250000.00"` (11).
- `at_end`: `Money` (USD) from `finance.pmt(monthly, 360, principal)` (15).
- `at_begin`: `Money` (USD) from `finance.pmt(monthly, 360, principal, 0, "begin")` (16).
- `balloon`: `Money` `{USD}` `"-50000.00"` (23).
- `target`: `Money` `{USD}` `"100000.00"` (30).
- `nothing_now`: `Money` `{USD}` `"0.00"` (31).

## Precision, date & quirks

- `at_end - at_begin` (19) subtracts full guard-digit `Money` values (`-1498.8763... - (-1491.4192...) = -7.4570...`), displaying `-7.46`.
- `finance.pmt(monthly, 360, principal, 0, "begin")` (16) and `finance.pmt(monthly, 360, principal, 0, "end")` (39) pass integer `0` for `fv`; `Finance.pair` promotes `0` to `USD 0.00`.
- Line 39 tests exact `Money` equality `finance.pmt(monthly, 360, principal) = finance.pmt(monthly, 360, principal, 0, "end")` (`Money.equals`), printing `true`.

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 09-R01 | 10–11, 15–19 | Compute `at_end = pmt(monthly, 360, principal)` and `at_begin = pmt(monthly, 360, principal, 0, "begin")` and their difference `at_end - at_begin`. | `paid in arrears: -1498.88`, `paid in advance: -1491.42`, `  smaller by:    -7.46`. |
| 09-R02 | 23–26 | With `balloon = USD -50000.00`, compute `pmt(monthly, 360, principal, balloon)` and compare with `at_end`. | Blank line, `with 50,000 owing at the end: -1449.10`, `  versus fully amortized:     -1498.88`. |
| 09-R03 | 30–34 | With `target = USD 100000.00` and `nothing_now = USD 0.00`, compute `pmt(monthly, 180, nothing_now, target)`. | Blank line, `to reach 100,000 in 15 years at 6%:`, `  save each month: -343.86`. |
| 09-R04 | 38–39 | Verify `pmt(monthly, 360, principal) = pmt(monthly, 360, principal, 0, "end")`. | Blank line, `short form equals the full one: true`. |

## Calls & error propagation

- Calls `finance.periodic`, `finance.pmt`, `string` under default `on error stop`.
- Invalid `timing` (anything other than `"end"` or `"begin"`) raises `GbError` (code 2000): `finance.pmt expects timing of "end" or "begin"`.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 09-V01 | R01–R04 | No input; stdout matches [`examples/finance_cookbook/09_leases_and_balloons.out`](../../examples/finance_cookbook/09_leases_and_balloons.out) byte-for-byte, stderr empty, exit 0. |
| 09-V02 | R01–R04 | Verify `atBegin` is smaller in magnitude than `atEnd`, balloon lowers payment magnitude (`-1449.10` vs `-1498.88`), short-form equals explicit `(0, "end")` at guard-digit level (`units()` equal), and invalid timing raises `GbError`. |

## Native diagnostics, dead code & risks

Lines 1–6, 13–14, 21–22, 28–29, 36–37 are comments. No dead executable code or conditional branches.
