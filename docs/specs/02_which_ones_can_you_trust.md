# 02_which_ones_can_you_trust

## 1. Identity & Role

- **Source:** [`examples/finio_tutorial/02_which_ones_can_you_trust.bas`](../../examples/finio_tutorial/02_which_ones_can_you_trust.bas) (lines 1–68)
- **Target Java class:** `org.gbasic.migration.examples.finio_tutorial.Example02WhichOnesCanYouTrust`
- **Wave / Batch:** Wave 4 (`wave-4-04-finio-tutorial`), Step 2
- **Domain:** Standalone read-and-validate walkthrough over the 10 recognised ACH files in `tests/finio/foreign/`, reporting per-file record and issue counts, overall clean-file count, and a corpus-wide tally of validation issues grouped by issue `code`.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/02_which_ones_can_you_trust.bas`), `tests/run_finio_tutorial.sh`.
- **Callees:**
  - `stdlib/finio_all.bas` (`finio_all.registry`) → `org.gbasic.migration.stdlib.FinioAll.registry()`
  - `stdlib/finio.bas` (`finio.scan`, `finio.read_file`, `finio.validate`) → `org.gbasic.migration.stdlib.Finio`
  - Builtins: `contains(...)`, `count(...)`, `file_name(...)`, `string(...)`, `has(...)`, `keys(...)`

## 2. Entry Contract

- `program main()` (`16–68`) takes no CLI arguments, reads no stdin, writes 23 lines to stdout, writes nothing to stderr, and exits 0.
- Requires `tests/finio/foreign/` relative to working directory (`21`).
- No global state, no file writes.

## 3. Files, Keys & Record Layouts

- **Input directory:** `tests/finio/foreign/` (`21`), 12 files scanned, 2 skipped via `contains(found.unknown, path)` (`26`, `51`), 10 `.ach` files read and validated twice (pass 1: per-file report; pass 2: issue-code aggregation).
- **In-memory records:**
  - `found` (`21`): `Finio.Scan` with `files` (12 sorted paths) and `unknown` (2 paths).
  - `doc` (`29`, `54`): `Finio.Document` returned by `finio.read_file(reg, path, {})`, with `records` list.
  - `issues` (`30`, `55`): list of validation issue maps, each carrying string field `code`.
  - `by_code` (`49–62`): insertion-ordered map (`LinkedHashMap<String, Integer>`) mapping issue `code` → total occurrences across the 10 files.

## 4. Precision, Date & Quirk Notes

- `by_code` preserves first-seen key order (`LinkedHashMap`) as files are iterated in `found.files` lexicographical order (`record_length`, `blocking`, `header_declaration`, `file_batch_count`, `batch_credit_total`, `unsupported_batch_kind`, `unknown_transaction_code`, `file_credit_total`, `non_ascii`).
- Notice line `42` prints literal `" of 10 validate completely clean; "` — matching the original source (`string(clean) + " of 10 validate completely clean; " + string(total_issues) + " issues in all"`).
- `mark` is `"ok"` when `count(issues) == 0` and `"  "` (two spaces) otherwise, followed by `"  "` + `file_name(path)` + `"   "` + `count(doc.records)` + `" records,  issues "` + `count(issues)` (`32–39`).
- All counters (`clean`, `total_issues`, `by_code[code]`) are exact integers.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FT02-R01` | `17–24` | Entry of `main()`. | Loads `finio`, `finio_all`; builds `reg = finio_all.registry()`; scans `"tests/finio/foreign/"`; initializes `clean = 0`, `total_issues = 0`. | Ready for pass 1. |
| `FT02-R02` | `25–28` | `contains(found.unknown, path)` is true. | Skips unknown file (`continue`). | No line printed for `LICENSE-moov-io-ach` or `PROVENANCE.txt`. |
| `FT02-R03` | `29–40` | Recognised file in `found.files`. | Reads `doc = finio.read_file(reg, path, {})`, validates `issues = finio.validate(reg, doc)`, adds `count(issues)` to `total_issues`. If `count(issues) = 0`, increments `clean` and sets `mark = "ok"`, else `mark = "  "`. | Prints per-file status line (lines 1–10 of `02_which_ones_can_you_trust.out`: 3 `ok`, 7 with issues). |
| `FT02-R04` | `41–44` | End of pass 1. | Prints blank line, summary line `string(clean) + " of 10 validate completely clean; " + string(total_issues) + " issues in all"`, blank line. | Lines 11–13 (`3 of 10 validate completely clean; 19 issues in all`). |
| `FT02-R05` | `49–62` | Pass 2 over `found.files` (skipping `found.unknown`). | Re-reads and validates each recognised file; for each issue `i`, increments `by_code[i.code]` (initializing to `1` if absent via `has(by_code, i.code)`). | `by_code` holds 9 codes summing to 19 issues in first-seen order. |
| `FT02-R06` | `64–67` | Print aggregated issue codes. | Prints `"what kind of thing is wrong:"`, then for each `c` in `keys(by_code)` prints `"  " + c + "   " + string(by_code[c])`. | Lines 14–23 of `02_which_ones_can_you_trust.out`. |

## 6. External Calls & Error Propagation

- `finio.scan`, `finio.read_file`, and `finio.validate` run under default `on error stop`.
- Validation issues are returned as data (list of issue records), never thrown; every one of the 10 corpus ACH files reads without error even when it has validation issues.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FT02-V01` | `FT02-R01`–`FT02-R06` | Default corpus `tests/finio/foreign/`. | Stdout byte-identical to [`examples/finio_tutorial/02_which_ones_can_you_trust.out`](../../examples/finio_tutorial/02_which_ones_can_you_trust.out), empty stderr, exit 0. |
| `FT02-V02` | `FT02-R02`, `FT02-R03`, `FT02-R05` | Synthetic temp directory with 1 clean ACH (`cor-example.ach`), 1 defective ACH (`ppd-debit.ach`), and 1 unknown text file. | Unknown skipped; clean file marked `ok` with 0 issues; defective file marked `"  "` with 2 issues; `by_code` contains `record_length   2`. |
| `FT02-V03` | `FT02-R01` (error path) | Missing directory passed to runner. | Propagates `Finio.FileException`. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–15`, `46–48` are comments. No dead code, no open questions, no filesystem side effects.
