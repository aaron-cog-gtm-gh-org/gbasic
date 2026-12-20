# Behavioral Specification: `examples/round_test.bas`

## 1. Identity & Role

- **Program:** `examples/round_test.bas`
- **Target Java Class:** `org.gbasic.migration.examples.RoundTest`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** Root example — Self-checking test of 1-arg and 2-arg `round()` (half away from zero)
- **Callers:** Top-level script (`examples/round_test.bas`), `tests/run_examples.sh`
- **Callees:** Internal function `check(label, got, want)`, builtin `round()`, builtin `string()`, `print` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/round_test.out`

## 2. Entry Contract

- **Entry point:** Top-level executable script (`examples/round_test.bas:21-42`) defining helper `function check(label, got, want)` (`lines 12-18`), mapped to `public static void main(String[] args)`.
- **Arguments:** None read.
- **Globals / Environment:** None.
- **Exit behavior:** Normal termination (exit code 0); prints 12 `"ok   <label>"` lines to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files, channels, or records.

## 4. Precision, Date & Quirk Notes

- **`round(value)` and `round(value, places)` (`src/eval.c:44848-44950`):**
  - Default `places` is `0` when omitted.
  - Negative `places` is clamped to `0` (`if (want < 0) want = 0;`).
  - **Exact integer (`Kind.INTEGER`):** returns the integer unchanged regardless of `places`.
  - **Exact decimal (`Kind.DECIMAL`):**
    - If `places >= scale`, returns the decimal unchanged.
    - Otherwise divides mantissa `m` by `d = 10^(scale - places)` with remainder `r = m % d`; if `|r| >= d - |r|` (half away from zero), increments `|q|` by 1 (`q += m < 0 ? -1 : 1`).
    - If `places == 0`, returns `Kind.INTEGER(q)`; otherwise returns `Kind.DECIMAL(q, places)`.
  - **Inexact double (`Kind.INEXACT`):**
    - Scales by `10^n` (for `n > 0`), computes `rounded = scaled >= 0 ? (long)(scaled + 0.5) : (long)(scaled - 0.5)`.
    - If `n <= 0 && Math.abs(scaled) <= 0x1.0p53`, returns `Kind.INTEGER(rounded)`; otherwise returns `Kind.INEXACT((double) rounded / scale)`.
- **`check(label, got, want)`:** Compares `GbPrint.format(got)` against `GbPrint.format(want)` for exact string equality; prints `"ok   " + label` on match, else `"MISMATCH " + label + ": got " + string(got) + ", want " + string(want)`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `RND-R01` | `round_test.bas:12-15` | `string(got).equals(string(want))` (true branch of `check`) | Formats match line. | `ok   <label>` |
| `RND-R02` | `round_test.bas:15-17` | `!string(got).equals(string(want))` (false branch of `check`) | Formats mismatch diagnostic. | `MISMATCH <label>: got <got>, want <want>` |
| `RND-R03` | `round_test.bas:21` | `round(3.7)` | Exact decimal `3.7` to 0 places → integer `4`; compared to `4`. | `ok   round up` |
| `RND-R04` | `round_test.bas:22` | `round(3.2)` | Exact decimal `3.2` to 0 places → integer `3`; compared to `3`. | `ok   round down` |
| `RND-R05` | `round_test.bas:23` | `round(-3.7)` | Exact decimal `-3.7` to 0 places → integer `-4`; compared to `-4`. | `ok   negative rounds away from zero` |
| `RND-R06` | `round_test.bas:24` | `round(2.5)` | Exact decimal `2.5` half away from zero → integer `3`; compared to `3`. | `ok   a half rounds away from zero` |
| `RND-R07` | `round_test.bas:25` | `round(-2.5)` | Exact decimal `-2.5` half away from zero → integer `-3`; compared to `-3`. | `ok   and so does a negative half` |
| `RND-R08` | `round_test.bas:26` | `round(5)` | Exact integer `5` → integer `5`; compared to `5`. | `ok   a whole number is itself` |
| `RND-R09` | `round_test.bas:31` | `round(3.14159)` | Control: default 0 places → integer `3`; compared to `3`. | `ok   the default is zero places` |
| `RND-R10` | `round_test.bas:35` | `round(3.14159, 2)` | Exact decimal `3.14159` to 2 places → decimal `3.14`; compared to `3.14`. | `ok   two arguments still round to places` |
| `RND-R11` | `round_test.bas:36` | `round(3.14159, 4)` | Exact decimal `3.14159` to 4 places → decimal `3.1416`; compared to `3.1416`. | `ok   and to more places` |
| `RND-R12` | `round_test.bas:37` | `round(3.7, 0)` | Explicit 0 places → integer `4`; compared to `4`. | `ok   zero places asked for explicitly` |
| `RND-R13` | `round_test.bas:41` | `round(3.7)` vs `round(3.7, 0)` | Both produce integer `4`. | `ok   the forms agree` |
| `RND-R14` | `round_test.bas:42` | `round(-8.5)` vs `round(-8.5, 0)` | Both produce integer `-9`. | `ok   the forms agree on a negative` |

- Lines `1-10`, `20`, `28-30`, `33-34`, `39-40`: Comments only.

## 6. External Calls & Error Propagation

- No external calls or error traps.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `RND-V01` | `RND-R01`, `R03`..`R14` | `args = []` (`main`) | Byte-exact match with `examples/round_test.out` (all 12 `ok` lines) |
| `RND-V02` | `RND-R02` | `check("bad", GbNumber.integer(4), GbNumber.integer(5))` | Prints `MISMATCH bad: got 4, want 5` |
| `RND-V03` | `GbNumber.round` edges | `round(2.675, 2)` (exact decimal), `round(9007199254740993, 2)` (large exact int), `round(3.7, -1)` (negative places), `round(inexact(2.5))` | `2.68`, `9007199254740993`, `4`, `3` |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
