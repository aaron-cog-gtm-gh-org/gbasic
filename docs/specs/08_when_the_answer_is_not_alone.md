# 08_when_the_answer_is_not_alone

## Identity & role

Wave 2, batch `wave-2-01-finance-cookbook`, Recipe 8. Standalone entry point demonstrating IRR uniqueness and failure semantics: a conventional single-sign-change project (silent), a non-conventional two-sign-change project (returns one root and emits warning `[2100]`, captured via `on warning goto next`), verification that both 100% and 200% yield zero NPV, and an all-positive project with no root (captured via `on error goto next`). Source: [`examples/finance_cookbook/08_when_the_answer_is_not_alone.bas`](../../examples/finance_cookbook/08_when_the_answer_is_not_alone.bas) (line numbers below).

## Entry contract

`program main()` (6–7, 44) takes no arguments, reads no stdin, and loads `finance` (`stdlib/finance.bas`). No session globals or mutable in/out parameters. Exits 0 on success with empty stderr (both the warning and the error are intercepted by frame handlers).

## Files, keys & record layouts

No program data files, channels, or record layouts. Local variables:
- `a`, `b`: `Money` `{USD}` (`"-1000.00"`, `"600.00"`) (11–12).
- `m0`, `m1`, `m2`: `Money` `{USD}` (`"-1000.00"`, `"5000.00"`, `"-6000.00"`) (20–22).
- `r`: `GbNumber` (inexact) returned by `finance.irr([m0, m1, m2])` (23).
- `w`: captured warning message record (`w.message`) from `warning` (24, 27).
- `never`: unpopulated target of the failing `finance.irr([b, b])` call (38).

## Precision, date & quirks

- `on warning goto next` (19) suppresses default stderr emission of `[2100]` warnings and stores the warning record in `warning`; `on warning print` (28) restores default stderr warning printing. In Java, pass a capturing `Consumer<String>` to `Finance.irr(flows, consumer)` so stderr stays empty.
- `finance.irr([m0, m1, m2])` scans `[-0.999999, 10]` in 400 steps and bisects the first bracket (`1.0`, i.e., `100%`). `round(r * 100, 2)` formats without trailing zeros as `"100"`.
- Lines 32–33 pass exact decimal `1.0` and `2.0` (`GbNumber.parse("1.0")`, `GbNumber.parse("2.0")`) to `finance.npv`, then add `m0`; both display `0.00`.
- `on error goto next` (37) catches `GbError` (code 2000) from `finance.irr([b, b])` (38), sets `error`, prints `"all-positive flows: " + error.message` inside `if error then` (39–42), calls `error.clear()`, and restores `on error stop` (43).

## Business rules & branches

| Rule | Source lines | Trigger and mutation | Observable result |
| --- | --- | --- | --- |
| 08-R01 | 11–13 | Single sign change `[-1000, 600, 600]`: call `finance.irr`, multiply by 100, round to 2 places. Silent (no warning). | `conventional project: 13.07%`. |
| 08-R02 | 18–28 | Arm `on warning goto next`. Two sign changes `[-1000, 5000, -6000]`: call `finance.irr`, capture warning message `w.message`, print rounded rate (`100%`) and warning text, restore `on warning print`. | Blank line, `two sign changes: a rate comes back (100%)`, `and gBASIC says so:`, `  finance.irr: these flows change sign 2 times, so more than one rate can satisfy them -- the one returned is a root, not necessarily the only one`. |
| 08-R03 | 31–33 | Verify both roots: `finance.npv(1.0, [m1, m2]) + m0` and `finance.npv(2.0, [m1, m2]) + m0`. | Blank line, `npv at 100%: 0.00`, `npv at 200%: 0.00`. |
| 08-R04 | 36–43 | Arm `on error goto next`. Call `finance.irr([b, b])` (no sign change -> throws `GbError`). Branch `if error then` (true): print `"all-positive flows: " + error.message` and clear error; false branch skips print/clear. Restore `on error stop`. | Blank line, `all-positive flows: finance.irr: no rate between -100% and 1000% makes these flows break even`. |

## Calls & error propagation

- `finance.irr([a, b, b])` (13): silent, returns ~0.130662.
- `finance.irr([m0, m1, m2])` (23): emits warning `[2100]` (`stdlib/finance.bas:577:13`), intercepted by `on warning goto next`, returns `1.0`.
- `finance.npv(1.0, [m1, m2])` (32) and `finance.npv(2.0, [m1, m2])` (33): silent, return `USD 1000.00`.
- `finance.irr([b, b])` (38): raises `GbError` (code 2000, `stdlib/finance.bas:529:13`), intercepted by `on error goto next` and cleared.

## Test vectors

| Vector | Rules | Seed & expected |
| --- | --- | --- |
| 08-V01 | R01–R04 | No input; stdout matches [`examples/finance_cookbook/08_when_the_answer_is_not_alone.out`](../../examples/finance_cookbook/08_when_the_answer_is_not_alone.out) byte-for-byte, stderr empty, exit 0. |
| 08-V02 | R01–R04 | Verify conventional flows emit 0 warnings; two-sign-change flows emit exactly 1 warning with exact message and return root `1.0` while NPV is `0.00` at both `1.0` and `2.0`; all-positive flows throw `GbError` with exact message; false branch of `if error` prints nothing when a valid flow is supplied. |

## Native diagnostics, dead code & risks

Lines 1–5, 9–10, 15–17, 30, 35 are comments. The false arm of `if error` (39) is not reached on the fixed fixture. Stderr must remain empty because both the warning and error are handled.
