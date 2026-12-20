# 03_files_the_spec_does_not_permit

## 1. Identity & Role

- **Source:** [`examples/finio_tutorial/03_files_the_spec_does_not_permit.bas`](../../examples/finio_tutorial/03_files_the_spec_does_not_permit.bas) (lines 1–82)
- **Target Java class:** `org.gbasic.migration.examples.finio_tutorial.Example03FilesTheSpecDoesNotPermit`
- **Wave / Batch:** Wave 4 (`wave-4-04-finio-tutorial`), Step 3
- **Domain:** Standalone inspection of real-world non-conforming NACHA record lengths across `tests/finio/foreign/` (including stripped trailing spaces and multi-byte UTF-8 non-ASCII records), plus a field-by-field close-up of the 55-byte `file_control` record in `ppd-debit.ach` showing Axiom 7 (`unknown` for fields past EOF, never blank/zero/truncated).
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/03_files_the_spec_does_not_permit.bas`), `tests/run_finio_tutorial.sh`.
- **Callees:**
  - `stdlib/finio_all.bas` (`finio_all.registry`) → `org.gbasic.migration.stdlib.FinioAll.registry()`
  - `stdlib/finio.bas` (`finio.scan`, `finio.read_file`) → `org.gbasic.migration.stdlib.Finio`
  - Builtins: `contains(...)`, `string(...)`, `has(...)`, `keys(...)`, `append(...)`, `count(...)`, `file_name(...)`, `join(...)`

## 2. Entry Contract

- `program main()` (`26–82`) takes no CLI arguments, reads no stdin, writes 25 lines to stdout, writes nothing to stderr, and exits 0.
- Requires `tests/finio/foreign/` (`31`) and specifically `tests/finio/foreign/ppd-debit.ach` (`63`) relative to working directory.
- No global state, no file writes.

## 3. Files, Keys & Record Layouts

- **Inputs:**
  - `tests/finio/foreign/` (`31`): all 10 recognised `.ach` files.
  - `tests/finio/foreign/ppd-debit.ach` (`63`): 10-record ACH file whose `file_control` record is 55 bytes instead of 94.
- **In-memory records:**
  - `rec` (`40`, `64`): NACHA record map with `byte_length` (integer), `kind` (string), and `fields` (insertion-ordered map of concept → field map).
  - `lens` (`39–47`): per-file insertion-ordered map (`String` byte length → `Integer` count).
  - `shape` (`48–51`): list of strings formatted `"<len> x<count>"`, joined with `", "`.
  - `fld` (`69–74`): parsed field map with `status` (`"ok"`, `"unknown"`, `"invalid"`), `value` (`GbNumber`, `Money`, `String`, or `GbPrint.Missing.UNKNOWN`), and optional `why` string.

## 4. Precision, Date & Quirk Notes

- `lens` preserves insertion order of first-seen `byte_length` per file (`93 x1, 94 x292` for `20110729A-invalid.ach`; `75 x1, 94 x8, 55 x1` for `ppd-debit.ach`).
- `flag` is `"-> "` when `count(lens) > 1` (more than one distinct record length observed in that file) and `"   "` otherwise (`52–55`).
- In the `ppd-debit.ach` `file_control` close-up (`63–77`), `string(fld.value)` renders:
  - exact integer fields as plain digits (`9`, `1`, `23138010`),
  - `Money` fields with minor digits (`1000000.00`, `0.00`),
  - `unknown` (`GbPrint.Missing.UNKNOWN`) as `"unknown"`, followed by `"  (" + fld.why + ")"` when `has(fld, "why")` is true (`reserved: unknown  unknown  (the record ends at byte 55, before this field begins)`).
- Uses `GbPrint.format(fld.get("value"))` to match gBASIC's `string(...)` rendering across `GbNumber`, `Money`, `String`, and `GbPrint.Missing.UNKNOWN`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FT03-R01` | `27–33` | Entry of `main()`. | Loads `finio`, `finio_all`; scans `"tests/finio/foreign/"`; prints header `"record lengths actually seen:"`. | Line 1 of `03_files_the_spec_does_not_permit.out`. |
| `FT03-R02` | `34–37` | `contains(found.unknown, path)` is true. | Skips unknown files (`continue`). | Unknown files omitted from record-length table. |
| `FT03-R03` | `38–51` | Recognised file in `found.files`. | Reads `doc = finio.read_file(reg, path, {})`; tallies `rec.byte_length` into insertion-ordered `lens`; formats each entry as `k + " x" + string(lens[k])` into `shape`. | Per-file length histogram in first-seen order. |
| `FT03-R04` | `52–57` | `count(lens) > 1` vs `<= 1`. | Sets `flag = "-> "` if file has >1 distinct byte length, else `"   "`; prints `flag + file_name(path) + "   " + join(shape, ", ")`. | Lines 2–11 of `03_files_the_spec_does_not_permit.out` (5 files flagged `-> `, 5 unflagged). |
| `FT03-R05` | `58–67` | Read `ppd-debit.ach` and locate `rec.kind = "file_control"`. | Prints blank line; reads `tests/finio/foreign/ppd-debit.ach`; for each record with `rec.kind = "file_control"`, prints header `"ppd-debit.ach, the " + rec.kind + " record: " + string(rec.byte_length) + " bytes where the format says 94"`. | Lines 12–13 of `03_files_the_spec_does_not_permit.out`. |
| `FT03-R06` | `68–75` | Each concept in `keys(rec.fields)` of `file_control`. | Builds `shown = fld.status + "  " + string(fld.value)`. If `has(fld, "why")`, appends `"  (" + fld.why + ")"`. Prints `"  " + concept + ": " + shown`. | Lines 14–21: 7 `ok` fields (`record_type`..`total_credit_amount`) plus `reserved: unknown  unknown  (the record ends at byte 55, before this field begins)`. |
| `FT03-R07` | `78–81` | Closing explanation. | Prints blank line and 3 prose lines explaining Axiom 7 (`unknown` vs blank/zero). | Lines 22–25 of `03_files_the_spec_does_not_permit.out`. |

## 6. External Calls & Error Propagation

- `finio.scan` (`31`) and `finio.read_file` (`38`, `63`) run under default `on error stop`.
- Short records and non-ASCII records are read without raising; missing directory or missing `ppd-debit.ach` raises `Finio.FileException` / `Finio.ReadException`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FT03-V01` | `FT03-R01`–`FT03-R07` | Default corpus `tests/finio/foreign/` and `tests/finio/foreign/ppd-debit.ach`. | Stdout byte-identical to [`examples/finio_tutorial/03_files_the_spec_does_not_permit.out`](../../examples/finio_tutorial/03_files_the_spec_does_not_permit.out), empty stderr, exit 0. |
| `FT03-V02` | `FT03-R04` | Single uniform-length file (`cor-example.ach`, all 94 bytes) vs mixed-length file (`ppd-debit.ach`, 75/94/55 bytes). | Uniform file gets `"   "` prefix; mixed-length file gets `"-> "` prefix. |
| `FT03-V03` | `FT03-R06` | `ppd-debit.ach` `file_control` record (55 bytes). | 7 fields have `status = "ok"` without `why`; `reserved` has `status = "unknown"`, `value = UNKNOWN`, and `why = "the record ends at byte 55, before this field begins"`. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–25`, `60–62` are comments. No dead code, no open questions, no filesystem side effects.
