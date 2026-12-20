# 05_framing_is_not_an_assumption

## 1. Identity & Role

- **Source:** [`examples/finio_cookbook/05_framing_is_not_an_assumption.bas`](../../examples/finio_cookbook/05_framing_is_not_an_assumption.bas) (1–57); Wave 4, `wave-4-02-finio-cookbook`, recipe 5.
- **Target:** `org.gbasic.migration.examples.finio_cookbook.Example05FramingIsNotAnAssumption`.
- **Callers:** standalone CLI and `tests/run_finio_cookbook.sh`. Compares three physical framings of the same payments and shows why counting separators is not a framing rule.
- **Callees:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas):28–45 → `FinioAll`; [`stdlib/finio.bas`](../../stdlib/finio.bas):52–76,120–162,804–905 → `Finio` (`open_text`, `read_text`, `read_file`); [`stdlib/finio_nacha.bas`](../../stdlib/finio_nacha.bas):276–400,591–618 owns recognition and field decoding.

## 2. Entry Contract

`program main()` (23–57) has no parameters or stdin. Run from the repository root with `GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/05_framing_is_not_an_assumption.bas`. Tracked inputs produce 24 UTF-8/LF stdout lines, empty stderr, exit 0. Reads each fixture twice in sequence; writes no files. The cross-file equality is demonstrated by output, not enforced by an assertion or compared inside the recipe.

## 3. Files, Keys & Record Layouts

All paths are relative to the working directory under `tests/finio/nacha/`. Each fixture has 140 logical records of 94 bytes.

| File (iteration order, line 29) | Physical separators | LF count | `doc.source.framing` |
|---|---|---:|---|
| `payroll.ach` | LF, including final separator | 140 | `lines` |
| `blocked.ach` | None; 140 contiguous 94-byte records | 0 | `fixed` |
| `crlf.ach` | CRLF, including final separator | 140 | `lines` |

`text` is the raw string from `read(f)` (30–31). `doc` is the parsed document (34), with a `source` record and an array of records. Each qualifying record has `kind: "entry_detail"` and a `fields` record containing `amount` and `transaction_code`. Valid amounts supply a status string, Money value, raw string, and exact integer `cents` (`stdlib/finio_nacha.bas`:591–601). The transaction code supplies a string `direction` for populated codes (610–616). `source.terminators` preserves the actual LF, CRLF, or empty terminator per record (`stdlib/finio.bas`:62–76,131–161); the recipe prints framing only.

## 4. Precision, Date & Quirk Notes

The LF count is `count(split(text, chr(10))) - 1` (32), not split on platform newlines; CR is not itself a separator here. The first read counts LF bytes and does not determine which framing to pass. `{}` contains no pin or framing override: NACHA recognition checks for LF, otherwise requires the byte length to be a multiple of 94, and passes the framing on to the parser (`stdlib/finio_nacha.bas`:276–299; `stdlib/finio.bas`:825–875). `credits` starts as exact integer zero per iteration, adds exact integer cents, and is shown in base ten without a decimal point or currency. No Date or Money operation is performed by the recipe.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger, operation, and observable output |
|---|---|---|
| F05-R01 | 23–34 | Load libraries and build registry. For each name in the listed order, read its bytes, count LF, then read via `finio.read_file` with automatic selection and path-derived origin. Nothing prints for that file before both reads succeed. |
| F05-R02 | 35–42 | Reset credits. For each document record, test kind first; skip non-entries without accessing amount. For an entry, test amount status; skip non-`ok` amounts without reading transaction direction or cents. For an `ok` amount, add its cents only when direction equals `credit`; debit and other directions are skipped. |
| F05-R03 | 44–50 | Print name then four lines, each indented two spaces. Labels have respectively 2/4/10/5 spaces after the colon: `newlines in the file:`, `framing recognised:`, `records read:`, `credits, in cents:`. Print an empty line. Each tracked block has 140 records and 452890 cents. |
| F05-R04 | 51–57 | Print one additional empty line, then the five fixed concluding lines (golden 20–24) starting `Same file, three framings, one answer.` and ending `such a reader refuses the file rather than misreading it.`. They print after every successful loop, even if fixture changes lead to differing totals. |

## 6. External Calls & Error Propagation

Default stop mode; no warnings on the tracked or malformed-amount vector. A missing fixture fails at raw `read(f)`, before `finio.read_file`. A truncated blocked fixture still has zero LF and can be raw-read, but its nonmultiple length prevents format recognition; the adapter refuses rather than reporting one record or calculating a zero total. The recipe never calls `validate` or writes a reconstructed file.

## 7. Test-Vector Seed Table

For mutations use an isolated copy of `tests/finio` and preserve relative paths for fixtures, examples and stdlib.

| Vector | Rules | Inputs | Native expectation |
|---|---|---|---|
| F05-V01 | R01–R04 | Tracked three framings | Byte-exact [golden](../../examples/finio_cookbook/05_framing_is_not_an_assumption.out); no stderr, exit 0. Includes skipped non-entry and debit rows; both blank lines before the conclusion matter. |
| F05-V02 | R02 amount guard, R04 unconditional | In the payroll copy replace `0000125000EMP0001` with `00001X5000EMP0001`; leave blocked and CRLF unchanged | First block has 327890 credits; the two other blocks retain 452890. Nothing else changes; no stderr, exit 0. |
| F05-V03 | R01 recognition refusal | Remove last byte of copied `blocked.ach` | First six golden lines only. Stderr reports subcode 2000, `stdlib/finio.bas:827:13`, the [F01 no-registered-adapter message](01_reading_a_file.md#6-external-calls--error-propagation); exit 1. |
| F05-V04 | R01 I/O order | Remove copied `blocked.ach` | First six golden lines only. Stderr subcode 1004, `examples/finio_cookbook/05_framing_is_not_an_assumption.bas:31:9`, `could not read file: tests/finio/nacha/blocked.ach (No such file or directory)`; exit 1. |

## 8. Open Questions, Dead Code & Risks

Lines 1–22 describe the naive failure, not a reachable parser output in this recipe. No framing is forced and no terminator is normalized by the example. The report is not a validation result and must not sum debits or assume an invalid amount was zero.
