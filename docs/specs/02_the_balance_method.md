# 02_the_balance_method

## 1. Identity & Role

- **Source:** [`examples/deposits_cookbook/02_the_balance_method.bas`](../../examples/deposits_cookbook/02_the_balance_method.bas) (lines 1–64)
- **Target Java class:** `org.gbasic.migration.examples.deposits_cookbook.Example02TheBalanceMethod`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`), Recipe 2
- **Domain:** Standalone demonstration comparing `daily`, `average_daily`, and `minimum` deposit balance methods under a late-period withdrawal and under an idle control.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/deposits_cookbook/02_the_balance_method.bas`), `tests/run_deposits_cookbook.sh`.
- **Callees:** `stdlib/deposits.bas` (`deposits.account`, `deposits.apply`) → `org.gbasic.migration.stdlib.Deposits`.

## 2. Entry Contract

- `program main()` (`10–55`) takes no CLI arguments, reads no stdin, writes 11 lines to stdout, writes nothing to stderr, and exits 0.
- Local helper: `acct(method)` (`57–64`) builds a USD `10000.00` account opened `2026-01-01`, rate `0.05`, `actual/365`, `crediting: 30` with the requested `balance_method`.

## 3. Files, Keys & Record Layouts

No files or external I/O. In-memory values:
- `opened` (`13`, `59`) `"2026-01-01"`, `eom` (`14`) `"2026-01-31"`, `mid` (`15`) `"2026-01-21"`.
- `balance` (`16`, `60`) USD `"10000.00"`, `big` (`17`) USD `"9000.00"`.
- `events` (`25`): single withdrawal `[{ on: 2026-01-21, kind: "withdrawal", amount: USD 9000.00 }]`.
- `d`, `a`, `n` (`27–29`), `q`, `r` (`51–52`): `Deposits.apply` result records.

## 4. Precision, Date & Quirk Notes

- Line `37` computes `round(number(string(d.credited)) / number(string(n.credited)), 1)`:
  - `string(d.credited)` is `"28.77"`, `string(n.credited)` is `"4.11"`.
  - `number("28.77")` and `number("4.11")` parse as exact decimals (`GbNumber.parse`), then `/` performs binary64 division (`28.77 / 4.11 = 7.0`), and `round(..., 1)` rounds to 1 decimal place (`7`, formatted by `string(...)` as `"7"`).
- `d.credited = a.credited` (`46`) and `q.credited = r.credited` (`54`) compare exact `Money` values (including guard digits).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `DC02-R01` | `13–29`, `57–64` | Create `daily`, `average_daily`, `minimum` accounts via `acct(method)` and apply `events` through `2026-01-31`. | `d`, `a`, `n = deposits.apply(..., events, 2026-01-31)`. | `d.credited = 28.77`, `a.credited = 28.77`, `n.credited = 4.11`. |
| `DC02-R02` | `31–38` | Print credited interest for all three methods and the rounded ratio `d / n`. | `round(number(string(d.credited)) / number(string(n.credited)), 1)` → `7`. | Lines 1–6 of `02_the_balance_method.out`. |
| `DC02-R03` | `45–47` | Assert linear-interest equality of `daily` and `average_daily` at a constant rate. | `d.credited = a.credited` → `true`. | Blank line + lines 8–9 of `02_the_balance_method.out`. |
| `DC02-R04` | `51–54` | Idle control: apply `[]` to `daily` and `minimum` through `2026-01-31`. | `q.credited = r.credited` → `true`. | Blank line + line 11 (`with no activity at all, daily and minimum agree: true`). |

## 6. External Calls & Error Propagation

- Calls `deposits.account` (`61`) and `deposits.apply` (`27–29`, `51–52`) under default `on error stop`. No error traps; all inputs are valid.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `DC02-V01` | `DC02-R01`–`DC02-R04` | No CLI args. | Stdout byte-identical to [`examples/deposits_cookbook/02_the_balance_method.out`](../../examples/deposits_cookbook/02_the_balance_method.out), empty stderr, exit 0. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–9`, `23–24`, `40–44`, `49–50` are comments. Lines `13` and `16` declare local `opened` and `balance` in `main()` that are unused because `acct(method)` (`59–60`) constructs its own copies — harmless dead local bindings.
