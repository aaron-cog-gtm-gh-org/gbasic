# Wave 4 probe evidence

These are the retained inputs and captures behind the [Wave 4 audit](../wave-4.md) at `75cd7ff1b381e3fb5aba55a73e5fb3fd8f74683f`. They are independent of the committed native test matrices. The three sets overlap: the strict set reruns a subset of bulk on native without an error trap; the focused set has its own IDs and repeats some inputs.

| Capture archive | Rows | Match | Differ | Unresolved |
| --- | ---: | ---: | ---: | ---: |
| `bulk.jsonl.gz` | 9,744 | 9,398 | 90 | 256 |
| `strict.jsonl.gz` | 1,275 | 1,263 | 12 | 0 |
| `focused.jsonl.gz` | 130 | 120 | 10 | 0 |

## Differences by root cause

| Row category | Root cause | Finding | Bulk | Strict | Focused |
| --- | --- | --- | ---: | ---: | ---: |
| `nan-slice` | NaN count retains the slice natively on the audited build; Java narrows the count to zero | F1 | 1 | 0 | 1 |
| `nan-framing` | Java rejects NaN in the fixed-width framing check; native produces one record | F1 | 0 | 0 | 1 |
| `registry-boolean-and-diagnostic` | Java requires `Boolean.TRUE` and throws an unstructured exception; native compares with `true` using language semantics | F2 | 34 | 4 | 4 |
| `unordered-classification` | Java's fallback `Map.of` does not guarantee native record order; decoded field values agree | F3 | 54 | 7 | 1 |
| `accrual-factor-precision` | Binary fractional-year scaling in native versus decimal factor arithmetic for the Java Money result | F4 | 1 | 0 | 1 |
| `process-wide-warning-deduplication` | Finance's static warning-site set persists when the Java driver starts a new logical run; fresh JVMs warn | F5 | 0 | 1 | 2 |
| **Total** | | | **90** | **12** | **10** |

F6 is a source-level observation; no differing row maps to it. No new findings were needed to explain the differing rows.

## Read the captures

- Each JSON line contains an ID, name, BASIC source (`basic`), and the exact call expression from the Java driver (`java_expression`). The `work` path is the capture's historical scratch directory. Results have a top-level `status` of `match`, `differ`, or `unresolved`; differing rows have a `category` and `finding`, and unresolved rows have `reasons`.
- Each engine object contains a numeric `status`, an optional diagnostic `code`, and untrimmed `stdout_b64` and `stderr_b64`. Base64 preserves malformed UTF-8 and other non-text bytes. Java status is the driver's per-call status, not the process exit code.
- For bulk, `native_chunk` points to the exact trapped BASIC source and actual shared stderr in `native-chunks.jsonl.gz`. Bulk native status means that a trapped call succeeded or signalled an error, not that its process exited. Bulk native stderr is reconstructed from the trapped diagnostic fields and collapsed stack, not captured per-call stderr. Where retained, `native_trapped_trace` contains the trace data used by the original batch driver. For comparison only, the Java top-level generated path is replaced with `<PROBE>`, which the native reconstruction uses. Raw Java stderr remains in the archive.
- The 256 unresolved bulk rows are in four chunks with unassignable native warnings: `2859`, `7884`, `7948`, and `8076`. Each chunk has 64 rows and its whole stderr is archived. Seven of those rows also have a Java warning in their per-call stderr; they carry both reasons. A bulk row's reconstructed stderr is not evidence that native issued no warnings for that call.
- Strict and focused native stderr is the actual untrapped stream. If native failed, `native_json_diagnostic` holds the terminal JSON diagnostic captured in a separate native run. The Java captures for bulk and strict are from the same Java execution. The Java driver supplies the top-level frame, uses byte-preserving decoding for `Finio.Raw`, and projects some outputs as specified in the input expressions.
- `fixtures.jsonl.gz` contains the exact malformed-file bytes and identifies the two missing paths and the two directory inputs. The generator recreates them from the tracked NACHA and pain.001 fixtures.

From the checkout root, verify the archived counts and per-row classifications without running either engine:

```sh
export PYTHONDONTWRITEBYTECODE=1
PROBES=docs/audit/wave-4-probes
python3 "$PROBES/package_evidence.py" verify "$PROBES" --reference
```

## Rerun

Use a checkout with this evidence directory and the audited runtime sources (the audit branch adds only documentation). Build native with `make` and Java with `(cd java && mvn -B verify)`. Use Python 3 and a JDK; reserve a fresh writable directory outside the checkout. The driver sets `GBASIC_PATH=stdlib`, `LC_ALL=C.UTF-8`, and `TZ=UTC` and removes `JDK_JAVA_OPTIONS`.

```sh
export PYTHONDONTWRITEBYTECODE=1
export WAVE4_WORK="$HOME/wave4-reproduction"  # choose a new path for each run
PROBES=docs/audit/wave-4-probes
python3 "$PROBES/audit.py" java          # generate 9,744 inputs and run Java in groups of 100
python3 "$PROBES/bulk.py"                # run trapped native chunks (up to 64 calls each)
python3 "$PROBES/audit.py" native sample # run the 1,275 untrapped native inputs
python3 "$PROBES/focused.py"             # run 130 focused calls on both engines
python3 "$PROBES/package_evidence.py" pack "$WAVE4_WORK/bundle"
```

Use the packaging summary rather than the preliminary counters from the engine scripts. Do not overwrite the historical archive: Java `Map.of` iteration order can vary across JVMs, so fresh counts for F3 can change. For the F5 fresh-JVM versus shared-JVM control, run `java -cp java/target/classes "$PROBES/WarningControl.java" pv` (also `pmt` or `fv`) and compare with passing all three arguments `pv pmt fv` to one JVM.

A fresh rerun reproduced the historical row IDs, verdicts, categories, and unresolved reasons for all three sets. The archives above retain the historical captures rather than replacing them with the rerun.
