# Spec: `XlsxFormulaTest` (`examples/xlsx_formula_test.bas`)

## 1. Identity & Role
- **Program name:** `XlsxFormulaTest`
- **Source path:** `examples/xlsx_formula_test.bas` (62 lines)
- **Target Java class:** `org.gbasic.migration.examples.XlsxFormulaTest`
- **Wave / Batch:** Wave 0 / `wave-0-27-workbooks`
- **Domain:** Core Excel formula expression evaluator (precedence, operators, errors, aggregates) and sheet-wide oracle checking (`xlsx.check`)
- **Callers:** CLI entry point (`program main(args)`), `tests/run_xlsx.sh` / `GoldenTestSupport`
- **Callees / Builtins:** `xlsx.open`, `xlsx.cell`, `xlsx.evaluate`, `xlsx.check`, `print`
- **Upstream gBASIC dependencies:** None (`upstream_sources: []`)
- **Golden oracle:** `examples/xlsx_formula_test.out`

## 2. Entry Contract
- **Entry point:** `program main(args)` (`examples/xlsx_formula_test.bas:20-62`)
- **Arguments:** `args` (read-only, unused)
- **Fixture path:** `"examples/fixtures/xlsx/basic.xlsx"`
- **Exit behavior:** Exits 0 after printing 32 lines to stdout.

## 3. Files, Keys & Record Layouts
- **Input file:** `examples/fixtures/xlsx/basic.xlsx` (read-only).
  - Sheet `"Ledger"`: `B2=1250.5`, `B3=-99.25`, `B5` formula `SUM(B2:B3)` cached `1151.25`.
  - Sheet `"Formulas"`: `A1=10`, `A2=4`, `A3=2.5`, `A4="7"` (text), plus 19 formula cells `B1:B19`:
    - `B1`..`B17`: deterministic supported formulas (17 agree)
    - `B18`: `NOW()` (cached `45870.5`) -> `volatile`
    - `B19`: `_xll.HPVAL(A1)` (cached `10`) -> `unsupported` (`#NAME?`)
- **Records consumed:**
  - `xlsx.check(wb, "Formulas")` -> `{ agree, disagree, volatile_skipped, unsupported, notes }`
  - Each `note` in `r.notes`: `{ ref, verdict, formula, computed, cached, blocked_by }`

## 4. Precision, Date & Quirk Notes
- **Operator precedence:** Unary `-`/`+` binds tighter than `^` or matches Excel? Note `-A2+1` = `-4+1 = -3`; `50%*A1` = `0.5*10 = 5`; `2^10` = `1024`; `A1+A2*A3` = `10+4*2.5 = 20`; `(A1+A2)*A3` = `14*2.5 = 35`.
- **Division by zero:** `A1/0` produces Excel error value `#DIV/0!` (not a thrown exception), which compares equal to cached error `#DIV/0!`, and is caught by `IFERROR(A1/0,"caught")` -> `"caught"`.
- **Rounding:** `ROUND(2.5, 0)` uses half-away-from-zero -> `3`.
- **COUNT vs text:** `COUNT(A1:A4)` counts only numeric cells (`A1=10`, `A2=4`, `A3=2.5`) and skips text `"7"` in `A4` -> `3`.
- **Volatile detection in `xlsx.check`:** Scans formula identifiers case-insensitively for volatile functions (`NOW`, `TODAY`, `RAND`, `RANDBETWEEN`, `OFFSET`, `INDIRECT`, `INFO`, `CELL`). When found, skips evaluation, increments `volatile_skipped`, and emits a note with `verdict = "volatile"`, `computed = "(not evaluated: volatile)"`.
- **Unsupported function detection:** `_xll.HPVAL(A1)` is an add-in (`_xll.` prefix is NOT stripped); evaluator marks `unsupported = true`, returns `#NAME?`, increments `unsupported`, and emits a note with `verdict = "unsupported"`, `computed = "#NAME?"`.
- **Numeric display:** Whole numbers within `2^53` display without `.0` (`20`, `35`, `1024`, `-3`, `5`, `3`, `10`). Booleans display lowercase `true`/`false`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `XFT-R01` | `:21` | Open fixture | Open `examples/fixtures/xlsx/basic.xlsx`. | Workbook handle `wb`. |
| `XFT-R02` | `:23-26` | Single formula check | Read `Ledger!B5` formula, evaluate it, read cached value. | Prints `SUM(B2:B3)`, `1151.25`, `1151.25`. |
| `XFT-R03` | `:28-34` | Sheet oracle check | Run `r = xlsx.check(wb, "Formulas")`. | Prints `agree = 17`, `disagree = 0`, `volatile skipped = 1`, `unsupported = 1`. |
| `XFT-R04` | `:36-41` | Report non-agreeing notes | Loop `n` in `r.notes`; print verdict, ref, formula, computed, cached. | Prints 2 notes: `B18` (`volatile`, `NOW()`, `computed=(not evaluated: volatile)`, `cached=45870.5`) and `B19` (`unsupported`, `_xll.HPVAL(A1)`, `computed=#NAME?`, `cached=10`). |
| `XFT-R05` | `:43-61` | 14 spot-check evaluations | Call `xlsx.evaluate(wb, "Formulas", ref)` for `B1,B2,B4,B5,B6,B7,B8,B9,B10,B11,B12,B13,B16,B17`. | Prints 14 lines (`20`, `35`, `#DIV/0!`, `1024`, `-3`, `5`, `x10`, `true`, `big`, `3`, `16.5`, `5.5`, `3`, `caught`). |

## 6. External Calls & Error Propagation
- Formula errors (`#DIV/0!`, `#NAME?`, `#VALUE!`, `#REF!`, `#N/A`, `#NUM!`) are first-class values returned by `xlsx.evaluate` and rendered as strings.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `XFT-V01` | `R01-R05` | `examples/fixtures/xlsx/basic.xlsx` | Exact byte match against `examples/xlsx_formula_test.out` (32 lines). |
| `XFT-V02` | `R03,R04` | `xlsx.check(wb, "Formulas")` | `agree=17, disagree=0, volatileSkipped=1, unsupported=1, notes.size()=2`. |
| `XFT-V03` | `R05` | `ROUND(2.5, 0)` and `ROUND(-2.5, 0)` | Half-away-from-zero: `3` and `-3`. |

## 8. Open Questions, Dead Code & Risks
- **Dead code:** None.
- **Risks:** `xlsx.check` numeric tolerance (`abs(a-b) <= max(abs(a),abs(b))*1e-9 || abs(a-b) <= 1e-9`) must match `src/modules/xlsx.c:7731-7732`.
