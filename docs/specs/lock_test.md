# lock_test

## 1. Identity & Role

`examples/lock_test.gb`, wave 0 / files-paths. Exercises writes inside a scoped file lock and reading after release. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. At success prints the file contents and one extra LF from print. Oracle: `examples/lock_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

`examples/tmp_lock_test.txt` is file-typed; body overwrites then appends plain UTF-8. The file remains after the example exits. No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

The scoped lock is released before the trailing read. Both written literals end in LF.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| LT-R01 | `examples/lock_test.gb:1-3` | Always | Attempt an exclusive lock on the file; if acquisition fails skip the body. |
| LT-R02 | `examples/lock_test.gb:4-6` | Acquired | Replace contents with `locked write\n` then append `still locked\n`; release on scope exit. |
| LT-R03 | `examples/lock_test.gb:8` | After the block | Read whole file and print it; successful stdout ends with a blank line. |

## 6. External Calls & Error Propagation

Uses `with lock`, `write`, `append`, and `read`. Failed acquisition reports to stderr, skips the body and resumes at read (`src/eval.c:56269-56304`); uncaught read/write failure terminates.

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| LT-V01 | LT-R01–03 | Fresh file and preexisting stale bytes | Golden stdout and exactly two LF-terminated lines persisted; lock reacquirable. |
| LT-V02 | LT-R01, LT-R03 | Missing parent | Body skipped, diagnostic, read fails with no file. |

## 8. Open Questions, Dead Code & Risks

No dead code. The source suite, not the program, deletes the scratch file.
