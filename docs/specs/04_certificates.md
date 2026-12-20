# 04_certificates

## 1. Identity & Role

- **Source:** [`examples/deposits_cookbook/04_certificates.bas`](../../examples/deposits_cookbook/04_certificates.bas) (lines 1–77)
- **Target Java class:** `org.gbasic.migration.examples.deposits_cookbook.Example04Certificates`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`), Recipe 4
- **Domain:** Standalone demonstration of a 365-day certificate of deposit with a 90-day early-withdrawal penalty redeemed early (reducing principal), at maturity (no penalty), and late in the term (penalty smaller than earned interest).
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/deposits_cookbook/04_certificates.bas`), `tests/run_deposits_cookbook.sh`.
- **Callees:** `stdlib/deposits.bas` (`deposits.certificate`, `deposits.matures`, `deposits.redeem`) → `org.gbasic.migration.stdlib.Deposits`.

## 2. Entry Contract

- `program main()` (`11–66`) takes no CLI arguments, reads no stdin, writes 28 lines to stdout, writes nothing to stderr, and exits 0.
- Local helpers: `ymd(d)` (`68–70`), `two(n)` (`72–77`).

## 3. Files, Keys & Record Layouts

No files or external I/O. In-memory values:
- `cd` (`17–20`): `Deposits.certificate({ opened: 2026-01-01, balance: USD 10000.00, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, term_days: 365, penalty_days: 90 })`.
- `early` (`27`) `"2026-02-01"`, `late` (`57`) `"2026-10-01"`.
- `r` (`28`), `m` (`44`), `l` (`58`): `Deposits.redeem` result records `{ principal, interest, penalty, early, proceeds, principal_reduced }`.

## 4. Precision, Date & Quirk Notes

- Exact USD `Money` arithmetic throughout; penalty is never clamped at earned interest.
- Note trailing space on lines `39` (`"  so the holder gets back less than they put in: "`) and `51` (`"  proceeds are principal plus interest: "`) — must be preserved verbatim for byte-exact golden parity.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `DC04-R01` | `14–23` | Construct CD and print maturity date via `ymd(deposits.matures(cd))`. | `2026-01-01 + 365 days = 2027-01-01`. | Lines 1–2 of `04_certificates.out`. |
| `DC04-R02` | `27–40` | Early redemption on `2026-02-01` (31 days). | `r = deposits.redeem(cd, 2026-02-01)`: interest `42.47`, penalty `123.29`, proceeds `9919.18`, `early = true`, `principal_reduced = true`, `proceeds < principal = true`. | Blank line + lines 4–13 of `04_certificates.out`. |
| `DC04-R03` | `44–52` | Maturity redemption on `deposits.matures(cd)` (`2027-01-01`). | `m = deposits.redeem(cd, 2027-01-01)`: interest `500.00`, penalty `0.00`, proceeds `10500.00`, `early = false`, `proceeds = principal + interest = true`. | Blank line + lines 15–21 of `04_certificates.out`. |
| `DC04-R04` | `57–65` | Late-term early redemption on `2026-10-01` (273 days). | `l = deposits.redeem(cd, 2026-10-01)`: interest `373.97`, penalty `123.29`, proceeds `10250.68`, `proceeds > principal = true`, `l.proceeds < m.proceeds = true`. | Blank line + lines 23–28 of `04_certificates.out`. |
| `DC04-R05` | `68–77` | `ymd(d)` / `two(n)` helper formatting. | Zero-pads single-digit month/day to 2 digits. | `"2027-01-01"`. |

## 6. External Calls & Error Propagation

- Calls `deposits.certificate` (`17`), `deposits.matures` (`23`, `44`), and `deposits.redeem` (`28`, `44`, `58`) under default `on error stop`. No error traps; all inputs are valid.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `DC04-V01` | `DC04-R01`–`DC04-R05` | No CLI args. | Stdout byte-identical to [`examples/deposits_cookbook/04_certificates.out`](../../examples/deposits_cookbook/04_certificates.out), empty stderr, exit 0. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–10`, `25–26`, `42–43`, `54–56` are comments. No dead code, no open questions.
