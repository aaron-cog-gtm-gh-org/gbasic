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
| Build and tests | `cd java && mvn -B verify`: `Tests run: 833, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| Coverage | JaCoCo new main-code files: 1,808 of 1,972 executable lines (91.7%). Coverage gate: no `.aidlc/config.yml`; gate does not apply |
| Data handling | Enterprise diff scan: `data-handling scan: clean`. Added tests reuse existing public SEC fixtures and synthetic ARI/Fake fixtures; no new fixtures or credentials |
| Security | Manual scope review: no dependencies, services, process dispatch in production, or credentials added. Snyk, Semgrep and Gitleaks were unavailable in the loaded environment; no automated security scan result |
| Design/accessibility | Not applicable: no UI changes |

The native `run_ari.sh` trace tier reports 41 checks, 0 mismatches. `run_ari_advisor.sh` skipped because this native build has no webclient. No production services or external state were involved.

## Known parity limits

The libraries have no direct executables; native library suites and Java source-derived tests sample observable behavior rather than proving byte-for-byte parity across every caller. Java finance uses BigDecimal instead of reproducing all native binary rounding; raw unrounded results near rounding boundaries were not exhaustively compared. Fake retains native binary seed encoding only as PRNG input; generated amounts use decimal arithmetic. Forensics uses the shared native-style number types, but exact-overflow warning text/location is not parity-complete. ARI discovery relies on the existing ARI Java engine and Java regex; not every native report, malformed input, or diagnostic was compared.
