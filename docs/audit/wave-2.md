# Wave 2 independent parity audit

**Current verdict: PASS WITH GAPS at `11254766`.** F1–F7 are resolved on their native repros. All 54 Wave 2 goldens still match, and the shared text changes did not regress the exercised controls. Very large and infinite Infer counts remain untested because native times out. No conversion code, tests, or original goldens were changed by this audit.

## Second re-audit at `11254766`

Audited migration tip `11254766b47ce336f179c6a0c3e8b20b00532287` including fix `f8a1cb16`; signed audit-branch merge `ef007adc`. Reviewed the 13-file diff since `cd966c60`. The native sources and Makefile did not change, so I reused the existing native binary. This section supersedes the earlier verdicts.

| Finding | Current result against native |
| --- | --- |
| F1 — Infer refusals | **Resolved.** `nonsense`, `0`, and missing truth match stdout, stderr, exit 1 and structured code/location (`1003 / 20:9`, `2000 / stdlib/ari_discover.bas:951:9`, and `1004 / 24:5` respectively). Negative, fractional and near-integer counts also match. |
| F2 — Profile reads | **Resolved.** Missing path still matches `1004 / 16:5`, empty stdout and exit 1. The original leading `FF` input still produces identical stdout (2684 bytes in the input count), empty stderr and exit 0. |
| F3 — Review corpus refusals | **Resolved.** First branch and first teller missing-file cases still match `1004 / 20:5`, caller frames, empty stdout and exit 1. A directory and an unreadable first report also match. |
| F4 — Worksplicer save | **Resolved.** The regular file `blocked` still produces matching stdout, stderr and exit 1; the library caller gets `1004 / stdlib/acctexport.bas:1725:5`. Missing and read-only destinations and an existing CSV also match. |
| F5 — Monitor Alerts | **Resolved.** Empty frame and short second column still match `1003 / examples/edgar/monitor_alerts.bas:52:31` and `52:53`, respectively, with empty stdout and exit 1. Wrong row types and negative indices also match. |
| F6 — Infer field projection | **Resolved.** With count `1`, `[]` now gives native's `2000 / stdlib/ari_discover.bas:951:9` and `[{}]` gives `1003 / examples/ari_discover_infer.bas:29:27`. Both pairs have identical normalized stderr, empty stdout and exit 1. Arrays containing scalars or nested rows match, including the file-read path reached through a projected record. A missing filename containing raw `FF` gives `1004 / 30:13` and byte-identical plain stderr with `FF` intact. Existing files named with `FF` and with `café😀` both open and produce identical output. |
| F7 — Review output bytes | **Resolved.** The exact leading `FF`, BOM plus `FF`, and incomplete `E2 82` repros now match full stdout byte for byte, with empty stderr and exit 0. I also checked a surrogate byte sequence (`ED A0 80`), an isolated continuation byte, overlong and above-range sequences, valid multibyte characters, an interior `FF`, and leading/interior NUL. Both new Review stdout test oracles (`FF` and `ED A0 80`) match independently generated native bytes. |

Structured refusals were compared against native `--json-diagnostics` and Java exception getters. Stderr comparisons stripped only the checkout prefix from native source paths when needed. Native's JSON diagnostic for a malformed path contains raw non-UTF-8 bytes, so for that probe I compared the structured code/file/coordinates separately from the byte-exact plain message.

### Shared text/runtime regression checks

- An independent pair read `Aé😀日本ΩßZ` and agreed on character/byte counts, slicing and search positions, case conversion, a multibyte regex match, JSON and XML output, a quoted CSV field, and XLSX cell write/readback. The worksheet XML payloads stored the same cell text; this was not a ZIP byte comparison. Separate malformed-text probes agreed on whole-text output, length, byte count, per-character slices and codes, replacement slices and search positions. These included broken sequences adjacent to valid `é` and emoji, surrogate encodings, overlong sequences, and a leading BOM kept by raw `read`. Lenient `decode` and print round-tripped a raw `FF` inside a quoted string.
- BOM-aware paths still skip the mark and emit matching [2132] warnings: Infer at `24:5`, the MD&A sections/prepass readers at `13:9` and `11:5`, and Forensics Beneish at `11:5` and `25:5`. The MD&A results also matched for BOM followed by `FF`.
- Malformed UTF-8 in a declared XML file was refused by both engines, with the same parser-specific diagnostic difference present at `cd966c60`. The legacy Java strict file reader still refuses malformed UTF-8; native raw `read` is byte-oriented, so that API control is not a parity claim. Both JSON decoders still refuse an escaped lone surrogate. For a raw `FF` in a JSON string, native `json_decode` preserves the byte while Java's strict wire helper returns `?`; the same direct Java probe at `cd966c60` returned `?`. This is an existing limitation of that direct helper path, not a regression or a discrepancy in the Wave 2 lenient decoder.
- All **59 Wave 2 standalone baselines** and **54 Wave 2 goldens** matched; all **58 Wave 1 standalone goldens** matched; all **53 sampled Wave 0 stdout goldens** matched. Wave 0 included Unicode bytes/case/character examples, string helpers, path/file operations, BOM, JSON/dialect encoding, XML/HTML and XLSX. The existing accepted native libxml2 ampersand diagnostic on `14_a_readable_report` remains the only stderr difference in this sample; `xlsx_try_open_test` was run with its required scratch argument.
- `python3 tools/migrate_stats.py` left the tree clean; no original `.bas`, `.gb`, `.gbas` or `.out` changed versus `f88d618b`. The three previously added Java test resources remain the only additions with those extensions.

```text
$ mvn -B verify  # from java/
[INFO] Tests run: 1528, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

**New findings: none in scope.** **UNTESTED:** the first re-audit's native timeouts for Infer counts `2^31`, `2^53`, `2^63` and `inf` remain parity unknown (two seconds per process; not repeated). The full native gate, Valgrind, live providers, exhaustive charset/regex/library combinations, other platforms, and Wave 0 programs outside the regression sample were not covered here.

## First re-audit at `cd966c60` (historical)

Audited migration tip `cd966c60d2ccd934310a8af4a98c9c2f134d0761`, including fix `61c1aabb`, merged into the audit branch as signed merge `f2e4e582`. I reviewed the 12-file fix diff since `bd0937b0` and reused the existing native build: the fix did not change the native sources or Makefile. The original audit evidence below is retained as history.

I reran the original repros and compared stdout bytes, stderr and process status; for errors I also compared native `--json-diagnostics` against the Java exception getters using independent callers. The only stderr normalization was stripping the checkout prefix from native source paths. The new seven-case `Wave2AuditRefusalsTest` suite asserts concrete stdout, diagnostics, structured fields and exit statuses. Its expected values come from test constants, not the Java run under test, and the original repros below match the independently reproduced native results.

| Original finding | Disposition and evidence |
| --- | --- |
| F1 — Infer | **Resolved.** `nonsense` gives `1003 / examples/ari_discover_infer.bas:20:9` (invalid numeric string); `0` gives `2000 / stdlib/ari_discover.bas:951:9` (no sources). Both exit 1 with empty stdout on both engines; the spec now says the zero case raises before printing. Missing truth also matches (`1004 / examples/ari_discover_infer.bas:24:5`). |
| F2 — Profile | **Resolved.** `w2-missing.rpt` gives `1004 / examples/ari_discover_profile.bas:16:5`, exit 1 and empty stdout. Prepending `FF` to the report yields the same full stdout (including 2684 bytes in its count), empty stderr and exit 0. BOM, BOM followed by `FF`, incomplete UTF-8 and NUL variants also match. |
| F3 — Review | **Resolved for the missing corpus repro.** A missing first branch report and a missing first teller report give `1004 / examples/ari_discover_review.bas:20:5` with matching caller frames at `20:5`, `28:9` and `63:5` or `71:5` respectively. Both engines exit 1 with empty stdout. Directory and unreadable first reports also match. See F7 for a separate byte-output failure. |
| F4 — Worksplicer | **Resolved.** A regular file named `blocked` yields `1004 / stdlib/acctexport.bas:1725:5` with the native `temp_file: 'in' names blocked, which is not a directory` diagnostic, matching stdout and exit 1. Missing and empty destinations, `blocked/`, a read-only directory, and a preexisting `customers.csv` also match. Successful save still matches all 14 artifacts byte for byte. |
| F5 — Monitor Alerts | **Resolved.** Index 0 into the empty frame gives `1003 / examples/edgar/monitor_alerts.bas:52:31` with the same diagnostic, empty stdout and exit 1. A short `kind` column locates the error at `52:53` instead. Negative index, missing fields, wrong field container and wrong row type probes also agree, including accepted record/number cell values and rows with omitted fields. The normal library harness matches both streams and exit 0. |

Additional controls: Infer matched negative, fractional, NaN, hex, leading/trailing-space and near-integer exact decimal counts, plus malformed JSON, a BOM warning ([2132] at `24:5`), missing fields, wrong scalar types, and unreadable and directory truth paths. Profile matched an unreadable file, a directory, an empty path and a file used as a path component. Review matched BOM-only, leading NUL and an interior NUL. Permission probes ran as an unprivileged user.

### F6 — MEDIUM — Infer reports a different refusal for an array-root truth file

In a scratch tree, replace `examples/fixtures/ari_discover/truth.json` with exactly `[]`, then run the native and Java Infer entry points as below with argument `1`. Both produce empty stdout and exit 1. Stderr (checkout prefix omitted) and structured code differ:

| Engine | Code | Stderr |
| --- | ---: | --- |
| Native | 2000 | `runtime error at stdlib/ari_discover.bas:951:9: ari_discover.profile_corpus: no sources` |
| Java | 1003 | `runtime error at examples/ari_discover_infer.bas:28:14: field access expects a record` |

With `[{}]` instead, native returns `1003` at [`examples/ari_discover_infer.bas:29:27`](../../examples/ari_discover_infer.bas#L29) for `field access expects a record`; Java still reports `28:14`. Scalar roots (`null`, booleans, a number, a string) and an empty record are matching refusal controls. The array-root case reaches native's count/inference path or the later element-field access, whereas Java refuses the root at its first field lookup.

### F7 — MEDIUM — Review rewrites malformed report bytes in printed excerpts

Copy the full ARI fixture tree and `examples/ari_discover_review.bas` to a scratch tree. Prepend byte `FF` to `examples/fixtures/ari_discover/01_branch_activity.rpt`, then run Review with no arguments. Both exit 0 with empty stderr. In stdout line 349, the excerpt begins with the following bytes (starting at the opening quote):

```text
native  22 ff 42 52 41 4e 43 48   ("<FF>BRANCH)
Java    22 3f 42 52 41 4e 43 48   ("?BRANCH)
```

BOM followed by `FF` also reproduces the substitution (both preserve the BOM); bytes `E2 82` before the heading become `3F 3F` on Java. BOM alone is a matching control. The loader no longer refuses these bytes, but the excerpt printed by [`ari_discover.explain`](../../stdlib/ari_discover.bas#L3774) is not byte-identical. This is not the missing-file refusal in F3.

### Regression coverage and limits

- All **59 Wave 2 standalone baselines** matched stdout, stderr and exit 0; all **54 Wave 2 goldens** matched native and Java byte for byte. The Monitor Alerts library was run through its harness, not as a standalone Java class. All **58 Wave 1 standalone goldens** matched both engines; five Wave 0 goldens also matched (`read_lines_test`, `xlsx_formula_test`, `xml_form4_test`, `xml_hard_cases_test`, `xml_parse_html_test`).
- `python3 tools/migrate_stats.py` left no diff. Against `f88d618b`, no original `.bas`, `.gb`, `.gbas` or `.out` changed; the only paths with these extensions in the diff are the same three added Java test resources listed below.
- Local `mvn -B verify` from `java/`: `[INFO] Tests run: 1525, Failures: 0, Errors: 0, Skipped: 0`; `[INFO] BUILD SUCCESS`.
- **UNTESTED:** Infer counts `2147483648` (`2^31`), `9007199254740992` (`2^53`), `9223372036854775808` (`2^63`) and `inf` all timed out natively with the tracked corpus at a **2-second per-process limit**. These runs do not establish parity. The original audit's limits below (including the full native gate, Valgrind, live providers and exhaustive previous-wave/library coverage) still apply.

## Original audit at `bd0937b0`

Audited migration tip: `bd0937b053180e0b47a5f1d529da174c01210f17` (PRs #48–#56). Originals comparison base: `f88d618b8189937513e1a7ac03e595ea50f088aa`. Scope is the nine Wave 2 batches in [batches.json](../../.migration/batches.json). Applied the independent parity-audit procedure using gBASIC semantics, not PRO/5 semantics. No separate customer inputs were supplied.

## Evidence

| Check | Independent result |
| --- | --- |
| Inventory | 67/67 source files, manifest Java package/classes, dedicated specs and golden or branch tests; no Wave 2 deferrals. Of these, 59 are executables and 8 are library/policy units, including `monitor_alerts`. |
| Standalone execution | All 59 default standalone runs: identical stdout, stderr and exit 0. All 54 manifest `.out` files: byte-identical to both native and Java. No text trimming, line-ending conversion, or numeric rounding in these comparisons. |
| Java build | From `java/`, `mvn -B verify`: `[INFO] Tests run: 1518, Failures: 0, Errors: 0, Skipped: 0`; `[INFO] BUILD SUCCESS`. This is local evidence, not CI. |
| Native build | `make -j4` with Bison, PCRE2, pkg-config, libxml2, libcurl and libssl development packages installed. `./gbasic --version`: `gBASIC (Good BASIC) 1.0.0-rc1+bd0937b0`. XML, XLSX and curl were built. |
| Originals | `git diff --name-status f88d618b bd0937b0 -- '*.bas' '*.gb' '*.gbas' '*.out'` lists only three additions under `java/src/test/resources/`: `wave-2-08-diagnostics.bas`, `wave-2-08-native.bas` and `wave-2-08-pain-write.bas`. No original was modified, moved or deleted. |

I ran native and Java as separate processes with stdin closed, UTC and `JDK_JAVA_OPTIONS` unset. From the repository root, use `GBASIC_PATH=stdlib ./gbasic <source> [args]` and `env -u JDK_JAVA_OPTIONS java -cp java/target/classes <manifest-package>.<class> [args]`. For fixture changes I copied originals to a scratch tree. For the **180 diagnostic probe pairs** below I used absolute `GBASIC_PATH` and stripped only the checkout prefix from native source paths in stderr (5 strict stderr matches; 180 after this path-only normalization). That is separate from the unnormalized standalone baseline comparisons.

### Library, boundary and negative cases

- **Deposits, Lending, AriAdvisor:** Auditor-written calls to `deposits.account`, `lending.loan` and `ari_advisor.evidence` reproduced missing balance, numeric-not-Money balance, missing rate, numeric-not-Money principal, and unrecognized advisor option `sample`. Native `--json-diagnostics` and caught Java exception getters agreed on subcode `2000`, message, and library coordinates respectively `deposits.bas:36:17`, `40:13`, `lending.bas:47:17`, `51:13`, and `ari_advisor.bas:95:13`. Native `run_deposits.sh` reported `13 checks, 0 failed`; `run_lending.sh` reported `14 checks, 0 failed`; `run_ari_advisor.sh` reported `all cases passed` (includes fixture replay, not a live provider).
- **Scoring, Decision, Insight, FinioPain001:** Ran every case in `java/src/test/resources/wave-2-08-diagnostics.tsv` through native `wave-2-08-diagnostics.bas` and `AutomationLabDiagnosticsTest.main`. All 180 stdout/status pairs and normalized stderr pairs matched. These drivers execute the functions; they do not print the oracle data. Also ran `wave-2-08-native.bas` against `AutomationLabLibraryWitness analytics`: stdout and stderr matched byte for byte, exit 0, including [2112] at `stdlib/scoring.bas:446:21` and `447:21`. In additional direct probes, Scoring binned `0.99999999999999999`, `1.00000000000000001`, `2147483648` and `9007199254740993` across cuts `1`, `2147483648`, `9007199254740992` identically. `scoring.log_odds_of({offset:0,factor:0},1)`, `decision.quantity({model:9})` and `insight.weigh({},[{name:"a"}])` agreed on structured subcodes and locations: `1002 / scoring.bas:430:34`, `2000 / decision.bas:376:17`, and `2000 / insight.bas:562:13` respectively. Native suites: `run_scoring: 10 checks, 0 failed`, `run_decision: 45 checks, 0 failed`, `run_hypothesis: 14 checks, 0 failed`.
- **Payments and Monitor:** Native and Java `revisions()` agreed. Ran `wave-2-08-pain-write.bas` and `AutomationLabLibraryWitness write` with tracked payment XML, then XML prefixed with UTF-8 BOM: byte-identical written artifacts, empty console streams, exit 0. Inserting byte `FF` immediately before the first `</Nm>` yielded no file, exit 1, empty stdout and the same `finio_pain001.bas:82:5` diagnostic and caller frames after stripping the checkout prefix. The native `examples/edgar/monitor_harness_test.bas` and Java `AutomationLabLibraryWitness monitor` matched both streams and exit 0, including [2102] at `examples/edgar/monitor_alerts.bas:51:5`. Direct empty frame and severity outputs matched; invalid frame indexing did not (F5).
- **File mutations:** MD&A Sections and Prepass matched for each of FY2025 prefixed with BOM, `FF`, or both. Located [2132] matched byte for byte at `examples/mdna_sections_test.bas:13:9` and `examples/mdna_prepass_test.bas:11:5`; invalid-only prefix emitted no warning. Forensics Beneish matched on the same three prefixes on `beneish_boeing_fixture.json` and on replacement with `{"facts":17}` or `{}` (the last two emit matching nested diagnostics at `fundamentals.bas:64:20` and `63:21`). Replacing the worksheet ZIP with `not a zip`, setting Clean B2 to inline text `ten`, or setting it to numeric `9223372036854775808` gave identical native/Java stdout, stderr and statuses for Recipe 08.
- **Other CLI arguments:** All 24 top-level ARI report fixtures passed the three-way stream/status comparison for Profile. Infer counts `2` and `2.5` matched; zero and non-numeric arguments did not (F1). Worksplicer writing to an existing directory named `save` matched both streams, status and all 14 artifacts byte for byte, including the non-ASCII customer data. Writing to a regular file instead failed parity (F4).

### Generated Stats, precision and regression checks

- `python3 tools/migrate_stats.py` followed by `git status --porcelain` produced no changes. The generated Wave 2 edit in `StatsDistributions.java` changes the source site used for the last logarithm in `negbinom_pmf`: the generator attaches native's enclosing product site. The RNG algorithm in `StatsSemantics` and public entry points in `Stats` are hand-written, not emitted by the generator. I ran all 24 Wave 2 Stats/cookbook stdout goldens through the generated or generated-backed implementations and all five original `stats_native_*.bas` witnesses against the tracked stdout/stderr/status, including [2112] at `stats.bas:1858:30` and `matrix.bas:65:37`. Java executed the fixture assertions in Maven.
- For independent RNG calls, seed both engines with `42`. Compared bounded draws followed by an unbounded draw for `[0,12]`, `[-7,2147483648]`, `[0,9007199254740993]`, `[0,9223372036854775808]`, `[-6917529027641081856,6917529027641081856]`, `[0,11529215046068469760]` (two bounded draws), and `[0,18446744073709551616]`. Output bytes and exit 0 matched; both emitted no stderr. Two refusals (`[1.125,4]`, `[9,3]`) agreed on message, exit 1, empty stdout and structured `1003` at the probe's `2:1`. The `2^64` width result is Linux/x86-64 evidence, not a portable C conversion guarantee.
- Reviewed Wave 2 production changes for placeholder bodies, golden reads and Money/decimal conversions, and examined the mapped golden and representative branch assertions. No stub, replay of entire golden output, or test-only output rounding was found. Program-output rounding present in the original demos is part of the golden contract, not test normalization. Deposits, Lending, payment sums and marked workbook Money use fixed-point/exact decimal paths. Tagged decimal/integer guards and exact comparisons remain distinct from documented binary64 statistical operations, general worksheet-number reads, and non-money ratio results. No additional Money-to-double calculation was found on the reviewed paths. This is not a proof for every imported helper.
- **Wave 0/1 controls:** The full Java suite included the existing runtime and earlier-wave tests. An independent replay of 58 Wave 1 standalone tracked goldens matched stdout, stderr, and exit status; the targeted earlier `xlsx_formula_test`, `xml_form4_test`, `xml_hard_cases_test` and `xml_parse_html_test` goldens also matched both engines. `GbFs.readJoinedLines` is a new located byte-preserving API; legacy `readLines` still returns decoded strings with its old unlocated BOM wording and strict UTF-8 failure. HTML byte decoding is a separate input path that feeds the shared HTML parser; it does not change existing XML entry signatures. XLSX native-number grid access is opt-in; serialization now writes Money metadata even for styled Money and may remove old decimal markers, so it is not literally a byte-only addition to XLSX output. Existing workbook formula/round-trip tests and the new workbook tests executed. No regression was observed in these controls; no full differential comparison of every earlier-wave behavior or old workbook byte representation was performed.

## Original findings (resolved at `cd966c60`)

**5 MEDIUM; 0 HIGH; 0 LOW.** In the repros below, run with the native/Java commands above and the class from the table. File references in diagnostics below use repository-relative paths where stated; native may prefix `stdlib` with the checkout path when `GBASIC_PATH` is absolute.

### F1 — MEDIUM — Infer drops located diagnostics; its zero-input spec predicts the wrong branch

Run `examples/ari_discover_infer.bas` / `examples.AriDiscoverInfer` with `nonsense` and then `0`. Both processes emit no stdout and exit 1 on each run. Native input conversion at [line 20](../../examples/ari_discover_infer.bas#L20) produces:

```text
runtime error at examples/ari_discover_infer.bas:20:9: number conversion failed: invalid numeric string
```

Java at [line 29](../../java/src/main/java/org/gbasic/migration/examples/AriDiscoverInfer.java#L29) instead begins stderr with:

```text
Exception in thread "main" java.lang.NumberFormatException: Expected decimal number: nonsense
```

For `0`, the native diagnostic is `runtime error at stdlib/ari_discover.bas:951:9: ari_discover.profile_corpus: no sources` (checkout prefix omitted). Java begins `Exception in thread "main" org.gbasic.migration.runtime.GbError: ari_discover.profile_corpus: no sources`. The [spec](../specs/ari_discover_infer.md) claims vector ADI-V03 reaches both printed refusal branches; native stops before either heading. In a copied tree without `truth.json`, native emits a located file error at `examples/ari_discover_infer.bas:24:5`; Java throws `UncheckedIOException: java.nio.file.NoSuchFileException: examples/fixtures/ari_discover/truth.json` from `AriDiscoverInfer.java:89`. Existing example tests exercise default/count 2, not these paths.

### F2 — MEDIUM — Profile rejects byte input that native accepts and exposes raw file exceptions

Run `examples/ari_discover_profile.bas` / `examples.AriDiscoverProfile` with argument `w2-missing.rpt` (absent). Both exit 1 with no stdout. Native stderr:

```text
runtime error at examples/ari_discover_profile.bas:16:5: could not read file: w2-missing.rpt (No such file or directory)
```

Java stderr begins `Exception in thread "main" java.io.UncheckedIOException: java.nio.file.NoSuchFileException: w2-missing.rpt`. Also run without arguments in a copied tree after prepending a single byte `FF` to `examples/fixtures/ari_discover/01_branch_activity.rpt`. Native exits 0 with empty stderr; stdout starts `source: source` then `  physical lines   61   (2684 bytes)`. Java emits no stdout, exits 1 and starts stderr with `Exception in thread "main" java.io.UncheckedIOException: java.nio.charset.MalformedInputException: Input length = 1`. BOM alone matched; BOM followed by `FF` still fails in Java. Native reads byte text at [line 16](../../examples/ari_discover_profile.bas#L16); [Java lines 31–33](../../java/src/main/java/org/gbasic/migration/examples/AriDiscoverProfile.java#L31) decode strictly and wrap I/O errors. The spec says file errors propagate but does not document the malformed-byte behavior change.

### F3 — MEDIUM — Review exposes raw exception when a corpus member is missing

From a scratch working directory containing only a copy of `examples/ari_discover_review.bas` at the same relative path, run both entry points with no arguments; point `GBASIC_PATH` and the Java classpath at the checkout. Both exit 1 with empty stdout. Native stderr:

```text
runtime error at examples/ari_discover_review.bas:20:5: could not read file: examples/fixtures/ari_discover/01_branch_activity.rpt (No such file or directory)
  in slurp  examples/ari_discover_review.bas:20:5
  in load_corpus  examples/ari_discover_review.bas:28:9
  in main  examples/ari_discover_review.bas:63:5
```

Java starts with `Exception in thread "main" java.io.UncheckedIOException: java.nio.file.NoSuchFileException: examples/fixtures/ari_discover/01_branch_activity.rpt`, then a Java stack trace from [AriDiscoverReview.java:34](../../java/src/main/java/org/gbasic/migration/examples/AriDiscoverReview.java#L34). Valid fixtures and the spec's caught unmatched-decision refusal are not implicated.

### F4 — MEDIUM — Worksplicer save refusal differs on a file used as a directory

In separate scratch working directories create a regular file named `blocked` (`printf 'not a directory' > blocked`); run `examples/acctexport/worksplicer_month.bas` / `examples.acctexport.WorksplicerMonth` with argument `blocked`. Both exit 1 after identical stdout. The save call at [worksplicer_month.bas:80](../../examples/acctexport/worksplicer_month.bas#L80) yields native stderr:

```text
runtime error at stdlib/acctexport.bas:1725:5: temp_file: 'in' names blocked, which is not a directory. For a temp file beside it, use directory_name(...)
```

Java stderr starts `Exception in thread "main" java.lang.IllegalArgumentException: acctexport.save: the folder 'blocked' does not exist` from `Acctexport.java:1917`, propagated by [WorksplicerMonth.java:134](../../java/src/main/java/org/gbasic/migration/examples/acctexport/WorksplicerMonth.java#L134). The file exists; the failure is not the missing-folder case. Existing successful-save coverage does not exercise this refusal.

### F5 — MEDIUM — Monitor alert indexing loses native structured error

Native probe, using an explicit absolute `load`:

```basic
load monitor_alerts from "/home/ubuntu/repos/gbasic/examples/edgar/monitor_alerts.bas"
print monitor_alerts.key(monitor_alerts.frame([]), 0)
```

Java caller: `MonitorAlerts.load(); GbPrint.print(MonitorAlerts.key(MonitorAlerts.frame(java.util.List.of()), 0));`. Both exit 1 with no stdout. Native `--json-diagnostics` reports `GB_DIAG_RUNTIME_ERROR`, subcode `1003`, [monitor_alerts.bas:52:31](../../examples/edgar/monitor_alerts.bas#L52), message `array index out of range`. Java instead throws `java.lang.IndexOutOfBoundsException: Index 0 out of bounds for length 0` from [MonitorAlerts.java:49](../../java/src/main/java/org/gbasic/migration/examples/edgar/MonitorAlerts.java#L49), without source or structured fields. The separately reproduced library-load [2102] note is not the failure. The spec describes unhandled indexing errors but the corresponding refusal is not covered by the happy synthetic stream.

## Accepted divergences and limits

- No finding for the documented exact-Money/decimal behavior (including W2-06-01), libxml2/StAX wording for the documented malformed pain.001 and empty-FY2024 cases, legacy unmapped rare regex diagnostics or Fake lognormal last-digit behavior. Ordinary payment errors in the 180-pair set and the interior invalid-UTF-8 write probe matched; the accepted StAX fallback case is separate. I did not independently re-sweep every accepted-divergence vector.
- All 67 programs had a native path exercised; the monitor policy had a library caller rather than a direct Java `main`. Specs identify principal branches and edges; mapping a unit to a test does not establish complete branch coverage. F1 is a directly contradicted spec vector; the other findings identify omitted or under-specified failure behavior.
- Not exercised independently: live provider calls from AriAdvisor, every native/exported library edge (including some inherited Finio write-policy and XML helpers), every workbook and HTML mutation or charset, Windows/other ABI behavior, all previous-wave regression scenarios, or the full native gate. Native suite Valgrind tiers skipped because Valgrind was not installed. No public service was required for the recorded cases.

## Per-program results

Java names are relative to `org.gbasic.migration`. **G** = PASS on both native/Java default execution and the original golden. **E** = PASS on native/Java default execution without a manifest golden. **L** = PASS on the named library witnesses and probes. **FAIL** overrides the matching baseline for the cited case. PASS is limited to the evidence described above.

| # | Batch | Original source | Assigned Java class | Spec | Java suite | Outcome |
| --- | --- | --- | --- | --- | --- | --- |
| 1 | 01 | `examples/finance_cookbook/01_a_loan_payment.bas` | `examples.finance_cookbook.Example01ALoanPayment` | [01_a_loan_payment.md](../specs/01_a_loan_payment.md) | FinanceCookbookTest | G |
| 2 | 01 | `examples/finance_cookbook/02_the_five_solvers.bas` | `examples.finance_cookbook.Example02TheFiveSolvers` | [02_the_five_solvers.md](../specs/02_the_five_solvers.md) | FinanceCookbookTest | G |
| 3 | 01 | `examples/finance_cookbook/03_which_rate.bas` | `examples.finance_cookbook.Example03WhichRate` | [03_which_rate.md](../specs/03_which_rate.md) | FinanceCookbookTest | G |
| 4 | 01 | `examples/finance_cookbook/04_amortization.bas` | `examples.finance_cookbook.Example04Amortization` | [04_amortization.md](../specs/04_amortization.md) | FinanceCookbookTest | G |
| 5 | 01 | `examples/finance_cookbook/05_is_it_worth_it.bas` | `examples.finance_cookbook.Example05IsItWorthIt` | [05_is_it_worth_it.md](../specs/05_is_it_worth_it.md) | FinanceCookbookTest | G |
| 6 | 01 | `examples/finance_cookbook/06_real_dates.bas` | `examples.finance_cookbook.Example06RealDates` | [06_real_dates.md](../specs/06_real_dates.md) | FinanceCookbookTest | G |
| 7 | 01 | `examples/finance_cookbook/07_day_counts.bas` | `examples.finance_cookbook.Example07DayCounts` | [07_day_counts.md](../specs/07_day_counts.md) | FinanceCookbookTest | G |
| 8 | 01 | `examples/finance_cookbook/08_when_the_answer_is_not_alone.bas` | `examples.finance_cookbook.Example08WhenTheAnswerIsNotAlone` | [08_when_the_answer_is_not_alone.md](../specs/08_when_the_answer_is_not_alone.md) | FinanceCookbookTest | G |
| 9 | 01 | `examples/finance_cookbook/09_leases_and_balloons.bas` | `examples.finance_cookbook.Example09LeasesAndBalloons` | [09_leases_and_balloons.md](../specs/09_leases_and_balloons.md) | FinanceCookbookTest | G |
| 10 | 02 | `examples/forensics_beneish_test.bas` | `examples.ForensicsBeneishTest` | [forensics_beneish_test.md](../specs/forensics_beneish_test.md) | ForensicsExamplesParityTest | G |
| 11 | 02 | `examples/forensics_events_test.bas` | `examples.ForensicsEventsTest` | [forensics_events_test.md](../specs/forensics_events_test.md) | ForensicsExamplesParityTest | G |
| 12 | 02 | `examples/forensics_flags_test.bas` | `examples.ForensicsFlagsTest` | [forensics_flags_test.md](../specs/forensics_flags_test.md) | ForensicsExamplesParityTest | G |
| 13 | 02 | `examples/forensics_distress_test.bas` | `examples.ForensicsDistressTest` | [forensics_distress_test.md](../specs/forensics_distress_test.md) | ForensicsExamplesParityTest | G |
| 14 | 02 | `examples/forensics_scores_test.bas` | `examples.ForensicsScoresTest` | [forensics_scores_test.md](../specs/forensics_scores_test.md) | ForensicsExamplesParityTest | G |
| 15 | 03 | `examples/cookbook_econ_test.bas` | `examples.CookbookEconTest` | [cookbook_econ_test.md](../specs/cookbook_econ_test.md) | Wave2StatsExamplesTest | G |
| 16 | 03 | `examples/cookbook_social_test.bas` | `examples.CookbookSocialTest` | [cookbook_social_test.md](../specs/cookbook_social_test.md) | Wave2StatsExamplesTest | G |
| 17 | 03 | `examples/stats_arima_mle_test.bas` | `examples.StatsArimaMleTest` | [stats_arima_mle_test.md](../specs/stats_arima_mle_test.md) | Wave2StatsExamplesTest | G |
| 18 | 03 | `examples/stats_arima_test.bas` | `examples.StatsArimaTest` | [stats_arima_test.md](../specs/stats_arima_test.md) | Wave2StatsExamplesTest | G |
| 19 | 03 | `examples/stats_cluster_test.bas` | `examples.StatsClusterTest` | [stats_cluster_test.md](../specs/stats_cluster_test.md) | Wave2StatsExamplesTest | G |
| 20 | 03 | `examples/stats_correlation_test.bas` | `examples.StatsCorrelationTest` | [stats_correlation_test.md](../specs/stats_correlation_test.md) | Wave2StatsExamplesTest | G |
| 21 | 03 | `examples/stats_dist_test.bas` | `examples.StatsDistTest` | [stats_dist_test.md](../specs/stats_dist_test.md) | Wave2StatsExamplesTest | G |
| 22 | 03 | `examples/stats_distribution_test.bas` | `examples.StatsDistributionTest` | [stats_distribution_test.md](../specs/stats_distribution_test.md) | Wave2StatsExamplesTest | G |
| 23 | 04 | `examples/stats_econ_test.bas` | `examples.StatsEconTest` | [stats_econ_test.md](../specs/stats_econ_test.md) | StatsExamplesParityTest | G |
| 24 | 04 | `examples/stats_expdesign_test.bas` | `examples.StatsExpdesignTest` | [stats_expdesign_test.md](../specs/stats_expdesign_test.md) | StatsExamplesParityTest | G |
| 25 | 04 | `examples/stats_garch_test.bas` | `examples.StatsGarchTest` | [stats_garch_test.md](../specs/stats_garch_test.md) | StatsExamplesParityTest | G |
| 26 | 04 | `examples/stats_glm_factors_test.bas` | `examples.StatsGlmFactorsTest` | [stats_glm_factors_test.md](../specs/stats_glm_factors_test.md) | StatsExamplesParityTest | G |
| 27 | 04 | `examples/stats_glm_test.bas` | `examples.StatsGlmTest` | [stats_glm_test.md](../specs/stats_glm_test.md) | StatsExamplesParityTest | G |
| 28 | 04 | `examples/stats_inference_test.bas` | `examples.StatsInferenceTest` | [stats_inference_test.md](../specs/stats_inference_test.md) | StatsExamplesParityTest | G |
| 29 | 04 | `examples/stats_mediation_test.bas` | `examples.StatsMediationTest` | [stats_mediation_test.md](../specs/stats_mediation_test.md) | StatsExamplesParityTest | G |
| 30 | 04 | `examples/stats_normal_test.bas` | `examples.StatsNormalTest` | [stats_normal_test.md](../specs/stats_normal_test.md) | StatsExamplesParityTest | G |
| 31 | 05 | `examples/stats_ols_test.bas` | `examples.StatsOlsTest` | [stats_ols_test.md](../specs/stats_ols_test.md) | StatsExamplesParityTest | G |
| 32 | 05 | `examples/stats_optimize_test.bas` | `examples.StatsOptimizeTest` | [stats_optimize_test.md](../specs/stats_optimize_test.md) | StatsExamplesParityTest | G |
| 33 | 05 | `examples/stats_power_test.bas` | `examples.StatsPowerTest` | [stats_power_test.md](../specs/stats_power_test.md) | StatsExamplesParityTest | G |
| 34 | 05 | `examples/stats_proportions_test.bas` | `examples.StatsProportionsTest` | [stats_proportions_test.md](../specs/stats_proportions_test.md) | StatsExamplesParityTest | G |
| 35 | 05 | `examples/stats_reliability_test.bas` | `examples.StatsReliabilityTest` | [stats_reliability_test.md](../specs/stats_reliability_test.md) | StatsExamplesParityTest | G |
| 36 | 05 | `examples/stats_resample_test.bas` | `examples.StatsResampleTest` | [stats_resample_test.md](../specs/stats_resample_test.md) | StatsExamplesParityTest | G |
| 37 | 05 | `examples/stats_robust_se_test.bas` | `examples.StatsRobustSeTest` | [stats_robust_se_test.md](../specs/stats_robust_se_test.md) | StatsExamplesParityTest | G |
| 38 | 05 | `examples/stats_timeseries_test.bas` | `examples.StatsTimeseriesTest` | [stats_timeseries_test.md](../specs/stats_timeseries_test.md) | StatsExamplesParityTest | G |
| 39 | 06 | `examples/xlsx_consolidate_test.bas` | `examples.XlsxConsolidateTest` | [xlsx_consolidate_test.md](../specs/xlsx_consolidate_test.md) | WorkbooksWave206Test | G |
| 40 | 06 | `examples/xlsx_cookbook/10_consolidate_many_sheets.bas` | `examples.xlsx_cookbook.Example10ConsolidateManySheets` | [10_consolidate_many_sheets.md](../specs/10_consolidate_many_sheets.md) | WorkbooksWave206Test | G |
| 41 | 06 | `examples/xlsx_cookbook/08_sheet_to_frame.bas` | `examples.xlsx_cookbook.Example08SheetToFrame` | [08_sheet_to_frame.md](../specs/08_sheet_to_frame.md) | WorkbooksWave206Test | G |
| 42 | 06 | `examples/xlsx_cookbook/09_messy_sheet.bas` | `examples.xlsx_cookbook.Example09MessySheet` | [09_messy_sheet.md](../specs/09_messy_sheet.md) | WorkbooksWave206Test | G |
| 43 | 06 | `examples/xlsx_grid_test.bas` | `examples.XlsxGridTest` | [xlsx_grid_test.md](../specs/xlsx_grid_test.md) | WorkbooksWave206Test | G |
| 44 | 07 | `examples/acctexport/every_profile.bas` | `examples.acctexport.EveryProfile` | [every_profile.md](../specs/every_profile.md) | Wave207AcctexportExamplesTest | E |
| 45 | 07 | `examples/acctexport/worksplicer_month.bas` | `examples.acctexport.WorksplicerMonth` | [worksplicer_month.md](../specs/worksplicer_month.md) | Wave207AcctexportExamplesTest | E; F4 resolved |
| 46 | 07 | `examples/ari_discover_infer.bas` | `examples.AriDiscoverInfer` | [ari_discover_infer.md](../specs/ari_discover_infer.md) | Wave207AcctexportExamplesTest | E; F1/F6 resolved |
| 47 | 07 | `examples/ari_discover_profile.bas` | `examples.AriDiscoverProfile` | [ari_discover_profile.md](../specs/ari_discover_profile.md) | Wave207AcctexportExamplesTest | E; F2 resolved |
| 48 | 07 | `examples/ari_discover_review.bas` | `examples.AriDiscoverReview` | [ari_discover_review.md](../specs/ari_discover_review.md) | Wave207AcctexportExamplesTest | E; F3/F7 resolved |
| 49 | 07 | `stdlib/ari_advisor.bas` | `stdlib.AriAdvisor` | [ari_advisor.md](../specs/ari_advisor.md) | AriAdvisorTest | L |
| 50 | 07 | `stdlib/deposits.bas` | `stdlib.Deposits` | [deposits.md](../specs/deposits.md) | DepositsTest | L |
| 51 | 07 | `stdlib/lending.bas` | `stdlib.Lending` | [lending.md](../specs/lending.md) | LendingTest | L |
| 52 | 08 | `examples/automation_lab/01_sales_decline.bas` | `examples.automation_lab.Example01SalesDecline` | [01_sales_decline.md](../specs/01_sales_decline.md) | AutomationLabMigrationTest | G |
| 53 | 08 | `examples/edgar/monitor_alerts.bas` | `examples.edgar.MonitorAlerts` | [monitor_alerts.md](../specs/monitor_alerts.md) | AutomationLabLibraryTest | L; F5 resolved |
| 54 | 08 | `stdlib/finio_pain001.bas` | `stdlib.FinioPain001` | [finio_pain001.md](../specs/finio_pain001.md) | AutomationLabLibraryTest, AutomationLabDiagnosticsTest | L |
| 55 | 08 | `stdlib/scoring.bas` | `stdlib.Scoring` | [scoring.md](../specs/scoring.md) | AutomationLabLibraryTest, AutomationLabDiagnosticsTest | L |
| 56 | 08 | `stdlib/decision.bas` | `stdlib.Decision` | [decision.md](../specs/decision.md) | AutomationLabLibraryTest, AutomationLabDiagnosticsTest | L |
| 57 | 08 | `stdlib/insight.bas` | `stdlib.Insight` | [insight.md](../specs/insight.md) | AutomationLabLibraryTest, AutomationLabDiagnosticsTest | L |
| 58 | 08 | `examples/mdna_panel_test.bas` | `examples.MdnaPanelTest` | [mdna_panel_test.md](../specs/mdna_panel_test.md) | AutomationLabMigrationTest | G |
| 59 | 08 | `examples/mdna_prepass_test.bas` | `examples.MdnaPrepassTest` | [mdna_prepass_test.md](../specs/mdna_prepass_test.md) | AutomationLabMigrationTest | G |
| 60 | 09 | `examples/mdna_sections_test.bas` | `examples.MdnaSectionsTest` | [mdna_sections_test.md](../specs/mdna_sections_test.md) | MdnaScheduleWaveTest | G |
| 61 | 09 | `examples/schedule_test.bas` | `examples.ScheduleTest` | [schedule_test.md](../specs/schedule_test.md) | MdnaScheduleWaveTest | G |
| 62 | 09 | `examples/datetime_cookbook/09_convention_layout.bas` | `examples.datetime_cookbook.Example09ConventionLayout` | [09_convention_layout.md](../specs/09_convention_layout.md) | MdnaScheduleWaveTest | G |
| 63 | 09 | `examples/datetime_cookbook/10_appointment_slots.bas` | `examples.datetime_cookbook.Example10AppointmentSlots` | [10_appointment_slots.md](../specs/10_appointment_slots.md) | MdnaScheduleWaveTest | G |
| 64 | 09 | `examples/money_cookbook/06_a_loan.bas` | `examples.money_cookbook.Example06ALoan` | [06_a_loan.md](../specs/06_a_loan.md) | MoneyFinanceWaveTest | G |
| 65 | 09 | `examples/money_cookbook/07_amortization.bas` | `examples.money_cookbook.Example07Amortization` | [07_amortization.md](../specs/07_amortization.md) | MoneyFinanceWaveTest | G |
| 66 | 09 | `examples/money_cookbook/08_is_it_worth_it.bas` | `examples.money_cookbook.Example08IsItWorthIt` | [08_is_it_worth_it.md](../specs/08_is_it_worth_it.md) | MoneyFinanceWaveTest | G |
| 67 | 09 | `examples/money_cookbook/09_depreciation.bas` | `examples.money_cookbook.Example09Depreciation` | [09_depreciation.md](../specs/09_depreciation.md) | MoneyFinanceWaveTest | G |
