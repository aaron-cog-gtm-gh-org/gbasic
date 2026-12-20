# Behavioral Specification: `04_splitting_a_bill`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program ID** | `04_splitting_a_bill` |
| **Source Path** | `examples/money_cookbook/04_splitting_a_bill.bas` (39 lines, UTF-8) |
| **Golden Output Path** | `examples/money_cookbook/04_splitting_a_bill.out` (8 lines, 218 bytes, LF line endings with trailing `\n`) |
| **Migration Wave** | Wave 0 (POC Slice — program 4 of 5) |
| **Domain** | Money Cookbook — exact payable-unit bill splitting & proportional allocation (`money.allocate`) |
| **Target Java Class** | `com.citi.cosmos.gbasic.money.SplittingABillProgram` |
| **Callers** | Top-level standalone program (`program main(args)`); invoked by cookbook/example test harnesses (`./gbasic examples/money_cookbook/04_splitting_a_bill.bas`) |
| **Callees** | None (`0` `load` directives, `0` `CALL`/`RUN` statements). Uses only built-in gBASIC runtime functions `money.allocate(amount, spec)` (`src/eval.c:39927-40070`) and `string(value)` |

---

## 2. Entry Contract

| Item | Specification | Line Cite |
|---|---|---|
| **Entry Point** | `program main(args)` | `examples/money_cookbook/04_splitting_a_bill.bas:8` |
| **`ENTER` / CLI Parameters** | `args` — read-only string array of CLI arguments; **unused** by program body | `examples/money_cookbook/04_splitting_a_bill.bas:8` |
| **`STBL()` / Global State** | None read or written. Relies solely on built-in ISO 4217 currency table (`USD` exponent `2`, `JPY` exponent `0`; `src/currency_table.h`) | `examples/money_cookbook/04_splitting_a_bill.bas:9,17,29,37` |
| **Exit Point** | `end program` — normal termination, exit code `0` | `examples/money_cookbook/04_splitting_a_bill.bas:39` |
| **Observable Side Effects** | Writes 8 lines (218 bytes, LF-terminated) to `stdout` via `print`. No file I/O, no network I/O, no environment mutations | `examples/money_cookbook/04_splitting_a_bill.bas:12,21,24,26,28,33,36,38` |

---

## 3. Files, Keys & Record Layouts

This program opens **no** data files, channels, `MKEYED`/`DIRECT`/`SERIAL` files, or `IOLIST`/string templates.

### In-Memory Value Layouts

| Variable | Declared / Inferred Type | Currency / Scale | Initial Value | Line Cite |
|---|---|---|---|---|
| `bill` | `VALUE_MONEY` (`GbMoney`) | `USD`: `minorExponent = 2`, `guardDigits = 4`, `storageScale = 6` | `"100.00"` (`100_000_000` scaled units = `10_000` minor cents) | `examples/money_cookbook/04_splitting_a_bill.bas:9` |
| `parts` | `VALUE_ARRAY` of `VALUE_MONEY` (`List<GbMoney>`) | `USD` (`storageScale = 6`), length `3` | `[33.34, 33.33, 33.33]` | `examples/money_cookbook/04_splitting_a_bill.bas:11` |
| `total` | `VALUE_MONEY` (`GbMoney`) | `USD` (`storageScale = 6`) | `"0.00"` → mutated in loop to `100.00` | `examples/money_cookbook/04_splitting_a_bill.bas:17-20` |
| `shares` | `VALUE_ARRAY` of `VALUE_MONEY` (`List<GbMoney>`) | `USD` (`storageScale = 6`), length `3` | `[25.00, 25.00, 50.00]` | `examples/money_cookbook/04_splitting_a_bill.bas:25` |
| `awkward` | `VALUE_ARRAY` of `VALUE_MONEY` (`List<GbMoney>`) | `USD` (`storageScale = 6`), length `7` | `[7.70, 7.70, 7.69, 7.69, 7.69, 7.69, 53.84]` | `examples/money_cookbook/04_splitting_a_bill.bas:27` |
| `t2` | `VALUE_MONEY` (`GbMoney`) | `USD` (`storageScale = 6`) | `"0.00"` → mutated in loop to `100.00` | `examples/money_cookbook/04_splitting_a_bill.bas:29-32` |
| `y` | `VALUE_MONEY` (`GbMoney`) | `JPY`: `minorExponent = 0`, `guardDigits = 4`, `storageScale = 4` | `"100"` (`1_000_000` scaled units = `100` whole yen) | `examples/money_cookbook/04_splitting_a_bill.bas:37` |

---

## 4. Precision, Date & Quirk Notes

1. **Fixed-Scale Money Storage (`MONEY_GUARD_DIGITS = 4`)**:
   - Every `VALUE_MONEY` stores signed 64-bit integer scaled units at `storageScale = minorExponent + 4`, bounded to `[Long.MIN_VALUE + 1, Long.MAX_VALUE]`.
   - `USD` (`minorExponent = 2`): `storageScale = 6` (`1.00 USD = 1_000_000` scaled units; `1 cent = 10_000` scaled units; `GUARD_FACTOR = 10_000`).
   - `JPY` (`minorExponent = 0`): `storageScale = 4` (`1 JPY = 10_000` scaled units; `1 minor unit (1 yen) = 10_000` scaled units; `GUARD_FACTOR = 10_000`).
   - Authored money text via modifier syntax `var {CODE}= "text"` uses `MONEY_EXCESS_REJECT` (`GbMoney.fromText`), rejecting any text with more fractional digits than `storageScale`.

2. **Exact `money.allocate(amount, spec)` Algorithm (`src/eval.c:39927-40070`)**:
   - **Spec resolution**:
     - If `spec` is a whole number `n` (`1 <= n <= 1_000_000`): expands to an array of `n` equal weights `[1, 1, ..., 1]` (`src/eval.c:39961-39972`).
     - If `spec` is an array of numbers: requires `parts >= 1`, every weight `w_i` an integer `>= 0`, `total_weight = sum(w_i)` within signed 64-bit range, and `total_weight > 0` (`src/eval.c:39973-40013`).
   - **Minor-unit decomposition**:
     - `guard = 10^4 = 10_000`
     - `minor = m.units / guard` (truncating toward zero)
     - `frac = m.units % guard` (signed remainder below one minor unit; `0` for payable amounts)
     - `negative = (minor < 0) || (minor == 0 && frac < 0)`
     - `mag = |minor|` (unsigned 64-bit magnitude in whole minor units)
   - **Proportional floor allocation**:
     - For each `i in 0 .. parts - 1`: `share[i] = floor((mag * weights[i]) / total_weight)` using wide unsigned integer arithmetic (`__uint128_t` in C / `BigInteger` in Java) so `mag * weights[i]` cannot overflow.
     - `assigned = sum(share[i])`
     - `remainder = mag - assigned` (`0 <= remainder < parts`)
   - **Remainder distribution (critical quirk)**:
     - Iterates sequentially `i = 0, 1, ..., parts - 1` while `remainder > 0`: skips any slot with `weights[i] == 0`, otherwise increments `share[i] += 1` and decrements `remainder--` (`src/eval.c:40045-40049`).
     - **Important**: Although the comment at `src/eval.c:40042-40044` mentions "largest weight first among equals", the actual C implementation distributes strictly left-to-right by index `0, 1, ...` among nonzero-weight slots. Thus `money.allocate(100.00 USD, [1, 1, 1, 1, 1, 1, 7])` assigns the 2 remainder cents to indices `0` and `1` (`[7.70, 7.70, 7.69, 7.69, 7.69, 7.69, 53.84]`), NOT to index `6` (weight 7).
   - **Re-scaling & sign/fraction restoration**:
     - For each `i`: `units = share[i] * guard` (checked for signed 64-bit overflow); if `negative`, `units = -units`; if `i == 0`, `units += frac` (so any sub-minor guard-digit fraction rides on part `0` and exact sum conservation still holds).
     - Each resulting element has currency `m.currency` and exponent `m.exponent`.
   - **Exact Sum-Conservation Invariant**:
     - `sum_{i=0}^{parts-1} result[i].units == amount.units` holds identically for every valid allocation (positive, zero, negative, equal, weighted, with or without guard-digit fractions, any currency exponent).

3. **Formatting & Equality Quirks**:
   - `string(money)` formats to `currency.minorExponent` decimal places using `HALF_EVEN` rounding: `USD` displays 2 decimal places (`33.34`, `100.00`), `JPY` displays 0 decimal places (`34`, `33`).
   - `string(array)` renders `[elem0,elem1,...]` with **no spaces** after commas (`GbFormat.formatMoneyList`).
   - `t2 = bill` in gBASIC is exact value equality (`=`, not assignment) comparing both currency code and full `storageScale` scaled units; `string(boolean)` renders lowercase `"true"` or `"false"` (`GbFormat.formatBool`).
   - `print ""` outputs a single blank line (`\n`).
   - No date/time operations, no `PRECISION` directives, no 1-based substring slicing, and no `ON ... GOTO` statements appear in this program.

---

## 5. Exhaustive Business Rules & Branches

### Business Rules Table

| Rule ID | Lines (`04_splitting_a_bill.bas`) | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `04_splitting_a_bill-R01` | `8-9` | Program entry (`program main(args)`) | Parse `"100.00"` under `USD` (`minorExponent=2`, `storageScale=6`) via `GbMoney.fromText(USD, "100.00")`; bind `bill = 100.000000 USD` (`100_000_000` scaled units = `10_000` cents) | None |
| `04_splitting_a_bill-R02` | `11-12` | Unconditional after `R01` | `parts = money.allocate(bill, 3)`: `mag = 10_000` cents, weights `[1,1,1]`, `totalWeight = 3`; floor shares `[3333, 3333, 3333]` (`assigned = 9999`), `remainder = 1` added to index `0` → `[3334, 3333, 3333]` cents = `[33.34 USD, 33.33 USD, 33.33 USD]` | Prints `100.00 three ways: [33.34,33.33,33.33]\n` |
| `04_splitting_a_bill-R03` | `17-21` | Unconditional after `R02`; iterates `for each p in parts` (`3` iterations) | Initialize `total {USD}= "0.00"`; accumulate `total = total + p` (`0.00 -> 33.34 -> 66.67 -> 100.00 USD`, verifying exact sum conservation: `total.scaledUnits() == bill.scaledUnits()`) | Prints `  they sum to:     100.00\n` |
| `04_splitting_a_bill-R04` | `24` | Unconditional after `R03` | Emit section separator blank line | Prints `\n` |
| `04_splitting_a_bill-R05` | `25-26` | Unconditional after `R04` | `shares = money.allocate(bill, [1, 1, 2])`: `mag = 10_000` cents, `totalWeight = 4`; floor shares `[2500, 2500, 5000]` (`assigned = 10_000`), `remainder = 0` → `[25.00 USD, 25.00 USD, 50.00 USD]` | Prints `split 1:1:2      : [25.00,25.00,50.00]\n` |
| `04_splitting_a_bill-R06` | `27-28` | Unconditional after `R05` | `awkward = money.allocate(bill, [1, 1, 1, 1, 1, 1, 7])`: `mag = 10_000` cents, `totalWeight = 13`; floor shares `[769, 769, 769, 769, 769, 769, 5384]` (`assigned = 9998`), `remainder = 2` added `+1` to index `0` and `+1` to index `1` → `[770, 770, 769, 769, 769, 769, 5384]` cents = `[7.70, 7.70, 7.69, 7.69, 7.69, 7.69, 53.84]` USD | Prints `split six and one: [7.70,7.70,7.69,7.69,7.69,7.69,53.84]\n` |
| `04_splitting_a_bill-R07` | `29-33` | Unconditional after `R06`; iterates `for each p in awkward` (`7` iterations) | Initialize `t2 {USD}= "0.00"`; accumulate `t2 = t2 + p` (`0.00 -> 7.70 -> 15.40 -> 23.09 -> 30.78 -> 38.47 -> 46.16 -> 100.00 USD`); evaluate exact money equality `t2 = bill` (`t2.sameValue(bill)` → `true`) | Prints `  still exact:     true\n` |
| `04_splitting_a_bill-R08` | `36` | Unconditional after `R07` | Emit section separator blank line | Prints `\n` |
| `04_splitting_a_bill-R09` | `37-39` | Unconditional after `R08`; program exits at line 39 | Parse `"100"` under `JPY` (`minorExponent=0`, `storageScale=4`) via `GbMoney.fromText(JPY, "100")` (`1_000_000` scaled units = `100` whole yen); compute `money.allocate(y, 3)`: `mag = 100` yen, weights `[1,1,1]`, `totalWeight = 3`; floor shares `[33, 33, 33]` (`assigned = 99`), `remainder = 1` added to index `0` → `[34 JPY, 33 JPY, 33 JPY]`; format each with `0` decimal places | Prints `JPY 100 three ways: [34,33,33]\n`; exits with code `0` |
| `04_splitting_a_bill-R10` | Runtime (`src/eval.c:40017-40064`) | `money.allocate` invoked with zero weights, negative amounts, or guard-digit fractions | Zero-weight slots receive `0` and are skipped during remainder distribution (`if (weights[i] == 0) continue`); negative amounts allocate magnitude and negate each part; sub-minor fraction `frac = units % 10_000` is added to part `0` so exact sum conservation holds unconditionally | Exact sum of returned parts equals input `amount` across all cases |
| `04_splitting_a_bill-R11` | Runtime (`src/eval.c:39961-40013`) | `money.allocate` invoked with invalid part count (`<= 0`) or invalid weights (empty array, negative weight, all-zero weights, weight sum overflow) | Rejects invalid allocation spec by throwing `GbMoneyException` (gBASIC error code `1003`, domain `"money"`) | Throws `GbMoneyException`; no partial result returned |

### Complete Line-Coverage Mapping (`examples/money_cookbook/04_splitting_a_bill.bas`, lines 1–39)

| Line Range | Classification | Mapping |
|---|---|---|
| `1-6` | Comment | File header comment explaining division vs allocation |
| `7` | Blank | Formatting whitespace |
| `8` | Plumbing / Entry | `04_splitting_a_bill-R01` (`program main(args)`) |
| `9` | Executable | `04_splitting_a_bill-R01` (`bill {USD}= "100.00"`) |
| `10` | Blank | Formatting whitespace |
| `11-12` | Executable | `04_splitting_a_bill-R02` (`parts = money.allocate(bill, 3)` + `print`) |
| `13` | Blank | Formatting whitespace |
| `14-16` | Comment | Explains sum-conservation property |
| `17-21` | Executable | `04_splitting_a_bill-R03` (`total` loop + `print`) |
| `22` | Blank | Formatting whitespace |
| `23` | Comment | Introduces weighted allocation |
| `24` | Executable | `04_splitting_a_bill-R04` (`print ""`) |
| `25-26` | Executable | `04_splitting_a_bill-R05` (`shares` `[1, 1, 2]` + `print`) |
| `27-28` | Executable | `04_splitting_a_bill-R06` (`awkward` `[1, 1, 1, 1, 1, 1, 7]` + `print`) |
| `29-33` | Executable | `04_splitting_a_bill-R07` (`t2` loop + `t2 = bill` + `print`) |
| `34` | Blank | Formatting whitespace |
| `35` | Comment | Introduces zero-decimal currency (JPY) |
| `36` | Executable | `04_splitting_a_bill-R08` (`print ""`) |
| `37-38` | Executable | `04_splitting_a_bill-R09` (`y {JPY}= "100"` + `money.allocate(y, 3)` + `print`) |
| `39` | Plumbing / Exit | `04_splitting_a_bill-R09` (`end program`) |

Every line (`1–39`) is mapped. **Dead code: 0 lines.**

---

## 6. External Calls & Error Propagation

### External Calls
- **`load` / `CALL` / `RUN`**: None.
- **Built-in runtime calls**:
  1. `money.allocate(bill, 3)` (`examples/money_cookbook/04_splitting_a_bill.bas:11`) → `MoneyAllocator.allocate(bill, 3)`
  2. `money.allocate(bill, [1, 1, 2])` (`examples/money_cookbook/04_splitting_a_bill.bas:25`) → `MoneyAllocator.allocate(bill, new long[]{1, 1, 2})`
  3. `money.allocate(bill, [1, 1, 1, 1, 1, 1, 7])` (`examples/money_cookbook/04_splitting_a_bill.bas:27`) → `MoneyAllocator.allocate(bill, new long[]{1, 1, 1, 1, 1, 1, 7})`
  4. `money.allocate(y, 3)` (`examples/money_cookbook/04_splitting_a_bill.bas:38`) → `MoneyAllocator.allocate(y, 3)`
  5. `string(...)` (`examples/money_cookbook/04_splitting_a_bill.bas:12,21,26,28,33,38`) → `GbFormat.formatMoneyList(...)`, `GbMoney.format()`, `GbFormat.formatBool(...)`

### Error Trapping & Propagation Map
- `04_splitting_a_bill.bas` declares **no** `on error goto next`, `SETERR`, `ERR=`, `DOM=`, or `END=` traps.
- All inputs in the program are valid constants, so **no** runtime errors are raised during normal execution.
- Underlying runtime errors that `money.allocate` can raise if called with invalid inputs (`src/eval.c:39942-40059`, code `1003`, domain `"money"`):
  - Non-positive / non-integer part count (`parts <= 0` or `> 1_000_000`) → `GbMoneyException`
  - Empty weights array (`weights.length == 0`) → `GbMoneyException`
  - Negative weight (`weights[i] < 0`) → `GbMoneyException("money.allocate weights must be whole numbers of 0 or more")`
  - Weight sum overflow (`Long.MAX_VALUE` exceeded) → `GbMoneyException("money.allocate weights are too large")`
  - All-zero weights (`totalWeight <= 0`) → `GbMoneyException("money.allocate weights must not all be zero")`
  - Scaled-unit overflow (`share * 10_000` overflows signed 64-bit) → `GbMoneyException("money value is out of range")`

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs & Seeded State | Expected Outputs & Assertions |
|---|---|---|---|
| `TV01` | `R01` | `MoneyRegistry` (default ISO 4217); `bill = GbMoney.fromText(USD, "100.00")` | `bill.currency().code() == "USD"`, `minorExponent == 2`, `storageScale == 6`, `scaledUnits() == 100_000_000L`, `format() == "100.00"`, `toFullText() == "100.000000"` |
| `TV02` | `R02` | `bill = 100.00 USD`, `parts = 3` | `MoneyAllocator.allocate(bill, 3)` returns 3 elements: `["33.34", "33.33", "33.33"]`; `GbFormat.formatMoneyList(parts)` == `"[33.34,33.33,33.33]"`; output line: `"100.00 three ways: [33.34,33.33,33.33]"` |
| `TV03` | `R03` | `parts` from `TV02`, initial `total = 0.00 USD` | Summing `parts` yields `total = 100.00 USD`, `total.sameValue(bill) == true`, `total.scaledUnits() == 100_000_000L`; output line: `"  they sum to:     100.00"` |
| `TV04` | `R04`, `R05` | `bill = 100.00 USD`, weights `[1, 1, 2]` | Blank separator line `""`; `MoneyAllocator.allocate(bill, [1, 1, 2])` returns `["25.00", "25.00", "50.00"]`; sum equals `bill`; output line: `"split 1:1:2      : [25.00,25.00,50.00]"` |
| `TV05` | `R06` | `bill = 100.00 USD`, weights `[1, 1, 1, 1, 1, 1, 7]` | `MoneyAllocator.allocate(bill, [1, 1, 1, 1, 1, 1, 7])` returns 7 elements: `["7.70", "7.70", "7.69", "7.69", "7.69", "7.69", "53.84"]` (2 remainder cents go to indices 0 and 1); output line: `"split six and one: [7.70,7.70,7.69,7.69,7.69,7.69,53.84]"` |
| `TV06` | `R07` | `awkward` from `TV05`, initial `t2 = 0.00 USD` | Summing `awkward` yields `t2 = 100.00 USD`; `t2.sameValue(bill) == true`; `GbFormat.formatBool(t2.sameValue(bill)) == "true"`; output line: `"  still exact:     true"` |
| `TV07` | `R08`, `R09` | `y = GbMoney.fromText(JPY, "100")`, `parts = 3` | Blank separator line `""`; `y.currency().minorExponent() == 0`, `y.scaledUnits() == 1_000_000L`; `MoneyAllocator.allocate(y, 3)` returns `["34", "33", "33"]` (whole yen, sum == `100 JPY`); output line: `"JPY 100 three ways: [34,33,33]"` |
| `TV08` | `R10` | (a) `100.00 USD` with weights `[0, 1, 1, 1]`; (b) `-100.00 USD` into `3` parts; (c) `100.0005 USD` into `3` parts | (a) `["0.00", "33.34", "33.33", "33.33"]` (zero-weight index 0 skipped for remainder); (b) `["-33.34", "-33.33", "-33.33"]` (sum == `-100.00 USD`); (c) full texts `["33.340500", "33.330000", "33.330000"]` (guard fraction `0.0005` rides on index 0, sum == `100.000500 USD`) |
| `TV09` | `R11` | Invalid `MoneyAllocator.allocate` calls: `parts = 0`, `parts = -2`, `weights = []`, `weights = [1, -1]`, `weights = [0, 0]`, `weights = [Long.MAX_VALUE, 1]` | Every call throws `GbMoneyException` with non-empty diagnostic message |
| `TV10` | `R01`–`R09` | Full `SplittingABillProgram.execute()` vs golden file `examples/money_cookbook/04_splitting_a_bill.out` | Byte-exact string equality (218 bytes, 8 lines, LF endings, trailing `\n`) |

---

## 8. Open Questions, Dead Code & Risks

- **Dead Code**: None (`0` unreachable or commented-out executable lines).
- **Unresolved Dynamic Calls / Missing Templates**: None.
- **Documented Runtime Notes & Risks**:
  1. **Remainder-distribution comment vs code in C runtime (`src/eval.c:40042-40049`)**: The C comment mentions "largest weight first among equals", whereas the actual C loop iterates `i = 0 .. parts - 1` skipping `weights[i] == 0`. Both the native golden file (`[7.70,7.70,7.69,7.69,7.69,7.69,53.84]`) and `MoneyAllocator.java:65-71` implement the exact left-to-right loop. Downstream migrations MUST preserve this loop order rather than sorting by weight.
  2. **Minor error-message wording differences in `MoneyAllocator.java`**: For `parts <= 0` and empty `weights`, `MoneyAllocator.java:19,32` throws `"money.allocate part count must be positive"` / `"money.allocate weights must not be empty"`, whereas `src/eval.c:39965,39977` emits `"money.allocate expects a whole part count of 1 or more"` / `"money.allocate needs at least one weight"`. This does not affect `04_splitting_a_bill.bas` (which never passes invalid allocation specs), and `MoneyAllocator.java` is shared Wave 0 runtime left untouched by this program's PR.
