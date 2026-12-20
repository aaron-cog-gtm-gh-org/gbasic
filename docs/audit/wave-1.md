# Wave 1 independent parity audit

**Verdict: FAIL (fixes required) at `56c99d41`.** I found two undocumented native-vs-Java divergences in the converted libraries: Finance's number results (F1) and Fake's overflowing seeds (F2). The Java suite is green, and every Wave 1 `.out` golden matches byte for byte.

| Count | Value |
| --- | --- |
| Programs in scope (13 `wave-1-*` batches) | 80 (60 executable examples, 20 stdlib libraries) |
| Converted with class + spec + test | 80 / 80 (0 deferred) |
| PASS | 65 |
| FAIL | 2 (`stdlib/finance.bas`, `stdlib/fake.bas`) |
| UNTESTED (live external service) | 1 (`examples/llm/smoke_ask.bas` live provider path) |
| PASS, suite only (no independent native diff by the auditor) | 12 |
| Wave 1 `.out` goldens byte-identical (native and Java) | 58 / 58 |
| Findings | 2 MEDIUM, 2 LOW, 2 INFO |
| Accepted divergences re-verified | 5 / 5 accurate (not re-flagged) |
| `cd java && mvn -B verify` | 1114 tests, 0 failures, 0 errors, 0 skipped |

## Audited revision

The audit request names `2d508baa`. That commit is the first parent of `56c99d41` (`Merge PR #46: migrate Wave 1 data analysis programs`). It does **not** contain PR #46: `git diff --stat 2d508baa 56c99d41` reports 61 files and 17,799 insertions, including `tools/migrate_stats.py` and every Stats class. `56c99d41` is the tip of `origin/devin/1797735878-java-migration`, and it is the revision audited here. `2d508baa` is its ancestor.

## Method

- Native: I installed `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`, then ran `make -j8`. `./gbasic --version` reported `gBASIC (Good BASIC) 1.0.0-rc1+56c99d41`. The build includes XML, libcurl, SQLite, crypto, XLSX, ZIP, TLS and G-SQL. It leaves out PostgreSQL, ODBC, LDAP, Qt and LLVM, but no Wave 1 program needs any of those.
- Java: `cd java && mvn -B verify` passed with 1114 tests, 0 failures, 0 errors and 0 skipped, from 148 surefire reports. Java runs used `java -cp java/target/classes <class>` from the repository root, with `JDK_JAVA_OPTIONS` unset. That variable adds an `NOTE: Picked up JDK_JAVA_OPTIONS` line to stderr, which is environment noise and not program output.
- Executables: I ran all 60 examples with their default arguments through native (`GBASIC_PATH=stdlib ./gbasic <src>`) and through Java, and compared each stream with `cmp -s`. stdout, stderr and exit status were identical for all 60. All 58 stdout outputs with a sibling golden also matched the `.out` file byte for byte.
- Libraries have no executable entry point. For those, I wrote disposable native `.bas` probes and matching hand-written Java callers. These are not committed. I chose the inputs independently, and the expected results come only from native. The probes covered exact-decimal boundaries (`0.99999999999999999`, `1.00000000000000001`, `1e-17`, `1e-18`), integers above 2^53 (`9007199254740993`), the int64 limits, error paths and `[2100]`/`[2112]` warnings.
- Originals: `git diff --name-status 0d3206c3 56c99d41` lists 5 `.bas/.gb/.gbas/.out` paths. All 5 are additions of `java/src/test/resources/stats_native_*.bas`. No original source or golden was modified, deleted or renamed.

## Findings

### W1-F1 — MEDIUM — Finance number results are DECIMAL128, not binary64 (undocumented)

`java/src/main/java/org/gbasic/migration/stdlib/Finance.java:22` (`MC = MathContext.DECIMAL128`) and `:158–221, :312–325`: `nper`, `rate`, `periodic`, `effective`, `nominal`, `continuous`, `fromContinuous`, `yearFraction`, `irr` and `xirr` return a 34-digit `BigDecimal`.

Native computes these through binary64, for example `_growth` = `pow(1 + r, n)` at `stdlib/finance.bas:51–56`, and the rate conversions at `:253–287`. It returns an inexact number. `CONVENTIONS.md:21–22` says: "gBASIC number division and inexact math stay binary, not arbitrarily rounded decimal."

These values are rates and period counts, not Money. So they are outside the accepted exact-Money divergence. `.migration/progress.md` and `docs/specs/finance.md` document only the `fv` guard-digit case. The printed values differ, and `nper` and `rate` differ numerically at the 12th–15th significant digit.

Repro (native `GBASIC_PATH=stdlib ./gbasic p.bas`; Java `GbPrint.print(Finance.<fn>(GbNumber.parse(...)...))`):

```basic
load finance
p {USD}= "250000.00"
pay {USD}= "-1498.88"
print finance.effective(0.99999999999999999, 12)
print finance.nominal(0.99999999999999999, 12)
print finance.periodic(0.99999999999999999, 3)
print finance.rate(360, pay, p)
print finance.nper(0.005, pay, p)
a {USD}= "-100.00"
b {USD}= "230.00"
c {USD}= "-132.00"
print finance.irr([a, b, c])
d1 {date}= "2026-01-31"
d2 {date}= "2026-03-31"
print finance.year_fraction(d1, d2, "30/360")
```

| Call | Native | Java |
| --- | --- | --- |
| `effective(0.99999999999999999, 12)` | `1.6130352902246758` | `1.613035290224678136179207288434771` |
| `nominal(0.99999999999999999, 12)` | `0.7135571323115437` | `0.713557132311543169444588067559636` |
| `periodic(0.99999999999999999, 3)` | `0.3333333333333333` | `0.33333333333333333` |
| `rate(360, USD -1498.88, USD 250000.00)` | `0.005000019116536995` | `0.005000019116537039564847449211367084` |
| `nper(0.005, USD -1498.88, USD 250000.00)` | `359.99752282078464` | `359.9975228207770109808595613904054` |
| `irr([USD -100, USD 230, USD -132])` | `0.09999999999999931` | `0.09999999999999999999999999999999204` |
| `year_fraction(2026-01-31, 2026-03-31, "30/360")` | `0.16666666666666666` | `0.1666666666666666666666666666666667` |

Both sides emit the same `[2100]` warning text for `irr`: `... at stdlib/finance.bas:577:13 [2100]`. Money-returning calls that I probed (`sln`, `npv`, `pmt`, `pv`, `fv` at `USD 9007199254.740993`, i.e. 2^53 + 1 micro-units) matched native exactly.

One more case is the same kind of issue: `Fake.lognormal` (`Fake.java:107`; `stdlib/fake.bas:98`, `median * exp(...)`). `lognormal(42, 7, 100, 0.5)` returns native `107.23660033584237` and Java `107.2366003358423225457088157511952`. Money amounts still match after minor-unit rounding (`fake.amount(42, 7, "USD", 100, 0.5)` gives `107.24` on both sides). The raw number does not.

Fix owner: `program-convert`. Either return the binary64 result as `GbNumber.inexact`, or record an approved divergence in `.migration/progress.md` and the spec.

### W1-F2 — MEDIUM — Fake seed derivation wraps on int64 overflow instead of degrading with `[2112]`

`Fake.java:65–66`: `Double.doubleToRawLongBits(seed * 1_000_003L + index * 10_007L + salt * 79L)` uses `long` arithmetic, which wraps silently.

Native `stdlib/fake.bas:29–31` (`seed(base * 1000003 + i * 10007 + salt * 79)`) works differently. Once the product leaves int64, native warns `[2112]` and continues with the binary64 approximation. That happens for any `base` above about 9.22e12, including every seed above 2^53. The draws differ, and Java emits no warning.

```basic
load fake
print fake.between(9007199254740993, 1, 1, 1000000)
print fake.between(9007199254740992, 0, 1, 1000000)
print fake.lognormal(9007199254740993, 9007199254740993, 1.00000000000000001, 0.99999999999999999)
```

| Output | Native | Java |
| --- | --- | --- |
| line 1 | `74636` | `600538` |
| line 2 | `74636` | `166980` |
| line 3 | `0.00321556770595131` | `4.384426292591908196827576879504634` |
| stderr | `warning: this product of two exact integers does not fit a whole number the runtime can hold, so the answer is approximate from here on at stdlib/fake.bas:29:19 [2112]` (plus `29:33` on the `lognormal` run) | empty |

Below the overflow point the draws match. I checked `between` at seeds `9223344366` and `9223344367` (index 0) and `10000000000` (index 5), `lognormal(10000000000, 5, 100, 0.5)` (identical to 14 digits; F1 applies), and `between(1, 4294967296, ...)`, `between(3037000500, 3037000500, ...)` and `phone(4294967296, 4294967296)`.

### W1-F3 — LOW — Some library refusals lose the native `file:line:col`

Native reports library refusals at their source location, for example:

- `runtime error at stdlib/finance.bas:38:13: finance.pmt needs a period rate above -100%`
- `finance.bas:45:13` for `sln(..., 1.5)`
- `runtime error at stdlib/automation.bas:176:13: automation.assign: holdout_rate must be ...`

The Java message text is identical, but the exception carries no location. Finance (25 sites, e.g. `Finance.java:45–53`), Fake (26) and AriDiscover (25) throw `new GbError(message)` with source `""` and line/column `0`. Automation throws `IllegalArgumentException` (`Automation.java:216–217`).

Stats (`StatsSemantics.error`), Intake, FinioWatch, FinioRates, FinioRegistry and Schedule do carry locations. No Wave 1 executable surfaces one of the unlocated refusals, so every example's stderr still matches. A Java caller that prints these errors would differ from native. Repro inputs: `finance.pmt(-1, 1, USD 0.01)`, `finance.sln(USD -100.00, USD 230.00, 1.5)`, `automation.assign("x", 1.00000000000000001)`.

### W1-F4 — LOW — FinanceTest assertions round away F1

`FinanceTest.java:45–46, 65–68, 71–74, 84, 91, 102` assert `rate`, `nper`, `periodic`, `effective`, `nominal`, `continuous`, `irr` and `xirr` only after `rounded(value, places)` (`setScale(places, HALF_UP)`, 0–8 places; `FinanceTest.java:23–25`). The tests are not tautological: the expected values are external spreadsheet and Python figures (`tests/finance_test.bas:1–13`). But they cannot detect the result-representation divergence in F1.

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
  - `Fake.java:66`, which uses raw double bits as PRNG input (see F2).
  
  No path uses binary arithmetic for Money.
- **Specs:** All 80 programs have a spec under `docs/specs/`. Each has a source-line-cited rule/branch table and test vectors, including error and refusal rows. I sampled `chart_test`, `Intake`, `forensics`, `FinioOfx`, `persist_store_test` and `dates_lib_test`. `finance.md` lacks F1.
- **Shared runtime is additive:** `git diff --numstat 0d3206c3 56c99d41 -- java/src/main/java/org/gbasic/migration/runtime` shows 153 lines added and 1 changed. The changed line is in `GbPrint.quoteScalar`, which now also accepts the new `ExactDecimal`. The changes are new `GbDecimalMath.exp`, `GbHtml` whitespace trimming for indentation-only children, `GbPrint.ExactDecimal`, located `GbRuntimeException` constructors and `GbXlsx` additions. The three Wave 0 test files that Wave 1 touched (`DatetimeCookbookGoldenTest`, `DatesTest`, `PersistTest`) only gained lines (+48, +25, +31, with 0 deletions). The full suite, including every Wave 0 test, passes, so I saw no Wave 0 regression.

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
| 52 | 10 | `stdlib/ari_discover.bas` | `stdlib.AriDiscover` | `ari_discover.md` | AriDiscoverTest | PASS, suite only | F3 (unlocated refusals); the accepted regex gap applies |
| 53 | 10 | `stdlib/finance.bas` | `stdlib.Finance` | `finance.md` | FinanceTest | **FAIL** | F1, F3, F4. The probed Money results match. |
| 54 | 10 | `stdlib/fake.bas` | `stdlib.Fake` | `fake.md` | FakeTest | **FAIL** | F2, F1 (`lognormal`), F3. The draws below the overflow point match. |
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
| 71 | 12 | `stdlib/automation.bas` | `stdlib.Automation` | `automation.md` | AutomationTest | PASS | Probe: `assign` at `0.99999999999999999` and with key `9007199254740993` is identical. The refusal at `1.00000000000000001` has the same message but no location (F3). |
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
- 12 libraries got no independent auditor diff: acctexport, finio_bai2, finio_camt, finio_iso20022, finio_nacha, finio_rates, finio_registry, finio_watch, intake, schedule, grid and ari_discover. Their verdicts rest on the green Java suite (for several, `Wave104NativeParityTest` and other tests pinned to native outputs) plus static review. They need their own native probes to move from "PASS, suite only" to PASS.
- I did not exhaustively compare ARI regex diagnostics (accepted gap), and I did not rerun the pre-existing native gate failures.
- The disposable probe sources and outputs were not committed. Every repro needed to reproduce a finding is inlined above.
