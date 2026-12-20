# Evidence: gbasic-java-migration — wave-1-01-accounting-cookbook

## Summary and traceability

The four Wave 1 accounting cookbook programs now run as standalone Java 17
entry points. They reuse the existing `Accounting`, `Money`, `GbDateTime`
and `GbPrint` classes. No runtime, dependencies, original sources, or goldens changed.

- Batch: `wave-1-01-accounting-cookbook` in [the batch inventory](../../../.migration/batches.json).
- Approved plan: [gbasic-java-migration](plan.md); no plan changes.
- Base: `devin/1797735878-java-migration` (`0d3206c3`).
- Branch: `devin/java-migration-wave-1-01-accounting-cookbook`.

## Source rules and tests

All methods are in `AccountingCookbookTest`. Each golden case also launches
a separate JVM in `nativeStatusAndStderrForV01`.

| Source | Java entry point | Spec and rules | Source-derived tests |
| --- | --- | --- | --- |
| [01_first_entries.bas](../../../examples/accounting_cookbook/01_first_entries.bas) | `Example01FirstEntries` | [01-R01–R03](../../specs/01_first_entries.md) | `recipe01V01Golden`, `recipe01V02PostReturnsNewLedgerAndRefusalDoesNotPost` |
| [02_a_month_of_business.bas](../../../examples/accounting_cookbook/02_a_month_of_business.bas) | `Example02AMonthOfBusiness` | [02-R01–R06](../../specs/02_a_month_of_business.md) | `recipe02V01Golden`, `recipe02V02IncludesEndOfMonthAndOmitsItWithEarlierCutoff` |
| [03_closing_the_year.bas](../../../examples/accounting_cookbook/03_closing_the_year.bas) | `Example03ClosingTheYear` | [03-R01–R06](../../specs/03_closing_the_year.md) | `recipe03V01Golden`, `recipe03V02CloseTransfersEarningsAndSealsOnlyThroughMonthEnd` |
| [04_what_gets_refused.bas](../../../examples/accounting_cookbook/04_what_gets_refused.bas) | `Example04WhatGetsRefused` | [04-R01–R08](../../specs/04_what_gets_refused.md) | `recipe04V01Golden`, `recipe04V02EachInvalidInputRefusesAndTheControlSucceeds` |

## Verification

| Check | Result |
| --- | --- |
| `cd java && mvn -B verify` | `BUILD SUCCESS`; `Tests run: 822, Failures: 0, Errors: 0, Skipped: 0` (including 12 cookbook tests). |
| JaCoCo line coverage | 148/155 (95.5%) executable lines across the four new classes. The AIDLC coverage gate does not apply: no `.aidlc/config.yml`. |
| Native build | `make` completed. |
| `./tests/run_accounting_cookbook.sh` | `run_accounting_cookbook: PASS=12 SKIP=0`. |
| `./tests/run_accounting.sh` | `run_accounting: 23 checks, 0 failed`; Valgrind tier skipped because Valgrind is not installed. |
| Security | Semgrep 1.190.0 (OWASP Top Ten, secrets and Java packs): `Ran 99 rules on 4 files: 0 findings.` The test file was excluded by Semgrep ignore rules and reviewed manually. No new dependencies. |
| Data handling | AIDLC diff scan clean against the migration base. All amounts and account codes are synthetic source fixtures; no customer data, persistence, or network use. |
| Design system/accessibility | Not applicable: command-line programs only. |

## End-to-end parity

Ran each original after building the native interpreter using
`GBASIC_PATH=stdlib ./gbasic examples/accounting_cookbook/<source>.bas`.
Ran each Java class using `java -cp <repo>/java/target/classes
org.gbasic.migration.examples.accounting_cookbook.<class>` from a separate
working directory without source fixtures or an interpreter. Direct diffs of
captured stdout, stderr and process status found no differences. The JVM
subprocess did not inherit launcher-option environment variables that would
print VM notices unrelated to the recipes.

| Recipe | Stdout bytes matched | Stderr bytes matched | Native and Java status |
| --- | ---: | ---: | ---: |
| First entries | 172 | 0 | 0 |
| A month of business | 362 | 0 | 0 |
| Closing the year | 413 | 0 | 0 |
| What gets refused | 554 | 0 | 0 |

No services or other infrastructure are needed. There is no recording:
the test surfaces are process output and status only.

## Risk, rollback and disclosure

The change adds four standalone entry points without changing shared code.
Amounts go directly from decimal text to fixed-point Money through
`BigDecimal`; the recipes open no files, read no input, and use no external
services. Native refusal text is preserved without printing Java exception
traces on the exercised paths. Revert the batch commit to roll back.
Independent parity audit is left to the integration lead.

Devin authored this change under the approved plan; human review is required
before merge.
