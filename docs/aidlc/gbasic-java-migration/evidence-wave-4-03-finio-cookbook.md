# Evidence: Wave 4-03 FINIO cookbook migration

## Scope and traceability

- Batch: `wave-4-03-finio-cookbook`, under the approved [gBASIC-to-Java plan](plan.md).
- Branch: `devin/java-migration-wave-4-03-finio-cookbook`; merge target: `devin/1797735878-java-migration`. The target was at Wave 3 closeout `4554ab36e2b69ed88a8d2261a26b5c929f7d6d53` at final verification; merging it was a no-op.
- Only examples 02, 07, 08, 09 and 10 were ported. Each has a Java 17 entry point in `org.gbasic.migration.examples.finio_cookbook` and a corresponding source-cited spec in `docs/specs/`. Java does not load BASIC sources or invoke the interpreter. No original BASIC sources, fixtures or goldens changed.
- The ports reuse the integrated FINIO classes. Two shared changes are limited to the native source positions for write refusals in `Finio.writeText` and byte-safe decoding of NACHA field slices in `FinioNacha`.

## Native differences and rule-to-test mapping

Each tracked run matched the original stdout golden byte for byte, with empty stderr and exit 0. The 18 CLI rows were also compared on altered fixtures: each matched native stdout bytes, stderr bytes and exit status. The remaining rows were checked by Java callers in the same JUnit matrix.

| Program | Behavior and evidence |
|---|---|
| 02, Where a value came from | 8 CLI rows: tracked provenance values/raw slices; changed and invalid ACH amount; malformed name byte; unrecognised content and alternate adapter; missing file and directory. The malformed-name case caught replacement of the raw byte by Java's default decoder; the byte-safe decoder restored parity. |
| 07, What was not claimed | 5 CLI rows: no coverage gaps with complete layouts, the removed 22-byte field at offset 54, retained uninterpreted bytes/loss note, and alternate missing, directory, unrecognised and already-uninterpreted input. |
| 08, Writing and refusing | 3 CLI rows: tracked classifications, missing first payment and replacement of the mixed-currency fixture with a representable document. Another 5 direct write rows compare artifact bytes for representable and allowed lossy writes and no artifact on refusal. Native captures pin lossy refusal at `stdlib/finio.bas:1002:9` and impossible refusal at `stdlib/finio.bas:998:9`; the impossible case refuses both with and without override. |
| 09, The acquisition queue | 1 CLI row: source provenance, acquisition class and blocked/implementable sets, redistribution permissions, and independent state/capability axes; the native registry suite also exercises registry rules. |
| 10, Keeping them current | 1 CLI row: baseline/unchanged/changed/unavailable checks, repeated observations, printed refusal, queue order and dormant exclusions. Another 126 observation rows exercise six fields and a kind/detail precedence case with 18 inputs each, including unknown, nothing, array, record, string, USD/EUR Money, exact integer/decimal, binary64, wide counts, absent fields and the ASCII/multibyte byte limit. |

`FinioCookbookTest` reads `java/src/test/resources/wave-4-03-native.tsv`; watch/write Java callers compare native-captured structured code, source, line, column and exact message on refusal. CLI rows compare formatted diagnostics; their native JSON is retained in the TSV. The matrix covers 149 cases (18 CLI + 126 observation + 5 write). The standalone harness reported:

```text
Captured 149 native cases; CLI mismatches=0 raw Java exceptions=0
```

## Reproduction

From the repository root on Ubuntu:

```sh
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make dev
./tests/run_finio_cookbook.sh
./tests/run_finio_registry.sh
./tests/run_finio_watch.sh
./tests/run_finio_nacha.sh
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)
python3 docs/aidlc/gbasic-java-migration/wave-4-03-native.py "$HOME/wave-4-03-repro" --compare
(cd java && env -u JDK_JAVA_OPTIONS mvn -B -Dtest=FinioCookbookTest test)
```

Use a new output directory outside the checkout. The generator sets `GBASIC_PATH=stdlib` and runs the native executable as `gbasic examples/finio_cookbook/<source>.bas` or `gbasic probe.bas` under each isolated fixture directory, and reruns failing cases with `--json-diagnostics`. It records stdout, stderr and status separately and saves native write artifacts. `--compare` compares the Java CLI cases directly and checks that the whole native capture matches the committed TSV. The Maven matrix compares the remaining Java caller outputs and artifacts against that capture. Add `--capture` only to regenerate the tracked expectations intentionally.

## Verification and coverage

`cd java && env -u JDK_JAVA_OPTIONS mvn -B verify`:

```text
[INFO] Tests run: 8929, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The 149 FINIO cookbook tests all passed. JaCoCo reported 244/249 lines and 47/48 branches covered across the five example classes.

```text
run_finio_cookbook: PASS=30 SKIP=0
run_finio_registry: all cases passed
run_finio_watch: all cases passed
run_finio_nacha: all cases passed
```

Valgrind tiers in the registry, watch, and NACHA suites skipped because Valgrind was unavailable. The native suites complement the comparison matrix; they are not Java evidence.

`coverage_gate.py check /home/ubuntu/repos/gbasic --markdown` reported:

```text
/home/ubuntu/repos/gbasic has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

## Security and data handling

- Snyk MCP was not available; Snyk, Semgrep and Gitleaks CLIs were not installed. No automated SAST/SCA or secret-scan result is claimed. The changed paths add no dependencies, network calls, authentication, payment submission, or live data access; the examples read fixed relative fixture paths, test subprocesses use argument arrays, and native amounts remain fixed-point.
- The enterprise data-handling diff scan against `origin/devin/1797735878-java-migration` reported one card-number false positive in `Example10KeepingThemCurrent.java:37`: the space-separated synthetic NACHA record codes copied from example 10, not a card number. It stays unchanged to preserve the synthetic source fingerprint. Fixtures are the repo's cookbook data and synthetic mutations; no production payments or personal data were added.
- Design/accessibility and service deployment are not applicable: these are local CLI examples. The isolated CLI fixture runs are the end-to-end checks.

## Limits and rollback

- No assigned program was deferred or blocked on an adapter dependency. The comparison is scoped to the fixture paths above, not an exhaustive differential audit of the reused adapters' public APIs. In particular, example 09 has no user-supplied registry input in the executable; its Java CLI comparison is the tracked registry only, and the native registry suite covers other registry inputs independently. The type matrix is for the public observation constructor, not a cross-product over every reused library function.
- Revert the batch commits to roll back the standalone ports, specs and narrowly scoped shared fixes. The original examples remain runnable throughout.
- AI disclosure: authored by Devin under the approved migration plan; human review is required before merge.
