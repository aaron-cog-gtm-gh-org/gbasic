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

This is fixture-level parity, not a claim of parity for every input.
Some Java library refusals and arithmetic warning sites use generic column
positions rather than token positions; only the measured witnesses establish
diagnostic parity. Extreme permutation seeds/draw counts and other Finio
validation combinations were not differentially tested. Upstream `Finio` write-policy refusals are
tested as Java exceptions with no file created, not as cross-process located
stderr parity. The prepass differential covers missing FY2024 input but
not other OS read failures. These are verification gaps, not scope deferrals.
Snyk CLI, Semgrep and Gitleaks were not installed; the repository's full
two-lane native push gate was not run.
