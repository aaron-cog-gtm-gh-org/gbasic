# Evidence: gbasic-java-migration Wave 3-01 — Automation Lab

## Scope and traceability

This batch ports six standalone Automation Lab recipes. The Java entry points
use the integrated Automation, Decision, Fake, Frame, Insight, Reasoning, and
Stats APIs. They do not load BASIC, call the interpreter, use JNI, write files,
or contact external services. The only dispatch is a simulated result record.

- Approved plan: [plan.md](plan.md), approved by the requesting user on 2026-12-20.
- Feature: `devin/java-migration-wave-3-01-automation-lab`; PR base:
  `devin/1797735878-java-migration`.
- Before branching, `git merge-base --is-ancestor` accepted the authorized Wave
  2 closeout `7e47ca6094b184a3f6883b952525b7965594aa81` on the fetched migration
  branch. The final fetch/integration reported `Already up to date.`
- No plan, original BASIC, golden, shared runtime, stdlib, build, or adapter
  changes. None of the assigned paths are deferred.

## Rule-to-test mapping

All rows include `Wave301AutomationLabTest.matchesTrackedStdoutAndLocatedStderr`
for the complete default transcript and once-per-site stderr. The additional
witnesses listed below cover internal behavior observable independently of the
printed narrative.

| Source stem and spec | Rule IDs | Additional JUnit witnesses |
| --- | --- | --- |
| [04_should_we_act](../../specs/04_should_we_act.md) | 04-R01–R05 | `rehearsalPrecedesApprovalAndPreviewDoesNotExecute`: approval alone cannot substitute for rehearsal. |
| [05_did_it_work](../../specs/05_did_it_work.md) | 05-R01–R04 | `sameCellDayMonthIsIndependentOfWindow`: shared periods generate the same 720 rows; absent contributor is exact integer 0. |
| [07_how_much_evidence](../../specs/07_how_much_evidence.md) | 07-R01–R04 | `seedsProduceOrderedControlledEvidence`: exact printed unrounded values and inexact kind, controlled evidence order, date rollover. |
| [08_what_price](../../specs/08_what_price.md) | 08-R01–R04 | `priceDomainRetainsExactComparison`, `priceSweepRefusesIntervalDespiteDefinedEstimate`: boundary number kinds and interval refusal, including the defined point the interval invalidates. |
| [12_what_was_this_about](../../specs/12_what_was_this_about.md) | 12-R01–R06 | `poolingRefusalsPreserveMeasureBeforeIntervention`: caught fields for two different refusals and a pair with both mismatches. |
| [13_the_whole_loop](../../specs/13_the_whole_loop.md) | 13-R01–R06 | `wholeLoopPreviewHoldoutDispatchAndSettlement`, `wholeLoopUsesDeclaredScheduleAndCannotSizeOrdinaryMonth`: state, dispatch note and authority, pending retention, uncontrolled observation, no-evidence report, numeric kinds, caught sizing refusal. |

## Direct native/Java parity

Installed `bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev`;
ran `make dev -j4`. Supplementary suite `./tests/run_automation_lab.sh`:
`run_automation_lab: 13 checks, 0 failed`. The suite itself runs recipes 01
and 02; the six migrated recipes were run directly as follows. The working
directory is outside the checkout; symlinks preserve the native relative
diagnostic paths without copying any fixtures. No application artifacts were
produced by either implementation.

```bash
repo=$(git rev-parse --show-toplevel)
scratch=$(mktemp -d)
ln -s "$repo"/{gbasic,stdlib,examples} "$scratch/"
(
  cd "$scratch" || exit
  while read -r source class; do
    GBASIC_PATH=stdlib ./gbasic "examples/automation_lab/$source.bas" > native.out 2> native.err
    printf '%s\n' "$?" > native.status
    env -u JDK_JAVA_OPTIONS java -Xmx512m -cp "$repo/java/target/classes" \
      "org.gbasic.migration.examples.automation_lab.$class" > java.out 2> java.err
    printf '%s\n' "$?" > java.status
    cmp "examples/automation_lab/$source.out" native.out || exit
    for stream in out err status; do diff -u "native.$stream" "java.$stream" || exit; done
  done <<'PAIRS'
04_should_we_act Example04ShouldWeAct
05_did_it_work Example05DidItWork
07_how_much_evidence Example07HowMuchEvidence
08_what_price Example08WhatPrice
12_what_was_this_about Example12WhatWasThisAbout
13_the_whole_loop Example13TheWholeLoop
PAIRS
)
```

| Recipe | Stdout (native, Java and golden identical) | Stderr (byte-identical) | Native and Java status |
| --- | ---: | --- | ---: |
| 04 | 1,537 bytes | One [2102] warning, `04_should_we_act.bas:141:1`, local `show` shadows `frame.show` | 0 |
| 05 | 1,656 bytes | Empty | 0 |
| 07 | 3,124 bytes | Empty | 0 |
| 08 | 1,481 bytes | Empty | 0 |
| 12 | 3,886 bytes | One [2102] note, `12_what_was_this_about.bas:224:1`, local `concat` shadows the builtin | 0 |
| 13 | 3,567 bytes | Empty | 0 |

### Targeted substitute callers

Use the scratch directory above. To reproduce the callable witnesses, make
four scratch-only BASIC programs using the indicated functions verbatim from
the recipe, plus a small `program main()` as described below. For the pooling
probe rename the local `concat` definition and its use in the caller to
`merge_evidence` (avoids the irrelevant shadowing note in that caller; the
standalone comparison above pins the note). The Java test witness has a
`main` for exactly these cases.

| ID | Probe file | Native main and copied functions |
| --- | --- | --- |
| 07 | `07_how_much_evidence.probe.bas` | Iterate `evidence_for(2, 0.35)` and print each record's `holdout`, `observed`, `effect`, each on its own line. Copy `evidence_for`, `noop`, `a_decision`. |
| 08 | `08_what_price.probe.bas` | Print `price_star(b)` for each `b` in `[-1, -1.00000000000000001, -2, -1e0]`. Copy `price_star`. |
| 12 | `wave301_pool_probe.bas` | Load decision; build manager/revenue with n=12, effect 0.35, seed 101. For each pair `["cut the price","revenue"]`, `["send a manager","days_to_pay"]`, `["cut the price","days_to_pay"]`, build the second campaign with n=12, effect 0.35, seed 303; calibrate the concatenation. Copy `campaign`, `noop`, `a_decision`, `finding_of`, renamed `concat`. |
| 13 | `wave301_ordinary_probe.bas` | Set `st.treated` to North/Electronics and East/Outdoor false; South/Home, North/Apparel and South/Outdoor true. Call `decide(finding_for(st, 13), unknown)`. Copy `collapse_month` through `a_context` and `cells` through `category_of`. |

For 12 and 13 use `on error goto next`; after each checked statement print
`string(error.code) + "|" + error.source + "|" + string(error.line) + "|" + string(error.column) + "|" + error.message`
inside `if error then`, then `error.clear()`.

```bash
cd "$scratch"
while read -r id probe; do
  GBASIC_PATH=stdlib ./gbasic "$probe" > native.out 2> native.err
  printf '%s\n' "$?" > native.status
  env -u JDK_JAVA_OPTIONS java -Xmx512m -cp "$repo/java/target/classes:$repo/java/target/test-classes" \
    org.gbasic.migration.examples.automation_lab.Wave301AutomationLabTest "$id" > java.out 2> java.err
  printf '%s\n' "$?" > java.status
  for stream in out err status; do diff -u "native.$stream" "java.$stream" || exit; done
done <<'PAIRS'
07 07_how_much_evidence.probe.bas
08 08_what_price.probe.bas
12 wave301_pool_probe.bas
13 wave301_ordinary_probe.bas
PAIRS
```

For all four probes, stdout matched, stderr was empty and status was 0.
07 printed `0.4`, `0.9`, `0.5`, `0.32`, `0.7799999999999999` and
`0.4599999999999999`; 08 printed `unknown`, `9.999999999999999e+17`, `20`,
`unknown`. Native caught `error.source` was `explicit error`, code 2000.
12 reported `stdlib/decision.bas:103:17`, `:96:17`, `:96:17` in that
order, and 13 reported `:170:17`. The JUnit tests assert each structured
field and the full native message.

## Verification and gaps

| Check | Result |
| --- | --- |
| `cd java && mvn -B verify` | `Tests run: 1542, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` (14 tests in this batch). |
| JaCoCo new production lines | 662/669 (98.95%), above the approved plan's 80% default. The coverage hook reported no `.aidlc/config.yml`. |
| Data handling | `data-handling scan: clean (base origin/devin/1797735878-java-migration)`. All inputs, labels, business records and outcomes are synthetic. |
| Security | Manual staged-diff review: no external input is consumed, no credentials or classified data, no network, files, process execution, storage, auth service, or cryptography in production additions. Snyk MCP/CLI, Semgrep and Gitleaks were not available; no automated SAST/SCA scan performed. |
| End to end | Six standalone CLI journeys plus four targeted callers, no services or UI. No screenshots/recordings applicable. |

There were no adapter-dependent branches and no default-run differences.
The standalone programs ignore arguments and have no externally supplied
record, array, index, seed, or Money inputs. The branch tests do not claim
parity for arbitrary malformed calls to the already-integrated stdlib.
The full two-lane native repository gate was not run for this Java-only
batch; the scoped native baseline and comparisons above were run.

Rollback: revert the additive batch change; the original examples, their
goldens, and upstream Java library APIs are unchanged. Authored by Devin
(AI-assisted); human review and the independent wave audit remain required.
