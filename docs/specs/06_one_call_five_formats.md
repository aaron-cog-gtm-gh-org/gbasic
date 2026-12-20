# 06_one_call_five_formats

## 1. Identity & Role

- **Source:** [`examples/finio_cookbook/06_one_call_five_formats.bas`](../../examples/finio_cookbook/06_one_call_five_formats.bas) (1–45); Wave 4, `wave-4-02-finio-cookbook`, recipe 6.
- **Target:** `org.gbasic.migration.examples.finio_cookbook.Example06OneCallFiveFormats`.
- **Callers:** standalone CLI and `tests/run_finio_cookbook.sh`. Summarizes documents from a single unified read API without naming an adapter in any read call.
- **Callees:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas):28–45 → `FinioAll` (registers all five); [`stdlib/finio.bas`](../../stdlib/finio.bas):753–786,804–905 → `Finio` (identification and reading).

## 2. Entry Contract

`program main()` (16–45) takes no arguments and reads no stdin. Run from the repository root with `GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/06_one_call_five_formats.bas`, using a build that reports `xml built libxml2` in `./gbasic --modules`. Tracked inputs produce 40 UTF-8/LF stdout lines, empty stderr, exit 0. Reads the five files below in order, creates local documents, prints summaries and writes no artifacts.

## 3. Files, Keys & Record Layouts

Line 22–26 paths are relative to the working directory, with the prefix `tests/finio/`:

| Path suffix | Structure | Adapter | Revision string | Records | Byte fidelity |
|---|---|---|---|---:|---|
| `nacha/payroll.ach` | Fixed-width ACH, LF-framed fixture | `aba.nacha` | `unresolved` | 140 | true |
| `bai2/statement.bai` | Delimited BAI2 | `bai2` | `2` | 12 | true |
| `camt/statement.xml` | ISO 20022 statement XML | `iso20022.camt053` | `camt.053.001.08` | 16 | false |
| `ofx/statement_v1.ofx` | OFX v1 tagged SGML | `ofx` | `102` | 10 | true |
| `pain/payments.xml` | ISO 20022 payment initiation XML | `iso20022.pain001` | `pain.001.001.03` | 7 | true |

The framework document (`stdlib/finio.bas`:875–884) supplies adapter/revision/classification strings, `records` (array of records with string `kind`), `entities` (ordered record), and `byte_fidelity` (boolean). The local `kinds` array collects unique strings in encounter order. `source`, `reasons`, and `loss` exist but the recipe neither inspects nor prints them.

## 4. Precision, Date & Quirk Notes

All record counts are exact integers. Revisions such as `2` and `102` are strings, not numbers (`stdlib/finio_bai2.bas`:133–137,796; `stdlib/finio_ofx.bas`:84–103,705). Empty options leave adapter, framing and revision unpinned. On the tracked files every classification is `exact`; only payroll uses the fallback revision (`stdlib/finio.bas`:848–856; `stdlib/finio_nacha.bas`:1184). No Money or date arithmetic. Preserve encounter order for kinds and key order for entities—neither is sorted. `file_name` prints the basename only.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger, operation, and observable output |
|---|---|---|
| F06-R01 | 16–29 | Load both libraries, build the full registry, then call `finio.read_file(reg, path, {})` for every path. Resolve adapter from file evidence; carry path as origin. A fatal read stops without printing that file's basename. |
| F06-R02 | 30–35 | Reset `kinds = []` per file. Traverse all records; append `r.kind` only when absent. The same kind encountered again makes no change. No records would give an empty joined kinds string. |
| F06-R03 | 36–43 | Print basename, then two-space-indented labels with exact trailing spacing: `adapter        `, `revision       `, `records        `, `record kinds   `, `entities       `, `byte fidelity  `. Print adapter plus ` (` and classification and `)`, then revision/count, comma-space-joined kind and entity strings, and lowercase boolean respectively. Finish each block, including the last, with one blank line. |
| F06-R04 | 28,44–45 | Continue in path-array order until exhausted. No footer or totals. |

Exact order for the two joined fields in F06-R03:

| Adapter | Record kinds | Entity keys |
|---|---|---|
| `aba.nacha` | `file_header, batch_header, entry_detail, addenda, batch_control, file_control, padding` | `header, batches, control, padding_records` |
| `bai2` | `file_header, group_header, account_identifier, transaction_detail, account_trailer, group_trailer, file_trailer` | `header, groups, trailer` |
| `iso20022.camt053` | `group_header, statement, balance, summary, entry` | `header, statements` |
| `ofx` | `status, signon, account, transaction, transaction_list, balance, statement` | `signon, statements` |
| `iso20022.pain001` | `group_header, payment_info, transaction` | `header, blocks` |

## 6. External Calls & Error Propagation

Default stop mode. The registry delegates to `stdlib/finio_nacha.bas`:1176–1192, `stdlib/finio_camt.bas`:926–935, `stdlib/finio_bai2.bas`:793–802, `stdlib/finio_ofx.bas`:749–758 and `stdlib/finio_pain001.bas`:525–535. Both XML adapters load native `xml` (camt line 63, pain lines 43–44 including `finio_iso20022`). All five paths were run with XML support enabled; no warnings were emitted. A missing file stops in `read_file`; an existing file with no matching adapter stops in `read_text`. Blocks for successfully processed files remain on stdout.

## 7. Test-Vector Seed Table

For mutations use an isolated working directory with a copy of `tests/finio` and the original `examples` and `stdlib` at the same relative paths.

| Vector | Rules | Inputs | Native expectation |
|---|---|---|---|
| F06-V01 | R01–R04 | All five tracked fixtures, XML-enabled native build | Byte-exact [golden](../../examples/finio_cookbook/06_one_call_five_formats.out); empty stderr, exit 0. Tests first-seen ordering, repeated kinds (e.g. 140 NACHA records produce only seven kind names), both XML adapters and both boolean values. |
| F06-V02 | R01 unknown format, R04 partial report | Truncate copied `tests/finio/camt/statement.xml` to zero bytes | First 16 golden lines (NACHA and BAI2) only; stderr subcode 2000, `stdlib/finio.bas:827:13`, the [F01 no-registered-adapter message](01_reading_a_file.md#6-external-calls--error-propagation); exit 1. |
| F06-V03 | R01 missing file | Remove copied `tests/finio/camt/statement.xml` | Same 16 stdout lines, but stderr subcode 1004, `stdlib/finio.bas:896:5`, `could not read file: tests/finio/camt/statement.xml (No such file or directory)`; exit 1. |

## 8. Open Questions, Dead Code & Risks

Comments 1–15 explain the design; the only fidelity operation is printing the adapter flag, not writing or comparing reconstructed bytes. In particular camt.053 and pain.001 do not have the same flag simply because both inputs are XML. No empty document is supplied by the tracked fixtures; an empty camt input is refused, not rendered as a document with zero records.
