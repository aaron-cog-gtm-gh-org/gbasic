# Behavioral Specification: `examples/print_parens_test.gbas`

## 1. Identity & Role

- **Program:** `examples/print_parens_test.gbas`
- **Target Java Class:** `org.gbasic.migration.examples.PrintParensTest`
- **Wave:** 0 (`wave-0-12-numbers-display`)
- **Domain:** Root example — `print(...)` parenthesized syntax and statement-style `print`, plus `mean()` over numeric array
- **Callers:** Top-level script (`examples/print_parens_test.gbas`), `tests/run_examples.sh`
- **Callees:** Builtin `mean()`, `print` statement; no `load`/`use` library dependencies
- **Golden Oracle:** `examples/print_parens_test.out`

## 2. Entry Contract

- **Entry point:** Top-level executable script (`examples/print_parens_test.gbas:1-12`), mapped to `public static void main(String[] args)`.
- **Arguments:** None read.
- **Globals / Environment:** None.
- **Exit behavior:** Normal termination (exit code 0); prints 6 lines to stdout (UTF-8, LF).

## 3. Files, Keys & Record Layouts

- No files, channels, or records.
- Numeric array `scores = [88, 91, 91, 74, 100]` (5 elements, zero-based).

## 4. Precision, Date & Quirk Notes

- **`mean(array)` (`src/eval.c:47769-47775`):**
  - Refuses empty arrays (`"mean expects a non-empty array"`).
  - Accumulates `double` sum of numeric elements and divides by `(double) count`, returning an IEEE 754 `double` (`GbNumber.Kind.INEXACT`).
  - For `[88, 91, 91, 74, 100]`: sum = `444.0`, `444.0 / 5.0 = 88.8`, rendered via `GbPrint.formatDouble(88.8)` → `"88.8"`.
- Both `print(expr)` and `print expr` execute the same `GbPrint.print` output operation (UTF-8, LF).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `PPAR-R01` | `print_parens_test.gbas:1` | Unconditional | `print("Hello")` | `Hello` |
| `PPAR-R02` | `print_parens_test.gbas:3-4` | Unconditional | `x = GbNumber.integer(7)`; `print(x)` | `7` |
| `PPAR-R03` | `print_parens_test.gbas:6` | Unconditional | `1 + 2` → `GbNumber.integer(3)`; `print(3)` | `3` |
| `PPAR-R04` | `print_parens_test.gbas:8-9` | Unconditional | `scores = [88, 91, 91, 74, 100]`; `mean(scores)` → `444.0 / 5.0 = 88.8`; `print(88.8)` | `88.8` |
| `PPAR-R05` | `print_parens_test.gbas:11-12` | Unconditional | `print "statement style"`; `print x` (`7`) | `statement style`, `7` |

## 6. External Calls & Error Propagation

- `mean()` refuses empty arrays (`IllegalArgumentException("mean expects a non-empty array")`).
- No error traps in this program.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `PPAR-V01` | `PPAR-R01`..`R05` | `args = []` (`main`) | Byte-exact match with `examples/print_parens_test.out` |
| `PPAR-V02` | `mean` boundary | Empty list `[]` | Throws `IllegalArgumentException("mean expects a non-empty array")` |
| `PPAR-V03` | `mean` boundary | Single element `[42]` | Returns `GbNumber.inexact(42.0)` formatted as `"42"` |

## 8. Open Questions, Dead Code & Risks

- None. Zero dead code, zero unresolved calls.
