# Wave 4 independent parity audit

**Final verdict: PASS WITH GAPS** at `698bb2e3cc3ab3d0dd91862b8a6b7f5635357c51`. All 21 Wave 4 programs and 44 sampled earlier-wave programs match. The F9/F10 reproductions now match, and the only retained difference is the documented F4 accrual divergence. See the [round-four re-audit](#re-audit-at-698bb2e3) for evidence and untested areas. The audit made no implementation or test changes.

**Original verdict: FAIL** at `75cd7ff1b381e3fb5aba55a73e5fb3fd8f74683f` on `devin/1797735878-java-migration` (PRs #66–#69). All 21 example programs matched their goldens, but independent probes found differences in FINIO framing, field extraction, and registry validation. The original results are retained below.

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

## Re-audit at `5130e810`

**Round-two verdict: FAIL.** Fresh probes found unaccepted differences in exact-decimal FINIO indexing and framing (F7/F8).

Merged the migration tip into PR #70's branch in signed merge `0ed4679d`. Rebuilt with `make` and reran all 21 programs: **21/21** matched native stdout, full stderr and exit status and both stdout streams matched their checked-in goldens. `git diff --name-status 4554ab36..5130e810 -- '*.bas' '*.gb' '*.gbas' '*.out'` returned no paths. The fix range `75cd7ff1..5130e810` added `Wave4AuditMatrixTest.java` and its native TSV and did not modify any existing Java test or test resource. The added matrix checks status, stdout, raw stderr, and diagnostic code, source, line, column and message on errors; the F4 row explicitly pins both outputs rather than ignoring the difference.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 26533, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Probe replay and fix status

Replayed the [retained bundle and fresh probes](wave-4-probes/README.md#re-audit-at-5130e810) with one untrapped native process per call (plus a separate single-call diagnostic capture for failures). Compared raw streams and status with the Java driver and checked diagnostic codes, normalizing only the generated caller filename in stderr. The strict rows repeat a subset of bulk; focused and fresh can also repeat inputs. Differences include the accepted F4 divergence.

| Probe set | Rows | Match | Differ | Of which accepted (F4) | Unresolved |
| --- | ---: | ---: | ---: | ---: | ---: |
| Bulk | 9,744 | 9,743 | 1 | 1 | 0 |
| Strict | 1,275 | 1,275 | 0 | 0 | 0 |
| Focused | 130 | 129 | 1 | 1 | 0 |
| Fresh | 1,140 | 1,132 | 8 | 1 | 0 |

All 256 previously unresolved rows now have individual native results. The seven unaccepted differences are all in the fresh set (three F7 and four F8).

| Finding | Re-audit result |
| --- | --- |
| F1 | Original NaN slice length and fixed-framing cases match. Fresh NaN and infinity probes also match; see F8 for a separate exact-decimal framing issue. |
| F2 | Original validation and diagnostics match. All 204 new registry calls match, including numeric and boolean permission values, absent, unknown, nothing, Money, non-record inputs to the entry validator, and three entry states. |
| F3 | Original ordered fallback record matches, as do five fresh adapter classifications. |
| F4 | Accepted in [`.migration/progress.md`](../../.migration/progress.md). Still native `17650551237.528869` vs Java `17650551237.528871`, both exit 0 with empty stderr. |
| F5 | The nine fresh overflowing calls (three each of `pv`, `pmt`, `fv`) each emit `[2112]` in both engines. Native runs separately; Java makes the calls in one JVM in separate `GbWarnings.inNewRun` scopes. Three non-overflowing controls emit no warning. |
| F6 | Original source-level exact-to-binary64 narrowing removed on the reviewed Java paths; bounded wide probes did not show large-index corruption. The new F7 and F8 differences mean that exact conversion alone does not establish native parity. |

**F6 code review.** `Finio.sliceSource` uses `wholeSliceNumber` and `boundedSliceIndex`: exact inputs are checked and bounded with integer/decimal arithmetic before conversion to a bounded byte index; the binary64 path is for inexact numbers. `Finio.openText` shares the slicing helpers but steps its cursor by integer bytes consumed; native steps by the original numeric `take`. `Finio.coverage` indexes marks through `GbOps.arrayIndex`. `FinioNacha.setField` uses `GbOps.index` for the record read and `GbOps.arrayIndex` for the replacement. For exact inputs, `arrayIndex` truncates the decimal, verifies the range, then narrows to an int; native indexes the binary64 representation with a C integer cast. Fresh cases include exact and inexact values at or above 2^53 and provenance base offsets on small sources. They exercise bounds and diagnoses, not indexing into a physically large file or list.

### W4-F7 — MEDIUM — Exact-decimal index selects a different record or byte

Use `0.999999999999999945` as the record selector in `finio.source_value({records:["αbcdef","uvwxyz"],offsets:[13,21],format:"test",revision:"audit"},[{concept:"x",offset:1,length:3}],0.999999999999999945,"x")`. Native returns raw `vwx` at byte offset 22; Java selects the first record and returns bytes `b1 62 63` (hex) at offset 14. Both exit 0. Native evaluates the index from its binary64 representation, which rounds this input to 1 before the integer cast. Java's `GbOps.arrayIndex` truncates the exact decimal to 0. The same mechanism changes the gaps returned by `finio.coverage([{offset:0.999999999999999945,length:1}],4)` and the record kind reported by `finio_nacha.set_field` on the payroll fixture (native `batch_header`, Java `file_header`). The adjacent control `0.999999999999999944` matches for these calls.

Sites: `src/eval.c:50187–50189`, `stdlib/finio.bas:389,394,1075`, and `stdlib/finio_nacha.bas:1042`; Java `runtime/GbOps.java:154–161`, `stdlib/Finio.java:284,288,837`, and `stdlib/FinioNacha.java:970` (paths under `java/src/main/java/org/gbasic/migration/`).

### W4-F8 — MEDIUM — Exact fractional widths advance the native and Java framing cursors differently

Print the records from `finio.open_text("αbcdef",{format:"test",revision:"audit",framing:"fixed",record_length:1.000000000000000111})`. Native exits 1 with code 1003 at `stdlib/finio.bas:72:13` (`byte_slice: the start and count must be whole numbers`); Java exits 0 and returns seven one-byte records. The width initially rounds to 1 for the native slice, but native adds the exact `take` to its cursor; the fourth start is `3.000000000000000333`, which reaches `byte_slice` as a non-whole binary64 value. Java advances by the integer slice length and does not encounter that start. At width `0.999999999999999945`, native similarly refuses its fractional final remainder, while Java stops at the end of the byte array. The `finio.read_text` and `finio.read_file` NACHA probes with width `1.000000000000000111` reproduce the same difference through both read paths. Positive integer width 2 matches.

Sites: `stdlib/finio.bas:63–75` and `java/src/main/java/org/gbasic/migration/stdlib/Finio.java:90–98,118`.

### Remaining untested gaps

- No exhaustive nested fields, type combinations, adapter × malformed file × option/write cross-product, or behavior on other locales and architectures. Some success probes project only selected result fields; this is not a complete round-trip audit.
- No huge materialized arrays or files at or above 2^53, no positive infinite or resource-prohibitive `coverage` widths, and no huge `Credit.observe` terms. Wide source/index probes are on bounded fixtures; positive wide coverage lengths may require an impractically long native loop. This is not exhaustive coverage of every numeric combination in every FINIO path.
- No full Finance API sweep, full native gate rerun, or separate earlier-wave CLI sweep; the known native gate failures remain documented in `.migration/progress.md`. Warning replay covers scoped logical runs, not every embedding or concurrent use of the runtime.

## Re-audit at `899bfd7c`

**Round-three verdict: FAIL.** The F7/F8 reproductions matched, but fresh probes found unaccepted FINIO diagnostic differences (F9/F10).

Confirmed the remote migration tip and merged it into PR #70's branch (signed merge `f8a6e331`). Rebuilt the native interpreter and Java. The independent standalone sweep matched all **21/21 Wave 4** and **17/17 earlier-wave** programs on stdout, full stderr and exit status, and both engines' stdout matched their checked-in goldens. Four earlier-wave cases from each of Waves 0–3 cover arrays, accounting, finance and automation; the additional Wave 0 XML positions case exercises an older Java byte-slice caller. See the [capture bundle](wave-4-probes/README.md#re-audit-at-899bfd7c) for case names.

`git diff --name-status 4554ab36..899bfd7c -- '*.bas' '*.gb' '*.gbas' '*.out'` and the corresponding history check returned no paths or commits. In `5130e810..899bfd7c`, the only test changes add cases to `Wave4AuditMatrixTest.java` and add native matrix rows; no existing test or expectation is removed, and the status, output, stderr and diagnostic assertions are retained.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 26903, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

### Round-three probe method

Reran every retained row and generated new numeric-site probes independently of the migration matrix. Each native row ran in its own untrapped process, with a separate one-call JSON diagnostic capture on failure. Java uses isolated logical run scopes. The comparison preserves stdout, library frames, warnings, status and diagnostic code, normalizing only the generated caller filename. The sets overlap.

The boundary generator covers layout and render offsets and lengths; source and field extraction selectors, slice offset/length and base provenance; `coverage` widths, offsets and lengths; fixed-width opening and text/file reads (including offsets); location and loss metadata; and NACHA edits, batch entry indices, and validator record lengths and entity indices. Short NACHA records straddle the static field extent. Controls outside FINIO exercise direct array reading and mutation via the shared numeric index helper and byte slicing with a multibyte string. Values include fractional neighbors of integer rounding thresholds, signed zero, NaN and infinities, values at and around 2^31, 2^53 and 2^63, text, Money, unknown and nothing.

| Probe set | Rows | Match | Differ | Of which accepted (F4) | Unresolved |
| --- | ---: | ---: | ---: | ---: | ---: |
| Bulk | 9,744 | 9,743 | 1 | 1 | 0 |
| Strict | 1,275 | 1,275 | 0 | 0 | 0 |
| Focused | 130 | 129 | 1 | 1 | 0 |
| Previous fresh | 1,140 | 1,139 | 1 | 1 | 0 |
| New boundary | 1,773 | 1,768 | 5 | 0 | 0 |

The original F1–F3 and F5 cases still match. F4 is unchanged and remains the only accepted difference. All seven previously differing F7/F8 rows now match, and the new boundary cases did not reproduce either problem. F6's original prohibition on binary64 narrowing does not describe native array access and byte slicing: the current Java path deliberately uses the native binary64 conversion at those boundaries, not for exact Money arithmetic.

**F7/F8 code review.** `GbOps.arrayIndex` now bounds and narrows the stored-binary64 equivalent (`GbOps.java:155–161`, native `src/eval.c:50187–50189`), including indices between −1 and 0 that truncate to 0 in unguarded array access. `GbOps.byteSlice` applies whole-number and sign checks to the binary64 values before narrowing them (`GbOps.java:164–182`, native `src/eval.c:44000–44025`). `Finio.openText` calls it without converting the framing cursor to an integer and advances by the original numeric slice length (`Finio.java:87–99`). `Finio.sourceValue`, `coverage`, `render`, NACHA `batchTotals`, and `setField` reach the shared helpers. The 128 direct non-FINIO controls matched on the audited Linux build.

### W4-F9 — LOW — FINIO render rejects text offsets and lengths at the wrong column

Run `print finio.render([{concept:"column",offset:"1",length:3}],{column:"ABC"})` after `load finio`, and call the general-value Java `Finio.render` with the equivalent layout. Both exit 1 with code 1003 and the message `a string and a number have no order; = and != answer, the ordering operators do not`. Native reports `stdlib/finio.bas:229:32`; Java reports `229:33`. Four rows reproduce this: numeric and nonnumeric strings in either offset or length. The Java general-value path supplies column 33 when comparing the computed extent against the prior width (`Finio.java:193–198`).

### W4-F10 — LOW — NACHA validation loses the numeric-text warning

Load `finio_all`, `finio` and `finio_nacha`, read `tests/finio/nacha/payroll.ach` with `finio.read_file(finio_all.registry(),path,{})`, set `doc.records[0].byte_length = "1"`, and call `finio_nacha.validate_doc(doc)`. Both engines exit 1 with code 1003 at `stdlib/finio_nacha.bas:749:55`, but native first emits warning `[2122]` at `749:26`, reporting that the number 94 and text `"1"` are not equal. The Java comparison at `FinioNacha.java:548–552` calls `GbOps.compare` directly instead of the class's warning-emitting `validationComparison` helper (lines 737–741). The same direct comparison is present at `5130e810`; this was newly measured, not attributed to the F7/F8 changes. Nonnumeric text still matches as a control.

### Round-three remaining gaps

- Not an exhaustive cross-product of nested values, offsets and lengths, custom adapter callbacks and recognition results, file formats, encodings, or write paths. Success probes sometimes compare selected fields. Static internal indices were not treated as caller-controlled inputs.
- No physically large files or arrays at/above 2^53, no resource-prohibitive positive `coverage` widths or render allocations, no unbounded Finance/Credit terms, and no portability claim about native C casts on other architectures or builds.
- Earlier-wave programs are a sample, not a full CLI sweep. Direct runtime controls exercise the shared Java helpers, not every generated caller or every mutation dispatch. Other locales, the full native gate and the exhaustive Finance library sweep were not run.

## Re-audit at `698bb2e3`

Confirmed that the remote migration branch pointed to `698bb2e3` and merged it
into the audit branch with signed merge `d23b3d8f`. Rebuilt native with `make`
and Java with `mvn -B verify`. All **21/21 Wave 4 programs** and **44/44 sampled
earlier-wave programs** (11 from each of Waves 0–3) matched byte-for-byte
stdout, full stderr, exit status, and the checked-in stdout golden. Earlier
programs were chosen with priority for Java callers of `GbOps`, `GbWarnings`,
and `GbValues`. The [round-four evidence](wave-4-probes/reaudit-698bb2e3/)
lists the programs and retains the per-row captures.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 27090, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The range `899bfd7c..698bb2e3` added 187 native matrix expectations and
removed none. It retains the assertions for exit, stdout, full stderr and
structured diagnostic fields. The only replaced test lines correct the
generated top-level frame name and extract the existing coverage projection.
Neither the net diff nor the path-scoped history from `4554ab36` to
`698bb2e3` showed original `.bas`, `.gb`, `.gbas` or `.out` changes.

### Round-four results and findings

Every row used an isolated untrapped native process and an isolated Java
logical run. A separate native invocation recorded the structured diagnostic
on errors. The sets overlap. Comparison normalizes only their generated caller
filenames, not library frames, sites, messages, warning text, or raw stdout.

| Probe set | Rows | Match | Differ | Of which accepted (F4) | Unresolved |
| --- | ---: | ---: | ---: | ---: | ---: |
| Bulk | 9,744 | 9,743 | 1 | 1 | 0 |
| Strict | 1,275 | 1,275 | 0 | 0 | 0 |
| Focused | 130 | 129 | 1 | 1 | 0 |
| Round-two fresh | 1,140 | 1,139 | 1 | 1 | 0 |
| Round-three boundary | 1,773 | 1,773 | 0 | 0 | 0 |
| Round four | 281 | 281 | 0 | 0 | 0 |

- **F1–F3 and F5:** The retained reproductions still match. **F4:** Native
  still prints `17650551237.528869`, Java `17650551237.528871`; both exit 0
  silently on stderr. The same accepted divergence is present in three
  sets and documented in [.migration/progress.md](../../.migration/progress.md).
  **F6–F8:** The stored-binary64 boundary remains in place and the previous
  F7/F8 reproductions still match.
- **F9:** All four retained text extent cases match. Of the 281 new probes,
  87 cover both render arguments and nested layout/value fields, including
  missing fields, malformed types, negative offsets and byte-length refusals
  in plain, nested and multiline calls. They exercise the corrected field,
  operator and `has` sites in `Finio.render` against
  `stdlib/finio.bas:215–257`. Another 39 rows cover diagnostic positions in
  `layout`, `source_value`, `coverage`, NACHA `batch_totals` and `set_field`.
- **F10:** The retained NACHA record-length row now matches. The new cases
  vary the text at that guard and show that native and Java both emit
  `[2122]` at `stdlib/finio_nacha.bas:749:26` before refusing ordering at
  `749:55` (or emit only the error for nonnumeric text).

Native has **one** `[2122]` emission site, `warn_fmt` in
`eval_comparison` (`src/eval.c:48693`). Its guard requires a number, text
accepted by the plain numeric reader, and `=` or `!=`. Native membership's
`values_equal` returns before reaching it for mixed number/text, and
ordering does not warn. The diff centralizes only `[2122]`; it does not
move `[2121]`, `[2123]`, `[2125]`–`[2128]`. The related shared exactness
warning `[2112]` already uses `GbWarnings` through `GbOps.arithmetic`.
Native issues that code from binary exact-decimal/integer overflow branches
(`src/eval.c:49693,49721`) and separate `abs`, power and list-sum branches
(`45368,45484,47676,47718`); the new controls cover the binary operator
path with overflowing sum, difference and product.

The direct non-FINIO rows compare equality, inequality and ordering with
numeric text on either side; their controls include whitespace, exponents,
wide text, Unicode digits, malformed numbers, NUL, and non-number values.
They call `GbOps.compare` with a caller site counted in source bytes. The
new rows produced **50** `[2122]` emissions across **48** rows and **3**
`[2112]` emissions in each engine's separate stderr captures. Merged-stream
controls confirm that repeat comparisons at one site warn once, distinct
sites warn independently, and `FinioWatch.observations_for` emits again in
a new logical run in the same JVM. The NACHA control checks that
`before` on stdout, `[2122]`, and the terminal error occur in that order.
No new parity finding remained.

### Round-four remaining gaps

- No exhaustive cross-product of nested values, option/adapter/callback
  shapes, encodings, file formats, or read/write paths. Some successful probes
  compare projections, not full round trips.
- No physically large inputs at or above 2^53, resource-prohibitive widths
  or allocations, or exhaustive Finance/Credit terms and API coverage.
- No full earlier-wave CLI or native gate run. The direct operator tests use
  caller-supplied diagnostic positions rather than a Java parser; warning
  policy modes, unscoped or concurrent JVM embedding, other platforms and
  locales were not exhaustively audited.
