# Wave 3-02 — Automation Lab migration evidence

## Scope and traceability

Approved [migration plan](plan.md); batch `wave-3-02-automation-lab` in `.migration/batches.json`. Branch started at Wave 2 closeout `7e47ca6094b184a3f6883b952525b7965594aa81`, on `origin/devin/1797735878-java-migration`. This batch adds only the six standalone examples under `org.gbasic.migration.examples.automation_lab`, their specs, JUnit tests and evidence. It uses the integrated `Fake`, `Frame`, `Insight` and `Reasoning`. There are no deferrals, upstream changes, dependencies added, or native source/golden edits.

## Native and Java end-to-end

All commands start at the repository root (Ubuntu/Linux x86-64, Java 17). The working directory used for Java is outside the checkout and contains no gBASIC sources or binaries. The CLI ignores arguments; JUnit passes one dummy argument and checks that the sandbox remains empty after each example. No adapters, services, recordings or artifact-content comparisons apply.

```bash
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make dev -j4
./tests/run_automation_lab.sh
(cd java && mvn -B verify)

repo=$PWD
run=$(mktemp -d "$HOME/wave-3-02.XXXXXX")
mkdir "$run/cli"
while read -r stem class; do
    source=examples/automation_lab/$stem
    GBASIC_PATH=stdlib ./gbasic "$source.bas" >"$run/$stem.native.out" 2>"$run/$stem.native.err"
    printf '%s\n' "$?" >"$run/$stem.native.status"
    (cd "$run/cli" && env -u JDK_JAVA_OPTIONS java \
        -cp "$repo/java/target/gbasic-java-1.0-SNAPSHOT.jar" \
        "org.gbasic.migration.examples.automation_lab.$class") \
        >"$run/$stem.java.out" 2>"$run/$stem.java.err"
    printf '%s\n' "$?" >"$run/$stem.java.status"
    diff -u "$source.out" "$run/$stem.native.out"
    for stream in out err status; do
        diff -u "$run/$stem.native.$stream" "$run/$stem.java.$stream"
    done
done <<'PROGRAMS'
02_explain_change Example02ExplainChange
03_what_to_do Example03WhatToDo
06_why_might_it_be Example06WhyMightItBe
09_a_seasonal_measure Example09ASeasonalMeasure
10_two_causes_at_once Example10TwoCausesAtOnce
11_a_high_cardinality_dimension Example11AHighCardinalityDimension
PROGRAMS
test -z "$(ls -A "$run/cli")"
```

| Program/spec | Stdout: tracked = native = Java | Stderr: native = Java | Exit: native = Java |
|---|---|---|---|
| [02 explain change](../../specs/02_explain_change.md) | Exact | Empty | 0 |
| [03 what to do](../../specs/03_what_to_do.md) | Exact | [2102] shadowing warning, 92:1 | 0 |
| [06 why might it be](../../specs/06_why_might_it_be.md) | Exact | Empty | 0 |
| [09 a seasonal measure](../../specs/09_a_seasonal_measure.md) | Exact | Empty | 0 |
| [10 two causes at once](../../specs/10_two_causes_at_once.md) | Exact, including caught refusal | [2102] built-in name note, 141:1 | 0 |
| [11 high-cardinality dimension](../../specs/11_a_high_cardinality_dimension.md) | Exact | Empty | 0 |

Native suite: `run_automation_lab: 13 checks, 0 failed`. It directly covers 01 (upstream) and 02; the table above separately exercises all six assigned executables.

## Controlled probes and rule-to-test map

[Probe generator](wave-3-02-native-probes.py) makes scratch copies and inserts calls into the native program bodies; tracked source files remain untouched. The source under test, except for the inserted callers, is unchanged. Run each with separate stdout/stderr/status capture:

```bash
python3 docs/aidlc/gbasic-java-migration/wave-3-02-native-probes.py "$run"
for source in "$run"/{02-probe,03-probe,03-overflow,03-repeat,03-subtraction,06-no-pattern,06-raised,09-seasons,10-caught,10-raised,10-wide,10-draws,11-probe}.bas; do
    GBASIC_PATH=stdlib ./gbasic --json-diagnostics "$source" >"${source%.bas}.native.out" 2>"${source%.bas}.native.err"
    printf '%s\n' "$?" >"${source%.bas}.native.status"
done
(cd java && mvn -B -Dtest=Wave302AutomationLabTest test)
```

| Rules | Java test in `Wave302AutomationLabTest` | Native oracle or observable |
|---|---|---|
| All R1–end, all V1 | `nativeTrackedGoldensAndDiagnostics` (six subprocesses) | Full byte/exit table above. Covers both kinds of seasonal null, year comparisons, trimming, reporting and authority. |
| 02-R2/R3, 02-V2 | `recipe02V2_preservesSeededIndexAndPlantScope` | `02-probe`: indices 0/1/301 print `769.3389817404772`, `967.3251707110842`, `1112.2566792279936`. Plant changes 30 current rows only; separate seeds return opposite clearing outcomes. |
| 03-R3, 03-V2/V3 | `recipe03V2_zeroIsNotAnActionAndAmountsStayExact`, `recipe03_exactnessWarningIsLocatedAndOncePerSite`, `recipe03_overflowedDisplayDoesNotChangeDecision` | `03-probe`: exact EV 0 (do not act), 1 displayed (act). `03-overflow`: [2112] at 93:22, signed-cast display sentinel. `03-repeat`: two calls produce one [2112]. `03-subtraction`: helper insertion shifts locations one line; canonical locations 93:15, 98:41, 94:16 in emission order. |
| 06-R3/R4, 06-V2/V3 | `recipe06V2_tiesAndNoPatternRefusal` | Tied 1-hit predictions and noncausal result from the golden; `06-no-pattern` caught and `06-raised` diagnostic, code 2000, `stdlib/insight.bas:575:13`. |
| 09-R5/R6, 09-V2 | `recipe09V2_seasonalFactorsAndPlantAreIndependentOfTheComparison` | `09-seasons`: exact pairs `3/0.5`, `2/0.7`, `1.4/0.9`, `1.15/1`, `1.1/1`, `0.6/0.5`. The 20 planted observations are all West/Grocery/jan. |
| 10-R2/R3/R4, 10-V2/V3 | `recipe10V2_refusalsKeepNativeLocationAndPrecedence` | `10-caught` exits 0; `10-raised`, `10-wide` and `10-draws` exit 1. Structured code 2000 with separate source/line/column/message assertions: `stdlib/insight.bas:250:13`, `235:13` (2147483648), `278:17` (199 vs 200 draws). |
| 11-R5, 11-V2 | `recipe11V2_eachCutHasFixedSupportAndChangesOnlyTheWatchedSku` | `11-probe`: cells/rows/changed = `24/24000/500`, `240/24000/50`, `1200/24000/10`; Java additionally checks only the watched SKU/current period changes. |

The helper probes compare numeric strings, diagnostic fields and decisions through JUnit, not the whole altered native CLI stack/report. Only the six genuine CLI runs claim all-stream byte parity.

## Verification, risk and rollback

- **Maven and coverage:** `mvn -B verify` — `Tests run: 1542, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. The new suite contributed 14 tests. JaCoCo's `LINE` source-file counters for just the six added production classes total 526/528 (99.62%). The AIDLC coverage hook does not apply because the repo has no `.aidlc/config.yml`; this batch exceeds the plan's 80% default.
- **Security and data:** `scan_diff.py . --base origin/devin/1797735878-java-migration`: `data-handling scan: clean (base origin/devin/1797735878-java-migration)`. The diff contains deterministic synthetic data and local console reports, with no input-driven filesystem, network, process, deserialization or persistence boundary in the entry points. External SAST/SCA and secret scanners (Snyk, Semgrep, Gitleaks) are not provisioned in this VM; do not infer their results. No dependency change.
- **Gaps:** No adapter-dependent branches or external callers. The helper probes do not expose an API for malformed user records; the closed CLI only consumes internally constructed records and ignores argv. Native overflow display evidence is Linux/x86-64 only. The full unrelated native two-lane gate was not run; the automation-lab suite and all six commands were run. No UI; no visual check applies.
- **Risk:** Revert this commit to remove only the new entry points, specs and tests; shared runtime and native executables are unaffected.
- **Disclosure:** AI-assisted conversion, test authoring and validation. Independent wave audit and merge approval remain with the migration reviewers.
