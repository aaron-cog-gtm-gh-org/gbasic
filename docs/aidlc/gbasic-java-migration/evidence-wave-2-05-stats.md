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
  shared runtime changes expose two raw RNG operations and preserve native
  unsigned integer spans in `StatsSemantics`, so raw draws and resampling
  advance the same seeded stream. Raw integer-bound refusals carry caller
  coordinates; internal library calls retain their original coordinates.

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

### Wide RNG bounds (PR #55 review)

Native `src/eval.c:45577–45601` validates the binary64 views of the
bounds, casts their difference to `uint64_t` before adding one, samples
with unsigned rejection and remainder, converts the offset back to
binary64, and adds it to the lower bound. Java keeps the span and offset
as unsigned bit patterns in a `long` and rounds the offset once when
converting it to binary64. An exact upper bound of 2^63−1 has the same
binary64 view as 2^63; 9223372036854774784 is the nearest representable
binary64 integer below 2^63. The two widths at and above 2^64 reproduce
the observed zero cast on this Linux native build; C does not define
that conversion portably.

Generate and run each native probe from the repository root:

```bash
d="$HOME/wave2-stats-parity"
mkdir -p "$d"
probe_wide() {
    local name=$1 lo=$2 hi=$3 f rc=0
    f="$d/wide-$name.gbas"
    {
        printf 'seed(42)\nprint(random_int(%s, %s))\n' "$lo" "$hi"
        if [ "$name" = rejection ]; then
            printf 'print(random_int(%s, %s))\n' "$lo" "$hi"
        fi
        printf 'print(random())\n'
    } >"$f"
    GBASIC_PATH=stdlib ./gbasic "$f" >"$d/wide-$name.native.stdout" \
        2>"$d/wide-$name.native.stderr" || rc=$?
    printf '%s\n' "$rc" >"$d/wide-$name.native.status"
}
probe_wide review 0 13835058055282163712
probe_wide wide-offset 0 17293822569102704640
probe_wide cross -6917529027641081856 6917529027641081856
probe_wide negative -13835058055282163712 -2305843009213693952
probe_wide below 0 9223372036854774784
probe_wide exact-below 0 9223372036854775807
probe_wide threshold 0 9223372036854775808
probe_wide above-positive 9223372036854775808 10376293541461622784
probe_wide int32 0 2147483648
probe_wide uint64 0 18446744073709551616
probe_wide above-uint64 0 36893488147419103232
probe_wide rejection 0 11529215046068469760
probe_wide fractional -1.5 9223372036854775808
probe_wide reversed 9223372036854775808 0
```

| Probe | Java before | Native and Java after (first draw) |
| --- | --- | --- |
| review | `6.618657487262384e+18` | `2.0069714688349962e+18` |
| wide-offset | `6.618657487262384e+18` | `1.584202952411716e+19` |
| cross | `-2.988715403786977e+17` | `-4.910557558806086e+18` |
| negative | `-7.21640056801978e+18` | `-9.522243577233474e+18` |
| below | `6.618657487262385e+18` | `6.618657487262385e+18` |
| exact-below, threshold | `6.618657487262384e+18` | `6.618657487262384e+18` |
| above-positive | `1.0077422001082925e+19` | `1.0077422001082925e+19` |
| int32 | `713858202` | `713858202` |
| uint64, above-uint64 | `6.618657487262384e+18` | `0` |
| rejection | `6.618657487262384e+18` | `4.31281447804869e+18` |

Each single-draw success then printed `0.2524601084204602`. In the
rejection probe, the second bounded draw and following raw draw changed
from `4.657067008853196e+18` and `0.9993385149297447` to the native
`6.905326781841503e+18` and `0.3400066410786572`. Both refusals still exit 1
with empty stdout and the native message at line 2, column 1. The JUnit
suite pins the native strings, successful result kind, stream position,
and diagnostic fields.

The implementation in `StatsSemantics.java` is hand-written, as are the
raw RNG accessors before the generated marker in `Stats.java`.
`python3 tools/migrate_stats.py` left the staged source and generated
outputs unchanged (`git diff --exit-code`).

## Rule-to-test mapping

Each dynamic golden below executes the actual Java main with unchanged
`.out` bytes, asserts no stderr, and fails if a refusal becomes an exception.
The in-process tests are complemented by the CLI status captures above.

| Spec | Rules | `StatsExamplesParityTest` |
| --- | --- | --- |
| OLS | R01–R03; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_ols_test.bas`; `olsR01CrossProductOverflowWarnsAndKeepsExactCount` |
| Optimize | R01–R04; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_optimize_test.bas` |
| Power | R01–R06; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_power_test.bas`; `timeseriesR03AndPowerR03RespectExactDecimalBoundaries` |
| Proportions | R01–R07; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_proportions_test.bas` |
| Reliability | R01–R05; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_reliability_test.bas` |
| Resample | R01–R06; V01–V03; wide bounds | `v01AndV02GoldensAndRefusals` / `stats_resample_test.bas`; `resampleV03KeepsTheNativeStreamPositionAfterBootstrap`; `resampleR01BoundsRefusalsCarryTheNativeCallSite`; `randomIntUsesTheNativeUnsignedSpan`; `randomIntRejectsDrawsBelowTheUnsignedThreshold`; `randomIntPreservesLocatedWideBoundRefusals` |
| Robust SE | R01–R05; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_robust_se_test.bas` |
| Time series | R01–R08; V01/V02 | `v01AndV02GoldensAndRefusals` / `stats_timeseries_test.bas`; `timeseriesR03AndPowerR03RespectExactDecimalBoundaries` |

## Verification

| Check | Observed result |
| --- | --- |
| `make dev` | Exit 0; no compiler warnings. |
| `cd java && mvn -B verify` | After merging base `22751068b046e78464b55d3ad62000927409b84c` and fixing unsigned spans: `Tests run: 1251, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. All 40 combined `StatsExamplesParityTest` cases and all 29 `StatsNativeParityTest` cases passed. |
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
