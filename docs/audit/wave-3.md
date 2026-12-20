# Wave 3 independent parity audit

**Final verdict: PASS WITH GAPS** at `c88d7ece`. All six findings are resolved in the tested cases. The former L1 Lending constructor mismatch now matches full native stderr, as do fresh Finance and Accounting rejections and Finio callbacks. No new mismatch was found. The [original audit (PR #62)](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/62) and [re-audit at `7658e24c` (PR #64)](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/64) preserve the earlier failures. The untested areas and the separate native gate are listed below.

## Method and evidence

The final native build reported `1.0.0-rc1+c88d7ece`. Native ran from the checkout with `GBASIC_PATH=stdlib`, C.UTF-8 and UTC; Java ran from `java/target/classes` with `JDK_JAVA_OPTIONS` unset. The oracle compares stdout and full stderr byte for byte (normalizing only checkout or generated-path prefixes), exit status and diagnostic code/source/line/column/message using native `--json-diagnostics` and Java getters. Java prints results with `GbPrint`, projects typed results into native record shapes, and renders structured exceptions, including Finio's checked errors. No stdout trimming or rounding.

| Independent API/runtime/file probes | Pairs | Strict matches | Mismatches |
| --- | ---: | ---: | ---: |
| Original set, rerun | 172 | 172 | 0 |
| Re-audit extensions, rerun | 139 | 139 | 0 |
| Fresh final checks | 18 | 18 | 0 |
| Total | 329 | 329 | 0 |

The Java harness supplies its own call site with `addCallerFrame` (generated filename and the source's `print` line, column 1). It does not copy the native trace or discard any frame. The renderer includes the supplied caller only when it has rendered an inner frame. This is tested both ways: nested cases retain the caller, and local errors that carry no native trace omit it. The previous 17 driver-only differences were a harness artifact: direct Java calls have no gBASIC call site. Omitting the supplied caller still reproduces all 17 differences; suppression is not what eliminates them in the strict paired run. The 18 fresh cases are independent of the committed 51 trace-sweep rows.

- **26/26** original assignments have their class, spec and tests; none deferred. **24/24** executable Wave 3 runs match streams/status (all exit 0) and both engines match all 24 checked-in goldens byte for byte. FinioAll's three exports and Credit's tested values and diagnostics also match.
- The original warning controls again matched: Monitor `[2102]` at `51:5`, integer overflow `[2112]` at probe `1:27`, and BOM skip `[2132]` at probe `2:1`.
- At `7658e24c`, regenerated **72/72** sampled `wave-3-audit-native.tsv` rows with `tools/gen_wave3_audit_matrix.py:capture` (every 47th case plus the last eight, deduplicated). Capture fields and stored streams matched. The final check reran the expanded matrix via Maven, without regenerating its rows.
- Reviewed the PR #63 changes for placeholders, replay, weakened assertions and Money-through-binary64 paths. The patch's recursive numeric comparison uses the existing exact/inexact number comparison; the lending ratio's format-then-divide computes a non-Money result as in native. No new Money-result conversion to binary64 or golden replay was found.
- `git diff --name-status 7e47ca60..c88d7ece -- '*.bas' '*.gb' '*.gbas' '*.out'` lists only the added Java test input `java/src/test/resources/lending-cookbook/lending_cases.gbas`; no original was edited, moved or deleted.

### Earlier-wave regression checks

At `c88d7ece`, **32 earlier-wave executable cases** again matched native and Java stdout, stderr and exit 0, and matched their goldens. This includes Dates Calendar/Hours/Lib/Select, the datetime and Finance cookbooks selected by dependencies, Duration and Schedule consumers, Ari Delinquency and Keyword Stability. At `7658e24c`, Acctexport Every Profile and Worksplicer Month matched without goldens; a second Worksplicer run matched all 14 saved artifacts and streams (save-directory prefixes normalized). Finio Lab's Wave 0 MakeNacha (19 entries) matched the generated file byte for byte; all three ProvenanceCost modes matched streams and status with 53 queries. The final paired probe set again exercises earlier Lending, Deposits and Finio APIs.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 8780, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

At `7658e24c`, native `run_lending`, `run_deposits`, and `run_credit` passed 14, 13, and 28 checks respectively; `run_dates`, `run_acctexport`, `run_finio_registry`, `run_finio_pain001`, `run_finio_nacha`, `run_finio_bai2`, `run_finio_camt`, and `run_finio_ofx` also exited 0. These were targeted checks, not the full earlier-wave native suite.

### Seven native-gate failures

The previous audit ran each `./tests/run_<suite>.sh` separately with closed stdin at `7e47ca60` and `7658e24c` (headless, C.UTF-8, UTC). **All seven exited 1 on both revisions**; no failure signature was exclusive to the newer revision, and the elapsed keepalive measurements varied slightly. [.migration/progress.md](../../.migration/progress.md) now notes the separate reference stale-exemption failure at `docs/reference.md:6352`. It also records an additional stale line, `:4861`, in its earlier Wave 2 baseline; our Wave 2 re-audit log listed only `:6352` for that page. We did not rerun the seven suites for the final trace check.

| Suite | Wave 2 / tip exit | Observed on both |
| --- | --- | --- |
| `csv` | 1 / 1 | `FAIL roundtrip`: embedded CR/LF, 770 written vs 800 read. |
| `doc_examples` | 1 / 1 | Three assertions failed: two stale exemptions, another assertion with one stale exemption, and the `docs/reference.md:8447` subprocess could not execute `gbasic`. |
| `limitations` | 1 / 1 | `FAIL COVER: live bullet with no probe` for Rules' node and call counters staying zero. |
| `net` | 1 / 1 | Keepalive values `0.006953 and 10` on the base, `0.00695 and 10` at the tip; both wanted at most `7 and 11`. |
| `stdlib_docs` | 1 / 1 | Spec calls with no library definition: `finance.gl_entry` and `tools.double`. |
| `time_given` | 1 / 1 | `FAIL answers.out`: both SMTP variants end with `Connection refused`, not `Could not connect to server`. |
| `ui_vocabulary` | 1 / 1 | Same failed assertions after replacing temporary directories; headless TUI needs a terminal and no display is available. |

## Per-program results

Java names are relative to `org.gbasic.migration`. **Golden PASS** means all three byte comparisons and the native/Java process status passed for the stated program. It does not attest to all reachable branches of a shared library.

| Batch | Original | Assigned Java class | Spec | Test | Result |
| --- | --- | --- | --- | --- | --- |
| 01 | `examples/automation_lab/13_the_whole_loop.bas` | `examples.automation_lab.Example13TheWholeLoop` | [13](../specs/13_the_whole_loop.md) | Wave301AutomationLabTest | Golden PASS |
| 01 | `examples/automation_lab/07_how_much_evidence.bas` | `examples.automation_lab.Example07HowMuchEvidence` | [07](../specs/07_how_much_evidence.md) | Wave301AutomationLabTest | Golden PASS |
| 01 | `examples/automation_lab/12_what_was_this_about.bas` | `examples.automation_lab.Example12WhatWasThisAbout` | [12](../specs/12_what_was_this_about.md) | Wave301AutomationLabTest | Golden PASS |
| 01 | `examples/automation_lab/05_did_it_work.bas` | `examples.automation_lab.Example05DidItWork` | [05](../specs/05_did_it_work.md) | Wave301AutomationLabTest | Golden PASS |
| 01 | `examples/automation_lab/04_should_we_act.bas` | `examples.automation_lab.Example04ShouldWeAct` | [04](../specs/04_should_we_act.md) | Wave301AutomationLabTest | Golden PASS |
| 01 | `examples/automation_lab/08_what_price.bas` | `examples.automation_lab.Example08WhatPrice` | [08](../specs/08_what_price.md) | Wave301AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/02_explain_change.bas` | `examples.automation_lab.Example02ExplainChange` | [02](../specs/02_explain_change.md) | Wave302AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/03_what_to_do.bas` | `examples.automation_lab.Example03WhatToDo` | [03](../specs/03_what_to_do.md) | Wave302AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/09_a_seasonal_measure.bas` | `examples.automation_lab.Example09ASeasonalMeasure` | [09](../specs/09_a_seasonal_measure.md) | Wave302AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/10_two_causes_at_once.bas` | `examples.automation_lab.Example10TwoCausesAtOnce` | [10](../specs/10_two_causes_at_once.md) | Wave302AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/11_a_high_cardinality_dimension.bas` | `examples.automation_lab.Example11AHighCardinalityDimension` | [11](../specs/11_a_high_cardinality_dimension.md) | Wave302AutomationLabTest | Golden PASS |
| 02 | `examples/automation_lab/06_why_might_it_be.bas` | `examples.automation_lab.Example06WhyMightItBe` | [06](../specs/06_why_might_it_be.md) | Wave302AutomationLabTest | Golden PASS |
| 03 | `examples/lending_cookbook/07_to_the_ledger.bas` | `examples.lending_cookbook.Example07ToTheLedger` | [07](../specs/07_to_the_ledger.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/01_a_loan.bas` | `examples.lending_cookbook.Example01ALoan` | [01](../specs/01_a_loan.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/02_servicing.bas` | `examples.lending_cookbook.Example02Servicing` | [02](../specs/02_servicing.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/03_the_two_bases.bas` | `examples.lending_cookbook.Example03TheTwoBases` | [03](../specs/03_the_two_bases.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/04_the_waterfall.bas` | `examples.lending_cookbook.Example04TheWaterfall` | [04](../specs/04_the_waterfall.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/05_a_payoff_quote.bas` | `examples.lending_cookbook.Example05APayoffQuote` | [05](../specs/05_a_payoff_quote.md) | LendingCookbookTest | Golden PASS |
| 03 | `examples/lending_cookbook/06_underwriting.bas` | `examples.lending_cookbook.Example06Underwriting` | [06](../specs/06_underwriting.md) | LendingCookbookTest | Golden PASS; sampled ratio diagnostics match |
| 04 | `examples/deposits_cookbook/01_a_savings_account.bas` | `examples.deposits_cookbook.Example01ASavingsAccount` | [01](../specs/01_a_savings_account.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/deposits_cookbook/02_the_balance_method.bas` | `examples.deposits_cookbook.Example02TheBalanceMethod` | [02](../specs/02_the_balance_method.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/deposits_cookbook/03_tiered_rates.bas` | `examples.deposits_cookbook.Example03TieredRates` | [03](../specs/03_tiered_rates.md) | DepositsCookbookMigrationTest | Golden PASS; sampled tiered-rate values match |
| 04 | `examples/deposits_cookbook/04_certificates.bas` | `examples.deposits_cookbook.Example04Certificates` | [04](../specs/04_certificates.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/edgar/monitor_harness_test.bas` | `examples.edgar.MonitorHarnessTest` | [Monitor](../specs/monitor_harness_test.md) | MonitorHarnessTestTest | Golden PASS, including [2102] |
| 04 | `stdlib/finio_all.bas` | `stdlib.FinioAll` | [FinioAll](../specs/finio_all.md) | FinioAllTest | PASS for three exports and sampled file operations |
| 04 | `stdlib/credit.bas` | `stdlib.Credit` | [Credit](../specs/credit.md) | CreditTest, Wave304ValueMatrixTest | PASS for tested values and full diagnostics |

## Findings

IDs M1–M4/L1–L2 map to F1–F6 in order in the first audit. Run each Basic snippet with the library named by its first component loaded; Java paths are relative to `java/src/main/java/org/gbasic/migration/`. Below, `n(s)`, `d(s)` and `usd(s)` are `GbNumber.parse(s)`, `GbDateTime.parseCivil(s)`, and `Money.of("USD", s)`; `UNKNOWN` and `NOTHING` are the runtime missing values.

| Finding | Status | Comparison evidence |
| --- | --- | --- |
| M1 (F1), recursive equality | Resolved in sample | `[{v:[9007199254740993]}] = [{v:[9007199254740992e0]}]` is false on both; replacing the right leaf with `9007199254740993.0` is true. The 35 cases cover `=`/`!=`, exact decimal/binary64, max signed integer vs `2^63`, Money currency and micro-unit distinctions, NaN, infinity, missing values, duration representation and nested `GbRecord` vs Java `Map`. Java calls `GbOps.compare` with equivalent wrapped numbers. |
| M2 (F2), ratio division diagnostics | Resolved in sample | `lending.dscr(({USD}"25.004999"),({USD}"-0.000001"))` and `Lending.dscr(usd("25.004999"),usd("-0.000001"))` exit 1 with `1002 / stdlib/lending.bas:322:42: division by zero`. Cases with other tiny nonzero balances, a half-cent and literal zero also match; literal zero returns `unknown`. |
| M3 (F3), tiered rate return | Resolved in sample | `deposits.tiered_rate([{from:({USD}"0"),rate:0.003},{from:({USD}"19"),rate:"return me"}],({USD}"20"),"whole")` returns the selected string in both engines; call `Deposits.tieredRate` with the same `List` of `Map` values and a Money balance. Java now has one generic overload. Selecting `unknown`, `nothing`, boolean, exact decimal or Money matches too. |
| M4 (F4), Dates day-lens diagnostics | Resolved in sample | `spec = {when:{anchor:nothing}}` then `x {next monday}= spec.when.anchor` gives `1003 / stdlib/dates.bas:70:9`, matching `Dates.nextMonday(NOTHING)` after Java field projection. End-of-month gives `46:9`; tested valid leap-day controls pass. Also matched 42 `select`/`matches`/`series` probes with nested selectors, malformed lists and fields, wide/fractional `nth` and recurrence subrules. |
| L1 (F5), nested library traces | Resolved in sample | The former Lending constructor failure now emits `in library lending` and the supplied caller in native order. New Finance, Accounting, Deposits, Credit, Dates and Finio callback cases matched full stderr; examples below. |
| L2 (F6), Finio file diagnostics | Resolved in sample | `finio.read_file(reg,"regular/member",{})`, `finio.write_file(reg,doc,"regular/member")` and `finio.scan(reg,"regular/member")` (where `regular` is a file) match Java `readFile`/`writeFile`/`scan`: `1004 / stdlib/finio.bas` at `896:5`, `1025:5`, and `1123:5`, respectively. Missing paths, directory paths and symlink loops also match; a mixed archive matches its unreadable/unknown/count summary. Malformed pinned pain.001 reads match full diagnostics. A successful pain.001 write reproduces the input bytes in both engines. |

### L1 closure: nested frames and no-trace controls

```basic
load lending
print lending.loan({principal:({USD}"120.004999"),rate:0.125,term:3,opened:({date}"2024-01-31"),basis:"daily_simple",waterfall:"interest_principal_fees",day_count:({USD}"1"),periods_per_year:12})
```

Call `Lending.loan(Map.of("principal", usd("120.004999"), "rate", n("0.125"), "term", n("3"), "opened", d("2024-01-31"), "basis", "daily_simple", "waterfall", "interest_principal_fees", "day_count", usd("1"), "periods_per_year", n("12")))` with the generated caller at `2:1`. Both exit 1 with empty stdout and `1003 / stdlib/finance.bas:377:23: money comparison requires money values`, followed by `in library lending` and the top-level caller frame. At `7658e24c`, Java omitted the library frame; at `c88d7ece`, [Lending.loan](../../java/src/main/java/org/gbasic/migration/stdlib/Lending.java#L89) wraps [the Finance call](../../stdlib/lending.bas#L75).

| Fresh case | Full stderr observation on both engines |
| --- | --- |
| Same loan with `day_count:"2024/actual"`; `lending.entries` with an AR/CASH chart but the cash role set to `PHANTOM` | Finance refusal at `389:9` and Accounting missing-account refusal at `89:13`, respectively; both retain Lending and the caller. |
| Deposits `apply` with `balance_method:"average_daily"` and `day_count:"actual/999"` | Finance at `389:9`, then Deposits and the caller. |
| `credit.observe` with Money as the nested loan's rate | Finance at `35:13`, then Lending, Credit and the caller, in that order. |
| Dates monthly `series` with `when:{nth:1,after:{day:nothing},weekday:["Thursday","Friday"]}` | Dates `425:14`, with no trace; a `through:unknown` bounds check likewise gives only its primary error. |
| Finio pain.001 read with a `C0` byte inserted before the first `</Nm>`; separate custom adapter rejecting read and validate | Both the bundled adapter parser error and the custom callback errors retain Finio and the caller. |
| Lending invalid waterfall, Deposits invalid balance method, Credit invalid method, Finio pinned revision `"bogus"` | Only the primary diagnostic; Java suppresses the supplied outer frame just as native emits no trace. |

## Accepted divergences and untested areas

- Accepted divergences in [.migration/progress.md](../../.migration/progress.md) carry forward and were not re-filed. No unresolved parity defect was found in the final sample.
- Untested: exhaustive combinations of malformed values and date/time/UTF-8/currency inputs; alternate paths in the fixed-input Automation Lab and Monitor examples beyond the existing tests; full domains of Finance, Dates, Accounting and other shared APIs; the rest of the new matrix's native provenance; malformed or unusual files for Finio adapters other than selected pain.001 inputs; exhaustive filesystem permission/ownership cases; unbounded schedules, portfolio counts and allocations; artifact side effects beyond the sampled Finio and Worksplicer cases.
- The full native gate and full earlier-wave native baseline were not run. This was Linux x86-64 with UTC for parity probes; Valgrind, other time zones and platforms, optional native-module builds, live providers and customer fixtures were not tested. The headless vocabulary comparison did not visually exercise UI behavior.
