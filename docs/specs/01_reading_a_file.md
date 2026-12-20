# 01_reading_a_file

## 1. Identity & Role

- **Source:** [`examples/finio_cookbook/01_reading_a_file.bas`](../../examples/finio_cookbook/01_reading_a_file.bas) (1–58); Wave 4, `wave-4-02-finio-cookbook`, recipe 1.
- **Target:** `org.gbasic.migration.examples.finio_cookbook.Example01ReadingAFile`.
- **Callers:** standalone CLI and `tests/run_finio_cookbook.sh`. Demonstrates evidence-based identification, automatic reading, and caught refusal of an unknown format.
- **Callees:** [`stdlib/finio_all.bas`](../../stdlib/finio_all.bas):28–54 → `FinioAll` (canonical adapter list, registry and IDs); [`stdlib/finio.bas`](../../stdlib/finio.bas):718–745,753–786,804–905 → `Finio` (registry, identification and reads).

## 2. Entry Contract

`program main()` (13–58) takes no parameters, consumes no stdin, and has no environment inputs beyond library resolution and the current directory for relative paths. Run from the repository root with `GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/01_reading_a_file.bas`. With tracked fixtures: 18 UTF-8/LF output lines, empty stderr, exit 0. The recipe neither writes a file nor modifies library state; the local error state is cleared before the trap is disabled.

## 3. Files, Keys & Record Layouts

- `tests/finio/nacha/payroll.ach`: line-framed NACHA, 140 records of 94 bytes. Open via `{file}` and read raw source string (21–22); read the same path a second time through `finio.read_file` (37). Neither read derives the format from the extension.
- `tests/finio/nacha/not_ach.txt`: existing unrecognized text, read via `finio.read_file` (49); not an absent-file test.
- `reg` is a registry record. `id` has a string `classification`, an array `candidates` and a string `why`; the recipe inspects each candidate's string `adapter` and string-array `reasons` (26–33). `doc` includes the selected adapter, revision, classification, reasons array, source record, records array, entities record, loss array and boolean byte fidelity (`stdlib/finio.bas`:875–884). Only adapter, records and reasons are printed.

## 4. Precision, Date & Quirk Notes

Counts are exact integers rendered in base ten with `string`; no date or Money arithmetic. Registry and reasons retain their original order. `{}` at 37 and 49 supplies no adapter, revision or framing override. `read_file` adds the path as origin; `read_text` takes framing from recognition and falls back to the adapter's first declared revision when there is no evidence (`stdlib/finio.bas`:825–873,894–905). Payroll thus uses `unresolved`, not an inferred revision year.

## 5. Exhaustive Business Rules & Branches

| Rule | Source lines | Trigger, operation, and observable output |
|---|---|---|
| F01-R01 | 13–22 | Load both libraries; construct registry; print `registered: ` plus `aba.nacha, iso20022.camt053, bai2, ofx, iso20022.pain001`, joined with comma-space. Print an empty line, then read raw payroll. |
| F01-R02 | 24–34 | Identify; print `classification: ` plus the result. For each candidate print two spaces then adapter; for each reason print four spaces and `- ` then the reason. Either loop can be empty. Tracked payroll is `exact`, one candidate, with reasons in order: `140 records, every one 94 bytes`; `the record-type sequence is well formed`; `the file header carries record size 094, blocking factor 10, format code 1`. Print an empty line. |
| F01-R03 | 36–43 | Re-read payroll using automatic selection. Print `read as aba.nacha, 140 records` and `the document says WHY it read it that way:`. Print each document reason with two spaces and `- `: the selection line `recognised as aba.nacha (exact)`, the three identification reasons in the same order, then `the source carries no revision evidence; read under 'unresolved', the adapter's default`. Print an empty line. |
| F01-R04 | 48–58 | Set resume-next for the final read. On error, print `not_ach.txt:` and a line with two spaces plus only `error.message`; clear the error. Otherwise print `not_ach.txt was read as something (this would be a bug)`. Restore stop mode and finish. |

## 6. External Calls & Error Propagation

Untrapped operations up to 43 stop on failure. `identify` alone returns `unknown` with no candidates on no match; several candidates return `ambiguous` without ranking a winner. `read_file` delegates to `read_text`, which refuses either result (`stdlib/finio.bas`:753–786,825–831,894–897). The tracked refusal's message is exactly:

```text
finio.read_text: no registered adapter recognised this source -- the registry holds aba.nacha, iso20022.camt053, bai2, ofx, iso20022.pain001. Pin one with { adapter: ... } if you know what it is.
```

The same refusal was exposed untrapped by the first-payroll substitution below: subcode 2000, `stdlib/finio.bas:827:13`. The normal caught path prints neither a location nor a separate diagnostic. No warning is emitted for this refusal or for falling back to a default revision.

## 7. Test-Vector Seed Table

Run mutations against a temporary copy of `tests/finio` in an isolated working directory with the original `examples` and `stdlib` available at the same relative paths. Restore fixtures between vectors. Native error locations/subcodes were collected with `--json-diagnostics` in separate runs from the ordinary CLI.

| Vector | Rules | Inputs | Native expectation |
|---|---|---|---|
| F01-V01 | R01–R04 | Tracked fixtures | Byte-exact [golden](../../examples/finio_cookbook/01_reading_a_file.out); stderr empty, exit 0. |
| F01-V02 | R04 success | Copy payroll bytes over `not_ach.txt` | Golden lines 1–16, then the success/bug line alone. No stderr, exit 0. |
| F01-V03 | R04 I/O catch | Remove `not_ach.txt` | Golden lines 1–17, then two spaces plus `could not read file: tests/finio/nacha/not_ach.txt (No such file or directory)`; no stderr, exit 0. |
| F01-V04 | R02 empty candidates, R03 refusal | Copy `not_ach.txt` bytes over `payroll.ach` | Registry and blank line, `classification: unknown` and blank line only; stderr reports the 2000 diagnostic above, exit 1. |
| F01-V05 | R01 I/O stop | Remove `payroll.ach` | Golden lines 1–2 only; stderr subcode 1004, `examples/finio_cookbook/01_reading_a_file.bas:22:5`, `could not read file: tests/finio/nacha/payroll.ach (No such file or directory)`; exit 1. |

## 8. Open Questions, Dead Code & Risks

Comments 1–12, 24–25, 36 and 45–47 have no runtime behavior. In particular, 24–25 list the four recognizer answers, not the additional aggregate `ambiguous` answer defined at `stdlib/finio.bas`:749–751,779–786. No input in this recipe exercises two claiming adapters; the recipe does not pin one or try to resolve ambiguity.
