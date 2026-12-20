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
| Native matrix | 6,143 cases: 2,100 recipe-helper probes, 4,029 upstream field probes, 14 uncaught subprocess probes. All matched with zero raw Java exceptions. |
| Cookbook JUnit | `Tests run: 6150, Failures: 0, Errors: 0, Skipped: 0` |
| Maven verify | `Tests run: 14930, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| JaCoCo line coverage | 398/407 (97.8%) across the six new source files |

The parity script uses `GBASIC_PATH=stdlib ./gbasic examples/credit_cookbook/<recipe>.bas`
and `env -u JDK_JAVA_OPTIONS java -cp java/target/classes <class>` (absolute
classpath from an isolated working directory). It keeps the two stdout,
stderr and status captures separately. No example produces file artifacts.
The Python generator derives test callers from line-preserving source copies
outside the checkout; omit `--check` to regenerate the tracked TSV. Errors
caught by the probes compare native code, path, line, column and message with
the Java structured fields. Warning stderr is compared byte for byte.

### Upstream call and input-field inventory

The original programs call seven `credit` verbs and three `lending` verbs.
They do not directly call `dates`; the matrix also probes `dates.between`
and `dates.days_between`, reached through the OTS bucket, vintage age, and
lending accrual. The original calls are listed under each source-cited
spec above. Input paths in the direct probes are:

| Call | Inputs and nested paths swept |
|---|---|
| `credit.bucket` | `unpaid`, both due date elements, `as_of`, `method` (OTS control; MBA standalone) |
| `credit.check` | `table`, both row elements and each row's `id`, `opened`, `as_of`, `status` |
| `credit.migration`, `credit.roll_rates` | Same table paths as `check`; `from_date`, `to_date` |
| `credit.vintage` | Same table paths as `check`; `spec`, `spec.bad`, bad-bucket element, `spec.basis`, `spec.cohort_by` |
| `credit.losses` | Same table paths as `check`, plus `balance` and `recovery` on both rows; nested `opened.year` and `opened.month` for record-based cohort labels; `spec`, `spec.cohort_by` |
| `credit.observe` | `book`, book row and `id`, `loan` with all loan fields below, `events` with both rows and event fields below; `dates_list` and both date elements; `method` |
| `lending.loan`, `lending.payment` | Spec/loan and its `principal`, `rate`, `term`, `opened`, `basis`, `waterfall`, `day_count`, `periods_per_year`. Payment reads only a subset; the rest are swept to check that unused fields do not affect it. |
| `lending.payoff` | Same loan fields, plus `events`, both event rows, each with `on`, `kind`, `amount`; `as_of`. Fee and rate-change amounts are also swept separately. |
| `dates.between`, `dates.days_between` | `a`, `b`; `unit` for `between` |

The generator recursively enumerates container and leaf paths, replaces
each one with the typed probes (including missing record keys, values on
both sides of the three wide-number boundaries, and USD 2,500,000,000.12),
and adds multi-field failure-order controls. Four isolated outputs are
used for uncaught cases: stdout, full default stderr including the frames,
exit status, and structured diagnostics from a separate native
`--json-diagnostics` invocation and the Java exception fields. The Java
child runs the same `Recipe.run` error renderer as the standalone examples.
Two subprocess cases also assert an intermediate library trace line:
`lending` on a finance error and `credit` on a lending error.

The large-Money fixtures include real observation rows, loan records,
payoff quotes and loss amounts, not just rejection tests. The wide
`credit.observe` term probe retains all other loan fields: the positive
rate makes the native payment overflow before schedule row allocation,
so the matrix checks the resulting finance error without creating a
billions-length array.

The org coverage gate reported that the repository has no
`.aidlc/config.yml`, so the gate did not apply. The coverage above is from
`java/target/site/jacoco/jacoco.xml`.

## Security and data handling

Snyk MCP and the Snyk, Semgrep and Gitleaks CLIs were unavailable. In manual
review, the ports added no network calls, credentials, dependencies, or
persistent writes; Money stays in the shared fixed-point runtime. Probes run
by argument array on local synthetic fixtures only. The org data-handling
diff scan against `origin/devin/1797735878-java-migration` reported two
false positives: the same synthetic `2^63 + 1` numeric boundary literal in
the Python fixture generator and the Java probe decoder matches the
scanner's card-number heuristic. No real account, card, borrower or
transaction data was used. Design-system
and service-stack validation do not apply to these CLI examples.

## Remaining gaps and rollback

The field sweeps use one substitution at a time plus selected multi-field
precedence cases, not the full Cartesian product. Recipe helpers that
physically produce one element per requested count are not run for billions
of iterations; billion-scale monetary values are exercised separately as
successful results. The uncaught cases compare the complete stderr of the
default CLI, not the optional `--full-trace` mode. Native out-of-range
binary64 percentage rounding was measured on x86-64 Ubuntu. No adapter
branch was deferred.
Rollback: revert this batch; the original BASIC programs and existing
Java library implementations are unchanged.

AI disclosure: authored with Devin following the approved migration plan.
Human review and the wave parity audit are required before merge.
