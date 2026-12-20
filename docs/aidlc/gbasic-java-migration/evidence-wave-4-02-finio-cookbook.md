# Wave 4-02 evidence — finio cookbook

## Scope and traceability

- Ticket: `gbasic-java-migration`; [approved plan](plan.md), 2026-12-20. Batch: `wave-4-02-finio-cookbook`.
- Feature branch: `devin/java-migration-wave-4-02-finio-cookbook`. Integration/PR base: `devin/1797735878-java-migration`, at Wave 3 closeout `4554ab36e2b69ed88a8d2261a26b5c929f7d6d53` at branch creation. The follow-up merges include PR #68 at base tip `9d1495758a952e194e24a9e3da07b527b18b1093`.
- Five Java 17 standalone mains in `org.gbasic.migration.examples.finio_cookbook`. They reuse `stdlib/finio.bas` → `Finio` and `stdlib/finio_all.bas` → `FinioAll`. The Java execution path does not require a native interpreter, original BASIC sources, or JNI.

| Original program | Java class (package above) | Spec | Tracked stdout |
|---|---|---|---|
| [01_reading_a_file.bas](../../../examples/finio_cookbook/01_reading_a_file.bas) | `Example01ReadingAFile` | [Spec](../../specs/01_reading_a_file.md) | [Golden](../../../examples/finio_cookbook/01_reading_a_file.out) |
| [03_unknown_is_not_invalid.bas](../../../examples/finio_cookbook/03_unknown_is_not_invalid.bas) | `Example03UnknownIsNotInvalid` | [Spec](../../specs/03_unknown_is_not_invalid.md) | [Golden](../../../examples/finio_cookbook/03_unknown_is_not_invalid.out) |
| [04_reading_is_not_validating.bas](../../../examples/finio_cookbook/04_reading_is_not_validating.bas) | `Example04ReadingIsNotValidating` | [Spec](../../specs/04_reading_is_not_validating.md) | [Golden](../../../examples/finio_cookbook/04_reading_is_not_validating.out) |
| [05_framing_is_not_an_assumption.bas](../../../examples/finio_cookbook/05_framing_is_not_an_assumption.bas) | `Example05FramingIsNotAnAssumption` | [Spec](../../specs/05_framing_is_not_an_assumption.md) | [Golden](../../../examples/finio_cookbook/05_framing_is_not_an_assumption.out) |
| [06_one_call_five_formats.bas](../../../examples/finio_cookbook/06_one_call_five_formats.bas) | `Example06OneCallFiveFormats` | [Spec](../../specs/06_one_call_five_formats.md) | [Golden](../../../examples/finio_cookbook/06_one_call_five_formats.out) |

## Verification

| Check | Result |
|---|---|
| Install Ubuntu dependencies and build with `make` | Build exit 0; `./gbasic --modules` reports `xml built libxml2`. |
| `./tests/run_finio_cookbook.sh` | `run_finio_cookbook: PASS=30 SKIP=0`. |
| `cd java && env -u JDK_JAVA_OPTIONS mvn -B verify` | `Tests run: 18274, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. Includes 51 tests in `FinioCookbookTest`, 2,924 tests in `FinioCookbookValueMatrixTest`, and the merged tutorial's 866-case native matrix (0 mismatches, 0 raw Java exceptions). |
| JaCoCo | `java/target/site/jacoco/jacoco.csv`, cookbook package: 221/222 lines (99.5%). |
| Standalone native vs Java | 19 cases, 0 stdout/stderr/exit-status mismatches, 0 raw Java exceptions. All five tracked goldens match byte-for-byte with empty stderr and exit 0. No fixture bytes changed and no recipe emits an artifact. |

## Native/Java reproduction

From the checkout root on Ubuntu:

```sh
sudo apt-get update
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make
./gbasic --modules | awk '$1 == "xml" && $2 == "built" && $3 == "libxml2" { print; enabled=1 } END { exit !enabled }'
./tests/run_finio_cookbook.sh
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)
```

For an individual tracked native run from the checkout root, use
`GBASIC_PATH=stdlib ./gbasic examples/finio_cookbook/01_reading_a_file.bas`
(or substitute another source path in the table). Run the following Bash
block from the checkout root for all 19 pairs, including mutations. The
fixtures keep their original relative paths; mutations and captures stay
under a private directory outside the checkout.

```bash
set -euo pipefail
repo=$PWD
results=$(mktemp -d "$HOME/finio-wave4-parity.XXXXXX")
pkg=org.gbasic.migration.examples.finio_cookbook
pay=nacha/payroll.ach
notach=nacha/not_ach.txt
bad=nacha/bad_total.ach
blocked=nacha/blocked.ach
camt=camt/statement.xml
export LC_ALL=C
cases=0

run_case() (
    local stem=$1 class=$2 variant=$3 expected_status=$4
    local case_dir=$results/$stem-$variant work path rc stream
    work=$case_dir/work
    mkdir -p "$work/tests"
    ln -s "$repo/examples" "$repo/stdlib" "$work/"
    cp -a "$repo/tests/finio" "$work/tests/"
    path=$work/tests/finio
    case $variant in
      tracked) ;;
      caught-missing) rm "$path/$notach" ;;
      caught-substitute) cp "$path/$pay" "$path/$notach" ;;
      missing-payroll) rm "$path/$pay" ;;
      unrecognized-payroll) cp "$path/$notach" "$path/$pay" ;;
      empty-payroll) : > "$path/$pay" ;;
      money-comparison) sed -i 's/EMP0001/EMP0009/g' "$path/$pay" ;;
      missing-bad-total) rm "$path/$bad" ;;
      issue-without-record)
        cp "$path/$pay" "$path/$bad"
        printf '%094d\n' 0 | tr 0 9 >> "$path/$bad"
        ;;
      missing-blocked) rm "$path/$blocked" ;;
      truncated-blocked) truncate -s -1 "$path/$blocked" ;;
      invalid-credit) sed -i 's/0000125000EMP0001/00001X5000EMP0001/g' "$path/$pay" ;;
      missing-camt) rm "$path/$camt" ;;
      empty-camt) : > "$path/$camt" ;;
      *) exit 2 ;;
    esac
    cp -a "$path" "$case_dir/fixtures-before"

    cd "$work"
    rc=0
    GBASIC_PATH=stdlib "$repo/gbasic" "examples/finio_cookbook/$stem.bas" \
        > "$case_dir/native.stdout" 2> "$case_dir/native.stderr" || rc=$?
    printf '%s\n' "$rc" > "$case_dir/native.status"
    test "$rc" -eq "$expected_status"
    diff -qr "$case_dir/fixtures-before" "$path"

    rc=0
    env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" "$pkg.$class" \
        > "$case_dir/java.stdout" 2> "$case_dir/java.stderr" || rc=$?
    printf '%s\n' "$rc" > "$case_dir/java.status"
    diff -qr "$case_dir/fixtures-before" "$path"
    for stream in stdout stderr status; do
        diff -u "$case_dir/native.$stream" "$case_dir/java.$stream"
    done
    if grep -Eq 'Exception in thread|^[[:space:]]+at .*\.java:[0-9]+' "$case_dir/java.stderr"; then
        printf 'Raw Java exception: %s\n' "$case_dir" >&2
        exit 1
    fi
    if test "$variant" = tracked; then
        diff -u "$repo/examples/finio_cookbook/$stem.out" "$case_dir/native.stdout"
        test ! -s "$case_dir/native.stderr"
    fi
    printf '%s %s: MATCH (exit %s)\n' "$stem" "$variant" "$rc"
)

check() {
    run_case "$@"
    cases=$((cases + 1))
}

while read -r stem class variant status; do
    check "$stem" "$class" "$variant" "$status"
done <<'CASES'
01_reading_a_file Example01ReadingAFile tracked 0
01_reading_a_file Example01ReadingAFile caught-missing 0
01_reading_a_file Example01ReadingAFile caught-substitute 0
01_reading_a_file Example01ReadingAFile missing-payroll 1
01_reading_a_file Example01ReadingAFile unrecognized-payroll 1
03_unknown_is_not_invalid Example03UnknownIsNotInvalid tracked 0
03_unknown_is_not_invalid Example03UnknownIsNotInvalid missing-payroll 1
03_unknown_is_not_invalid Example03UnknownIsNotInvalid empty-payroll 1
03_unknown_is_not_invalid Example03UnknownIsNotInvalid money-comparison 1
04_reading_is_not_validating Example04ReadingIsNotValidating tracked 0
04_reading_is_not_validating Example04ReadingIsNotValidating missing-bad-total 1
04_reading_is_not_validating Example04ReadingIsNotValidating issue-without-record 0
05_framing_is_not_an_assumption Example05FramingIsNotAnAssumption tracked 0
05_framing_is_not_an_assumption Example05FramingIsNotAnAssumption missing-blocked 1
05_framing_is_not_an_assumption Example05FramingIsNotAnAssumption truncated-blocked 1
05_framing_is_not_an_assumption Example05FramingIsNotAnAssumption invalid-credit 0
06_one_call_five_formats Example06OneCallFiveFormats tracked 0
06_one_call_five_formats Example06OneCallFiveFormats missing-camt 1
06_one_call_five_formats Example06OneCallFiveFormats empty-camt 1
CASES
printf '%s cases; 0 stdout/stderr/status mismatches; 0 raw Java exceptions\n' "$cases"
printf 'Captures: %s\n' "$results"
```

Repeat the relevant native invocation with `--json-diagnostics` (before
the source path) to inspect the structured subcode, source, line, column
and message alongside the usual stderr and status.

### Generated malformed-file matrix

From the checkout root, with the libxml2-enabled native build above:

```bash
python3 tools/gen_finio_cookbook_file_matrix.py
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)
```

The generator captures the original five-format recipe against one unchanged
control and six separate file mutations per format: UTF-8 BOM, invalid UTF-8,
truncation, unrecognized content, missing file, and directory. For the XML
fixtures the invalid byte replaces a character in the `MsgId` text node, so it
tests encoding separately from XML markup errors. The native TSV stores complete
stdout and stderr (including library/caller frames), exit status, and the
structured diagnostic from a second native run with `--json-diagnostics`.
`FinioCookbookTest.generatedFileMatrix` runs the Java CLI for all 31 rows
(21 nonzero exits) and checks those diagnostic fields on the exception
thrown by the recipe using its test working directory.

The file matrix had zero stdout, stderr, or exit-status mismatches and
zero raw Java exceptions.
The sole uncovered line, `Example01ReadingAFile.java:86`, calls
`System.exit(1)`; the 21 nonzero file cases exercise this call, but the
JVM exits before the next JaCoCo probe can execute.

### Generated arbitrary-value matrix

```bash
python3 tools/gen_finio_cookbook_value_matrix.py
(cd java && env -u JDK_JAVA_OPTIONS mvn -B verify)
```

The generator executes `GBASIC_PATH=stdlib ./gbasic probe.bas` from an
isolated directory with fixture and library links, and repeats each failure
with `--json-diagnostics`. The Java test executes the corresponding Java
calls in-process and compares stdout and stderr bytes, simulated exit status,
and the native error code, source, line, column, and message.

The value matrix ran 2,924 cases, including 1,755 nonzero exits, with zero
mismatches and zero raw Java exceptions among those cases. The file and value
matrices together have 2,955 cases and 1,776 nonzero exits. The zero-argument
`FinioAll.registry` and `FinioAll.ids` have control cases, not argument sweeps.
The value matrix sweeps Finio arguments, registry and callback records, read
options, validation issue records, and nested validator records. It includes
446 non-NACHA validation cases (BAI2: 129, camt.053: 129, OFX: 87, pain.001: 101),
including empty, malformed and parsed-fixture documents. Each is checked with
both Java maps and recursively materialized `GbRecord` values against the same
native expectation.

`Finio` keeps its typed signatures as wrappers over the same general-value
read, identify, lookup and validation paths. All five adapters use the
general-document callback registration from PR #68; typed validation
delegates to that same implementation. The classification and write
callbacks from PR #68 are retained. `FinioCamt` maps
XML parser refusals to located runtime errors and reuses the encoding check
in `FinioPain001`. `GbWarnings` adds site-scoped numeric/text warnings so
the matrix can compare the diagnostic stream as well as errors.

## Rule-to-test mapping

All JVM tests below are in `FinioCookbookTest`.

| Spec rules | JUnit witnesses and native cases |
|---|---|
| F01-R01–R04 | `recipe01Golden`, `recipe01RecognizesPayrollAndCatchesUnknownFormat`, `recipe01HandlesRecognizedSubstitutionAndMissingCaughtFile`, and `recipe01MissingPayrollStopsBeforeIdentification`: registry order, recognition evidence, record count, caught refusals on stdout, success branch, and pre-trap stop. |
| F03-R01–R05 | `recipe03Golden`, `recipe03InvalidAmountIsUnknownAndValidationReportsBothCreditTotals`, `recipe03MoneyVersusZeroStopsBeforeReadingWhy`, and `recipe03DistinguishesEmptyAndMissingPayroll`: raw padding and malformed bytes, blank vs invalid, two validation issues, structured 1003 on Money vs zero, and distinct empty/missing refusals. |
| F04-R01–R04 | `recipe04Golden`, `recipe04ReadThenValidateAndReportOptionalRecord`, and `recipe04LateMissingFilePreservesEarlierBlock`: clean/bad control comparison, issue record 6, absent issue-record suffix with padding mutation, declaration of validator, and read-before-report order. |
| F05-R01–R04 | `recipe05Golden`, `recipe05FramingAndCreditTotalsAreIndependentOfPhysicalSeparators`, `recipe05SkipsInvalidCreditInsteadOfReadingItsMissingCents`, and `recipe05MissingAndTruncatedBlockedFilesFailAtDifferentSites`: exact integer cents, LF counts, distinct terminators, filtering, fixed vs line framing and refusal before the report. |
| F06-R01–R04 | `recipe06Golden`, `recipe06RegistryExercisesFiveAdaptersAndPreservesRecordAndEntityOrder`, and `recipe06MissingOrEmptyXmlPreservesFirstTwoAdaptersOnly`: all adapters, revision/classification, ordered kind/entity names and byte fidelity, and stops after partial output. |

## Nuances and remaining scope

- Recipe 03 uses `fld.value = 0` (not `> 0`). The native and Java outputs both print `unknown` for that comparison. If the selected field is valid Money instead, native and Java stop before printing the comparison line with `money comparison requires money values` at `examples/finio_cookbook/03_unknown_is_not_invalid.bas:45:57`.
- All five adapters ran in the cookbook with the native XML module enabled. The matrix includes the previously failing OFX document `{adapter: "ofx", records: [], entities: {statements: []}}`; native and both Java representations return `[]`. The zero-mismatch and zero-raw-exception counts apply to the generated cases, not to every possible document.
- The file matrix's encoding case does not establish general libxml2 malformed XML parity. In a separate probe replacing byte `len / 2` in the camt.053 fixture with `0xFF` (inside markup), native libxml2 reported `Extra content at the end of the document`, while Java reported `Input is not proper UTF-8`. Both exited 1 with located errors.
- Data handling: only existing tracked synthetic fixtures, isolated copies, and generated synthetic values were used; no new financial fixture data is committed. The data-handling diff scan reported `data-handling scan: clean (base origin/devin/1797735878-java-migration)`. Security review for this evidence is limited to local read-only I/O, existing parsers, and the measured error paths. UI and external-service recording do not apply to these standalone mains.
- Risk and rollback: scope is five read-only example entry points plus tests and documentation. Revert the feature commit if needed; no data, deployment or API rollback is required. Devin authored this change under the approved AIDLC plan; human review is required before merge.
