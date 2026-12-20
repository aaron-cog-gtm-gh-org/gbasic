# 03_unknown_is_not_invalid

## 1. Identity & Role

- **Source:** [`examples/finio_cookbook/03_unknown_is_not_invalid.bas`](../../examples/finio_cookbook/03_unknown_is_not_invalid.bas) (1–53); Wave 4, `wave-4-02-finio-cookbook`, recipe 3.
- **Target:** `org.gbasic.migration.examples.finio_cookbook.Example03UnknownIsNotInvalid`.
- **Callers:** standalone CLI and `tests/run_finio_cookbook.sh`. Shows absent, valid, and malformed field contents separately from the parser's ability to read the surrounding file.
- **Callees:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas):28–45 → `FinioAll`; [`stdlib/finio.bas`](../../stdlib/finio.bas):804–884,915–943 → `Finio` (`read_text`, `validate`); [`stdlib/finio_nacha.bas`](../../stdlib/finio_nacha.bas):52–98,575–618,741–959 owns fixed fields, decoding, validation and totals.

## 2. Entry Contract

`program main()` (15–53) takes no parameters and reads no stdin. Run from the repository root with `GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/03_unknown_is_not_invalid.bas`. The original fixture produces 12 UTF-8/LF lines, empty stderr, exit 0. The recipe reads the fixture once and makes a second document from an in-memory string copy; no files are created or modified.

## 3. Files, Keys & Record Layouts

`tests/finio/nacha/payroll.ach` (20–21) is the raw source string. Both reads use the full registry and empty options, with no pinned adapter, revision, or framing and no path-derived origin. `doc` and `bdoc` are separate document records. `records` is a zero-based array; each selected record has a `fields` record keyed by concept.

| Selected field | Record and byte range (zero-based) | Typed field members used or established |
|---|---|---|
| `reference_code` (26) | Header record 0, offset 86, length 8 (`stdlib/finio_nacha.bas`:65) | `status` string `unknown`, `value` sentinel `unknown`, `raw` string of eight spaces. |
| `individual_name` (30) | Entry detail record 2, offset 54, length 22 (`stdlib/finio_nacha.bas`:94) | `status: "ok"`, string value `ALICE MERCER`, string raw value padded with ten spaces. |
| `amount` (42) | Entry detail record 2, offset 29, length 10 (`stdlib/finio_nacha.bas`:92) | Original valid amount has a Money value and exact integer `cents`; damaged field has `status: "invalid"`, sentinel `value: unknown`, `raw: "00001X5000"`, and `why: "an amount field must be digits"`; it does not supply `cents`. |

## 4. Precision, Date & Quirk Notes

The adapter trims to interpret fields, not to store their raw bytes (`stdlib/finio_nacha.bas`:591–601). Blank and invalid share the same unknown **value**, not the same status. `is_unknown` returns a boolean; equality to exact integer zero instead propagates the unknown value in the tracked case. The two calls to `string` print `true` and `unknown` respectively. Do not coerce unknown to false, an empty string, zero or Money. Record and issue counts are exact integers; the example itself performs no Money arithmetic.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger, operation, and observable output |
|---|---|---|
| F03-R01 | 15–23 | Load modules, construct registry, bind the file path and read its raw bytes; call `finio.read_text(reg, payroll, {})`. Stop on any read/recognition failure before printing. |
| F03-R02 | 25–34 | Print `-- the file as it arrived`; read reference then name and print their status/value/raw. Indent each line two spaces, with three spaces after `reference_code` and two after `individual_name`. Reference prints `, value is unknown: true, raw [        ]`. Name prints `, value [ALICE MERCER], raw [ALICE MERCER          ]`. Then print an empty line. |
| F03-R03 | 36–42 | Replace the literal `0000125000EMP0001` with `00001X5000EMP0001` (same byte width, X in the amount only); read the result with the same options. Print `-- the same file with one character changed`, then select record 2's amount field. No check that the selector occurred. |
| F03-R04 | 43–48 | Print two spaces, `amount`, eleven spaces, `status ` and the field's status. Next print `  value is unknown: true   (compared with 0: unknown)`. Then print `  raw [00001X5000]  — the bytes are kept, so you can see what was there` (two spaces before the em dash) and `  why: an amount field must be digits`, then an empty line. If the value is Money instead, the comparison at 45 fails before that line is written or `why` is accessed. |
| F03-R05 | 50–53 | Print `records read: 140` and `issues found by validate: 2` after validation returns. The omitted malformed credit results in batch and file credit-total discrepancies (`stdlib/finio_nacha.bas`:845–846,899–900,930–959). Do not print the issue records or messages here. |

## 6. External Calls & Error Propagation

All calls use default stop mode. The native oracle emits **no** runtime warning or error on the tracked input: the invalid amount is returned as data, and `validate` returns conformance records independently of the read. A missing fixture stops at the recipe's raw `read`; an empty fixture stops in `Finio.readText`; a valid Money field reaching the comparison with a number stops at 45. Those native results are separately captured below.

## 7. Test-Vector Seed Table

For mutations, use an isolated copy of `tests/finio` and keep `examples` and `stdlib` visible at the same relative paths. Use a separate `--json-diagnostics` run to inspect structured native error fields.

| Vector | Rules | Inputs | Native expectation |
|---|---|---|---|
| F03-V01 | R01–R05 | Tracked payroll | Byte-exact [golden](../../examples/finio_cookbook/03_unknown_is_not_invalid.out), including both raw padded values and the literal `unknown` comparison; no stderr, exit 0. |
| F03-V02 | R03/R04 refusal order | In the fixture copy change `EMP0001` to `EMP0009`; recipe selector no longer matches | First five golden lines, then `  amount           status ok`. No comparison line, raw or `why`. Stderr subcode 1003, `examples/finio_cookbook/03_unknown_is_not_invalid.bas:45:57`, `money comparison requires money values`; exit 1. |
| F03-V03 | R01 empty | Use an empty payroll file | No stdout; stderr subcode 2000, `stdlib/finio.bas:827:13`, the same no-registered-adapter message as [F01](01_reading_a_file.md#6-external-calls--error-propagation); exit 1. |
| F03-V04 | R01 I/O stop | Remove payroll | No stdout; stderr subcode 1004, `examples/finio_cookbook/03_unknown_is_not_invalid.bas:21:5`, `could not read file: tests/finio/nacha/payroll.ach (No such file or directory)`; exit 1. |

## 8. Open Questions, Dead Code & Risks

Comments 1–14, 36–37 and 50 are explanatory. The comment in `tests/run_finio_cookbook.sh` that says the zero comparison prints false disagrees with both the tracked golden and the direct native run. The original files are not edited to reconcile that comment.
