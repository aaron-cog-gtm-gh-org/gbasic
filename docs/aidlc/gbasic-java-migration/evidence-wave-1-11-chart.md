# Evidence: gbasic-java-migration — Wave 1 chart and fixture drivers

## Summary

Batch `wave-1-11-chart` ports eight gBASIC examples to standalone Java 17.
The ports reuse the existing Chart, ClauseProbe, Crypto, Filetree, and Persist
APIs. No original sources, goldens, shared runtime classes, or dependencies
change. The package-local `PersistExampleIo` helper attaches native library
locations to filesystem failures.

## Traceability

| Item | Value |
|---|---|
| Plan | [gbasic-java-migration](plan.md), approved December 20, 2026 |
| Batch | `wave-1-11-chart` in [batches.json](../../../.migration/batches.json) |
| Base → branch | `devin/1797735878-java-migration` → `devin/java-migration-wave-1-11-chart` |
| Plan changes | None; this is one batch of Wave 1 |

All methods are in [Wave11ChartParityTest](../../../java/src/test/java/org/gbasic/migration/examples/Wave11ChartParityTest.java).
Vector IDs are local to the linked specs.

| Source and spec | Target | Source vectors and tests |
|---|---|---|
| [chart_bar_test.bas](../../../examples/chart_bar_test.bas) · [spec](../../specs/chart_bar_test.md) | `ChartBarTest` | V01–V05: `chartBarV01ThroughV05` |
| [chart_extra_test.bas](../../../examples/chart_extra_test.bas) · [spec](../../specs/chart_extra_test.md) | `ChartExtraTest` | V01–V04: `chartExtraV01ThroughV04` |
| [chart_test.bas](../../../examples/chart_test.bas) · [spec](../../specs/chart_test.md) | `ChartTest` | V01–V04: `chartV01ThroughV04` |
| [clause_recognition_test.bas](../../../examples/clause_recognition_test.bas) · [spec](../../specs/clause_recognition_test.md) | `ClauseRecognitionTest` | V01–V09: `clauseV01ThroughV09`; false comparisons: `clauseV01FalseComparisons` |
| [crypto_compose_test.bas](../../../examples/crypto_compose_test.bas) · [spec](../../specs/crypto_compose_test.md) | `CryptoComposeTest` | V01–V07: `composeV01ThroughV07`; expiry boundary: `composeV06ExpiryAtAndAfterBoundary` |
| [crypto_json_hostile_test.bas](../../../examples/crypto_json_hostile_test.bas) · [spec](../../specs/crypto_json_hostile_test.md) | `CryptoJsonHostileTest` | V01–V03: `hostileV01ThroughV03`; rejection-harness control: `hostileV01UnexpectedAcceptanceIsCountedAndPrinted` |
| [filetree_test.bas](../../../examples/filetree_test.bas) · [spec](../../specs/filetree_test.md) | `FiletreeTest` | V01–V04: `filetreeV01ThroughV04`; filesystem refusal: `filetreeSetupFailureHasNoListing` |
| [persist_store_test.bas](../../../examples/persist_store_test.bas) · [spec](../../specs/persist_store_test.md) | `PersistStoreTest` | V01–V10: `persistV01V04V05StatusAndRetention`, `persistV02SetupDefaultsAndUnknownMode`, `persistV06V07ReadsDialectButWritesStrictJson`, `persistV08Roundtrip`, `persistV09V10LargeStore`; additional warning and I/O refusal tests |

## Validation

| Check | Observed result |
|---|---|
| `cd java && mvn -B verify` | `Tests run: 831, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. Includes 21 batch tests. |
| Changed production lines | JaCoCo XML: 317/330 executable lines (96.1%). The AIDLC CLI reports that the configured gate does not apply because the repo has no `.aidlc/config.yml`. |
| Native `make -j4` | Built gBASIC with libcrypto. |
| Native `tests/run_chart.sh` | Three goldens, coordinate oracle, determinism, and ordinal-axis tier passed. XML structure and Valgrind tiers skipped (dependencies absent). |
| Native `tests/run_crypto.sh` | Passed, including both migrated fixture goldens. |
| Native `tests/run_persist.sh` | `PASS persist_status`, `PASS persist_dialect`, `PASS persist_roundtrip`, `PASS persist_speed`. |
| Semgrep 1.190.0 | `p/owasp-top-ten` and `p/secrets`: 99 rules on 10 Java files; 0 findings. |
| Data-handling diff scan | `data-handling scan: clean (base origin/devin/1797735878-java-migration)`. |
| Local CLI parity | 17 comparisons matched byte-for-byte on stdout and stderr, and matched exit status. |
| Design system / accessibility | Not applicable: no UI. SVG is stdout text; bytes were compared, not visually inspected. |

## Local CLI journeys

Native: `GBASIC_PATH=stdlib ./gbasic examples/<name>.bas [args]`.
Target: `java -cp java/target/classes org.gbasic.migration.examples.<Class> [args]`.
The JVM launcher environment banner was disabled with `env -u JDK_JAVA_OPTIONS`;
no output was normalized. No services were needed.

- All seven same-stem-golden programs matched the unchanged tracked goldens,
  including all SVG output, and returned 0 with empty stderr.
- PersistStore has no same-stem golden. All four modes match the unchanged
  `tests/persist/*.out` fixtures, the five normal journeys (including unknown
  mode) match native output/status, and their directory entries and file bytes
  match. The timing test uses a fixed clock in Java and the native suite checks
  the live-clock five-second bound.
- The preseeded BOM journey matched warning [2132] and exit 0. Four filesystem
  failure journeys matched native diagnostics and exit 1: blocked root, direct
  write onto a directory, scratch path occupied by a directory, and replacement
  of a directory with a file.

## Security and data handling

The crypto demos use only checked-in synthetic fixtures, the upstream Crypto
API, and no credential provisioning. The examples retain native file write
semantics, not sandboxing. Use disposable, trusted fixture directories;
Filetree writes to the same fixed path as the original. No external services,
real customer data, or dependencies are added. Filesystem parity was checked on
Linux; other OSes were not exercised.

## Rollback and disclosure

Revert the additive batch commit to remove the Java examples, tests, and specs.
Devin authored the batch under the approved AIDLC plan. The lead agent owns PR
creation and independent review.
