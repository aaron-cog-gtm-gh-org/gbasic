# Wave 4 independent parity audit

**Verdict: FAIL** at `75cd7ff1b381e3fb5aba55a73e5fb3fd8f74683f` on `devin/1797735878-java-migration` (PRs #66–#69). All 21 example programs match their goldens, but independent probes found differences in FINIO framing, field extraction, and registry validation. The audit made no implementation or test changes.

## Method and evidence

Built native with `make`; the executable reported `1.0.0-rc1+75cd7ff1`. Ran from the checkout with `GBASIC_PATH=stdlib`, `LC_ALL=C.UTF-8`, and `TZ=UTC`; unset `JDK_JAVA_OPTIONS` for Java. Compared binary streams and process status for the standalone programs. For API probes, native ran generated BASIC; a Java driver called the general-value APIs, rendered results with `GbPrint`, and projected Java types to corresponding BASIC records or selected fields. It decoded `Finio.Raw.bytes()` using `GbText.decodeUtf8` to preserve raw bytes in the driver. For untrapped diagnostics the driver supplied its own matching top-level filename, line and column and did not strip library frames. Native diagnostic codes came from a second run with `--json-diagnostics`; Java codes came from the exception. An unstructured Java exception has no gBASIC code or position.

| Standalone examples | Programs | Stdout, full stderr and exit status match | Both match golden |
| --- | ---: | ---: | ---: |
| Credit cookbook 01–06 | 6 | 6 | 6 |
| FINIO cookbook 01–10 | 10 | 10 | 10 |
| FINIO tutorial 01–05 | 5 | 5 | 5 |
| **Total** | **21** | **21** | **21** |

All 21 Java classes are present and implement the program logic. All runs exited 0 with empty stderr.

| Independently authored runtime and file probes | Pairs | Match | Observed differences | Unresolved |
| --- | ---: | ---: | ---: | ---: |
| Broad, trapped batch sweep | 9,744 | 9,398 | 90 | 256 |
| Untrapped native reruns of a subset of that sweep | 1,275 | 1,263 | 12 | 0 |
| Focused untrapped calls (some repeat the broad inputs) | 130 | 120 | 10 | 0 |

The rows are not additive. The broad sweep measures per-call results and diagnostic fields; on native it traps errors and reconstructs the diagnostic from the trapped record, including collapsed library frames. It does **not** measure per-call native process status or actual full stderr. Its 256 unresolved rows were excluded from the match/difference columns because native chunk stderr or Java warnings could not be reliably attributed to one call. The two untrapped rows use separately launched native processes and unmodified native stderr, but Java reports simulated per-call exit status in a grouped JVM. Three warning-only differences in those rows were traced to Java process-level deduplication (F5), not a missing warning on a fresh Java launch.

The [probe artifacts](wave-4-probes/README.md) contain the generators, inputs, per-row captures and classifications, unresolved reasons, and the mapping of all differing rows to findings.

The broad sweep included the 37 directly called Credit and FINIO library entry points identified in executable example source (zero-argument controls included), plus Lending dependencies, registry validation and Finance calls. The driver varied argument positions and the nested fields and array elements of its constructed fixtures: unknown, nothing, array, record, text, USD/EUR Money, exact integer and decimal, binary64, signed infinities and NaN, and wide values at or near 2^31, 2^53 and 2^63. It generated 2,074 two-position combinations using unknown and EUR (not a Cartesian product of value types). The 12 malformed-file calls used six variants each of a NACHA and a pain.001 sample: BOM, invalid UTF-8, truncation, wrong format, missing, and directory. The pain.001 invalid UTF-8 and truncated variants matched the native rejection including `in library finio`; the NACHA variants that were accepted were compared on adapter identification, not on every parsed field.

### Committed evidence and code quality

Regenerated **51/51** sampled native matrix rows and compared the columns captured by each matrix: 11 Credit bucket rows, seven FINIO value rows, one FINIO file row, five FINIO cookbook CLI rows, and 27 FINIO tutorial rows. These are separate from the independent bad-input sweep. For tutorial sampling, the committed generator supplied the input expressions, not the expected results; native was run again and compared to the stored rows. The sample is not a full matrix rebuild.

Read the paired Java examples, shared runtime and tests for placeholders, hard-coded results, golden replay, and weak assertions. No placeholder implementation or golden replay was found. The golden tests execute the examples; the matrix tests compare captured native check fields and streams, though some success paths assert projections. One narrower assertion is `FinioCookbookTest.java:241`, where a malformed recipe-04 case asserts a stdout substring rather than all stdout; the normal golden test is byte-exact.

Reviewed typed/general paths in `Finio`, `FinioNacha`, `FinioWatch`, and `FinioRegistry`: the reviewed overload pairs delegate or share their general core, with result adaptation where needed (e.g. typed `Finio.identify` at `Finio.java:557–571` and `FinioNacha.setField` at `FinioNacha.java:1058–1059`). `Credit` uses general-value inputs for the audited calls. No parallel implementation was found among the reviewed overload pairs.

The Money amounts in the reviewed Credit paths are not converted to binary64. In Finance, `mul`/`div` use decimal arithmetic for the returned Money, but the compatibility check itself receives a binary64 factor (`Finance.java:130–159`) and uses it for refusal/range checks. Thus the stronger claim that Money and exact inputs never go through `double` does not hold. FINIO also converts exact values to binary64 in its byte-slice path and at some indexing sites (F1, F6).

`git diff --name-status 4554ab36..75cd7ff1 -- '*.bas' '*.gb' '*.gbas' '*.out'` and the history check on `*.bas`/`*.out` were both empty.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 26259, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Findings

Reproduce BASIC snippets in a file from the repository root, loading the library named by each call (also load `finio_all` where used). Run `GBASIC_PATH=stdlib ./gbasic probe.bas`; for Java call the named static method with equivalent `GbNumber`, `Money`, list or record values. Java source references below are under `java/src/main/java/org/gbasic/migration/stdlib/`.

### W4-F1 — MEDIUM — NaN length changes fixed-width source bytes and read outcome

- **Source field:** Call `finio.source_value({records:["abc"],offsets:[0],format:"test",revision:"v"},[{concept:"x",offset:0,length:(1e999 - 1e999)}],0,"x")` and print the record; compare `Finio.sourceValue`. Native returns `raw:"abc"`; Java returns `raw:""`. Both exit successfully and report a NaN byte length. Native `stdlib/finio.bas:389–390` calls `byte_slice`; on this native build the NaN count is not rejected and the slice retains the bytes (`src/eval.c:43999–44024`). Java instead narrows the NaN count to zero (`Finio.java:325–339`).
- **File framing:** Read `"6" + repeat(" ",93)` with `finio.read_text(finio_all.registry(), text, {adapter:"aba.nacha",framing:"fixed",record_length:(1e999 - 1e999),revision:"unresolved"})` and print `count(result.source.records)`; compare `Finio.readText` with the same text and options. Native prints `1` with empty stderr; Java refuses: `runtime error at stdlib/finio.bas:72:13: byte_slice: the start and count must be whole numbers`. Native passes the length to `byte_slice` (`stdlib/finio.bas:62–75`); Java's fixed-width loop rejects NaN at `Finio.java:94–97`. This records observed behavior on the audited build, not a portability guarantee for native floating-to-integer conversion.

### W4-F2 — MEDIUM — Registry validation changes boolean semantics and loses diagnostics

Call `finio.check_registry_entry` / `Finio.checkRegistryEntry` with `{id:"demo",state:"implemented",acquisition_class:"OPEN",specification_sources:[{source_type:"specification",source_url_or_reference:"local",date_retrieved:"2025-01-01"}],implementation_allowed:1}`. Native prints `true`; Java throws `IllegalArgumentException`. With boolean `true` both succeed. With `false`, native refuses with code 2000 at `stdlib/finio.bas:651:13`, while Java throws the same unstructured exception. With `unknown`, native refuses with code 1003 at `650:9` (`unknown cannot be used as a condition`); with USD Money it refuses at `650:61` (`money comparison requires money values`). Java emits the same unstructured exception for those values too, so the direct probe has a Java stack trace instead of the located diagnostic. The native comparison at `stdlib/finio.bas:649–652` is replaced with `Boolean.TRUE.equals` and a plain `fail` at `Finio.java:441–442,1193`.

### W4-F3 — LOW — Default write-classification record prints in a different key order

Print `finio.classify_write(finio_all.registry(),{adapter:"aba.nacha"})`; compare `Finio.classifyWrite` and render the result with `GbPrint`. Native prints keys in the order `classification, losses, impossible, why`; Java uses `Map.of` and printed a different order between JVMs. Both exit 0 with equal field values and empty stderr. Native constructs an ordered record at `stdlib/finio.bas:967–972`; Java uses unspecified map iteration order at `Finio.java:688–693`. This is a byte-output difference for a caller printing the whole record, not a classification difference or a standalone example failure.

### W4-F4 — LOW — Wide-rate accrual differs at Money storage precision

Print `money.text(finance.accrue(({USD}"25.000001"),2147483648,({date}"2025-02-01"),({date}"2025-06-01"),"actual/365"))`; compare `Finance.accrue` with `Money.text()`. Native returns `17650551237.528869`; Java returns `17650551237.528871`; both exit 0 with empty stderr. Native multiplies the rate by its fractional-year result before Money scaling (`stdlib/finance.bas:404–413`). Java computes the returned factor using its exact-decimal branch (`Finance.java:440–446`). This is not evidence that Java computed the returned Money in binary64. It is a measured parity difference at stored precision, distinct from the documented tiny-rate annuity cases; exact decimal Money results should not be replaced with binary floating-point arithmetic to match it.

### W4-F5 — LOW — Finance exactness warning survives only the first logical run in a JVM

At rate `9007199254740993`, four periods, USD `-25.000001` payment and USD zero balloon, call `finance.pv` in its own native run. Native prints warning `[2112]` at `stdlib/finance.bas:55:9` and then refuses at `127:26`. The corresponding `pmt` (positive USD principal) and `fv` calls each warn in fresh processes too. Fresh Java processes also warn for each method. In one JVM, call `Finance.pv`, `Finance.pmt`, and `Finance.fv` in separate `GbWarnings.inNewRun` blocks: only the first block warns. All three still refuse. `Finance.java:36,194–198,656–662` deduplicates by process-global site, not by the logical run scope. This was not reproduced as a fresh-process CLI failure.

### W4-F6 — LOW — Exact FINIO offsets and indexes are narrowed through binary64

`Finio.sliceSource` calls `doubleValue()` on exact offset/length arguments before the whole-number and range checks (`Finio.java:325–339`); pass exact offsets `9007199254740992` and `9007199254740993` to `Finio.sourceValue` as in F1 with a finite length to reach the same binary64 slice offset. The short fixture yields empty slices on both engines; no behavioral difference at that boundary was established, and native `byte_slice` also uses binary64. `Finio.coverage` and `FinioNacha.setField` also narrow indexes after lookup/bounds checks (`Finio.java:801–803`, `FinioNacha.java:1037`); the checked short fixtures did not establish data loss at those sites. This is a source-level exception to the requested exact-path rule, not a demonstrated large-index corruption.

## Untested and limits

- No exhaustive enumeration of nested shapes, absent/extra fields, pairwise value combinations, or all wide-value neighbors. Resource-prohibitive width/count and loan-term cases were excluded for FINIO coverage and Credit observe. The registry validator was probed on record inputs and nested mutations, not all non-record top-level inputs; its Java API takes a `Map`.
- The Finance sweep is not exhaustive over the entire finance library; it exercised selected NaN/Inf, available Money/rate/period positions, and the named focused cases. No claim about every earlier-wave Money or exact path.
- No malformed-file cross-product over every adapter, every option or every write path; no general round-trip byte comparison for the mutated files. Some API success assertions compare selected fields only. `Finio.Raw.toString()` uses ordinary UTF-8 decoding rather than the driver's byte-preserving projection; these probes do not establish byte parity for each application path that calls `toString()` on malformed input.
- Broad trapped batches do not establish untrapped stderr or exit parity for every case. Warnings in 256 broad rows remain unresolved. No guarantee of behavior on other native architectures or locales.
- No full native gate rerun; pre-existing gate failures are recorded in `.migration/progress.md`. No separate full earlier-wave CLI sweep beyond what Maven exercises.
