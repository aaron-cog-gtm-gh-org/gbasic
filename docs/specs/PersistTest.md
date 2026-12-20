# PersistTest

## 1. Identity & Role

Wave `wave-1-13-ownership` (wave 1); `program main(args)` in `examples/persist_test.bas:7-34`; Java target `org.gbasic.migration.examples.PersistTest`. Demonstrates `stdlib/persist.bas`: creates a home directory, writes JSON atomically, reads back loaded / missing / corrupt states, and round-trips raw text atomically. Callees: `persist.ensure_dir`, `persist.write_atomic`, `persist.read_status`, `persist.write_text_atomic` (spec `docs/specs/persist.md`; Java `org.gbasic.migration.stdlib.Persist`), builtins `write`, `read`, file modifier `{file}`.

## 2. Entry Contract

- `args`: bound, never read.
- `home` is the literal `/tmp/gbasic_persist_example` (`:10`). Java `run(String home, out, err)` makes it injectable for tests; `main` uses the literal.
- Exit 0 on completion; 1 with one `runtime error at …` line on stderr on any raised filesystem error (stdout lines already printed stay printed).

## 3. Files, Keys & Record Layouts

All under `home`:

| File | Op | Lines | Content |
|---|---|---|---|
| `home/` | `make_dir(path, {parents: true})` | `:11`, `stdlib/persist.bas:43-46` | created with parents; existing directory left alone |
| `settings.json.tmp` → `settings.json` | write then atomic rename | `:13`, `stdlib/persist.bas:51-62` | `{"schema_version":1,"theme":"dark","recent":10}` (strict JSON, key order preserved) |
| `absent.json` | `exists` only | `:18` | never created |
| `broken.json` | plain `write` | `:22-23` | `{ this is not json ]` (no newline) |
| `notes.txt.tmp` → `notes.txt` | write then atomic rename | `:28`, `stdlib/persist.bas:70-76` | `line one\n` |
| `notes.txt` | `read` | `:29-32` | compared to `"line one\n"` |

`read_status` returns `{status, value, message}` with status `missing` (no path), `corrupt` (unreadable or undecodable; message says why), `loaded` (decoded value) (`stdlib/persist.bas:100-136`). Stdout pinned by `examples/persist_test.out` (4 lines).

## 4. Precision, Date & Quirk Notes

`schema_version`/`recent` are exact integers; JSON decode returns exact integers, displayed `10`. `"…" + st.value.recent` and `"…" + (bool)` concatenate canonical text (`true`). No dates or money. A rerun overwrites existing files (atomic rename replaces; plain write truncates).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| PT-R01 | `:11` | home absent or a directory | `ensure_dir` | none |
| PT-R02 | `:13` | — | write JSON atomically | `settings.json` replaced |
| PT-R03 | `:14-15` | file decodes | status `loaded` | `loaded status=loaded theme=dark recent=10` |
| PT-R04 | `:18-19` | `absent.json` does not exist | status `missing` | `absent status=missing` (if a directory sits there: `corrupt`) |
| PT-R05 | `:22-23` | — | plain write of malformed JSON | `broken.json` |
| PT-R06 | `:24-25` | decode fails | status `corrupt`, non-empty message | `corrupt status=corrupt reported=true` |
| PT-R07 | `:28` | — | write text atomically | `notes.txt` |
| PT-R08 | `:29-33` | read back equals literal | — | `text roundtrip=true` |
| PT-E01 | `:11`, `stdlib/persist.bas:44` | home is a file / parent not writable | `make_dir` raises | `runtime error at examples/../stdlib/persist.bas:44:9: could not create directory: HOME exists and is not a directory` or `… (Permission denied)`; exit 1 |
| PT-E02 | `:13`, `stdlib/persist.bas:61` | `settings.json` is a directory | rename fails | `…persist.bas:61:9: could not atomically replace file: HOME/settings.json.tmp -> HOME/settings.json (Is a directory)`; exit 1 |
| PT-E03 | `:23` | `broken.json` is a directory | `write` raises | after two stdout lines: `runtime error at examples/persist_test.bas:23:3: could not write file: HOME/broken.json (Is a directory)`; exit 1 |
| PT-E04 | `:28`, `stdlib/persist.bas:73` | `notes.txt.tmp` is a directory | scratch write fails | after three stdout lines: `…persist.bas:73:9: could not write file: HOME/notes.txt.tmp (Is a directory)`; exit 1 |
| PT-E05 | `:13`, `stdlib/persist.bas:59` | scratch `settings.json.tmp` unwritable | write fails | `…persist.bas:59:9: could not write file: …`; exit 1 |
| PT-E06 | `:32` | `notes.txt` unreadable after write | `read` raises | `…examples/persist_test.bas:32:3: could not read file: …`; exit 1 (race only) |

## 6. External Calls & Error Propagation

No `on error` in the program. `read_status` traps its own read errors and never raises (`stdlib/persist.bas:121-127`). Every other failure propagates to top level: one stderr line, exit 1. `write_atomic`'s non-encodable refusal (`stdlib/persist.bas:52-55`) and `try_decode`'s BOM warning 2132 are unreachable with the program's literal record and self-written files.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
|---|---|---|---|
| PT-V01 | R01-R08 | Literal home | Golden stdout |
| PT-V02 | R01-R08 | Fresh nested home | Golden stdout, empty stderr, exit 0; file contents per §3; no `.tmp` left |
| PT-V03 | R02, R05 | Home with stale `settings.json` and valid `broken.json` | Golden stdout (both overwritten) |
| PT-V04 | E01 | Home is a regular file | Empty stdout; E01 "exists" line; exit 1 |
| PT-V05 | E01 | Parent mode 555 (non-root) | E01 "Permission denied"; exit 1 |
| PT-V06 | E02 | `HOME/settings.json/` directory | E02; exit 1 |
| PT-V07 | E03 | `HOME/broken.json/` directory | 2 stdout lines; E03; exit 1 |
| PT-V08 | E04 | `HOME/notes.txt.tmp/` directory | 3 stdout lines; E04; exit 1 |
| PT-V09 | R04 | `HOME/absent.json/` directory | `absent status=corrupt`; exit 0 |

## 8. Open Questions, Dead Code & Risks

No dead code. E05/E06 need a filesystem race to reach and are not pinned by tests. The native location prefix depends on the program path spelling; Java pins `examples/persist_test.bas` / `examples/../stdlib/persist.bas` (repo-root invocation). The literal home is shared state in `/tmp`; concurrent runs race.
