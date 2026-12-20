# Evidence: gbasic-java-migration — Wave 0 numbers and display

## Summary

Migrated seven numeric, display, and money examples to standalone Java 17, with source-cited specifications, byte-exact stdout comparisons, and branch tests. The Java ports reuse the shared number, money, and print types and add focused bitwise, conversion, and currency-catalog support. The original gBASIC sources and goldens are unchanged.

## Traceability

| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket) |
| Plan | [`docs/aidlc/gbasic-java-migration/plan.md`](plan.md), approved by the requesting user on 2026-12-20 |
| Plan changes after approval | See [Plan changes](plan.md#plan-changes); no batch-specific scope changes |
| Branch / tested implementation commit | `devin/java-migration-wave-0-11-numbers-display` / `a2e1d08c72f1eb2be252ee98f4356ad74e9b32c9` |
| Risk rating | High (approved migration plan); this batch is limited to standalone examples |

## Acceptance criteria

| Criterion | Evidence |
|---|---|
| Convert the seven assigned programs without an interpreter dependency | Standalone JVM journeys J1–J7 below, launched from outside the repository |
| Document source behavior and preserve stdout without rebaselining | Seven per-program specs under `docs/specs/`; the seven `V01` cases in `NumbersDisplayParityTest` and `MoneyCookbookNumbersParityTest` use the unchanged tracked goldens |
| Preserve exact arithmetic, display, and refusals | The seven `V02` cases exercise conversion and numeric boundaries, unsigned operations, currency mismatches and registration, authored money precision, guard digits, and checked overflow |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | Pass: 21 run, 0 failures, 0 errors, 0 skipped | `mvn -B verify` with an external Maven Central mirror settings file; see below |
| Changed-line coverage | 96.4% (298/309 new production lines; plan minimum 80%) | JaCoCo; the AIDLC hook does not apply without `.aidlc/config.yml` |
| Security scan | Not run: no supported scanner available | Manual review of the batch diff; no automated finding count claimed |
| Data-handling scan | Five false positives | All five are synthetic USD overflow-boundary amounts, not card numbers |
| Design system / accessibility | Not applicable | No UI changes |
| End-to-end (local) | 7/7 standalone Java journeys passed | Exit 0, empty stderr, and byte-exact stdout against the unchanged golden for each |
| Native gBASIC rerun | Blocked | Native build failed with `fatal error: pcre2.h: No such file or directory`; checked-in goldens were used |

## Coverage

Output of `python3 <AIDLC plugin root>/hooks/coverage_gate.py check . --markdown`:

```text
. has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

JaCoCo's `java/target/site/jacoco/jacoco.xml` reports 298 covered of 309 executable lines across the ten new production Java files (96.4%). All production changes are new files, so this count covers the batch's changed executable lines.

Maven Central's default endpoint returned HTTP 429. The successful command, from `java/`, used the Google-hosted Maven Central mirror with an isolated local cache; repository build settings and dependency versions were unchanged:

```sh
mvn -s "$HOME/gbasic-wave-0-11-maven-settings.xml" -Dmaven.wagon.http.retryHandler.count=1 -C -B verify
```

```text
[INFO] Tests run: 21, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Security

| Scanner | Version | Critical | High | Medium | Low |
|---|---|---|---|---|---|
| Automated scan not run; Snyk MCP, Snyk CLI, Semgrep, and Gitleaks were unavailable | — | Not measured | Not measured | Not measured | Not measured |

Manual review: the entry points use fixed example inputs and write only to stdout on the fixture path. No dependencies, network calls, process execution, authentication, or storage were added. Compound conversion reads typed scalar and container values, not serialized Java objects. Money amounts retain the shared checked fixed-point representation and explicit rounding.

## Data handling

The programs and tests use authored demonstration values, including synthetic amounts and public ISO currency codes. No customer or production data, credentials, account records, or telemetry are processed or stored. No masking was needed in the examples.

Output of `python3 <data-handling skill directory>/scan_diff.py . --base origin/devin/1797735878-java-migration` on the implementation diff:

```text
data-handling scan: 5 finding(s) (base origin/devin/1797735878-java-migration)
  docs/specs/03_arithmetic_keeps_the_cents.md:32  card number  92*******6854
  docs/specs/03_arithmetic_keeps_the_cents.md:43  card number  92*******6854
  java/src/main/java/org/gbasic/migration/examples/money_cookbook/Example03ArithmeticKeepsTheCents.java:35  card number  92*******6854
  java/src/test/java/org/gbasic/migration/examples/money_cookbook/MoneyCookbookNumbersParityTest.java:74  card number  92*******6854
  java/src/test/java/org/gbasic/migration/examples/money_cookbook/MoneyCookbookNumbersParityTest.java:75  card number  92*******6854
replace each value with synthetic data, or record why it is a false positive in the evidence pack.
```

The recipe ceiling at source line 39 and the values around the signed 64-bit micro-unit limit share the same integer-dollar part. The scanner matched that part as if it were a card number. All five matches are false positives in the source-derived amount, its spec, or a boundary test.

## End-to-end validation

| Component | SHA | How it ran |
|---|---|---|
| Seven standalone Java entry points | `a2e1d08c72f1eb2be252ee98f4356ad74e9b32c9` | Compiled with `javac --release 17`; each ran in its own JVM from the home directory with an unused argument, no interpreter, and no services or substitutes |

| Journey | Steps | Result |
|---|---|---|
| J1 | Run `ArithmeticNumberModifierTest`; compare against `arithmetic_number_modifier_test.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J2 | Run `BitwiseTest`; compare against `bitwise_test.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J3 | Run `ConversionBuiltinTest`; compare against `conversion_builtin_test.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J4 | Run `HexLiteralTest`; compare against `hex_literal_test.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J5 | Run `Example01ExactByConstruction`; compare against `01_exact_by_construction.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J6 | Run `Example02Currencies`; compare against `02_currencies.out` | Pass: exit 0, empty stderr, byte-exact stdout |
| J7 | Run `Example03ArithmeticKeepsTheCents`; compare against `03_arithmetic_keeps_the_cents.out` | Pass: exit 0, empty stderr, byte-exact stdout |

Recording: Not applicable; these are CLI programs, checked with process exit status and captured output.

## Risk and rollback

The main risk is a mismatch in numeric kind, rounding, or output formatting. Unchanged goldens and source-derived branch vectors cover the behavior used by these seven examples; the added conversion support is not a claim of coverage for the whole interpreter. Currency lookup uses the committed gBASIC ISO snapshot instead of depending on the JVM vendor's currency table. Revert the additive wave implementation and its evidence commit to roll back; no data migration or interpreter change is required.

## AI disclosure

This change was authored by Devin (AI) following the AIDLC workflow. The requesting user approved the plan before implementation. Human code review is required before merge.
