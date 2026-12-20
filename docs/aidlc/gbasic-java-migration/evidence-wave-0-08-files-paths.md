# Evidence: gbasic-java-migration — Wave 0 filesystem examples

## Summary

Ports six filesystem examples to standalone Java 17. The programs use relative fixture paths, reuse `GbPrint` for scalar output, and share the new `GbFiles` NIO adapter. The original programs, tracked goldens, and build configuration are unchanged.

## Traceability

| Item | Value |
|---|---|
| Plan | [gbasic-java-migration](plan.md), approved by requesting user on 2026-12-20 |
| Batch | `wave-0-08-files-paths` in [batches.json](../../../.migration/batches.json) |
| Base → branch | `devin/1797735878-java-migration` → `devin/java-migration-wave-0-08-files-paths` |
| Implementation | `cafba42b96cca31e7343445170d2ba209f127ba8` |
| Plan changes | None; this is one batch, not completion of the wave-wide plan |
| Risk | Filesystem writes/deletes; restricted to the source examples' named paths |

## Acceptance criteria

All vector IDs below map to `FileExamplesParityTest` methods with the corresponding lower-camel-case prefix.

| Basic source | Deep spec | Rule / vector coverage | Stdout oracle |
|---|---|---|---|
| [dir_test.gb](../../../examples/dir_test.gb) | [Spec](../../specs/dir_test.md) | DIR-R01–R02 / DIR-V01–V03 | Native controlled listing; no tracked golden |
| [directory_management_test.gb](../../../examples/directory_management_test.gb) | [Spec](../../specs/directory_management_test.md) | DM-R01–R03 / DM-V01–V03 | Tracked golden, byte-exact |
| [file_counts_test.bas](../../../examples/file_counts_test.bas) | [Spec](../../specs/file_counts_test.md) | FC-R01–R06 / FC-V01–V03 | Tracked golden, byte-exact |
| [file_management_test.gb](../../../examples/file_management_test.gb) | [Spec](../../specs/file_management_test.md) | FM-R01–R06 / FM-V01–V04 | Tracked golden, byte-exact |
| [file_overwrite_test.gb](../../../examples/file_overwrite_test.gb) | [Spec](../../specs/file_overwrite_test.md) | FO-R01–R05 / FO-V01–V04 | Tracked golden, byte-exact |
| [file_test.gb](../../../examples/file_test.gb) | [Spec](../../specs/file_test.md) | FT-R01–R02 / FT-V01–V03 | Tracked golden, byte-exact |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration | 30 passed, 0 failed/errors/skipped | `cd java && mvn -B verify` → `BUILD SUCCESS` (20 program parity tests, 3 filesystem adapter tests, 7 existing tests) |
| Changed executable lines | 211/259 (81.5%); minimum 80% | JaCoCo XML counted for the seven new production sources against the migration base. The AIDLC CLI reports that there is no `.aidlc/config.yml`, so its configured gate does not apply. |
| Security scan | 0 findings | Semgrep 1.190.0, `p/owasp-top-ten` and `p/secrets`; 99 applicable rules on seven changed production Java files |
| Data-handling diff scan | Clean | `scan_diff.py <repo> --base origin/devin/1797735878-java-migration` |
| End-to-end (local) | 20/20 journeys matched native gBASIC | Built the interpreter with `make -j4`; compared isolated CLI runs as described below |
| Design system / accessibility | Not applicable | No UI |

## Security and data handling

The CLI accepts no file paths from arguments, creates no listeners or subprocesses, uses no customer data, and adds no dependencies. Tests use only synthetic data and isolated temporary directories. The programs retain source filesystem semantics, including link following for reads/writes and nonrecursive deletion; the injected working directory is **not** a sandbox. Use disposable/trusted working directories for these file-mutating examples. Gitleaks and Snyk were not present; Semgrep included its secrets rules.

## End-to-end validation

Native reference: base `1468b3d1`, built locally. Target: Java jar from the implementation commit, invoked with `java -cp java/target/gbasic-java-1.0-SNAPSHOT.jar org.gbasic.migration.examples.<Class>` using an absolute jar path from each disposable working directory. No service, credentials, or interpreter is required by the Java programs.

| Journey | Variants matched |
|---|---|
| DirTest | Populated (hidden, nested, Unicode), empty, missing |
| DirectoryManagementTest | Clean, preexisting nonempty target, missing parent |
| FileCountsTest | Clean, stale content, missing parent |
| FileManagementTest | Clean, stale/extra entries, missing parent, nonempty stale source |
| FileOverwriteTest | Clean, stale content, missing parent, nonempty target |
| FileTest | Clean, stale content, missing parent |

Each run compared stdout bytes, exit code, stderr, and resulting file names, types, symlink targets and regular-file bytes. Comparison normalized only the repository prefix in native diagnostics; the JVM blueprint's launcher options were unset for these subprocesses to omit its environment banner. No video is applicable for a headless CLI. No different OS or cross-filesystem move fallback was exercised. The later independent wave audit is not part of this batch.

## Risk and rollback

Revert the additive batch commits to remove the ports, tests and docs. No existing interpreter/example, external state or configuration is replaced; only `FileTest` intentionally keeps its generated text file after normal execution.

## AI disclosure

Devin authored this change under the approved AIDLC plan. Human review is required before merge.
