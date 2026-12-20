# Behavioral Specification: `examples/money_test.bas`

## 1. Identity & Role

- **Program:** `examples/money_test.bas`
- **Target Java Class:** `org.gbasic.migration.examples.MoneyTest`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** Root example — Basic money arithmetic, display rounding, and ordering
- **Callers:** Top-level script (`examples/money_test.bas`), `tests/run_examples.sh`
- **Callees:** Builtin `{USD}` money modifier, `*`, `+`, `>`, `print` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/money_test.out`

## 2. Entry Contract

- **Entry point:** Top-level executable script (`examples/money_test.bas:1-11`), mapped to `public static void main(String[] args)`.
- **Arguments:** None read.
- **Globals / Environment:** None.
- **Exit behavior:** Normal termination (exit code 0); prints 4 lines to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files, channels, or records.
- Single currency `USD` (ISO 4217 minor digits = 2, storage scale = 6).

## 4. Precision, Date & Quirk Notes

- `price{USD}= 19.95` converts numeric literal `19.95` (exact decimal) to `Money(USD, 19_950_000)` (`19.950000`).
- `tax = price * 0.08` computes `19.950000 * 0.08 = 1.596000` (guard digits retained).
- `total = price + tax` computes `19.950000 + 1.596000 = 21.546000` (guard digits retained).
- `print` formats `Money` rounded half-even to minor digits (2 places):
  - `19.950000` → `"19.95"`
  - `1.596000` → `"1.60"`
  - `21.546000` → `"21.55"`
- `total > price` compares internal scaled units (`21_546_000 > 19_950_000` → `true`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `MTEST-R01` | `money_test.bas:1-3` | Unconditional | `price = Money.of(USD, GbNumber.parse("19.95"))`; `tax = price.multiply(GbNumber.parse("0.08"))` (`1.596000`); `total = price.add(tax)` (`21.546000`). | None |
| `MTEST-R02` | `money_test.bas:5-7` | Unconditional | Print `price`, `tax`, `total` via `GbPrint.print`. | `19.95`, `1.60`, `21.55` |
| `MTEST-R03` | `money_test.bas:9-11` | `total.compareTo(price) > 0` (true branch) | Prints `"greater"`. | `greater` |
| `MTEST-R04` | `money_test.bas:9-11` | `total.compareTo(price) <= 0` (false branch) | Prints nothing. | None |

## 6. External Calls & Error Propagation

- No external calls or error traps.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `MTEST-V01` | `MTEST-R01`..`R03` | `price = 19.95`, `rate = 0.08` (`main`) | Byte-exact match with `examples/money_test.out` (`19.95\n1.60\n21.55\ngreater\n`) |
| `MTEST-V02` | `MTEST-R01`, `R02`, `R04` | `price = 19.95`, `rate = 0` (`run` helper) | Prints `19.95\n0.00\n19.95\n` (omits `"greater"`) |
| `MTEST-V03` | `MTEST-R01`, `R02`, `R04` | `price = 19.95`, `rate = -0.05` (`run` helper) | Prints `19.95\n-1.00\n18.95\n` (omits `"greater"`) |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
