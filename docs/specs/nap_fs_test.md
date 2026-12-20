# nap_fs_test

## 1. Identity & Role

`examples/nap_fs_test.gb`, wave 0 / files-paths. Probes NAP-10 byte size, modification time, and strict atomic replacement. The native examples suite runs it; it loads no libraries and calls no other program.

## 2. Entry Contract

No arguments, stdin, or shared globals. Prints 17 lines; successful run removes the named files, preserving their parent. Oracle: `examples/nap_fs_test.out` (stdout including final LF).

## 3. Files, Keys & Record Layouts

Under `examples/nap_fs_fixture`: empty.txt, known.txt, binary.bin, large.txt, dest.txt, temp.txt, newdest.txt, name with spaces.txt, greek_pi_π.txt, and greek_pi_π.tmp. The parent is tracked through its README, not created by the program. No keyed storage, record serialization, or database channels.

## 4. Precision, Date & Quirk Notes

UTF-8 byte lengths include NUL bytes; datetime is UTC at whole-second resolution. No absolute timestamps are printed.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Action / observable result |
| --- | --- | --- | --- |
| NF-R01 | `examples/nap_fs_test.gb:8-30` | Each named path exists / does not exist | Delete stale path if present; otherwise skip it. |
| NF-R02 | `examples/nap_fs_test.gb:33-40` | Always | Write empty, hello, a-NUL-b-NUL-c, and 1000 copies of 0123456789; print 0, 5, 5, 10000. |
| NF-R03 | `examples/nap_fs_test.gb:43-44` | After writing known.txt | Print datetime type then whether mtime ≤ now (true in the fixture). |
| NF-R04 | `examples/nap_fs_test.gb:47-52` | Existing destination | Move NEW-CONTENT over OLD; print true, NEW-CONTENT, false, true. |
| NF-R05 | `examples/nap_fs_test.gb:55-58` | Absent destination | Move FRESH to newdest; print true, FRESH, false. |
| NF-R06 | `examples/nap_fs_test.gb:61-67` | Names with spaces or π | Print byte counts 11 and 2; move replacement over π file; print true and replaced. |
| NF-R07 | `examples/nap_fs_test.gb:70-79` | Each named path exists / does not exist | Delete remaining paths, skipping consumed temp sources. |

## 6. External Calls & Error Propagation

Needs `exists/delete/write/read/file_size/file_modified/now/atomic_replace`. No handler. Failed rename does not fall back to copy/delete; errors propagate (`src/eval.c:14843-14904`). A missing fixture parent causes the first write to fail.

## 7. Test-Vector Seed Table

| Vector | Rules | Fixture / trigger | Expected |
| --- | --- | --- | --- |
| NF-V01 | NF-R01–07 | Empty fixture, then all ten paths seeded stale | Golden both times; fixture contains no scratch entries afterwards. |
| NF-V02 | NF-R01–02 | Missing fixture parent | Initial writes fail; no parent is manufactured. |
| NF-V03 | NF-R02–06 | Metadata and rename fixtures | NUL and UTF-8 counted; known fractional mtime truncated; missing source leaves old destination unchanged. |

## 8. Open Questions, Dead Code & Risks

Lines 1–6 are commentary, not additional behavior. Cross-device behavior and durability are not exercised by this example.
