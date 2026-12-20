# path_builtins_test

## 1. Identity & Role

`examples/path_builtins_test.bas`, wave 0 / files-paths. Self-checks filesystem queries and listing argument types using 18 verdicts. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. Prints one line per check, then a blank line and totals; mismatches are reported but do not set an explicit failing exit status. Oracle: `examples/path_builtins_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

Creates `examples/tmp_pathprobe/sub` and `note.txt` (bytes hi); a prior probe folder is recursively cleared. Reads tracked `examples/money_cookbook` and probes a system null device. Listing records contain name, path, type, size, modified, relative. No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

Missing paths return the unknown value. Canonical paths are absolute with forward slashes; the real absolute path is not printed on success. List equality is deep, not just count equality.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| PB-R01 | `examples/path_builtins_test.bas:12-21` | Checks equal / not equal | Print ok + label and return true, or MISMATCH with formatted expected/actual and return false. |
| PB-R02 | `examples/path_builtins_test.bas:25-34` | Existing probe folder / absent or other type | Delete tree only for a folder; create probe and sub, write note. Existing non-folder is not erased; mkdir then fails. |
| PB-R03 | `examples/path_builtins_test.bas:37-46` | Probe file, folder, missing path, device | Compare file/folder/unknown; if /dev/null is unknown, use NUL; expect other. |
| PB-R04 | `examples/path_builtins_test.bas:49-66` | Existing and missing canonical paths | Check .., ., absolute shape, basename, missing leaf/ancestor and out-and-back equality. |
| PB-R05 | `examples/path_builtins_test.bas:68-71` | After path checks | Delete note, sub, probe in order; assert missing afterwards. |
| PB-R06 | `examples/path_builtins_test.bas:78-87` | List via dir reference and string | Compare list, files and folders arrays pairwise; require list count greater than zero. |
| PB-R07 | `examples/path_builtins_test.bas:92-100` | Number and file reference supplied to list | Resume after each refused call, compare exact error.message, clear error, restore stop. |
| PB-R08 | `examples/path_builtins_test.bas:102-110` | Each true / false verdict | Increment bad only on false; print blank line, count and bad (18 and 0 for tracked inputs). |

## 6. External Calls & Error Propagation

Uses path/file/directory builtins including `file_type`, `real_path`, `list/files/folders` and local `check`. Only the two deliberate wrong-type calls are guarded; a nonexistent listing root raises rather than counting as empty (`src/eval.c:16640-16765`).

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| PB-V01 | PB-R01–08 | Clean probe and nonempty listing | Golden; probe removed. |
| PB-V02 | PB-R02 | Stale probe with nested file, then separately a regular file obstruction | Stale tree gets removed; obstruction is preserved and causes failure. |
| PB-V03 | PB-R01, PB-R06–08 | Empty listing | Exactly one MISMATCH (nonempty check), checks: 18, mismatches: 1. |
| PB-V04 | PB-R03 | Null-device candidate absent | Try fallback NUL; classify device as other when present. |
| PB-V05 | PB-R04, PB-R06–07 | Symlink and missing listing; invalid types | Resolve live link; reject missing directory listings and type misuse. |

## 8. Open Questions, Dead Code & Risks

Comment at lines 23–24 reflects old exists behavior; current builtin accepts directory references, but this program uses file_type. A probe symlink must not be followed by recursive deletion.
