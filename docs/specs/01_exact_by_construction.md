# Program Specification: `01_exact_by_construction`

## 1. Identity & Role

| Field | Value |
|---|---|
| **Program ID** | `01_exact_by_construction` |
| **Source Path** | `examples/money_cookbook/01_exact_by_construction.bas` (60 lines, UTF-8 plain text) |
| **Native Golden Output** | `examples/money_cookbook/01_exact_by_construction.out` (12 lines, 383 bytes, LF line endings) |
| **Migration Wave** | Wave 0 (POC Slice — Program 1 of 5, zero-dependency leaf) |
| **Domain** | Money / Exact Decimal Construction, Guard Digits, Binary64 Drift Contrast, and Error Trapping |
| **Target Java Class** | `com.citi.cosmos.gbasic.money.ExactByConstructionProgram` |
| **Callers** | Standalone CLI entry point (`program main(args)`); invoked by `tests/run_money_cookbook.sh` (golden-file harness) |
| **Callees (`load` / `CALL` / `RUN`)** | None (`0` `load` directives, `0` external `CALL`/`RUN` targets, `0` dynamic calls). Uses only built-in gBASIC runtime features: `{USD}=` money modifier, `string()`, `print`, `on error goto next`, `on error stop`, `error`, `error.message`, `error.clear()`. |

---

## 2. Entry Contract

| Item | Details |
|---|---|
| **Entry Point** | `program main(args)` (`examples/money_cookbook/01_exact_by_construction.bas:7`) |
| **Parameters** | `args` — CLI argument array (read-only / **unused**; never referenced in lines 7–60). |
| **Mutated Parameters** | None. |
| **`STBL()` / Global State** | Reads built-in ISO 4217 currency table for `USD` (`minorExponent = 2`, `storageScale = 6`, read-only). Mutates thread-local error register (`error`, `error.message`) during lines 51–57 and clears it via `error.clear()` at line 55 before restoring fail-fast mode at line 57. No persistent cross-run state. |
| **Standard Input** | None. |
| **Standard Output** | 12 LF-terminated lines (383 bytes exact), matching `examples/money_cookbook/01_exact_by_construction.out`. |
| **Exit Code** | `0` (normal completion at `end program`, `examples/money_cookbook/01_exact_by_construction.bas:60`). |

---

## 3. Files, Keys & Record Layouts

- **Data Files / Channels Opened:** None (`0` `OPEN`, `READ`, `FIND`, `EXTRACT`, `WRITE`, or `REMOVE` operations).
- **`IOLIST` / String Templates:** None.
- **Logical Output Stream:** Standard output (`print` statements emit one LF-terminated line per statement). Exact line layout (12 lines):
  1. `from text    : <string(price)>` (line 10; 4 spaces between `text` and `:`)
  2. `from a literal: <string(same)>` (line 15; 0 spaces between `literal` and `:`)
  3. `identical     : <string(price = same)>` (line 16; 5 spaces between `identical` and `:`)
  4. `` (empty line, line 26)
  5. `0.01 added 1000 times = <string(total)>` (line 27)
  6. `the same in numbers   = <string(approx)>   <- not 10` (line 35; 3 spaces before `=`, 3 spaces before `<-`)
  7. `` (empty line, line 41)
  8. `posted 3.459/gal     = <string(fuel)>   <- display rounds` (line 43; 5 spaces before `=`, 3 spaces before `<-`)
  9. `  ten gallons        = <string(fuel * 10)>  <- the value did not` (line 44; 2 leading spaces, 8 spaces before `=`, 2 spaces before `<-`)
  10. `` (empty line, line 50)
  11. `authored 1.23456789 : <error.message>` (line 54)
  12. `computed 19.95*1.08 : <string(computed)>` (line 59)

---

## 4. Precision, Date & Quirk Notes

1. **USD Currency Scale & Guard Digits (`CurrencySpec` / `src/eval.c`):**
   - `USD` has `minorExponent = 2` (cents) and `GUARD_DIGITS = 4`, giving `storageScale = 2 + 4 = 6` decimal places (`10^-6` USD per scaled unit).
   - Stored values are exact signed 64-bit integers of scaled units (`Long.MIN_VALUE + 1 .. Long.MAX_VALUE`), modeled in Java by `GbMoney` (`BigDecimal` at exact scale `6` with 64-bit range check).
2. **Authored Text vs. Numeric Literal vs. Computed Expression Construction:**
   - **Authored text** (`price {USD}= "19.95"`, line 9; `bad {USD}= "1.23456789"`, line 52): parsed digit-by-digit (`MONEY_EXCESS_REJECT`, `GbMoney.fromText`). Any fractional precision exceeding `storageScale` (6 for USD) is **rejected** with a money domain error: `"USD: money text has more decimal places than the currency can store (USD stores 6)"`.
   - **Numeric literal** (`same {USD}= 19.95`, line 14): rendered to its shortest exact decimal and parsed at `storageScale` (`GbMoney.fromLiteral`), producing an identical value to text construction (`price = same` → `true`).
   - **Computed expression** (`computed {USD}= 19.95 * 1.08`, line 58): uses `MONEY_EXCESS_ROUND` (`GbMoney.fromComputed`), rounding excess fractional digits `HALF_EVEN` to `storageScale` (`21.546` → `21.546000`).
3. **Display Rounding vs. Stored Guard Digits (`string(money)`):**
   - `string(m)` (`GbMoney.format()`) formats to `minorExponent` (2) decimal places using `RoundingMode.HALF_EVEN` (banker's rounding).
   - `fuel {USD}= "3.459"` (line 42) stores exact `3.459000` (`3459000` scaled units). `string(fuel)` displays `"3.46"` (line 43), while `fuel * 10` multiplies the unrounded stored value `3.459000 * 10 = 34.590000`, so `string(fuel * 10)` displays `"34.59"` (line 44), proving guard digits are retained in arithmetic.
   - `computed` stores `21.546000` (`19.95 * 1.08 = 21.546`); `string(computed)` rounds `HALF_EVEN` to 2 digits → `"21.55"` (line 59).
4. **Intentional IEEE-754 Binary64 Drift (`approx`, lines 29–35):**
   - Unlike monetary values, `approx` is intentionally a plain gBASIC `double` (IEEE-754 binary64) to contrast floating-point drift against exact `GbMoney` accumulation.
   - `approx = 0.0` followed by 1000 iterations of `approx = approx + 0.01` yields `9.999999999999831` (`0x1.3fffffffffed8p3`).
   - In Java 17, the exact same `double` loop (`double approx = 0.0; for (int i = 0; i < 1000; i++) approx = approx + 0.01;`) formatted with `GbFormat.formatDouble(approx)` produces `"9.999999999999831"`, matching gBASIC's `string(approx)` byte-for-byte.
5. **Boolean Formatting (`string(price = same)`, line 16):**
   - `string(boolean)` formats as lowercase `"true"` / `"false"` (`GbFormat.formatBool`).
6. **Error Trapping (`on error goto next` / `if error` / `error.clear()` / `on error stop`, lines 51–57):**
   - `on error goto next` suppresses immediate termination on runtime errors and populates the `error` state (`error` truthy, `error.message` holds the error string).
   - `error.clear()` resets the error register so subsequent code sees no pending error.
   - `on error stop` restores default fail-fast behavior before line 58.
   - In Java, this maps to an explicit `try { ... } catch (GbMoneyException e) { ... }` around line 52 (`GbMoney.fromText(usd, "1.23456789")`).
7. **Dates / 1-Based Slicing / `ON ... GOTO`:** Not used in this program.

---

## 5. Exhaustive Business Rules & Branches

Every line of `examples/money_cookbook/01_exact_by_construction.bas` (lines 1–60) is mapped below:

| Rule ID | Lines (`01_exact_by_construction.bas`) | Trigger / Condition | Calculation / State Mutation | Observable Output / Result |
|---|---|---|---|---|
| *(comment)* | `1-5, 8, 12-13, 18, 37-40, 46-49` | Non-executable comments | None | None |
| *(plumbing)* | `7, 60` | Program entry (`program main(args)`) and normal exit (`end program`) | Initializes execution scope; `args` unused | Exit code `0` |
| **R01** | `9-10` | Unconditional on entry | `price {USD}= "19.95"` parses decimal text digit-by-digit (`MONEY_EXCESS_REJECT`) to `USD` scale 6 (`19.950000`, `19950000` units). Formats via `string(price)` (`HALF_EVEN` to 2 digits → `"19.95"`). | Prints `from text    : 19.95` |
| **R02** | `14-15` | Unconditional after R01 | `same {USD}= 19.95` converts numeric literal `19.95` to shortest decimal and stores at `USD` scale 6 (`19.950000`, `19950000` units). Formats via `string(same)` → `"19.95"`. | Prints `from a literal: 19.95` |
| **R03** | `16` | Unconditional after R02 | Evaluates exact money equality `price = same` (same currency `USD` and equal scaled units `19950000 == 19950000` → `true`). Formats via `string(...)` → `"true"`. | Prints `identical     : true` |
| **R04** | `19-25` | Loop `while i < 1000` (1000 iterations: `i = 0..999`; loop exits when `i == 1000`) | `total {USD}= "0.00"` (`0.000000`), `cent {USD}= "0.01"` (`0.010000`), `i = 0`. Each iteration: `total = total + cent` (exact integer unit addition `+10000` units), `i += 1`. Final `total = 10.000000` (`10000000` units), `i = 1000`. | No direct stdout inside loop; mutates `total` to exact `10.000000 USD` |
| **R05** | `26-27` | Unconditional after R04 loop exit | Formats exact accumulated `total` (`10.000000`) via `string(total)` → `"10.00"`. | Prints empty line, then `0.01 added 1000 times = 10.00` |
| **R06** | `29-35` | Loop `while i < 1000` (1000 iterations: `i = 0..999`; loop exits when `i == 1000`) | Intentional binary64 `double` drift: `approx = 0.0`, `i = 0`. Each iteration: `approx = approx + 0.01` (IEEE-754 binary64 addition), `i += 1`. Final `approx = 9.999999999999831` (`!= 10.0`). Formats via `string(approx)` → `"9.999999999999831"`. | Prints `the same in numbers   = 9.999999999999831   <- not 10` |
| **R07** | `41-43` | Unconditional after R06 | `fuel {USD}= "3.459"` parses decimal text to `USD` scale 6 (`3.459000`, `3459000` units — retaining sub-cent digit `9` in guard digits). Display `string(fuel)` rounds `HALF_EVEN` to 2 minor-unit digits → `"3.46"`. | Prints empty line, then `posted 3.459/gal     = 3.46   <- display rounds` |
| **R08** | `44` | Unconditional after R07 | Multiplies stored `fuel` (`3.459000`) by scalar `10` → exact `34.590000` (`34590000` units; NOT `3.46 * 10 = 34.60`). Formats via `string(fuel * 10)` → `"34.59"`. | Prints `  ten gallons        = 34.59  <- the value did not` |
| **R09** | `50-52` | Error-trapping enabled (`on error goto next`); `bad {USD}= "1.23456789"` has 8 fractional digits (`8 > 6 = USD.storageScale`) | `MONEY_EXCESS_REJECT` rejects `"1.23456789"` for `USD`; raises money domain error (`code 1003`, source `"money"`), sets `error = true`, `error.message = "USD: money text has more decimal places than the currency can store (USD stores 6)"`; `bad` remains unassigned. Execution continues to line 53. | Prints empty line (line 50); populates `error` and `error.message` |
| **R10** | `53-56` | Branch `if error then` — **True branch** (always taken for `"1.23456789"`); **False branch** (taken only if authored text has `<= 6` fractional digits) | True branch: prints `"authored 1.23456789 : " + error.message`, then calls `error.clear()` resetting error state to clear. False branch: no-op. | True branch prints `authored 1.23456789 : USD: money text has more decimal places than the currency can store (USD stores 6)` and clears error state |
| **R11** | `57` | Unconditional after R10 | `on error stop` restores default fail-fast error handling (subsequent runtime errors abort instead of continuing). | No stdout; restores error mode |
| **R12** | `58-59` | Unconditional after R11 | `computed {USD}= 19.95 * 1.08` computes `21.546`, converts to `USD` via `MONEY_EXCESS_ROUND` (`HALF_EVEN` to 6 decimal places → `21.546000`). Formats via `string(computed)` (`HALF_EVEN` to 2 minor-unit digits → `"21.55"`). | Prints `computed 19.95*1.08 : 21.55` |

---

## 6. External Calls & Error Propagation

### Built-in Runtime Calls
| Call / Construct | Lines | Behavior |
|---|---|---|
| `{USD}= <text>` (`GbMoney.fromText`) | `9, 19, 20, 42, 52` | Exact decimal-text parse; throws `GbMoneyException` if fractional digits exceed `USD.storageScale()` (`6`). |
| `{USD}= <literal>` (`GbMoney.fromLiteral`) | `14` | Exact literal parse to `USD` scale `6`. |
| `{USD}= <computed>` (`GbMoney.fromComputed`) | `58` | Rounds computed expression `HALF_EVEN` to `USD` scale `6`. |
| `GbMoney.sameValue` (`=`) | `16` | Exact currency + amount equality; returns `boolean`. |
| `GbMoney.add` (`+`) | `23` | Exact same-currency addition. |
| `GbMoney.multiply` (`*`) | `44` | Exact scalar multiplication rounded `HALF_EVEN` to `storageScale` (`6`). |
| `string(...)` (`GbMoney.format`, `GbFormat.formatBool`, `GbFormat.formatDouble`) | `10, 15, 16, 27, 35, 43, 44, 59` | Formats money (`HALF_EVEN` to minor units), boolean (`"true"`/`"false"`), or binary64 double (`"9.999999999999831"`). |
| `print` | `10, 15, 16, 26, 27, 35, 41, 43, 44, 50, 54, 59` | Appends line + `\n` to stdout. |

### Error Trap Map
| Trap Construct | Lines | Scope & Propagation |
|---|---|---|
| `on error goto next` | `51` | Enters error-trapping mode for line 52 (`bad {USD}= "1.23456789"`). |
| `if error then ... error.clear()` | `53-56` | Captures `GbMoneyException` message (`"USD: money text has more decimal places than the currency can store (USD stores 6)"`), prints it, and clears error state. |
| `on error stop` | `57` | Restores fail-fast mode before line 58 (`computed {USD}= 19.95 * 1.08`). Any error at line 58+ would propagate uncaught. |

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs & Initial State | Expected Outputs & State Mutations |
|---|---|---|---|
| **TV01** | R01 | `USD` (`minorExponent=2`, `storageScale=6`); text `"19.95"` | `GbMoney.fromText(usd, "19.95")`: `scaledUnits == 19_950_000L`, `toFullText() == "19.950000"`, `format() == "19.95"`. |
| **TV02** | R02 | `USD`; literal `BigDecimal("19.95")` | `GbMoney.fromLiteral(usd, new BigDecimal("19.95"))`: `scaledUnits == 19_950_000L`, `format() == "19.95"`. |
| **TV03** | R03 | `price = fromText(USD, "19.95")`, `same = fromLiteral(USD, 19.95)` | `price.sameValue(same) == true`, `GbFormat.formatBool(true) == "true"`. |
| **TV04** | R04, R05 | `total = fromText(USD, "0.00")`, `cent = fromText(USD, "0.01")`, 1000 additions | `total.scaledUnits() == 10_000_000L`, `total.toFullText() == "10.000000"`, `total.format() == "10.00"`. |
| **TV05** | R06 | `double approx = 0.0`; add `0.01` 1000 times in IEEE-754 binary64 | `approx != 10.0`, `GbFormat.formatDouble(approx) == "9.999999999999831"`. |
| **TV06** | R07 | `USD`; text `"3.459"` | `fuel.scaledUnits() == 3_459_000L`, `fuel.toFullText() == "3.459000"`, `fuel.format() == "3.46"` (display rounds `HALF_EVEN` to 2 digits). |
| **TV07** | R08 | `fuel = fromText(USD, "3.459")`; multiply by scalar `10` | `fuel.multiply(10)`: `scaledUnits == 34_590_000L`, `toFullText() == "34.590000"`, `format() == "34.59"` (NOT `"34.60"`). |
| **TV08** | R09, R10 (true branch), R11 | `USD`; authored text `"1.23456789"` (8 fractional digits > 6) | Throws `GbMoneyException` with exact message `"USD: money text has more decimal places than the currency can store (USD stores 6)"`; trapped and formatted as `"authored 1.23456789 : USD: money text has more decimal places than the currency can store (USD stores 6)"`; error cleared and fail-fast restored. |
| **TV09** | R09, R10 (boundary / false branch) | `USD`; authored text `"1.234567"` (exactly 6 fractional digits == `USD.storageScale`) | Accepted without error: `scaledUnits == 1_234_567L`, `toFullText() == "1.234567"`, `format() == "1.23"`. Seven fractional digits (`"1.2345678"`) rejected with same `GbMoneyException` message. |
| **TV10** | R12 | `USD`; computed expression `19.95 * 1.08` (`21.546`) | `GbMoney.fromComputed(usd, new BigDecimal("19.95").multiply(new BigDecimal("1.08")))`: `scaledUnits == 21_546_000L`, `toFullText() == "21.546000"`, `format() == "21.55"`. Also verify excess computed precision (e.g. `1.23456789`) rounds `HALF_EVEN` to `"1.234568"` (`format() == "1.23"`) without throwing. |
| **TV11** | R01–R12 (end-to-end golden) | Full `ExactByConstructionProgram.execute()` with fresh `MoneyRegistry` | Output equals `examples/money_cookbook/01_exact_by_construction.out` byte-for-byte (383 bytes, 12 LF-terminated lines). |

---

## 8. Open Questions, Dead Code & Risks

- **Dead Code:** None. All executable lines (`7–60`) are reachable and executed during a normal run. The false branch of `if error then` at line 53 is not taken with the hardcoded literal `"1.23456789"` at line 52, which is intentional to demonstrate the `MONEY_EXCESS_REJECT` guard.
- **Unused Parameter:** `args` at line 7 is accepted by `program main(args)` and ignored.
- **Unresolved Dynamic Calls / Missing Templates:** None (`0`).
- **Risks & Parity Checks:**
  - **Binary64 formatting parity:** Java's `Double.toString(approx)` for `0.0 + 0.01` x 1000 yields `"9.999999999999831"`, which matches gBASIC's `string(approx)` (`01_exact_by_construction.out:6`). Verified against the golden file in TV11.
  - **Whitespace sensitivity:** Column alignment spaces in lines 10, 15, 16, 35, 43, 44, 54, 59 are asymmetric (e.g. `"from text    : "` vs `"from a literal: "`, 3 spaces before `<-` on line 43 vs 2 spaces on line 44). Must be preserved verbatim to pass byte-exact golden regression.
