# Evidence: gbasic-java-migration — wave-2-02-forensics

## Summary

Port the five offline forensics reports as Java 17 entry points. They read the
existing EDGAR fixtures and reuse the integrated Forensics and Fundamentals
models; the BASIC sources and tracked goldens are unchanged.

## Traceability

| Item | Value |
|---|---|
| Ticket / batch | gbasic-java-migration / wave-2-02-forensics |
| Approved plan | [plan.md](plan.md), Requesting user, 2026-12-20 |
| Plan changes after approval | None |
| Branch / initial tested code | devin/java-migration-wave-2-02-forensics / d4ab2493f8d1121e9c4000ead78ad001d7d4724f; see PR #52 follow-up below |
| Base | devin/1797735878-java-migration at f88d618b8189937513e1a7ac03e595ea50f088aa (the Wave 1 closeout and exact branch point) |
| Risk | Medium: report numbers and diagnostics; no writes, services or deployment changes |

## Acceptance criteria and rule mapping

All Java methods below are in JUnit's ForensicsExamplesParityTest, except
the pre-existing ForensicsTest for the integrated library.

| Source / spec | Rule IDs | Tests and native oracle |
|---|---|---|
| examples/forensics_beneish_test.bas / [spec](../../specs/forensics_beneish_test.md) | BEN-R01–04 | benV01BoeingReferenceCompositeAndFreshReadWithoutPpe: tracked golden, 2nd read/removal is in memory, fixture unchanged. benV02MissingEmptyAndUnknownRatioRefuseAtFirstFailingStatement: native lines 11, 14, 15 and nested library error. benV03BomWarnsAtEachReadWithoutChangingOutput: two native 2132 warnings. |
| examples/forensics_events_test.bas / [spec](../../specs/forensics_events_test.md) | EVT-R01–03 | evtV01GroupedRowsWindowAndSingleFiling: tracked golden. evtV02EmptyFrameStillRunsMonitor: native zero counts plus unchanged one-filing alarm. evtV03MissingMalformedAndShortSubmissionsDiagnostics: located read, decode and indexed-column refusals. |
| examples/forensics_flags_test.bas / [spec](../../specs/forensics_flags_test.md) | FLG-R01–04 | flgV01SyntheticAndAppleCounts: tracked golden, including '-' for facts-only flags. flgV02AdditionalFilingAtInclusiveTenDayBoundary: native counts 11 and 3. flgV03LateRefusalPreservesEarlierStdout: first failure ordering plus native partial stdout before late I/O/field refusals. |
| examples/forensics_distress_test.bas / [spec](../../specs/forensics_distress_test.md) | DST-R01–04 | dstV01BookClassicAndDilution: tracked golden. dstV02MissingEarningsLeavesRatiosAndIngredientsUnknown: native unknowns without loss of other ratios. dstV03MissingMalformedAndEmptyFacts: native read/decode stack and absent rows, exact 2147483648 printed before late dilution refusal. |
| examples/forensics_scores_test.bas / [spec](../../specs/forensics_scores_test.md) | SCR-R01–04 | scrV01AppleAndJpmScores: tracked golden. scrV02MissingObservationInKnownSeriesDoesNotEraseOtherIngredients: native unknown gross profit/margin/score. scrV03SecondReadFailsBeforeFirstOutput: native read order and later empty JPM refusal. scrV04ExactOverflowAndUnknownRoundPreserveWarningAndPartialOutput: exact signed 64-bit inputs, binary64 mean, 2112 warning and following round refusal. |

## Verification

| Check | Observed result |
|---|---|
| Java 17 (initial batch) | mvn -B verify: "Tests run: 1144, Failures: 0, Errors: 0, Skipped: 0"; "BUILD SUCCESS". Batch suite 16/16; existing integrated ForensicsTest 4/4. |
| Native interpreter | make exited 0. The existing tests/run_examples.sh in a detached base worktree exited 0 (258 PASS lines, including all five forensics cases; one PostgreSQL case skipped because support was not built). |
| Initial changed-line coverage | 229/257 executable changed Java production lines covered (89.1%; target 80%). |
| Security scan | No Snyk integration or Snyk, Semgrep, or Gitleaks CLI available; no automated SAST/SCA result. Manual diff review below. |
| Data-handling scan | Two findings, both the same synthetic SEC accession string; rationale below. |
| Design/accessibility | Not applicable: standalone text reports, no UI. |
| End-to-end local | 37 native/Java command pairs, 0 differences in stdout, stderr or status. The read-only fixture also matched byte-for-byte after both processes. |

## Coverage

Enterprise coverage gate output: "has no .aidlc/config.yml; the aidlc coverage
gate does not apply." The branch measurement intersects added production lines
from the base diff with line counters in java/target/site/jacoco/jacoco.xml
(any covered instruction counts a line as covered).

| File | Changed executable lines covered |
|---|---:|
| ForensicsBeneishTest.java | 39/39 |
| ForensicsEventsTest.java | 18/18 |
| ForensicsFlagsTest.java | 37/40 |
| ForensicsDistressTest.java | 73/96 |
| ForensicsScoresTest.java | 39/39 |
| stdlib/Forensics.java | 23/25 |

## Security and data handling

The Java launchers read fixed fixture-relative paths and write only their two
process streams. They add no production process spawning, network, credentials,
dependencies or monetary arithmetic. The scoped upstream diagnostic change is
thread-local and restored in a finally block; it preserves prior standalone
library warning locations and leaves model calculations unchanged.

The enterprise scan (scan_diff.py with --base origin/devin/1797735878-java-migration)
reports two card-number pattern hits: docs/specs/forensics_events_test.md:20
and ForensicsEventsTest.java:38. Both are the exact synthetic SEC accession
from examples/forensics_events_test.bas:30: a zero filer prefix, a year and a
sequence. Neither is a card identifier. Inputs are tracked public SEC fixture
data or hand-written synthetic variants; no customer records are added.

## End-to-end validation

| Runtime | Revision / command |
|---|---|
| Native | Wave 1 branch point; make, then GBASIC_PATH=stdlib ./gbasic |
| Java | Tested code commit above; mvn -B verify, then java -cp java/target/classes |

| Default inputs | Stdout (native = Java = tracked golden) | Stderr (both) | Exit (both) |
|---|---:|---:|---:|
| Beneish | 454 bytes | 0 | 0 |
| Events | 893 bytes | 0 | 0 |
| Flags | 1374 bytes | 0 | 0 |
| Distress | 562 bytes | 0 | 0 |
| Scores | 755 bytes | 0 | 0 |

The other 32 pairs include missing and malformed fixture sets for each program;
valid empty frames; short required columns; a missing JPM fixture followed by
an empty JPM frame; Apple flags late failures; a BOM in Boeing; modified Apple,
Boeing, and synthetic fixtures; one FY with exact assets above 2^31−1; and
asset-sum overflow. Unknown filing accession also prints as "unknown" in Events,
not the "-" substitution used by Flags. Synthetic injection at 2024-05-11
exercises the 10-day boundary exactly. All warning/refusal cases compare exact
native stderr, and the test cases for late errors compare the stdout retained
before the error. No browser recording: there are no HTTP services or UI.

### Reproduce the comparisons

Run from the repository root after installing the native dependencies:

~~~bash
sudo apt-get update
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make
(cd java && mvn -B verify)

repo=$PWD
p=$(mktemp -d "$HOME/gbasic-forensics-parity.XXXXXX")
fixture=examples/fixtures/edgar
B=beneish_boeing_fixture.json
A=companyfacts_CIK0000320193.json
J=companyfacts_CIK0000019617.json
S=flags_synthetic_subs.json
F=flags_synthetic_facts.json
R=submissions_CIK0000320193.json
programs=(beneish events flags distress scores)

stage() {
  local case=$1 n
  mkdir -p "$p/$case/$fixture"
  ln -s "$repo/stdlib" "$p/$case/stdlib"
  for n in "${programs[@]}"; do
    ln -s "$repo/examples/forensics_${n}_test.bas" "$p/$case/examples/"
  done
}
pair() {
  local case=$1 n=$2 wd=$repo key=$2 status=0 suffix
  if [[ $case != default ]]; then wd="$p/$case"; key="$case.$n"; fi
  (cd "$wd" && GBASIC_PATH=stdlib "$repo/gbasic" "examples/forensics_${n}_test.bas") \
    >"$p/$key.native.out" 2>"$p/$key.native.err" || status=$?
  printf '%s\n' "$status" >"$p/$key.native.status"
  status=0
  (cd "$wd" && env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
    "org.gbasic.migration.examples.Forensics${n^}Test") \
    >"$p/$key.java.out" 2>"$p/$key.java.err" || status=$?
  printf '%s\n' "$status" >"$p/$key.java.status"
  for suffix in out err status; do
    diff -u "$p/$key.native.$suffix" "$p/$key.java.$suffix" || return
  done
  printf 'MATCH %s (exit %s)\n' "$key" "$status"
}

for n in "${programs[@]}"; do
  pair default "$n" || exit 1
  cmp "examples/forensics_${n}_test.out" "$p/$n.java.out" || exit 1
done

for case in missing empty malformed late missingjpm emptyjpm invalid bom one overflow readonly shape short dual variants weird; do
  stage "$case"
done
for f in "$B" "$F" "$A" "$J"; do
  printf '{"facts":{"us-gaap":{}}}\n' >"$p/empty/$fixture/$f"
  printf '{\n' >"$p/malformed/$fixture/$f"
done
printf '{"form":[],"filed":[],"accession":[],"period":[],"items":[]}\n' >"$p/empty/$fixture/$S"
printf '{\n' >"$p/malformed/$fixture/$S"
for n in "${programs[@]}"; do
  for case in missing empty malformed; do pair "$case" "$n" || exit 1; done
done

cp "$fixture/$F" "$fixture/$S" "$p/late/$fixture/"
cp "$fixture/$F" "$fixture/$S" "$fixture/$A" "$p/invalid/$fixture/"
printf '{}\n' >"$p/invalid/$fixture/$R"
cp "$fixture/$A" "$p/missingjpm/$fixture/"
cp "$fixture/$A" "$p/emptyjpm/$fixture/"
cp "$p/empty/$fixture/$J" "$p/emptyjpm/$fixture/"
(printf '\357\273\277'; cat "$fixture/$B") >"$p/bom/$fixture/$B"
cp "$fixture/$B" "$p/readonly/$fixture/"
printf '{}\n' >"$p/shape/$fixture/$B"
printf '{"form":["NT 10-K"],"filed":[],"accession":[]}\n' >"$p/short/$fixture/$S"
cp "$p/short/$fixture/$S" "$p/dual/$fixture/"
printf '{}\n' >"$p/dual/$fixture/$F"
printf '%s\n' '{"form":["NT 10-K","8-K"],"filed":[unknown,"2024-05-01"],"accession":[unknown,"123"],"items":["","4.02"]}' >"$p/weird/$fixture/$S"
python3 - "$p" "$fixture" "$B" "$A" "$J" "$S" "$F" "$R" <<'PY'
import json
import sys
from pathlib import Path

p, fixture, boeing, apple, jpm, subs, facts, real_subs = sys.argv[1:]
p = Path(p)
original = Path(fixture)

def write(case, name, value):
    (p / case / fixture / name).write_text(json.dumps(value, ensure_ascii=False))

def assets(*rows):
    values = [{"end": f"{year}-12-31", "fp": "FY", "val": value} for year, value in rows]
    return {"facts": {"us-gaap": {"Assets": {"units": {"USD": values}}}}}

write("one", apple, assets((2024, 2147483648)))
large = assets((2023, 9223372036854775807), (2024, 9223372036854775807))
for name in (apple, jpm):
    write("overflow", name, large)
for name in (apple, jpm, real_subs, facts, subs, boeing):
    data = json.loads((original / name).read_text())
    if name == apple:
        gaap = data["facts"]["us-gaap"]
        gaap.pop("RetainedEarningsAccumulatedDeficit")
        units = gaap["GrossProfit"]["units"]
        units["USD"] = [r for r in units["USD"] if (r["end"], r.get("fp")) != ("2025-09-27", "FY")]
    if name == subs:
        row = {"form": "8-K", "filed": "2024-05-11", "accession": "synthetic-pair", "period": "", "items": "5.02"}
        for column, value in row.items():
            data[column].append(value)
    if name == boeing:
        data["facts"]["us-gaap"].pop("PropertyPlantAndEquipmentNet")
    write("variants", name, data)
PY
for item in late:flags missingjpm:scores emptyjpm:scores invalid:flags bom:beneish one:distress \
  overflow:distress overflow:scores readonly:beneish shape:beneish short:events \
  dual:flags weird:events variants:beneish variants:distress variants:flags variants:scores; do
  pair "${item%:*}" "${item#*:}" || exit 1
done
cmp "$fixture/$B" "$p/readonly/$fixture/$B"
test "$(find "$p/readonly" -type f | wc -l)" -eq 1
~~~

The full native regression can be repeated in a separate worktree with
git worktree add --detach ../gbasic-forensics-native-check f88d618b followed by
(cd ../gbasic-forensics-native-check && ./tests/run_examples.sh).

## PR #52 follow-up: malformed input and structured refusals

`cd java && mvn -B verify`: `Tests run: 1152, Failures: 0, Errors: 0,
Skipped: 0`; `BUILD SUCCESS`. This includes 21 example parity tests,
seven Forensics library tests, and four Fundamentals library tests.

The native CLI and Java subprocesses matched independently on stdout, stderr
and exit status across 43 Events, 17 Distress, and one Flags case. The refused
submissions cases exit 1 with no stdout. The refused facts cases exit 1;
the late share-compensation refusal preserves the first seven Distress output
lines (394 bytes). Non-triggering wrong types, such as an empty record in
`form` with unusable unused columns, still succeed. In the Flags vector,
setting `filings.recent.form` to `{}` in the Apple submissions fixture
reports zero submissions and emits only facts-side flags
(`flgV04EmptyAppleFormRecordHasZeroRowsWithoutIndexing`). No original BASIC
sources or goldens were modified.

| Controlled input | Native location/message (all code 1003) | JUnit mapping |
|---|---|---|
| NT row with short filed/accession | `forensics.bas:738:37` / `739:35`: array index out of range | `evtV03...`, `submissionsRefusalsCarryNativeCodeAndCoordinates` |
| 5.02 filing with unparseable year/month/day | `forensics.bas:661:9` / `662:9` / `663:9`: number conversion failed: invalid numeric string | `evtV04...`, `submissionsRefusalsCarryNativeCodeAndCoordinates` |
| 5.02 filing missing month or day | `forensics.bas:662:25` / `663:25`: array index out of range | `evtV04...` |
| Mistyped submissions columns | `forensics.bas:729:9` / `922:14`: count: argument must be a string, array, or record; `735:25`, `738:37`, `739:35`, `923:23`: indexing a record expected string but got number, or indexing expected array or record but got <type> (string adds the `mid` hint) | `evtV05...` |
| Malformed taxonomy, tag, unit or fact row | `fundamentals.bas:71:17` / `82:9` / `108:13`: has: first argument must be a record; `81:9`: field access expects a record; `81:17`: unknown record field: units; `89:20`: array index out of range; `106:9`: for in expects an array, a file, an sql block or a csv source | `dstV05...`, `dstV06...`, `nestedFactRefusalKeepsFundamentalsCoordinatesForCallers` |
| Wrong model operand (string, boolean, record, nothing) | `forensics.bas:59:18`: arithmetic operator '/' expected number but got <type>; numeric text additionally warns at `56:14 [2122]` before refusal | `dstV05...` |
| Altman Classic API with malformed price frame | `forensics.bas:485:31` / `486:30` / `487:39`: indexing type or bounds refusal; `485:17`: count: argument must be a string, array, or record | `classicPriceFrameRefusalsFollowNativeIndexOrder` |

Four submissions and ten Classic price library probes also matched the
native caught code, line, column, and message. In particular the native
short-column error is `1003 738 37` (domain `indexing`), and invalid
year text is `1003 661 9` (domain `invalid conversion`). Java's
`GbError.source()` follows the migration convention of a source file path
rather than the native runtime's error domain.

To reproduce the CLI vectors, use `stage` and `pair` above with the JSON
recipes in `ForensicsExamplesParityTest` (review vectors EVT V04–05 and
DST V05–06). For example:

~~~bash
stage review-date
printf '%s\n' '{"form":["8-K"],"items":["5.02"],"filed":["not-a-date"]}' >"$p/review-date/$fixture/$S"
pair review-date events
stage review-facts
printf '%s\n' '{"facts":{"us-gaap":{"Assets":{"units":{}}}}}' >"$p/review-facts/$fixture/$A"
pair review-facts distress
~~~

For caught errors, load the same library in a native caller, use
`on error goto next` immediately before calling `forensics.events(frame)`
or `forensics.altman_classic(facts, prices)`, and print `error.code`,
`error.line`, `error.column` and `error.message` inside `if error then`.
Compare those to the assertions in `ForensicsTest`. For the price probes,
use a single FY Assets row ending `2024-12-31`. Keep that date in the price
array to reach missing/short/wrong-type `close`; the same input with a
nonmatching date does not try to read `close`.

## Risks, gaps and rollback

No assigned paths were deferred. Comparisons cover fixed and selected
controlled fixtures, not every possible corrupted nested SEC record, item or
date, nor every arithmetic path in the two existing libraries. In particular,
the follow-up does not claim parity for arbitrary Java-only object types,
all malformed fact key/sort combinations, or all native `number()` text
spellings outside the documented date probes. The three reports that round
numeric values retain native rounding at their output sites; there are no
user-controlled exponents, money, or new adapter contracts.
Roll back the additive batch commits if needed. No migration, working data,
or operational rollback is needed.

## AI disclosure

Authored by Devin (AI) following the approved AIDLC plan. Human review and
independent parity audit are still required before merge.
