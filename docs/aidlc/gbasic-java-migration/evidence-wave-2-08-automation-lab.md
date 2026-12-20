# Wave 2-08: Automation lab, EDGAR alerts, pain.001 and analytics

Base: `devin/1797735878-java-migration`; its fetched tip at branch creation
was Wave 1 close `f88d618b8189937513e1a7ac03e595ea50f088aa`.

## Scope and rule coverage

| Port | Specification in `docs/specs/` | Java witness |
| --- | --- | --- |
| `Example01SalesDecline` | `01_sales_decline.md` | `AutomationLabMigrationTest.salesDecline`: deterministic planting, drill-down and null-width output against tracked bytes |
| `MonitorAlerts` | `monitor_alerts.md` | `monitorRoutesBothSeveritiesAndDeduplicates`: replay the five arrivals and check severity, text, deduplication and import warning |
| `FinioPain001` | `finio_pain001.md` | `painTotalsAndControlSumValidation` and `painWriteRefusesBeforeCreatingArtifactAndPreservesSourceBytesOnOverride`: fixed-point totals, independent validation, write refusal before file creation, explicit override and raw bytes |
| `Scoring` | `scoring.md` | `scoringRetainsNearIntegerBoundariesAndOverflowWarnings` and `scoringRanksAndExplainsCategoricalRisk`: exact decimal cut, inexact spelling, overflow warning, refusal precedence, groups, WOE, AUC, KS, scale and PSI |
| `Decision` | `decision.md` | `decisionWithholdsQuantityWhenIntervalTouchesUndefinedModel` and `decisionScopesCalibrationAndReportsAuthorityWithoutFiltering`: undefined point in interval, evidence pooling, sizing, sweep and authority |
| `Insight` | `insight.md` | `insightTrimmingChangesThresholdAndNoClearingRefusesWeighing` and `insightWeighsEquivalentHypothesesWithoutInventingAProbability`: leave-one-out and trimmed permutation, withholding, indistinguishable hypotheses |
| `MdnaPanelTest` | `mdna_panel_test.md` | `AutomationLabMigrationTest.mdnaPanel`: local transports, malformed reply, disagreement and referee against tracked bytes |
| `MdnaPrepassTest` | `mdna_prepass_test.md` | `AutomationLabMigrationTest.mdnaPrepass` and `missingFirstMdnaFixtureRefusesBeforePrinting`: fixture comparison, evidence and missing-file stream/status |

## Native versus Java

Native built with `make` after installing `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`. All
commands below except the Maven command and the explicitly isolated missing-file case run from the repository root.
For each command we redirected stdout and stderr to distinct files and recorded `$?` in a third file;
`diff -u` on the corresponding files was empty for each witness. No native interpreter is used by the Java commands.

Set these shell variables for the Java column:

```sh
j() { env -u JDK_JAVA_OPTIONS java -cp java/target/classes:java/target/test-classes "$@"; }
w=org.gbasic.migration.stdlib.AutomationLabLibraryWitness
e=org.gbasic.migration.examples
d="$(mktemp -d)"
```

| Native command (prefix each with `GBASIC_PATH=stdlib`) | Java command | Result |
| --- | --- | --- |
| `./gbasic examples/automation_lab/01_sales_decline.bas` | `j "$e.automation_lab.Example01SalesDecline"` | Exit 0, empty stderr, byte-identical tracked stdout |
| `./gbasic examples/mdna_panel_test.bas` | `j "$e.MdnaPanelTest"` | Exit 0, empty stderr, byte-identical tracked stdout |
| `./gbasic examples/mdna_prepass_test.bas` | `j "$e.MdnaPrepassTest"` | Exit 0, empty stderr, byte-identical tracked stdout |
| `./gbasic examples/edgar/monitor_harness_test.bas` | `j "$w" monitor` | Exit 0, byte-identical harness golden and one located `[2102]` on stderr; Java callers explicitly call `MonitorAlerts.load()` to model the BASIC import |
| `./gbasic tests/finio/pain001_totals.bas tests/finio/pain/payments.xml` | `j "$w" pain tests/finio/pain/payments.xml` | Exit 0, empty stderr; stdout `B0 1337.45 2`, `B1 6300.10 2`, `M7637.55 4`, one line each |
| Same, replacing `payments.xml` with `bad_group_sum.xml` | Same replacement | Same exit, stderr and computed totals despite changed declaration |
| `./gbasic java/src/test/resources/wave-2-08-native.bas` | `j "$w" analytics` | Exit 0; 12 stdout lines, matching records, and two located `[2112]` warnings at `stdlib/scoring.bas:446:21` and `:447:21` |
| `./gbasic java/src/test/resources/wave-2-08-pain-write.bas tests/finio/pain/payments.xml "$d/native.xml"` | `j "$w" write tests/finio/pain/payments.xml "$d/java.xml"` | Exit 0, empty streams; `cmp "$d/native.xml" "$d/java.xml"` and `cmp tests/finio/pain/payments.xml "$d/native.xml"` identical |

The analytics output includes AUC 1 for exact adjacent wide scores, the
two near-integer bins on opposite sides of 1, stable PSI for 32-bit-wide and
overflowed integer populations, a quantity of 20 over [15, 30] versus a refusal
at -1, an observation `{"baseline":500,"current":470,"change":-30,"change_pct":-0.06}`,
an association of 1, two indistinguishable hypotheses, and the trimmed
strength `{"z":-43,"clears":false,"leader":["0"],"clearing":[]}`.

Missing prepass input: from a scratch directory containing an `examples/` dir
and only a symlink to `examples/mdna_prepass_test.bas` inside it, run
`GBASIC_PATH="$repo/stdlib" "$repo/gbasic" examples/mdna_prepass_test.bas` and
`env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" org.gbasic.migration.examples.MdnaPrepassTest`.
Both returned 1 with no stdout and one stderr line:
`runtime error at examples/mdna_prepass_test.bas:10:5: could not read file: examples/fixtures/edgar/tenk_crox_2024_sample.htm (No such file or directory)`.

Supplementary native suites:

* `./tests/run_scoring.sh`: 10 checks, 0 failed.
* `./tests/run_decision.sh`: 45 checks, 0 failed.
* `./tests/run_insight.sh`: 46 checks, 0 failed.
* `./tests/run_hypothesis.sh`: 14 checks, 0 failed.
* `./tests/run_finio_pain001.sh`: all cases passed.

## Build and remaining gaps

`cd java && mvn -B verify`: **1141 tests, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS**.
JaCoCo line counters for the eight new production files: 1080/1151 (93.83%).
The offline witnesses use existing synthetic payment/filing inputs and local
fixtures or injected mock LLM replies. They do not contact live services.
No original BASIC source or golden was edited.
The staged data-handling diff scan against
`origin/devin/1797735878-java-migration` reported clean.

At the original migration commit, this was fixture-level parity, not a claim of parity for every input.
Some Java library refusals and arithmetic warning sites use generic column
positions rather than token positions; only the measured witnesses establish
diagnostic parity. Extreme permutation seeds/draw counts and other Finio
validation combinations were not differentially tested. Upstream `Finio` write-policy refusals are
tested as Java exceptions with no file created, not as cross-process located
stderr parity. The prepass differential covers missing FY2024 input but
not other OS read failures. These are verification gaps, not scope deferrals.
Snyk CLI, Semgrep and Gitleaks were not installed; the repository's full
two-lane native push gate was not run.

## PR #53 diagnostic follow-up

After installing `bison libpcre2-dev pkg-config libxml2-dev
libcurl4-openssl-dev libssl-dev`, `make clean && make` exited 0 and
`./gbasic --modules` reported `crypto built OpenSSL's libcrypto`.
`cd java && mvn -B verify`: **1341 tests, 0 failures, 0 errors, 3 skipped;
BUILD SUCCESS**. The three skipped tests are the PR #56 encoding cases below.

The [native caller](../../../java/src/test/resources/wave-2-08-diagnostics.bas)
and [probe table](../../../java/src/test/resources/wave-2-08-diagnostics.tsv)
cover 178 scenarios. The four TSV fields are scenario, exit status, stdout,
and stderr; literal `\n` encodes a newline and `-` marks empty stderr.
JUnit compares the full strings
and status, including warning order. To reproduce one row, from the repo root:

```sh
case_id=scoring.woe-overflow # or any first-column table ID
GBASIC_PATH=stdlib ./gbasic java/src/test/resources/wave-2-08-diagnostics.bas "$case_id" \
  > "$HOME/native.out" 2> "$HOME/native.err"
printf '%s\n' "$?" > "$HOME/native.status"
(cd java && mvn -B -Dtest=AutomationLabDiagnosticsTest,AutomationLabMigrationTest test)
```

| Source | Previous Java location | Native locations exercised by the probe table (line:column) |
|---|---|---|
| `stdlib/scoring.bas` | Generic refusal/warning columns and unlocated division | 38:13, 50:13, 61:17, 66:13, 86:13, 91:13, 94:24, 95:17, 121:18, 134:13, 139:13, 144:17, 147:17, 162:17, 209:13, 212:13, 216:13, 226:13, 232:37, 232:47, 233:35, 233:38, 233:44, 235:23, 236:13, 243:25, 244:24, 250:17, 257:13, 257:31, 267:45, 281:9, 299:13, 328:46, 360:13, 370:50, 403:13, 407:17, 411:30, 412:13, 415:13, 417:30, 418:37, 418:46, 426:26, 426:38, 430:21, 430:34, 440:13, 446:21, 447:21, 450:13, 458:17 |
| `stdlib/decision.bas` | Generic :13 refusals and :9 arithmetic | 50:13, 54:13, 62:13, 63:17, 66:13, 67:17, 72:17, 88:17, 96:17, 103:17, 110:9, 129:13, 133:13, 136:13, 140:13, 158:17, 164:17, 170:17, 183:17, 190:40, 194:54, 195:58, 233:21, 237:21, 251:17, 265:17, 305:17, 372:13, 376:17, 385:17, 392:13, 404:43, 404:57, 405:13, 424:17, 436:13, 443:32, 534:36, 543:44, 546:30, 574:40, 577:26 |
| `stdlib/insight.bas` | Generic :13 refusals and shared :9 arithmetic | 38:13, 48:21, 56:21, 62:17, 66:13, 73:13, 79:13, 84:13, 89:17, 95:17, 104:17, 114:13, 121:46, 129:37, 130:35, 155:13, 177:13, 219:13, 230:13, 235:13, 250:13, 276:40, 278:17, 281:41, 310:61, 454:34, 478:13, 562:13, 565:13, 575:13, 584:17, 682:17, 766:47, 775:45, 821:34, 822:38, 912:19, 913:23, 1027:31, 1039:22, 1040:9 |
| `stdlib/finio_pain001.bas` | Unlocated Money overflow, XML parser refusal and write refusal at 449:9 | 82:5, 188:35, 251:35, 446:9 |
| `stdlib/finio.bas` | Raw host I/O exception and unlocated recognition failure | 827:13, 896:5 (payment adapter caller below) |
| `examples/mdna_prepass_test.bas`, `examples/../stdlib/mdna.bas` | Missing-file case only | 10:5, 11:5, and 33:9 (file matrix below) |
| `examples/edgar/monitor_alerts.bas` | Already located | 51:5 [2102], original witness |
| Sales decline and MD&A panel | No generic diagnostic renderer in these ports | Original standalone goldens unchanged |

Boundary cases in the probe table include exact decimals on both sides of 1
and exponent spelling of the below-1 cutoff (scoring binning); counts around
2^31 (PSI and the early draw-coverage guard); integer values on both sides of
2^63 (AUC and max causes); overflow in scoring, decision, insight, and payment
totals; a direct zero guard, an underflowed `1e-400` divisor, and a ratio
that reaches zero before the next division. The caller and TSV give the exact
input and output strings. This is not an exhaustive cross-product of numeric
paths and kinds.

The prepass JUnit matrix compares two file sites across missing, mode 000,
directory, and empty inputs. Both executables produce empty stdout and exit 1
in each of these eight controlled cases. Permission probes run as an unprivileged
user. The first three modes yield the same path and respectively `No such file
or directory`, `Permission denied`, and `Is a directory`. The empty case
yields `xml: could not parse HTML` at 33:9 when no previous parser error
exists. To reproduce (from the repository root; use a new scratch directory):

```sh
repo=$PWD
work=$(mktemp -d "$HOME/mdna-diagnostic.XXXXXX")
mkdir -p "$work/examples/fixtures/edgar"
ln -s "$repo/examples/mdna_prepass_test.bas" "$work/examples/mdna_prepass_test.bas"
ln -s "$repo/stdlib" "$work/stdlib"
inputs="$work/examples/fixtures/edgar"
printf '<html><body>test filing</body></html>\n' > "$inputs/tenk_crox_2024_sample.htm"
touch "$inputs/tenk_crox_2025_sample.htm" # omit for missing; chmod 000 or replace with a directory
(cd "$work" && GBASIC_PATH=stdlib "$repo/gbasic" examples/mdna_prepass_test.bas) > "$work/native.out" 2> "$work/native.err"
printf '%s\n' "$?" > "$work/native.status"
(cd "$work" && env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" org.gbasic.migration.examples.MdnaPrepassTest) > "$work/java.out" 2> "$work/java.err"
printf '%s\n' "$?" > "$work/java.status"
diff -u "$work/native.out" "$work/java.out"
diff -u "$work/native.err" "$work/java.err"
diff -u "$work/native.status" "$work/java.status"
```

### Follow-up file and warning probes

Replacing the synthetic FY2024 HTML above with the tracked FY2024 filing and
leaving FY2025 empty now produces identical stderr on both executables:
`runtime error at examples/../stdlib/mdna.bas:33:9: xml: Tag ix:nonfraction invalid (line 8, column 2279194)`.
Stdout is empty and both statuses are 1. The prepass shares one HTML parser
session between the two reads; the standalone parser API remains stateless.

`warnings.dedup` compares repeated calls to Scoring, Decision and Insight in
one interpreter process. The JVM default warning key is likewise
`source:line:column`; the dynamic-test harness uses a fresh warning scope for
each TSV row to model each row's separate process.

No assigned library calls `Finio.readFile` itself. The pain.001 adapter is
reached through the registry and the existing [payment writer caller](
../../../java/src/test/resources/wave-2-08-pain-write.bas); MD&A prepass reads
its own HTML files, and MonitorAlerts and Insight accept already-loaded inputs.
From the repo root, run the following against each scratch input (nonexistent,
permission 000 as an unprivileged user, directory, zero-byte file). Keep
`output` nonexistent beforehand.

```sh
GBASIC_PATH=stdlib ./gbasic java/src/test/resources/wave-2-08-pain-write.bas "$input" "$output" > native.out 2> native.err
printf '%s\n' "$?" > native.status
env -u JDK_JAVA_OPTIONS java -cp java/target/classes:java/target/test-classes \
  org.gbasic.migration.stdlib.AutomationLabLibraryWitness write "$input" "$output" > java.out 2> java.err
printf '%s\n' "$?" > java.status
```

All four cases matched byte-for-byte: empty stdout, status 1, no output
artifact. Missing, denied, and directory report `runtime error at
stdlib/finio.bas:896:5: could not read file: <input> (<reason>)` with
`No such file or directory`, `Permission denied`, and `Is a directory`
respectively. Empty reports `runtime error at stdlib/finio.bas:827:13:
finio.read_text: no registered adapter recognised this source -- the registry holds iso20022.pain001. Pin one with { adapter: ... } if you know what it is.`
(see the exact assertion in `AutomationLabLibraryTest`). The shared change
adds an `IOException` subtype for the three OS failures, keeping the public
`readFile` signature. The pain.001 direct source probes separately cover
empty XML and premature EOF in an open element at 82:5.

### Diagnostic site inventory

A matched location is counted once per source, line and column, even if
multiple tests exercise it. The following 172 locations are matched by
named tests in `AutomationLabDiagnosticsTest.nativeDiagnostics` (178 TSV
scenarios). The repro command above accepts any of these test names.

**`java/src/test/resources/wave-2-08-diagnostics.bas` (1 matched):**
13:10 → `decision.bad-estimate`.

**`stdlib/decision.bas` (50 matched):**
50:13 → `decision.50`, 54:13 → `decision.54`, 62:13 → `decision.62`, 63:17 → `decision.63`;
66:13 → `decision.66`, 67:17 → `decision.67`, 72:17 → `decision.72`, 88:17 → `decision.88`;
96:17 → `decision.96`, 103:17 → `decision.103`, 110:9 → `decision.bad-effect`, 129:13 → `decision.129`;
133:13 → `decision.133`, 136:13 → `decision.136`, 140:13 → `decision.140`, 158:17 → `decision.159`;
164:17 → `decision.165`, 170:17 → `decision.170`, 183:17 → `decision.182`, 190:40 → `decision.bad-recovers`;
194:54 → `decision.unknown-benefit-cost`, 195:58 → `decision.bad-limit`, 233:21 → `decision.219`, 237:21 → `decision.224`;
242:35 → `decision.bad-cal-low`, 242:55 → `decision.bad-cal-high`, 251:17 → `decision.239`, 264:42 → `decision.bad-range-low`;
264:56 → `decision.bad-range-high`, 265:17 → `decision.246`, 305:17 → `decision.294`, 372:13 → `decision.372`;
376:17 → `decision.376`, 385:17 → `decision.385`, 391:23 → `decision.bad-interval`, 392:13 → `decision.392`;
404:43 → `decision.quantity-span`, 404:57 → `decision.quantity-overflow`, 405:13 → `decision.405`, 411:42 → `decision.model-mixed-order`;
424:17 → `decision.bad-round-point`, 436:13 → `decision.436`, 443:32 → `decision.443`, 448:33 → `decision.model-nonnumeric-range`;
476:73 → `decision.bad-materiality`, 534:36 → `decision.sweep-overflow`, 543:44 → `decision.benefit-overflow`, 546:30 → `decision.sweep-overflow`;
574:40 → `decision.benefit-overflow`, 577:26 → `decision.sweep-overflow`.

**`stdlib/finio.bas` (6 matched):**
64:13 → `finio.fixed`, 88:13 → `finio.terminated`, 122:13 → `finio.framing`, 738:5 → `finio.adapter`;
859:9 → `finio.revision`, 1187:13 → `finio.option`.

**`stdlib/finio_pain001.bas` (4 matched):**
82:5 → `finio_pain001.extra-root`, 188:35 → `finio_pain001.188`, 251:35 → `finio_pain001.251`, 446:9 → `finio_pain001.449`.

**`stdlib/insight.bas` (46 matched):**
38:13 → `insight.38`, 48:21 → `insight.48`, 56:21 → `insight.56`, 62:17 → `insight.62`;
66:13 → `insight.66`, 73:13 → `insight.73`, 79:13 → `insight.79`, 84:13 → `insight.84`;
89:17 → `insight.89`, 95:17 → `insight.95`, 102:9 → `insight.bad-associations`, 104:17 → `insight.104`;
114:13 → `insight.baseline-overflow`, 121:46 → `insight.string-baseline`, 129:37 → `insight.even-median`, 130:35 → `insight.wide-changes`;
132:25 → `insight.net-overflow`, 155:13 → `insight.155`, 177:13 → `insight.net-overflow`, 219:13 → `insight.219`;
230:13 → `insight.230`, 235:13 → `insight.235`, 250:13 → `insight.250`, 276:40 → `insight.bad-draws`;
278:17 → `insight.278`, 281:41 → `insight.insufficient-wide-draws`, 310:61 → `insight.wide-repetitions`, 454:34 → `insight.wide-changes`;
478:13 → `insight.wide-repetitions`, 562:13 → `insight.562`, 565:13 → `insight.565`, 575:13 → `insight.575`;
584:17 → `insight.584`, 682:17 → `insight.682`, 766:47 → `insight.baseline-overflow`, 772:59 → `insight.bad-assoc-baseline`;
775:45 → `insight.current-overflow`, 780:59 → `insight.bad-assoc-current`, 799:31 → `insight.string-assoc`, 821:34 → `insight.even-median`;
822:38 → `warnings.dedup`, 912:19 → `insight.even-median`, 913:23 → `insight.even-median`, 1027:31 → `insight.bad-seed`;
1039:22 → `insight.shuffle-wide`, 1040:9 → `insight.1040`.

**`stdlib/scoring.bas` (65 matched):**
38:13 → `scoring.38`, 50:13 → `scoring.50`, 61:17 → `scoring.61`, 66:13 → `scoring.66`;
86:13 → `scoring.86`, 91:13 → `scoring.91`, 94:13 → `scoring.unknown-order`, 94:24 → `scoring.array-order`;
95:17 → `scoring.95`, 121:18 → `scoring.121`, 134:13 → `scoring.134`, 139:13 → `scoring.139`;
144:17 → `scoring.144`, 147:17 → `scoring.147`, 162:17 → `scoring.162`, 209:13 → `scoring.209`;
212:13 → `scoring.212`, 216:13 → `scoring.216`, 226:13 → `scoring.226`, 232:37 → `scoring.woe-wrong-bin`;
232:40 → `scoring.missing-bin-goods`, 232:47 → `scoring.woe-overflow`, 233:35 → `scoring.woe-overflow`, 233:38 → `scoring.bad-bads`;
233:44 → `scoring.woe-overflow`, 235:23 → `scoring.bad-goods`, 235:41 → `scoring.woe-string-bads`, 236:13 → `scoring.236`;
243:25 → `scoring.woe-overflow`, 244:24 → `scoring.woe-overflow`, 250:17 → `scoring.250`, 250:60 → `scoring.missing-empty-label`;
257:13 → `scoring.woe-log-zero`, 257:31 → `scoring.woe-underflow`, 265:36 → `scoring.missing-bin-label`, 265:78 → `scoring.missing-bin-n`;
267:45 → `scoring.bad-bin-rate`, 281:9 → `scoring.281`, 299:13 → `scoring.299`, 328:46 → `scoring.328`;
360:13 → `scoring.360`, 370:50 → `scoring.370`, 403:13 → `scoring.403`, 407:17 → `scoring.407`;
411:30 → `scoring.bad-odds`, 412:13 → `scoring.412`, 415:13 → `scoring.415`, 417:30 → `scoring.bad-pdo`;
418:37 → `scoring.bad-score`, 418:46 → `scoring.odds-not-number`, 426:18 → `scoring.missing-offset`, 426:26 → `warnings.dedup`;
426:30 → `scoring.missing-factor`, 426:38 → `scoring.bad-factor`, 430:21 → `scoring.bad-points`, 430:25 → `scoring.missing-inverse-offset`;
430:34 → `scoring.bad-divisor`, 430:38 → `scoring.missing-inverse-factor`, 440:13 → `scoring.440`, 446:21 → `scoring.psi-record-expected`;
447:21 → `scoring.psi-record-actual`, 449:15 → `scoring.psi-string-expected`, 449:26 → `scoring.psi-string-actual`, 450:13 → `scoring.450`;
458:17 → `scoring.458`.

| Additional matched location | JUnit test |
| --- | --- |
| `examples/edgar/monitor_alerts.bas:51:5` [2102] | `AutomationLabLibraryTest.monitorRoutesBothSeveritiesAndDeduplicates` |
| `stdlib/finio.bas:827:13`, `:896:5` | `AutomationLabLibraryTest.painReadFailures` |
| `examples/mdna_prepass_test.bas:10:5`, `:11:5` OS refusals | `AutomationLabMigrationTest.mdnaReadDiagnostics` |
| `examples/../stdlib/mdna.bas:33:9` empty, stale error, no root and depth | `AutomationLabMigrationTest.mdnaReadDiagnostics`, `emptyCurrentFilingAfterTrackedPriorReportsLastHtmlError`, `mdnaHtmlDiagnostics` |

`decision.bad-estimate` has empty stdout, exits 1, and reports:
```text
runtime error at java/src/test/resources/wave-2-08-diagnostics.bas:13:10: a string and a number have no order; = and != answer, the ordering operators do not
  in limited  java/src/test/resources/wave-2-08-diagnostics.bas:13:10
  in library decision
  in main  java/src/test/resources/wave-2-08-diagnostics.bas:436:9
```

Java passes the estimate as a value into `GbFunction`; existing
`Function<GbNumber, ?>` callers retain their numeric contract.
`GbWarnings` and `GbRuntimeException` render the located rows.
Sales Decline and MD&A Panel themselves have no diagnostic renderer;
the panel calls shared `Mdna` functions.

### BOM and invalid UTF-8 probes

Only the two MD&A Prepass `read_lines` calls open input files in the
assigned programs. MD&A Panel uses inline replies; MonitorAlerts receives
filing records; Sales Decline generates inputs; Scoring, Decision and
Insight accept values. The payment writer witness separately exercises the
pain.001 adapter through `Finio.readFile` at `stdlib/finio.bas:896:5`.
The upstream `Finio.scan` directory API is not called by the batch.

For the prepass, use the scratch setup above and copy in both tracked
filings. Prefix FY2024 only, FY2025 only, or both with `EF BB BF`, `FF`, or
`EF BB BF FF`; run both prepass commands above. Native always produces the
635 tracked stdout bytes and exits 0. Invalid-only has no stderr. In every
BOM case the affected read prints the following line (`:11:5` for FY2025),
in read order:

```text
warning: read_lines: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools before the first character); it was skipped at examples/mdna_prepass_test.bas:10:5 [2132]
```

Java omits the BOM warnings. For invalid bytes `Files.readAllLines` stops
before HTML parsing, with empty stdout and exit 1, and reports
`could not read file: <filing path> (Input length = 1)` at the first affected
read. `AutomationLabMigrationTest.mdnaReadBom`, `mdnaReadInvalidUtf8` and
`mdnaReadBomAndInvalidUtf8` pin these nine native cases and are disabled
pending PR #56's shared reader.

For pain.001, run the payment writer commands above on a copy of
`tests/finio/pain/payments.xml` with the same three byte prefixes, or insert
`FF` immediately before the first `</Nm>`. Native `read(f)` preserves raw
bytes and does not issue [2132]. With BOM only both writers have empty
streams, exit 0 and produce an artifact byte-identical to the prefixed input.
With invalid input both have empty stdout, exit 1 and produce no artifact.
The two invalid prefixes report `xml: Start tag expected, '<' not found
(line 1, column 1)`; the interior case reports the following. All four are
asserted in `AutomationLabLibraryTest.painReadEncoding`.

```text
runtime error at stdlib/finio_pain001.bas:82:5: xml: Input is not proper UTF-8, indicate encoding !
Bytes: 0xFF 0x3C 0x2F 0x4E (line 9, column 37)
  in library finio
  in main  java/src/test/resources/wave-2-08-pain-write.bas:6:5
```

### Open audit items

There are **178 matched locations**, **7 known unmatched emissions or
file-behavior cases**, and **4 unreachable guards** listed below. A location
can emit a matched diagnostic in one case and an unmatched one in another.
These counts do not classify every operator site or the full APIs of shared
helpers. In particular, the inherited Finio write-policy paths and unused
XML operations still need a per-site audit.

| Status | Location and reason | Native repro |
| --- | --- | --- |
| Unmatched | `examples/mdna_prepass_test.bas:10:5` [2132] | FY2024-only BOM probe above; pending #56 |
| Unmatched | `examples/mdna_prepass_test.bas:11:5` [2132] | FY2025-only BOM probe above; pending #56 |
| Unmatched | `examples/mdna_prepass_test.bas:10:5` Java-only invalid-byte I/O refusal | FY2024-only invalid probe above; pending #56 |
| Unmatched | `examples/mdna_prepass_test.bas:11:5` Java-only invalid-byte I/O refusal | FY2025-only invalid probe above; pending #56 |
| Unmatched | `stdlib/finio_pain001.bas:82:5` StAX fallback for malformed markup | `finio_pain001.bad-markup`: exit 1, empty stdout, `xml: Extra content at the end of the document (line 1, column 4)`; Java reports that element type `a` must be followed by an attribute, `>`, or `/>` |
| Unmatched | `stdlib/insight.bas:1039:22` direct wrong-type call targets a native helper with no Java public equivalent; the overflow at the same token is matched | `insight.private-bit`: exit 1, empty stdout, `arithmetic operator '*' expected number but got record` |
| Unmatched | `stdlib/decision.bas:534:30` native helper accepts a malformed range directly, bypassing the validation before Java's private sweep | `decision.private-sweep`: exit 1, empty stdout, `arithmetic operator '-' expected number but got string` |
| Unreachable | `stdlib/decision.bas:111:9` numeric-array `stdev` refusal is blocked by `mean` on the same array | `decision.bad-effect` stops at `110:9` |
| Unreachable | Scoring and shared Decision/Insight source map defaults (two Java guards); no native input or location | Call sites supply literal source lines, not gBASIC data |
| Unreachable | `GbHtml` JDK entity table load failure; no native source location | Broken Java runtime resource, not a gBASIC input |

The unmatched caller IDs above use the same `GBASIC_PATH=stdlib ./gbasic
java/src/test/resources/wave-2-08-diagnostics.bas <case-id>` command.
Insight's even median uses floating addition internally, so the former
synthetic `442:9` warning has no native counterpart (`insight.even-median`).

The scan's possible-card finding is a synthetic AUC score one above 2^63.
The full native two-lane gate was not run; `tools/push_ready.sh` reported
`NOT READY`.
