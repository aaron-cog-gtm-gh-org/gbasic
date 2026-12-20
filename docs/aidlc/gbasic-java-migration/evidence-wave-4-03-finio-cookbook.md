# Evidence: Wave 4-03 FINIO cookbook migration

## Scope and traceability

- Batch: `wave-4-03-finio-cookbook`, under the approved [gBASIC-to-Java plan](plan.md).
- Branch: `devin/java-migration-wave-4-03-finio-cookbook`; merge target: `devin/1797735878-java-migration` at `2a9df378`. The cookbook uses the shared general-value dispatch from PR #68 and retains PR #69's per-adapter read diagnostic sites and native revision membership semantics.
- Only examples 02, 07, 08, 09 and 10 were ported. Each has a Java 17 entry point in `org.gbasic.migration.examples.finio_cookbook` and a corresponding source-cited spec in `docs/specs/`. Java does not load BASIC sources or invoke the interpreter. No original BASIC sources, fixtures or goldens changed.
- The ports reuse the integrated FINIO classes. The follow-up adds general-value entry points and native diagnostic sites for layout, provenance, registry and watch operations. It also preserves the XML reader's caller frame on malformed input.

## Native differences and rule-to-test mapping

Each tracked run matched the original stdout golden byte for byte, with empty stderr and exit 0. The matrix has 30 CLI rows, including 12 file mutations: BOM, invalid UTF-8, truncation and wrong format for ACH (examples 02 and 07) and Pain.001 XML (example 08). The CLI runner compares stdout and stderr bytes and exit status. The remaining rows use direct Java callers in the same JUnit matrix.

| Program | Behavior and evidence |
|---|---|
| 02, Where a value came from | 12 CLI rows: tracked provenance values/raw slices; changed and invalid ACH amount; malformed name byte; unrecognised content and alternate adapter; missing file and directory; four ACH file mutations. |
| 07, What was not claimed | 9 CLI rows: coverage gaps, retained uninterpreted bytes/loss note, missing, directory, unrecognised and already-uninterpreted input, and four ACH file mutations. |
| 08, Writing and refusing | 7 CLI rows: tracked classifications, missing first payment, replacement of the mixed-currency fixture with a representable document, and four XML file mutations. Another 5 direct write rows compare artifact bytes for representable and allowed lossy writes and no artifact on refusal. Native captures pin lossy refusal at `stdlib/finio.bas:1002:9` and impossible refusal at `stdlib/finio.bas:998:9`; the impossible case refuses both with and without override. |
| 09, The acquisition queue | 1 tracked CLI row and 6 injected registries: queue-only, NACHA-only, reordered BAI2/NACHA, an added vendor entry, a queue ID clash and an adapter ID clash. The separate custom-adapter audit compares the registry path's 28 assertions, survey output and citation totals to native (14 sources, 13 HTTPS references, all 14 dated). |
| 10, Keeping them current | 1 CLI row: baseline/unchanged/changed/unavailable checks, repeated observations, printed refusal, queue order and dormant exclusions. Another 126 observation rows exercise six fields and a kind/detail precedence case with 18 inputs each, including unknown, nothing, array, record, string, USD/EUR Money, exact integer/decimal, binary64, wide counts, absent fields and the ASCII/multibyte byte limit. |

`FinioCookbookWave403Test` reads `java/src/test/resources/wave-4-03-native.tsv`. Direct callers compare native-captured structured code, source, line, column and exact message on refusal. All 15 nonzero-exit CLI rows compare those fields individually as well as the formatted diagnostic.

```text
Captured 7944 native cases; CLI mismatches=0 raw Java exceptions=0
```

| Direct call | Cases | Direct call | Cases |
|---|---:|---|---:|
| `Finio.describeLocation` | 287 | `Finio.sourceValue` | 263 |
| `Finio.layout` | 106 | `Finio.sourceText` | 34 |
| `FinioNacha.layoutFor` | 17 | `Finio.writeText` | 920 |
| `FinioRegistry.all` | 68 | `FinioRegistry.coverage` | 52 |
| `FinioRegistry.byAcquisitionClass` | 88 | `FinioRegistry.implementable` | 88 |
| `FinioRegistry.blocked` | 88 | `FinioWatch.source` | 122 |
| `FinioWatch.check` | 175 | `FinioWatch.observationsFor` | 68 |
| `FinioWatch.observation` | 126 | `FinioWatch.observe` | 264 |
| `Finio.coverage` | 114 | `Finio.readFile` | 1,340 |
| `Finio.readText` | 1,472 | `Finio.classifyWrite` | 786 |
| `FinioWatch.reviewQueue` | 193 | Custom registry audit | 1 |
| `Finio.validate` | 39 | `Finio.writeFile` | 58 |
| `Finio.adapter` | 1,124 | Example 09 injected registry | 6 |
| Executable CLI | 30 | Independent review probes | 11 |
| **Total** | **7,944** | | |

The write type matrix compares 278 successful artifacts byte for byte and checks that none of its 541 refusals creates an artifact. The five additional artifact probes exercise the original representable, lossy and impossible fixtures. Eight general-record dispatch probes exercise `validate`, `classifyWrite`, `writeText` and `writeFile` for NACHA and Pain.001, including four byte-exact write artifacts. The separate tutorial matrix covers general-record dispatch for all five shared formats.

The built-in read probes cover both read functions with NACHA and Pain.001 in three modes: automatic identification, pinned adapter with recognition, and pinned adapter with explicit framing. Each function, format and mode has a BOM, invalid UTF-8, truncation and wrong-format probe (48 rows). The 1,484 custom-adapter rows mutate callables, revisions, fidelity metadata and registry-entry fields (including source citations and test vectors), with missing values and competing failures. Custom write-file successes compare artifact bytes; refusals assert that no artifact exists.

Review removed 1,174 redundant rows whose generated native program and fixture mutation were identical to a retained row, with identical captured results. For example, replacing the entire options record makes the mode's default options irrelevant. Review also added 11 native probes for competing malformed fields and typed or general record inputs.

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
(cd java && env -u JDK_JAVA_OPTIONS mvn -B -Dtest=FinioCookbookWave403Test test)
```

Use a new output directory outside the checkout. The generator sets `GBASIC_PATH=stdlib` and runs the native executable as `gbasic examples/finio_cookbook/<source>.bas` or `gbasic probe.bas` under each isolated fixture directory, and reruns failing cases with `--json-diagnostics`. It records stdout, stderr and status separately and saves native write artifacts. `--compare` compares the Java CLI cases directly and checks that the whole native capture matches the committed TSV. The Maven matrix compares the remaining Java caller outputs and artifacts against that capture. Add `--capture` only to regenerate the tracked expectations intentionally.

## Verification and coverage

`cd java && env -u JDK_JAVA_OPTIONS mvn -B verify`:

```text
[INFO] Tests run: 26259, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

All 7,944 Wave 4-03 matrix rows finished with zero failures and zero errors.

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

- Boundary probes cover negative record lengths and field spans, wide offsets, and negative-offset refusals with a wide positive span, including decimal and binary64 spellings. Native appends one mark per positive record position (`stdlib/finio.bas:1066–1069`) and scans those positions again. On this 64-bit build `sizeof(Value)` is 40 bytes, so 2³¹ positions require 80 GiB for marks alone, before metadata or allocator overhead. A non-refusing field span also visits every covered position. Bounded reproduction (observed exit 134, not a structured FINIO refusal):

  ```sh
  printf 'load finio\nprint finio.coverage([], 2147483648)\n' > "$HOME/finio-coverage-wide.bas"
  (ulimit -c 0; ulimit -v 131072; GBASIC_PATH=stdlib timeout 15 ./gbasic "$HOME/finio-coverage-wide.bas")
  ```
- Revert the batch commits to roll back the standalone ports, specs and narrowly scoped shared fixes. The original examples remain runnable throughout.
- AI disclosure: authored by Devin under the approved migration plan; human review is required before merge.
