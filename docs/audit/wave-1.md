# Wave 1 independent parity audit

**Verdict: FAIL (fixes required) at `dc9f5fde`.** The remediation resolves all four earlier findings (F1–F4) for every case I re-ran against native. The fresh probes found two new MEDIUM Finance divergences, neither of which is accepted. Finance crashes with a raw Java `ArithmeticException` when a period count is 2^31 or more (F5). Finance's `nper` prints `inf` and exits 0 where native refuses with a located `division by zero` and exits 1 (F6). There are also two LOW gaps. 8 of 3,065 non-money `fake.lognormal` results differ from native in the last digit (F7). One exact-Money divergence from native's binary64 is in the accepted class but is not recorded in `.migration/progress.md` (F8). There are no regressions: the Java suite is green, all 60 executables match native, and every Wave 1 `.out` golden matches byte for byte.

| Count | Value |
| --- | --- |
| Programs in scope (13 `wave-1-*` batches) | 80 (60 executable examples, 20 stdlib libraries) |
| Converted with class + spec + test | 80 / 80 (0 deferred) |
| PASS | 65 |
| FAIL | 2 (`stdlib/finance.bas`: F5, F6, F8; `stdlib/fake.bas`: F7) |
| UNTESTED (live external service) | 1 (`examples/llm/smoke_ask.bas` live provider path) |
| PASS, suite only (no independent native diff by the auditor beyond the refusal probes below) | 12 |
| Wave 1 `.out` goldens byte-identical (native and Java) | 58 / 58 |
| Earlier findings F1–F4 | 4 / 4 resolved |
| Open findings | 2 MEDIUM (F5, F6), 2 LOW (F7, F8), 2 INFO (I1, I2) |
| Accepted divergences re-verified | 5 / 5 accurate (not re-flagged) |
| `cd java && mvn -B verify` | 1117 tests, 0 failures, 0 errors, 0 skipped |

## Audited revision

The audited revision is `dc9f5fde` (`gbasic-java-migration: remediate Wave 1 numeric and diagnostic parity`), the tip of `origin/devin/1797735878-java-migration`. It descends from `56c99d41` (`Merge PR #46: migrate Wave 1 data analysis programs`), so the branch contains PR #46 and the Stats sources (`tools/migrate_stats.py` and every `Stats*` class). The first version of this report said `2d508baa` does not contain PR #46. That wording was misleading: `2d508baa` is the first parent of the PR #46 merge, and the migration branch, and every revision this audit covers, includes the merge and all Wave 1 PRs #34–#46. The first audit pass ran at `56c99d41`. This pass merged `dc9f5fde` into the audit branch with a normal merge (`2cbbce3d`), and all results below are from that tree.

The remediation (`git diff --numstat 56c99d41 dc9f5fde`) touches only `Finance.java`, `Fake.java`, `AriDiscover.java`, `Automation.java` and their four test classes. It does not change `java/src/main/java/org/gbasic/migration/runtime`.

## Method

- Native: `make -j8` with `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev` installed. `./gbasic --version` reports `gBASIC (Good BASIC) 1.0.0-rc1+2cbbce3d`. The build includes XML, libcurl, SQLite, crypto, XLSX, ZIP, TLS and G-SQL. It leaves out PostgreSQL, ODBC, LDAP, Qt and LLVM, but no Wave 1 program needs any of those. The C library is glibc 2.35 (Ubuntu).
- Java: OpenJDK 17.0.21.1. `cd java && mvn -B verify` passed with 1117 tests, 0 failures, 0 errors and 0 skipped. Java runs used `java -cp java/target/classes <class>` from the repository root, with `JDK_JAVA_OPTIONS` unset. That variable adds a `NOTE: Picked up JDK_JAVA_OPTIONS` line to stderr, which is environment noise and not program output.
- Executables: I re-ran all 60 examples with their default arguments through native (`GBASIC_PATH=stdlib ./gbasic <src>`) and through Java, and compared each stream with `cmp -s`. stdout, stderr and exit status were identical for all 60. All 58 stdout outputs with a sibling golden also matched the `.out` file byte for byte. I also re-ran `examples/persist_store_test.bas` in its `status`, `dialect`, `roundtrip` and `speed` modes, each in its own temporary directory. Both sides matched `tests/persist/<mode>.out`, with identical stderr and exit 0.
- Libraries have no executable entry point. For those, I wrote disposable native `.bas` probes and matching hand-written Java callers. These are not committed. I chose the inputs independently, and the expected results come only from native.
  - Refusals ran as one process per case. The Java caller prints a caught `GbError`/`GbRuntimeException` as `runtime error at <source>:<line>:<column>: <message>` and exits 1, which mirrors native's top-level report. Each case compares stdout, stderr and exit status.
  - Inputs covered exact-decimal boundaries (`0.99999999999999999`, `1.00000000000000001`, `0.00000000000000001`), integers above 2^53 (`9007199254740993`), the int32 and int64 limits, and the `[2100]`/`[2112]` warnings.
- Originals: `git diff --name-status 0d3206c3 HEAD -- '*.bas' '*.gb' '*.gbas' '*.out'` lists 5 paths. All 5 are additions of `java/src/test/resources/stats_native_*.bas`. No original source or golden was modified, deleted or renamed.

## Earlier findings — re-verification at `dc9f5fde`

| Finding | Status | Evidence |
| --- | --- | --- |
| W1-F1 (MEDIUM) Finance/Fake non-money results were DECIMAL128 | **Resolved** | All 7 original repro calls now print native's binary64 string (table below). In 26 further Finance calls, every non-money value is identical to native. The two exceptions are the `nper` refusal (F6) and one Money value (F8). |
| W1-F2 (MEDIUM) Fake seed overflow wrapped silently | **Resolved** | The 3 original repros match, as do the `[2112]` warnings at `stdlib/fake.bas:29:19` and `29:33`. A sweep of 13 seeds × 5 indexes × 4 generators covers below the overflow point (`9223344366`), at and above it (`9223344367`, `2^53`, `2^53 + 1`, `±(2^63 − 1)`, `-1`) and index `922337203685477`. Its 260 lines match native, with identical stderr. |
| W1-F3 (LOW) refusals without `file:line:col` | **Resolved** | 12 refusal subprocesses across Finance, Fake, Automation and AriDiscover match native on stdout, stderr (location included) and exit status 1 (table below). |
| W1-F4 (LOW) FinanceTest rounded away F1 | **Resolved** | `FinanceTest.assertInexact` checks `GbNumber.Kind.INEXACT` and the exact printed string. The old `rounded(...)` helper is gone. The expected strings match the native outputs I captured independently, for example `nper` `359.99752282078464`, `rate` `0.005000019116536995` and `irr` `0.09999999999999931`. The tests are not tautological. |

F1/F2 original repros (single script, native `GBASIC_PATH=stdlib ./gbasic`; Java calls `Finance`/`Fake` with `GbNumber.parse` arguments). Both exit 0, and stderr is identical: the `[2100]` warning at `stdlib/finance.bas:577:13`, then `[2112]` at `stdlib/fake.bas:29:19` and `29:33`.

| Call | Native = Java |
| --- | --- |
| `finance.effective(0.99999999999999999, 12)` | `1.6130352902246758` |
| `finance.nominal(0.99999999999999999, 12)` | `0.7135571323115437` |
| `finance.periodic(0.99999999999999999, 3)` | `0.3333333333333333` |
| `finance.rate(360, USD -1498.88, USD 250000.00)` | `0.005000019116536995` |
| `finance.nper(0.005, USD -1498.88, USD 250000.00)` | `359.99752282078464` |
| `finance.irr([USD -100.00, USD 230.00, USD -132.00])` | `0.09999999999999931` |
| `finance.year_fraction(2026-01-31, 2026-03-31, "30/360")` | `0.16666666666666666` |
| `fake.lognormal(42, 7, 100, 0.5)` / `fake.amount(42, 7, "USD", 100, 0.5)` | `107.23660033584237` / `107.24` |
| `fake.between(9007199254740993, 1, 1, 1000000)` | `74636` |
| `fake.between(9007199254740992, 0, 1, 1000000)` | `74636` |
| `fake.lognormal(9007199254740993, 9007199254740993, 1.00000000000000001, 0.99999999999999999)` | `0.00321556770595131` |

Further Finance results that are identical on both sides: `nper` at rate 0 (`166.79120409906062`) and with `"begin"` timing (`355.04909644418893`); `rate(360, ..., 0, "begin")`; `effective(1.00000000000000001, 365)`; `effective(0.12, 1)`; `nominal(1.00000000000000001, 4)`; `continuous` at `1.00000000000000001` and `0.99999999999999999`; `from_continuous` at `0.99999999999999999` and `0.00000000000000001`; all four `year_fraction` conventions from 2024-02-29 to 2026-03-01; `irr`, `xirr` and `xnpv` on three USD flows; `npv(0.99999999999999999, ...)`; `pmt` end and begin; `fv(1.00000000000000001, 3, USD -100.00, USD 1000.00)`; `sln`; `ddb`; and `periodic(0.12, 2147483647)` (`5.587935450294956e-11`). `finance.rate(12, USD -100.00, USD 1000.00, USD 200.00)` refuses identically on both sides: `stdlib/finance.bas:192:13`, exit 1.

Refusals (one process each; stdout empty on both sides; stderr and exit status identical):

| Input | Native stderr (= Java) | Exit |
| --- | --- | --- |
| `finance.pmt(-1, 1, USD 0.01)` | `runtime error at stdlib/finance.bas:38:13: finance.pmt needs a period rate above -100%` | 1 / 1 |
| `finance.sln(USD -100.00, USD 230.00, 1.5)` | `runtime error at stdlib/finance.bas:45:13: finance.sln expects a whole number of periods, 1 or more` | 1 / 1 |
| `finance.year_fraction(2024-02-29, 2026-03-01, "bogus")` | `runtime error at stdlib/finance.bas:389:9: finance.year_fraction: unknown convention "bogus" -- use actual/360, actual/365, actual/actual or 30/360` | 1 / 1 |
| `finance.irr([USD 100.00, USD 230.00])` | `runtime error at stdlib/finance.bas:529:13: finance.irr: no rate between -100% and 1000% makes these flows break even` | 1 / 1 |
| `finance.periodic(0.12, 0)` | `runtime error at stdlib/finance.bas:45:13: finance.periodic expects a whole number of periods, 1 or more` | 1 / 1 |
| `finance.effective(-1.00000000000000001, 12)` | `runtime error at stdlib/finance.bas:38:13: finance.effective needs a period rate above -100%` | 1 / 1 |
| `fake.lognormal(2026, 0, 0, 1)` | `runtime error at stdlib/fake.bas:96:13: fake.lognormal needs a positive median` | 1 / 1 |
| `fake.lognormal(1, 1, 0.99999999999999999 - 1, 1)` | same as above | 1 / 1 |
| `fake.date_between(1, 1, 2026-03-01, 2024-02-29)` | `runtime error at stdlib/fake.bas:214:13: fake.date_between: the window ends before it starts` | 1 / 1 |
| `automation.assign("x", 1.00000000000000001)` | `runtime error at stdlib/automation.bas:176:13: automation.assign: holdout_rate must be at least 0 and below 1 -- holding everything back means never acting` | 1 / 1 |
| `ari_discover.profile_corpus([])` | `runtime error at stdlib/ari_discover.bas:951:9: ari_discover.profile_corpus: no sources` | 1 / 1 |

`finance.nper(0.1, USD 100.00, USD 100.00)` is not a refusal on either side. Both print `-0.9999999999999996` and exit 0.

## Open findings

### W1-F5 — MEDIUM — Finance period counts of 2^31 or more crash with a raw `ArithmeticException`

`Finance.java:54–57` (`periods`) returns `n.intValueExact()`. Every count argument goes through it: `Finance.java:121` (`pmt`/`pv`/`fv` via `solveMoney`), `:198` (`rate`), `:219` (`periodic`), `:225`/`:232` (`effective`/`nominal`), `:423` (`schedule`), `:451` (`sln`) and `:458`/`:467` (`ddb`). Native `_check_periods` (`stdlib/finance.bas:43–48`) accepts any positive whole number and carries on in gBASIC arithmetic. So for counts from 2^31 upwards, native returns a value or a located refusal, and Java dies with an uncaught `java.lang.ArithmeticException: Overflow` stack trace, which is not a gBASIC diagnostic.

Repro (`load finance`, `p {USD}= "250000.00"`, `k {USD}= "1000.00"`, `b {USD}= "200.00"`; one process per line):

| Input | Native stdout / stderr / exit | Java stdout / stderr / exit |
| --- | --- | --- |
| `print finance.periodic(0.12, 9007199254740993)` | `1.3322676295501878e-17` / empty / 0 | empty / `Exception in thread "main" java.lang.ArithmeticException: Overflow` `at java.base/java.math.BigDecimal.intValueExact(BigDecimal.java:3702)` … / 1 |
| `print finance.periodic(0.12, 2147483648)` | `5.587935447692871e-11` / empty / 0 | same exception / 1 |
| `print finance.effective(0.12, 2147483648)` | `0.12749672254382816` / empty / 0 | same exception / 1 |
| `print finance.sln(k, b, 2147483648)` | `0.00` / empty / 0 | same exception / 1 |
| `print finance.pmt(0.005, 2147483648, p)` | empty / `runtime error at stdlib/finance.bas:117:26: money scale factor is not a number` / 1 | same exception / 1 |
| `print finance.ddb(k, b, 5, 2147483648)` | did not finish in about 3 minutes (killed, exit 143) | same exception / 1 |
| `print finance.periodic(0.12, 2147483647)` (control) | `5.587935450294956e-11` / empty / 0 | identical |

Fix owner: `program-convert`. Carry period counts as `long`/`BigDecimal` (or `GbNumber`) and follow native's arithmetic and refusals. The `pmt` refusal location is `stdlib/finance.bas:117:26`. Add these inputs to `FinanceTest` and `docs/specs/finance.md`.

### W1-F6 — MEDIUM — `finance.nper` returns `inf` where native refuses with a located division by zero

`Finance.java:191` returns `Math.log(numerator / denominator) / Math.log(onePlus(rate, r))`. When `1 + rate` rounds to `1.0` in binary64 (any rate whose magnitude is below about 1.1e-16), the denominator is `0.0`, and Java's floating division yields `Infinity`. Native evaluates the same expression at `stdlib/finance.bas:166` (`return log(numer / denom) / log(1 + rate)`) and refuses gBASIC's division by zero at column 35.

```basic
load finance
p {USD}= "250000.00"
pay {USD}= "-1498.88"
print finance.nper(0.00000000000000001, pay, p)
```

| | Native | Java |
| --- | --- | --- |
| stdout | empty | `inf` |
| stderr | `runtime error at stdlib/finance.bas:166:35: division by zero` | empty |
| exit | 1 | 0 |

Fix owner: `program-convert`. Raise the located `division by zero` when the binary `log(1 + rate)` is zero, and add the case to `FinanceTest` and the spec.

### W1-F7 — LOW — `fake.lognormal` differs from native in the last digit for about 0.3% of draws

`Fake.java:143` computes `m.doubleValue() * Math.exp((total - 6) * sigma)`. Native computes `median * exp(_normal(base, i, 4) * sigma)` (`stdlib/fake.bas:98`) through the C library's `exp`. The order of operations is the same, but Java's `Math.exp` and glibc's `exp` do not always round the same way. In a sweep of `fake.lognormal(b, i, 250, 1.25)` for `b = 1..300` and `i = 0..9` (3,000 draws), plus 65 draws at `(100, 0.5)` over the overflow-edge seeds, 8 values differ by one unit in the last printed digit. Stderr and exit status are identical, and every Money result (`fake.amount` in USD and EUR, including median `0.99999999999999999`) matches.

| Call | Native | Java |
| --- | --- | --- |
| `fake.lognormal(14, 0, 250, 1.25)` | `579.1674954986305` | `579.1674954986304` |
| `fake.lognormal(47, 1, 250, 1.25)` | `156.76278898646754` | `156.76278898646757` |
| `fake.lognormal(53, 8, 250, 1.25)` | `560.6597049605426` | `560.6597049605427` |
| `fake.lognormal(54, 2, 250, 1.25)` | `333.27890073721073` | `333.2789007372108` |
| `fake.lognormal(161, 5, 250, 1.25)` | `260.3243153403782` | `260.32431534037823` |
| `fake.lognormal(167, 2, 250, 1.25)` | `68.47507920529493` | `68.47507920529492` |
| `fake.lognormal(230, 0, 250, 1.25)` | `548.6710933009168` | `548.6710933009169` |
| `fake.lognormal(261, 6, 250, 1.25)` | `96.5829386777076` | `96.58293867770759` |

Supporting evidence (my inference, not proof of the cause in each case): with identical binary64 inputs `x = -3 + k * 0.000137` for `k = 0..20000`, native `exp(x)` and Java `Math.exp(x)` differed in 37 of 20,001 results, and `log` and `pow` differed in 15 and 14. Two runs of the same Java program gave 25 and 37 `exp` differences. That is consistent with the JVM's interpreted and JIT-compiled `Math.exp` paths not always rounding the same way. `StrictMath.exp` differed in 1,145 results, so switching to it would make things worse. Finance's `rate`, `nper`, `effective`, `nominal`, `continuous`, `irr` and `xirr` use the same `Math.log`/`Math.pow`/`Math.exp`, so they carry the same last-digit risk, although none of the Finance values I probed differed.

Fix owner: the orchestrator. Either record "last-ulp binary64 transcendental differences (glibc libm vs `java.lang.Math`)" as an accepted divergence in `.migration/progress.md` and the Fake/Finance specs, or port a libm that matches glibc's rounding.

### W1-F8 — LOW — An exact-Money Finance divergence is not recorded in `.migration/progress.md`

`finance.pv(0.00000000000000001, 12, USD -100.00)` prints native `0.00` and Java `1200.00`. Native computes the annuity factor `((pow(1 + r, n) - 1) / r)` (`stdlib/finance.bas:93–97`) through binary64. There `1 + 1e-17` is `1.0`, so the factor collapses to 0. Java keeps exact decimal arithmetic and returns the mathematically correct present value. This falls in the accepted class "exact Money/decimal results where native goes through binary64", so it is not a failure. But `.migration/progress.md:651–656` and `docs/specs/finance.md:27` document only the `fv` guard-digit case. Fix owner: the orchestrator. Add this input to the accepted-divergence list and the spec. Both sides exit 0, and stderr is empty.

### W1-I1 — INFO — Stats generator output is reproducible and tested against native, not against itself

- **Reproducible output:** Re-running `python3 tools/migrate_stats.py` on the audited tree changes no file (`git status` is clean). So the 14 `Stats*.java` main classes, the 155 exports, `StatsNativeDrivers.java` and the generated spec are exactly the generator's output.
- **Semantic layer:** The generated code goes through `StatsSemantics`. That class implements gBASIC's exact/inexact arithmetic, overflow warnings at the original `stats.bas` line and column (`at / 1000, at % 1000`), and located `GbError`s.
- **Expected outputs come from native:** `StatsNativeParityTest` compares status, stderr and stdout with native-captured fixtures. I re-ran the 5 `stats_native_*` fixtures natively from the repository root, and all 5 match: status, stdout and stderr.
- **Independent probe:** This probe matched native byte for byte on stdout and stderr (two `[2112]` warnings at `stdlib/stats.bas:3567:27` and `3623:36`, then the located error):
  - `diff` above 2^53 and on 17-digit decimals
  - `zscore` with `1e-17 / 1e-17`
  - `sma`, `cumulative_return` and `max_drawdown` above 2^53
  - int64-overflowing `diff`
  - `zscore("a", 1, 1)`, which fails with `runtime error at stdlib/stats.bas:126:19: arithmetic operator '-' expected number but got string`
- **`double` overloads:** `Stats.java:82–…` has public overloads that take `double` (for example `normalPdf(double, double, double)`). They wrap their arguments as `GbNumber.inexact`. Exact callers use the `Object` overloads, so this is not a money or exact-decimal path.

### W1-I2 — INFO — the test harness supplies the Stats error trace lines

`StatsNativeParityTest.java:113–116` prints `runtime error at ...` itself, and adds `in library stats / in (top level)` only for `stdlib/matrix.bas` errors. This reproduces native's trace in the fixture, but the library does not emit it. That is acceptable for a library API, and it is recorded here so that nobody reads the fixture as library output.

## Accepted divergences — re-verified, not re-flagged

| Divergence (`.migration/progress.md`) | Independent result |
| --- | --- |
| W0-01 exact Money × scalar | Still accurate. For `USD` values `9223372036854.775807` (prints `9223372036854.78`), `9223372036854.78`, `9223372036854.77`, `9007199254740.99`, `9007199254.740993`, `0.99999999999999999` and `1.00000000000000001`, native and Java gave the same value, `m + m` and `m * 3` results, and the same `money value is out of range` / `USD stores 6` refusal messages. |
| Finance FV guard digit | Accurate. `finance.fv(r, 1, 0, USD 0.000001) * 1000000` returns native `-2.00, -2.00, -2.00` and Java `-1.00, -2.00, -2.00` for `r` = `0.49999999999999999, 0.5, 0.50000000000000001`. |
| W1-04-01 Acctexport quantity | Accurate on the native side: `q = 1000000000000.00499949` prints `1000000000000.005`, and `USD 1.00 * q` prints `1000000000000.00`. Java's exact path is pinned by `AcctexportTest.exactBigDecimalQuantityRoundingBoundariesAndXeroDiscount`. |
| Ownership malformed XML | Accurate. With the 13G fixture replaced by `<edgarSubmission><headerData>\n`, both sides print nothing on stdout and exit 1. Native stderr: `runtime error at examples/../stdlib/ownership.bas:227:9: xml: Premature end of data in tag headerData line 1 (line 2, column 1)`. Java stderr: `runtime error at examples/../stdlib/ownership.bas:227:9: xml: parse error`. |
| ARI unmapped regex diagnostics | Documented in `docs/aidlc/gbasic-java-migration/evidence-wave-1-10-ari.md:45,51`, and scoped as a known gap. I did not test it further. |
| Pre-existing native gate failures (`run_csv.sh`, `run_doc_examples.sh`) | Not rerun. These failures are native-only and unrelated to Java parity. |

## Static review

- **No stubs:** The 97 Java main files that Wave 1 added, and the 5 runtime files it changed, contain no `TODO`, `FIXME` or `UnsupportedOperationException`. The only "not implemented" text is the `read_status` registry value (`Acctexport.java:1973`), which is copied from `stdlib/acctexport.bas`.
- **No hard-coded golden output:** For every golden line of 25 characters or more (443 lines across the 58 goldens), I checked whether it appears as a literal in the Java class but not in the `.bas` source. There were 0 hits. Every class produces its output by execution, and the golden tests capture stdout from `main` (`GoldenTestSupport.assertStdout`).
- **No `double`/`float` on money or exact paths:** The only `double` uses in Wave 1 main code are:
  - Stats distributions and the Lanczos/erfc helpers. These are binary in native too.
  - `AriDiscover.java:1003`, which mirrors native's inexact display.
  - `GbXlsx.java:432`, which produces the cell display value.
  - `Dates` and `PersistJson`, which handle the inexact `GbNumber` kind.
  - `Fake.java` `randomBits`, which feeds the raw double bits of the (possibly degraded) seed into the PRNG, as native does. The non-money `Fake.lognormal` (`Fake.java:143`) and Finance's rate, period-count and year-fraction results (`Finance.java:166–213, 247–266, 388–409`) are binary64, as native is. `Finance.solveMoney` (`:118`), `npv` (`:320`), `xnpv` (`:344`), `schedule` (`:420`), `sln` (`:449`), `ddb` (`:465`) and `Fake.amount` (via `exactLognormal`, `Fake.java:156`) contain no `double`.
  
  No path uses binary arithmetic for Money.
- **Specs:** All 80 programs have a spec under `docs/specs/`. Each has a source-line-cited rule/branch table and test vectors, including error and refusal rows. I sampled `chart_test`, `Intake`, `forensics`, `FinioOfx`, `persist_store_test` and `dates_lib_test`. `finance.md` does not cover F5, F6 or F8.
- **Shared runtime is additive:** `git diff --numstat 0d3206c3 56c99d41 -- java/src/main/java/org/gbasic/migration/runtime` shows 153 lines added and 1 changed. The changed line is in `GbPrint.quoteScalar`, which now also accepts the new `ExactDecimal`. The changes are new `GbDecimalMath.exp`, `GbHtml` whitespace trimming for indentation-only children, `GbPrint.ExactDecimal`, located `GbRuntimeException` constructors and `GbXlsx` additions. The three Wave 0 test files that Wave 1 touched (`DatetimeCookbookGoldenTest`, `DatesTest`, `PersistTest`) only gained lines (+48, +25, +31, with 0 deletions). The full suite, including every Wave 0 test, passes, so I saw no Wave 0 regression. The remediation `dc9f5fde` changes no runtime file.

## Per-program results

Key:

- **G**: the golden matched byte for byte, both native and Java.
- **N=J**: native and Java had identical stdout, stderr and exit status.
- **Probe**: an auditor library probe.
- **Suite**: Java tests and static review only; I did not run an independent native diff.

| # | Batch | Source | Java class (`org.gbasic.migration.*`) | Spec | Tests | Outcome | Evidence |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 01 | `examples/accounting_cookbook/01_first_entries.bas` | `examples.accounting_cookbook.Example01FirstEntries` | `01_first_entries.md` | AccountingCookbookTest | PASS | G, N=J |
| 2 | 01 | `examples/accounting_cookbook/02_a_month_of_business.bas` | `examples.accounting_cookbook.Example02AMonthOfBusiness` | `02_a_month_of_business.md` | AccountingCookbookTest | PASS | G, N=J |
| 3 | 01 | `examples/accounting_cookbook/03_closing_the_year.bas` | `examples.accounting_cookbook.Example03ClosingTheYear` | `03_closing_the_year.md` | AccountingCookbookTest | PASS | G, N=J |
| 4 | 01 | `examples/accounting_cookbook/04_what_gets_refused.bas` | `examples.accounting_cookbook.Example04WhatGetsRefused` | `04_what_gets_refused.md` | AccountingCookbookTest | PASS | G, N=J |
| 5 | 02 | `examples/chart_cookbook/01_first_chart.bas` | `examples.chart_cookbook.Example01FirstChart` | `01_first_chart.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 6 | 02 | `examples/chart_cookbook/02_frames_and_series.bas` | `examples.chart_cookbook.Example02FramesAndSeries` | `02_frames_and_series.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 7 | 02 | `examples/chart_cookbook/03_dates_on_the_axis.bas` | `examples.chart_cookbook.Example03DatesOnTheAxis` | `03_dates_on_the_axis.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 8 | 02 | `examples/chart_cookbook/04_money_at_face_value.bas` | `examples.chart_cookbook.Example04MoneyAtFaceValue` | `04_money_at_face_value.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 9 | 02 | `examples/chart_cookbook/05_bars.bas` | `examples.chart_cookbook.Example05Bars` | `05_bars.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 10 | 02 | `examples/chart_cookbook/06_histogram.bas` | `examples.chart_cookbook.Example06Histogram` | `06_histogram.md` | ChartCookbookBasicsTest | PASS | G, N=J |
| 11 | 03 | `examples/chart_cookbook/07_pie.bas` | `examples.chart_cookbook.Example07Pie` | `Example07Pie.md` | ChartCookbookTest | PASS | G, N=J |
| 12 | 03 | `examples/chart_cookbook/08_heatmap.bas` | `examples.chart_cookbook.Example08Heatmap` | `Example08Heatmap.md` | ChartCookbookTest | PASS | G, N=J |
| 13 | 03 | `examples/chart_cookbook/09_sparklines.bas` | `examples.chart_cookbook.Example09Sparklines` | `Example09Sparklines.md` | ChartCookbookTest | PASS | G, N=J |
| 14 | 03 | `examples/chart_cookbook/10_the_spec_layer.bas` | `examples.chart_cookbook.Example10TheSpecLayer` | `Example10TheSpecLayer.md` | ChartCookbookTest | PASS | G, N=J |
| 15 | 03 | `examples/chart_cookbook/11_dashboard_axes.bas` | `examples.chart_cookbook.Example11DashboardAxes` | `Example11DashboardAxes.md` | ChartCookbookTest | PASS | G, N=J |
| 16 | 04 | `stdlib/acctexport.bas` | `stdlib.Acctexport` | `Acctexport.md` | AcctexportTest, Wave104NativeParityTest | PASS, suite only | Accepted W1-04-01 re-verified natively |
| 17 | 04 | `stdlib/finio_bai2.bas` | `stdlib.FinioBai2` | `FinioBai2.md` | FinioBai2Test, Wave104NativeParityTest | PASS, suite only | — |
| 18 | 04 | `stdlib/finio_camt.bas` | `stdlib.FinioCamt` | `FinioCamt.md` | FinioCamtTest, Wave104NativeParityTest | PASS, suite only | — |
| 19 | 04 | `stdlib/finio_iso20022.bas` | `stdlib.FinioIso20022` | `FinioIso20022.md` | FinioIso20022Test, Wave104NativeParityTest | PASS, suite only | — |
| 20 | 04 | `stdlib/finio_nacha.bas` | `stdlib.FinioNacha` | `FinioNacha.md` | FinioNachaTest, Wave104NativeParityTest | PASS, suite only | — |
| 21 | 05 | `stdlib/finio_ofx.bas` | `stdlib.FinioOfx` | `FinioOfx.md` | FinioOfxTest | PASS | Probe: TRNAMT `9007199254740.99`, `-0.99999999999999999`, `90071992547409.93`. The statuses, the values and both `amount_not_decimal` issues are identical. |
| 22 | 05 | `stdlib/finio_rates.bas` | `stdlib.FinioRates` | `FinioRates.md` | FinioRatesTest | PASS, suite only | — |
| 23 | 05 | `stdlib/finio_registry.bas` | `stdlib.FinioRegistry` | `FinioRegistry.md` | FinioRegistryTest | PASS, suite only | — |
| 24 | 05 | `stdlib/finio_watch.bas` | `stdlib.FinioWatch` | `FinioWatch.md` | FinioWatchTest | PASS, suite only | — |
| 25 | 05 | `stdlib/intake.bas` | `stdlib.Intake` | `Intake.md` | IntakeTest | PASS, suite only | — |
| 26 | 06 | `examples/llm/smoke_ask.bas` | `examples.llm.SmokeAsk` | `SmokeAsk.md` | SmokeAskParityTest | UNTESTED (live) | The offline, no-credentials error path is N=J. The live Anthropic, OpenAI and Ollama paths need a real key or a local server, and the source marks them as manual. |
| 27 | 06 | `examples/llm_adapter_test.bas` | `examples.LlmAdapterTest` | `LlmAdapterTest.md` | LlmExamplesParityTest | PASS | G, N=J |
| 28 | 06 | `examples/llm_ask_json_test.bas` | `examples.LlmAskJsonTest` | `LlmAskJsonTest.md` | LlmExamplesParityTest | PASS | G, N=J |
| 29 | 06 | `examples/llm_retry_test.bas` | `examples.LlmRetryTest` | `LlmRetryTest.md` | LlmExamplesParityTest | PASS | G, N=J |
| 30 | 06 | `examples/llm_tools_test.bas` | `examples.LlmToolsTest` | `LlmToolsTest.md` | LlmExamplesParityTest | PASS | G, N=J |
| 31 | 07 | `examples/nlq_cookbook/01_a_first_grounding.bas` | `examples.nlq_cookbook.Example01AFirstGrounding` | `01_a_first_grounding.md` | NlqCookbookTest | PASS | G, N=J |
| 32 | 07 | `examples/nlq_cookbook/02_a_word_the_schema_never_heard.bas` | `examples.nlq_cookbook.Example02AWordTheSchemaNeverHeard` | `02_a_word_the_schema_never_heard.md` | NlqCookbookTest | PASS | G, N=J |
| 33 | 07 | `examples/nlq_cookbook/03_when_it_refuses.bas` | `examples.nlq_cookbook.Example03WhenItRefuses` | `03_when_it_refuses.md` | NlqCookbookTest | PASS | G, N=J |
| 34 | 07 | `examples/nlq_cookbook/04_the_values_a_column_holds.bas` | `examples.nlq_cookbook.Example04TheValuesAColumnHolds` | `04_the_values_a_column_holds.md` | NlqCookbookTest | PASS | G, N=J |
| 35 | 07 | `examples/nlq_cookbook/05_the_prompt_it_builds.bas` | `examples.nlq_cookbook.Example05ThePromptItBuilds` | `05_the_prompt_it_builds.md` | NlqCookbookTest | PASS | G, N=J |
| 36 | 07 | `examples/nlq_cookbook/06_reading_the_answer_back.bas` | `examples.nlq_cookbook.Example06ReadingTheAnswerBack` | `06_reading_the_answer_back.md` | NlqCookbookTest | PASS | G, N=J |
| 37 | 07 | `examples/nlq_cookbook/07_the_cache_key.bas` | `examples.nlq_cookbook.Example07TheCacheKey` | `07_the_cache_key.md` | NlqCookbookTest | PASS | G, N=J |
| 38 | 08 | `examples/dates_calendar_test.bas` | `examples.DatesCalendarTest` | `dates_calendar_test.md` | DatesExamplesParityTest | PASS | G, N=J |
| 39 | 08 | `examples/dates_hours_test.bas` | `examples.DatesHoursTest` | `dates_hours_test.md` | DatesExamplesParityTest | PASS | G, N=J |
| 40 | 08 | `examples/dates_lib_test.bas` | `examples.DatesLibTest` | `dates_lib_test.md` | DatesExamplesParityTest | PASS | G, N=J |
| 41 | 08 | `examples/dates_select_test.bas` | `examples.DatesSelectTest` | `dates_select_test.md` | DatesExamplesParityTest | PASS | G, N=J |
| 42 | 08 | `examples/datetime_cookbook/04_deadlines_and_ages.bas` | `examples.datetime_cookbook.Example04DeadlinesAndAges` | `04_deadlines_and_ages.md` | DatesExamplesParityTest | PASS | G, N=J |
| 43 | 08 | `examples/datetime_cookbook/05_business_calendar.bas` | `examples.datetime_cookbook.Example05BusinessCalendar` | `05_business_calendar.md` | DatesExamplesParityTest | PASS | G, N=J |
| 44 | 09 | `examples/datetime_cookbook/06_date_expressions.bas` | `examples.datetime_cookbook.Example06DateExpressions` | `06_date_expressions.md` | DatetimeCookbookGoldenTest | PASS | G, N=J |
| 45 | 09 | `examples/datetime_cookbook/07_recurring_schedules.bas` | `examples.datetime_cookbook.Example07RecurringSchedules` | `07_recurring_schedules.md` | DatetimeCookbookGoldenTest | PASS | G, N=J |
| 46 | 09 | `examples/datetime_cookbook/08_mutual_calendars.bas` | `examples.datetime_cookbook.Example08MutualCalendars` | `08_mutual_calendars.md` | DatetimeCookbookGoldenTest | PASS | G, N=J |
| 47 | 09 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas` | `examples.datetime_cookbook.Example11TimezonesAtTheEdges` | `11_timezones_at_the_edges.md` | DatetimeCookbookGoldenTest | PASS | G, N=J |
| 48 | 09 | `examples/datetime_cookbook/12_sla_clocks.bas` | `examples.datetime_cookbook.Example12SlaClocks` | `12_sla_clocks.md` | DatetimeCookbookGoldenTest | PASS | G, N=J |
| 49 | 09 | `stdlib/schedule.bas` | `stdlib.Schedule` | `schedule.md` | ScheduleTest | PASS, suite only | — |
| 50 | 10 | `examples/ari_delinquency_test.bas` | `examples.AriDelinquencyTest` | `ari_delinquency_test.md` | AriFundamentalsExamplesTest | PASS | G, N=J |
| 51 | 10 | `examples/ari_teller_test.bas` | `examples.AriTellerTest` | `ari_teller_test.md` | AriFundamentalsExamplesTest | PASS | G, N=J |
| 52 | 10 | `stdlib/ari_discover.bas` | `stdlib.AriDiscover` | `ari_discover.md` | AriDiscoverTest | PASS, suite only | F3 resolved: the `profile_corpus([])` refusal matches native (`ari_discover.bas:951:9`, exit 1). The accepted regex gap applies. |
| 53 | 10 | `stdlib/finance.bas` | `stdlib.Finance` | `finance.md` | FinanceTest | **FAIL** | F5, F6 (MEDIUM) and F8 (LOW). F1, F3 and F4 are resolved. 33 non-money results, the Money results and 7 refusals match. |
| 54 | 10 | `stdlib/fake.bas` | `stdlib.Fake` | `fake.md` | FakeTest | **FAIL** | F7 (LOW): 8 of 3,065 `lognormal` draws differ in the last digit. F1, F2 and F3 are resolved. The overflow-edge sweep, `[2112]` locations, Money amounts and refusals match. |
| 55 | 10 | `stdlib/forensics.bas` | `stdlib.Forensics` | `forensics.md` | ForensicsTest | PASS | Probe: `mscore` with `1.00000000000000001`, `0.99999999999999999`, `9007199254740993` and `1e-17` gives `8034421735228963` on both sides |
| 56 | 10 | `examples/fundamentals_derived_test.bas` | `examples.FundamentalsDerivedTest` | `fundamentals_derived_test.md` | AriFundamentalsExamplesTest | PASS | G, N=J |
| 57 | 10 | `examples/fundamentals_series_test.bas` | `examples.FundamentalsSeriesTest` | `fundamentals_series_test.md` | AriFundamentalsExamplesTest | PASS | G, N=J |
| 58 | 11 | `examples/chart_bar_test.bas` | `examples.ChartBarTest` | `chart_bar_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 59 | 11 | `examples/chart_extra_test.bas` | `examples.ChartExtraTest` | `chart_extra_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 60 | 11 | `examples/chart_test.bas` | `examples.ChartTest` | `chart_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 61 | 11 | `examples/clause_recognition_test.bas` | `examples.ClauseRecognitionTest` | `clause_recognition_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 62 | 11 | `examples/crypto_compose_test.bas` | `examples.CryptoComposeTest` | `crypto_compose_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 63 | 11 | `examples/crypto_json_hostile_test.bas` | `examples.CryptoJsonHostileTest` | `crypto_json_hostile_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 64 | 11 | `examples/filetree_test.bas` | `examples.FiletreeTest` | `filetree_test.md` | Wave11ChartParityTest | PASS | G, N=J |
| 65 | 11 | `examples/persist_store_test.bas` | `examples.PersistStoreTest` | `persist_store_test.md` | Wave11ChartParityTest | PASS | No sibling golden. The `status`, `dialect`, `roundtrip` and `speed` modes (from `tests/run_persist.sh`, each run in its own temporary directory) match `tests/persist/<mode>.out` on both sides, with empty stderr and exit 0. |
| 66 | 12 | `stdlib/grid.bas` | `stdlib.Grid` | `grid.md` | GridTest | PASS, suite only | — |
| 67 | 12 | `stdlib/consolidate.bas` | `stdlib.Consolidate` | `consolidate.md` | ConsolidateTest | PASS | Probe: `to_money`, `to_number`, `to_percent` and `infer_percent_scale` at 2^53 + 1 and on 17-digit decimals, plus `normalize_name`, are all identical |
| 68 | 12 | `stdlib/stats.bas` | `stdlib.Stats` (+ 13 other `Stats*` classes) | `stats.md` | StatsDistributionTest, StatsNativeParityTest, and others | PASS | I1: 5 native fixtures and an independent probe, including `[2112]` and a located error |
| 69 | 12 | `examples/stats_frame_test.bas` | `examples.StatsFrameTest` | `stats_frame_test.md` | Wave112ExamplesTest | PASS | G, N=J |
| 70 | 12 | `examples/matrix_test.bas` | `examples.MatrixTest` | `matrix_test.md` | Wave112ExamplesTest | PASS | G, N=J |
| 71 | 12 | `stdlib/automation.bas` | `stdlib.Automation` | `automation.md` | AutomationTest | PASS | Probe: `assign` at `0.99999999999999999` and with key `9007199254740993` is identical. F3 resolved: the refusal at `1.00000000000000001` matches native (`automation.bas:176:13`, exit 1). |
| 72 | 12 | `stdlib/mdna.bas` | `stdlib.Mdna` | `mdna.md` | MdnaTest | PASS | Probe: `hedge_rate` and `hedge_stats` are identical |
| 73 | 12 | `examples/ownership_13f_test.bas` | `examples.Ownership13FTest` | `ownership_13f_test.md` | Wave112ExamplesTest | PASS | G, N=J |
| 74 | 13 | `examples/ownership_stakes_test.bas` | `examples.OwnershipStakesTest` | `OwnershipStakesTest.md` | OwnershipStakesTestTest | PASS | G, N=J. The malformed-XML divergence is accepted and re-verified. |
| 75 | 13 | `examples/persist_test.bas` | `examples.PersistTest` | `PersistTest.md` | PersistTestTest | PASS | G, N=J |
| 76 | 13 | `examples/load_from_test.bas` | `examples.LoadFromTest` | `LoadFromTest.md` | LoadFromTestTest | PASS | G, N=J |
| 77 | 13 | `examples/use_from_test.bas` | `examples.UseFromTest` | `UseFromTest.md` | UseFromTestTest | PASS | G, N=J |
| 78 | 13 | `examples/qualified_function_value_test.bas` | `examples.QualifiedFunctionValueTest` | `QualifiedFunctionValueTest.md` | QualifiedFunctionValueTestTest | PASS | G, N=J |
| 79 | 13 | `examples/use_search_test.bas` | `examples.UseSearchTest` | `UseSearchTest.md` | UseSearchTestTest | PASS | G, N=J |
| 80 | 13 | `examples/keyword_stability_test.bas` | `examples.KeywordStabilityTest` | `KeywordStabilityTest.md` | KeywordStabilityTestTest | PASS | G, N=J |

## Not run or not verified

- I did not run `examples/llm/smoke_ask.bas` against a live LLM provider, because no credentials or local Ollama server were available.
- 12 libraries got no independent auditor diff of their results: acctexport, finio_bai2, finio_camt, finio_iso20022, finio_nacha, finio_rates, finio_registry, finio_watch, intake, schedule, grid and ari_discover. For ari_discover, only the `profile_corpus([])` refusal was compared. Their verdicts rest on the green Java suite (for several, `Wave104NativeParityTest` and other tests pinned to native outputs) plus static review. They need their own native probes to move from "PASS, suite only" to PASS.
- I could not compare native `finance.ddb(..., 5, 2147483648)`: native did not finish in about 3 minutes, and I killed it.
- I did not check F7's cause against libm source. The `exp`/`log`/`pow` comparison is an empirical sweep.
- I did not exhaustively compare ARI regex diagnostics (accepted gap), and I did not rerun the pre-existing native gate failures.
- The disposable probe sources and outputs were not committed. Every repro needed to reproduce a finding is inlined above.
