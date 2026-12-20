# 05_sending_one_back

## 1. Identity & Role

- **Source:** [`examples/finio_tutorial/05_sending_one_back.bas`](../../examples/finio_tutorial/05_sending_one_back.bas) (lines 1–76)
- **Target Java class:** `org.gbasic.migration.examples.finio_tutorial.Example05SendingOneBack`
- **Wave / Batch:** Wave 4 (`wave-4-04-finio-tutorial`), Step 5
- **Domain:** Standalone NACHA round-trip re-emission and single-field editing demonstration (§17): verifies byte-identical re-emission against the original `tests/finio/nacha/payroll.ach`, edits record 2's 22-byte `individual_name` field without mutating the original document, verifies same byte length / different bytes / exactly 1 changed record, and demonstrates caught refusal when passing a 12-byte value for a 22-byte field.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/05_sending_one_back.bas`), `tests/run_finio_tutorial.sh`.
- **Callees:**
  - `stdlib/finio_all.bas` (`finio_all.registry`) → `org.gbasic.migration.stdlib.FinioAll.registry()`
  - `stdlib/finio.bas` (`finio.read_file`) → `org.gbasic.migration.stdlib.Finio.readFile(Registry, Path, Map)`
  - `stdlib/finio_nacha.bas` (`finio_nacha.write_doc`, `finio_nacha.set_field`) → `org.gbasic.migration.stdlib.FinioNacha`
  - Builtins: `read(f)`, `string(...)`, `byte_count(...)`, `count(...)`, `on error goto next`, `error`, `error.message`, `error.clear()`, `on error stop`

## 2. Entry Contract

- `program main()` (`18–76`) takes no CLI arguments, reads no stdin, writes 12 lines to stdout, writes nothing to stderr, and exits 0.
- Reads `tests/finio/nacha/payroll.ach` (`24–28`) relative to working directory.
- No global state, no files written or modified on disk.

## 3. Files, Keys & Record Layouts

- **Input file:** `tests/finio/nacha/payroll.ach` (`24`), 13,300 bytes.
- **In-memory records:**
  - `original` (`26`): raw bytes of `tests/finio/nacha/payroll.ach` (`Finio.Raw`).
  - `doc` (`28`): `Finio.Document` parsed from `path`; `doc.records[2]` is an `entry_detail` record with `fields.individual_name` (`raw = "ALICE MERCER          "`, 22 bytes).
  - `same` (`31`): result map `{ text: Finio.Raw, loss: List }` from `finio_nacha.write_doc(doc)`.
  - `fixed` (`40–41`): new `Finio.Document` returned by `finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER-OKONJO   ")` — **must not mutate `doc`** (gBASIC value semantics).
  - `out` (`47`): result map `{ text: Finio.Raw, loss: List }` from `finio_nacha.write_doc(fixed)`.

## 4. Precision, Date & Quirk Notes

- **Value semantics of `finio_nacha.set_field` (critical upstream parity fix):** In native gBASIC (`stdlib/finio_nacha.bas:1066-1069`), `updated = doc` creates a copy-on-write value copy, so mutating `updated.records[record_index]` leaves the caller's `doc` completely unchanged. The loop at lines `56–64` compares `doc.records[i].raw != fixed.records[i].raw` to prove BOTH that exactly 1 record changed AND that `doc` was not mutated. `FinioNacha.setField` must return a new `Finio.Document` with a copied records list, copied target record map, and copied fields map so `doc` stays untouched.
- Byte equality (`same.text = original`, `out.text != original`, `doc.records[i].raw != fixed.records[i].raw`) compares raw byte sequences (`Finio.Raw.equals`), and `byte_count(...)` measures exact byte length (`Finio.Raw.bytes().length`).
- `after.raw` is a `Finio.Raw` (22 bytes `"ALICE MERCER-OKONJO   "`); `after.value` is the trimmed string `"ALICE MERCER-OKONJO"`.
- Lines `68–75` use `on error goto next` / `if error then ... error.clear() end if` / `on error stop` to catch the width-mismatch refusal from `finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER")` and print `error.message`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FT05-R01` | `19–28` | Entry of `main()`. | Loads `finio`, `finio_all`, `finio_nacha`; builds `reg`; reads raw bytes `original` from `"tests/finio/nacha/payroll.ach"`; parses `doc = finio.read_file(reg, path, {})`. | `original` (13,300 bytes) and `doc` loaded. |
| `FT05-R02` | `31–34` | Unchanged re-emission check. | `same = finio_nacha.write_doc(doc)`; compares `same.text = original` byte-for-byte. | Line 1 (`read and re-emitted unchanged: byte-identical to the file that arrived: true`) + blank line. |
| `FT05-R03` | `37–45` | Read before-field, apply valid 22-byte `set_field`, read after-field. | Reads `before = doc.records[2].fields.individual_name`; calls `fixed = finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER-OKONJO   ")`; reads `after = fixed.records[2].fields.individual_name`. | Lines 3–6: before `[ALICE MERCER          ]`, after `[ALICE MERCER-OKONJO   ]`, value `ALICE MERCER-OKONJO`, blank line. |
| `FT05-R04` | `47–51` | Re-emit edited document and compare length and bytes against `original`. | `out = finio_nacha.write_doc(fixed)`; checks `byte_count(out.text) = byte_count(original)` (`true`) and `out.text != original` (`true`). | Lines 7–8 (`the emitted file is the same length: true`, `and differs from the original:       true`). |
| `FT05-R05` | `56–65` | Record-by-record diff loop `0 <= i < count(doc.records)`. | Counts indices where `doc.records[i].raw != fixed.records[i].raw`. Because `doc` is unmutated and only record 2 changed, `changed = 1`. | Lines 9–10 (`records that changed:                1` + blank line). |
| `FT05-R06` | `68–75` | Width-mismatch refusal under `on error goto next`. | Calls `finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER")` (12 bytes for 22-byte field). Catches the error, prints header and `error.message`, clears error state, restores `on error stop`. | Lines 11–12 (`a 12-byte value for a 22-byte field:`, `  finio_nacha.set_field: 'individual_name' is 22 bytes and the value given is 12 -- pad or refuse, never truncate`). |

## 6. External Calls & Error Propagation

- `read(f)`, `finio.read_file`, `finio_nacha.write_doc`, and the first `finio_nacha.set_field` (`40`) run under default `on error stop`.
- The second `finio_nacha.set_field` (`69`) runs under `on error goto next` (`68`), catches the width-mismatch error (`IllegalArgumentException` / `GbRuntimeException`), prints its exact message (`72`), clears the error (`73`), and restores `on error stop` (`75`).

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FT05-V01` | `FT05-R01`–`FT05-R06` | Default `tests/finio/nacha/payroll.ach`. | Stdout byte-identical to [`examples/finio_tutorial/05_sending_one_back.out`](../../examples/finio_tutorial/05_sending_one_back.out), empty stderr, exit 0. |
| `FT05-V02` | `FT05-R02` | Re-emitted `same.text` vs raw bytes of `tests/finio/nacha/payroll.ach`. | Exact byte-for-byte array equality (`Arrays.equals`). |
| `FT05-V03` | `FT05-R03`, `FT05-R04`, `FT05-R05` | `doc` vs `fixed` after `setField(doc, 2, "individual_name", "ALICE MERCER-OKONJO   ")`. | `doc` is completely unmutated (`doc.records[2].fields.individual_name.raw == "ALICE MERCER          "` and `writeDoc(doc)` still equals `original`); only index 2 differs between `doc` and `fixed`; `out.text` has same byte count (13,300) and differs only in the 22-byte name slice of record 2. |
| `FT05-V04` | `FT05-R06` | `setField` with 12-byte string `"ALICE MERCER"` (too short) and 23-byte string (too long) for 22-byte `individual_name`. | Both refused with exact `finio_nacha.set_field` message and `doc` untouched. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–17`, `30`, `36`, `53–55`, `67` are comments. No dead code, no open questions, no filesystem side effects.
- **Resolved upstream risk:** Wave 1's `FinioNacha.setField` mutated `doc` in place; fixing it to copy the records list, target record map, and target fields map restores gBASIC value semantics required by `FT05-R05` and `tests/run_finio_tutorial.sh`.
