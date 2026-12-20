# 01_what_arrived

## 1. Identity & Role

- **Source:** [`examples/finio_tutorial/01_what_arrived.bas`](../../examples/finio_tutorial/01_what_arrived.bas) (lines 1–44)
- **Target Java class:** `org.gbasic.migration.examples.finio_tutorial.Example01WhatArrived`
- **Wave / Batch:** Wave 4 (`wave-4-04-finio-tutorial`), Step 1
- **Domain:** Standalone directory-scanning demonstration using the full `finio` adapter registry to classify real-world moov-io/ach corpus files in `tests/finio/foreign/` into recognised formats, unknown files, ambiguous files, and unreadable files.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/01_what_arrived.bas`), `tests/run_finio_tutorial.sh`.
- **Callees:**
  - `stdlib/finio_all.bas` (`finio_all.registry`) → `org.gbasic.migration.stdlib.FinioAll.registry()`
  - `stdlib/finio.bas` (`finio.scan`) → `org.gbasic.migration.stdlib.Finio.scan(Registry, Path)`
  - Builtins: `string(...)`, `keys(...)`, `file_name(...)`, `count(...)`

## 2. Entry Contract

- `program main()` (`16–44`) takes no CLI arguments, reads no stdin, writes 15 lines to stdout, writes nothing to stderr, and exits 0.
- Working directory must contain the relative corpus directory `tests/finio/foreign/` (`21`); otherwise `finio.scan` fails with a directory-read error.
- No global state, no output files, no mutations on disk.

## 3. Files, Keys & Record Layouts

- **Input directory:** `tests/finio/foreign/` (`21`) containing 12 tracked files: 10 `.ach` files plus `LICENSE-moov-io-ach` and `PROVENANCE.txt`.
- **In-memory records:**
  - `reg` (`20`): `Finio.Registry` built from all 5 canonical adapters (`aba.nacha`, `iso20022.camt053`, `bai2`, `ofx`, `iso20022.pain001`).
  - `found` (`21`): `Finio.Scan` record with fields:
    - `examined` (integer): total regular files inspected (`12`).
    - `files` (list of paths): sorted regular file paths.
    - `counts` (ordered map `String -> Integer`): adapter (or `adapter/revision`) key to matched file count (`{ "aba.nacha": 10 }`).
    - `unknown` (list of paths): files recognised by no adapter (`LICENSE-moov-io-ach`, `PROVENANCE.txt`).
    - `ambiguous` (list of ambiguous records): files claimed by more than one adapter (empty, count `0`).
    - `unreadable` (list of unreadable records): files whose bytes could not be read (empty, count `0`).

## 4. Precision, Date & Quirk Notes

- `finio.scan` sorts regular file paths lexicographically (excluding subdirectories) and preserves insertion order in `found.counts` as formats are first encountered.
- `file_name(p)` (`34`) extracts the final path segment (basename) from each path in `found.unknown`.
- All counts are exact integers rendered with `string(...)` (no decimals).
- Line spacing is exact: 3 spaces between key and count (`"  " + k + "   " + string(found.counts[k]) + " files"`, `28`), 29 spaces after `unreadable:` (`39`), and UTF-8 LF line endings.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FT01-R01` | `17–21` | Entry of `main()`. | Loads `finio` and `finio_all`, constructs `reg = finio_all.registry()`, scans `"tests/finio/foreign/"` into `found`. | `found.examined = 12`, `found.counts = { "aba.nacha": 10 }`, `found.unknown` has 2 paths, `found.ambiguous` and `found.unreadable` are empty. |
| `FT01-R02` | `23–24` | Unconditional print of total examined files. | Prints `"files examined: " + string(found.examined)` followed by blank line. | Lines 1–2 of `01_what_arrived.out` (`files examined: 12`). |
| `FT01-R03` | `26–30` | Loop over `keys(found.counts)` in insertion order. | For each key `k`, prints `"  " + k + "   " + string(found.counts[k]) + " files"`. Zero iterations if no recognised files. | Lines 3–5 (`recognised:`, `  aba.nacha   10 files`, blank line). |
| `FT01-R04` | `32–36` | Loop over `found.unknown` in sorted path order. | For each path `p`, prints `"  " + file_name(p)`. Zero iterations if all files recognised. | Lines 6–9 (`not recognised as anything in the registry:`, `  LICENSE-moov-io-ach`, `  PROVENANCE.txt`, blank line). |
| `FT01-R05` | `38–43` | Unconditional print of ambiguous count, unreadable count, and closing explanation. | Prints `count(found.ambiguous)` and `count(found.unreadable)` plus 3 prose lines. | Lines 10–15 of `01_what_arrived.out`. |

## 6. External Calls & Error Propagation

- `finio_all.registry()` (`20`) and `finio.scan(reg, "tests/finio/foreign/")` (`21`) run under default `on error stop`.
- Inside `finio.scan`, unreadable individual files are captured into `found.unreadable` rather than raising; however, a missing or unreadable target directory raises a `Finio.FileException` (native runtime error, non-zero exit).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FT01-V01` | `FT01-R01`–`FT01-R05` | Default corpus `tests/finio/foreign/` (10 ACH + 2 non-payment files). | Stdout byte-identical to [`examples/finio_tutorial/01_what_arrived.out`](../../examples/finio_tutorial/01_what_arrived.out), empty stderr, exit 0. |
| `FT01-V02` | `FT01-R03`, `FT01-R04`, `FT01-R05` | Synthetic temp directory with 1 ACH file, 1 unknown file, and 0 unreadable/ambiguous files. | `files examined: 2`, `aba.nacha   1 files`, 1 unknown basename listed, `ambiguous: 0`, `unreadable: 0`. |
| `FT01-V03` | `FT01-R01` (error path) | Non-existent directory path passed to scan helper. | Fails with `Finio.FileException` (`files could not read directory`), no raw unhandled stack trace leak on CLI refusal path. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–15` are comments. No dead code, no open questions, no filesystem side effects.
