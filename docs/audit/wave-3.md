# Wave 3 independent parity audit

**Verdict: FAIL (fixes required)** at `5d92c03eace8190cb9b5d7d2be41498f6571680b` (PRs #58–#61), compared with Wave 2 close `7e47ca60`. All 24 standalone runs and tracked goldens match. The shared runtime produces incorrect equality results for some exact numbers in collections, and the independently generated API cases expose value and diagnostic differences that the passing Maven suite does not catch.

## Method and evidence

I audited the manifest assignments, specs, original source, production code and mapped tests independently of conversion. I built native with `make` after installing Bison, PCRE2, pkg-config, libxml2, libcurl and libssl development packages. `./gbasic --version` printed `gBASIC (Good BASIC) 1.0.0-rc1+5d92c03e`. No original source or test was changed by this audit.

- From the repository root I ran native with `GBASIC_PATH=stdlib ./gbasic <source>` and Java with `env -u JDK_JAVA_OPTIONS java -cp java/target/classes <manifest-class>`, with UTC, C.UTF-8 and closed stdin. Stdout comparisons were byte-exact, including the final newline. I did not trim or round output. The only stderr normalization in the comparison harness was removing the checkout/generated-source directory prefix. For API probes I rendered Java values with `GbPrint` (projecting typed schedule installments onto the original record fields), emitted `GbRuntimeException.diagnostic()` or the location carried by `GbError`, and separately compared the error getters with native `--json-diagnostics`. The Java harness did not invent caller frames. Raw Java exceptions remained uncaught and visible.
- **26/26** manifest assignments have the designated Java source, a spec and golden and/or branch tests; no deferrals. **24/24** standalone runs match stdout, stderr and status (exit 0); **24/24** checked-in Wave 3 `.out` files match both processes byte-for-byte. Of the two library programs, FinioAll passes the tested export comparisons; Credit has a diagnostic mismatch. The program table therefore has 25 passing primary cases and one failure; separate shared/dependency findings below are not erased by a passing default example.
- **172 independently generated API/runtime/file pairs:** 148 matched stdout, normalized stderr, status and primary structured fields where available; 24 differed. Ten of the differences were trace-only with matching primary fields (two of these were solely the generated top-level caller frame for the established Finio path). This count excludes intermediate harness controls that used the wrong native calling syntax or adapter ID. The cases exercised every public Lending, Deposits and Credit verb, including multi-field record inputs and nested lists, missing keys, wrong types, explicit `unknown` and `nothing`, mixed USD/EUR, guarded Money, and dates at leap day and month end. I probed `0.99999999999999999`, `1.00000000000000001`, `2147483648`, `9007199254740993`, `9223372036854775808`, zero divisors, and wide duration arithmetic. These are samples, not an exhaustive cross-product.
- **Warnings:** Monitor's complete native/Java note agrees, including `examples/edgar/monitor_alerts.bas:51:5 [2102]`. `print 9223372036854775807 + 2` matches the inexact result and exact `[2112]` wording/location at the operator (`1:27`), supplying that site to `GbOps`. For `f{file}= "audit.xml"` followed by `print join(read_lines(f), "\n")`, Java `GbFs.readJoinedLines` matches native output/status for clean, BOM, embedded `FF`, and BOM plus `FF` versions of the same XML payload; both BOM inputs emit the identical skipped-BOM warning at probe `2:1 [2132]`. The separate pinned pain.001 registry reads accept the clean/BOM files; malformed cases agree on native parser text, exit 1, empty stdout and `5001 / stdlib/finio_pain001.bas:82:5`, apart from the generated caller frame on native. A missing file differs (F6).
- **Native matrix provenance:** Regenerated 19/19 sampled `apply_matrix.tsv` rows with `tools/gen_lending_apply_matrix.py:capture` using the native executable; exact row bytes including both streams and status. Regenerated 16/16 legacy and 18/18 independent-sweep rows of `wave-3-04-native-matrix.tsv` with `wave-3-04-matrix-harness.py:run_one` and `wave_3_04_independent_sweep.py:capture`. The legacy rows store the generator's formatted value or primary error, not raw streams; the independent rows store exit, base64 stdout, and primary diagnostic fields. Samples included the first six and last row in each group plus distributed interior rows. This was separate from the 172 auditor-authored probes.
- **Static and test-oracle review:** Scanned the 33 changed production Java files for placeholders, hard-coded golden replay and fixture reads. No stub, TODO body or whole-output replay was found in scope. Sampled golden/branch tests execute the conversions; `LendingApplyMatrixTest` asserts both streams and metadata, and the independent part of `Wave304ValueMatrixTest` asserts bytes and primary metadata, but not the complete rendered trace. No assertions that round actual results before comparing were found in the changed suites. Source-authored rounding and printing were retained. The reviewed Lending, Deposits and Credit monetary paths use fixed-point/decimal Money, including accrual, ledger lines and recoveries; ratios/period rates and native number division use binary64 for non-Money calculations. Finance's pre-existing binary64 control calculations for native arithmetic/range checks are distinct from its exact Money result paths. No new Money representation or Money-result binary conversion was found. F1 is an exact-decimal **comparison** error, not a conversion to binary64.
- **Originals:** `git diff --name-status 7e47ca60..5d92c03e -- '*.bas' '*.gb' '*.gbas' '*.out'` reports only `A java/src/test/resources/lending-cookbook/lending_cases.gbas`, an added Java test fixture. No pre-existing original matching those extensions was modified, deleted or renamed.

### Earlier-wave and native controls

Reran the earlier-wave `examples/dates_lib_test.bas`, Acctexport Every Profile and Worksplicer Month default runs: stdout/stderr byte-identical, exit 0 on both. Reran Worksplicer with a fresh `save` directory and a regular file `blocked`: normalized streams and statuses match (0 and 1 respectively); all 14 saved artifacts matched byte-for-byte. Public Lending and Deposits paths originally assigned in Wave 2 were exercised directly by the generated controls, including record construction, servicing, error ordering and earlier diagnostic contracts. Credit has no earlier-wave Java assignment in the manifest; I ran the pre-existing native Credit consumer suite (which drives Lending), plus direct paired Credit portfolio and status-table calls against the new Java library. This is targeted regression coverage, not a claim that all earlier native programs were rerun.

```text
$ cd java && mvn -B verify
[INFO] Tests run: 5723, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS

$ ./tests/run_lending.sh
run_lending: 14 checks, 0 failed
$ ./tests/run_deposits.sh
run_deposits: 13 checks, 0 failed
$ ./tests/run_credit.sh
run_credit: 28 checks, 0 failed
$ ./tests/run_finio_registry.sh
run_finio_registry: all cases passed
```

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
| 03 | `examples/lending_cookbook/06_underwriting.bas` | `examples.lending_cookbook.Example06Underwriting` | [06](../specs/06_underwriting.md) | LendingCookbookTest | Golden PASS; shared F2 outside default inputs |
| 04 | `examples/deposits_cookbook/01_a_savings_account.bas` | `examples.deposits_cookbook.Example01ASavingsAccount` | [01](../specs/01_a_savings_account.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/deposits_cookbook/02_the_balance_method.bas` | `examples.deposits_cookbook.Example02TheBalanceMethod` | [02](../specs/02_the_balance_method.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/deposits_cookbook/03_tiered_rates.bas` | `examples.deposits_cookbook.Example03TieredRates` | [03](../specs/03_tiered_rates.md) | DepositsCookbookMigrationTest | Golden PASS; shared F3/F5 outside default inputs |
| 04 | `examples/deposits_cookbook/04_certificates.bas` | `examples.deposits_cookbook.Example04Certificates` | [04](../specs/04_certificates.md) | DepositsCookbookMigrationTest | Golden PASS |
| 04 | `examples/edgar/monitor_harness_test.bas` | `examples.edgar.MonitorHarnessTest` | [Monitor](../specs/monitor_harness_test.md) | MonitorHarnessTestTest | Golden PASS, including [2102] |
| 04 | `stdlib/finio_all.bas` | `stdlib.FinioAll` | [FinioAll](../specs/finio_all.md) | FinioAllTest | PASS for all three exports' ID/order results; inherited file error F6 |
| 04 | `stdlib/credit.bas` | `stdlib.Credit` | [Credit](../specs/credit.md) | CreditTest, Wave304ValueMatrixTest | FAIL on the nested diagnostic trace (F5); tested happy paths match |

## Findings

All Java paths below are relative to `java/src/main/java/org/gbasic/migration/`. Put each Basic repro in its own `.gbas` and use the invocation above; the Java calls are for a trivial caller using the same imports and value literals as shown. `d(s)`, `n(s)` and `usd(s)` below denote `GbDateTime.parseCivil(s)`, `GbNumber.parse(s)` and `Money.of("USD", s)`, respectively; `UNKNOWN` and `NOTHING` are `GbPrint.Missing` values.

### F1 — MEDIUM — GbOps collection equality disagrees on exact numeric values

Basic `print [1] = [1.0]` and `print {x:1} = {x:1.0}` each print `true`. Java `GbOps.compare(EQ, List.of(n("1")), List.of(n("1.0")), site)` and the same call with `Map.of("x", n(...))` each return `false`. Both engines exit 0 with empty stderr. `[unknown] = [unknown]` and `[nothing] = [nothing]` were matching controls. Native comparison delegates to recursive `value_storage_equal` ([src/eval.c:8831](../../src/eval.c#L8831), [48810](../../src/eval.c#L48810)) and calls `number_same_value` for numeric leaves. New `runtime/GbOps.java:184–187` instead delegates to Java object equality, which treats the two number representations as distinct inside a collection.

### F2 — MEDIUM — Lending ratios expose an unlocated Java divide-by-zero

`load lending` then `print lending.ltv(({USD}"0.005001"), ({USD}"0.000001"))`; Java: `Lending.ltv(usd("0.005001"), usd("0.000001"))`. Native refuses with `1002 / stdlib/lending.bas:322:42: division by zero`; Java throws raw `ArithmeticException: division by zero` at `runtime/GbNumber.java:233` through `stdlib/Lending.java:340–349`, without diagnostic getters. Both exit 1 with empty stdout. The denominator is nonzero in stored Money, so it passes the zero guard; it renders as `0.00` before the ratio divides. This also reproduces for `dti`, `payment_to_income` and `dscr`. Actual zero still returns `unknown` on both. The ratio body is inherited from the base; it remains in scope for the reworked public API. The native display conversion at [lending.bas:315–322](../../stdlib/lending.bas#L315) is not a license to skip the located error.

### F3 — MEDIUM — Deposits typed tieredRate overload loses a native return value

`load deposits` then `print deposits.tiered_rate([{from:({USD}"0"),rate:0.1},{from:({USD}"2"),rate:"high"}], ({USD}"5"), "whole")`. Java: `Deposits.tieredRate(List.of(Map.of("from",usd("0"),"rate",n("0.1")), Map.of("from",usd("2"),"rate","high")), usd("5"), "whole")`. Native exits 0 with `high\n` and no stderr. Java's typed overload returns `null` (its formatter then throws `IllegalArgumentException`); changing only the balance argument to `(Object) usd("5")` selects the generic overload and reproduces native. The Basic loop returns the selected field uncoerced ([deposits.bas:226–232](../../stdlib/deposits.bas#L226)); `stdlib/Deposits.java:336–338` converts it with `GbOps.number`. The old typed-only API also coerced, but only the newly added generic overload now has parity.

### F4 — MEDIUM — Dates invalid day-lens values still escape as raw exceptions

`load dates` followed by `print dates.days_between(unknown, ({date}"2024-02-29"))` vs `Dates.daysBetween(UNKNOWN,d("2024-02-29"))`: native is `1003 / stdlib/dates.bas:40:9: day lens expects a date/time value`; Java throws an unlocated `IllegalArgumentException` through `stdlib/Dates.java:48–49, 767–778`. Repeat with `nothing`, or with `x{end of month}= unknown` / `x{next monday}= unknown` and their Java adapters: native locations are [46:9](../../stdlib/dates.bas#L46) and [70:9](../../stdlib/dates.bas#L70). Date and parseable string inputs passed. These paths are carried forward from Wave 2; the Wave 3 located wrapper in `Dates.java:783–789` is used only by `between`, not by these entry points.

### F5 — LOW — Nested library diagnostics omit native library frames

Primary code/message/location and exit 1 with empty stdout agree; native also prints an `in library …` frame absent in Java, in addition to the outer probe's top-level frame. A Java caller can add its own frame; that does not recover the dropped library frame.

- `load lending` then `print lending.period_rate({rate:0.125,periods_per_year:0})`; Java `Lending.periodRate(Map.of("rate",n("0.125"),"periods_per_year",n("0")))`. Both expose `2000 / stdlib/finance.bas:45:13`; native appends `in library lending`. The reworked `stdlib/Lending.java:112–114` still directly delegates from [lending.bas:87–89](../../stdlib/lending.bas#L87) to Finance. The same difference occurs with near-integer invalid frequencies.
- `load deposits` then `print deposits.tiered_interest([{from:({USD}"0"),rate:unknown}], ({USD}"5"), ({date}"2024-01-31"), ({date}"2024-04-30"), "actual/365")`; Java `Deposits.tieredInterest(List.of(Map.of("from",usd("0"),"rate",UNKNOWN)), (Object) usd("5"), d("2024-01-31"), d("2024-04-30"), "actual/365")`. Both expose `2000 / stdlib/finance.bas:35:13`; native appends `in library deposits`. Java reconstructs the error without that frame at `stdlib/Deposits.java:248–252`; see [deposits.bas:237–252](../../stdlib/deposits.bas#L237). A reachable selected string rate reproduces the same trace gap.
- `load credit` then `print credit.vintage([{id:"r",opened:({date}"2024-01-31"),as_of:({date}"2024-02-29"),status:"current",balance:({USD}"67.000005")},{id:"r",opened:nothing,as_of:({date}"2024-04-30"),status:"charged_off",balance:unknown}], {basis:"original",bad:["charged_off"],cohort_by:"quarter"})`. Pass equivalent lists/maps to `Credit.vintage` with the typed values above. Both expose `1003 / stdlib/dates.bas:389:9`; native appends `in library credit`. See [credit.bas:312–318](../../stdlib/credit.bas#L312) and `stdlib/Credit.java:325` calling `Dates.between`. The normal dated two-row control matches.

### F6 — LOW — Finio registry consumer has no structured code on missing file

With a nonexistent `audit-missing.xml`, run `load finio_all`, `load finio`, then `print finio.read_file(finio_all.registry(), "audit-missing.xml", {adapter:"iso20022.pain001"}).adapter`. Java: `Finio.readFile(FinioAll.registry(), Path.of("audit-missing.xml"), Map.of("adapter","iso20022.pain001"))`. Native emits `1004 / stdlib/finio.bas:896:5` for the missing file ([finio.bas:894–897](../../stdlib/finio.bas#L894)). The inherited `Finio.ReadException` at `stdlib/Finio.java:407–421, 428` is a checked exception with matching message/file/line/column but no code getter; a direct caller gets a Java stack trace if it does not catch it. This is a dependency finding, not an error in FinioAll's registry construction. `Finio.java` is unchanged from the base.

## Accepted divergences, spec observations and untested areas

- Accepted divergences in [.migration/progress.md](../../.migration/progress.md) carry forward and were not re-filed (including intentional exact Money/decimal paths, documented parser differences and native floating-point last-digit effects). F2 concerns a missing controlled diagnostic, not an intentional exact Money result.
- No contradiction was found in the audited default-example specs. Their exercises do not cover F1–F6. Credit's primary located error in F5 agrees with the native source and Java fields; a field-level oracle does not establish identical rendered stderr.
- All 24 native executable examples and the stated native library controls ran. Untested: exhaustive malformed-value combinations and date/time/UTF-8/currency domains; alternate branches of the fixed-input Automation Lab and Monitor demos beyond the existing Java tests and default processes; full Finance/Dates/Accounting API and all other shared helpers; every native matrix row outside the 53 sampled rows; all Finio adapters' malformed inputs other than the selected pain.001 path; intentionally unbounded schedules/portfolio counts or allocation stress at the wide integer boundaries; and full artifact side-effect coverage outside the Worksplicer sample.
- Full native gate, Valgrind (not installed), other architectures, time zones and optional native module configurations, live providers and the full earlier-wave native baseline were not run. No customer-supplied fixture beyond tracked repository data was available.
