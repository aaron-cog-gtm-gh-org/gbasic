# Deep Specification: `03_arithmetic_keeps_the_cents`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program ID** | `03_arithmetic_keeps_the_cents` |
| **Source Path** | `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` (52 lines, UTF-8) |
| **Golden Output Path** | `examples/money_cookbook/03_arithmetic_keeps_the_cents.out` (13 lines, 342 bytes, LF-terminated) |
| **Migration Wave** | Wave 0 (POC Slice — Program 3 of 5) |
| **Domain** | Money Cookbook — Fixed-scale decimal arithmetic, guard digits, display vs. serialization formatting, and 64-bit scaled-unit overflow trapping |
| **Target Java Class** | `com.citi.cosmos.gbasic.money.ArithmeticKeepsTheCentsProgram` |
| **External `load` Dependencies** | None (0 `load` directives; self-contained leaf program) |
| **Callers** | CLI / cookbook harness (`./gbasic examples/money_cookbook/03_arithmetic_keeps_the_cents.bas`) |
| **Callees (Internal)** | `one_dollar()` (`examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:49-52`), invoked at lines `12` and `30` |
| **Callees (Runtime / Builtins)** | Currency-annotated text constructor `{USD}=`, binary `/`, `*`, `+` on `MoneyValue`, `string()`, `money.text()`, `print`, `error.message`, `error.clear()` |

---

## 2. Entry Contract

### Program Entry (`main`)
- **Declaration:** `program main(args)` (`examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:7-47`).
- **Parameters:**

| Position | Name | Type | Mutability | Usage & Line Cites |
|---:|---|---|---|---|
| 1 | `args` | Array of strings (CLI arguments) | Read-only (unused) | Declared at `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:7`; never read or mutated anywhere in `main`. |

### Internal Function (`one_dollar`)
- **Declaration:** `function one_dollar()` (`examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:49-52`).
- **Parameters:** None.
- **Return Value:** `MoneyValue` (`USD`, `minorExponent = 2`, `storageScale = 6`, scaled units `= 1_000_000`, representing `1.000000`).
- **Side Effects:** None (pure value constructor; local variable `d` at line `50` does not escape except as the returned value).

### Globals & State
- **`STBL()` / Environment Globals:** None read or written.
- **Currency Registry State:** Reads built-in ISO 4217 currency `USD` (`minorExponent = 2`, `storageScale = 6`). Performs no `money.register(...)` mutations.
- **Exit Code:** `0` on normal completion (`examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:47`). The sole intentional runtime error at line `40` is trapped via `on error goto next` (line `38`), inspected at line `41`, and cleared via `error.clear()` at line `44` before `on error stop` at line `46`.

---

## 3. Files, Keys & Record Layouts

- **Opened Channels / Files:** None. No `OPEN`, `READ`, `WRITE`, `REMOVE`, `MKEYED`, `DIRECT`, or `SERIAL` operations.
- **`IOLIST` / String Templates:** None.
- **Output Channel:** Standard output (`stdout`) only, via 13 `print` statements emitting 13 LF-terminated lines (342 bytes total) matching `examples/money_cookbook/03_arithmetic_keeps_the_cents.out`.

---

## 4. Precision, Date & Quirk Notes

1. **Guard Digits (`MONEY_GUARD_DIGITS = 4`, `src/eval.c:391`):**
   - Every `MoneyValue` stores a signed 64-bit integer `units` at scale `storageScale = minorExponent + 4` (`src/eval.c:395-399`, `src/eval.c:7329`).
   - For `USD` (`minorExponent = 2`), `storageScale = 6` (`1 unit = 10^-6 USD`, so `$1.00 = 1_000_000` units and `$0.01 = 10_000` units).
2. **Exact Text Parsing (`{USD}= "..."`):**
   - Authored decimal text is parsed digit-by-digit into exact scaled units at `storageScale = 6` without passing through binary64 (`GbMoney.fromText`).
   - Excess fractional digits beyond `storageScale` would be rejected (`MONEY_EXCESS_REJECT`), though all literals in this program have 2 fractional digits (`<= 6`).
3. **Arithmetic Rounding (`/` and `*`):**
   - Division and multiplication use wide intermediate precision and round to `storageScale` using **HALF_EVEN** (banker's rounding, `money_muldiv` at `src/eval.c:7675-7705`; `GbMoney.divide` / `GbMoney.multiply`).
   - Multiplying by a whole-number integer (`3`, `7`) produces an exact integer multiple of the stored scaled units with zero rounding loss, provided the result fits in `[Long.MIN_VALUE + 1, Long.MAX_VALUE]`.
   - Crucially, `50000000000.01 * 3` has scaled units `50_000_000_000_010_000 * 3 = 150_000_000_000_030_000`. Although `5e16 > 2^53 (9.007e15)` would lose low-order digits in IEEE-754 `double`, 64-bit scaled integer / `BigDecimal` arithmetic keeps the exact `.03` cents.
4. **Display Formatting (`string(m)`) vs. Full-Precision Serialization (`money.text(m)`):**
   - `string(m)` (`GbMoney.format()`) rounds `m` from `storageScale` (`6`) to `minorExponent` (`2`) using `RoundingMode.HALF_EVEN` and emits plain decimal text with fixed `minorExponent` fractional digits (e.g., `99.999999 -> "100.00"`, `0.003333 -> "0.00"`, `0.009999 -> "0.01"`, `0.333333 -> "0.33"`).
   - `money.text(m)` (`GbMoney.toFullText()`) emits all `storageScale` (`6`) fractional digits verbatim with no rounding (e.g., `0.333333 -> "0.333333"`).
5. **Signed 64-Bit Overflow Ceiling (`Long.MAX_VALUE`):**
   - Maximum representable `USD` scaled units = `9_223_372_036_854_775_807` (`9223372036854.775807` USD); minimum = `-9_223_372_036_854_775_807` (`Long.MIN_VALUE + 1`, reserving `Long.MIN_VALUE` as out of range).
   - `"9223372036854.77"` = `9_223_372_036_854_770_000` scaled units (valid, `5_807` units below `Long.MAX_VALUE`).
   - Adding `"0.01"` (`10_000` units) yields `9_223_372_036_854_780_000 > Long.MAX_VALUE`, raising error code `1003` (`source = "money"`, `error.message = "money value is out of range"`) instead of wrapping.
6. **Dates / 1-Based Slicing / `ON ... GOTO`:**
   - Not used in this program.
7. **Whitespace & Column Alignment:**
   - Several `print` strings contain exact multi-space padding (e.g., 3 spaces before `<- 99.99`, 3 spaces before `= ` on line 12, 2 leading spaces on lines 19/33/34, 8 spaces before `<- on screen` on line 32, 2 spaces before `<- in a file` on line 33). These must be preserved byte-for-byte.

---

## 5. Exhaustive Business Rules & Branches

Every line of `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` (lines `1–52`) is accounted for below.

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `03-PLUMB-01` | `1–6`, `9–10`, `13–14`, `20–21`, `25–29`, `35–37`, `48` | Non-executable comments and blank lines | None | None |
| `03-PLUMB-02` | `7`, `47` | Program entry/exit `program main(args)` ... `end program` | Initializes fresh execution scope; `args` unused; returns exit code `0` | None directly |
| `03-R01` | `8` | Unconditional startup initialization | `h = GbMoney.fromText(USD, "100.00")` → scaled units `100_000_000` (`100.000000`) | Internal state `h` set |
| `03-R02` | `11` | Unconditional after `03-R01` | `h / 3` = `100_000_000 / 3` → `33_333_333` (`33.333333`, HALF_EVEN); `(h / 3) * 3` = `99_999_999` (`99.999999`); `string(...)` rounds HALF_EVEN to 2 dp → `"100.00"` | Stdout line 1: `(100.00 / 3) * 3 = 100.00   <- 99.99 without guard digits` |
| `03-R03` | `49–52` | Helper call `one_dollar()` (called from lines `12` and `30`) | `d = GbMoney.fromText(USD, "1.00")` → scaled units `1_000_000` (`1.000000`); returns `d` | Return value `USD 1.000000` |
| `03-R04` | `12` | Unconditional after `03-R02`; calls `one_dollar()` (`03-R03`) | `one_dollar() / 7` = `1_000_000 / 7` → `142_857` (`0.142857`, HALF_EVEN, rem `1`); `* 7` = `999_999` (`0.999999`); `string(...)` rounds HALF_EVEN to 2 dp → `"1.00"` | Stdout line 2: `(1.00 / 7) * 7   = 1.00` |
| `03-R05` | `15–19` | Unconditional after `03-R04` | `cent = GbMoney.fromText(USD, "0.01")` (`10_000` units); `third = cent / 3` = `10_000 / 3` → `3_333` (`0.003333`, HALF_EVEN); `string(third)` → `"0.00"`; `third * 3` = `9_999` (`0.009999`); `string(third * 3)` → `"0.01"` | Stdout line 3: `` (empty); Line 4: `0.01 / 3 displays as 0.00`; Line 5: `  but x3 gives back 0.01` |
| `03-R06` | `22–24` | Unconditional after `03-R05` | `big = GbMoney.fromText(USD, "50000000000.01")` (`50_000_000_000_010_000` units); `big * 3` = `150_000_000_000_030_000` (`150000000000.030000`, exact, no rounding); `string(big * 3)` → `"150000000000.03"` | Stdout line 6: `` (empty); Line 7: `50000000000.01 x 3 = 150000000000.03` |
| `03-R07` | `30–34` | Unconditional after `03-R06`; calls `one_dollar()` (`03-R03`) | Reassigns `third = one_dollar() / 3` = `1_000_000 / 3` → `333_333` (`0.333333`, HALF_EVEN). `string(third)` → `"0.33"`; `money.text(third)` → `"0.333333"`; `third * 3` = `999_999` (`0.999999`); `string(third * 3)` → `"1.00"` | Stdout line 8: `` (empty); Line 9: `a third of a dollar  = 0.33        <- on screen`; Line 10: `  all of it          = 0.333333  <- in a file`; Line 11: `  times three        = 1.00` |
| `03-R08` | `38–39` | Unconditional after `03-R07`; enters `on error goto next` trap | Enables deferred error mode; `ceiling = GbMoney.fromText(USD, "9223372036854.77")` → `9_223_372_036_854_770_000` units (`<= Long.MAX_VALUE`, succeeds without error) | Internal state `ceiling` set; error flag remains false |
| `03-R09` | `40` | Unconditional inside `on error goto next` block | `ceiling + cent` = `9_223_372_036_854_770_000 + 10_000 = 9_223_372_036_854_780_000 > Long.MAX_VALUE (9_223_372_036_854_775_807)` → raises `GbMoneyException("money value is out of range")` (code `1003`, source `"money"`); trapped by `on error goto next` | Error flag becomes true; `error.message = "money value is out of range"`; `over` is not assigned |
| `03-R10a` | `41–45` | `if error then` branch **taken** (`error == true`, which always holds for `ceiling + cent`) | Emits blank line and error message line, then invokes `error.clear()` to reset error flag | Stdout line 12: `` (empty); Line 13: `past the ceiling: money value is out of range`; error state cleared |
| `03-R10b` | `41`, `45` | `if error then` branch **not taken** (`error == false`, reachable only if overflow did not occur, e.g. smaller summands in unit test) | Skips lines `42–44`; emits nothing | No stdout emitted for lines 12–13 |
| `03-R11` | `46` | Unconditional after `end if` | `on error stop` restores default fail-fast error handling | Subsequent uncaught errors would halt program (none follow before `end program` at line `47`) |

---

## 6. External Calls & Error Propagation

### External Calls
- None (`0` `CALL`, `0` `RUN`, `0` `load`).

### Internal Calls
| Caller Line | Callee | Arguments | Pass Mode | Error Handling |
|---:|---|---|---|---|
| `12` | `one_dollar()` (`49–52`) | None | N/A | Default (`on error stop`); cannot fail for literal `"1.00"` |
| `30` | `one_dollar()` (`49–52`) | None | N/A | Default (`on error stop`); cannot fail for literal `"1.00"` |

### Error Trap Map (`on error goto next` / `on error stop`)
| Trap Scope | Statement(s) Guarded | Expected Error Condition | Exact `error.message` | Handler Lines | Post-Handler State |
|---|---|---|---|---|---|
| `38–46` | Line `39`: `ceiling {USD}= "9223372036854.77"` | Succeeds (`9_223_372_036_854_770_000 <= 9_223_372_036_854_775_807`) | None | `41–45` | `ceiling` initialized |
| `38–46` | Line `40`: `over = ceiling + cent` | Overflow past `Long.MAX_VALUE` (`9_223_372_036_854_780_000 > 9_223_372_036_854_775_807`) | `"money value is out of range"` | `41–45` (`print ""`, `print "past the ceiling: " + error.message`, `error.clear()`) | Error cleared; `on error stop` restored at line `46` |

In Java (`CONVENTIONS.md` §4), lines `38–46` map to an explicit `try { ... } catch (GbMoneyException e) { ... }` block around `ceiling` construction and `ceiling.add(cent)`, emitting the exact blank line and `"past the ceiling: " + e.getMessage()` when caught.

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs & Preconditions | Expected Outputs & Assertions |
|---|---|---|---|
| `TV01` | `03-R01`, `03-R02` | `h = GbMoney.fromText(USD, "100.00")` | `h.scaledUnits() == 100_000_000L`; `h.divide(3).toFullText().equals("33.333333")`; `h.divide(3).multiply(3).toFullText().equals("99.999999")`; `h.divide(3).multiply(3).format().equals("100.00")` |
| `TV02` | `03-R03`, `03-R04` | `oneDollar = program.oneDollar()` (`USD "1.00"`) | `oneDollar.toFullText().equals("1.000000")`; `oneDollar.divide(7).toFullText().equals("0.142857")`; `oneDollar.divide(7).multiply(7).toFullText().equals("0.999999")`; `oneDollar.divide(7).multiply(7).format().equals("1.00")` |
| `TV03` | `03-R05` | `cent = GbMoney.fromText(USD, "0.01")`; `third = cent.divide(3)` | `third.toFullText().equals("0.003333")`; `third.format().equals("0.00")`; `third.multiply(3).toFullText().equals("0.009999")`; `third.multiply(3).format().equals("0.01")` |
| `TV04` | `03-R06` | `big = GbMoney.fromText(USD, "50000000000.01")` | `big.scaledUnits() == 50_000_000_000_010_000L`; `big.multiply(3).scaledUnits() == 150_000_000_000_030_000L`; `big.multiply(3).format().equals("150000000000.03")`; `big.multiply(3).toFullText().equals("150000000000.030000")` |
| `TV05` | `03-R03`, `03-R07` | `third = oneDollar.divide(3)` | `third.format().equals("0.33")` (`string()`); `third.toFullText().equals("0.333333")` (`money.text()`); `third.multiply(3).format().equals("1.00")` |
| `TV06` | `03-R08`, `03-R09`, `03-R10a`, `03-R11` | `ceiling = GbMoney.fromText(USD, "9223372036854.77")`; `cent = GbMoney.fromText(USD, "0.01")` | `ceiling.scaledUnits() == 9_223_372_036_854_770_000L`; `ceiling.add(cent)` throws `GbMoneyException` with exact message `"money value is out of range"`; trapped output ends with `\npast the ceiling: money value is out of range\n` |
| `TV07` | `03-R08`, `03-R10b` | Boundary non-overflow check: `ceiling = GbMoney.fromText(USD, "9223372036854.77")` + `GbMoney.fromText(USD, "0.005807")` (exact `Long.MAX_VALUE`) and `+ GbMoney.fromText(USD, "0.005808")` (1 unit past `Long.MAX_VALUE`) | `ceiling + 0.005807` succeeds with `scaledUnits() == Long.MAX_VALUE` (`"9223372036854.775807"`); `ceiling + 0.005808` throws `GbMoneyException("money value is out of range")` |
| `TV08` | `03-R01..03-R11` (Full Golden Parity) | `new ArithmeticKeepsTheCentsProgram().execute()` | Byte-exact equality with `examples/money_cookbook/03_arithmetic_keeps_the_cents.out` (13 lines, 342 bytes, LF-terminated), and idempotent across repeated invocations (no cross-run state) |

---

## 8. Open Questions, Dead Code & Risks

- **Dead Code:** None. All executable lines (`7–8`, `11–12`, `15–19`, `22–24`, `30–34`, `38–47`, `49–52`) are reachable and executed on every run. The `if error then` false path (`03-R10b`) is not taken by the fixed literal inputs in `main`, as `ceiling + cent` deterministically overflows; it is covered in unit tests via boundary arithmetic (`TV07`).
- **Unresolved Dynamic Calls:** None (`0`).
- **Missing Templates / Includes:** None (`0`).
- **Migration Risks & Watchpoints:**
  1. **Exact whitespace in `print` literals:** Lines `11`, `12`, `19`, `32`, `33`, and `34` have deliberate multi-space column alignment. Copy strings verbatim from `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` and verify byte-exact against `examples/money_cookbook/03_arithmetic_keeps_the_cents.out`.
  2. **Line endings:** Always emit `\n` (LF), never platform-dependent `System.lineSeparator()`, so golden-file byte parity holds on all platforms.
  3. **No `double` / `float` anywhere:** Even `50000000000.01 * 3` must use `GbMoney.multiply(3L)` (backed by `BigDecimal` + exact `long` scaled-unit range check), never binary64.
  4. **Scope discipline:** Keep `MoneyRegistry` per-execution inside `ArithmeticKeepsTheCentsProgram` so repeated `execute()` calls have no shared mutable state.
