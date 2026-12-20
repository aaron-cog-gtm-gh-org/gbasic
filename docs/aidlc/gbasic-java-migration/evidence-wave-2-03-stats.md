# Evidence: gbasic-java-migration — Wave 2 statistics examples (batch 03)

## Scope and traceability

Eight standalone Java 17 entry points in `org.gbasic.migration.examples`
translate the fixed source fixtures, loops and output formatting. They call
the integrated `org.gbasic.migration.stdlib.Stats` implementation; no
interpreter, BASIC source access, JNI or new runtime dependency is needed.
The original BASIC sources and tracked goldens are unchanged.

- Approved [migration plan](plan.md); no scope or public API changes.
- Head branch: `devin/java-migration-wave-2-03-stats`.
- PR base: `devin/1797735878-java-migration`. After `git fetch origin`,
  `git merge-base --is-ancestor f88d618b8189937513e1a7ac03e595ea50f088aa origin/devin/1797735878-java-migration`
  exited 0; the branch point was that exact SHA.
- Shared fix: `StatsDistributions.negbinomPmf` now reports column 82 on a
  refused `log(1-p)` at `stdlib/stats.bas:4457`. The prior Java location was
  84 (the `log` token); native reports column 82 (the enclosing product).
  Only location metadata changed. The Wave 1 `StatsDistributionTest` and
  `StatsNativeParityTest` remain unchanged and ran in the full build.

## Verification

```text
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0, Time elapsed: 2.124 s -- in org.gbasic.migration.examples.Wave2StatsExamplesTest
[INFO] Tests run: 1140, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Ubuntu: installed `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`;
`make -j4` exited 0. Maven Central returned HTTP 429 on this VM, so a
user-local Maven Central mirror pointed at
`https://maven-central.storage-download.googleapis.com/maven2/`. No build
files changed. Verification command: `(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)`.

| Source stem (under `examples/`) | Java class | stdout vs. native and tracked golden | stderr | Status |
| --- | --- | --- | --- | --- |
| `cookbook_econ_test` | `CookbookEconTest` | Byte-identical | Both empty | Both 0 |
| `cookbook_social_test` | `CookbookSocialTest` | Byte-identical | Both empty | Both 0 |
| `stats_arima_mle_test` | `StatsArimaMleTest` | Byte-identical | Both empty | Both 0 |
| `stats_arima_test` | `StatsArimaTest` | Byte-identical | Both empty | Both 0 |
| `stats_cluster_test` | `StatsClusterTest` | Byte-identical | Both empty | Both 0 |
| `stats_correlation_test` | `StatsCorrelationTest` | Byte-identical | Both empty | Both 0 |
| `stats_dist_test` | `StatsDistTest` | Byte-identical | Both empty | Both 0 |
| `stats_distribution_test` | `StatsDistributionTest` | Byte-identical | Both empty | Both 0 |

Separate native and Java probes also matched stdout, stderr and status for
wide-count/exact-floor/uniform boundaries (0), negative-binomial refusal (1),
and the next PRNG draw after each seeded entry point (0). No standalone
program creates artifacts or uses external services. A packaged
`CookbookEconTest` run from an empty directory, using only the built JAR and
an ignored argument, matched the golden with empty stderr, status 0, and no
artifacts.

### Reproduce process parity

Run from the repository root after building, with no stdin. All captures
are outside the checkout.

```bash
sudo apt-get update
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make -j4
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)

run="$HOME/wave-2-03-stats"
mkdir -p "$run"
compare() {
    local stem=$1 cls=$2
    local native="$run/$stem.native" jvm="$run/$stem.java"
    GBASIC_PATH=stdlib ./gbasic "examples/${stem}_test.bas" </dev/null >"$native.out" 2>"$native.err"
    printf '%s\n' "$?" >"$native.status"
    env -u JDK_JAVA_OPTIONS java -cp java/target/classes "org.gbasic.migration.examples.$cls" \
        </dev/null >"$jvm.out" 2>"$jvm.err"
    printf '%s\n' "$?" >"$jvm.status"
    diff -u "examples/${stem}_test.out" "$native.out" &&
        diff -u "$native.out" "$jvm.out" &&
        diff -u "$native.err" "$jvm.err" &&
        diff -u "$native.status" "$jvm.status"
}
compare cookbook_econ CookbookEconTest
compare cookbook_social CookbookSocialTest
compare stats_arima_mle StatsArimaMleTest
compare stats_arima StatsArimaTest
compare stats_cluster StatsClusterTest
compare stats_correlation StatsCorrelationTest
compare stats_dist StatsDistTest
compare stats_distribution StatsDistributionTest
```

### Supplementary native probes

The following were written under `$run`, not into the tracked examples.
Use `GBASIC_PATH=stdlib ./gbasic "$run/boundaries.gbas"` and the same command
with `refusal.gbas`, capturing stdout, stderr and status as above. The
corresponding Java calls and assertions are in `Wave2StatsExamplesTest`.

```basic
' boundaries.gbas
load stats
print("wide " + string(stats.binom_pmf(2147483648, 2147483648, 1)))
print("under " + string(stats.pois_pmf(0.999999999999999999, 0)))
print("inexact " + string(stats.pois_pmf(0.999999999999999999e0, 0)))
print("upper " + string(stats.uniform_quantile(1.00000000000000001, 2, 8)))
print("upper_inexact " + string(stats.uniform_quantile(1.00000000000000001e0, 2, 8)))
print("exact " + string(stats.uniform_quantile(0.5, 0.100000000000000001, 0.100000000000000003)))
print("overflow " + string(stats.uniform_quantile(0.5, -1, 9223372036854775807)))
print("reversed " + string(stats.uniform_quantile(1.5, 9223372036854775807, -1)))
```

```text
wide 1
under 1
inexact 0
upper unknown
upper_inexact 8
exact 0.100000000000000002
overflow 4.611686018427388e+18
reversed unknown
```

Stderr: `warning: this difference of two exact integers does not fit a whole number the runtime can hold, so the answer is approximate from here on at stdlib/stats.bas:4153:27 [2112]`, exit 0.

```basic
' refusal.gbas
load stats
print("invalid_r " + string(stats.negbinom_pmf(0, 0, 1)))
print(stats.negbinom_pmf(0, 3, 1))
```

Stdout: `invalid_r unknown`. Stderr: `runtime error at stdlib/stats.bas:4457:82: log of a non-positive number`, exit 1.
The JVM probe caught `GbError` and rendered its structured diagnostic and exit
status; the JUnit test also asserts code 1003.

To reproduce the stream probes, copy `cookbook_social_test.bas` and
`stats_cluster_test.bas` to `$run`, replace their source-relative
`load stats from "../stdlib/stats.bas"` with `load stats`, then insert
`print(stats.sample([0, 1, 2, 3, 4, 5], 4))` immediately before `end program`.
Run with `GBASIC_PATH=stdlib` from the root. The added final line is
`[4,0,2,3]` for social and `[5,4,3,2]` for clustering; each leaves stderr
empty and status 0. The Java version same-process calls the port's main and
then `Stats.sample` without a second seed.

## Rule-to-test map

All methods below are in `Wave2StatsExamplesTest`. The linked specs map
each rule to the original source range and the exact golden row(s) asserted.

| Spec | Rules and vectors | Test method |
| --- | --- | --- |
| [Econometrics](../../specs/cookbook_econ_test.md) | ECON-R1–R9 / V1–V9 | `econRecipes` |
| [Social sciences](../../specs/cookbook_social_test.md) | SOCIAL-R1–R9 / V1–V9, V11 | `socialRecipesAndSeededSideEffect` |
| Same | SOCIAL-R9 / V10 (dominant absolute loading, ties, reversed factors and split groups) | `socialFactorLeadComparisonUsesAbsoluteValuesAndTiesGoToFirst` |
| [ARMA MLE](../../specs/stats_arima_mle_test.md) | ARIMA_MLE-R1–R4 / V1–V4 | `exactArmaAndArimaWithShortSeriesRefusal` |
| [AR and ARIMA](../../specs/stats_arima_test.md) | ARIMA-R1–R5 / V1–V5 | `autoregressionDifferencingCssAndFitRefusals` |
| [Clustering](../../specs/stats_cluster_test.md) | CLUSTER-R1–R5 / V1–V6 | `clusteringLinkagesPcaRefusalsAndSeededSideEffect` |
| [Correlation](../../specs/stats_correlation_test.md) | CORRELATION-R1–R3 / V1–V3 | `correlationEffectSizesAndDomainRefusals` |
| [Classical distributions](../../specs/stats_dist_test.md) | DIST-R1–R5 / V1–V5; V6 (wide count, floor and numeric kinds) | `classicalDistributionsAndParameterGuards`; `classicalDiscreteBoundariesPreserveWideCountsAndExactFloors` |
| [Expanded distributions](../../specs/stats_distribution_test.md) | DISTRIBUTION-R1–R4 / V1–V4; V5–V6 (guards and located warning); V7 (refusal order and location) | `expandedDistributionsAndParameterGuards`; `uniformQuantileKeepsExactComparisonAndWarnsOnlyAfterGuards`; `negativeBinomialRejectsInvalidSizeBeforeEvaluatingLog` |

## Coverage, security and data handling

- JaCoCo: **474/475 changed executable lines (99.79%)**, above the plan's 80%
  minimum. The one uncovered line returns the middle item for an odd-length
  median; the actual age fixture has ten observations. Coverage hook:
  `coverage_gate.py check "$PWD" --markdown` reported no
  `.aidlc/config.yml`; percentage computed from `java/target/site/jacoco/jacoco.xml`.
- Manual security review: no new dependencies, untrusted input, file/network
  access, external calls or authentication. No automated security scan:
  Snyk, Semgrep and Gitleaks were unavailable. UI and recording are not
  applicable to these CLI examples.
- `scan_diff.py "$PWD" --base origin/devin/1797735878-java-migration` reported
  one false positive in the control-event vector in `CookbookSocialTest`
  (line 102). The repeated values are event-indicator ones copied from the
  anonymized published control-group example at
  `examples/cookbook_social_test.bas:86`, not a card number. The batch has
  no personal identifiers, secrets or live records.

## Remaining gaps and rollback

No assigned program or adapter path was deferred. Parity is for the eight
fixed standalone examples and the cited supplementary vectors, not a new
audit of every Stats export or a claim about other platforms. Independent
review is pending. Roll back by reverting the batch commit; the interpreter,
native examples and goldens remain untouched.

Devin (AI) implemented the batch under the user-approved migration plan.
Human review is required before merge.
