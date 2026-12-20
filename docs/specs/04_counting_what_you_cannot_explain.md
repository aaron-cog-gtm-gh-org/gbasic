# 04_counting_what_you_cannot_explain

## 1. Identity & Role

- **Source:** [`examples/finio_tutorial/04_counting_what_you_cannot_explain.bas`](../../examples/finio_tutorial/04_counting_what_you_cannot_explain.bas) (lines 1–75)
- **Target Java class:** `org.gbasic.migration.examples.finio_tutorial.Example04CountingWhatYouCannotExplain`
- **Wave / Batch:** Wave 4 (`wave-4-04-finio-tutorial`), Step 4
- **Domain:** Standalone format-drift observation and review-queue demonstration (§13): filters validation issues from `tests/finio/foreign/` down to the three "unexplained by adapter" codes (`unknown_transaction_code`, `unsupported_batch_kind`, `non_ascii`), records bounded token-and-location observations in `finio_watch`, prints observations for `aba.nacha`, and ranks the review queue as of `"2027-10-01"`.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/04_counting_what_you_cannot_explain.bas`), `tests/run_finio_tutorial.sh`.
- **Callees:**
  - `stdlib/finio_all.bas` (`finio_all.registry`, `finio_all.adapters`) → `org.gbasic.migration.stdlib.FinioAll`
  - `stdlib/finio.bas` (`finio.scan`, `finio.read_file`, `finio.validate`) → `org.gbasic.migration.stdlib.Finio`
  - `stdlib/finio_registry.bas` (`finio_registry.all`) → `org.gbasic.migration.stdlib.FinioRegistry.all(List<?>)`
  - `stdlib/finio_watch.bas` (`finio_watch.observe`, `finio_watch.observations_for`, `finio_watch.review_queue`) → `org.gbasic.migration.stdlib.FinioWatch`
  - Builtins: `contains(...)`, `string(...)`, `file_name(...)`, `join(...)`

## 2. Entry Contract

- `program main()` (`16–75`) takes no CLI arguments, reads no stdin, writes 13 lines to stdout, writes nothing to stderr, and exits 0.
- Fixed dates: `today = "2026-09-16"` (`24`) for observation recording; `"2027-10-01"` (`65`) for future review-queue ranking (deterministic, no wall-clock dependency).
- Requires `tests/finio/foreign/` relative to working directory (`23`).
- No global state, no file writes.

## 3. Files, Keys & Record Layouts

- **Input directory:** `tests/finio/foreign/` (`23`), 10 recognised ACH files.
- **In-memory records:**
  - `unexplained` (`28`): 3-element list `["unknown_transaction_code", "unsupported_batch_kind", "non_ascii"]`.
  - `log` (`30–50`): immutable map returned by `finio_watch.observe` keyed by `adapter/revision/kind/detail`, storing `{ adapter, revision, kind, detail, first_seen, last_seen, occurrences, where }`.
  - Observation input record (`43–47`): `{ adapter: doc.adapter, revision: string(doc.revision), kind: kind, detail: i.code + " " + string(i.found), where: file_name(path), seen: today }`.
  - `entries` (`63`): full registry entry list returned by `finio_registry.all(finio_all.adapters())`.
  - Review queue entry `q` (`65–70`): `{ id, due, priority, observation_kinds, occurrences, rank, why }`.

## 4. Precision, Date & Quirk Notes

- `doc.revision` (`43`) for NACHA is `"unresolved"` (or `unknown` rendered via `GbPrint.format(...)`); `i.found` (`45`) may be a string (`"280"`, `"81"`, `"82"`) or exact integer (`95`), formatted via `GbPrint.format(...)`.
- `finio_watch.observe` enforces a 64-byte maximum on `detail` (refusing customer record content). All four corpus observations are well under 64 bytes (`unsupported_batch_kind 280`, `unknown_transaction_code 81`, `unknown_transaction_code 82`, `non_ascii 95`).
- `q.occurrences > 0` (`66`) filters the review queue to adapters with at least one recorded observation (`aba.nacha` with `rank 6`: base `2 + 4` distinct observation kinds).
- All dates (`"2026-09-16"`, `"2027-10-01"`) are ISO `YYYY-MM-DD` strings compared lexicographically inside `finio_watch`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `FT04-R01` | `17–30` | Entry of `main()`. | Loads `finio`, `finio_all`, `finio_registry`, `finio_watch`; builds `reg`, scans `"tests/finio/foreign/"`, sets `today = "2026-09-16"`, `unexplained = [...]`, `log = {}`. | Initialized empty observation log. |
| `FT04-R02` | `31–34` | `contains(found.unknown, path)` is true. | Skips unknown files (`continue`). | Non-payment files ignored. |
| `FT04-R03` | `35–49` | Issue `i` from `finio.validate(reg, doc)` has `i.code` in `unexplained`. | Maps `kind = "unexpected_length"` when `i.code = "non_ascii"`, else `kind = "unknown_code"`. Calls `log = finio_watch.observe(log, { adapter, revision, kind, detail: i.code + " " + string(i.found), where: file_name(path), seen: today })`. | 4 observations accumulated in `log` (`unsupported_batch_kind 280`, `unknown_transaction_code 81`, `unknown_transaction_code 82` from `adv.ach`; `non_ascii 95` from `extended-ascii.ach`). |
| `FT04-R04` | `37` (false branch) | Issue `i.code` is NOT in `unexplained` (e.g. `record_length`, `blocking`, `file_batch_count`). | Ignored; not added to `log`. | Arithmetic/length issues excluded from drift log. |
| `FT04-R05` | `52–57` | Print observations for `"aba.nacha"`. | Prints header, then for each `o` in `finio_watch.observations_for(log, "aba.nacha")` prints `"  " + o.detail + "   seen " + string(o.occurrences) + "x in " + join(o.where, ", ")`, then blank line. | Lines 1–6 of `04_counting_what_you_cannot_explain.out`. |
| `FT04-R06` | `63–70` | Rank review queue at `"2027-10-01"` and filter `q.occurrences > 0`. | Builds `entries = finio_registry.all(finio_all.adapters())`, iterates `finio_watch.review_queue(entries, log, "2027-10-01")`; for each `q` with `q.occurrences > 0`, prints `"  " + q.id + "  rank " + string(q.rank)` and `"    " + q.why`. Entries with `q.occurrences == 0` are omitted. | Lines 7–9 (`aba.nacha  rank 6`, `review is due, and 4 kind(s) of thing this adapter could not explain have been seen 4 time(s)`). |
| `FT04-R07` | `71–74` | Closing explanation. | Prints blank line and 3 prose lines stating nothing modifies an adapter. | Lines 10–13 of `04_counting_what_you_cannot_explain.out`. |

## 6. External Calls & Error Propagation

- Calls `finio.scan`, `finio.read_file`, `finio.validate`, `finio_watch.observe`, `finio_watch.observations_for`, `finio_registry.all`, `finio_watch.review_queue` under default `on error stop`.
- `finio_watch.observe` raises a `GbError` (code 2000, `stdlib/finio_watch.bas:163:9`) if `detail` exceeds 64 UTF-8 bytes or required observation fields are invalid.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `FT04-V01` | `FT04-R01`–`FT04-R07` | Default corpus `tests/finio/foreign/`, `today = "2026-09-16"`, review date `"2027-10-01"`. | Stdout byte-identical to [`examples/finio_tutorial/04_counting_what_you_cannot_explain.out`](../../examples/finio_tutorial/04_counting_what_you_cannot_explain.out), empty stderr, exit 0. |
| `FT04-V02` | `FT04-R03`, `FT04-R04`, `FT04-R06` | Temp directory with only clean ACH (`cor-example.ach`). | No observations printed under `aba.nacha`; no review-queue rows printed (since `occurrences == 0` for all adapters). |
| `FT04-V03` | `FT04-R03` (refusal boundary) | `finio_watch.observe` called with a 65-byte `detail`. | Refused with `GbError` (code 2000, `stdlib/finio_watch.bas:163:9`) citing the 64-byte token limit. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–15`, `26–27`, `59–62` are comments. No dead code, no open questions, no filesystem side effects.
