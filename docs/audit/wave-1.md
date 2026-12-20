# Wave 1 independent parity audit

**Verdict: PASS WITH GAPS at `48b7d0f3`.** The fourth remediation resolves F12 and F13, so no MEDIUM or LOW finding remains open. F1–F6 and F9–F13 are resolved, and F7, F8 and F11 are accepted and documented.

The shared `GbNumber.pow` change leaves Wave 0 and Wave 1 behavior as it was:

- 51 direct `pow` cases match native on value, exact/inexact kind and `[2112]` warning.
- All 60 examples, all 58 goldens and the 4 persistence modes still match.
- Every earlier Finance and Fake probe gives the same result as before.

The gaps that remain:

- One live-provider path is untested: `examples/llm/smoke_ask.bas`.
- 12 libraries rest on the Java suite plus the refusal probes, with no full independent native diff.
- The two INFO notes, I1 and I2.

| Count | Value |
| --- | --- |
| Programs in scope (13 `wave-1-*` batches) | 80 (60 executable examples, 20 stdlib libraries) |
| Converted with class + spec + test | 80 / 80 (0 deferred) |
| PASS | 67 |
| FAIL | 0 |
| UNTESTED (live external service) | 1 (`examples/llm/smoke_ask.bas` live provider path) |
| PASS, suite only (no independent native diff by the auditor beyond the refusal probes below) | 12 |
| Wave 1 `.out` goldens byte-identical (native and Java) | 58 / 58 |
| Earlier findings | F1–F6 and F9–F13 resolved; F7, F8 and F11 accepted and documented |
| Open findings | 0 MEDIUM, 0 LOW, 2 INFO (I1, I2) |
| Accepted divergences re-verified | 7 / 7 accurate (not re-flagged) |
| `cd java && mvn -B verify` | 1128 tests, 0 failures, 0 errors, 0 skipped |

## Audited revision

The audited revision is `48b7d0f3` (`gbasic-java-migration: preserve native Finance growth kinds`), the tip of `origin/devin/1797735878-java-migration`. It descends from `b8d4b0c9`, `721e0a3e` and `dc9f5fde` (the earlier remediations) and from `56c99d41` (`Merge PR #46: migrate Wave 1 data analysis programs`). So the branch contains PR #46 and the Stats sources (`tools/migrate_stats.py` and every `Stats*` class).

The first version of this report said `2d508baa` does not contain PR #46. That wording was misleading. `2d508baa` is the first parent of the PR #46 merge, and the migration branch, and every revision this audit covers, includes the merge and all Wave 1 PRs #34–#46.

Audit passes ran at `56c99d41`, `dc9f5fde` (merged here as `2cbbce3d`), `721e0a3e` (`fca5543c`), `b8d4b0c9` (`297b259a`) and `48b7d0f3` (`9b35599b`). All four merges are normal merges, with no force-push. All results below are from the `9b35599b` tree.

The fourth remediation (`git diff --stat b8d4b0c9 48b7d0f3`) touches `Finance.java`, `FinanceTest.java`, `docs/specs/finance.md`, and also the **shared runtime**: `runtime/GbNumber.java` (+54/−8) and `RuntimeValuesTest.java`. The earlier remediations did not change the runtime.

## Method

- Native: `make -j8` with `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev` installed. `./gbasic --version` reports `gBASIC (Good BASIC) 1.0.0-rc1+9b35599b`. The build includes XML, libcurl, SQLite, crypto, XLSX, ZIP, TLS and G-SQL. It leaves out PostgreSQL, ODBC, LDAP, Qt and LLVM, but no Wave 1 program needs any of those. The C library is glibc 2.35 (Ubuntu).
- Java: OpenJDK 17.0.21.1. `cd java && mvn -B verify` passed with 1128 tests, 0 failures, 0 errors and 0 skipped. Java runs used `java -cp java/target/classes <class>` from the repository root, with `JDK_JAVA_OPTIONS` unset. That variable adds a `NOTE: Picked up JDK_JAVA_OPTIONS` line to stderr, which is environment noise and not program output.
- Executables: I re-ran all 60 examples with their default arguments through native (`GBASIC_PATH=stdlib ./gbasic <src>`) and through Java, and compared each stream with `cmp -s`. stdout, stderr and exit status were identical for all 60. All 58 stdout outputs with a sibling golden also matched the `.out` file byte for byte. I also re-ran `examples/persist_store_test.bas` in its `status`, `dialect`, `roundtrip` and `speed` modes, each in its own temporary directory. Both sides matched `tests/persist/<mode>.out`, with identical stderr and exit 0.
- Libraries have no executable entry point. For those, I wrote disposable native `.bas` probes and matching hand-written Java callers. These are not committed. I chose the inputs independently, and the expected results come only from native.
  - Refusals ran as one process per case. The Java caller prints a caught `GbError`/`GbRuntimeException` as `runtime error at <source>:<line>:<column>: <message>` and exits 1, which mirrors native's top-level report. Each case compares stdout, stderr and exit status.
  - Inputs covered exact-decimal boundaries (`0.99999999999999999`, `1.00000000000000001`, `0.00000000000000001`), integers above 2^53 (`9007199254740993`), the int32 and int64 limits, and the `[2100]`/`[2112]` warnings.
  - At `48b7d0f3` I re-ran every earlier probe: 28 + 17 + 4 + 35 + 14 Finance cases, the 12 refusals, the Finance and F1/F2 scripts, and both Fake sweeps. New this pass: 35 Finance cases, 4 `schedule` renderings and 51 direct `GbNumber.pow` cases.
- Originals: `git diff --name-status 0d3206c3 HEAD -- '*.bas' '*.gb' '*.gbas' '*.out'` lists 5 paths. All 5 are additions of `java/src/test/resources/stats_native_*.bas`. No original source or golden was modified, deleted or renamed.

## First-round findings F1–F4 — re-verified at `dc9f5fde`, still holding at `48b7d0f3`

| Finding | Status | Evidence |
| --- | --- | --- |
| W1-F1 (MEDIUM) Finance/Fake non-money results were DECIMAL128 | **Resolved** | All 7 original repro calls now print native's binary64 string (table below). In 26 further Finance calls, every non-money value is identical to native. At `dc9f5fde`, the two exceptions were the `nper` refusal (F6, now resolved) and one Money value (F8, now documented). |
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

## Second-round findings F5–F8 — re-verified at `721e0a3e`, still holding at `48b7d0f3`

| Finding | Status | Evidence |
| --- | --- | --- |
| W1-F5 (MEDIUM) period counts of 2^31 or more crashed with `ArithmeticException` | **Resolved** | `Finance.periods` now returns a `Periods` value (exact `BigDecimal` plus binary64), with no int narrowing. All 13 cases below match native on stdout, stderr and exit status, including the located `pmt`/`pv`/`fv`/`schedule` refusals. |
| W1-F6 (MEDIUM) `nper` printed `inf` instead of refusing | **Resolved** | `nper` at `±0.00000000000000001`, `0.0000000000000001` and with `"begin"` timing refuses at `stdlib/finance.bas:166:35`. `xnpv(-0.9999999999, ...)` refuses at `629:40`, and `xirr` with flows dated 2026/2500/2900 refuses at `487:37`. All match native, with exit 1. `nper(0.0000000000000002, ...)` (`149.99999999999753`), `from_continuous(1000)` and `effective(1000, 1000000)` (both `inf`) match native, with exit 0. |
| W1-F7 (LOW) last-digit `fake.lognormal` differences | **Accepted, documented accurately** | `.migration/progress.md` (W1-F7 entry) and `docs/specs/fake.md` describe it. The re-run 3,065-draw sweep still shows exactly the 8 documented differences, with identical stderr and exit status. The new 368-line Fake sweep (below) has 0 differences. I did not verify the "287 with `StrictMath.exp`" figure. My own `exp` sweep over different inputs gave 1,145 `StrictMath` differences, which also supports keeping `Math.exp`. |
| W1-F8 (LOW) `pv` exact-Money divergence undocumented | **Accepted, documented accurately** | `.migration/progress.md` (now the W1-F8 / W1-F11 entry) and `docs/specs/finance.md`. `FinanceTest` pins `USD 1200` for `pv(0.00000000000000001, 12, USD -100)`, and native still prints `0.00`. At `721e0a3e`, other tiny-rate Money results were not documented (F11, now resolved). |

F5 cases. The header is `load finance`, `p {USD}= "250000.00"`, `pay {USD}= "-1498.88"`, `k {USD}= "1000.00"`, `b {USD}= "200.00"`, `m {USD}= "-100.00"`, and each case runs as its own process. Native and Java are identical:

| Input | Output / stderr | Exit |
| --- | --- | --- |
| `finance.periodic(0.12, 9007199254740993)` | `1.3322676295501878e-17` | 0 |
| `finance.periodic(0.12, 2147483648)` | `5.587935447692871e-11` | 0 |
| `finance.periodic(0.12, 2147483647)` | `5.587935450294956e-11` | 0 |
| `finance.periodic(0.12, 9223372036854775807)` | `1.3010426069826053e-20` | 0 |
| `finance.effective(0.12, 2147483648)` | `0.12749672254382816` | 0 |
| `finance.nominal(0.12, 9007199254740993)` | `0` | 0 |
| `finance.sln(k, b, 2147483648)` | `0.00` | 0 |
| `finance.ddb(k, b, 2147483648, 1)` | `0.00` | 0 |
| `finance.rate(2147483648, pay, p)` | `10` | 0 |
| `finance.pmt(0.005, 2147483648, p)` | `runtime error at stdlib/finance.bas:117:26: money scale factor is not a number` | 1 |
| `finance.schedule(0.005, 2147483648, p)` | same as `pmt` | 1 |
| `finance.pv(0.005, 2147483648, m)` | `runtime error at stdlib/finance.bas:127:26: money scale factor is not a number` | 1 |
| `finance.fv(0.005, 2147483648, m)` | `runtime error at stdlib/finance.bas:141:26: money scale factor is not a number` | 1 |

Other Finance cases that match at `721e0a3e` (outputs and exits identical):

- `ddb(k, b, 5, 6)` gives `0.00`.
- `sln(k, b, 9007199254740993)`, `sln(k, b, 4611686018427387904)` and `sln(k, b, 1000000000000000)` give `0.00`.
- `xnpv(0.1, [USD -1000.00, USD 300.00], [2026-01-01, 2300-01-01 or 2400-01-01])` gives `-1000.00`.
- `npv(0.00000000000000001, [USD -1000.00, USD 300.00, USD 800.00])` and `xnpv` at that rate give `100.00`.
- `pv(0.005, 10000 or 8000, m)` refuses at `127:26` and `pmt(0.005, 10000, p)` at `117:26`, both `money value is out of range`.
- All 12 earlier refusals, the F1/F2 repro script and the 26-call Finance script are unchanged. The only stdout difference is the documented F8 `pv`.

New Fake sweep (`p_fake6`), with native and Java identical: 368 lines, exit 0, identical stderr (one `[2112]` warning at `stdlib/fake.bas:29:33`). It covers:

- seeds `9223344360..9223344375` × indexes `0..3`, across `between`, `phone`, `amount` (USD), `date_between` (2020-01-01..2026-12-31) and `lognormal(…, 1.00000000000000001, 0.99999999999999999)`;
- seeds `-9223344375..-9223344360` at indexes `922337203685477` and `922337203685478` (`index * 10007` crosses int64), with `between` and EUR `amount` at median `0.99999999999999999`.

## Findings opened at `721e0a3e` (now closed)

The original W1-F9, W1-F10 and W1-F11 write-ups follow, with repro inputs and the `721e0a3e` outputs. The section above gives their status at `b8d4b0c9`.

### W1-F9 — MEDIUM — `finance.pmt` returns a payment where native refuses `division by zero`

`Finance.java:195–203`: `solveMoney` computes native's binary annuity factor `nativeAnnuity` but checks it only with `requireMoneyFactor`, which tests `Double.isFinite` (`:146–148`). It then divides by the exact decimal factor `af`. When `1 + r` rounds to `1.0` in binary64, native's factor `((pow(1 + r, n) - 1) / r)` (`stdlib/finance.bas:93–97`) is `0`. Native then refuses the Money division at `stdlib/finance.bas:117:59`. This is the same edge F6 fixed for `nper`.

| Input (`p {USD}= "250000.00"`) | Native stdout / stderr / exit | Java stdout / stderr / exit |
| --- | --- | --- |
| `print finance.pmt(0.00000000000000001, 12, p)` | empty / `runtime error at stdlib/finance.bas:117:59: division by zero` / 1 | `-20833.33` / empty / 0 |
| `print finance.pmt(-0.00000000000000001, 12, p)` | same refusal / 1 | `-20833.33` / empty / 0 |
| `print finance.pmt(0.0000000000000001, 12, p)` | same refusal / 1 | `-20833.33` / empty / 0 |
| `print finance.pmt(0.00000000000000001, 12, p, 0, "begin")` | same refusal / 1 | `-20833.33` / empty / 0 |

Fix owner: `program-convert`. Raise the located `division by zero` (`117:59`) when `nativeAnnuity == 0`, and add the cases to `FinanceTest` and FIN-V06. `pv` and `fv` multiply rather than divide by the factor, so they return values on both sides (F11).

### W1-F10 — MEDIUM — Money divided by a binary64 factor of 2^63 or more: native refuses, Java returns a value

Native refuses any Money division whose binary64 divisor is 2^63 or more. A bare `m {USD}= "300.00"` shows this:

- `print m / 9223372036854775807` (the divisor rounds to 2^63 in binary64) fails with `runtime error at <file>:2:9: money value is out of range` and exit 1.
- `print m / 1e19` fails the same way.
- `m / 4611686018427387904` and `m / 1e18` print `0.00`.

`Finance.sln` (`Finance.java:540–545`, native `stdlib/finance.bas:692`) and `Finance.xnpv` (`:429–441`, native `:629`) call `requireMoneyFactor`, which only rejects non-finite factors, and then divide by the exact decimal. So they return a value:

| Input | Native stdout / stderr / exit | Java stdout / stderr / exit |
| --- | --- | --- |
| `print finance.sln(k, b, 9223372036854775806)` | empty / `runtime error at stdlib/finance.bas:692:33: money value is out of range` / 1 | `0.00` / empty / 0 |
| `print finance.sln(k, b, 9223372036854775807)` | empty / same refusal / 1 | `0.00` / empty / 0 |
| `print finance.xnpv(0.1, [f0, f1], [e0, y2])` with `f0 {USD}= "-1000.00"`, `f1 {USD}= "300.00"`, `e0 {date}= "2026-01-01"`, `y2 {date}= "2500-01-01"` (`1.1^474 ≈ 4e19`) | empty / `runtime error at stdlib/finance.bas:629:40: money value is out of range` / 1 | `-1000.00` / empty / 0 |
| `print finance.xnpv(0.1, [f0, f1, f2], [e0, 2500-01-01, 2900-01-01])` | empty / same `629:40` refusal / 1 | `-1000.00` / empty / 0 |

Related location mismatch: `print finance.fv(0.005, 10000, m)` refuses with `money value is out of range` on both sides, with exit 1. Native reports it at `stdlib/finance.bas:141:26` (the `present * _growth` product, which refuses for the huge factor even though `present` is 0). Java reports `141:58`, because the exact `0 * g` product succeeds.

The shared runtime has a related boundary difference, outside Wave 1 scope, which I did not report as a finding. `Money.of("USD", "300.00").divide(GbNumber.parse("9223372036854775807"))` returns `0.00`, while native refuses it. At `9223372036854775808` and `1e19`, both refuse. The Java runtime refusal is an unlocated `ArithmeticException`, but the direct runtime API has no source location.

Fix owner: `program-convert`. Mirror native's Money-division range check on the binary64 divisor (2^63 or more) at `692:33` and `629:40`, and evaluate `fv`'s factors in native order. Add the cases to `FinanceTest` and the spec.

### W1-F11 — LOW — More tiny-rate exact-Money divergences are not recorded beside F8

These are in the accepted class "exact Money results where native goes through binary64", so they are not failures. But `.migration/progress.md:658–662` and `docs/specs/finance.md` list only `pv(0.00000000000000001, 12, USD -100.00)`. Both sides exit 0 with empty stderr.

| Input (`m {USD}= "-100.00"`, `p {USD}= "250000.00"`) | Native | Java |
| --- | --- | --- |
| `finance.fv(0.00000000000000001, 12, m)` | `0.00` | `1200.00` |
| `finance.fv(0.0000000000000001, 12, m)` | `0.00` | `1200.00` |
| `finance.pv(0.0000000000000002, 12, m)` | `1332.27` | `1200.00` |
| `finance.pmt(0.0000000000000002, 12, p)` | `-18765.00` | `-20833.33` |

Fix owner: the orchestrator. Generalise the F8 entry to "`pmt`/`pv`/`fv` at rates where binary64 `1 + r` loses the rate", or list these inputs.

## Third-round findings F9–F11 — re-verified at `b8d4b0c9`, still holding at `48b7d0f3`

Third remediation: `Finance.mul`/`div` now run `checkMoneyOperation` (`Finance.java:140–159`) before the exact decimal arithmetic. It refuses a non-finite factor, or one with \(|factor| \ge 2^{63}\), and mirrors native's 18-fractional-digit scalar and its int64 unit-range check. A divisor that is zero at that precision refuses `division by zero`. `combineMoney` (`:161–167`) locates Money addition overflow.

| Finding | Status | Evidence (native = Java on stdout, stderr and exit) |
| --- | --- | --- |
| W1-F9 (MEDIUM) `pmt` returned a payment where native refuses | **Resolved** | `pmt(r, 12, USD 250000.00)` for `r` = `0.00000000000000001`, `-0.00000000000000001` or `0.0000000000000001`, with `"begin"` timing, and `schedule(0.00000000000000001, 3, …)` all give `runtime error at stdlib/finance.bas:117:59: division by zero`, exit 1. `pmt(0.00000000000000001, 12, USD 9000000000000.00)` gives the same. With **one** period, Java now over-refuses (F12). |
| W1-F10 (MEDIUM) Money ÷ binary64 factor ≥ 2^63 | **Resolved** | `sln(USD 1000.00, USD 200.00, 9223372036854775806 or …807)` refuses at `692:33`. `xnpv(0.1, …)` with flows dated 2500-01-01 (and 2900-01-01) refuses at `629:40`. `fv(0.005, 10000, USD -100.00)` refuses at `141:26`, as native does (it was `141:58`). All refuse with `money value is out of range` and exit 1. Controls `sln(…, 4611686018427387904)` and `sln(…, 9223372036854774784)` (the largest double below 2^63) print `0.00` with exit 0. |
| W1-F11 (LOW) tiny-rate exact-Money results undocumented | **Accepted, documented accurately** | `.migration/progress.md` (W1-F8 / W1-F11 entry) lists all five repros, and native/Java still print exactly the values recorded there, with exit 0 and empty stderr. The entry's general rule ("when native accepts the arithmetic, Java uses decimal factors") also covers a further input I tried, which is consistent with it: `pmt(0.0000000000000003, 12, USD 250000.00)` gives `-28147.50` native and `-20833.33` Java. |

Other new Finance cases that match at `b8d4b0c9` (identical stdout, stderr and exit):

| Input | Result |
| --- | --- |
| `sln(USD 9000000000000.00, USD -9000000000000.00, 1)` | `692:22: money value is out of range`, exit 1 |
| `npv(-0.99999999999999999, [USD -1000.00, USD 300.00])`, `npv(-0.9999999999, [-1000, 300, 800])`, `npv(-0.9999999, …)` | `431:32: money value is out of range`, exit 1 |
| `npv(0.00000000000000001, [USD 9000000000000.00 ×2])` | `431:27: money value is out of range`, exit 1 |
| `npv(-2, …)`, `npv(-3, …)` | `38:13: finance.npv needs a period rate above -100%`, exit 1 |
| `sln(USD 9000000000000.00, USD 200.00, 0.5)` | `45:13: finance.sln expects a whole number of periods, 1 or more`, exit 1 |
| `fv(0.005, 7000, USD -100.00)` | `141:58: money value is out of range`, exit 1 |
| `xnpv(-0.99, [-1000, 300], [2026-01-01, 2027-01-01])` | `29000.00` |
| `syd(USD 1000.00, USD 200.00, 9223372036854775806 or 3037000500, 1)` | `0.00` with the `[2112]` warning at `stdlib/finance.bas:705:23` |
| `pmt(0.005, 360, USD 250000.00)`, `pmt(0.5, 2, …)`, `pv(-0.5, 12, USD -100.00)` | `-1498.88`, `-225000.00`, `819000.00` |
| `fv`/`pv(0.00000000000000001, 1, USD -100.00)`, `npv(1000000000, [-1000, 300])` | `100.00`, `100.00`, `0.00` |

Every case from the `721e0a3e` pass matches again, except the five documented W1-F8/F11 values. The 12 earlier refusals, the F1/F2 script and the 26-call Finance script are unchanged: their only stdout difference is the documented F8 `pv`. The Fake sweeps are unchanged: 8 accepted F7 differences in 3,065 draws, and 0 differences in the 368-line sweep.

## Findings opened at `b8d4b0c9` (now closed)

The original W1-F12 and W1-F13 write-ups follow, with repro inputs and the `b8d4b0c9` outputs. The next section gives their status at `48b7d0f3`.

### W1-F12 — MEDIUM — one-period tiny-rate `pmt` and `schedule`: Java refuses, native returns a value

Native `_growth` (`stdlib/finance.bas:51–56`) evaluates `pow(1 + r, n)`. With an exact decimal rate and `n = 1`, native keeps the result exact: `print pow(1.00000000000000001, 1) - 1` prints `0.00000000000000001`, while exponent `2` or `12` prints `0`. The annuity factor (`:93–97`) is therefore exactly 1, so `pmt` divides by 1 and succeeds.

`Finance.solveMoney` (`Finance.java:225–235`) always takes the native factor from `binaryGrowth`, which is binary64 `1.0`. So `af = (1.0 - 1) / r = 0`, and `div` refuses at `117:59`. Before `b8d4b0c9`, Java checked only finiteness, so by inference from the code this over-refusal arrived with the F9 fix. I did not rebuild `721e0a3e` to confirm that.

Header: `load finance`, `p {USD}= "250000.00"`. Each case runs as its own process:

| Input | Native stdout / stderr / exit | Java stdout / stderr / exit |
| --- | --- | --- |
| `print finance.pmt(0.00000000000000001, 1, p)` | `-250000.00` / empty / 0 | empty / `runtime error at stdlib/finance.bas:117:59: division by zero` / 1 |
| `print finance.pmt(0.00000000000000001, 1, p, 0, "begin")` | `-250000.00` / empty / 0 | same refusal / 1 |
| `print finance.pmt(0.0000000000000001, 1, p)` | `-250000.00` / empty / 0 | same refusal / 1 |
| `print finance.schedule(0.00000000000000001, 1, p)` | `[{"period":1,"payment":250000.00,"interest":0.00,"principal":250000.00,"balance":0.00}]` / empty / 0 | same refusal / 1 |

Controls: `pmt(0.00000000000000001, 2, p)` refuses at `117:59` on both sides, and `fv`/`pv(0.00000000000000001, 1, USD -100.00)` both print `100.00`. Fix owner: `program-convert`. Derive native's growth and annuity factor with native's exact-`pow` rule, which keeps exponent 1 exact (and possibly other small exponents for exact bases; probe further). Then add one-period cases to `FinanceTest` and FIN-V06.

### W1-F13 — LOW — Java omits native's `[2112]` warning for exact-integer `pow` overflow in `_growth`

When `1 + rate` is an exact integer, native `pow(1 + r, n)` stays exact. If the power exceeds int64, native warns `[2112]` at `stdlib/finance.bas:55:9` before the Money operation refuses. Java's `binaryGrowth` never warns. stdout and exit status match; stderr differs.

| Input (`p {USD}= "250000.00"`, `m {USD}= "-100.00"`, `f0`, `f1` = USD -1000.00, 300.00) | Native stderr (exit 1) | Java stderr (exit 1) |
| --- | --- | --- |
| `print finance.pmt(1, 64, p)` | `warning: this power of two exact integers does not fit a whole number the runtime can hold, so the answer is approximate from here on at stdlib/finance.bas:55:9 [2112]` then `runtime error at stdlib/finance.bas:117:26: money value is out of range` | only the `117:26` refusal |
| `print finance.pv(1, 63, m)` | the same warning, then `127:26` refusal | only the `127:26` refusal |
| `print finance.pmt(1000000000, 3, p)` / `finance.fv(1000000000, 3, m)` | the warning, then `117:26` / `141:26` refusal | only the refusal |
| `print finance.npv(3037000500, [f0, f1])` / `finance.npv(1000000000, [f0, f1, 800])` | the warning, then `431:32` refusal | only the refusal |

In every case I found, the refusal follows the warning, so only stderr differs. Fix owner: `program-convert`. Emit the located `[2112]` warning when `1 + rate` is an exact integer and its power overflows int64, as `warnSydOverflow` already does for SYD.

## Fourth-round findings F12–F13 and the shared `GbNumber.pow` change — re-verified at `48b7d0f3`

The fourth remediation works as follows:

- `Finance.nativeGrowth` (`Finance.java:189–193`) computes `1 + r` with `GbNumber.calculate`, then raises it with the new `GbNumber.pow`, which warns at `55:9`/`55:22`. Growth therefore keeps native's exact or inexact kind.
- `nativeAnnuity` (`:256–262`) subtracts 1 before converting to binary64.
- `GbNumber.pow` (`GbNumber.java:139–170`):
  - integer base with non-negative integer exponent: exact by squaring, and `[2112]` plus binary64 on int64 overflow;
  - decimal base: exact by repeated `multiplyDecimal` while the result fits 18 fractional digits and int64, otherwise binary64 with no warning;
  - anything else: `Math.pow`.
- `multiplyDecimal` (`:128–137`) is the existing decimal-multiply body moved into its own method. It now throws when the scale passes 18 digits instead of falling through, but `calculate` catches `ArithmeticException` and takes the same binary path as before. So `calculate` behaves as it did.
- Within the Java tree, only `Finance.nativeGrowth` calls `GbNumber.pow`, so the change cannot reach other Wave 0/1 programs.

| Finding | Status | Evidence (native = Java on stdout, stderr and exit) |
| --- | --- | --- |
| W1-F12 (MEDIUM) one-period tiny-rate `pmt`/`schedule` over-refused | **Resolved** | `pmt(0.00000000000000001, 1, USD 250000.00)`, the same with `"begin"`, with a `USD 1000.00` balloon (`-251000.00`), and at rate `0.0000000000000001` all print `-250000.00` with exit 0. `schedule(0.00000000000000001, 1, …)` and `schedule(0.0000000000000001, 1, …)` print the identical one-row JSON. `pmt(…, 2 or 12, …)` still refuses at `117:59` with exit 1. |
| W1-F13 (LOW) missing `[2112]` at `55:9` | **Resolved** | `pmt(1, 64, …)`, `pv(1, 63, …)`, `pmt`/`fv(1000000000, 3, …)` and `npv(3037000500, [-1000, 300])` print the identical located `[2112]` at `stdlib/finance.bas:55:9`, then the identical refusal, with exit 1. `npv(3037000500, [-1000, 300, -1000])` warns once, as native does. The new sum-overflow site also matches: `pmt(9223372036854775807, 1 or 2, …)` warns `this sum of two exact integers … at stdlib/finance.bas:55:22 [2112]` and then refuses at `117:26`. |

New Finance cases at `48b7d0f3`, all identical on native and Java:

| Input (`p` = USD 250000.00, `m` = USD -100.00) | Result |
| --- | --- |
| `pmt(0.5, 1, p)`, `pmt(0.1, 2, p)`, `pmt(0.1, 30, p)`, `pmt(-0.5, 3, p)`, `pmt(0.25, 3, p, 0, "begin")` | `-375000.00`, `-144047.62`, `-26519.81`, `-17857.14`, `-102459.02` |
| `pmt(1.00000000000000001, 2, p)` (decimal power overflow, silent) | `-333333.33` |
| `fv(0.1, 2, m, 0, "begin")`, `pv(0.05, 10, m)`, `npv(0.1, [-1000, 300, 800])` | `231.00`, `772.17`, `-60.11` |
| `pv`/`fv`/`pmt(0.00000000000000001, 1, …, 0, "begin")`, `npv(0.00000000000000001, [-1000, 300, 800])` | `100.00`, `100.00`, `-250000.00`, `100.00` |
| `pmt(1, 62, p)`, `pmt(2, 39, p)`, `pmt(9223372036854775806, 1, p)` | `117:26: money value is out of range`, exit 1, no warning |
| `schedule(0.5, 2, p)`, `schedule(0.1, 3, p)` | identical multi-row JSON |
| `pmt(0.005, 360, p)`, `fv(0.005, 7000, m)` | `-1498.88`; `141:58` refusal |

Direct shared-runtime probe: 51 `print pow(a, b)` cases against `GbNumber.parse(a).pow(GbNumber.parse(b), …)` printed through `GbPrint`. stdout and `[2112]` presence are identical in all 51. The cases are:

- integer: `2^62`, `2^63` (warns), `-2^63` (exact `-9223372036854775808`), `-2^64`, `3^40`, `10^18`, `10^19`, `9007199254740993^1` and `^2`, `±1^9223372036854775807`;
- decimal: `0.1^3`, `0.1^18` (exact), `0.1^19` (binary, no warning), `1.5^2`, `1.00^5`, `1.1^10`, `1.05^3` (exact) and `^12` (binary), `1.00000000000000001^1` (exact) and `^2`, `0.99999999999999999^1` and `^2`, `0.0000000001^2`, `-0.1^19`;
- zero exponents and bases: `0^0`, `0.0^0`, `2.5^0`, `0^5`;
- negative and fractional exponents: `2^-1`, `4^0.5`;
- non-integer kinds: `2^63.0`, `2^3.0`, `1.5^2.0`, `0.1^3.0`, `2e0^3`, `2^1e0`.

Every earlier probe from the `721e0a3e` and `b8d4b0c9` passes gives the same result as at `b8d4b0c9`: all match except the documented W1-F8/F11 exact-Money values. The 12 refusals, the F1/F2 script, the 26-call Finance script and both Fake sweeps (8 accepted F7 differences, 0 differences) are also unchanged.

## Open findings

No MEDIUM or LOW findings are open. The two INFO notes remain.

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
| W1-F7 last-ulp `fake.lognormal` (`Math.exp` vs glibc) | Accurate. The 3,065-draw sweep has exactly 8 last-digit differences, including the quoted `fake.lognormal(14, 0, 250, 1.25)` (`579.1674954986305` native, `579.1674954986304` Java). Stderr and exit status are identical. |
| W1-F8 / W1-F11 exact annuity Money at tiny rates | Accurate. All five recorded repros give the recorded native and Java values, with exit 0 and empty stderr. The entry correctly says that native refusals are not covered. |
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
  - `Fake.java` `randomBits`, which feeds the raw double bits of the (possibly degraded) seed into the PRNG, as native does. The non-money `Fake.lognormal` (`Fake.java:143`) and Finance's rate, period-count and year-fraction results are binary64, as native is. In Finance's Money paths (`solveMoney`, `npv`, `xnpv`, `schedule`, `sln`, `ddb`), `double` is used only to mirror native's binary64 factor checks (`requireMoneyFactor`, `nativeAnnuity`, `approximation`). The Money arithmetic itself stays `BigDecimal`. `Fake.amount` (via `exactLognormal`, `Fake.java:156`) contains no `double`.
  
  No path uses binary arithmetic for Money.
- **Specs:** All 80 programs have a spec under `docs/specs/`. Each has a source-line-cited rule/branch table and test vectors, including error and refusal rows. I sampled `chart_test`, `Intake`, `forensics`, `FinioOfx`, `persist_store_test` and `dates_lib_test`. `finance.md` now covers F5, F6, F9 and F10 (FIN-V05–V07) and F8/F11; `fake.md` covers F7. FIN-R01, FIN-V06 and FIN-V08 now cover F12 (exact growth kind) and F13 (`[2112]` at `55:9`).
- **Shared runtime is additive:** `git diff --numstat 0d3206c3 56c99d41 -- java/src/main/java/org/gbasic/migration/runtime` shows 153 lines added and 1 changed. The changed line is in `GbPrint.quoteScalar`, which now also accepts the new `ExactDecimal`. The changes are new `GbDecimalMath.exp`, `GbHtml` whitespace trimming for indentation-only children, `GbPrint.ExactDecimal`, located `GbRuntimeException` constructors and `GbXlsx` additions. The three Wave 0 test files that Wave 1 touched (`DatetimeCookbookGoldenTest`, `DatesTest`, `PersistTest`) only gained lines (+48, +25, +31, with 0 deletions). The full suite, including every Wave 0 test, passes, so I saw no Wave 0 regression. The first three remediations change no runtime file. `48b7d0f3` changes `GbNumber.java`: it adds a public `pow` and moves the decimal multiply into `multiplyDecimal`, with the same `calculate` result. This is additive; the direct `pow` probe and the full sweep are above.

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
| 53 | 10 | `stdlib/finance.bas` | `stdlib.Finance` | `finance.md` | FinanceTest | PASS | F1, F3–F6, F9, F10, F12 and F13 resolved; F8 and F11 accepted and documented. The 133 non-money, Money and refusal probes and 4 schedules match, apart from the documented F8/F11 values. |
| 54 | 10 | `stdlib/fake.bas` | `stdlib.Fake` | `fake.md` | FakeTest | PASS | F1–F3 resolved. F7 (8 of 3,065 last-digit `lognormal` differences) is an accepted, documented divergence. The 368-line overflow-edge sweep, `[2112]` locations, Money amounts and refusals match. |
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
- I did not rebuild Java at `721e0a3e` to confirm that F12 came from the F9 fix; that conclusion comes from reading the code. The exact-`pow` rule is checked empirically by the 51 cases above, not against native's C source.
- I could not compare `pow(1.00, 9223372036854775807)`. Native did not finish within 60 s, and Java returns `1` at once because `1.00` normalizes to the special-cased `1.0`. No Finance input reaches this: a zero rate short-circuits growth to 1.
- I could not compare native `finance.ddb(k, b, 5, 2147483648)`: at `dc9f5fde`, native did not finish in about 3 minutes, and I killed it. I compared `ddb(k, b, 2147483648, 1)` instead, and it matches.
- I did not check F7's cause against libm source, and I did not reproduce the remediation's "287 `StrictMath.exp` differences" figure. The `exp`/`log`/`pow` comparison is an empirical sweep.
- I did not exhaustively compare ARI regex diagnostics (accepted gap), and I did not rerun the pre-existing native gate failures.
- The disposable probe sources and outputs were not committed. Every repro needed to reproduce a finding is inlined above.
