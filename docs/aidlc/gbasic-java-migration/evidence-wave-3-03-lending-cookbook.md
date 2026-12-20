# Wave 3-03 evidence — lending cookbook

## Scope and traceability

- Ticket: `gbasic-java-migration`; [approved plan](plan.md), 2026-12-20.
- Branch: `devin/java-migration-wave-3-03-lending-cookbook`; initial implementation commit `1bc87ef6e588b95cd3206513094adaf9355e785c`. The same branch also contains the requested public `Lending.apply` follow-up.
- Base: `devin/1797735878-java-migration` at `7e47ca6094b184a3f6883b952525b7965594aa81`, the Wave 2 closeout. The final pre-check fetch and merge found the feature branch already current with that tip.
- Seven standalone Java 17 entry points under `org.gbasic.migration.examples.lending_cookbook`. Reuse `Lending` and `Accounting`. The follow-up preserves public signatures and corrects three event cases in `Lending`; the cookbook callers still use ordinary Money amounts. No original source or golden changes, new runtime dependencies, adapters, persistence, or external services.

## Verification

| Check | Result |
|---|---|
| Native build | `make -j4` built `gbasic`; `make -j4 dev` also completed, including the docs gate. Required Ubuntu development packages were present. |
| `./tests/run_lending_cookbook.sh` | `run_lending_cookbook: PASS=21 SKIP=0` |
| `./tests/run_lending.sh` | `run_lending: 14 checks, 0 failed`; Valgrind tier skipped (not installed). |
| `cd java && mvn -B verify` | `Tests run: 1616, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` after merging `1aca24b6`. Includes 13 `LendingCookbookTest`, 47 `LendingEventParityTest`, eight existing `LendingTest`, and 10 `Wave2AuditRefusalsTest` cases. |
| JaCoCo (initial batch and first follow-up) | Seven cookbook classes: 211/222 lines (95.0%), 26/40 branch outcomes (65.0%). First Lending follow-up: 38/39 changed executable lines (97.4%). The coverage tool reported no `.aidlc/config.yml`; measured line coverage exceeds the plan's default 80% threshold. |
| Data handling | `data-handling scan: clean (base origin/devin/1797735878-java-migration)`. Fixtures are synthetic amounts/dates and sample account codes only. |
| Security | Manual review: no dependency, network, persistence, process-launch, credential, or external input handling change in production code. No configured Snyk MCP or installed Snyk, Semgrep, or Gitleaks CLI; no automated security scan result. |
| Local end-to-end | Seven standalone subprocess runs on both runtimes; no web/UI, recording, or service setup applies. |

## Native/Java subprocess results

| Program / spec | Stdout vs native and tracked golden | Stderr native vs Java | Native / Java exit |
|---|---|---|---|
| [01_a_loan](../../specs/01_a_loan.md) | Byte-exact | Both empty | 0 / 0 |
| [02_servicing](../../specs/02_servicing.md) | Byte-exact | Both empty | 0 / 0 |
| [03_the_two_bases](../../specs/03_the_two_bases.md) | Byte-exact | Both empty | 0 / 0 |
| [04_the_waterfall](../../specs/04_the_waterfall.md) | Byte-exact | Both empty | 0 / 0 |
| [05_a_payoff_quote](../../specs/05_a_payoff_quote.md) | Byte-exact | Both empty | 0 / 0 |
| [06_underwriting](../../specs/06_underwriting.md) | Byte-exact | Both empty | 0 / 0 |
| [07_to_the_ledger](../../specs/07_to_the_ledger.md) | Byte-exact | Both empty | 0 / 0 |

Reproduce from the checkout root after building both runtimes. The Java processes use an isolated working directory and only their compiled classpath. The native oracles above also compare their cookbook outputs to the source goldens.

```sh
sudo apt-get install -y bison libpcre2-dev pkg-config libxml2-dev libcurl4-openssl-dev
make -j4
make -j4 dev
./tests/run_lending_cookbook.sh
./tests/run_lending.sh
(cd java && mvn -B verify)

repo=$PWD
run=$HOME/aidlc-e2e/gbasic-java-migration-wave-3-03/results
mkdir -p "$run"
for pair in '01_a_loan Example01ALoan' '02_servicing Example02Servicing' \
            '03_the_two_bases Example03TheTwoBases' '04_the_waterfall Example04TheWaterfall' \
            '05_a_payoff_quote Example05APayoffQuote' '06_underwriting Example06Underwriting' \
            '07_to_the_ledger Example07ToTheLedger'; do
  read -r stem class <<< "$pair"
  out=$run/$stem
  source=examples/lending_cookbook/$stem
  rc=0
  GBASIC_PATH=stdlib ./gbasic "$source.bas" > "$out.native.stdout" 2> "$out.native.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.native.status"
  rc=0
  (cd "$run" && env -u JDK_JAVA_OPTIONS java -cp "$repo/java/target/classes" \
    "org.gbasic.migration.examples.lending_cookbook.$class") > "$out.java.stdout" 2> "$out.java.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.java.status"
  diff -u "$source.out" "$out.native.stdout"
  for stream in stdout stderr status; do diff -u "$out.native.$stream" "$out.java.$stream"; done
done
```

No file artifacts are emitted by these seven programs. For the observable in-memory ledger side effect, the synthetic `post` caller on both runtimes checks an unchanged empty ledger before posting, two emitted entries (advance and receipt; no entry for the fee alone), and the signed debit/credit lines in encounter order. Native result:

```text
0|2
Loan advance
1200|debit|10000.00
1000|credit|-10000.00
Payment received
1000|debit|888.49
1200|credit|-763.49
4100|credit|-100.00
4200|credit|-25.00
2
```

## Rule-to-test mapping

| Rules | Java test / native oracle |
|---|---|
| L1–L3, S1–S3, B1–B3, W1–W3, P1–P3, U1–U3, G1–G3 | `standaloneOutputMatchesTrackedGoldenWithNoWarnings`, one case per program, and the subprocess comparisons above. Includes amortized vs daily-simple balances/interest, different waterfall allocations but conserved total, quote aging, unknown comparison, and ledger reconciliation. |
| L1 numeric kinds and default | `l1UsesExactAuthoredRateAndDefaultFrequency`: exact decimal rate, integer frequency, binary64 periodic rate. |
| L3, W3, P3 | `l3W3P3RefusalsHaveNativeCodeAndLocation`: `basis`, `over`, `past` native fixture modes. Asserts structured code, path, line, column and message independently. |
| S1 validation and order | `s1ValidatesRecordArrayAndEventDateBeforeProcessingPayment`: `record`, `principal`, `array`, `row`, `on`, `on_type`, `order`, `amount`. Bad date and ordering take precedence over bad amounts. |
| S2 empty/optional history and report formatting | `s2EmptyReplayAndFormattingEdges`: `empty` emits `10000.00|0|0.12` on native; Java also checks opt-out and no truncation at the helper's width. |
| U1, U3 | `u1U3MissingAndZeroIncomeAreUnknownRatherThanZero`: missing or zero income, unknown formatting and inexact ordinary ratio. |
| G2–G3 | `g2EntriesAreEmittedBeforePostingAndRetainSignedLines`: native `post` fixture above and Java ledger state, including receivable 9236.51 and balanced sheet. |
| [LND-R04/R05/R07](../../specs/lending.md), missing fields and deferred payment refusals | `LendingEventParityTest.matchesNativeRefusalFieldsAndProcessStreams`: six refusal fixtures check code, source, line, column, message and exact process streams/status. |
| [LND-R07/R08/R10](../../specs/lending.md), mixed fee state and downstream results | `LendingEventParityTest.matchesNativeSuccessfulResultsAndProcessStreams`: five fixtures check the text result, history, subsequent fee concatenation, payoff and entries with exact process streams/status. |
| [LND-R04/R05/R07/R08](../../specs/lending.md), event amount matrix | `LendingEventParityTest.matchesNativeAmountMatrix`: 32 kind/amount cells and four chained cases assert structured refusals or state, history and payoff, plus exact process streams/status. |

Supplementary probes are in [lending_cases.gbas](../../../java/src/test/resources/lending-cookbook/lending_cases.gbas). They are not in the deployed Java classpath. To reproduce the native diagnostics and compare structured fields with the corresponding JUnit assertions:

```sh
fixture=java/src/test/resources/lending-cookbook/lending_cases.gbas
run=$HOME/aidlc-e2e/gbasic-java-migration-wave-3-03/results
mkdir -p "$run"
./gbasic --check "$fixture"
for mode in basis over past record principal array row on on_type order amount empty post; do
  rc=0
  GBASIC_PATH=stdlib ./gbasic --json-diagnostics "$fixture" "$mode" \
    > "$run/$mode.native.stdout" 2> "$run/$mode.native.stderr" || rc=$?
  printf '%s\n' "$rc" > "$run/$mode.native.status"
done
(cd java && mvn -B -Dtest=LendingCookbookTest test)
```

## Public Lending follow-up

All rows below matched native and Java stdout, stderr and exit status byte-for-byte. Successful rows had empty stderr; refused rows had empty stdout and exactly the printed diagnostic on stderr. The numeric code and diagnostic positions were also captured with native `--json-diagnostics` and asserted as individually accessible Java exception fields.

| Fixture mode | Native and Java exit | Result or diagnostic |
|---|---|---|
| `kind` | 1 | 1003, `stdlib/lending.bas:254:13`: `unknown cannot be used as a condition` |
| `missing_amount` | 1 | 1003, `stdlib/lending.bas:222:9`: `unknown cannot be used as a condition` |
| `fee_amount` | 0 | `string\|0.001` |
| `fee_history` | 0 | Text fees progress through `0.001`, `0.001 + ` and `0.001 + 25.00` in three history entries; principal stays 10000.00, accrued interest reaches 100.00 and paid fees stay 0.00. |
| `fee_payoff` | 0 | Fees are string `0.001 + 25.00`, total is string `10100.000.001 + 25.00`; principal 10000.00, interest 100.00, and per diem 0.00 remain Money. |
| `fee_unknown` | 0 | After the preceding string fees, an absent fee amount yields `string\|0.001 + 25.00unknown`. |
| `fee_payment`, `fee_after_principal`, `fee_entries_payment` | 1 | 1003, `stdlib/lending.bas:222:14`: `money comparison requires money values`. Both waterfalls refuse when they reach the fees comparison; entry emission propagates it. |
| `fee_payment_text` | 1 | 1003, `stdlib/lending.bas:182:25`: `arithmetic operator '-' expected number but got string` (fees-first string/string comparison reaches subtraction). |
| `fee_entries` | 0 | One loan advance only: USD 10000.00 receivable debit and cash credit. |

Run from the checkout root after `mvn -B verify` under `java/`:

```sh
fixture=java/src/test/resources/lending-cookbook/lending_cases.gbas
run=$HOME/aidlc-e2e/gbasic-java-migration-wave-3-03/results
cp="$PWD/java/target/classes:$PWD/java/target/test-classes"
mkdir -p "$run"
./gbasic --check "$fixture"
for mode in kind missing_amount fee_amount fee_history fee_payoff fee_unknown fee_payment \
            fee_after_principal fee_payment_text fee_entries fee_entries_payment; do
  out=$run/followup-$mode
  rc=0
  GBASIC_PATH=stdlib ./gbasic "$fixture" "$mode" > "$out.native.stdout" 2> "$out.native.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.native.status"
  GBASIC_PATH=stdlib ./gbasic --json-diagnostics "$fixture" "$mode" \
    > /dev/null 2> "$out.native.json" || :
  rc=0
  (cd "$run" && env -u JDK_JAVA_OPTIONS java -cp "$cp" \
    'org.gbasic.migration.stdlib.LendingEventParityTest$Caller' "$mode") \
    > "$out.java.stdout" 2> "$out.java.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.java.status"
  for stream in stdout stderr status; do diff -u "$out.native.$stream" "$out.java.$stream"; done
done
```

### Event amount matrix (PR #58 review)

The numeric states are exact integer `1`, exact decimal `0.12500000000000001`, and binary64 `1.25e-1`; Money is USD 25.00 and the string is `"1"`. Native and Java matched stdout, stderr, and exit status in all 32 matrix cells and four chained cases (15 successes, 21 refusals). Successful cases exit 0 with empty stderr and print state (including rate), history, and a later payoff quote. Refusals exit 1 with empty stdout.

| Kind | Absent | Nothing | Unknown | String | Integer | Decimal | Binary64 | Money |
|---|---|---|---|---|---|---|---|---|
| `payment` | A | B | A | B | B | B | B | Applied; 25.00 paid to interest |
| `fee` | Unknown fees and total | C | Unknown fees and total | Text fees and total | D | D | D | Money fees and total |
| `rate_change` | Unknown rate | Nothing rate | Unknown rate | Text rate | Integer rate | Decimal rate | Binary64 rate | Money rate |
| Unrecognized kind | E | E | E | E | E | E | E | E |

Diagnostics (all in `stdlib/lending.bas`):

- **A** — 1003 at `222:9`: `unknown cannot be used as a condition`.
- **B** — 1003 at `222:14`: `money comparison requires money values`.
- **C** — 1003 at `258:47`: `cannot use '+' between money and nothing`.
- **D** — 1003 at `258:47`: `cannot use '+' between money and a plain number; money needs a currency -- write {USD}"0.00" rather than 0`.
- **E** — 2000 at `270:25`: `lending.apply: unknown event kind unrecognized -- use payment, fee or rate_change`.

In the four additional cases, an initial absent fee makes fees unknown. A subsequent Money or text payment refuses with A. A subsequent text fee changes the fees to `unknown1` and the total to `10200.00unknown1`; a subsequent `nothing` fee leaves the fees and total unknown. The first history row retains its unknown fees even when later fees become text. A rate change in the last event does not affect subsequent quote accrual: the native quote uses the original loan rate.

With `fixture`, `run`, and `cp` set as above, reproduce all 36 comparisons from the checkout root:

```sh
compare_matrix() {
  out=$run/$1-$2-$3
  rc=0
  GBASIC_PATH=stdlib ./gbasic "$fixture" "$@" > "$out.native.stdout" 2> "$out.native.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.native.status"
  GBASIC_PATH=stdlib ./gbasic --json-diagnostics "$fixture" "$@" \
    > /dev/null 2> "$out.native.json" || :
  rc=0
  (cd "$run" && env -u JDK_JAVA_OPTIONS java -cp "$cp" \
    'org.gbasic.migration.stdlib.LendingEventParityTest$Caller' "$@") \
    > "$out.java.stdout" 2> "$out.java.stderr" || rc=$?
  printf '%s\n' "$rc" > "$out.java.status"
  for stream in stdout stderr status; do diff -u "$out.native.$stream" "$out.java.$stream" || return; done
}
for kind in payment fee rate_change unrecognized; do
  for amount in missing nothing unknown string integer decimal binary64 money; do
    compare_matrix matrix "$kind" "$amount" || exit 1
  done
done
compare_matrix matrix_after_unknown_fee payment money &&
compare_matrix matrix_after_unknown_fee payment string &&
compare_matrix matrix_after_unknown_fee fee string &&
compare_matrix matrix_after_unknown_fee fee nothing
```

## Remaining gaps and rollback

No known differences remain in the requested event cases. There are no deferred programs or unrun adapter branches in this batch; no intentional Money divergence is introduced.

Reviewed Java callers of `Lending.apply`, `payoff` and `entries`: production call sites are these fixed-input cookbook examples. Their event amounts remain Money and their seven original subprocess outputs are unchanged. The central servicing API also continues to return Money for ordinary fee states.

Rollback is a revert of the batch or follow-up commits; no interpreted production code, stored data, or ledger outside a single process changes. Authored with Devin assistance under the approved plan; independent parity audit and human review remain separate from this implementation evidence.
