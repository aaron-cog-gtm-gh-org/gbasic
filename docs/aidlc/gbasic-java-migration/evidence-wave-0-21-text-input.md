# Evidence: gBASIC Java migration — wave 0 text input

## Summary

Port six standalone examples for text processing and UTF-8 behavior. Add
source-cited specs, byte-exact goldens, and boundary tests without changing the
original programs, fixtures, or Maven dependencies.

## Traceability

| Item | Value |
| --- | --- |
| Batch | `wave-0-21-text-input` in [batches.json](../../../.migration/batches.json) |
| Plan | [Approved migration plan](plan.md), requesting user, 2026-12-20 |
| Plan changes | None; the batch is one increment of plan task 3 |
| Base | `devin/1797735878-java-migration`, `1468b3d1714c824f5ce20937d0008110b2777cee` |
| Branch / implementation commit | `devin/java-migration-wave-0-21-text-input`, `8e6f39b292c1ff817a18605be38ee6e2a712d968` |

## Acceptance criteria

All tests below are in `TextInputParityTest`. The standalone check also runs
each Java class from the packaged JAR, with no source or interpreter dependency.

| Program / spec | Golden rules / test | Additional vectors |
| --- | --- | --- |
| [string_modifier_pipeline_test](../../specs/string_modifier_pipeline_test.md) | R01–R04: `stringModifierPipelineTestGolden` | `pipelineBoundaries` |
| [string_test](../../specs/string_test.md) | R01–R03: `stringTestGolden` | Fixed literals only |
| [unicode_bytes_test](../../specs/unicode_bytes_test.md) | R01–R06: `unicodeBytesTestGolden` | `byteBoundaries`, `nulCodec` |
| [unicode_case_test](../../specs/unicode_case_test.md) | R01–R06: `unicodeCaseTestGolden` | `caseMappingBoundaries` |
| [unicode_chars_test](../../specs/unicode_chars_test.md) | R01–R07: `unicodeCharsTestGolden` | `codePointBoundaries` |
| [utf8_bom_test](../../specs/utf8_bom_test.md) | R01–R02: `utf8BomTestGolden` | `originalFixtureBeginsWithBom` |

## Verification results

| Check | Result | Detail |
| --- | --- | --- |
| Unit and integration | 19 tests, 0 failures, 0 errors, 0 skipped | `cd java && mvn -B verify`; 12 tests exercise this batch |
| Changed executable line coverage | 205/214 (95.8%), minimum 80% | JaCoCo XML, measured over added main classes; `GbPrint` only changes method visibility |
| Security scan | 0 findings | Semgrep 1.131.0, `p/owasp-top-ten` and `p/secrets`: 99 rules / 11 changed production targets. Gitleaks 8.24.3: no leaks in the implementation commit |
| Data handling | Clean | `data-handling/scan_diff.py` against the migration base |
| Standalone parity | 6/6 | Exact stdout bytes, empty stderr and exit 0 in all six independent JVM runs |
| Native source parity | 6/6 | Original `gbasic` executions: exact stdout bytes, empty stderr and exit 0 |
| Design system / accessibility | Not applicable | CLI examples have no UI |

The AIDLC coverage command reported that no `.aidlc/config.yml` exists;
the percentage above comes from the JaCoCo report. All case mappings and
property ranges in the packaged resource were compared entry-for-entry with
`src/unicode_case.h`. Input data is limited to fixed demo strings and
Unicode data; the examples read no user data, start no external process and
make no network requests. The packaged classpath resource is read-only.

For the standalone check, the Java working directory was outside the repository;
the command was `java -cp <jar> org.gbasic.migration.examples.<Class>`. Each
run used empty stdin and compared stdout with its original `.out` fixture. No
browser recording applies. Maven Central returned HTTP 429 during dependency
fetches, so Maven used a user-local Central mirror, with no project configuration
change. Independent wave parity audit is not part of the implementation batch.

The repository's full native push gate did not pass: lane 1 failed in
`run_intake` because this VM's native build left out libcrypto. The native
build has OpenSSL development files installed but lacks `pkg-config`, which
the Makefile uses to enable them. Lane 2 was not run. The native interpreter,
test, and library sources involved are unchanged from the migration base.

## Risk and rollback

`GbText` implements the string and byte operations used here, not the full
gBASIC value codec. `GbUnicodeCase` uses the source's licensed Unicode 16.0.0
tables instead of the host JDK's Unicode version; the packaged resource includes
the Unicode license. The BOM fixture is checked in tests; the port does not
implement a BASIC loader. Revert the batch commits to roll back; the original
programs and fixtures remain unchanged.

## AI disclosure

Devin authored this batch under the approved migration plan. Human review and
the independent wave parity audit are required before integration.
