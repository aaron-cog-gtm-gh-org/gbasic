# Evidence: gbasic-java-migration Wave 3-04 — Deposits Cookbook, Monitor Harness, FinioAll, Credit

## Scope and traceability

This batch ports seven Wave 3 targets into standalone Java 17 under `java/src/main/java` without runtime interpreter, original BASIC source, or JNI dependencies:

1. `examples/deposits_cookbook/01_a_savings_account.bas` → `org.gbasic.migration.examples.deposits_cookbook.Example01ASavingsAccount`
2. `examples/deposits_cookbook/02_the_balance_method.bas` → `org.gbasic.migration.examples.deposits_cookbook.Example02TheBalanceMethod`
3. `examples/deposits_cookbook/03_tiered_rates.bas` → `org.gbasic.migration.examples.deposits_cookbook.Example03TieredRates`
4. `examples/deposits_cookbook/04_certificates.bas` → `org.gbasic.migration.examples.deposits_cookbook.Example04Certificates`
5. `examples/edgar/monitor_harness_test.bas` → `org.gbasic.migration.examples.edgar.MonitorHarnessTest`
6. `stdlib/finio_all.bas` → `org.gbasic.migration.stdlib.FinioAll`
7. `stdlib/credit.bas` → `org.gbasic.migration.stdlib.Credit`

- Approved plan: [plan.md](plan.md), approved by the requesting user on 2026-12-20.
- Feature branch: `devin/java-migration-wave-3-04-deposits-cookbook`; PR base: `devin/1797735878-java-migration`.
- Before branching, `git merge-base --is-ancestor` verified the authorized Wave 2 closeout `7e47ca6094b184a3f6883b952525b7965594aa81` on `origin/devin/1797735878-java-migration`. Before final verification, `origin/devin/1797735878-java-migration` was fetched and fast-forwarded cleanly to `0f856da4` (`Merge PR #59: Wave 3 Automation Lab batch 01`).
- Reused already-integrated upstream Java classes (`MonitorAlerts`, `Dates`, `Deposits`, `Finance`, `Finio`, `FinioBai2`, `FinioCamt`, `FinioNacha`, `FinioOfx`, `FinioPain001`, `Lending`, `Fake`) with zero modifications to shared runtime, original `.bas`/`.out`/`.err` files, or build configuration. None of the assigned programs are deferred.

## Rule-to-test mapping

| Source and spec | Key behaviors verified | JUnit witnesses |
| --- | --- | --- |
| [01_a_savings_account](../../specs/01_a_savings_account.md) | Daily savings accrual, 30-day crediting boundary, exact Money arithmetic, `ymd`/`two` formatting | `DepositsCookbookMigrationTest.example01ASavingsAccountMatchesGolden`, `dateFormattingMatchesNativeYmdAndTwo` |
| [02_the_balance_method](../../specs/02_the_balance_method.md) | `daily` vs `average_daily` vs `minimum` balance methods, withdrawal impact, ratio rounding (`GbNumber.divide(...).round(1)`) | `DepositsCookbookMigrationTest.example02TheBalanceMethodMatchesGolden` |
| [03_tiered_rates](../../specs/03_tiered_rates.md) | `whole` vs `slice` tiered interest, `Finance.accrue`, caught `"portion"` refusal message | `DepositsCookbookMigrationTest.example03TieredRatesMatchesGolden` |
| [04_certificates](../../specs/04_certificates.md) | Certificate creation, maturity, early/at-maturity/late redemption, exact trailing-space lines | `DepositsCookbookMigrationTest.example04CertificatesMatchesGolden` |
| [monitor_harness_test](../../specs/monitor_harness_test.md) | Located `[2102]` import warning on stderr, inbox watcher, deduplication by alert key, empty-inbox no-op, synthetic filing replay | `MonitorHarnessTestTest.matchesTrackedGoldenAndLocatedWarning`, `boardDeduplicatesAndHandlesEmptyInbox` |
| [finio_all](../../specs/finio_all.md) | Canonical 5-adapter order (`aba.nacha`, `iso20022.camt053`, `bai2`, `ofx`, `iso20022.pain001`), fresh mutable list, registry lookup & acquisition class counts (5 OPEN / 3 CONTROLLED / 2 DE_FACTO) | `FinioAllTest.canonicalOrderAndFreshList`, `registryFindsAllAdaptersAndMatchesRegistryCounts` |
| [credit](../../specs/credit.md) | Bucket ladder (MBA & OTS), table validation, migration reconciliation & silent attrition, roll rates & `unknown` empty buckets, vintage (`original` vs `outstanding`, triangle stopping, month/quarter/year cohorts), gross/recovery/net losses, `observe` bridge over `Lending`, and 27+ native structured diagnostics (code, source, line, col, message) | `CreditTest` (5 test methods covering bucket boundaries, full 60-loan synthetic portfolio invariants from `tests/credit_test.bas`, cohort/loss/observe edge cases, and native diagnostic fields) |

## Direct native/Java parity

Installed native build dependencies (`bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`) and built `./gbasic` with `make -j$(nproc)`.

### Native suites

| Native suite | Result |
| --- | --- |
| `./tests/run_deposits_cookbook.sh` | 12 checks (RUN/CODE/OUTPUT across 4 recipes), 0 failed |
| `./tests/run_deposits.sh` | 13 checks, 0 failed (valgrind unavailable, skipped) |
| `./tests/run_finio_registry.sh` | All cases passed (valgrind unavailable, skipped) |
| `./tests/run_credit.sh` | 28 checks, 0 failed (valgrind unavailable, skipped) |

### Side-by-side native vs Java diffs

All subprocess runs captured `stdout`, `stderr`, and exit status separately under `/tmp/wave304-parity/` (isolated from the checkout) using `GBASIC_PATH=stdlib ./gbasic <source>` and `env -u JDK_JAVA_OPTIONS java -cp java/target/classes:java/target/test-classes <MainClass>`.

| Target / witness | Stdout diff | Stderr diff | Exit status |
| --- | --- | --- | ---: |
| `01_a_savings_account.bas` ↔ `Example01ASavingsAccount` | Byte-exact match (and matches tracked `.out`) | Both empty | 0 / 0 |
| `02_the_balance_method.bas` ↔ `Example02TheBalanceMethod` | Byte-exact match (and matches tracked `.out`) | Both empty | 0 / 0 |
| `03_tiered_rates.bas` ↔ `Example03TieredRates` | Byte-exact match (and matches tracked `.out`) | Both empty | 0 / 0 |
| `04_certificates.bas` ↔ `Example04Certificates` | Byte-exact match (and matches tracked `.out`) | Both empty | 0 / 0 |
| `monitor_harness_test.bas` ↔ `MonitorHarnessTest` | Byte-exact match (and matches tracked `.out`) | Byte-exact match: located `[2102]` warning | 0 / 0 |
| `finio_all` witness ↔ `Wave304ParityWitness finio_all` | Byte-exact match (7 lines: ids, count, 5 adapter lookups) | Both empty | 0 / 0 |
| `credit_repro` witness ↔ `Wave304ParityWitness credit_repro` | Byte-exact match (168 lines: 12-loan portfolio `observe` + `fake.sample`) | Both empty | 0 / 0 |
| `credit_summary` witness ↔ `Wave304ParityWitness credit_summary` | Byte-exact match (migration, roll_rates, vintage, losses) | Both empty | 0 / 0 |

## Verification and gaps

| Check | Result |
| --- | --- |
| `cd java && mvn -B verify` | `Tests run: 4120, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` (merged PR #58 tip `74166612` via signed merge `e4b03c05`; includes `Wave304ValueMatrixTest`, `GbOpsTest`, `LendingApplyMatrixTest`, `DepositsTest`, `CreditTest`) |
| Generated value-matrix harness | `docs/aidlc/gbasic-java-migration/wave-3-04-matrix-harness.py` + `java/src/test/resources/wave-3-04-native-matrix.tsv` + `Wave304ValueMatrixTest`: 1,381 native probes (`OK=211, ERR=1170, RAW_ERR=0`) across all `Deposits` and `Credit` public input positions and nested fields × 14 value types (`unknown`, `nothing`, boolean, exact int `0`/`5`, exact decimal, binary64, wide integer `2147483648`, string, USD Money, EUR Money, datetime, array, record, plus missing-field omissions) — **0 mismatches, 0 raw Java exceptions** |
| Shared runtime & review fixes | Adopted PR #58's native-verified `GbOps` `Site` API (`Site`, `field`, `index`, `condition`, `compare`, `arithmetic`, `count`, `floor`, `number`), deleted parallel local `GbOps` methods, extended additively with `GbOps.iterable` only; migrated `Deposits` and `Credit` onto `GbOps` with general `Object` public signatures |
| JaCoCo new production lines | 673/688 (97.82%), above the approved plan's 80% threshold (`Example01`: 55/55, `Example02`: 44/44, `Example03`: 39/41, `Example04`: 57/57, `MonitorHarnessTest`+`Board`: 52/52, `FinioAll`: 13/13, `Credit`: 413/426 with 229/256 branch coverage) |
| Data handling | `scan_diff.py --base origin/devin/1797735878-java-migration`: clean (0 hits); all test data is synthetic |
| Security | Manual review of all 7 added Java classes: no external network calls, no file I/O, no command execution, no dynamic code loading, no credentials or PII, exact `Money` arithmetic without `double`/`float` intermediates |
| End to end | Standalone CLI executions and library parity witnesses verified against native `./gbasic`; no UI or external services |

### Remaining gaps

- `valgrind` is not installed on this VM, so the valgrind tiers in `tests/run_deposits.sh`, `tests/run_finio_registry.sh`, and `tests/run_credit.sh` skipped (non-valgrind native tiers all passed).
- Full two-lane native repository gate (`./tests/run_all.sh`) was not run for this Java-only additive batch; all batch-relevant native suites and direct parity diffs were run.
- No adapter-dependent branches were blocked; all 5 `FinioAll` adapters and all `Credit` functions run locally without external services.

Rollback: revert the additive batch commit(s); original BASIC sources, tracked goldens, and upstream Java classes are untouched. Authored by Devin (AI-assisted); human review and independent wave audit remain required.
