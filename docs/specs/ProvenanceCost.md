# ProvenanceCost — `examples/finio_lab/provenance_cost.bas`

## 1. Identity
| | |
|---|---|
| Source | `examples/finio_lab/provenance_cost.bas` (216 lines), wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.finio_lab.ProvenanceCost` |
| Role | finio Phase 0 measurement: builds one of three provenance stores over NACHA type-6 records and answers a fixed-stride query workload |
| Callers | none in code; run by hand on `make_nacha.bas` output |
| Callees | builtins `count`, `number`, `read`, `split`, `chr`, `starts_with`, `len`, `append`, `mid`, `trim`, `mod`, `string`, `{file}=` |
| Golden | none tracked. Baselines from `./gbasic`: `java/src/test/resources/baselines/finio_lab/provenance_*.out` |

## 2. Interface
- `program main(args)` (:28). `args[0]` mode (default `per_value`, :29), `args[1]` path (default `nacha.txt`, :30), `args[2]` query count through `number()` (default `1000`, :31). Each only when `count(args)` exceeds its index (:32-40).
- Returns `1` (:69) for an unknown mode and `0` (:105) otherwise. Observed: `./gbasic` exits **0** after `return 1` from `program main` — the value is a return value, not the exit status. Java `run` returns it; `main` ignores it, matching the observed exit status.

## 3. Files
| Path | Mode | Layout | Lines |
|---|---|---|---|
| `args[1]` or `nacha.txt` | `read` whole file, UTF-8 text | LF-separated lines; only lines that start with `6` and have `len >= 94` are used | :43-57 |

## 4. Behaviour
### 4.1 main (:28-106)
1. :42 `layout = _layout()`; :43-44 read the file **before** the mode is checked — an unknown mode with a missing file raises the read error, not `unknown mode`.
2. :45 `lines = split(text, chr(10))` — keeps the empty string after a trailing LF.
3. :48-57 for each line: if `starts_with(ln, "6") and len(ln) >= 94`, append it to `detail` and its start position `pos` to `offsets`. `pos = pos + len(ln) + 1` for every line. Positions count **characters** (`len`), named `byte_offset`; equal to bytes for ASCII files.
4. :59-72 mode dispatch: `per_value` → `_build_per_value`; `per_record` → `_build_per_record`; `on_demand` → `_build_on_demand`; else print `unknown mode: <mode>` and `return 1`. Mode comparison is case-sensitive string `=`.
5. :74-78 prints `MODE`, `RECORDS count(detail)`, `FIELDS 11`, `LOCATIONS records*11`, `BUILT`.
6. :82-102 `q` from 0 while `q < queries`: `r = mod(q*7919, nrec)`, `fidx = mod(q*31, nfld)`; query by mode; `checksum += got.byte_offset`; `answered += 1`.
7. :103-104 `QUERIED answered`, `CHECKSUM checksum`.

### 4.2 Branches and boundaries
| Case | Result (observed) |
|---|---|
| mode `per_value`/`per_record`/`on_demand`, default file of 1000 | identical stdout except `MODE`; `CHECKSUM 47677259` |
| unknown mode | `unknown mode: bogus`, nothing else, return 1 |
| zero detail records, `queries = 0` | header lines with `RECORDS 0`, `LOCATIONS 0`, `QUERIED 0`, `CHECKSUM 0` |
| zero detail records, `queries > 0` | header lines printed, then `mod by zero` raised at :88 |
| missing file | `could not read file: <path> (No such file or directory)` at :44, nothing printed |
| fractional `queries` (e.g. 2.5) | loop runs for q = 0,1,2 (numeric `<`) |

### 4.3 Layout (:111-123)
`record_type 0/1, transaction_code 1/2, receiving_dfi 3/8, check_digit 11/1, account_number 12/17, amount 29/10, individual_id 39/15, individual_name 54/22, discretionary 76/2, addenda_flag 78/1, trace_number 79/15` (offset/length, zero-based).

### 4.4 Stores and queries
| Mode | Build | Query returns |
|---|---|---|
| per_value (:128-162) | one record per field: `{concept, value: trim(raw), sources: [{raw, location: {record, byte_offset: base+offset, byte_length}, format: "nacha", revision: "2021"}], transformations: ["trim"]}`; index `r*nfld + f` | `raw` UNtrimmed, record, byte_offset, byte_length from `sources[0]` |
| per_record (:167-199) | per record `{values: {concept: trim(mid(...))}, location: {record, byte_offset, byte_length: 94}, format, revision}` | `raw` is the **trimmed** value (:195), `byte_offset = record offset + field offset` |
| on_demand (:205-216) | `{lines: detail, offsets}` — nothing per record | `raw = mid(...)` untrimmed, `record = r` |

The checksum sums `byte_offset` only, so all three modes agree; `raw` differs between per_record (trimmed) and the others.

## 5. gBASIC semantics
- Records are ordered; `vals[spec.concept] = ...` (:178) inserts in layout order.
- Arrays are zero-based: `store[(r * nfld) + fidx]` (:157).
- `mid(text, start, length)` is zero-based and clamps; `trim` strips C whitespace.
- `mod(a, 0)` raises `mod by zero`. `mod` result takes the divisor's sign (`mod(-7,3) = 2`); unreachable here (q ≥ 0).
- Values in `store` are copies; no aliasing is observable.

## 6. External calls and errors
| Call | Failure | Message |
|---|---|---|
| `number(args[2])` :39 | non-numeric | `number conversion failed: invalid numeric string` |
| `read` :44 | missing / unreadable | `could not read file: <path> (<reason>)` — Java gives libc's text for a missing file and the JDK's otherwise (R1) |
| `mod` :88 | `nrec = 0` | `mod by zero` |

## 7. Test vectors (observed from `./gbasic`)
| ID | Args | Expect |
|---|---|---|
| PC-V01 | each mode, `nacha_3.txt`, `50` | `provenance_<mode>_3_50.out` |
| PC-V02 | each mode, default 1000-record `nacha.txt`, default queries | `provenance_<mode>_default.out` (`CHECKSUM 47677259`) |
| PC-V03 | `bogus nacha_3.txt` | `unknown mode: bogus`; return 1 |
| PC-V04 | `per_record nacha_0.txt 0` | `provenance_empty_0.out` |
| PC-V05 | `per_record nacha_0.txt 5` | `provenance_empty_5.out` then `mod by zero` |
| PC-V06 | `bogus nofile.txt` | read error, nothing printed |

## 8. Data handling
Inputs are the fabricated `make_nacha.bas` files; no real account data is read or written. Nothing is logged.

## 9. Risks / open questions
- R1: read-error reason text for errors other than a missing file comes from the JDK.
- R2: `q * 7919` uses Java `long` with `Math.multiplyExact`; the source's exact integers would degrade to inexact past 2^63, the Java port raises instead. Unreachable at any realistic query count.
- Time and memory are measured outside the program (source :25-26); the Java port makes no claim about either.
