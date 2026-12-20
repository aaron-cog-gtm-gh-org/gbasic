# filetree_test

## 1. Identity & Role

`examples/filetree_test.bas` · Wave 1 · CLI directory-tree walkthrough using persist and filetree (8–9).

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

Default root /tmp/gbasic_filetree_example; mkdir src/inner; atomically write single UTF-8 bytes to a.txt, src/b.txt, src/inner/c.txt. Existing entries are retained, fixture files replaced; no cleanup.

## 4. Precision, Date & Quirk Notes

Depth is zero-based; each listing adds two leading spaces plus two per depth.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/filetree_test.bas:11–15` | Always | Ensure nested directory then atomically write a, b, c at the respective paths. | Three files and no stdout yet. |
| R02 | `examples/filetree_test.bas:17–20` | No expanded paths | Scan then flatten; print kind and name for every row. | On fresh fixture: src dir then a.txt file. |
| R03 | `examples/filetree_test.bas:22–25` | Only root/src expanded | Scan then flatten; print every row in tree order. | src, nested inner directory and b.txt file, then a.txt; c.txt is not visible. |
| R04 | `examples/filetree_test.bas:27` | No expanded paths | Re-scan with empty expansion and obtain visible_count. | 2 on fresh fixture. |

## 6. External Calls & Error Propagation

Persist.ensureDir/writeTextAtomic build fixture; Filetree.scan/flatten/visibleCount render it. No source try/catch; an I/O error during setup is fatal.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Always; literals in rule | Three files and no stdout yet. |
| V02 | R02 | No expanded paths; literals in rule | On fresh fixture: src dir then a.txt file. |
| V03 | R03 | Only root/src expanded; literals in rule | src, nested inner directory and b.txt file, then a.txt; c.txt is not visible. |
| V04 | R04 | No expanded paths; literals in rule | 2 on fresh fixture. |

## 8. Open Questions, Dead Code & Risks

Extra pre-existing files may change output. Isolate golden tests at an injected root rather than deleting the default fixed directory. See `examples/filetree_test.out`.
