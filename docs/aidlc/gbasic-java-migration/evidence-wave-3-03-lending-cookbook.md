# Wave 3-03 evidence — lending cookbook

## Scope and traceability

- Ticket: `gbasic-java-migration`; [approved plan](plan.md), 2026-12-20.
- Branch: `devin/java-migration-wave-3-03-lending-cookbook`; initial implementation commit `1bc87ef6e588b95cd3206513094adaf9355e785c`. The same branch also contains the requested public `Lending.apply` follow-up.
- Base: `devin/1797735878-java-migration`, initially at Wave 2 closeout `7e47ca6094b184a3f6883b952525b7965594aa81`. Signed merge `8ad0246e` incorporates `1aca24b6`, still the base tip at the final fetch.
- Seven standalone Java 17 entry points under `org.gbasic.migration.examples.lending_cookbook`. Reuse `Lending` and `Accounting`. The Lending follow-up retains typed entry points and adds general-value overloads. No original source or golden changes, new runtime dependencies, adapters, persistence, or external services.

## Verification

| Check | Result |
|---|---|
| Native build | `make -j4` built `gbasic`; `make -j4 dev` also completed, including the docs gate. Required Ubuntu development packages were present. |
| `./tests/run_lending_cookbook.sh` | `run_lending_cookbook: PASS=21 SKIP=0` |
| `./tests/run_lending.sh` | `run_lending: 14 checks, 0 failed`; Valgrind tier skipped (not installed). |
| `cd java && mvn -B verify` | `Tests run: 4103, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS`. Includes all 2,481 generated Lending cases. |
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

### Generated public-API field matrix (PR #58 follow-up)

Commit `89c0e7f6` originally imported `GbOps` from PR #61's `fd265e2e`, without bringing in Credit or Deposits changes. The PR #58 review follow-up removes the imported entry points, leaving one shared implementation for PR #61 to adopt.

The remaining API consists of `Site`, `Comparison`, `Arithmetic`, `type`, `field`, `index`, `condition`, `count`, `compare`, `arithmetic`, `floor`, and `number`. The five disagreement probes were run with `./gbasic --json-diagnostics` on a three-line `program main()` with `  print <expression>` at line 2 and `end program` at line 3. `GbOpsTest.siteOperationsMatchNativeDisagreementProbes` pins the successful values and the three located diagnostic messages.

| Expression | Native result |
|---|---|
| `unknown + "1"` | Exit 0, prints `unknown1` |
| `[1]["id"]` | Exit 1, 1003 at 2:12, `indexing an array expected number but got string` |
| `({EUR}"1.00") + 1` | Exit 1, 1003 at 2:23, Money/number refusal with the `{EUR}"0.00"` hint |
| `({EUR}"1.00") = ({USD}"1.00")` | Exit 0, prints `false` |
| `12 / ({EUR}"1.00")` | Exit 1, 1003 at 2:12, Money/number refusal for `/` with the `{EUR}"0.00"` hint |

From the checkout root with the native interpreter built:

```sh
python3 tools/gen_lending_apply_matrix.py
(cd java && mvn -B -Dtest=LendingApplyMatrixTest test)
```

The generator sweeps all 11 public Lending functions. It varies arguments as well as fields inside loan records, event rows, chart and account-role records, and the nested chart account. The apply/payoff sweep also covers empty, fee, payment and daily-simple folds and rate changes followed by accrual. Values cover missing, nothing, unknown, text, exact integer, exact decimal, binary64, USD and EUR Money, array, record, date, boolean, duration and wide literals at or above 2^53, 2^63 and 2^64. The capture contains **2,481 cases: 1,118 successes and 1,363 refusals**. JUnit compares stdout including state, history and payoff, stderr, exit status and each diagnostic field. Only the generated caller's temporary filename is normalized. The run had **0 mismatches and 0 raw Java exceptions**.

| Reviewer probe | Native result |
|---|---|
| Money kind | 1003, `lending.bas:254:21`: `money comparison requires money values` |
| Array fee | 1003, `lending.bas:258:47`: `cannot use '+' between money and array` |
| EUR fee against USD dues | 1003, `lending.bas:258:47`: `cannot add money in different currencies (USD and EUR)` |
| EUR payment against USD dues | 1003, `lending.bas:222:14`: `cannot order money in different currencies (EUR and USD)` |
| Numeric principal 100, no events | Exit 0; balance 100, accrued 0, fees due 0 |
| `opened: nothing`, numeric row | 1003, `lending.bas:243:28`: `indexing expected array or record but got number` |
| Text rate, later fee | 2000, `finance.bas:35:13`: `finance.periodic expects the period rate as a number (0.05 is 5%)` |

## Remaining gaps and rollback

The generated matrix varies one field at a time; it is not an exhaustive combination of malformed fields and event sequences. Wide schedule terms use a refusing principal to avoid generating quadrillions of installments, so the sweep does not check successful materialization of those schedules. There are no deferred programs or unrun adapter branches in this batch; no intentional Money divergence is introduced.

Reviewed Java callers of `Lending.apply`, `payoff` and `entries`: production call sites are these fixed-input cookbook examples. Their event amounts remain Money and their seven original subprocess outputs are unchanged. The central servicing API also continues to return Money for ordinary fee states.

Rollback is a revert of the batch or follow-up commits; no interpreted production code, stored data, or ledger outside a single process changes. Authored with Devin assistance under the approved plan; independent parity audit and human review remain separate from this implementation evidence.
