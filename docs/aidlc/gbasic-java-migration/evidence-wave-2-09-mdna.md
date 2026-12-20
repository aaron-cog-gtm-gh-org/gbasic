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

### PR #56 second review: declared encodings and empty FY2024

All successful charset probes exited 0 with empty stderr on both engines.
With a windows-1252 meta charset or Content-Type pragma, byte `80` produced
`mdna [22 chars]: ITEM 7. Results€ today`. With ISO-8859-1, `E9` printed
`é` and `80` printed U+0080. Declared UTF-8 decoded the Euro bytes
`E2 82 AC`; on malformed `E9 20 63 61 66 C3 A9 20 FF`, both engines
printed `é cafÃ© ÿ`. An unknown charset fell back to the lenient decoder.
The first meta declaration won over a later meta or a conflicting XML
declaration. Meta lookalikes in comments and scripts did not select the
charset.

Two differences remain:

- **XML-only charset:** Java honors the requested XML declaration when no
  meta declaration is present. With a lone XML `encoding="windows-1252"`,
  libxml2 2.9.13 printed U+0080 for byte `80`; Java printed `€`. Stderr,
  exit status, and the rest of stdout matched.
- **Accepted parser-message difference:** tracked FY2025 followed by empty
  FY2024 produced identical FY2025 stdout and exit 1. Both diagnostics began
  `runtime error at examples/../stdlib/mdna.bas:33:9: `. The native message
  was `xml: Tag ix:nonfraction invalid (line 8, column 2238306)`; Java reported
  `xml: could not parse HTML`.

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

Then run the second-review matrix from the checkout root. Together these
repro blocks make **35 comparisons**: 33 byte-exact on all three streams
and the two documented differences. An expanded rerun of the earlier BOM
and malformed-byte probes made 45 comparisons in total (43 byte-exact).

```bash
(
    cd "$out/fixture"
    python3 - "$repo" <<'PY'
import os
from pathlib import Path
import subprocess
import sys

repo = Path(sys.argv[1])
source = "examples/mdna_sections_test.bas"
folder = Path("examples/fixtures/edgar")
first, second = [folder / f"tenk_crox_{year}_sample.htm" for year in (2025, 2024)]
good = b"<p>ITEM 1A. Risk here ITEM 2. ITEM 7. Results today ITEM 8.</p>\r\n"

def meta(name):
    return b'<meta charset="' + name + b'">'

def http(name):
    return b'<meta content="text/html; charset=' + name + b'" http-equiv="Content-Type">'

def xml(name):
    return b'<?xml version="1.0" encoding="' + name + b'"?>'

w, latin, utf, unknown = b"windows-1252", b"iso-8859-1", b"utf-8", b"unknown-charset"
bad_utf = b"\xe9 caf\xc3\xa9 \xff"
cases = {
    "windows-meta": (meta(w), b"\x80"),
    "windows-http": (http(w), b"\x80"),
    "windows-xml": (xml(w), b"\x80"),
    "latin1": (http(latin), b"\xe9"),
    "latin1-c1": (meta(latin), b"\x80"),
    "utf8-valid": (http(utf), b"\xe2\x82\xac"),
    "utf8-invalid": (http(utf), bad_utf),
    "utf8-invalid-meta": (meta(utf), bad_utf),
    "utf8-invalid-xml": (xml(utf), bad_utf),
    "utf8-invalid-c1": (http(utf), b"\x80"),
    "unknown": (http(unknown), b"\xe9"),
    "unknown-meta": (meta(unknown) + meta(w), b"\x80"),
    "script-decoy": (b"<script>" + meta(latin) + b"</script>" + meta(w), b"\x80"),
    "comment-decoy": (b"<!--" + meta(latin) + b"-->" + meta(w), b"\x80"),
    "http-no-equiv": (b'<meta content="text/html; charset=windows-1252">', b"\x80"),
    "meta-both-attrs": (b'<meta charset="windows-1252" http-equiv="Content-Type" '
                        b'content="text/html; charset=iso-8859-1">', b"\x80"),
    "windows-undefined": (meta(w), b"\x81"),
    "xml-meta": (xml(latin) + meta(w), b"\x80"),
    "xml-meta-http": (xml(latin) + http(w), b"\x80"),
    "meta-http": (meta(w) + http(latin), b"\x80"),
}
engines = {
    "native": [repo / "gbasic", source],
    "java": ["env", "-u", "JDK_JAVA_OPTIONS", "java", "-cp", repo / "java/target/classes",
             "org.gbasic.migration.examples.MdnaSectionsTest"],
}
inputs = {name: (prefix + good.replace(b"Results", b"Results" + raw), good)
          for name, (prefix, raw) in cases.items()}
inputs["actual-empty-second"] = ((repo / first).read_bytes(), b"")
count = 0
for name, (a, b) in inputs.items():
    first.write_bytes(a)
    second.write_bytes(b)
    captures = {}
    for engine, cmd in engines.items():
        result = subprocess.run(cmd, capture_output=True, env={**os.environ, "GBASIC_PATH": "stdlib"})
        captures[engine] = (result.stdout, result.stderr, result.returncode)
        for stream, value in zip(("stdout", "stderr", "status"),
                                 (result.stdout, result.stderr, f"{result.returncode}\n".encode())):
            Path("..", f"{name}.{engine}.{stream}").write_bytes(value)
        assert (first.read_bytes(), second.read_bytes()) == (a, b)
    native, java = captures["native"], captures["java"]
    if name == "windows-xml":
        assert native[1:] == java[1:] == (b"", 0)
        assert b"Results\xc2\x80 today" in native[0]
        assert java[0] == native[0].replace(b"Results\xc2\x80 today", b"Results\xe2\x82\xac today")
    elif name == "actual-empty-second":
        prefix = b"runtime error at examples/../stdlib/mdna.bas:33:9: "
        assert native[0] == java[0] and native[2] == java[2] == 1
        assert native[1] == prefix + b"xml: Tag ix:nonfraction invalid (line 8, column 2238306)\n"
        assert java[1] == prefix + b"xml: could not parse HTML\n"
    else:
        assert native == java, name
        assert native[1:] == (b"", 0), name
        count += 1
print(f"Charset/empty FY2024 repro: {count} byte-exact, {len(inputs) - count} documented differences")
PY
)
```

## Rule-to-test coverage

Method prefixes identify the test vectors in the corresponding spec.

| Rules | JUnit test and method prefixes |
|---|---|
| MD-R01–03 | `MdnaScheduleWaveTest.mdV01` through `mdV06`: tracked goldens, first-words selection, two file-read refusals, two missing-section refusals, BOM warning with read-only input, empty HTML refusal |
| MD-R01–02 (PR #56 follow-up) | `MdnaScheduleWaveTest.mdV07` through `mdV09`: one or two BOMs, malformed visible text, malformed comment; all three outcomes compared to native. `GbFsReadLinesTest`: byte preservation, line boundaries, distinct sites, a fresh warning scope, and unchanged input. |
| MD-R01–02 (second review) | `MdnaScheduleWaveTest.mdV10` compares the exact windows-1252 stdout, stderr and status; `GbXmlTest.htmlBytes*` exercises the declaration formats, precedence, and malformed-byte fallback. |
| ST-R01–04 | `MdnaScheduleWaveTest.stV01`–`stV03`: golden checks, render-equal values and mismatch, injected interval violations and legal endpoints |
| CL-R01–03 | `MdnaScheduleWaveTest.clV01`: ordered placement, lunch, rollover and rejection |
| AS-R01–02 | `MdnaScheduleWaveTest.asV01`: full exact-slot grid around lunch |
| AL-R01–03 | `MoneyFinanceWaveTest.alV01`: PMT, guarded total, PV and NPER |
| AM-R01–04 | `MoneyFinanceWaveTest.amV01`–`amV02`: exact rows, sums and right-padding limits |
| IW-R01–05 | `MoneyFinanceWaveTest.iwV01`: NPV, percentages, bounded negative IRR and same-sign error trapped on stdout |
| DP-R01–05 | `MoneyFinanceWaveTest.dpV01`–`dpV02`: annual rows, full-life sum and right-padding limits |

## Checks and remaining gaps

- After the second PR #56 review fixes, `mvn -B verify`:
  `Tests run: 1276, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`.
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
  errors. Java charset names and decoder behavior need not match libxml2
  for encodings or malformed markup outside the fixture matrix.
- Rollback: revert this batch commit; no schemas, data migrations or external
  services are affected. Implementation and evidence are AI-assisted.
