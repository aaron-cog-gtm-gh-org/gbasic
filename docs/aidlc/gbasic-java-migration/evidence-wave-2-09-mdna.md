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
`Mdna`, `Schedule`, `Dates`, and `Finance`. The PR #56 follow-up adds a
byte-preserving `GbFs.readJoinedLines` helper, the HTML decoder
`GbXml.parseHtmlBytes`, and a byte-input entry point in `Mdna` that
shares the existing extraction logic. Existing string APIs are unchanged.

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
| BOM in either filing or both | Normal two reports and synthetic output; the same single [2132] line in all three cases | 0 / 0 |
| Visible `E9` in 2025 HTML | `mdna [21 chars]: ITEM 7. Résults today`; other lines unchanged; empty stderr | 0 / 0 |
| `FF` in a 2025 HTML comment | Normal two reports and synthetic output; empty stderr | 0 / 0 |

The exact native stderr line for any successful BOM fixture, including when
both files have BOMs, was:

```text
warning: read_lines: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools before the first character); it was skipped at examples/mdna_sections_test.bas:13:9 [2132]
```

The malformed-byte fixtures each produced **zero** stderr bytes. Copies of the
tracked filings with both BOMs, a visible `E9`, or a comment `FF` also matched
between engines on stdout, stderr and status.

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

For the isolated refusal and malformed-input subprocess cases:

```bash
mkdir -p "$out/fixture/examples/fixtures/edgar"
ln -s "$repo/stdlib" "$out/fixture/stdlib"
ln -s "$repo/examples/mdna_sections_test.bas" "$out/fixture/examples/mdna_sections_test.bas"
(
    cd "$out/fixture"
    input=examples/fixtures/edgar/tenk_crox_2025_sample.htm
    prior=examples/fixtures/edgar/tenk_crox_2024_sample.htm
    well_formed='<p>ITEM 1A. Risk here ITEM 2. ITEM 7. Results today ITEM 8.</p>'
    for state in missing both headerless mdna_only bom empty \
                 bom_first bom_second bom_both invalid_visible invalid_comment; do
        case $state in
            missing) ;;
            both) printf '%s\n' "$well_formed" >"$input" ;;
            headerless) printf '%s\n' '<p>headerless</p>' >"$input" ;;
            mdna_only) printf '%s\n' '<p>ITEM 7. Results today ITEM 8.</p>' >"$input" ;;
            bom) printf '\357\273\277%s\r\n' "$well_formed" >"$input" ;;
            empty) : >"$input" ;;
            bom_first)
                printf '\357\273\277%s\r\n' "$well_formed" >"$input"
                printf '%s\r\n' "$well_formed" >"$prior" ;;
            bom_second)
                printf '%s\r\n' "$well_formed" >"$input"
                printf '\357\273\277%s\r\n' "$well_formed" >"$prior" ;;
            bom_both)
                printf '\357\273\277%s\r\n' "$well_formed" >"$input"
                printf '\357\273\277%s\r\n' "$well_formed" >"$prior" ;;
            invalid_visible)
                printf '<p>ITEM 1A. Risk here ITEM 2. ITEM 7. R\351sults today ITEM 8.</p>\r\n' >"$input"
                printf '%s\r\n' "$well_formed" >"$prior" ;;
            invalid_comment)
                printf '<!-- \377 -->%s\r\n' "$well_formed" >"$input"
                printf '%s\r\n' "$well_formed" >"$prior" ;;
        esac
        before=$(find examples/fixtures/edgar -type f -exec sha256sum {} + | sort)
        capture "$state" native env GBASIC_PATH=stdlib "$repo/gbasic" examples/mdna_sections_test.bas
        capture "$state" java env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
            org.gbasic.migration.examples.MdnaSectionsTest
        compare "$state" || exit
        test "$(find examples/fixtures/edgar -type f -exec sha256sum {} + | sort)" = "$before" || exit
    done
)
```

To repeat the three probes on copies of the tracked filings, run this
after the preceding block (which created the isolated working directory):

```bash
(
    cd "$out/fixture"
    dir=examples/fixtures/edgar
    for state in bom_both invalid_visible invalid_comment; do
        python3 - "$repo" "$state" <<'PY'
from pathlib import Path
import sys

repo, state = sys.argv[1:]
fixture_dir = Path("examples/fixtures/edgar")
for year in (2025, 2024):
    fixture = fixture_dir / f"tenk_crox_{year}_sample.htm"
    data = (Path(repo) / fixture).read_bytes()
    if state == "bom_both":
        data = b"\xef\xbb\xbf" + data
    elif year == 2025 and state == "invalid_visible":
        data = data.replace(b"Crocs", b"Cr\xe9cs")
    elif year == 2025 and state == "invalid_comment":
        data = data.replace(b"<!--XBRL", b"<!-- \xff XBRL", 1)
    fixture.write_bytes(data)
PY
        before=$(find "$dir" -type f -exec sha256sum {} + | sort)
        capture "tracked_$state" native env GBASIC_PATH=stdlib "$repo/gbasic" examples/mdna_sections_test.bas
        capture "tracked_$state" java env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
            org.gbasic.migration.examples.MdnaSectionsTest
        compare "tracked_$state" || exit
        test "$(find "$dir" -type f -exec sha256sum {} + | sort)" = "$before" || exit
    done
)
```

## Rule-to-test coverage

Method prefixes identify the test vectors in the corresponding spec.

| Rules | JUnit test and method prefixes |
|---|---|
| MD-R01–03 | `MdnaScheduleWaveTest.mdV01` through `mdV06`: tracked goldens, first-words selection, two file-read refusals, two missing-section refusals, BOM warning with read-only input, empty HTML refusal |
| MD-R01–02 (PR #56 follow-up) | `MdnaScheduleWaveTest.mdV07` through `mdV09`: one or two BOMs, malformed visible text, malformed comment; all three outcomes compared to native. `GbFsReadLinesTest`: byte preservation, line boundaries, distinct sites, a fresh warning scope, and unchanged input. |
| ST-R01–04 | `MdnaScheduleWaveTest.stV01`–`stV03`: golden checks, render-equal values and mismatch, injected interval violations and legal endpoints |
| CL-R01–03 | `MdnaScheduleWaveTest.clV01`: ordered placement, lunch, rollover and rejection |
| AS-R01–02 | `MdnaScheduleWaveTest.asV01`: full exact-slot grid around lunch |
| AL-R01–03 | `MoneyFinanceWaveTest.alV01`: PMT, guarded total, PV and NPER |
| AM-R01–04 | `MoneyFinanceWaveTest.amV01`–`amV02`: exact rows, sums and right-padding limits |
| IW-R01–05 | `MoneyFinanceWaveTest.iwV01`: NPV, percentages, bounded negative IRR and same-sign error trapped on stdout |
| DP-R01–05 | `MoneyFinanceWaveTest.dpV01`–`dpV02`: annual rows, full-life sum and right-padding limits |

## Checks and remaining gaps

- After the signed no-fast-forward merge of `d75081b6` (no conflicts) and the
  PR #56 fixes, `mvn -B verify`: `Tests run: 1272, Failures: 0, Errors: 0, Skipped: 0`;
  `BUILD SUCCESS`. The follow-up adds four JUnit tests. The full native gate
  was not rerun.
- Original batch JaCoCo: 230/239 changed production lines covered (96.2%). No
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
  errors. The Java byte decoder matches the probed UTF-8/ISO-8859-1 behavior,
  not libxml2's full handling of declared encodings.
- Rollback: revert this batch commit; no schemas, data migrations or external
  services are affected. Implementation and evidence are AI-assisted.
