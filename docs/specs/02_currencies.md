# Program Deep Specification — `02_currencies`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program ID** | `02_currencies` |
| **Source Path** | `examples/money_cookbook/02_currencies.bas` (45 lines, UTF-8) |
| **Native Golden Output** | `examples/money_cookbook/02_currencies.out` (11 lines, 274 bytes, LF-terminated) |
| **Migration Wave** | Wave 0 (POC Slice — Program 2 of 5) |
| **Domain** | Money / ISO 4217 Currency Metadata, Cross-Currency Safety & Dynamic Currency Registration |
| **Target Java Class** | `com.citi.cosmos.gbasic.money.CurrenciesProgram` |
| **Callers** | Standalone CLI program (`./gbasic examples/money_cookbook/02_currencies.bas`); invoked by cookbook test harness |
| **Callees (`load` / `CALL` / `RUN`)** | None (`0` external `load` directives, `0` dynamic `CALL`/`RUN` targets). Invokes only built-in gBASIC runtime functions (`string`, `count`, `error.clear`, `money.register`, `money.currencies`) and currency assignment modifiers (`{USD}`, `{EUR}`, `{JPY}`, `{KWD}`, `{ITL}`). |

**Role:** Demonstrates four foundational properties of gBASIC's built-in money type (`src/eval.c`, `src/currency_table.h`):
1. Every ISO 4217 currency code acts as an assignment modifier carrying its own minor-unit exponent (`USD=2`, `EUR=2`, `JPY=0`, `KWD=3`).
2. Cross-currency arithmetic (`+`) and ordering (`<`) are rejected at runtime with descriptive error messages (`error` code `1003`, source `"money"`), trappable via `on error goto next`.
3. Cross-currency equality (`=`) does not raise; it evaluates to boolean `false`.
4. Withdrawn or custom currencies (e.g., `ITL`, exponent `0`) can be registered dynamically via `money.register(code, exponent)`, expanding `count(money.currencies())` from the 178 built-in ISO 4217 entries to 179.

---

## 2. Entry Contract

| Element | Signature / Name | Type | Mutability | Lines | Notes |
|---|---|---|---|---|---|
| **Entry Point** | `program main(args)` | `args`: array of CLI argument strings | Read-only (unused) | `examples/money_cookbook/02_currencies.bas:7` | `args` is declared in the program header but never referenced in the body. |
| **`ENTER` Params** | None | — | — | — | Standalone gBASIC `program`, not a `CALL`ed subprogram. |
| **`STBL()` Globals** | None | — | — | — | No `STBL()` reads or writes. |
| **Runtime Global State Mutated** | Currency registration table (`currency_registered` in `src/eval.c:39759-39769`) | Process-scoped currency registry | Mutated in place by `money.register("ITL", 0)` | `examples/money_cookbook/02_currencies.bas:41` | In C gBASIC, `money.register` mutates the process-wide registered currency table. Per `CONVENTIONS.md` §2, Java `CurrenciesProgram.execute()` MUST use a fresh `MoneyRegistry` per invocation so repeated runs remain deterministic (`count` is always `179`, starting from `178`). |
| **Standard Output** | `stdout` (`print` statements) | UTF-8 text lines (`\n`-terminated) | Write-only | `examples/money_cookbook/02_currencies.bas:13-16,19,23,28,36,40,43-44` | Emits exactly 11 lines (274 bytes) matching `examples/money_cookbook/02_currencies.out`. |
| **Exit Code** | Implicit normal exit at `end program` | Integer (`0`) | — | `examples/money_cookbook/02_currencies.bas:45` | No abnormal termination; both runtime errors on lines 21 and 26 are trapped and cleared. |

---

## 3. Files, Keys & Record Layouts

| Resource | Usage |
|---|---|
| **Data Files / Channels (`OPEN`)** | None. Program performs no disk I/O, no `MKEYED`/`DIRECT`/`SERIAL` file access, and no database queries. |
| **`IOLIST` / `DIM rec$:"..."` Templates** | None. |
| **In-Memory Built-in Currency Table (`src/currency_table.h:19-200`)** | Read-only table of `CURRENCY_TABLE_COUNT = 178` ISO 4217 `CurrencyDef { alpha, numeric, exponent }` entries. Relevant entries used by this program: `EUR` (`978`, exponent `2`, `src/currency_table.h:65`), `JPY` (`392`, exponent `0`, `src/currency_table.h:88`), `KWD` (`414`, exponent `3`, `src/currency_table.h:95`), `USD` (`840`, exponent `2`, `src/currency_table.h:164`). `ITL` is absent from the built-in table. |
| **`money.currencies()` Return Structure (`src/eval.c:39684-39714`)** | Returns an array of `CURRENCY_TABLE_COUNT + currency_registered_count` records, each with 4 fields: `code` (string), `numeric` (exact integer), `exponent` (exact integer), `historical` (boolean). Program only passes this array to `count(...)` (`examples/money_cookbook/02_currencies.bas:44`). |

---

## 4. Precision, Date & Quirk Notes

1. **ISO 4217 Minor-Unit Exponents & Storage Scale (`src/currency_table.h:9-10`, `src/eval.c:7426,53585-53603`):**
   - Every money value stores exact signed 64-bit scaled integer units at `storageScale = minorExponent + MONEY_GUARD_DIGITS`, where `MONEY_GUARD_DIGITS = 4`.
   - Exponents and storage scales exercised in `02_currencies.bas`:

     | Currency | Source | Minor Exponent | Guard Digits | Storage Scale | Authored Text | Exact Scaled Units (`int64`) | Display (`string(m)`) |
     |---|---|---:|---:|---:|---|---:|---|
     | `USD` | Built-in (`src/currency_table.h:164`) | `2` | `4` | `6` | `"19.95"` | `19_950_000` | `"19.95"` |
     | `EUR` | Built-in (`src/currency_table.h:65`) | `2` | `4` | `6` | `"19.95"` | `19_950_000` | `"19.95"` |
     | `JPY` | Built-in (`src/currency_table.h:88`) | `0` | `4` | `4` | `"1995"` | `19_950_000` | `"1995"` |
     | `KWD` | Built-in (`src/currency_table.h:95`) | `3` | `4` | `7` | `"19.950"` | `199_500_000` | `"19.950"` |
     | `ITL` | Registered (`02_currencies.bas:41`) | `0` | `4` | `4` | `"1000"` | `10_000_000` | `"1000"` |

2. **Authored-Text Parsing (`MONEY_EXCESS_REJECT`, `src/eval.c:7426,53585-53603`):**
   - Assigning a string literal through a currency modifier (`v {CODE}= "..."`) parses digit-by-digit with `MONEY_EXCESS_REJECT`. Any authored text with more fractional digits than `storageScale` is rejected with a money error; fewer fractional digits are zero-padded to `storageScale` without loss.
   - No `double` or `float` arithmetic is used anywhere in this program.

3. **Display Formatting (`string(m)`):**
   - Rounds from `storageScale` to `minorExponent` using `HALF_EVEN` (banker's rounding) and renders exactly `minorExponent` fractional digits:
     - `minorExponent == 0` (`JPY`, `ITL`): renders integer digits only, with no decimal point (`"1995"`, `"1000"`).
     - `minorExponent == 2` (`USD`, `EUR`): renders 2 fractional digits (`"19.95"`).
     - `minorExponent == 3` (`KWD`): renders 3 fractional digits, preserving trailing zeros (`"19.950"`).
   - `string(boolean)` formats `false` as lowercase `"false"` and `true` as `"true"`.
   - `string(integer)` formats exact integer `179` as `"179"` (no decimal point).

4. **Cross-Currency Operator Asymmetry (`src/eval.c:48775-48796,49486-49506`):**
   - Binary `+` and `-` across different currencies raise runtime error code `1003` (source `"money"`): `"cannot add money in different currencies (<LEFT> and <RIGHT>)"`.
   - Ordering operators (`<`, `<=`, `>`, `>=`) across different currencies raise runtime error code `1003` (source `"money"`): `"cannot order money in different currencies (<LEFT> and <RIGHT>)"`.
   - Equality (`=`) and inequality (`<>`) across different currencies **never raise**; `same_currency && a == b` evaluates to `false` for `=` (`true` for `<>`) even when the numeric magnitudes (`19.95`) and minor exponents (`2`) match.

5. **Dynamic Registration & Re-registration (`src/eval.c:39717-39769`):**
   - `money.register(code, exponent)` validates: `code` is a string of 2–6 uppercase ASCII letters (`A`–`Z`); `exponent` is an integer in `0..8` (note: Java `CurrencySpec` validates `0..6`, which accepts `0`).
   - Re-registering an already-registered code updates its exponent in place rather than adding a duplicate entry (`src/eval.c:39756-39767`).
   - Built-in table has exactly `178` codes (`src/currency_table.h:200`). Adding `"ITL"` (not in built-in table) brings `count(money.currencies())` to `178 + 1 = 179`.

6. **Whitespace Alignment Quirk (`examples/money_cookbook/02_currencies.bas:15-16`):**
   - Line 15 prints `"JPY " + string(j) + "     <- no decimal places"` (exact **5 spaces** between `1995` and `<-`).
   - Line 16 prints `"KWD " + string(k) + "  <- three"` (exact **2 spaces** between `19.950` and `<-`).
   - This visually aligns both `<-` arrows at column 14 in `02_currencies.out`.

7. **Date / Slicing / `PRECISION` / `ON ... GOTO`:**
   - Not used in `02_currencies.bas`.

---

## 5. Exhaustive Business Rules & Branches

Every line of `examples/money_cookbook/02_currencies.bas` (lines 1–45) is accounted for below.

| Rule ID | Lines (`02_currencies.bas`) | Trigger / Condition | Calculation / State Mutation | Observable Output / Effect |
|---|---|---|---|---|
| `02_CURRENCIES-R01` | `7-8` | Program entry (`main(args)`); unconditional | Look up built-in `USD` (`minorExponent=2`, `storageScale=6`); parse authored text `"19.95"` via `MONEY_EXCESS_REJECT` -> `u = 19.950000 USD` (`19_950_000` units). | Local `u` holds `19.95` USD. |
| `02_CURRENCIES-R02` | `9` | Unconditional | Look up built-in `EUR` (`minorExponent=2`, `storageScale=6`); parse authored text `"19.95"` via `MONEY_EXCESS_REJECT` -> `e = 19.950000 EUR` (`19_950_000` units). | Local `e` holds `19.95` EUR. |
| `02_CURRENCIES-R03` | `10` | Unconditional | Look up built-in `JPY` (`minorExponent=0`, `storageScale=4`); parse authored text `"1995"` via `MONEY_EXCESS_REJECT` -> `j = 1995.0000 JPY` (`19_950_000` units). | Local `j` holds `1995` JPY. |
| `02_CURRENCIES-R04` | `11` | Unconditional | Look up built-in `KWD` (`minorExponent=3`, `storageScale=7`); parse authored text `"19.950"` via `MONEY_EXCESS_REJECT` -> `k = 19.9500000 KWD` (`199_500_000` units). | Local `k` holds `19.950` KWD. |
| `02_CURRENCIES-R05` | `13` | Unconditional | Format `u` with `string(u)` (2 minor digits, `HALF_EVEN`) -> `"19.95"`; concatenate `"USD "`. | Prints `USD 19.95\n` (line 1). |
| `02_CURRENCIES-R06` | `14` | Unconditional | Format `e` with `string(e)` (2 minor digits, `HALF_EVEN`) -> `"19.95"`; concatenate `"EUR "`. | Prints `EUR 19.95\n` (line 2). |
| `02_CURRENCIES-R07` | `15` | Unconditional | Format `j` with `string(j)` (0 minor digits, no decimal point) -> `"1995"`; concatenate `"JPY "` prefix and `"     <- no decimal places"` suffix (5 leading spaces). | Prints `JPY 1995     <- no decimal places\n` (line 3). |
| `02_CURRENCIES-R08` | `16` | Unconditional | Format `k` with `string(k)` (3 minor digits, trailing zero preserved) -> `"19.950"`; concatenate `"KWD "` prefix and `"  <- three"` suffix (2 leading spaces). | Prints `KWD 19.950  <- three\n` (line 4). |
| `02_CURRENCIES-R09` | `19` | Unconditional | Emit empty string line. | Prints `\n` (line 5). |
| `02_CURRENCIES-R10` | `20-25` | `on error goto next` active; `x = u + e` evaluated where `u.currency ("USD") != e.currency ("EUR")` | Runtime raises error `1003` (`source="money"`, `message="cannot add money in different currencies (USD and EUR)"`). `error` flag set to true; `x` not assigned a sum. `if error` **true branch** executes: prints `"USD + EUR : " + error.message`, then `error.clear()` resets `error` to false and clears `error.message`. *(False branch of `if error` is not taken for USD/EUR.)* | Prints `USD + EUR : cannot add money in different currencies (USD and EUR)\n` (line 6); error state cleared. |
| `02_CURRENCIES-R11` | `26-30` | `on error goto next` still active; `y = u < e` evaluated where `u.currency ("USD") != e.currency ("EUR")` | Runtime raises error `1003` (`source="money"`, `message="cannot order money in different currencies (USD and EUR)"`). `error` flag set to true; `y` not assigned a boolean. `if error` **true branch** executes: prints `"USD < EUR : " + error.message`, then `error.clear()` resets `error` to false and clears `error.message`. *(False branch of `if error` is not taken for USD/EUR.)* | Prints `USD < EUR : cannot order money in different currencies (USD and EUR)\n` (line 7); error state cleared. |
| `02_CURRENCIES-R12` | `31` | Unconditional | `on error stop` restores default fail-fast error handling for all subsequent statements (lines 36–45). | No stdout; any subsequent uncaught runtime error aborts execution. |
| `02_CURRENCIES-R13` | `36` | Unconditional (`on error stop` active); `u = e` evaluated with `u = 19.95 USD`, `e = 19.95 EUR` | Money equality evaluates `same_currency && a == b` -> `false` without raising an error. `string(false)` -> `"false"`; concatenate `"USD = EUR : "`. | Prints `USD = EUR : false\n` (line 8). |
| `02_CURRENCIES-R14` | `40` | Unconditional | Emit empty string line. | Prints `\n` (line 9). |
| `02_CURRENCIES-R15` | `41` | Unconditional | `money.register("ITL", 0)` registers currency `"ITL"` with `minorExponent = 0` (`storageScale = 4`). Registry size transitions from `178` (built-in ISO 4217) to `179`. | Registry now contains `"ITL"` (exponent `0`); total known currencies = `179`. |
| `02_CURRENCIES-R16` | `42` | Unconditional (requires `ITL` registered by R15) | Look up registered `ITL` (`minorExponent=0`, `storageScale=4`); parse authored text `"1000"` via `MONEY_EXCESS_REJECT` -> `lira = 1000.0000 ITL` (`10_000_000` units). | Local `lira` holds `1000` ITL. |
| `02_CURRENCIES-R17` | `43` | Unconditional | Format `lira` with `string(lira)` (0 minor digits, no decimal point) -> `"1000"`; concatenate `"registered ITL: "`. | Prints `registered ITL: 1000\n` (line 10). |
| `02_CURRENCIES-R18` | `44-45` | Unconditional; program exit | Evaluate `money.currencies()` -> 179-element collection (`178` built-in + `1` registered `ITL`); `count(...)` -> `179`; `string(179)` -> `"179"`; concatenate `"currencies known: "`. Program exits cleanly at `end program` (line 45). | Prints `currencies known: 179\n` (line 11); exit code `0`. |

**Non-executable / Comment / Blank Lines:**
- Lines `1-5`, `18`, `33-35`, `38-39`: Comments (`' ...`).
- Lines `6`, `12`, `17`, `32`, `37`: Blank separator lines.

---

## 6. External Calls & Error Propagation

| Call / Operation | Lines | Target / Runtime Implementation | Error / Trap Behavior |
|---|---|---|---|
| `{USD}= "19.95"`, `{EUR}= "19.95"`, `{JPY}= "1995"`, `{KWD}= "19.950"` | `8-11` | `money_parse_decimal(..., MONEY_EXCESS_REJECT)` (`src/eval.c:7426,53602-53603`) | Default `on error stop`. Succeeds for all four valid authored texts; excess fractional digits beyond `storageScale` would raise code `1003` (`source="money"`). |
| `string(...)` | `13-16,36,43-44` | Built-in `string()` formatter | No error raised for valid money, boolean, or integer inputs. |
| `u + e` (USD + EUR) | `21` | Binary money addition (`src/eval.c:49486-49506`) | Guarded by `on error goto next` (line 20). Raises code `1003`, source `"money"`, message `"cannot add money in different currencies (USD and EUR)"`. Caught by `if error` (line 22) and cleared by `error.clear()` (line 24). |
| `u < e` (USD < EUR) | `26` | Binary money comparison (`src/eval.c:48779-48794`) | Guarded by `on error goto next` (line 20). Raises code `1003`, source `"money"`, message `"cannot order money in different currencies (USD and EUR)"`. Caught by `if error` (line 27) and cleared by `error.clear()` (line 29). |
| `error.clear()` | `24,29` | Built-in error-state reset | Clears `error` flag and `error.message` so subsequent `if error` checks only observe fresh errors. |
| `on error stop` | `31` | Error handler mode switch | Re-enables fail-fast error propagation; proves `u = e` on line 36 does not rely on error trapping. |
| `u = e` (USD = EUR) | `36` | Binary money equality (`src/eval.c:48783,48795`) | Does **not** raise an error; returns boolean `false`. |
| `money.register("ITL", 0)` | `41` | `money_eval_call` (`src/eval.c:39717-39769`) | Under `on error stop`. Valid 3-letter uppercase code `"ITL"` and exponent `0` succeed; invalid code/exponent would raise code `1003` (`source="money"`). |
| `{ITL}= "1000"` | `42` | `money_parse_decimal(..., MONEY_EXCESS_REJECT)` (`src/eval.c:53602-53603`) | Under `on error stop`. Succeeds because `ITL` was registered on line 41; before line 41, `{ITL}` is unknown and would raise an unknown-currency error. |
| `money.currencies()` + `count(...)` | `44` | `money_eval_call` (`src/eval.c:39679-39715`) + built-in `count()` | Under `on error stop`. Returns array of 179 currency records (`178` built-in + `1` registered `ITL`); `count()` returns exact integer `179`. |

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs & Initial State | Expected Outputs & Assertions |
|---|---|---|---|
| `TV-01` | `R01`, `R05` | Fresh `MoneyRegistry`; `u = fromText(USD, "19.95")` | `USD.minorExponent() == 2`, `USD.storageScale() == 6`, `u.scaledUnits() == 19_950_000L`, `u.format().equals("19.95")`, emitted line 1 is `"USD 19.95"`. |
| `TV-02` | `R02`, `R06` | Fresh `MoneyRegistry`; `e = fromText(EUR, "19.95")` | `EUR.minorExponent() == 2`, `EUR.storageScale() == 6`, `e.scaledUnits() == 19_950_000L`, `e.format().equals("19.95")`, emitted line 2 is `"EUR 19.95"`. |
| `TV-03` | `R03`, `R07` | Fresh `MoneyRegistry`; `j = fromText(JPY, "1995")` | `JPY.minorExponent() == 0`, `JPY.storageScale() == 4`, `j.scaledUnits() == 19_950_000L`, `j.format().equals("1995")` (no decimal point), emitted line 3 is `"JPY 1995     <- no decimal places"`. |
| `TV-04` | `R04`, `R08` | Fresh `MoneyRegistry`; `k = fromText(KWD, "19.950")` | `KWD.minorExponent() == 3`, `KWD.storageScale() == 7`, `k.scaledUnits() == 199_500_000L`, `k.format().equals("19.950")` (3 decimals, trailing zero preserved), emitted line 4 is `"KWD 19.950  <- three"`. |
| `TV-05` | `R09`, `R14` | Full `execute()` output split into lines | Line 5 (`index 4`) is `""` and line 9 (`index 8`) is `""` (exact blank separators). |
| `TV-06` | `R10` | `u = 19.95 USD`, `e = 19.95 EUR`; invoke `u.add(e)` | Throws `GbMoneyException` with exact message `"cannot add money in different currencies (USD and EUR)"`; trapped line 6 is `"USD + EUR : cannot add money in different currencies (USD and EUR)"`. |
| `TV-07` | `R11` | `u = 19.95 USD`, `e = 19.95 EUR`; invoke `u.compareTo(e)` | Throws `GbMoneyException` with exact message `"cannot order money in different currencies (USD and EUR)"`; trapped line 7 is `"USD < EUR : cannot order money in different currencies (USD and EUR)"`. |
| `TV-08` | `R12`, `R13` | `u = 19.95 USD`, `e = 19.95 EUR`; invoke `u.sameValue(e)` and `u.equals(e)` (with no error trap) | Does NOT throw; returns `false`; `GbFormat.formatBool(false)` is `"false"`; emitted line 8 is `"USD = EUR : false"`. Control: `19.95 USD` equals `19.95 USD` (`true`). |
| `TV-09` | `R15` | Fresh `MoneyRegistry` (initial size `178`, `"ITL"` absent); call `registry.register("ITL", 0)` | Before registration: `registry.currencies().size() == 178` and `registry.get("ITL")` throws `GbMoneyException`. After registration: `ITL.minorExponent() == 0`, `ITL.storageScale() == 4`, `registry.currencies().size() == 179`. Re-registering `"ITL"` keeps size at `179`. |
| `TV-10` | `R16`, `R17` | Registered `ITL` (exponent `0`); `lira = fromText(ITL, "1000")` | `lira.scaledUnits() == 10_000_000L`, `lira.format().equals("1000")`, emitted line 10 is `"registered ITL: 1000"`. |
| `TV-11` | `R18` | Fresh `MoneyRegistry` after registering `"ITL"` | `registry.currencies().size() == 179`; emitted line 11 is `"currencies known: 179"`. |
| `TV-12` | `R15`, `R18` (Isolation) | Invoke `program.execute()` twice consecutively on the same `CurrenciesProgram` instance | Both runs return identical 274-byte output with `"currencies known: 179"` (proving fresh `MoneyRegistry` per `execute()` with no cross-run state leakage). |
| `TV-13` | `R01`–`R18` (Golden) | Full `CurrenciesProgram.execute()` vs `examples/money_cookbook/02_currencies.out` | Byte-exact equality (`assertEquals(expectedGolden, program.execute())`, 11 lines, 274 bytes, trailing `\n`). |

---

## 8. Open Questions, Dead Code & Risks

1. **Dead / Unreachable Branches:**
   - `args` parameter on `examples/money_cookbook/02_currencies.bas:7` is unused (`DEAD` parameter).
   - The implicit `else` (no-error) branches of `if error` on lines `22-25` and `27-30` are unreachable for the hardcoded distinct currencies `USD` and `EUR`; variables `x` (line 21) and `y` (line 26) are never read after the failed statements.
2. **Process-Global vs Per-Execution Registry State:**
   - In C gBASIC, `money.register("ITL", 0)` mutates a static process-wide array (`currency_registered` in `src/eval.c:39768`). Each CLI invocation starts a fresh process with 178 built-in currencies.
   - In Java, `CurrenciesProgram.execute()` MUST instantiate a fresh `new MoneyRegistry()` per call (`CONVENTIONS.md` §2) so repeated calls in the same JVM never leak `"ITL"` or any other dynamically registered currency across runs.
3. **Exponent Upper-Bound Divergence (Low Risk, Out of Scope for `02_currencies`):**
   - C gBASIC's `money.register` allows exponents `0..8` (`src/eval.c:39750`), whereas shared Java `CurrencySpec` validates `0..6` (`CurrencySpec.java:19`). `02_currencies.bas` only registers exponent `0` (`ITL`) and uses built-in exponents `0, 2, 3`, so both agree identically for this program.
4. **Open Questions:** None. All behaviors are fully determined by `examples/money_cookbook/02_currencies.bas`, `examples/money_cookbook/02_currencies.out`, `src/currency_table.h`, and `src/eval.c`.
