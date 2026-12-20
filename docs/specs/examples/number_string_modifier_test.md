# Behavioral Specification: `examples/number_string_modifier_test.bas`

## 1. Identity & Role

- **Program:** `examples/number_string_modifier_test.bas`
- **Target Java Class:** `org.gbasic.migration.examples.NumberStringModifierTest`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** Root example — `{number}` and `{string}` assignment type modifiers
- **Callers:** Top-level script (`examples/number_string_modifier_test.bas`), `tests/run_examples.sh`
- **Callees:** Builtin `{number}` modifier, `{string}` modifier, `print(...)` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/number_string_modifier_test.out`

## 2. Entry Contract

- **Entry point:** Top-level executable script (`examples/number_string_modifier_test.bas:1-20`), mapped to `public static void main(String[] args)`.
- **Arguments:** None read.
- **Globals / Environment:** None.
- **Exit behavior:** Normal termination (exit code 0); prints 7 lines to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files, channels, or records.

## 4. Precision, Date & Quirk Notes

- **`{number}` modifier (`src/eval.c:19904-19959`):**
  - If input is already a `GbNumber`, returns it unchanged.
  - If input is a `String`, trims leading and trailing whitespace (`isspace`), then parses via exact integer/decimal rules (`GbNumber.parse`), falling back to IEEE 754 `double` for scientific notation / overflow; raises an error on empty/blank or non-numeric strings, or non-string/non-number values.
  - `"42"` → exact integer `42`; `" 19.95 "` → exact decimal `19.95`; `7` → exact integer `7`.
- **`{string}` modifier (`src/eval.c:19961-19963`):**
  - Delegates to `builtin_string_value` (`GbPrint.format`):
    - `123` → `"123"`
    - `true` → `"true"`
    - `unknown` (`GbPrint.Missing.UNKNOWN`) → `"unknown"`
    - `nothing` (`GbPrint.Missing.NOTHING`) → `"nothing"`
  - String concatenation `"[" + n + "]"` produces `"[nothing]"`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `MOD-R01` | `number_string_modifier_test.bas:1-2` | `{number}` on numeric string `"42"` | `age = toNumber("42")` → `GbNumber.integer(42)`. | `42` |
| `MOD-R02` | `number_string_modifier_test.bas:4-5` | `{number}` on padded decimal string `" 19.95 "` | `price = toNumber(" 19.95 ")` → `GbNumber.parse("19.95")` (exact decimal). | `19.95` |
| `MOD-R03` | `number_string_modifier_test.bas:7-8` | `{number}` on existing number `7` | `same = toNumber(GbNumber.integer(7))` → `7` unchanged. | `7` |
| `MOD-R04` | `number_string_modifier_test.bas:10-11` | `{string}` on integer `123` | `s = toStringValue(GbNumber.integer(123))` → `"123"`. | `123` |
| `MOD-R05` | `number_string_modifier_test.bas:13-14` | `{string}` on boolean `true` | `b = toStringValue(true)` → `"true"`. | `true` |
| `MOD-R06` | `number_string_modifier_test.bas:16-17` | `{string}` on `unknown` | `u = toStringValue(GbPrint.Missing.UNKNOWN)` → `"unknown"`. | `unknown` |
| `MOD-R07` | `number_string_modifier_test.bas:19-20` | `{string}` on `nothing` | `n = toStringValue(GbPrint.Missing.NOTHING)` → `"nothing"`; `"[" + n + "]"` → `"[nothing]"`. | `[nothing]` |

## 6. External Calls & Error Propagation

- `{number}` modifier refuses non-numeric or blank strings (`"number modifier expects a valid number string"`) and non-number/non-string values (`"number modifier expects a number or numeric string"`).
- No error traps in this program.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `MOD-V01` | `MOD-R01`..`R07` | `args = []` (`main`) | Byte-exact match with `examples/number_string_modifier_test.out` |
| `MOD-V02` | `toNumber` error branches | `""`, `"   "`, `"abc"`, `true` | Throws `IllegalArgumentException` / `NumberFormatException` |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
