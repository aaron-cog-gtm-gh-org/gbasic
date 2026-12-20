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
`cd java && mvn -B verify`: **1286 tests, 0 failures, 0 errors, 0 skipped;
BUILD SUCCESS**.

The [native caller](../../../java/src/test/resources/wave-2-08-diagnostics.bas)
and [probe table](../../../java/src/test/resources/wave-2-08-diagnostics.tsv)
cover 132 scenarios, all replayed against native. The four TSV fields are scenario, exit status, stdout,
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

### Remaining differences and limits

* The inventory of **measured emissions** above is not exhaustive. In
  particular, the separate native-only scenario `decision.bad-estimate`
  has empty stdout and status 1; its first stderr line is
  `runtime error at java/src/test/resources/wave-2-08-diagnostics.bas:13:10: a string and a number have no order; = and != answer, the ordering operators do not`.
  Native passes the string into the callback and reports its location and
  stack; Java rejects it first at `stdlib/decision.bas:420:9` with
  `expected a number`, because its migrated callback accepts `GbNumber`.
* Java-only guards for absent source-map entries and failure to load the JDK
  HTML entity table have no .bas site: they are implementation failures,
  not input-dependent gBASIC diagnostics. For the public path through
  `decision.calibrate`, the numeric-array refusal at `stdev` is blocked by
  the earlier `mean` over the same array; `decision.bad-effect` witnesses
  that order. Insight's even median uses floating addition internally,
  so the former synthetic 442:9 overflow warning has no native counterpart
  (`insight.even-median`).
* The HTML session preserves the observed recovered-tag diagnostic; it is
  not a general libxml2 parser-error compatibility layer. The XML parser
  inventory does not claim identical text for other malformed documents
  that are translated by the JDK XML reader.
* The data-handling scanner flagged the same synthetic number in the native
  caller and Java test. It is the integer one above
  2^63 used as an AUC score, not a card number.
* `tools/push_ready.sh` reported `NOT READY`: neither full lane had a stamp.
  The full native gate was not run for this Java follow-up; the earlier waiver
  did not establish that a gate would now pass.
