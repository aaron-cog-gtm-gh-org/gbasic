# Evidence pack — wave-2-05-stats

## Summary and traceability

- Approved plan: [gbasic-java-migration](plan.md); batch `wave-2-05-stats`.
- Branch point and Wave 1 close: `f88d618b8189937513e1a7ac03e595ea50f088aa`
  (the branch point equals the required Wave 1 ancestor). PR base:
  `devin/1797735878-java-migration`.
- Scope: the eight `examples/stats_*_test.bas` programs below, their eight
  deep specs and Java entry points. No original BASIC sources, goldens,
  native code, Maven settings in the repo, or other batch entries changed.
- Runtime: Java 17 and the integrated `org.gbasic.migration.stdlib.Stats`;
  no interpreter, original source files, JNI, or added dependencies. The
  only upstream change exposes the two raw RNG operations already used by
  `StatsSemantics`, so explicit raw draws and resampling advance the same
  seeded stream. It adds caller coordinates for raw integer-bound refusals;
  internal library calls retain their existing coordinates and behavior.

## Native-to-Java parity

All actual CLI runs used empty stdin and fixed program data; the resampling
program supplies its own seeds. Each run returned 0 and emitted 0 stderr bytes.
Both stdout streams matched the original tracked `.out` byte-for-byte, with
no normalization. The Java subprocess ran the packaged JAR from outside the
checkout. No program creates files or other artifacts.

| Program and deep spec | Java class in `org.gbasic.migration.examples` | stdout diff | stderr diff | status diff |
| --- | --- | --- | --- | --- |
| [stats_ols_test](../../specs/stats_ols_test.md) | `StatsOlsTest` | none | none | none |
| [stats_optimize_test](../../specs/stats_optimize_test.md) | `StatsOptimizeTest` | none | none | none |
| [stats_power_test](../../specs/stats_power_test.md) | `StatsPowerTest` | none | none | none |
| [stats_proportions_test](../../specs/stats_proportions_test.md) | `StatsProportionsTest` | none | none | none |
| [stats_reliability_test](../../specs/stats_reliability_test.md) | `StatsReliabilityTest` | none | none | none |
| [stats_resample_test](../../specs/stats_resample_test.md) | `StatsResampleTest` | none | none | none |
| [stats_robust_se_test](../../specs/stats_robust_se_test.md) | `StatsRobustSeTest` | none | none | none |
| [stats_timeseries_test](../../specs/stats_timeseries_test.md) | `StatsTimeseriesTest` | none | none | none |

Reproduce from the repository root:

```bash
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make dev
(cd java && mvn -B verify)

repo=$PWD
d="$HOME/wave2-stats-parity"
mkdir -p "$d"
for pair in ols:Ols optimize:Optimize power:Power proportions:Proportions \
    reliability:Reliability resample:Resample robust_se:RobustSe timeseries:Timeseries; do
    n=${pair%:*}
    cls=${pair#*:}
    rc=0
    GBASIC_PATH=stdlib ./gbasic "examples/stats_${n}_test.bas" </dev/null \
        >"$d/$n.native.stdout" 2>"$d/$n.native.stderr" || rc=$?
    printf '%s\n' "$rc" >"$d/$n.native.status"
    rc=0
    (cd "$d" && env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/gbasic-java-1.0-SNAPSHOT.jar" \
        "org.gbasic.migration.examples.Stats${cls}Test" </dev/null) \
        >"$d/$n.jar.stdout" 2>"$d/$n.jar.stderr" || rc=$?
    printf '%s\n' "$rc" >"$d/$n.jar.status"
    diff -u "examples/stats_${n}_test.out" "$d/$n.native.stdout" || exit 1
    for stream in stdout stderr status; do
        diff -u "$d/$n.native.$stream" "$d/$n.jar.$stream" || exit 1
    done
done
```

Maven Central returned HTTP 429 on this VM. A user-local
`~/.m2/settings.xml` mirrors Central to
`https://maven-central.storage-download.googleapis.com/maven2/`; the
project POM and dependency versions were not changed.

### Supplemental native checks

Re-run the checked-in upstream fixtures and compare all three streams:

```bash
for probe in branches warning error matrix_error exact_boundaries; do
    n="stats_native_$probe"
    rc=0
    GBASIC_PATH=stdlib ./gbasic "java/src/test/resources/$n.bas" </dev/null \
        >"$d/$n.native.stdout" 2>"$d/$n.native.stderr" || rc=$?
    printf '%s\n' "$rc" >"$d/$n.native.status"
    for stream in stdout stderr status; do
        diff -u "java/src/test/resources/$n.$stream" "$d/$n.native.$stream" || exit 1
    done
done
```

All five matched the captured native snapshots. Maven's existing
`StatsNativeParityTest` checks these same snapshots against Java.
The focused OLS overflow case uses a predictor of 4,000,000,000: exact
matrix multiplication overflows, emits the located
`stdlib/matrix.bas:65:37 [2112]` warning without halting, and the count
still renders as exact `4`. Fractional count/window probes use
`1.00000000000000001` or `1.99999999999999999`, and the exact difference
between `0.100000000000000003` and `0.100000000000000001` is preserved as
decimal `0.000000000000000002`, without rounding the observed result.

To reproduce the post-bootstrap stream probe, put the following in
`$d/rng-tail.gbas` using the original source as input (without modifying it):

```bash
sed 's@load stats from "../stdlib/stats.bas"@load stats@; /end program/i\    print(random())' \
    examples/stats_resample_test.bas >"$d/rng-tail.gbas"
GBASIC_PATH=stdlib ./gbasic "$d/rng-tail.gbas"
```

A Java caller invoking `StatsResampleTest.main(new String[0])` then
`GbPrint.print(Stats.random())` emitted the same entire stdout including
the last unrounded line `0.6932162392976512`, no stderr, and exit 0.
Additional native fixtures named `rng-fractional.gbas` and
`rng-reversed.gbas` contain respectively `print(random_int(1.5, 6))` and
`print(random_int(6, 1))` on line 1; run with
`GBASIC_PATH=stdlib ./gbasic "$d/<name>.gbas"`. The Java callers invoked
`Stats.randomInt` with the corresponding exact arguments and the same file
path, line 1, column 1. The caller printed caught `GbError` as
`runtime error at <file>:<line>:<col>: <message>` and exited 1. Both
refusals matched empty stdout, exact stderr (respectively
`random_int bounds must be whole numbers` and
`random_int upper bound is below the lower bound`), and status 1.

## Rule-to-test mapping

Each dynamic golden below executes the actual Java main with unchanged
`.out` bytes, asserts no stderr, and fails if a refusal becomes an exception.
The in-process tests are complemented by the CLI status captures above.

| Spec | Rules | `Wave2StatsBatch05ParityTest` |
| --- | --- | --- |
| OLS | R01–R03; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_ols_test.bas`; `olsR01CrossProductOverflowWarnsAndKeepsExactCount` |
| Optimize | R01–R04; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_optimize_test.bas` |
| Power | R01–R06; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_power_test.bas`; `timeseriesR03AndPowerR03RespectExactDecimalBoundaries` |
| Proportions | R01–R07; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_proportions_test.bas` |
| Reliability | R01–R05; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_reliability_test.bas` |
| Resample | R01–R06; V01–V03 | `v01AndV02GoldensAndRefusals` / `stats_resample_test.bas`; `resampleV03KeepsTheNativeStreamPositionAfterBootstrap`; `resampleR01BoundsRefusalsCarryTheNativeCallSite` |
| Robust SE | R01–R05; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_robust_se_test.bas` |
| Time series | R01–R08; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_timeseries_test.bas`; `timeseriesR03AndPowerR03RespectExactDecimalBoundaries` |

## Verification

| Check | Observed result |
| --- | --- |
| `make dev` | Exit 0; no compiler warnings. |
| `cd java && mvn -B verify` | After merging base `e38b813c38d8c86c30debfb309c2f53a87023b2a`: `Tests run: 1217, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. All 12 batch-05 `Wave2StatsBatch05ParityTest` cases, all 14 upstream `StatsExamplesParityTest` cases, and all 29 `StatsNativeParityTest` cases passed. |
| Coverage | Original batch measurement before the base merge, from the diff against the branch point intersected with executable lines in `java/target/site/jacoco/jacoco.xml`: 280 of 290 added/changed executable production lines covered (96.6%, above the 80% plan target). The plugin's `coverage_gate.py check` reports it does not apply because the repo has no `.aidlc/config.yml`. |
| Secure coding | Semgrep 1.190.0, `p/owasp-top-ten`, `p/secrets`, `p/java`, metrics off: 99 rules, 11 changed Java files, 0 findings. The existing deterministic RNG is for statistical sampling, not credentials or identifiers. |
| Data handling | `scan_diff.py "$PWD" --base origin/devin/1797735878-java-migration`: clean. Only fixed source/demo data; no personal data, secrets, live clients, or persistent writes. |
| End to end | Reran all eight native/standalone JAR comparisons after the base merge. All eight still matched the tracked stdout goldens and each other byte-for-byte, with empty stderr and exit 0 on both sides. No services, UI, or recording apply. |

## Risks, gaps and rollback

The repository-wide native gate is not green. Lane 1 of `tests/run_all.sh`
was stopped after the two failures below; lane 2 was not run. Both failures
also reproduced on the unmodified migration base, independently of the
eight passing statistics comparisons.

To reproduce on the base, run from the repository root (the worktree path
must not already exist):

```sh
git worktree add --detach ../gbasic-wave2-stats-base f88d618b8189937513e1a7ac03e595ea50f088aa
cd ../gbasic-wave2-stats-base
make -j4
./tests/run_csv.sh
./tests/run_doc_examples.sh
```

- CSV exited 1: `FAIL roundtrip` and
  `FAIL tests/run_csv.sh (1 of 22 checks failed)`.
- Documentation examples exited 1:
  `FAIL tests/run_doc_examples.sh (3 of 14 checks failed)`. Stale
  `needs-context` markers were reported at `docs/tutorial.md:1537`,
  `docs/tutorial.md:1614`, and `docs/reference.md:6352`. The example at
  `docs/reference.md:8447` reported
  `process.start: could not execute 'gbasic': No such file or directory`.

The eight demos have no adapter-dependent branches, input-driven public
business API, or artifact comparisons. Fixed-path parity does not audit
every domain of the upstream stats library, or imply parity for arbitrary
PRNG bounds beyond the applicable checks above. No Money arithmetic,
wide-count narrowing in a CLI input, or user-controlled divisors occur in
these programs. Independent wave audit and PR review are outside this batch.
Revert the additive batch commit to roll back; the original source and
goldens remain intact.

## AI disclosure

AI-assisted migration and evidence assembly; the tracked source, native
runs, and existing goldens are the behavior oracles.
