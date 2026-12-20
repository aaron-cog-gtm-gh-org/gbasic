# Deep Behavioral Specification: `examples/xlsx_cookbook/06_check_the_oracle.bas`

## 1. Identity & Role
- **Source path:** `examples/xlsx_cookbook/06_check_the_oracle.bas`
- **Target Java class:** `org.gbasic.migration.examples.xlsx_cookbook.Example06CheckTheOracle`
- **Wave / Batch:** Wave 0 (`wave-0-26-workbooks`)
- **Domain:** Independent formula oracle verification (`xlsx.check(wb, sheet)`): evaluating every formula cell against Excel's cached `<v>` value, classifying `agree`, `disagree`, `volatile`, and `unsupported` (with `blocked_by` function name).
- **Callers:** Standalone CLI program (`program main(args)`), golden oracle `examples/xlsx_cookbook/06_check_the_oracle.out`.
- **Callees / Builtins:** `xlsx.open`, `xlsx.check(wb, sheet)`, `is_unknown(val)`, `print`. No `load` dependencies.

## 2. Entry Contract
- **Entry point:** `program main(args)` (`06_check_the_oracle.bas:9-41`).
- **Parameters:** `args` (unused).
- **Globals / Environment:** Reads `examples/fixtures/xlsx/basic.xlsx`, sheet `"Formulas"`.
- **Exit code:** `0` on success.

## 3. Files, Parts & Record Layouts
- **Input fixture:** `examples/fixtures/xlsx/basic.xlsx`, sheet `"Formulas"` (`xl/worksheets/sheet3.xml`):
  - Data cells: `A1=10`, `A2=4`, `A3=2.5`, `A4="7"` (inlineStr).
  - 19 formula cells (`B1`..`B19`):
    - `B1`: `A1+A2*A3` (cached `20`) -> agree
    - `B2`: `(A1+A2)*A3` (cached `35`) -> agree
    - `B3`: `A1/A2` (cached `2.5`) -> agree
    - `B4`: `A1/0` (cached `#DIV/0!`, `t="e"`) -> agree
    - `B5`: `2^10` (cached `1024`) -> agree
    - `B6`: `-A2+1` (cached `-3`) -> agree
    - `B7`: `50%*A1` (cached `5`) -> agree
    - `B8`: `"x"&A1` (cached `"x10"`, `t="str"`) -> agree
    - `B9`: `A1>A2` (cached `true`, `t="b"`) -> agree
    - `B10`: `IF(A1>A2,"big","small")` (cached `"big"`, `t="str"`) -> agree
    - `B11`: `ROUND(A3,0)` (cached `3`) -> agree (`ROUND` uses half-away-from-zero in Excel!)
    - `B12`: `SUM(A1:A3)` (cached `16.5`) -> agree
    - `B13`: `AVERAGE(A1:A3)` (cached `5.5`) -> agree
    - `B14`: `MIN(A1:A3)` (cached `2.5`) -> agree
    - `B15`: `MAX(A1:A3)` (cached `10`) -> agree
    - `B16`: `COUNT(A1:A4)` (cached `3` — `A4` is text `"7"`, ignored by `COUNT` on ranges!) -> agree
    - `B17`: `IFERROR(A1/0,"caught")` (cached `"caught"`, `t="str"`) -> agree
    - `B18`: `NOW()` (cached `45870.5`) -> `volatile` (`blocked_by=""`)
    - `B19`: `_xll.HPVAL(A1)` (cached `10`) -> `unsupported` (`blocked_by="_XLL.HPVAL"`)
- **Result record returned by `xlsx.check(wb, sheet)`:**
  - `agree` (long): `17`
  - `disagree` (long): `0`
  - `volatile_skipped` (long): `1`
  - `unsupported` (long): `1`
  - `notes` (List of records for non-agreeing formula cells, in document order):
    - `ref` (String), `verdict` (String: `"volatile"`, `"unsupported"`, `"disagree"`), `formula` (String), `computed` (String), `cached` (String), `blocked_by` (String, non-empty only for `"unsupported"`).

## 4. Precision, Date & Quirk Notes
- **Volatile detection (`src/modules/xlsx.c:2755, 7682-7692`):** Scans formula identifiers (case-insensitive) for `NOW`, `TODAY`, `RAND`, `RANDBETWEEN`. Volatile cells are skipped before evaluation with verdict `"volatile"` and `blocked_by = ""`.
- **Unsupported function name casing:** Function names are uppercased when reporting `blocked_by` (`_xll.HPVAL` -> `_XLL.HPVAL`).
- **Excel numeric comparison tolerance (`src/modules/xlsx.c:7731-7732`):** `|a - b| <= max(|a|, |b|) * 1e-9 || |a - b| <= 1e-9`.
- **Excel `ROUND` semantics:** Half away from zero (`ROUND(2.5, 0) = 3`, `ROUND(-2.5, 0) = -3`).
- **Excel `COUNT` semantics:** Counts only numeric cells in a range; text cells like `A4="7"` are ignored.
- **Excel unary/binary operator precedence:** `%` postfix (`50%` = `0.5`), unary `-` binds tighter than `^` in Excel, `^`, `* /`, `+ -`, `&`, comparisons `= <> < <= > >=`.

## 5. Exhaustive Business Rules & Branches
| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `X06-R01` | `06_check_the_oracle.bas:10-16` | Program entry | Opens `basic.xlsx`, calls `r = xlsx.check(wb, "Formulas")`, prints 4 summary counters. | `agree = 17`, `disagree = 0`, `volatile skipped = 1`, `unsupported = 1` (padded alignment). |
| `X06-R02` | `06_check_the_oracle.bas:30-32` | For each note `n` in `r.notes` | Prints blank line before loop, then `"  " + n.verdict + " " + n.ref + "  " + n.formula`. | `  volatile B18  NOW()` and `  unsupported B19  _xll.HPVAL(A1)`. |
| `X06-R03` | `06_check_the_oracle.bas:37-39` | `not is_unknown(n.blocked_by) and n.blocked_by != ""` | True for `B19` (`_XLL.HPVAL`), false for `B18` (`""`). Prints `"      blocked_by=" + n.blocked_by`. | `      blocked_by=_XLL.HPVAL` under `B19` only. |

## 6. External Calls & Error Propagation
- No `on error` handler. Unknown sheet raises `xlsx: no such sheet: <name>`.

## 7. Test-Vector Seed Table
| Vector ID | Rules | Inputs & Seeded State | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `X06-V01` | `X06-R01..R03` | Default fixture `examples/fixtures/xlsx/basic.xlsx` | Byte-exact match with `examples/xlsx_cookbook/06_check_the_oracle.out` (8 lines, LF). |
| `X06-V02` | `X06-R01` | Sheet where an input cell is edited so cached formula value is stale | `disagree` increments and `notes` includes a `"disagree"` entry with empty `blocked_by`. |
| `X06-V03` | `X06-R03` | `n.blocked_by` empty vs non-empty | Only `unsupported` notes emit the `blocked_by=` line. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Note:** `xlsx.check` evaluates each formula against the sheet's *cached* values (in isolation, no dependency propagation), matching `06_check_the_oracle.bas:4-6`.
