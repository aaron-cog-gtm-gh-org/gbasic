# Behavioral Specification: `examples/money_cookbook/04_splitting_a_bill.bas`

## 1. Identity & Role

- **Program:** `examples/money_cookbook/04_splitting_a_bill.bas`
- **Target Java Class:** `org.gbasic.migration.examples.money_cookbook.Example04SplittingABill`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** `money_cookbook` (Recipe 4 — Money allocation into payable minor units)
- **Callers:** CLI entry point (`program main(args)`), cookbook harness
- **Callees:** Builtin `money.allocate`, builtin `string()`, `print` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/money_cookbook/04_splitting_a_bill.out`

## 2. Entry Contract

- **Entry point:** `program main(args)` (`examples/money_cookbook/04_splitting_a_bill.bas:8-39`)
- **Arguments (`args`):** Array of CLI string arguments; unread by program.
- **Globals / Environment:** None read or mutated.
- **Exit behavior:** Normal termination (exit code 0); prints 8 lines (including 2 blank lines) to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files, channels, databases, or records.
- Uses fixed-point `Money` values (minor digits + 4 guard digits):
  - `USD`: ISO 4217 minor digits = 2 (storage scale = 6, `10^4` guard units per cent).
  - `JPY`: ISO 4217 minor digits = 0 (storage scale = 4, `10^4` guard units per yen).

## 4. Precision, Date & Quirk Notes

- **Money allocation algorithm (`src/eval.c:39927-40070`):**
  - Splits at the **minor unit** level (`minor = units / 10^4`, `frac = units % 10^4`).
  - For count `n` (`1 <= n <= 1_000_000`), builds `n` equal weights `[1, 1, ..., 1]`.
  - For weight array `weights` (length >= 1, each weight whole number >= 0, sum `total_weight > 0`), each part `i` receives floor share `floor(|minor| * weights[i] / total_weight)`.
  - Remainder `r = |minor| - sum(shares)` is distributed 1 minor unit at a time in index order `i = 0 .. parts-1`, skipping entries with `weights[i] == 0`.
  - Each share is multiplied back by `10^4`, negated if `minor < 0 || (minor == 0 && frac < 0)`, and any unpayable guard-digit fraction `frac` is added to part `0` so the parts sum back to the exact original `Money` value.
- **Display formatting:** `string(array)` formats as `[elem0,elem1,...]` with no spaces after commas; each `Money` element renders rounded half-even to its currency's minor digits (`GbPrint.format`).
- **Equality:** `t2 = bill` compares exact `Money` units (and currency). `string(true)` renders `"true"`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `SPLIT-R01` | `04_splitting_a_bill.bas:9-12` | Unconditional | `bill = Money.of("USD", "100.00")` (`10000` cents); `parts = money.allocate(bill, 3)` → `[33.34, 33.33, 33.33]` (remainder 1 cent goes to index 0). | `100.00 three ways: [33.34,33.33,33.33]` |
| `SPLIT-R02` | `04_splitting_a_bill.bas:17-21` | Loop over `parts` (3 elements) | `total = Money.of("USD", "0.00")`; `for each p in parts: total = total + p` → `100.00`. | `  they sum to:     100.00` |
| `SPLIT-R03` | `04_splitting_a_bill.bas:24-26` | Unconditional | Blank line; `shares = money.allocate(bill, [1, 1, 2])` (`total_weight = 4`, shares `2500, 2500, 5000` cents, remainder 0). | `` (blank line), then `split 1:1:2      : [25.00,25.00,50.00]` |
| `SPLIT-R04` | `04_splitting_a_bill.bas:27-28` | Unconditional | `awkward = money.allocate(bill, [1, 1, 1, 1, 1, 1, 7])` (`total_weight = 13`; `10000*1/13 = 769` x6, `10000*7/13 = 5384`; `assigned = 9998`, `remainder = 2` → indices 0 and 1 get +1 cent → `[7.70, 7.70, 7.69, 7.69, 7.69, 7.69, 53.84]`). | `split six and one: [7.70,7.70,7.69,7.69,7.69,7.69,53.84]` |
| `SPLIT-R05` | `04_splitting_a_bill.bas:29-33` | Loop over `awkward` (7 elements) | `t2 = Money.of("USD", "0.00")`; `for each p in awkward: t2 = t2 + p`; compare `t2.equals(bill)` → `true`. | `  still exact:     true` |
| `SPLIT-R06` | `04_splitting_a_bill.bas:36-38` | Unconditional | Blank line; `y = Money.of("JPY", "100")` (0 minor digits); `money.allocate(y, 3)` → `[34, 33, 33]` (remainder 1 yen goes to index 0). | `` (blank line), then `JPY 100 three ways: [34,33,33]` |

- Lines `1-7`, `14-16`, `23`, `35`: Comments only.
- Lines `8`, `39`: `program main(args)` / `end program` plumbing.

## 6. External Calls & Error Propagation

- `money.allocate(amount, countOrWeights)`:
  - Refuses count `< 1` or `> 1_000_000` (`"money.allocate expects a whole part count of 1 or more"`).
  - Refuses empty weights (`"money.allocate needs at least one weight"`), negative weights (`"money.allocate weights must be whole numbers of 0 or more"`), all-zero weights (`"money.allocate weights must not all be zero"`), and weight sum overflow (`"money.allocate weights are too large"`).
- No error traps in this program; all inputs are valid.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `SPLIT-V01` | `SPLIT-R01`..`R06` | `args = []` | Byte-exact match with `examples/money_cookbook/04_splitting_a_bill.out` |
| `SPLIT-V02` | `money.allocate` branches | Zero-weight skipped during remainder (`100.00`, `[0, 1, 1, 1]`) | `[0.00, 33.34, 33.33, 33.33]`, sums to `100.00` |
| `SPLIT-V03` | `money.allocate` branches | Negative amount (`-100.00`, `3`) | `[-33.34, -33.33, -33.33]`, sums to `-100.00` |
| `SPLIT-V04` | `money.allocate` branches | Guard-digit fraction (`100.0005`, `3`) | `[33.3405, 33.3300, 33.3300]`, exact sum `100.0005` |
| `SPLIT-V05` | `money.allocate` refusals | Count 0, empty weights, negative weight, all-zero weights | Throws `IllegalArgumentException` with matching refusal message |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
