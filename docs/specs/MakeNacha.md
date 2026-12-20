# MakeNacha — `examples/finio_lab/make_nacha.bas`

## 1. Identity
| | |
|---|---|
| Source | `examples/finio_lab/make_nacha.bas` (81 lines), wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.finio_lab.MakeNacha` |
| Role | Writes a NACHA-shaped fixed-width file of fabricated type-6 entry details, the input of `provenance_cost.bas` (docs/financial_adapters_design.md §21) |
| Callers | none in code; run by hand before `provenance_cost.bas` |
| Callees | builtins only: `count`, `number`, `append`, `repeat`, `string`, `join`, `chr`, `len`, `left`, `right`, `write`, `{file}=` |
| Golden | none tracked. Baselines captured from `./gbasic` on the unchanged source: `java/src/test/resources/baselines/finio_lab/` |

## 2. Interface
- `program main(args)` (:22). `args` is the zero-based array of command-line strings after the program path.
- `args[0]` (optional, :24-26): record count, through `number()`; default `1000` (:23). Not validated: a fraction, a negative or zero is accepted (see §4.2).
- `args[1]` (optional, :40-42): output path; default `nacha.txt` (:39), relative to the working directory.
- No globals, no return value; exit status 0 unless a builtin raises.

## 3. Files
| Path | Mode | Layout | Lines |
|---|---|---|---|
| `args[1]` or `nacha.txt` | `write` — create or truncate, whole file | 94-character lines joined by LF, one trailing LF | :39-43 |

Record order (:30-38): file header (type 1), batch header (type 5), `n` entry details (type 6), batch control (type 8), file control (type 9).

## 4. Behaviour
### 4.1 main (:22-45)
1. :23-26 `n = 1000`; if `count(args) > 0`, `n = number(args[0])`. `number` raises `number conversion failed: invalid numeric string` on non-numeric text **before any file is written**.
2. :27 `out = ""` — dead (never read).
3. :30 header: `_pad("101 021000021 1234567890" + _now_stamp(), 94)`; the 24 + 46 = 70 characters are padded to 94.
4. :31 batch header: `"5220ACME PAYROLL" + 24 spaces + "1234567890PPDPAYROLL"`, padded to 94.
5. :32-36 `i = 0; while i < n` append `_entry(i)`; `i = i + 1`. The test is numeric `<` against `n` as given.
6. :37 control: `"82200000" + _right(string(n), 6, "0")` padded to 94 — `string(n)` is n as the program read it (`2.5` stays `2.5`).
7. :38 trailer `"9999999"` padded to 94.
8. :39-42 path selection; :43 `write(f, join(lines, LF) + LF)`.
9. :44 prints `records <string(n)> bytes <len(join(lines, LF)) + 1>` — `len` counts characters; every character is ASCII so it equals the byte count of the file.

### 4.2 Branch/boundary table
| Input | Detail records | Control field | stdout |
|---|---|---|---|
| none | 1000 | `001000` | `records 1000 bytes 95380` |
| `3` | 3 | `000003` | `records 3 bytes 665` |
| `0` | 0 | `000000` | `records 0 bytes 380` |
| `2.5` | 3 (0,1,2 < 2.5) | `0002.5` | `records 2.5 bytes 665` |
| negative | 0 | e.g. `0000-1` | `records -1 bytes 380` |
| `abc` | — raises at :25 | — | nothing; no file |

### 4.3 `_entry(i)` (:47-63) — 11 fields, 94 characters
| Field | Width | Value | Line |
|---|---|---|---|
| record type | 1 | `6` | :51 |
| transaction code | 2 | `22` | :52 |
| receiving DFI | 8 | `02100002` | :53 |
| check digit | 1 | `1` | :54 |
| account | 17 | `_pad("ACCT" + _right(string(i), 9, "0"), 17)` | :55 |
| amount (cents) | 10 | `_right(string(125000 + i*37), 10, "0")` | :56 |
| individual id | 15 | `_pad("EMP" + _right(string(i), 8, "0"), 15)` | :57 |
| individual name | 22 | `_pad("EMPLOYEE " + _right(string(i), 6, "0"), 22)` | :58 |
| discretionary | 2 | two spaces | :59 |
| addenda flag | 1 | `0` | :60 |
| trace | 15 | `"021000021" + _right(string(i + 1), 6, "0")` | :61 |

`125000 + i*37` is exact integer arithmetic (`i` is an exact integer); no money type is involved.

### 4.4 Helpers
- `_pad(s, width)` (:65-70): `len(s) >= width` → `left(s, width)` (cut); else right-fill with spaces.
- `_right(s, width, fill)` (:72-77): `len(s) >= width` → `right(s, width)` (keeps the LAST `width` characters — an over-long number loses its high digits); else left-fill with `fill`.
- `_now_stamp()` (:79-81): 46 zeros, fixed so the file is deterministic.

## 5. gBASIC semantics
- `args` is zero-based (`args[0]` is the first argument).
- `len/left/right/repeat` count codepoints; all generated text is ASCII.
- `lines` is a local array built by `append`; no aliasing.
- `{file}=` makes a file value; a relative path resolves against the process working directory (Java: `run(args, workingDirectory)`).

## 6. External calls and errors
| Call | Failure | Message |
|---|---|---|
| `number(args[0])` :25 | non-numeric | `number conversion failed: invalid numeric string` |
| `write` :43 | directory missing, no permission | interpreter's write error; Java raises `GbError("could not write file: <path> (<reason>)")` — the reason text is the JDK's, not libc's (open risk R1) |

## 7. Test vectors (all observed from `./gbasic`)
| ID | Args | Expect |
|---|---|---|
| MN-V01 | `3 n.txt` | stdout `make_nacha_3.out`; file bytes = `nacha_3.txt` |
| MN-V02 | (none) | stdout `records 1000 bytes 95380`; SHA-256 of `nacha.txt` = `nacha_default.sha256` |
| MN-V03 | `0 z.txt` | `records 0 bytes 380`; file = `nacha_0.txt` |
| MN-V04 | `2.5 f.txt` | `records 2.5 bytes 665`; file = `nacha_2_5.txt` (3 details, control `0002.5`) |
| MN-V05 | `abc x.txt` | raises before printing; no file |
| MN-V06 | `1 missing/dir/x.txt` | raises on write |

## 8. Data handling
Fabricated content (source :18-20). `021000021` is a published routing-number shape used as fixture text; account values are `ACCT000000000…`; names are `EMPLOYEE nnnnnn`. No real customer data.

## 9. Risks / open questions
- R1: the write-failure message text differs from the interpreter's (libc `strerror`). The program never traps it, so only the message differs.
- :27 `out` is dead code; not ported.
