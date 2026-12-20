# 04_reading_is_not_validating

## 1. Identity & Role

- **Source:** [`examples/finio_cookbook/04_reading_is_not_validating.bas`](../../examples/finio_cookbook/04_reading_is_not_validating.bas) (1–49); Wave 4, `wave-4-02-finio-cookbook`, recipe 4.
- **Target:** `org.gbasic.migration.examples.finio_cookbook.Example04ReadingIsNotValidating`.
- **Callers:** standalone CLI and `tests/run_finio_cookbook.sh`. Shows that a conforming file and a file with inconsistent payment controls can both be read.
- **Callees:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas):28–45 → `FinioAll`; [`stdlib/finio.bas`](../../stdlib/finio.bas):732–740,804–905,915–943 → `Finio` (`read_file`, `validate`, `find_adapter`); [`stdlib/finio_nacha.bas`](../../stdlib/finio_nacha.bas):741–906,984–997 provides NACHA validation, including the control discrepancies.

## 2. Entry Contract

`program main()` (20–49) takes no parameters and reads no stdin. Run from the repository root with `GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/04_reading_is_not_validating.bas`. On tracked inputs: 11 UTF-8/LF lines, empty stderr and exit 0. Reads two files in order, creates local documents and issue lists, prints them and writes no artifacts.

## 3. Files, Keys & Record Layouts

- Paths are `tests/finio/nacha/payroll.ach`, then `tests/finio/nacha/bad_total.ach`. Both are 140-record NACHA reads with `{}`: full registry, auto-selected adapter/revision/framing, and path-derived origin. The output uses each basename from the input name array, not from the document.
- `doc.records` is an array. `issues` is an ordered array of structured conformance records with required string fields `severity`, `code`, `message` and optional zero-based integer `record`; the framework also permits `concept`, `expected`, `found` (`stdlib/finio.bas`:925–941). The latter three are not read here. `a` is the NACHA adapter record; only the existence of `validate` is inspected.

## 4. Precision, Date & Quirk Notes

Counts and issue record indices print in base ten. The adapter sums exact integer cents and formats the discrepancy via Money (`stdlib/finio_nacha.bas`:930–959,984–996); the recipe only prints the returned message. The mismatch is control 4347.50 vs entries 4337.50, with both trailing zeroes and no currency prefix. Issue severities express format conformance, not operational decisions.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger, operation, and observable output |
|---|---|---|
| F04-R01 | 20–28 | Load both libraries; build registry; iterate the two string names. Read each document and validate it **before** printing any part of that file's block. The control mismatch does not block reading. |
| F04-R02 | 29–32,39–41 | Print name on its own line; print two-space-indented `records read:  ` and `issues found:  ` with two spaces after each colon before the count. Loop zero times for payroll, once for tracked bad total. After issues, print one empty line per file. |
| F04-R03 | 32–39 | For each issue, reset `where` to the empty string. If the record has field `record`, append ` (record N)`; otherwise no suffix. Print four spaces, severity, one space, code, and the suffix. Print the message on its own line with six leading spaces. Tracked issue: `error batch_credit_total (record 6)`; message `the batch control's credit total is 4347.50; the entries give 4337.50`. |
| F04-R04 | 47–49 | Find adapter `aba.nacha`; print `aba.nacha declares a validator: true` via boolean `has(a, "validate")`. No negative branch in the recipe for an adapter without one. |

## 6. External Calls & Error Propagation

Default stop mode throughout. Invalid control totals are not runtime errors; no warning goes to stderr on tracked input. If the adapter declares no validator, calling `validate` raises rather than returning an empty array (`stdlib/finio.bas`:915–924). The recipe's adapter declares a validator and `find_adapter` is not used to preempt validation. A failure during a later read leaves already-printed blocks intact, with no block for that failed read.

## 7. Test-Vector Seed Table

For fixture mutations use an isolated working directory with a copy of `tests/finio` and the original `examples` and `stdlib` at the same relative paths.

| Vector | Rules | Inputs | Native expectation |
|---|---|---|---|
| F04-V01 | R01–R04 | Tracked files | Byte-exact [golden](../../examples/finio_cookbook/04_reading_is_not_validating.out); stderr empty, exit 0. Payroll skips the issue loop; bad total exercises the `record` suffix. |
| F04-V02 | R02–R04, absent/present `record` | Replace the copied `bad_total.ach` with original payroll bytes followed by 94 ASCII `9` bytes and one LF | Second block reads 141 records, 2 issues. First: `error blocking` with **no** suffix, message `the file holds 141 records, which is not a multiple of the blocking factor 10`. Then `error block_count (record 133)`, message `the file control counts 14; the entries give 15`. First block and validator line unchanged; stderr empty, exit 0. |
| F04-V03 | R01 I/O stop | Remove copied `bad_total.ach` | Golden lines 1–4 only. Stderr subcode 1004, `stdlib/finio.bas:896:5`, `could not read file: tests/finio/nacha/bad_total.ach (No such file or directory)`; exit 1. Subcode and location also captured using `--json-diagnostics`. |

## 8. Open Questions, Dead Code & Risks

Comments 1–19 and 43–46 are explanatory; the latter do not demonstrate a call to an adapter without a validator. The recipe does not decide whether a payment run should proceed and emits no `critical` conformance severity.
