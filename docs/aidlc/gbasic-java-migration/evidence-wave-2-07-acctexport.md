# Wave 2 Migration Evidence Pack — `wave-2-07-acctexport`

## 1. Scope

Branch: `devin/java-migration-wave-2-07-acctexport` (branched from `origin/devin/1797735878-java-migration`; verified Wave 1 closing commit `f88d618b8189937513e1a7ac03e595ea50f088aa` is an ancestor).

| # | Native Source | Java Class | Deep-Doc Spec | JUnit Test Class |
|---|---|---|---|---|
| 1 | `examples/acctexport/every_profile.bas` | `org.gbasic.migration.examples.acctexport.EveryProfile` | `docs/specs/every_profile.md` | `Wave207AcctexportExamplesTest` |
| 2 | `examples/acctexport/worksplicer_month.bas` | `org.gbasic.migration.examples.acctexport.WorksplicerMonth` | `docs/specs/worksplicer_month.md` | `Wave207AcctexportExamplesTest` |
| 3 | `examples/ari_discover_infer.bas` | `org.gbasic.migration.examples.AriDiscoverInfer` | `docs/specs/ari_discover_infer.md` | `Wave207AcctexportExamplesTest` |
| 4 | `examples/ari_discover_profile.bas` | `org.gbasic.migration.examples.AriDiscoverProfile` | `docs/specs/ari_discover_profile.md` | `Wave207AcctexportExamplesTest` |
| 5 | `examples/ari_discover_review.bas` | `org.gbasic.migration.examples.AriDiscoverReview` | `docs/specs/ari_discover_review.md` | `Wave207AcctexportExamplesTest` |
| 6 | `stdlib/ari_advisor.bas` | `org.gbasic.migration.stdlib.AriAdvisor` | `docs/specs/ari_advisor.md` | `AriAdvisorTest` |
| 7 | `stdlib/deposits.bas` | `org.gbasic.migration.stdlib.Deposits` | `docs/specs/deposits.md` | `DepositsTest` |
| 8 | `stdlib/lending.bas` | `org.gbasic.migration.stdlib.Lending` | `docs/specs/lending.md` | `LendingTest` |

Reused already-integrated upstream classes without re-porting: `Accounting`, `Acctexport`, `Ari`, `AriDiscover`, `Dates`, `Finance`, `Llm`. Zero edits to original `.bas`/`.gb`/`.gbas`/`.out`/`.err` files or shared build/runtime configuration.

## 2. Native Build & Parity Verification

Native build command:
```sh
sudo apt-get update -qq && sudo apt-get install -y -qq bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev && make -j$(nproc)
```

### 2.1 Standalone Examples — Native vs Java Byte-Exact Diff

All Java subprocesses ran with `env -u JDK_JAVA_OPTIONS` from repo root against `java/target/classes`; all native subprocesses ran with `GBASIC_PATH=stdlib ./gbasic ...`. Artifacts were isolated in `/tmp/gbasic-parity-*`.

| Case | Native Command | Exit (Native/Java) | Stdout Bytes (Match) | Stderr Bytes (Match) | Artifacts |
|---|---|---|---|---|---|
| `every_profile` | `GBASIC_PATH=stdlib ./gbasic examples/acctexport/every_profile.bas` | `0 / 0` | `621B / 621B` (byte-exact) | `0B / 0B` (byte-exact) | n/a |
| `worksplicer_month` | `GBASIC_PATH=stdlib ./gbasic examples/acctexport/worksplicer_month.bas` | `0 / 0` | `1061B / 1061B` (byte-exact) | `0B / 0B` (byte-exact) | n/a |
| `worksplicer_month <dir>` | `GBASIC_PATH=stdlib ./gbasic examples/acctexport/worksplicer_month.bas <dir>` | `0 / 0` | byte-exact (dir normalized) | `0B / 0B` (byte-exact) | 14/14 files byte-exact (incl. UTF-8 `Łódź` & `manifest.json`) |
| `ari_discover_infer` | `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_infer.bas` | `0 / 0` | `3750B / 3750B` (byte-exact) | `0B / 0B` (byte-exact) | n/a |
| `ari_discover_infer 2` | `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_infer.bas 2` | `0 / 0` | `2875B / 2875B` (byte-exact) | `0B / 0B` (byte-exact) | n/a |
| `ari_discover_profile` (default + all 24 `.rpt` fixtures) | `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_profile.bas [fixture]` | `0 / 0` | 24/24 byte-exact (`551B–806B`) | `0B / 0B` (byte-exact) | n/a |
| `ari_discover_review` | `GBASIC_PATH=stdlib ./gbasic examples/ari_discover_review.bas` | `0 / 0` | `30480B / 30480B` (byte-exact) | `0B / 0B` (byte-exact) | n/a |

### 2.2 Stdlib Libraries — Native Suites & Boundary Probes

- `./tests/run_deposits.sh`: 24/24 semantic checks passed (0 mismatches); all 24 checks ported to `DepositsTest`.
- `./tests/run_lending.sh`: 33/33 semantic checks passed (0 mismatches); all 33 checks ported to `LendingTest`.
- `./tests/run_ari_advisor.sh`: 30/30 checks passed (0 mismatches); all 30 checks ported to `AriAdvisorTest`, including live replay against `tests/ari_advisor/replay` (SHA-256 canonical request fingerprint match confirming byte-identical prompt, evidence JSON, and masking).
- Exact-decimal & error-order probes against native `./gbasic`:
  - `deposits.account(..., crediting: 1.99999999999999999)` → refused with `"deposits.account expects crediting as a whole number of days"` (both native and Java; no `double` rounding to `2`).
  - `lending.loan(..., term: 11.99999999999999999)` → refused with `"lending.loan expects a whole number of periods"` (both native and Java).
  - `lending.apply(loan, [{ on: 2025-12-31, kind: "rate_change", amount: 0.05 }], false)` → refused with `"lending.apply: event 1 is dated before the previous one; events must be in order"` (both native and Java; matches exact error ordering).

## 3. Rule-to-Test Mapping

| Spec | Key Rules / Branches / Refusals | Covering Tests |
|---|---|---|
| `every_profile.md` | QBO invoices plan/render, QBO bank render, QBD IIF mapped render, QBD unmapped refusal | `Wave207AcctexportExamplesTest.everyProfileRunsAndExercisesRefusal` |
| `worksplicer_month.md` | Bundle validation, UTF-8 `Łódź`, general CSV 13+1 files, Xero unmapped refusal, Xero mapped + bank, optional `args[0]` save | `Wave207AcctexportExamplesTest.worksplicerMonthRunsWithoutAndWithSaveDir` |
| `ari_discover_infer.md` | `truth.json` decode, default 8 / custom `N` reports, `allow_fixed_columns` false & true | `Wave207AcctexportExamplesTest.ariDiscoverInferRunsDefaultAndCountTwo` |
| `ari_discover_profile.md` | Default/custom report path, `explain`, furniture refusal vs offsets | `Wave207AcctexportExamplesTest.ariDiscoverProfileRunsDefaultAndCustomReport` |
| `ari_discover_review.md` | Branch & teller corpora, variants, JSON review round-trip, refine, unmatched decision refusal, explain | `Wave207AcctexportExamplesTest.ariDiscoverReviewRunsFullCorpusAndExercisesUnmatchedDecisionRefusal` |
| `ari_advisor.md` | `modes`, `defaultOptions`, `resolveOptions` refusals, `mask`, `evidence` (redacted/full/off), `adviseNames` replay & refusals (mode off, null corpus), `adopt` single-field mutation & spec rewrite, domain-neutral `nameSystem` | `AriAdvisorTest.nativeAdvisorSuiteEndToEndWithReplay`, `AriAdvisorTest.modesFullAndAdoptRefusals` |
| `deposits.md` | `account` validation & exact-decimal `crediting`, `daily`/`average_daily`/`minimum` balance methods, compounding vs crediting, `tieredRate`/`tieredInterest` (whole vs portion), `certificate`/`matures`/`redeem` (principal reduction vs non-reduction vs maturity), withdrawal/event refusals | `DepositsTest` (6 test methods) |
| `lending.md` | `loan` validation & exact-decimal `term`, `payment`/`schedule` invariant, `amortized` vs `daily_simple`, `fees_interest_principal` vs `interest_principal_fees`, `rate_change` & `history`, `payoff`, underwriting ratios & `unknown`, `entries` balanced ledger integration, overpayment/order/event refusals | `LendingTest` (6 test methods) |

## 4. Maven Verification & Coverage

Command: `cd java && env -u JDK_JAVA_OPTIONS mvn -B verify`
- Result: **BUILD SUCCESS**
- Test count: **1147 tests run, 0 failures, 0 errors, 0 skipped**
- JaCoCo line / branch coverage on new classes:
  - `EveryProfile`: 97.0% lines (65/67), 100.0% branches (4/4)
  - `WorksplicerMonth`: 93.9% lines (62/66), 90.0% branches (9/10)
  - `AriDiscoverReview`: 95.7% lines (110/115), 79.2% branches (19/24)
  - `Deposits`: 93.4% lines (213/228), 78.8% branches (104/132)
  - `AriDiscoverProfile`: 92.0% lines (23/25), 68.8% branches (11/16)
  - `Lending`: 92.0% lines (243/264), 74.1% branches (83/112)
  - `AriDiscoverInfer`: 90.4% lines (47/52), 72.7% branches (16/22)
  - `AriAdvisor`: 89.9% lines (205/228), 65.7% branches (92/140)

## 5. Remaining Gaps / Notes

- **No blocking parity gaps.** All 8 assigned programs pass native-vs-Java verification with zero discrepancies.
- Native shell suites (`run_deposits.sh`, `run_lending.sh`, `run_ari_advisor.sh`) skipped their optional `valgrind` tier because `valgrind` is not installed on this VM; all semantic checks passed.
- In `stdlib/lending.bas` line 253, the `if on < l.opened` check inside `rate_change` is unreachable in native gBASIC because the loop's ordering check (`if on < at`, where `at` starts at `l.opened`) fires first; `Lending.java` preserves the exact native check order and error message.
- Live network LLM calls for `AriAdvisor.adviseNames` are exercised deterministically via `Llm.replay` against `tests/ari_advisor/replay` (matching native `tests/run_ari_advisor.sh`, which is intentionally offline/keyless).
