# lock_cleanup_test

## 1. Identity & Role

`examples/lock_cleanup_test.gb`, wave 0 / files-paths. Exercises cleanup of a bare file lock at program exit. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. Prints one line; no explicit exit status or return value. Oracle: `examples/lock_cleanup_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

`examples/tmp_lock_cleanup_test.txt` is a file reference. Lock acquisition may create an empty file but does not truncate existing bytes; it is not unlinked at exit. No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

This is an exclusive, advisory lock; releasing the lock is distinct from deleting the file.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| LC-R01 | `examples/lock_cleanup_test.gb:1,3` | Always | Bind the relative file reference and attempt to acquire the lock; a missing leaf is created. |
| LC-R02 | `examples/lock_cleanup_test.gb:4` | Even if lock returned false | Print `locked`. |
| LC-R03 | `examples/lock_cleanup_test.gb:4 (program exit)` | Lock was acquired | Release the lock at program exit and preserve the file. |

## 6. External Calls & Error Propagation

The bare `lock` reports OS acquisition failure to stderr and answers false, which is ignored. Native release is registered at exit (`src/eval.c:8458-8509`).

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| LC-V01 | LC-R01–03 | Existing examples directory; absent leaf | Golden stdout, empty file retained, lock reacquirable. |
| LC-V02 | LC-R01–03 | Existing file with bytes | Bytes unchanged; lock reacquirable. |
| LC-V03 | LC-R01–02 | Missing parent | Lock diagnostic; stdout still golden; no file. |

## 8. Open Questions, Dead Code & Risks

No dead code. Java advisory locking is tested between Java processes; it is not the same POSIX lock namespace as native `flock`.
