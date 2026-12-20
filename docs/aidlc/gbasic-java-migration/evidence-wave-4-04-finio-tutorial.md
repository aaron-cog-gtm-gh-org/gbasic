# Evidence: gbasic-java-migration Wave 4-04 — Finio Tutorial

## Scope and traceability

This batch ports all five Wave 4 `finio_tutorial` targets into standalone Java 17 under `java/src/main/java` without runtime interpreter, original BASIC source, or JNI dependencies:

1. `examples/finio_tutorial/01_what_arrived.bas` → `org.gbasic.migration.examples.finio_tutorial.Example01WhatArrived`
2. `examples/finio_tutorial/02_which_ones_can_you_trust.bas` → `org.gbasic.migration.examples.finio_tutorial.Example02WhichOnesCanYouTrust`
3. `examples/finio_tutorial/03_files_the_spec_does_not_permit.bas` → `org.gbasic.migration.examples.finio_tutorial.Example03FilesTheSpecDoesNotPermit`
4. `examples/finio_tutorial/04_counting_what_you_cannot_explain.bas` → `org.gbasic.migration.examples.finio_tutorial.Example04CountingWhatYouCannotExplain`
5. `examples/finio_tutorial/05_sending_one_back.bas` → `org.gbasic.migration.examples.finio_tutorial.Example05SendingOneBack`

- Approved plan: [plan.md](plan.md), approved by the requesting user on 2026-12-20.
- Feature branch: `devin/java-migration-wave-4-04-finio-tutorial`; PR base: `devin/1797735878-java-migration`.
- Before branching, `git merge-base --is-ancestor` verified the authorized Wave 3 closeout tip `4554ab36e2b69ed88a8d2261a26b5c929f7d6d53` on `origin/devin/1797735878-java-migration`. Re-fetched `origin/devin/1797735878-java-migration` before final verification (0 new commits).
- Reused already-integrated upstream Java classes (`Finio`, `FinioAll`, `FinioNacha`, `FinioRegistry`, `FinioWatch`). None of the assigned programs are deferred. Original `.bas`/`.out`/`.err` files and Maven build config are untouched.

### Narrowly scoped upstream parity fix

- **`FinioNacha.setField`** (`java/src/main/java/org/gbasic/migration/stdlib/FinioNacha.java`): Wave 1's port mutated the caller's `Finio.Document` record map in place. Native gBASIC (`stdlib/finio_nacha.bas:1066-1069`) uses value/copy-on-write semantics (`updated = doc; updated.records[record_index].raw = raw; ...; return updated`), leaving the caller's `doc` untouched. `05_sending_one_back.bas:56-64` and `tests/run_finio_tutorial.sh:33-37` explicitly compare `doc.records[i].raw` against `fixed.records[i].raw` to prove that only record 2 changed and `doc` was not mutated. Updated `FinioNacha.setField` to return a new `Finio.Document` with a copied records list, copied target record map, and copied fields map (same method signature), and updated `FinioNachaTest.nachaV07ByteFidelitySetFieldAndMultiAdapterRegistry` to capture the returned `Finio.Document` while asserting both original immutability and updated validation behavior.
- **Additive general-value (`Object`) boundary overloads**: Added strictly additive `Object`-accepting overloads on `Finio` (`scan`, `readFile`, `validate`), `FinioNacha` (`writeDoc`, `setField`, `validateDoc`), `FinioWatch` (`observe`, `observationsFor`, `reviewQueue`), and `FinioRegistry` (`all`) routing field accesses, comparisons, indexing, iteration, and counting through shared `GbOps` with exact native `stdlib/*.bas` sites so arbitrary gBASIC values produce exact native diagnostics instead of raw Java exceptions, while preserving all existing typed signatures for merge compatibility with concurrent PRs.

## Rule-to-test mapping

| Source and spec | Key behaviors verified | JUnit witnesses |
| --- | --- | --- |
| [01_what_arrived](../../specs/01_what_arrived.md) | Directory scan over `tests/finio/foreign/` (12 files: 10 `aba.nacha`, 2 unknown, 0 ambiguous, 0 unreadable), synthetic mixed directory, missing-directory `Finio.FileException` | `FinioTutorialMigrationTest.step01WhatArrivedMatchesTrackedGoldenAndEmptyStderr`, `step01SyntheticDirectoryAndMissingDirectoryRefusal` |
| [02_which_ones_can_you_trust](../../specs/02_which_ones_can_you_trust.md) | Per-file read/validate over 10 recognised ACH files (3 clean, 19 total issues), insertion-ordered issue-code tally across 9 codes, unknown-file skipping on synthetic corpus | `FinioTutorialMigrationTest.step02WhichOnesCanYouTrustMatchesTrackedGoldenAndEmptyStderr`, `step02SyntheticMixedCorpusCoversCleanDefectiveAndUnknownBranches` |
| [03_files_the_spec_does_not_permit](../../specs/03_files_the_spec_does_not_permit.md) | Per-file byte-length histogram (`-> ` vs `"   "` flag), 55-byte `ppd-debit.ach` `file_control` close-up (7 `ok` fields + `reserved: unknown` with exact Axiom 7 `why`) | `FinioTutorialMigrationTest.step03FilesTheSpecDoesNotPermitMatchesTrackedGoldenAndEmptyStderr`, `step03UniformVsMixedLengthFlagsAndAxiom7UnknownField` |
| [04_counting_what_you_cannot_explain](../../specs/04_counting_what_you_cannot_explain.md) | Filtering to 3 unexplained codes (`unknown_transaction_code`, `unsupported_batch_kind`, `non_ascii`), `FinioWatch.observe` + `observationsFor` + `reviewQueue` at `2027-10-01` (`aba.nacha rank 6`), clean-drop empty-queue path, >64-byte `detail` refusal (`GbError` 2000 at `stdlib/finio_watch.bas:163:9`) | `FinioTutorialMigrationTest.step04CountingWhatYouCannotExplainMatchesTrackedGoldenAndEmptyStderr`, `step04CleanDropHasNoObservationsAndWatchRefusesOver64ByteDetail` |
| [05_sending_one_back](../../specs/05_sending_one_back.md) | Byte-exact re-emission vs tracked `tests/finio/nacha/payroll.ach` (13,300 bytes), single-record `individual_name` edit leaving original `doc` and on-disk file unchanged, exactly 1 changed record (index 2), caught 12-byte refusal and 23-byte refusal | `FinioTutorialMigrationTest.step05SendingOneBackMatchesTrackedGoldenAndEmptyStderr`, `step05ReemissionMatchesTrackedBytesAndEditMutatesOnlyRecord2LeavingOriginalUnchanged`, `FinioNachaTest.nachaV07ByteFidelitySetFieldAndMultiAdapterRegistry` |

## Direct native/Java parity

Installed native build dependencies (`bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`) and built `./gbasic` with `make -j$(nproc)`.

### Native suite

| Native suite | Result |
| --- | --- |
| `./tests/run_finio_tutorial.sh` | `PASS=15 SKIP=0` (RUN/CODE/OUTPUT across all 5 tutorial steps over `tests/finio/foreign/` and `tests/finio/nacha/payroll.ach`) |

### Side-by-side native vs Java diffs

All subprocess runs captured `stdout`, `stderr`, and exit status separately under `/tmp/wave404-parity/` (isolated from the checkout) using:
- Native: `GBASIC_PATH=stdlib ./gbasic examples/finio_tutorial/<stem>.bas`
- Java: `env -u JDK_JAVA_OPTIONS java -cp java/target/classes org.gbasic.migration.examples.finio_tutorial.<Class>`

| Target | Stdout diff (native ↔ Java ↔ tracked `.out`) | Stderr diff | Exit status |
| --- | --- | --- | ---: |
| `01_what_arrived.bas` ↔ `Example01WhatArrived` | Byte-exact match (`cmp -s`) | Both empty (0 B) | 0 / 0 |
| `02_which_ones_can_you_trust.bas` ↔ `Example02WhichOnesCanYouTrust` | Byte-exact match (`cmp -s`) | Both empty (0 B) | 0 / 0 |
| `03_files_the_spec_does_not_permit.bas` ↔ `Example03FilesTheSpecDoesNotPermit` | Byte-exact match (`cmp -s`) | Both empty (0 B) | 0 / 0 |
| `04_counting_what_you_cannot_explain.bas` ↔ `Example04CountingWhatYouCannotExplain` | Byte-exact match (`cmp -s`) | Both empty (0 B) | 0 / 0 |
| `05_sending_one_back.bas` ↔ `Example05SendingOneBack` | Byte-exact match (`cmp -s`) | Both empty (0 B) | 0 / 0 |

### Generated native-vs-Java value & malformed-file matrix

- Generator: `tools/gen_wave4_04_finio_tutorial_matrix.py`
- Native-captured expectations: `java/src/test/resources/wave-4-04-finio-tutorial-native-matrix.tsv`
- Java test: `java/src/test/java/org/gbasic/migration/examples/finio_tutorial/FinioTutorialNativeMatrixTest.java`
- Coverage: every input position (including nested fields and multi-field combinations) of `FinioNacha.setField`, `FinioNacha.writeDoc`, `Finio.scan`, `Finio.readFile`, `Finio.validate`, `FinioWatch.observe`, `FinioWatch.observationsFor`, `FinioWatch.reviewQueue`, and `FinioRegistry.all` crossed with 14 gBASIC value types (`unknown`, `nothing`, `array`, `record`, `string`, `Money` USD/EUR, exact int, exact decimal, binary64, wide `>= 2^31`/`2^53`/`2^63`, negative int), plus file-level malformed inputs (UTF-8 BOM, invalid UTF-8, truncated, wrong format unpinned/pinned, missing file, directory, mixed malformed directory, missing directory, file-as-directory).
- Result: **559 cases** (`95` exit=0, `464` exit=1, including `28` multi-line cross-library stderr trace cases), **0 mismatches**, **0 raw Java exceptions** across exit status, structured `code`/`source`/`line`/`column`/`message`, stdout, and full stderr.

## Verification and gaps

| Check | Result |
| --- | --- |
| `cd java && mvn -B verify` | `Tests run: 8791, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| JaCoCo new production lines (`org.gbasic.migration.examples.finio_tutorial`) | 205/218 lines (**94.04%**), above the approved plan's 80% threshold (`Example01`: 25/27, `Example02`: 42/44, `Example03`: 43/45, `Example04`: 50/53, `Example05`: 45/49) |
| Data handling | `scan_diff.py --base origin/devin/1797735878-java-migration`: clean (0 hits); uses only tracked test fixtures and synthetic temp directories |
| Security | Manual review of all 5 added classes and `FinioNacha.setField` fix: read-only fixture I/O, no network calls, no command execution, no dynamic code loading, no credentials or PII, exact byte-slice editing without truncation |
| End to end | Standalone CLI executions verified byte-for-byte against native `./gbasic` and tracked `.out` goldens; no UI or external services |

### Remaining gaps

- Full two-lane native repository gate (`./tests/run_all.sh`) was not run for this Java-only additive batch; `./tests/run_finio_tutorial.sh` (`PASS=15 SKIP=0`) and side-by-side native vs Java diffs for all 5 programs were run.
- No adapter-dependent branches were blocked; all 5 `finio_tutorial` steps run locally against the tracked `tests/finio/foreign/` and `tests/finio/nacha/payroll.ach` fixtures without external services.

Rollback: revert the additive batch commit(s); original BASIC sources and tracked goldens are untouched. Authored by Devin (AI-assisted); human review and independent wave audit remain required.
