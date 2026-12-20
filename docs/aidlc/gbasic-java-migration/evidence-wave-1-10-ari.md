# Evidence: gbasic-java-migration — wave-1-10-ari

## Summary and traceability

This batch ports four ARI/Company Facts examples and four offline libraries to standalone Java 17. It adds eight source-cited docs under `docs/specs/` and one additive runtime helper, `GbDecimalMath`. Existing runtime files, BASIC sources and native goldens are unchanged. The approved plan is `docs/aidlc/gbasic-java-migration/plan.md`; no plan changes. Branch `devin/java-migration-wave-1-10-ari`; base `devin/1797735878-java-migration` (`0d3206c3`). Risk: medium (financial math, report inference).

| Source | Java verification | Native verification |
|---|---|---|
| `examples/ari_delinquency_test.bas` | `AriFundamentalsExamplesTest`: golden, date directive, missing fixture | Byte-identical stdout and stderr (empty); both exit 0 |
| `examples/ari_teller_test.bas` | `AriFundamentalsExamplesTest`: golden, unrecognized report, missing fixture | Byte-identical stdout and stderr (empty); both exit 0 |
| `examples/fundamentals_derived_test.bas` | `AriFundamentalsExamplesTest`: golden, annual selection, rounding, missing fixture | Byte-identical stdout and stderr (empty); both exit 0 |
| `examples/fundamentals_series_test.bas` | `AriFundamentalsExamplesTest`: golden, annual selection, missing fixture | Byte-identical stdout and stderr (empty); both exit 0 |
| `stdlib/ari_discover.bas` | `AriDiscoverTest`: byte and codepoint offsets, ambiguity, pagination, corpus, sections, decisions, holdout and variant split; no standalone golden | `run_ari_discover.sh`: 192 checks, 0 mismatches; all cases passed, Valgrind unavailable |
| `stdlib/finance.bas` | `FinanceTest`: solver and money branches, exact IRR warning stderr, schedule and depreciation; no standalone golden | `run_finance_cookbook.sh`: PASS=27 SKIP=0. Native warning probe exits 0, prints root 1 and emits the exact [2100] diagnostic asserted in Java |
| `stdlib/fake.bas` | `FakeTest`: native seed sample, money display, business dates, invoices, all planting strategies, portfolio; no standalone golden | `run_fake.sh`: 33 checks, 0 mismatches; `run_fake_plant.sh`: 46 checks, 0 mismatches, both stderr empty |
| `stdlib/forensics.bas` | `ForensicsTest`: native score fixture values, absent ingredients, flags and clustering; no standalone golden | Five supplying examples (Beneish, distress, events, flags, scores) match their tracked stdout, emit no stderr, and all exit 0 |

The four Java command-line journeys ran directly with `java -cp java/target/classes`, offline, without invoking BASIC. Their native controls used `make` and `GBASIC_PATH=stdlib ./gbasic examples/<name>.bas`; comparison used `cmp -s` for each stream. The missing-fixture Java subprocess tests check status 1, no stdout, and located stderr without a stack trace.

## Verification

| Check | Observed result |
|---|---|
| Build and tests | `cd java && mvn -B verify`: `Tests run: 838, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| Coverage | JaCoCo new main-code files: 1,877 of 2,039 executable lines (92.1%). Coverage gate: no `.aidlc/config.yml`; gate does not apply |
| Data handling | Enterprise diff scan: `data-handling scan: clean`. Added tests reuse existing public SEC fixtures and synthetic ARI/Fake fixtures; no new fixtures or credentials |
| Security | Manual scope review: no dependencies, services, process dispatch in production, or credentials added. Snyk, Semgrep and Gitleaks were unavailable in the loaded environment; no automated security scan result |
| Design/accessibility | Not applicable: no UI changes |

The native `run_ari.sh` trace tier reports 41 checks, 0 mismatches. `run_ari_advisor.sh` skipped because this native build has no webclient. No production services or external state were involved.

## Known parity limits

The libraries have no direct executables; native library suites and Java source-derived tests sample observable behavior rather than proving byte-for-byte parity across every caller. Fake retains native binary seed encoding only as PRNG input; generated amounts use decimal arithmetic. ARI discovery still uses Java regex; other malformed patterns and diagnostics were not compared exhaustively.

### PR #43 review probes

After `make`, the native probe (`GBASIC_PATH=stdlib ./gbasic`) and equivalent Java probe both exited 0. Stderr matched byte-for-byte. The only stdout difference was the intentional below-tie Finance result.

| Probe | Native vs Java |
|---|---|
| Forensics `mscore`, maximum signed 64-bit DSRI, other seven indices zero | Both returned `8.485502273906394e+18` and emitted `warning: this product of two exact numbers does not fit a whole number the runtime can hold, so the answer is approximate from here on at stdlib/forensics.bas:459:39 [2112]`. |
| Finance `fv` at `0.49999999999999999`, `0.5`, `0.50000000000000001` | Native returned `-0.000002` for all three rates; Java returned `-0.000001`, `-0.000002`, `-0.000002`. Java intentionally retains exact decimal Money rounding; see [the Finance spec](../../specs/finance.md). |
| ARI discovery with two sources, exact `holdout = 1.99999999999999999` | Both returned `ok=true`, with one training source and one held source. |
| ARI discovery validation with `starts(/[a-/)` | Both returned `regex: missing terminating ] for character class, at character 4 of the pattern` in each source's failure record. |

### PR #43 re-review probes

Native and Java exited 0 with byte-identical stdout and empty stderr across 28 probe output lines. Both report 69% for exact `minimum_support = 0.69999999999999999` and 14% for exact `minimum_family_share = 0.14999999999999999`. Java compares observed counts with exact thresholds by cross-multiplication; a threshold strictly above one-half now excludes a one-of-two share, even when that threshold would round to one-half in binary.

The probes covered both sources' failure records for unclosed groups and classes, dangling quantifiers, bad escapes, unmatched closing parentheses, and invalid ranges. Supplementary Unicode characters before a syntax error verified the reported positions count code points. This translates Java compilation failures; it does not make Java's accepted regex syntax identical to PCRE2's.
