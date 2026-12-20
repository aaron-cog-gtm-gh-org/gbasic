# 03_tiered_rates

## 1. Identity & Role

- **Source:** [`examples/deposits_cookbook/03_tiered_rates.bas`](../../examples/deposits_cookbook/03_tiered_rates.bas) (lines 1–66)
- **Target Java class:** `org.gbasic.migration.examples.deposits_cookbook.Example03TieredRates`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`), Recipe 3
- **Domain:** Standalone demonstration comparing whole-balance tiered rates vs bracketed (`portion`) tiered interest, verifying slice-by-slice hand arithmetic, and catching the `tiered_rate(..., "portion")` refusal.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/deposits_cookbook/03_tiered_rates.bas`), `tests/run_deposits_cookbook.sh`.
- **Callees:** `stdlib/deposits.bas` (`deposits.tiered_rate`, `deposits.tiered_interest`) → `org.gbasic.migration.stdlib.Deposits`; `stdlib/finance.bas` (`finance.accrue`) → `org.gbasic.migration.stdlib.Finance`.

## 2. Entry Contract

- `program main()` (`11–66`) takes no CLI arguments, reads no stdin, writes 13 lines to stdout, writes nothing to stderr, and exits 0.

## 3. Files, Keys & Record Layouts

No files or external I/O. In-memory values:
- `tiers` (`19–21`): `[{ from: USD 0.00, rate: 0.01 }, { from: USD 10000.00, rate: 0.03 }, { from: USD 50000.00, rate: 0.05 }]`.
- `small` (`23`) USD `"500.00"`, `large` (`24`) USD `"60000.00"`.
- `opened` (`30`) `"2026-01-01"`, `one_year` (`31`) `"2027-01-01"`.
- `slice_a` (`45`) USD `"10000.00"`, `slice_b` (`46`) USD `"40000.00"`, `slice_c` (`47`) USD `"10000.00"`.

## 4. Precision, Date & Quirk Notes

- Tier rates `0.01`, `0.03`, `0.05` are exact decimals (`GbNumber.parse`).
- `by_hand = portioned` (`53`) checks exact `Money` equality (`1800.00`).
- Lines `58–65` install `on error goto next` to catch the `GbRuntimeException` thrown by `deposits.tiered_rate(tiers, large, "portion")`, printing `"refused: " + error.message`, clearing the error, and restoring `on error stop`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `DC03-R01` | `15–28` | Build 3-tier table and query `deposits.tiered_rate` in `"whole"` mode for `500.00` and `60000.00`. | Returns `0.01` and `0.05`. | Lines 1–3 of `03_tiered_rates.out`. |
| `DC03-R02` | `30–41` | Compute 1-year `actual/365` whole-balance vs bracketed interest on `60000.00` and their difference. | `whole_amt = finance.accrue(60000.00, 0.05, 2026-01-01, 2027-01-01, "actual/365") = 3000.00`; `portioned = deposits.tiered_interest(...) = 1800.00`; `whole_amt - portioned = 1200.00`. | Blank line + lines 5–8 of `03_tiered_rates.out`. |
| `DC03-R03` | `45–53` | Recompute bracket slices by hand (`10000@1% + 40000@3% + 10000@5%`) and compare to `portioned`. | `by_hand = 1800.00`; `by_hand = portioned` → `true`. | Blank line + lines 10–11 of `03_tiered_rates.out`. |
| `DC03-R04` | `58–65` | Call `deposits.tiered_rate(tiers, large, "portion")` under `on error goto next`. | Catches refusal and prints `"refused: " + error.message`; clears error; restores `on error stop`. | Blank line + line 13 (`refused: deposits.tiered_rate: only the whole-balance mode returns a single rate; use deposits.tiered_interest for portions`). |

## 6. External Calls & Error Propagation

- Calls `deposits.tiered_rate` (`27`, `28`, `33`, `59`), `finance.accrue` (`34`, `48–50`), and `deposits.tiered_interest` (`35`).
- Line `59` expects and catches `GbRuntimeException` from `Deposits.tieredRate`; all other calls run under `on error stop`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `DC03-V01` | `DC03-R01`–`DC03-R04` | No CLI args. | Stdout byte-identical to [`examples/deposits_cookbook/03_tiered_rates.out`](../../examples/deposits_cookbook/03_tiered_rates.out), empty stderr, exit 0. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–10`, `43–44`, `55–57` are comments. No dead code, no open questions.
