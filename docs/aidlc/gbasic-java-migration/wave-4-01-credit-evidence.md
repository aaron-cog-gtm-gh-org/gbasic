# Evidence: Wave 4-01 credit cookbook migration

## Scope and traceability

The six examples in `examples/credit_cookbook/` now have standalone Java 17
entry points in `org.gbasic.migration.examples.credit_cookbook`. They reuse
`Credit` and `Lending`; no BASIC source, golden, shared runtime, or build
configuration changed.

| Item | Value |
|---|---|
| Work item | `gbasic-java-migration`, Wave 4-01 child brief |
| Approved plan | [Migration plan](plan.md), approved by the requesting user on 2026-12-20 |
| Feature branch | `devin/java-migration-wave-4-01-credit-cookbook` |
| Integration base | `devin/1797735878-java-migration` at `4554ab36e2b69ed88a8d2261a26b5c929f7d6d53` |
| Risk | Medium: financial examples, with no change to production systems or upstream analytics |

## Rule-to-test mapping

| Behavior | Source-cited spec | Evidence in `CreditCookbookMigrationTest` |
|---|---|---|
| Status, payment stream, row output and L2 progression | [01](../../specs/01_the_status_table.md) | Golden; `terms`, `entry`, `ymd`, `two`, `fill` probes |
| MBA/OTS, cutoff dates and unsupported method | [02](../../specs/02_delinquency.md) | Golden, civil-date subprocesses, exact integer count kind; `due`, `method`, date/format probes |
| Migration, attrition, reconciliation, payoff and empty-date refusal | [03](../../specs/03_migration.md) | Golden; `empty_date`, entry and payoff probes, including payment-before-loop failure precedence |
| Roll-rate denominators, unknown and numeric fallback | [04](../../specs/04_roll_rates.md) | Golden; `pct` and `pct_twice` pin binary64 format and located warning 2112 deduplication |
| Vintage basis, missing ages and at-risk values | [05](../../specs/05_vintage.md) | Golden; `at_age`, `at_risk`, `payoff`, `missing_basis`, and malformed/empty series probes |
| Loss and recovery rows, charge-off count and refusals | [06](../../specs/06_losses.md) | Golden; `loss_rows` checks observable appended rows and order; missing balance and early recovery exercise structured refusals |

## Verification

Run from the checkout root unless otherwise indicated:

```sh
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make
./tests/run_credit_cookbook.sh
./tests/run_credit.sh
./tests/run_dates.sh
(cd java && mvn -B verify)
mkdir -p "$HOME/wave4-credit-parity"
bash docs/aidlc/gbasic-java-migration/wave-4-01-credit-parity.sh "$HOME/wave4-credit-parity"
python3 docs/aidlc/gbasic-java-migration/wave-4-01-credit-matrix.py --check "$HOME/wave4-credit-parity"
```

| Check | Observed result |
|---|---|
| Native build | `make` completed and produced `./gbasic` |
| Native credit cookbook | `run_credit_cookbook: PASS=18 SKIP=0` |
| Native credit analytics | `run_credit: 28 checks, 0 failed`; optional Valgrind tier skipped, not installed |
| Native date fixtures | UTC/New York/Kolkata credit recipe matched; all 3,006 pairs passed the Python date oracle; 2,000-call performance tier passed |
| Byte and exit-status parity | All six native and Java commands agreed on stdout, stderr and exit status; tracked stdout goldens matched, stderr was empty and status was 0. Delinquency also matched in America/New_York and Asia/Kolkata. |
| Native matrix | 2,100 cases, 1,532 with caught structured errors, four with nonempty warning stderr; 0 mismatches and 0 raw Java exceptions observed. |
| Cookbook JUnit | `Tests run: 2107, Failures: 0, Errors: 0, Skipped: 0` |
| Maven verify | `Tests run: 10887, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| JaCoCo line coverage | 398/407 (97.8%) across the six new source files |

The parity script uses `GBASIC_PATH=stdlib ./gbasic examples/credit_cookbook/<recipe>.bas`
and `env -u JDK_JAVA_OPTIONS java -cp java/target/classes <class>` (absolute
classpath from an isolated working directory). It keeps the two stdout,
stderr and status captures separately. No example produces file artifacts.
The Python generator derives test callers from line-preserving source copies
outside the checkout; omit `--check` to regenerate the tracked TSV. Errors
caught by the probes compare native code, path, line, column and message with
the Java structured fields. Warning stderr is compared byte for byte.

The org coverage gate reported that the repository has no
`.aidlc/config.yml`, so the gate did not apply. The coverage above is from
`java/target/site/jacoco/jacoco.xml`.

## Security and data handling

Snyk MCP and the Snyk, Semgrep and Gitleaks CLIs were unavailable. In manual
review, the ports added no network calls, credentials, dependencies, or
persistent writes; Money stays in the shared fixed-point runtime. Probes run
by argument array on local synthetic fixtures only. The org data-handling
diff scan reported
`data-handling scan: clean (base origin/devin/1797735878-java-migration)`.
No real account, card, borrower or transaction data was used. Design-system
and service-stack validation do not apply to these CLI examples.

## Remaining gaps and rollback

The matrix checks single-position substitutions and selected precedence
combinations for the listed probes; it does not exhaustively sweep every
field consumed inside the upstream `Credit` and `Lending` calls, or every
expression over their return values in the recipe reports. Positive billions-scale
lengths and event counts are intentionally omitted to avoid materializing
billions of entries. Structured diagnostic probes catch errors on both
sides, so their status is 0; nonzero exit and full uncaught stack rendering
are not covered by the matrix. Native out-of-range binary64 percentage
rounding was measured on x86-64 Ubuntu. No adapter branch was deferred.
Rollback: revert this batch; the original BASIC programs and existing
Java library implementations are unchanged.

AI disclosure: authored with Devin following the approved migration plan.
Human review and the wave parity audit are required before merge.
