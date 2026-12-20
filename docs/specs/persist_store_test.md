# persist_store_test

## 1. Identity & Role

`examples/persist_store_test.bas` · Wave 1 · CLI persistence exercise using `stdlib/persist.bas` (35); also called by `tests/run_persist.sh`.

## 2. Entry Contract

`program` receives the CLI argument array. Mode and directory are optional positional values (see below). There is no PRO/5 ENTER, STBL or channel state. On normal completion exit is 0; any printed lines end with LF.

## 3. Files, Keys & Record Layouts

Uses args[0] as mode (default empty) and args[1] as directory (default /tmp/gbasic_stu_store); extra args ignored. It always ensures the directory. Filenames and record fields below are literal; files are retained. Direct writes truncate; Persist writes explicit JSON via an atomic replacement.

## 4. Precision, Date & Quirk Notes

Records/JSON use declaration order. Count/epoch/sequence values are integral. UTF-8 bytes determine file_size. Elapsed time compares whole epoch seconds, strictly <5.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/persist_store_test.bas:11–26` | On show(label,st) | Append status; only loaded states include encoded value or unencodable marker; append angle-bracketed message only when nonempty. | One line; returns nothing. |
| R02 | `examples/persist_store_test.bas:28–32` | On put(path,text) | Write text at path verbatim. | No stdout; returns nothing. |
| R03 | `examples/persist_store_test.bas:34–45` | Always | Resolve CLI defaults/overrides, then ensure directory. | Unknown or absent mode stops without stdout, after mkdir. |
| R04 | `examples/persist_store_test.bas:48–54` | status | Read absent.json; atomically write good.json with ordered schema_version=1,name=ws,n=42 and read it. | Missing and loaded headings plus show output; pre-existing absent.json would be read. |
| R05 | `examples/persist_store_test.bas:56–73` | status | Write/read c1={ this is not json ], c2=truncated object, c3=empty, c4=unterminated string, c5=object with trailing text; then stat c1. | Corrupt headings, five location-specific parser reasons, final size 20 on fixture; bytes retained. |
| R06 | `examples/persist_store_test.bas:76–88` | dialect | Write/read d1 bare nothing, d2 bare unknown, d3 leading +1. | Loaded: {"a":null}, unencodable marker, {"a":1}. |
| R07 | `examples/persist_store_test.bas:93–97, 169–171` | dialect | Write d4 ordered a=nothing and b=1 using strict writer, read its raw text; return unknown via helper and test JSON encodability. | we write line with {"a":null,"b":1}; refuses unknown=true. |
| R08 | `examples/persist_store_test.bas:100–122` | roundtrip | Store 5 samples as rt0–rt4.json (workspace index, project/navigation, window/recent files, Unicode and escapes, nested records/lists); same initializes false, changes only if read loaded and ordered encodings match. | One status line each, all identical=true under fixture. |
| R09 | `examples/persist_store_test.bas:126–154` | speed | Outer s=1..12, inner r=0..19, append 240 records in order; IDs res-0..239, sec-1..12; epochs 1785289530+r and +1; run_seq=r+1. Preserve the remaining constant fields/defaults and nested captures exactly from 137–147. Store index with schema_version=1, doc_path=/proj/big.bas, next_result=241, results. | big.json contains all 240 rows; >100000 bytes. |
| R10 | `examples/persist_store_test.bas:155–164` | speed | Print size comparison and count; time just read_status then print status, restored results count and elapsed comparison. | index_bytes_over_100k=true, records=240, status=loaded restored=240, open_under_5s=true within gate. |

## 6. External Calls & Error Propagation

Uses ensure_dir, write_atomic, read_status; direct file read/write/size operations use UTF-8 file bytes. Parser refusals are represented in read_status, not raised. A preseeded file with a UTF-8 BOM is read after warning [2132] (`stdlib/persist.bas:129`). Filesystem failures outside read_status are fatal (exit 1). The native error locations are `stdlib/persist.bas:44` for directory creation, `:59` for writing the scratch file, `:61` for replacing the destination, and `examples/persist_store_test.bas:30` with the caller frame for direct writes.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Fresh directory; On show(label,st); literals in rule | One line; returns nothing. |
| V02 | R02 | Fresh directory; On put(path,text); literals in rule | No stdout; returns nothing. |
| V03 | R03 | Fresh directory; Always; literals in rule | Unknown or absent mode stops without stdout, after mkdir. |
| V04 | R04 | Fresh directory; status; literals in rule | Missing and loaded headings plus show output; pre-existing absent.json would be read. |
| V05 | R05 | Fresh directory; status; literals in rule | Corrupt headings, five location-specific parser reasons, final size 20 on fixture; bytes retained. |
| V06 | R06 | Fresh directory; dialect; literals in rule | Loaded: {"a":null}, unencodable marker, {"a":1}. |
| V07 | R07 | Fresh directory; dialect; literals in rule | we write line with {"a":null,"b":1}; refuses unknown=true. |
| V08 | R08 | Fresh directory; roundtrip; literals in rule | One status line each, all identical=true under fixture. |
| V09 | R09 | Fresh directory; speed; literals in rule | big.json contains all 240 rows; >100000 bytes. |
| V10 | R10 | Fresh directory; speed; literals in rule | index_bytes_over_100k=true, records=240, status=loaded restored=240, open_under_5s=true within gate. |

## 8. Open Questions, Dead Code & Risks

No same-stem golden. Existing independent mode oracles are `tests/persist/{status,dialect,roundtrip,speed}.out`. The performance line depends on the clock and host; no exact duration is printed.
