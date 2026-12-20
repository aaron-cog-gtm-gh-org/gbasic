# ExploratoryWatcherOrdering — `examples/scratch/exploratory_watcher_ordering.bas`

## 1. Identity
| | |
|---|---|
| Source | 27 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.scratch.ExploratoryWatcherOrdering` |
| Role | Probe of `watch` ordering: declaration runs, change-driven runs, cascades, and `without watchers` |
| Callers / callees | none / `watch`, `without watchers`, `string`, `print` |
| Golden | none tracked; baseline from `./gbasic` (`baselines/scratch/exploratory_watcher_ordering.out`) |

## 2. Interface
Top-level script, no arguments; globals `a = 0` (:1), `b = 0` (:2).

## 3. Files
None.

## 4. Behaviour (observed order)
| Step | Line | Effect | Output |
|---|---|---|---|
| 1 | :4-7 | declare A1 on `a`; it runs once now; sets `b = a*10 = 0` (unchanged → no B) | `A1 a=0 b=0` |
| 2 | :9-11 | declare A2 on `a`; runs once | `A2 a=0 b=0` |
| 3 | :13-15 | declare B on `b`; runs once | `B b=0` |
| 4 | :17 | | `mutate a` |
| 5 | :18 `a = 1` | queue A1, A2 (declaration order); run A1 → `b = 10` queues B **behind** A2 | `A1 a=1 b=0`, `A2 a=1 b=10`, `B b=10` |
| 6 | :20-23 | `without watchers`: `a = 2`, `b = 20`; no watcher runs | — |
| 7 | :25 | | `after suppression a=2 b=20` |
| 8 | :27 `a = 3` | as step 5 with `b = 30` | `A1 a=3 b=20`, `A2 a=3 b=30`, `B b=30` |

Rules derived: (1) a watch body runs once when declared; (2) an assignment that changes a watched variable queues all its watchers in declaration order; (3) an assignment of the same value queues none (observed: `a = 0` after declaration prints nothing); (4) assignments made inside a running watcher queue behind the current round (FIFO), they do not pre-empt it; (5) inside `without watchers` nothing is queued and the suppression ends with the block, even if it raises.

## 5. gBASIC semantics
Globals `a`, `b` are numbers (exact integers); `b = a * 10` is exact. `string(n)` renders `0`, `10`.

## 6. Errors
None on this input.

## 7. Test vectors
| ID | Case | Expect |
|---|---|---|
| EWO-V01 | program | 11-line baseline |
| EWO-R02 | same-value assignment; `a = 5` cascade; `a = 5` again | observed from `./gbasic`: `A1 a=0 b=0`, `B b=0`, (nothing), `A1 a=5 b=0`, `B b=50`, (nothing) |
| EWO-R03 | raise inside `without` | suppression released |

## 8. Risks
- Whether a watcher already queued is queued again by a second change in the same round was not observed; the Java queue adds it again.
- Watchers in Java are explicit (`Watched.set`), not language-level; only the two variables this program watches go through it.
