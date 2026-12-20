# Evidence: gbasic-java-migration — Wave 2 MD&A, scheduling and finance

## Scope and traceability

Batch: `wave-2-09-mdna`, on `devin/java-migration-wave-2-09-mdna`. The base
`origin/devin/1797735878-java-migration` resolved to
`f88d618b8189937513e1a7ac03e595ea50f088aa`, the Wave 1 close. The requested
ancestor check exited 0. No change to the [approved migration plan](plan.md).

Eight standalone Java 17 programs; no native interpreter, BASIC code, JNI,
or new dependencies needed at Java runtime. The filing example reads the
two existing HTML fixtures. The other programs have no data-file inputs.
All BASIC sources and goldens are unchanged. The batch calls integrated
`Mdna`, `Schedule`, `Dates`, and `Finance`; it changes none of them or the
shared runtime.

## Results

| Source (relative to `examples/`) | Java class (relative to `org.gbasic.migration.examples`) | Spec | Stdout diff | Stderr diff | Native / Java exit |
|---|---|---|---|---|---|
| `mdna_sections_test.bas` | `MdnaSectionsTest` | [Spec](../../specs/mdna_sections_test.md) | none; matches golden | none; empty | 0 / 0 |
| `schedule_test.bas` | `ScheduleTest` | [Spec](../../specs/schedule_test.md) | none; matches golden | none; empty | 0 / 0 |
| `datetime_cookbook/09_convention_layout.bas` | `datetime_cookbook.Example09ConventionLayout` | [Spec](../../specs/09_convention_layout.md) | none; matches golden | none; empty | 0 / 0 |
| `datetime_cookbook/10_appointment_slots.bas` | `datetime_cookbook.Example10AppointmentSlots` | [Spec](../../specs/10_appointment_slots.md) | none; matches golden | none; empty | 0 / 0 |
| `money_cookbook/06_a_loan.bas` | `money_cookbook.Example06ALoan` | [Spec](../../specs/06_a_loan.md) | none; matches golden | none; empty | 0 / 0 |
| `money_cookbook/07_amortization.bas` | `money_cookbook.Example07Amortization` | [Spec](../../specs/07_amortization.md) | none; matches golden | none; empty | 0 / 0 |
| `money_cookbook/08_is_it_worth_it.bas` | `money_cookbook.Example08IsItWorthIt` | [Spec](../../specs/08_is_it_worth_it.md) | none; matches golden, including caught IRR refusal | none; empty | 0 / 0 |
| `money_cookbook/09_depreciation.bas` | `money_cookbook.Example09Depreciation` | [Spec](../../specs/09_depreciation.md) | none; matches golden | none; empty | 0 / 0 |

Additional MD&A subprocess fixtures, both engines using the same isolated
working directory and `examples/mdna_sections_test.bas` as the native source
argument. Stdout, stderr and status diffs were empty in every row.

| Fixture state | Observable result | Native / Java exit |
|---|---|---|
| No input files | No prior stdout; 2025 read refusal at 13:9 | 1 / 1 |
| Two headings in first HTML, 2024 missing | 2025 report printed before 2024 read refusal at 13:9 | 1 / 1 |
| Headerless external HTML | One title, then MD&A `len` refusal at 16:24 | 1 / 1 |
| MD&A only | Title and MD&A text, then risk `len` refusal at 17:24 | 1 / 1 |
| UTF-8 BOM and CRLF, then 2024 missing | First report matches no-BOM; stderr warning [2132] at 13:9 before second read refusal | 1 / 1 |
| Empty 2025 file | No stdout; HTML parser refusal at `examples/../stdlib/mdna.bas:33:9` | 1 / 1 |

SHA-256 of each supplied synthetic HTML file was unchanged across the
paired runs. No program produces an output artifact.

## Reproduction

On Ubuntu, from the checkout root:

```bash
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make
make dev
(cd java && mvn -B verify)

repo=$PWD
out=$(mktemp -d "$HOME/wave-2-09-repro.XXXXXX")
export TZ=UTC
capture() {
    local name=$1 engine=$2 status=0
    shift 2
    "$@" >"$out/$name.$engine.stdout" 2>"$out/$name.$engine.stderr" || status=$?
    printf '%s\n' "$status" >"$out/$name.$engine.status"
}
compare() {
    local stream
    for stream in stdout stderr status; do
        diff -u "$out/$1.native.$stream" "$out/$1.java.$stream" || return
    done
}
# For each source/Java suffix pair in the table, with the examples/ prefix restored:
name=$(basename "$source" .bas)
capture "$name" native env GBASIC_PATH=stdlib ./gbasic "$source" ignored
capture "$name" java env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
    "org.gbasic.migration.examples.$class" ignored
compare "$name"
diff -u "${source%.bas}.out" "$out/$name.native.stdout"
```

For the negative subprocess cases:

```bash
mkdir -p "$out/fixture/examples/fixtures/edgar"
ln -s "$repo/stdlib" "$out/fixture/stdlib"
ln -s "$repo/examples/mdna_sections_test.bas" "$out/fixture/examples/mdna_sections_test.bas"
(
    cd "$out/fixture"
    input=examples/fixtures/edgar/tenk_crox_2025_sample.htm
    well_formed='<p>ITEM 1A. Risk here ITEM 2. ITEM 7. Results today ITEM 8.</p>'
    for state in missing both headerless mdna_only bom empty; do
        case $state in
            missing) ;;
            both) printf '%s\n' "$well_formed" >"$input" ;;
            headerless) printf '%s\n' '<p>headerless</p>' >"$input" ;;
            mdna_only) printf '%s\n' '<p>ITEM 7. Results today ITEM 8.</p>' >"$input" ;;
            bom) printf '\357\273\277%s\r\n' "$well_formed" >"$input" ;;
            empty) : >"$input" ;;
        esac
        if [ -f "$input" ]; then before=$(sha256sum "$input"); fi
        capture "$state" native env GBASIC_PATH=stdlib "$repo/gbasic" examples/mdna_sections_test.bas
        capture "$state" java env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
            org.gbasic.migration.examples.MdnaSectionsTest
        compare "$state"
        if [ -f "$input" ]; then test "$(sha256sum "$input")" = "$before"; fi
    done
)
```

## Rule-to-test coverage

Method prefixes identify the test vectors in the corresponding spec.

| Rules | JUnit test and method prefixes |
|---|---|
| MD-R01–03 | `MdnaScheduleWaveTest.mdV01` through `mdV06`: tracked goldens, first-words selection, two file-read refusals, two missing-section refusals, BOM warning with read-only input, empty HTML refusal |
| ST-R01–04 | `MdnaScheduleWaveTest.stV01`–`stV03`: golden checks, render-equal values and mismatch, injected interval violations and legal endpoints |
| CL-R01–03 | `MdnaScheduleWaveTest.clV01`: ordered placement, lunch, rollover and rejection |
| AS-R01–02 | `MdnaScheduleWaveTest.asV01`: full exact-slot grid around lunch |
| AL-R01–03 | `MoneyFinanceWaveTest.alV01`: PMT, guarded total, PV and NPER |
| AM-R01–04 | `MoneyFinanceWaveTest.amV01`–`amV02`: exact rows, sums and right-padding limits |
| IW-R01–05 | `MoneyFinanceWaveTest.iwV01`: NPV, percentages, bounded negative IRR and same-sign error trapped on stdout |
| DP-R01–05 | `MoneyFinanceWaveTest.dpV01`–`dpV02`: annual rows, full-life sum and right-padding limits |

## Checks and remaining gaps

- `mvn -B verify`: `Tests run: 1145, Failures: 0, Errors: 0, Skipped: 0`;
  `BUILD SUCCESS`. The new test classes account for 17 tests.
- JaCoCo: 230/239 changed production lines covered (96.2%). No
  `.aidlc/config.yml`; the plugin reports that its hook does not apply.
- Native cookbook suites: `run_datetime_cookbook: PASS=36 SKIP=0`;
  `run_money_cookbook: PASS=27 SKIP=0`.
- Data-handling diff scan: `data-handling scan: clean (base origin/devin/1797735878-java-migration)`.
  Tracked public filings are read locally; new HTML fixtures are synthetic.
- Security review: no network, subprocess execution, authentication, secrets, new
  dependencies or file writes in the ports. Two literal input paths use the
  integrated HTML parser. No Snyk MCP or supported scanner CLI was available.
  No design-system or browser check applies to these terminal-only examples.
- No adapter-dependent path in scope. The scheduled fixture invariants' false
  branches and local formatting helpers are exercised in JUnit; they are not
  independently callable from the fixed native CLI. Wide counts and arbitrary
  finance inputs are outside these examples' literal-input contract; existing
  Finance and shared numeric tests ran as part of Maven. This is not a claim of
  arbitrary replacement-HTML parser parity or blanket parity for other OS I/O
  errors.
- Rollback: revert this batch commit; no schemas, data migrations or external
  services are affected. Implementation and evidence are AI-assisted.
