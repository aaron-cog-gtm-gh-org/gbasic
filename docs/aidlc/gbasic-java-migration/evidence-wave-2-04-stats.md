# Evidence: gbasic-java-migration — Wave 2 batch 04 (statistics)

## Summary and traceability

Eight fixed statistics examples now run as independent Java 17 command-line programs. Each has a line-cited specification and uses the integrated `org.gbasic.migration.stdlib.Stats`; no shared runtime, original BASIC, golden, build or configuration files changed.

- Plan: [gbasic-java-migration](plan.md), approved by the requesting user on 2026-12-20; no plan changes.
- Branch: `devin/java-migration-wave-2-04-stats` from `origin/devin/1797735878-java-migration`; the branch point is Wave 1 close `f88d618b8189937513e1a7ac03e595ea50f088aa`.
- Risk: low for integration (additive CLI classes); statistical correctness checked against same-build native results as well as tracked goldens.

## Native/Java results and rule coverage

All rows are covered by the named dynamic case in `StatsExamplesParityTest.fixedPrograms`. Each case asserts every byte of the tracked fixture, including ordered repeated lines, all literal refusal outputs, and the trailing LF. Each native entry point and its Java counterpart ran with both no arguments and one ignored argument. Stdin was closed, no external services were used, and no file artifacts are part of any program's contract.

| Program and spec | Java class | Rules covered by fixed-program test | Native vs Java in both invocations |
|---|---|---|---|
| [stats_econ_test.bas](../../../examples/stats_econ_test.bas) / [spec](../../specs/stats_econ_test.md) | `StatsEconTest` | R01–R32: both ADF variants, diagnostics, HAC, returns, risk and CAPM | 15 stdout lines byte-identical to native and golden; stderr empty; both exit 0 |
| [stats_expdesign_test.bas](../../../examples/stats_expdesign_test.bas) / [spec](../../specs/stats_expdesign_test.md) | `StatsExpdesignTest` | R01–R21: designs, Friedman ties, Tukey loop enter/repeat/exit, refusals | 11 lines; same stdout/stderr/exit |
| [stats_garch_test.bas](../../../examples/stats_garch_test.bas) / [spec](../../specs/stats_garch_test.md) | `StatsGarchTest` | R01–R05: fit, persistence, likelihood and short-series refusal | 3 lines; same stdout/stderr/exit |
| [stats_glm_factors_test.bas](../../../examples/stats_glm_factors_test.bas) / [spec](../../specs/stats_glm_factors_test.md) | `StatsGlmFactorsTest` | R01–R15: coding, additive fit, interaction fit and refusals | 7 lines; same stdout/stderr/exit |
| [stats_glm_test.bas](../../../examples/stats_glm_test.bas) / [spec](../../specs/stats_glm_test.md) | `StatsGlmTest` | R01–R37: logistic reports, probit, NB2, ordinal, multinomial and refusals | 22 lines; same stdout/stderr/exit |
| [stats_inference_test.bas](../../../examples/stats_inference_test.bas) / [spec](../../specs/stats_inference_test.md) | `StatsInferenceTest` | R01–R54: tests, correction order, regressions and refusals | 26 lines; same stdout/stderr/exit |
| [stats_mediation_test.bas](../../../examples/stats_mediation_test.bas) / [spec](../../specs/stats_mediation_test.md) | `StatsMediationTest` | R01–R19: seed, paths, bootstrap CI, simple slopes and refusal | 9 lines; same stdout/stderr/exit |
| [stats_normal_test.bas](../../../examples/stats_normal_test.bas) / [spec](../../specs/stats_normal_test.md) | `StatsNormalTest` | R01–R13: landmarks, round-trip, location/scale and refusals | 13 lines; same stdout/stderr/exit |

Additional JUnit mapping:

| Rule / path | Test |
|---|---|
| Experimental design R19–R21; GARCH R05, typed `unknown` | `designAndGarchDomainRefusals` |
| GLM factors R14–R15; GLM R36–R37; inference R53–R54, typed `unknown` | `regressionAndInferenceDomainRefusals` |
| Normal R12–R13; supplementary ADF negative lag and zero previous price (`stdlib/stats.bas:6823–6833,6970–6985`) | `econAndNormalDomainRefusals` |
| Normal quantile and interaction callee boundaries: exact 0.99999999999999999 and 1.00000000000000001, plus binary64 spelling rounded to 1 | `exactNumbersSurviveAdjacentBoundaries`: exact formatted output, result kinds, and typed refusal |
| Mediation R06–R07, R19 and shared RNG side effects | `mediationReseedsAndAdvancesTheSharedStream`, `shortMediationRefusesWithoutDrawing` |
| Callee warning and error controls, not reachable with the eight fixed inputs | Existing `StatsNativeParityTest.nativeBranchAndDiagnosticSnapshots`: includes [2112] at `stdlib/stats.bas:1858:30` and `stdlib/matrix.bas:65:37`, and validates located error text, status and stderr separately |

## Reproduction

Install native prerequisites once on Ubuntu (`bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`), then run from the repository root:

```bash
make dev
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)

set -eu
d="$(mktemp -d "$HOME/wave-2-04-stats.XXXXXX")"
classes="$PWD/java/target/classes"
for entry in econ:Econ expdesign:Expdesign garch:Garch glm_factors:GlmFactors \
             glm:Glm inference:Inference mediation:Mediation normal:Normal; do
  name=${entry%:*}
  source="examples/stats_${name}_test.bas"
  class="org.gbasic.migration.examples.Stats${entry#*:}Test"
  for variant in noargs ignored; do
    args=()
    if [ "$variant" = ignored ]; then args=(ignored); fi
    p="$d/$name.$variant"
    rc=0
    LC_ALL=C GBASIC_PATH=stdlib ./gbasic "$source" "${args[@]}" </dev/null \
        >"$p.native.stdout" 2>"$p.native.stderr" || rc=$?
    printf '%s\n' "$rc" >"$p.native.status"
    rc=0
    (cd "$d" && LC_ALL=C env -u JDK_JAVA_OPTIONS java -cp "$classes" "$class" "${args[@]}") \
        </dev/null >"$p.java.stdout" 2>"$p.java.stderr" || rc=$?
    printf '%s\n' "$rc" >"$p.java.status"
    cmp "${source%.bas}.out" "$p.native.stdout"
    for stream in stdout stderr status; do
      diff -u "$p.native.$stream" "$p.java.$stream"
    done
  done
done
```

Supplementary native controls: run `GBASIC_PATH=stdlib ./gbasic java/src/test/resources/stats_native_<name>.bas` for `exact_boundaries`, `warning`, `error`, `matrix_error`, and `branches`; compare each stream and exit to the corresponding checked-in snapshot. The Java unit suite compares the same snapshots.

To observe seed consumption, use a regular file outside the checkout; this keeps the original example unchanged:

```bash
sed -e 's@load stats from "../stdlib/stats.bas"@load stats@' \
    -e '/^end program/i\    print("next rng " + string(stats.resample([10, 20, 30, 40, 50], 5)))' \
    examples/stats_mediation_test.bas > "$d/mediation-rng.bas"
GBASIC_PATH=stdlib ./gbasic "$d/mediation-rng.bas"
```

The final native line is `next rng [20,20,10,10,20]`. A Java caller of `StatsMediationTest.main` followed by the same `Stats.resample` produced the same stdout, empty stderr and exit 0. A short-mediation control printed `unknown` and the same `[50,50,50,50,50]` after the refusal as immediately after seeding, in both runtimes. The supplementary negative lag, zero price and inexact probability controls each printed `unknown` in both runtimes, with no stderr and exit 0.

## Verification and controls

| Check | Result |
|---|---|
| Native build | `make dev` exited 0; no compiler warnings |
| Native examples suite | `GBASIC_PATH="$PWD/stdlib" ./tests/run_examples.sh` in a separate detached worktree at the branch point: 258 PASS lines, zero FAIL lines, PostgreSQL example skipped because support was not built; all eight assigned examples passed |
| Maven | `Tests run: 1142, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| Coverage | JaCoCo: 344 of 344 executable lines across the eight new production classes; enterprise coverage gate reported no `.aidlc/config.yml` |
| Data handling | `data-handling scan: clean (base origin/devin/1797735878-java-migration)`; fixed source datasets and synthetic boundary inputs only |
| Security | Manual changed-code review: no external input consumption, network, dynamic process execution, dependencies, secrets or permissions added. Snyk MCP, Snyk CLI, Semgrep and Gitleaks were unavailable; no automated SAST/SCA scan result |
| End-to-end | 16 native/Java CLI comparisons, all three streams/status files matched; Java ran from outside the checkout with only compiled classes on its classpath |
| UI / accessibility | Not applicable: no UI changes |

The VM's direct Maven Central endpoint returned HTTP 429; an environment-only Maven Central mirror was used. `JDK_JAVA_OPTIONS` was unset for Java subprocesses so its launcher note did not pollute parity stderr.

## Remaining gaps and rollback

No assigned program was deferred, and no native/Java differences were observed for the fixed fixtures. This batch does not independently validate every argument and diagnostic of the already-integrated statistics library; the CLI examples supply no caller-controlled numerical inputs. Wide-count and Money audit scenarios that the examples never consume are outside this batch. There are no external artifacts to compare. Revert the additive batch commit to roll back without changing upstream APIs or original executables.

AI disclosure: authored with Devin under the approved AIDLC plan. Human review and independent migration audit remain separate from this batch's checks.
