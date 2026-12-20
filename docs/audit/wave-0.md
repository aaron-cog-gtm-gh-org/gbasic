# Wave 0 independent parity audit

**Current verdict: PASS WITH GAPS at `d0cb2ec0`.** No blocking findings remain. The three untested cases are live httpbin and the two approved crypto program deferrals.

## Re-audit @ d0cb2ec0

Audited migration tip `d0cb2ec016096798340520d0cd90833c5aae7783`, merged into the audit branch as `7b2fd785`. This section supersedes the verdicts below; the earlier sections retain the original evidence and finding history.

| Finding | Current disposition | Independent evidence |
| --- | --- | --- |
| W0-04 — GOTO shadowing note | Resolved | `java/src/main/java/org/gbasic/migration/examples/GotoTest.java:9–10`: `GBASIC_PATH=stdlib ./gbasic examples/goto_test.gb` and Java now have byte-identical stdout and stderr and both exit 0. Stderr contains the native `[2102]` note at `examples/goto_test.gb:1:1`. The spec and existing golden test now cover both streams. |
| W0-05 — XLSX ampersand diagnostic | Accepted divergence; nonblocking | [.migration/progress.md:597–603](../../.migration/progress.md#wave-0-independent-audit-follow-up-pr-33) records the native libxml2 diagnostic and the deliberate decision not to reproduce it. The native diagnostic still occurs; Java stderr is empty and both still match the stdout golden. A disposable Java probe read back cell A3 from the generated workbook and returned `Brant & Sons`. |
| W0-09 — whole-request timeout | Resolved | `java/src/main/java/org/gbasic/migration/runtime/GbWebClient.java:214–229,265–295,331–365`: both transports now run within a shared caller deadline. The original GET redirect repro and its 3 s control matched native success/timeout outcomes. An otherwise identical PATCH probe selected the fallback transport and also matched. Slow body and stalled loopback TCP connect probes exercised both transports. |

W0-01 remains an accepted exact-money divergence, and W0-02, W0-03, W0-06, W0-07 and W0-08 remain resolved. The reason-phrase probe still produced `Status: 200 OK` and identical full output on the standard-method path. The documented fallback reason-phrase limitation remains outside the playground path.

### W0-09 regression evidence

Reran the exact redirect reproduction below: three redirects and a final response, each delayed by 250 ms. For both ordinary GET (`HttpURLConnection`) and PATCH (the `java.net.http` fallback), native and Java returned `200` with a 3 s budget and exited 1 with no stdout at 0.60 s. Native reported a libcurl timeout; Java reported `webclient request failed: Timeout was reached` in roughly 0.61 s measured inside the Java caller. These are semantically equivalent transport errors, not byte-identical diagnostics. The loopback server did not receive the final redirect target on any of the short-budget runs.

For slow body reads, the loopback server sent four bytes 250 ms apart. Both methods received the complete `xxxx` body at 3 s and timed out without returning a body at 0.60 s. For TCP connect, a disposable loopback listener did not accept connections and its queue was occupied; an independent TCP connect control also stalled. Native reported a connect timeout and both Java paths returned timeout at about 0.61 s. This did not test public-network or TLS-handshake behavior.

`WebclientPlaygroundTest.java:90–127` makes real loopback requests, asserts status and reason on the redirect control, asserts the timeout error on the original redirect scenario, and checks successful and timed-out body reads for GET and PATCH. It does not synthesize a transport result. The separate native/Java PATCH redirect and TCP-connect probes are audit evidence, not new repository tests.

### Scope and results

- `make -j4` completed; `./gbasic --version` reported `gBASIC (Good BASIC) 1.0.0-rc1+7b2fd785`. Reran all **188 original stdout goldens**: 187 byte-identical native/Java/golden executable comparisons, plus one source-transform golden in its owning `--add-uses` mode. That program's separate runtime baseline and the two other native CLI mode oracles also matched. The BAG and NACHA file artifacts remained byte-identical.
- Reran both native/Java WebClient playground fixture variants and all WebClient and SOAP suites in Maven. An additional real-transport SOAP 1.1 loopback smoke test used the default clients; the request path, content type, action header, XML body and result matched. Carried forward the 27 independent native library branch comparisons from the prior audit; none of their source files or added test assertions changed, and their Java tests ran again.
- Reviewed the seven-file fix diff: no stubs, TODO bodies, or golden-output echo. The constant GOTO note is the separately reproduced diagnostic of the unchanged fixture; stdout still comes from executing the Java implementation. Both original-file comparisons against `origin/master` show no modifications, deletions, renames, or type changes in original `.bas`, `.gb`, `.gbas`, or `.out` files; the 34 additions in those extensions are Java test resources.

```text
$ (cd java && mvn -B test)
[INFO] Tests run: 810, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

| Re-audit cases | PASS | FAIL | UNTESTED | Accepted divergence |
| --- | ---: | ---: | ---: | ---: |
| Primary (225 manifest programs, including library branches and the loopback playground) | 224 | 0 | 0 | 1 |
| Supplemental (prior cases plus PATCH redirects, slow body, stalled connect and SOAP loopback) | 11 | 0 | 3 | 1 |
| **Total** | **235** | **0** | **3** | **2** |

The two accepted divergences are W0-01 and W0-05. The three untested cases are the live httpbin contract and the approved `crypto_kdf_test` and `password_hash_test` deferrals. The loopback tests do not assert live-service availability, payloads, or TLS negotiation.

## Re-audit @ 788c7bef

**Historical verdict: FAIL (fixes required).** At this tip, W0-09 was blocking; see the current re-audit above for its resolution.

Audited migration tip `788c7bef6723cc214cea41e31efecb7f70f7e5e8`, merged into this audit branch as `3cea28d6`. The approved Wave 0 scope is unchanged. No migration implementation, tests, original sources, or goldens were edited by the auditor.

| ID | Severity | Status | Location and independent result |
| --- | --- | --- | --- |
| W0-01 | HIGH | Accepted divergence; nonblocking | Reran the money probe below: native `9007199254.740992`, Java `9007199254.740993`; control `0.000003` in both. The exact Java result is the explicit policy in [CONVENTIONS.md:34](../../CONVENTIONS.md#gbasic-to-java-conventions) and [.migration/progress.md:573](../../.migration/progress.md#wave-0-independent-audit-follow-up-pr-33), and `RuntimeValuesTest.java:28` asserts the exact value and control. |
| W0-02 | MEDIUM | Resolved | `runtime/GbWebClient.java:232–240`: the independent HTTP/1.1 loopback rerun produced `Status: 200 OK` on both sides, with identical full stdout/stderr and exit 0. The no-reason variant still matches the tracked loopback golden. The documented fallback for PATCH and GET with a body still cannot expose a reason phrase; those methods are not used by the playground. See W0-09 for the transport regression. |
| W0-03 | MEDIUM | Resolved | `examples/ArrayCowTest.java:55`: reran the original program and compared both streams; Java now matches warning `[2125]` at `examples/array_cow_test.bas:12:5`; stdout and exit 0 still match. |
| W0-04 | LOW | Still present; nonblocking | `examples/GotoTest.java:8–16`: native still emits `[2102]` at `examples/goto_test.gb:1:1`; Java stderr is still empty. Stdout and exit match. |
| W0-05 | MEDIUM | Still present; nonblocking | `examples/xlsx_cookbook/Example14AReadableReport.java:27–36`: native still emits `part.xml:-1: error : unterminated entity reference            Sons`; Java does not. Stdout and exit match. This audit does not recommend reproducing the native XML escaping defect. |
| W0-06 | MEDIUM | Resolved | `examples/bag/Bag.java:449`: original `/dev/null` input sequence now prints `Could not load project: decode error: expected value at byte 0` and returns to the menu. Full stdout/stderr and exit 0 match. |
| W0-07 | MEDIUM | Resolved for the reported copy error | `examples/XlsxTryOpenTest.java:20–27`: the missing-directory probe gives identical empty stdout, located copy error at `examples/xlsx_try_open_test.bas:24:5`, and exit 1. With existing scratch directories both implementations still match the golden. |
| W0-08 | LOW | Resolved | `runtime/GbNumber.java:39–73`: audited parsing through decimal construction. An in-range exact nonzero decimal is parsed with `BigDecimal`, normalized, and converted to a scaled integer without parsing as binary floating point. Binary parsing is only used for inexact cases (including signed decimal zero), exponent notation, or out-of-range numbers. The original number-string program still matches the golden and native output (including `19.95`); the direct Java API returns exact `900719925474099.3`, also pinned by `RuntimeValuesTest.java:20`. |
| **W0-09** | **MEDIUM** | **New; blocking** | `runtime/GbWebClient.java:214–232` replaces the previous request deadline with per-connection and per-read timeouts. Native sets an overall transfer timeout in `src/eval.c:24481–24494`. The original spec exposes a request timeout at `examples/scratch/webclient_playground.bas:39–45`. With a 0.60 s timeout and a loopback redirect chain taking about 1 s, native and the previous Java adapter error; current Java returns status 200. |

### W0-09 reproduction

On a loopback-only HTTP fixture, serve `/0`, `/1`, and `/2` as 302 responses with a relative `Location` pointing to the next path; serve `/3` as 200. Delay each response by 250 ms before writing headers; send empty bodies. Run the following against `/0`, with redirects left at their default (enabled):

- Native: `load webclient`, then `r = webclient.request({url:"http://127.0.0.1:<port>/0", timeout:0.60})` and `print r.status`.
- Java: `GbWebClient.jdk().request(Map.of("url", url, "timeout", 0.60)).status()`, printing status only on success.

With a 3 s timeout, both completed the chain and printed `200` (control). With 0.60 s, native exited 1 with no stdout and `webclient request failed: Operation timed out ...`; Java at `788c7bef` exited 0 and printed `200` after the full chain. As a second control, the unchanged Java transport recompiled from `9083001c` and run with the same harness and 0.60 s timeout exited 1 with `webclient request failed: Timeout was reached`. The current code reaches `HttpURLConnection` on this ordinary GET; no single response delay exceeds the per-read timeout, even though the request exceeds the caller's budget. Preserve the whole-request deadline while retaining reason phrases.

### Re-audit scope and counts

- `make -j4` completed and `./gbasic --version` reported `gBASIC (Good BASIC) 1.0.0-rc1+3cea28d6`. The regression sweep covered all 225 manifest entries, including the Array COW, BAG, XLSX corpus, number-string, and WebClient playground paths.
- All **188 original stdout goldens** matched byte-for-byte: 187 three-way executable comparisons, plus the native source-transform golden checked in its owning `--add-uses` mode (the Java/native runtime output matched its separate baseline). The other two native CLI mode oracles also matched. The BAG and NACHA output files again matched byte-for-byte (10,092 and 95,380 bytes).
- Compared the native results for the **27 previously untested library branches** to the new, passing Java assertions. These are concrete value, error, or side-effect oracles; they call the Java APIs rather than echoing goldens. Native probes exercised: SHA-256 empty digest, OTP defaults, accounting kind refusal, ARI's numeric date pattern, estate schema DDL, unknown fundamentals concept, blank market symbol, missing ownership field, clause-probe `unknown`, heartbeat's negative decimal, text whitespace and punctuation, exact tools doubling, empty filetree, unknown PDF font, LLM round-limit refusal, NLQ deduplication, notation malformed array, missing persist parent, empty reasoning context, non-record rules stack, non-leap date difference, mismatched chart columns, sparse frame rows, zero-dimension matrix, multibyte finio terminator refusal, trimmed mail address, and SOAP escaping. These are one case per library, not exhaustive API parity. The Java test for chart and finio asserts refusal type, not diagnostic text.
- **Live httpbin remains UNTESTED, with an acceptable reason:** [progress.md](../../.migration/progress.md#wave-0-independent-audit-follow-up-pr-33) records that the external service and echoed payloads are not stable or controlled. Both live and loopback call the same `WebclientPlayground.run` with `GbWebClient.jdk()`; loopback exercises the GET, POST, custom-header POST, and 404 paths, including the status reason. It does not establish real TLS negotiation or live-service parity. The two approved crypto program deferrals remain UNTESTED.
- Reviewed the fix diff for TODO/stub bodies and golden echo; none found. The loopback test derives its status expectation from the tracked native baseline with `OK` substituted, which the independent native run confirmed. Compared both the merge-base and direct snapshots against `origin/master`: no modifications, deletions, renames, or type changes to original `.bas`, `.gb`, `.gbas`, or `.out` files; all 34 additions in those extensions are Java test resources.

```text
$ (cd java && mvn -B test)
[INFO] Tests run: 807, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

| Re-audit cases | PASS | FAIL | UNTESTED | Accepted divergence |
| --- | ---: | ---: | ---: | ---: |
| Primary (includes one branch per library and the loopback playground) | 223 | 2 | 0 | 0 |
| Supplemental (original cases plus the redirect timeout) | 6 | 1 | 3 | 1 |
| **Total** | **229** | **3** | **3** | **1** |

The two primary failures are the unchanged, nonblocking GOTO and XLSX diagnostics. The supplemental failure is W0-09. The three UNTESTED cases are live httpbin and the two approved deferrals. W0-08 is a structural finding checked separately from the case counts.

## Original audit @ 9083001c

The findings, counts, and per-program outcomes below are the historical baseline. For current results, use the re-audit table above: Array COW and all 27 former library UNTESTED rows are now PASS for the cases sampled.

**Original verdict: FAIL (fixes required).** The Java suite was green, and every original stdout golden matched byte-for-byte in the mode that owns it. Additional native comparisons found an exact-money result divergence, observable error/diagnostic differences, and a WebClient response difference.

- Migration tip: `9083001c95fa729f3a3d9006fd96d77dde8e6a0c`; master: `58c96c9a432c9b7a154f2a48578509b2255543ae`.
- Scope: all 32 `wave-0-*` batches in [batches.json](../../.migration/batches.json), the two explicitly approved deferrals, [inventory](../../.migration/inventory.md), [progress](../../.migration/progress.md), [conventions](../../CONVENTIONS.md), and the [approved plan](../aidlc/gbasic-java-migration/plan.md). Used the independent `parity-audit` procedure with gBASIC semantics (zero-based arrays, copy semantics, distinct missing values and operation-specific numeric behavior), not PRO/5 runtime conventions. No separate customer cases were supplied.
- No Java, tests or original goldens were modified.

## Completeness and execution

| Item | Expected | Evidence |
| --- | ---: | --- |
| Active Wave 0 units (see per-program table) | 225 | 225 original sources, declared Java targets, matching specs and mapped Java tests. Test presence is not a claim that each spec branch is covered. |
| Units with a manifest sibling golden | 188 | 187 executed as programs and matched across native, Java and tracked stdout bytes; the remaining golden is for the interpreter's `--add-uses` source transformation, and matched there. That program's Java execution matched its separate runtime baseline. |
| Active Wave 0 units without a manifest sibling golden | 37 | 27 are libraries (Java API tests, no equivalent direct CLI invocation); 10 are executables with fixture/branch oracles or a direct native oracle. |
| Explicitly approved deferrals | 2 | `examples/crypto_kdf_test.bas` and `examples/password_hash_test.bas`: scrypt/yescrypt library approval pending ([progress](../../.migration/progress.md#2026-12-20--approved-adapter-deferrals-pr-13)). Both outside active batches and **UNTESTED**. |
| Other inventory Wave 0 units outside active batches | 92 | The inventory's original proposed adapter tracks; not silently counted as converted, and not part of the requested active-batch audit. |
| Original source and golden changes since master | 0 | Both `git diff origin/master...HEAD --stat -- '*.bas' '*.gb' '*.gbas' '*.out'` and the direct snapshot comparison were inspected. Scope-wide diff had 34 additions, all new Java test resources; no modifications, deletions, renames or type changes to existing files. |

`make -j4` initially stopped at `make: bison: No such file or directory`. After provisioning native dependencies, it completed and `./gbasic --version` reported `gBASIC (Good BASIC) 1.0.0-rc1+9083001c`. `./gbasic --modules` included libcrypto, libcurl, libxml2 and XLSX. Maven Central served rate-limit bodies; the Google Central mirror in user-level Maven settings resolved that without editing the repository.

```text
$ (cd java && mvn -B test)
[INFO] Tests run: 776, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The direct comparison ran each standalone program with `GBASIC_PATH=stdlib ./gbasic <source> [args]` and `java -cp java/target/classes <manifest package>.<class> [args]`, using copied fixtures where writes were possible. Compared stdout and stderr byte-for-byte (no trimming or newline conversion), plus exit codes; configured UTC and the env fixture, used the repo's stdin seeds, and passed existing separate scratch directories to the XLSX corpus program. The WebClient baseline used the same loopback response data as the tracked fixture, with only the base URL redirected in a disposable copy and the server made concurrent to handle persistent connections. No public endpoint was used. For BAG demo generation and the default NACHA generator, both written files matched byte-for-byte (10,092 and 95,380 bytes, respectively). Other side effects were not independently diffed exhaustively. No full native gate or exhaustive independent rerun of library exports and all spec vectors was performed.

**Case counts:** 225 primary active-program rows: **195 PASS, 3 FAIL, 27 UNTESTED**. Supplemental cases below: **3 PASS, 4 FAIL, 3 UNTESTED**. Total **198 PASS, 7 FAIL, 30 UNTESTED**. The Java suite's 776 cases are not added to those counts. A stdout match does not convert a diagnostic failure into PASS.

## Findings

Java paths below are relative to `java/src/main/java/org/gbasic/migration/`. For the executable commands below, set `CP=java/target/classes` at the repository root after building and substitute the full manifest class name for `<class>`.

| ID | Severity | Blocking | Java file:line | Basic file:line | Reproduction and expected vs actual |
| --- | --- | --- | --- | --- | --- |
| W0-01 | HIGH | Yes | `runtime/Money.java:82–84,166–169` | `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas:21–24`; native dispatch `src/eval.c:49530–49544` | Run the money probe below. Native `9007199254.740992`; Java `9007199254.740993`. Control scalar `3` yields `0.000003` on both. Native supplies the cached double for a number scalar even when tagged exact; Java uses the exact scalar. The money itself stays fixed-point on Java. This needs a parity-policy decision, not silently introducing floating-point money arithmetic. |
| W0-02 | MEDIUM | Yes | `runtime/GbWebClient.java:257`; `examples/scratch/WebclientPlayground.java:32` | `examples/scratch/webclient_playground.bas:11–12` | Run the loopback fixture with an ordinary HTTP/1.1 reason phrase as described below. Native `Status: 200 OK`; Java `Status: 200 ` (trailing space). The fixture suppressing the reason phrase passed byte-for-byte, so it does not cover this case. |
| W0-03 | MEDIUM | Yes | `examples/ArrayCowTest.java:37–41` | `examples/array_cow_test.bas:11–13` | Run both default entry points. Native emits warning `[2125]` at `:12:5` for mutating the copy without returning the array; Java stderr is empty. Both stdout streams match the golden; both exit zero. |
| W0-04 | LOW | No | `examples/GotoTest.java:8–16` | `examples/goto_test.gb:1` | Run both default entry points. Native emits note `[2102]` at `:1:1` for shadowing builtin `normalize`; Java stderr is empty. Both stdout streams match the golden; both exit zero. |
| W0-05 | MEDIUM | No | `examples/xlsx_cookbook/Example14AReadableReport.java:27–36`; `runtime/GbXlsx.java:1211–1219,1391–1392` | `examples/xlsx_cookbook/14_a_readable_report.bas:15–23`; `src/modules/xlsx.c:7049–7050` | Run both default entry points. Native libxml2 emits `part.xml:-1: error : unterminated entity reference            Sons`; Java emits no stderr and explicitly escapes the ampersand. Both stdout streams match the golden, which never inspects the affected supplier cell. A native write defect should not be reproduced in Java without an explicit decision; document/cover the divergence. |
| W0-06 | MEDIUM | Yes | `examples/bag/Bag.java:259–260,288–289,448–449` | `examples/bag/bag.bas:377–379,392–396` | Pipe `printf 'n\n10\n/dev/null\n8\n'` into both entry points. Native prints `Could not load project: decode error: expected value at byte 0`; Java prints `Could not load project: decode: expected value at byte 0`. Both recover and print `Goodbye.` Existing coverage checks a missing file, not an empty malformed project. |
| W0-07 | MEDIUM | Yes | `examples/XlsxTryOpenTest.java:24–29`; `examples/WorkbookExample.java:28` | `examples/xlsx_try_open_test.bas:18–24` | Pass a nonexistent scratch dir (e.g. `audit-corpus` inside a fresh working copy). Both exit 1 with no stdout; native emits a located `could not copy file: examples/fixtures/xlsx/basic.xlsx -> audit-corpus/good.xlsx`; Java emits an uncaught `UncheckedIOException` stack trace. With existing empty scratch dirs the three-way golden diff passes. |
| W0-08 | LOW | Yes | `runtime/GbNumber.java:51–62` | `examples/number_string_modifier_test.bas:4–5`; [numeric convention](../../CONVENTIONS.md#gbasic-to-java-conventions) lines 17–24 | Inspect `GbNumber.parse("19.95")`: it performs a binary parse and tests that result before constructing the exact decimal from original text. The requested structural check forbids use of double on the exact parse path. The returned mantissa here is not derived from the double; no output mismatch is claimed for this in-range decimal. |

### Targeted reproduction

Use an isolated directory for writable tests. To reproduce W0-01, put this probe in a disposable file and run `GBASIC_PATH=stdlib ./gbasic /path/to/probe.bas`:

```basic
m{USD}= "0.000001"
print money.text(m * 9007199254740993)
print money.text(m * 3)
```

Run the matching API calls in `jshell --class-path java/target/classes`:

```java
import org.gbasic.migration.runtime.*;
System.out.println(Money.of("USD", "0.000001").multiply(GbNumber.parse("9007199254740993")).text());
System.out.println(Money.of("USD", "0.000001").multiply(GbNumber.parse("3")).text());
```

For W0-02, use the [loopback fixture](../../java/src/test/resources/fixtures/webclient_playground/server.py). In a disposable copy with its JSON data, switch `HTTPServer` to `ThreadingHTTPServer`. For the edge case replace `self.send_response_only(code, "")` with `self.send_response_only(code)`. Run a temporary copy of the Basic program with the base URL set to the loopback port, and call package-visible `WebclientPlayground.run(base, GbWebClient.jdk())` from a Java driver in that package; compare byte-for-byte. The unmodified reason-phrase behavior of the fixture is the baseline.

## Spec and test review

- [Array COW](../specs/array_cow_test.md) line 8 and [GOTO](../specs/goto_test.md) line 9 say no stderr; the native build produced `[2125]` and `[2102]`, respectively. Correct the specs and decide which diagnostics must be preserved, rather than treating the stdout fixtures as the entire contract.
- [XLSX report](../specs/Example14AReadableReport.md) EX14-R03 describes nine typed cells but omits the native libxml2 error for the supplier text. Its golden reports only four cell kinds/formats, none for A3. [XLSX corpus](../specs/xlsx_try_open_test.md) should say the initial scratch directory must already exist and identify the observable untrapped copy failure.
- [Money arithmetic](../specs/03_arithmetic_keeps_the_cents.md) confirms fixed-point storage and correct small-scalar examples; it does not record the native exact-tagged scalar conversion above `2^53`. The full-transfer result (not just two-decimal display) discriminates the edge. Actual Java money representation and arithmetic inspected use scaled integers or decimal arithmetic; converting an already-inexact input at the boundary is distinct. Binary division and documented binary fallback for inexact/overflowing gBASIC numbers were not treated as defects. W0-08 is a separate convention issue.
- [WebClient](../specs/WebclientPlayground.md) already lists the HTTP/1.1 reason-phrase difference; W0-02 independently reproduces it. Live endpoint behavior and the other transport differences documented there were not independently run.
- Scanned production Java for placeholder bodies and golden-file reads, and inspected the byte-asserting harness and representative branch tests. No general-purpose golden echo or TODO body turned up. The constant diagnostic in `AddUsesTest.java:8–13` models an unchanged source that always fails at the first unbound call; the independent direct run matched status, stderr, and empty stdout. It is not the source-rewriting CLI. BAG's bundled engine text is used to generate a variable artifact, not to replay its console golden, as shown by the artifact comparison and the add/list tests. For reviewed findings, the gaps are specific to uncovered inputs/diagnostics, not invalidated by the green stdout assertions. The table maps suite coverage per unit; it is not exhaustive proof of every spec branch, network seam or filesystem side effect.

## Supplemental case results

| Case | Oracle | Outcome | Evidence |
| --- | --- | --- | --- |
| `add_uses_test --add-loads` | `examples/add_loads_test.out` | PASS | Native `cmp`, identical stdout bytes. |
| `add_uses_test --add-uses` | `examples/add_uses_insert_test.out` | PASS | Native `cmp`, identical stdout bytes. |
| `add_uses_builtins_test --add-uses` | `examples/add_uses_builtins_test.out` | PASS | Native `cmp`, identical stdout bytes. |
| Exact-tagged scalar over `2^53` | Native money probe | FAIL | W0-01; transfer differs by one USD millionth. |
| WebClient HTTP/1.1 with reason | Loopback native | FAIL | W0-02; drops `OK`. |
| BAG empty project refusal | Native source | FAIL | W0-06; drops `error` from decode diagnostic. |
| XLSX nonexistent scratch directory | Native source | FAIL | W0-07; stack trace replaces located copy diagnostic. |
| WebClient live httpbin contract | Public endpoint; no stable oracle | UNTESTED | Audit used loopback only. |
| `crypto_kdf_test` | Approved deferral | UNTESTED | Pending library approval. |
| `password_hash_test` | Approved deferral | UNTESTED | Pending library approval. |

## Per-program primary case results

PASS here means the primary native/Java comparison matched. FAIL points to the finding above. UNTESTED here means this is a library without a direct CLI entry point: the listed Java API test ran in Maven, but no independent native API parity sweep was run. Java classes map to the exact packages in the batch manifest. Test class references identify review entry points, not exclusive test ownership.

| Original program | Spec | Java target | Java test references | Native/Java case |
| --- | --- | --- | --- | --- |
| `examples/array_append_prepend_test.bas` | [array_append_prepend_test.md](../specs/array_append_prepend_test.md) | `ArrayAppendPrependTest` | ArraysRecordsGoldenTest | PASS |
| `examples/array_cow_test.bas` | [array_cow_test.md](../specs/array_cow_test.md) | `ArrayCowTest` | ArraysRecordsGoldenTest | FAIL W0-03 |
| `examples/array_insert_remove_test.bas` | [array_insert_remove_test.md](../specs/array_insert_remove_test.md) | `ArrayInsertRemoveTest` | ArraysRecordsGoldenTest | PASS |
| `examples/array_reverse_test.bas` | [array_reverse_test.md](../specs/array_reverse_test.md) | `ArrayReverseTest` | ArraysRecordsGoldenTest | PASS |
| `examples/array_sort_test.bas` | [array_sort_test.md](../specs/array_sort_test.md) | `ArraySortTest` | ArraysRecordsGoldenTest | PASS |
| `examples/array_take_test.bas` | [array_take_test.md](../specs/array_take_test.md) | `ArrayTakeTest` | ArraysRecordsGoldenTest | PASS |
| `examples/array_unique_test.bas` | [array_unique_test.md](../specs/array_unique_test.md) | `ArrayUniqueTest` | ArraysRecordsGoldenTest | PASS |
| `examples/chained_method_test.bas` | [chained_method_test.md](../specs/chained_method_test.md) | `ChainedMethodTest` | ArraysRecordsGoldenTest | PASS |
| `examples/constructor_test.bas` | [constructor_test.md](../specs/constructor_test.md) | `ConstructorTest` | ArraysRecordsGoldenTest | PASS |
| `examples/serialize_roundtrip_test.bas` | [serialize_roundtrip_test.md](../specs/serialize_roundtrip_test.md) | `SerializeRoundtripTest` | ArraysRecordsGoldenTest | PASS |
| `examples/count_builtin_test.bas` | [count_builtin_test.md](../specs/count_builtin_test.md) | `CountBuiltinTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/dynamic_record_access_test.bas` | [dynamic_record_access_test.md](../specs/dynamic_record_access_test.md) | `DynamicRecordAccessTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/has_builtin_test.bas` | [has_builtin_test.md](../specs/has_builtin_test.md) | `HasBuiltinTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/keyword_field_test.bas` | [keyword_field_test.md](../specs/keyword_field_test.md) | `KeywordFieldTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/nested_array_mutation_test.bas` | [nested_array_mutation_test.md](../specs/nested_array_mutation_test.md) | `NestedArrayMutationTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/nested_lvalue_test.bas` | [nested_lvalue_test.md](../specs/nested_lvalue_test.md) | `NestedLvalueTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/pbi_constructor_depth_test.bas` | [pbi_constructor_depth_test.md](../specs/pbi_constructor_depth_test.md) | `PbiConstructorDepthTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/pbi_cow_test.bas` | [pbi_cow_test.md](../specs/pbi_cow_test.md) | `PbiCowTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/pbi_derive_test.bas` | [pbi_derive_test.md](../specs/pbi_derive_test.md) | `PbiDeriveTest` | PrototypeArraysRecordsParityTest | PASS |
| `examples/pbi_nested_array_test.bas` | [pbi_nested_array_test.md](../specs/pbi_nested_array_test.md) | `PbiNestedArrayTest` | ArraysRecordsParityTest | PASS |
| `examples/pbi_policy_parse_test.bas` | [pbi_policy_parse_test.md](../specs/pbi_policy_parse_test.md) | `PbiPolicyParseTest` | ArraysRecordsParityTest | PASS |
| `examples/record_helpers_test.bas` | [record_helpers_test.md](../specs/record_helpers_test.md) | `RecordHelpersTest` | ArraysRecordsParityTest | PASS |
| `examples/record_keyword_keys_test.bas` | [record_keyword_keys_test.md](../specs/record_keyword_keys_test.md) | `RecordKeywordKeysTest` | ArraysRecordsParityTest | PASS |
| `examples/record_method_dispatch_test.bas` | [record_method_dispatch_test.md](../specs/record_method_dispatch_test.md) | `RecordMethodDispatchTest` | ArraysRecordsParityTest | PASS |
| `examples/record_string_keys_test.bas` | [record_string_keys_test.md](../specs/record_string_keys_test.md) | `RecordStringKeysTest` | ArraysRecordsParityTest | PASS |
| `examples/record_test.gb` | [record_test.md](../specs/record_test.md) | `RecordTest` | ArraysRecordsParityTest | PASS |
| `examples/this_method_test.bas` | [this_method_test.md](../specs/this_method_test.md) | `ThisMethodTest` | ArraysRecordsParityTest | PASS |
| `examples/consider_test.bas` | [consider_test.md](../specs/consider_test.md) | `ConsiderTest` | ConsiderTestTest | PASS |
| `examples/do_loop_test.bas` | [do_loop_test.md](../specs/do_loop_test.md) | `DoLoopTest` | DoLoopTestTest | PASS |
| `examples/else_if_test.bas` | [else_if_test.md](../specs/else_if_test.md) | `ElseIfTest` | ElseIfTestTest | PASS |
| `examples/error_test.gb` | [error_test.md](../specs/error_test.md) | `ErrorTest` | ErrorTestTest | PASS |
| `examples/for_each_test.bas` | [for_each_test.md](../specs/for_each_test.md) | `ForEachTest` | ForEachTestTest | PASS |
| `examples/for_range_test.bas` | [for_range_test.md](../specs/for_range_test.md) | `ForRangeTest` | ForRangeTestTest | PASS |
| `examples/gosub_and_for_counter_test.bas` | [gosub_and_for_counter_test.md](../specs/gosub_and_for_counter_test.md) | `GosubAndForCounterTest` | GosubAndForCounterTestTest | PASS |
| `examples/gosub_test.gb` | [gosub_test.md](../specs/gosub_test.md) | `GosubTest` | GosubTestTest | PASS |
| `examples/goto_test.gb` | [goto_test.md](../specs/goto_test.md) | `GotoTest` | GotoTestParityTest | FAIL W0-04 |
| `examples/if_else_test.bas` | [if_else_test.md](../specs/if_else_test.md) | `IfElseTest` | IfElseTestParityTest | PASS |
| `examples/inline_if_test.bas` | [inline_if_test.md](../specs/inline_if_test.md) | `InlineIfTest` | InlineIfTestParityTest | PASS |
| `examples/loop_syntax_test.bas` | [loop_syntax_test.md](../specs/loop_syntax_test.md) | `LoopSyntaxTest` | LoopSyntaxTestParityTest | PASS |
| `examples/negated_comparison_test.bas` | [negated_comparison_test.md](../specs/negated_comparison_test.md) | `NegatedComparisonTest` | NegatedComparisonTestParityTest | PASS |
| `examples/on_error_goto_next_test.bas` | [on_error_goto_next_test.md](../specs/on_error_goto_next_test.md) | `OnErrorGotoNextTest` | OnErrorGotoNextTestParityTest | PASS |
| `examples/while_break_continue_test.bas` | [while_break_continue_test.md](../specs/while_break_continue_test.md) | `WhileBreakContinueTest` | WhileBreakContinueTestParityTest | PASS |
| `examples/while_test.bas` | [while_test.md](../specs/while_test.md) | `WhileTest` | WhileTestParityTest | PASS |
| `examples/args_test.bas` | [args_test.md](../specs/args_test.md) | `ArgsTest` | CoreBuiltinsParityTest | PASS |
| `examples/builtin_test.bas` | [builtin_test.md](../specs/builtin_test.md) | `BuiltinTest` | CoreBuiltinsParityTest | PASS |
| `examples/env_builtin_test.bas` | [env_builtin_test.md](../specs/env_builtin_test.md) | `EnvBuiltinTest` | CoreBuiltinsParityTest | PASS |
| `examples/mod_concat_merge_test.bas` | [mod_concat_merge_test.md](../specs/mod_concat_merge_test.md) | `ModConcatMergeTest` | CoreBuiltinsParityTest | PASS |
| `examples/reflect_test.bas` | [reflect_test.md](../specs/reflect_test.md) | `ReflectTest` | CoreBuiltinsParityTest | PASS |
| `examples/stats_test.bas` | [stats_test.md](../specs/stats_test.md) | `StatsTest` | CoreBuiltinsParityTest | PASS |
| `examples/crypto_cipher_test.bas` | [crypto_cipher_test.md](../specs/crypto_cipher_test.md) | `CryptoCipherTest` | CryptoFixtureParityTest | PASS |
| `examples/crypto_test.bas` | [crypto_test.md](../specs/crypto_test.md) | `CryptoTest` | CryptoFixtureParityTest | PASS |
| `examples/secure_token_test.bas` | [secure_token_test.md](../specs/secure_token_test.md) | `SecureTokenTest` | CryptoFixtureParityTest | PASS |
| `stdlib/crypto.bas` | [crypto.md](../specs/crypto.md) | `Crypto` | CryptoParityTest | UNTESTED |
| `stdlib/otp.bas` | [otp.md](../specs/otp.md) | `Otp` | OtpParityTest | UNTESTED |
| `examples/dir_test.gb` | [dir_test.md](../specs/dir_test.md) | `DirTest` | FileExamplesParityTest | PASS |
| `examples/directory_management_test.gb` | [directory_management_test.md](../specs/directory_management_test.md) | `DirectoryManagementTest` | FileExamplesParityTest | PASS |
| `examples/file_counts_test.bas` | [file_counts_test.md](../specs/file_counts_test.md) | `FileCountsTest` | FileExamplesParityTest | PASS |
| `examples/file_management_test.gb` | [file_management_test.md](../specs/file_management_test.md) | `FileManagementTest` | FileExamplesParityTest | PASS |
| `examples/file_overwrite_test.gb` | [file_overwrite_test.md](../specs/file_overwrite_test.md) | `FileOverwriteTest` | FileExamplesParityTest | PASS |
| `examples/file_test.gb` | [file_test.md](../specs/file_test.md) | `FileTest` | FileExamplesParityTest | PASS |
| `examples/lock_cleanup_test.gb` | [lock_cleanup_test.md](../specs/lock_cleanup_test.md) | `LockCleanupTest` | FilesPathsParityTest | PASS |
| `examples/lock_test.gb` | [lock_test.md](../specs/lock_test.md) | `LockTest` | FilesPathsParityTest | PASS |
| `examples/nap_fs_test.gb` | [nap_fs_test.md](../specs/nap_fs_test.md) | `NapFsTest` | FilesPathsParityTest | PASS |
| `examples/path_builtins_test.bas` | [path_builtins_test.md](../specs/path_builtins_test.md) | `PathBuiltinsTest` | FilesPathsParityTest | PASS |
| `examples/path_utilities_test.gb` | [path_utilities_test.md](../specs/path_utilities_test.md) | `PathUtilitiesTest` | FilesPathsParityTest | PASS |
| `examples/read_lines_test.gb` | [read_lines_test.md](../specs/read_lines_test.md) | `ReadLinesTest` | FilesPathsParityTest | PASS |
| `stdlib/accounting.bas` | [accounting.md](../specs/accounting.md) | `Accounting` | AccountingTest | UNTESTED |
| `stdlib/ari.bas` | [ari.md](../specs/ari.md) | `Ari` | AriTest | UNTESTED |
| `stdlib/estate.bas` | [estate.md](../specs/estate.md) | `Estate` | EstateTest | UNTESTED |
| `stdlib/fundamentals.bas` | [fundamentals.md](../specs/fundamentals.md) | `Fundamentals` | FundamentalsTest | UNTESTED |
| `stdlib/market.bas` | [market.md](../specs/market.md) | `Market` | MarketTest | UNTESTED |
| `stdlib/ownership.bas` | [ownership.md](../specs/ownership.md) | `Ownership` | OwnershipTest | UNTESTED |
| `examples/arithmetic_number_modifier_test.bas` | [arithmetic_number_modifier_test.md](../specs/arithmetic_number_modifier_test.md) | `ArithmeticNumberModifierTest` | NumbersDisplayParityTest | PASS |
| `examples/bitwise_test.bas` | [bitwise_test.md](../specs/bitwise_test.md) | `BitwiseTest` | NumbersDisplayParityTest | PASS |
| `examples/conversion_builtin_test.bas` | [conversion_builtin_test.md](../specs/conversion_builtin_test.md) | `ConversionBuiltinTest` | NumbersDisplayParityTest | PASS |
| `examples/hex_literal_test.bas` | [hex_literal_test.md](../specs/hex_literal_test.md) | `HexLiteralTest` | NumbersDisplayParityTest | PASS |
| `examples/money_cookbook/01_exact_by_construction.bas` | [01_exact_by_construction.md](../specs/01_exact_by_construction.md) | `Example01ExactByConstruction` | MoneyCookbookNumbersParityTest | PASS |
| `examples/money_cookbook/02_currencies.bas` | [02_currencies.md](../specs/02_currencies.md) | `Example02Currencies` | MoneyCookbookNumbersParityTest | PASS |
| `examples/money_cookbook/03_arithmetic_keeps_the_cents.bas` | [03_arithmetic_keeps_the_cents.md](../specs/03_arithmetic_keeps_the_cents.md) | `Example03ArithmeticKeepsTheCents` | MoneyCookbookNumbersParityTest | PASS |
| `examples/money_cookbook/04_splitting_a_bill.bas` | [04_splitting_a_bill.md](../specs/examples/money_cookbook/04_splitting_a_bill.md) | `Example04SplittingABill` | MoneyCookbookDisplayBatchTest | PASS |
| `examples/money_cookbook/05_converting_currency.bas` | [05_converting_currency.md](../specs/examples/money_cookbook/05_converting_currency.md) | `Example05ConvertingCurrency` | MoneyCookbookDisplayBatchTest | PASS |
| `examples/money_test.bas` | [money_test.md](../specs/examples/money_test.md) | `MoneyTest` | NumbersDisplayBatchTest | PASS |
| `examples/number_string_modifier_test.bas` | [number_string_modifier_test.md](../specs/examples/number_string_modifier_test.md) | `NumberStringModifierTest` | NumbersDisplayBatchTest | PASS |
| `examples/print_parens_test.gbas` | [print_parens_test.md](../specs/examples/print_parens_test.md) | `PrintParensTest` | NumbersDisplayBatchTest, GoldenTestSupportTest | PASS |
| `examples/round_test.bas` | [round_test.md](../specs/examples/round_test.md) | `RoundTest` | NumbersDisplayBatchTest | PASS |
| `examples/builtin_override_test.bas` | [builtin_override_test.md](../specs/builtin_override_test.md) | `BuiltinOverrideTest` | ScopeFunctionsParityTest | PASS |
| `examples/first_class_function_test.bas` | [first_class_function_test.md](../specs/first_class_function_test.md) | `FirstClassFunctionTest` | ScopeFunctionsParityTest | PASS |
| `examples/function_call_comparison_test.bas` | [function_call_comparison_test.md](../specs/function_call_comparison_test.md) | `FunctionCallComparisonTest` | ScopeFunctionsParityTest | PASS |
| `examples/function_serialize_test.bas` | [function_serialize_test.md](../specs/function_serialize_test.md) | `FunctionSerializeTest` | ScopeFunctionsParityTest | PASS |
| `examples/function_test.gb` | [function_test.md](../specs/function_test.md) | `FunctionTest` | ScopeFunctionsParityTest | PASS |
| `examples/helper_functions_test.bas` | [helper_functions_test.md](../specs/helper_functions_test.md) | `HelperFunctionsTest` | ScopeFunctionsParityTest | PASS |
| `examples/library_test.bas` | [library_test.md](../specs/library_test.md) | `LibraryTest` | ScopeFunctionsParityTest | PASS |
| `examples/libs/clause_probe.bas` | [ClauseProbe.md](../specs/ClauseProbe.md) | `ClauseProbe` | ClauseProbeTest | UNTESTED |
| `examples/libs/heartbeat.bas` | [Heartbeat.md](../specs/Heartbeat.md) | `Heartbeat` | HeartbeatTest | UNTESTED |
| `examples/libs/text.bas` | [Text.md](../specs/Text.md) | `Text` | TextTest | UNTESTED |
| `examples/libs/tools.bas` | [Tools.md](../specs/Tools.md) | `Tools` | ToolsTest | UNTESTED |
| `examples/load_test.bas` | [LoadTest.md](../specs/LoadTest.md) | `LoadTest` | LoadTestTest | PASS |
| `examples/method_attach_test.bas` | [MethodAttachTest.md](../specs/MethodAttachTest.md) | `MethodAttachTest` | MethodAttachTestTest | PASS |
| `examples/method_test.bas` | [method_test.md](../specs/method_test.md) | `MethodTest` | ScopeFunctionsTest | PASS |
| `examples/program_test.bas` | [program_test.md](../specs/program_test.md) | `ProgramTest` | ScopeFunctionsTest | PASS |
| `examples/qualified_function_test.bas` | [qualified_function_test.md](../specs/qualified_function_test.md) | `QualifiedFunctionTest` | ScopeFunctionsTest | PASS |
| `examples/qualified_modifier_test.bas` | [qualified_modifier_test.md](../specs/qualified_modifier_test.md) | `QualifiedModifierTest` | ScopeFunctionsTest | PASS |
| `examples/renamed_own_lines_test.bas` | [renamed_own_lines_test.md](../specs/renamed_own_lines_test.md) | `RenamedOwnLinesTest` | ScopeFunctionsTest | PASS |
| `examples/use_test.bas` | [use_test.md](../specs/use_test.md) | `UseTest` | ScopeFunctionsTest | PASS |
| `stdlib/filetree.bas` | [filetree.md](../specs/filetree.md) | `Filetree` | FiletreeTest | UNTESTED |
| `stdlib/gpdf_metrics.bas` | [gpdf_metrics.md](../specs/gpdf_metrics.md) | `GpdfMetrics` | GpdfMetricsTest | UNTESTED |
| `stdlib/llm.bas` | [llm.md](../specs/llm.md) | `Llm` | LlmTest | UNTESTED |
| `stdlib/nlq.bas` | [nlq.md](../specs/nlq.md) | `Nlq` | NlqTest | UNTESTED |
| `stdlib/notation.bas` | [notation.md](../specs/notation.md) | `Notation` | NotationTest | UNTESTED |
| `stdlib/persist.bas` | [persist.md](../specs/persist.md) | `Persist` | PersistTest | UNTESTED |
| `stdlib/reasoning.bas` | [reasoning.md](../specs/reasoning.md) | `Reasoning` | ReasoningTest | UNTESTED |
| `stdlib/rules.bas` | [rules.md](../specs/rules.md) | `Rules` | RulesTest | UNTESTED |
| `examples/add_uses_builtins_test.bas` | [add_uses_builtins_test.md](../specs/add_uses_builtins_test.md) | `AddUsesBuiltinsTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/add_uses_test.bas` | [add_uses_test.md](../specs/add_uses_test.md) | `AddUsesTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/comparison_lens_parser_hardening_test.bas` | [comparison_lens_parser_hardening_test.md](../specs/comparison_lens_parser_hardening_test.md) | `ComparisonLensParserHardeningTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/comparison_lens_test.bas` | [comparison_lens_test.md](../specs/comparison_lens_test.md) | `ComparisonLensTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/modifier_escape_test.bas` | [modifier_escape_test.md](../specs/modifier_escape_test.md) | `ModifierEscapeTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/modifier_library_regression_test.bas` | [modifier_library_regression_test.md](../specs/modifier_library_regression_test.md) | `ModifierLibraryRegressionTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/modifier_string_helpers_test.bas` | [modifier_string_helpers_test.md](../specs/modifier_string_helpers_test.md) | `ModifierStringHelpersTest` | SyntaxMissingWave17ParityTest | PASS |
| `examples/modifier_test.gb` | [modifier_test.md](../specs/modifier_test.md) | `ModifierTest` | SyntaxMissingParityTest | PASS |
| `examples/nothing_test.bas` | [nothing_test.md](../specs/nothing_test.md) | `NothingTest` | SyntaxMissingParityTest | PASS |
| `examples/parse_test.gb` | [parse_test.md](../specs/parse_test.md) | `ParseTest` | SyntaxMissingParityTest | PASS |
| `examples/parser_hardening_test.bas` | [parser_hardening_test.md](../specs/parser_hardening_test.md) | `ParserHardeningTest` | SyntaxMissingParityTest | PASS |
| `examples/type_builtin_test.bas` | [type_builtin_test.md](../specs/type_builtin_test.md) | `TypeBuiltinTest` | SyntaxMissingParityTest | PASS |
| `examples/unknown_nothing_distinction_integration_test.bas` | [unknown_nothing_distinction_integration_test.md](../specs/unknown_nothing_distinction_integration_test.md) | `UnknownNothingDistinctionIntegrationTest` | SyntaxMissingParityTest | PASS |
| `examples/unknown_test.bas` | [unknown_test.md](../specs/unknown_test.md) | `UnknownTest` | SyntaxMissingParityTest | PASS |
| `examples/chr_code_test.bas` | [chr_code_test.md](../specs/chr_code_test.md) | `ChrCodeTest` | TextInputExamplesTest | PASS |
| `examples/find_test.bas` | [find_test.md](../specs/find_test.md) | `FindTest` | TextInputExamplesTest | PASS |
| `examples/input_birth_year_concat_test.bas` | [input_birth_year_concat_test.md](../specs/input_birth_year_concat_test.md) | `InputBirthYearConcatTest` | TextInputExamplesTest | PASS |
| `examples/input_number_integration_test.bas` | [input_number_integration_test.md](../specs/input_number_integration_test.md) | `InputNumberIntegrationTest` | TextInputExamplesTest | PASS |
| `examples/input_test.bas` | [input_test.md](../specs/input_test.md) | `InputTest` | TextInputExamplesTest | PASS |
| `examples/input_trimmed_integration_test.bas` | [input_trimmed_integration_test.md](../specs/input_trimmed_integration_test.md) | `InputTrimmedIntegrationTest` | TextInputExamplesTest | PASS |
| `examples/join_convert_test.bas` | [join_convert_test.md](../specs/join_convert_test.md) | `JoinConvertTest` | TextInputExamplesTest | PASS |
| `examples/lower_upper_modifier_test.bas` | [lower_upper_modifier_test.md](../specs/lower_upper_modifier_test.md) | `LowerUpperModifierTest` | LowerUpperModifierParityTest | PASS |
| `examples/multiline_string_test.bas` | [multiline_string_test.md](../specs/multiline_string_test.md) | `MultilineStringTest` | MultilineStringParityTest | PASS |
| `examples/quote_test.bas` | [quote_test.md](../specs/quote_test.md) | `QuoteTest` | QuoteParityTest | PASS |
| `examples/split_find_join_integration_test.bas` | [split_find_join_integration_test.md](../specs/split_find_join_integration_test.md) | `SplitFindJoinIntegrationTest` | SplitFindJoinIntegrationParityTest | PASS |
| `examples/split_join_test.bas` | [split_join_test.md](../specs/split_join_test.md) | `SplitJoinTest` | SplitJoinParityTest | PASS |
| `examples/string_concat_test.bas` | [string_concat_test.md](../specs/string_concat_test.md) | `StringConcatTest` | StringConcatParityTest | PASS |
| `examples/string_helpers_test.bas` | [string_helpers_test.md](../specs/string_helpers_test.md) | `StringHelpersTest` | StringHelpersParityTest | PASS |
| `examples/string_modifier_pipeline_test.bas` | [string_modifier_pipeline_test.md](../specs/string_modifier_pipeline_test.md) | `StringModifierPipelineTest` | TextInputParityTest | PASS |
| `examples/string_test.bas` | [string_test.md](../specs/string_test.md) | `StringTest` | TextInputParityTest | PASS |
| `examples/unicode_bytes_test.bas` | [unicode_bytes_test.md](../specs/unicode_bytes_test.md) | `UnicodeBytesTest` | TextInputParityTest | PASS |
| `examples/unicode_case_test.bas` | [unicode_case_test.md](../specs/unicode_case_test.md) | `UnicodeCaseTest` | TextInputParityTest | PASS |
| `examples/unicode_chars_test.bas` | [unicode_chars_test.md](../specs/unicode_chars_test.md) | `UnicodeCharsTest` | TextInputParityTest | PASS |
| `examples/utf8_bom_test.bas` | [utf8_bom_test.md](../specs/utf8_bom_test.md) | `Utf8BomTest` | TextInputParityTest | PASS |
| `examples/datetime_arithmetic_test.bas` | [datetime_arithmetic_test.md](../specs/datetime_arithmetic_test.md) | `DatetimeArithmeticTest` | TimeCalendarGoldenTest | PASS |
| `examples/datetime_cookbook/01_dates_and_durations.bas` | [01_dates_and_durations.md](../specs/01_dates_and_durations.md) | `Example01DatesAndDurations` | DatetimeCookbookGoldenTest | PASS |
| `examples/datetime_cookbook/02_components.bas` | [02_components.md](../specs/02_components.md) | `Example02Components` | DatetimeCookbookGoldenTest | PASS |
| `examples/datetime_cookbook/03_duration_algebra.bas` | [03_duration_algebra.md](../specs/03_duration_algebra.md) | `Example03DurationAlgebra` | DatetimeCookbookGoldenTest | PASS |
| `examples/datetime_exact_comparison_test.bas` | [datetime_exact_comparison_test.md](../specs/datetime_exact_comparison_test.md) | `DatetimeExactComparisonTest` | TimeCalendarGoldenTest | PASS |
| `examples/datetime_fields_test.bas` | [datetime_fields_test.md](../specs/datetime_fields_test.md) | `DatetimeFieldsTest` | TimeCalendarGoldenTest | PASS |
| `examples/datetime_iso_test.bas` | [datetime_iso_test.md](../specs/datetime_iso_test.md) | `DatetimeIsoTest` | TimeCalendarGoldenTest | PASS |
| `examples/datetime_layout_test.bas` | [datetime_layout_test.md](../specs/datetime_layout_test.md) | `DatetimeLayoutTest` | TimeCalendarGoldenTest | PASS |
| `examples/datetime_lens_operator_test.bas` | [datetime_lens_operator_test.md](../specs/datetime_lens_operator_test.md) | `DatetimeLensOperatorTest` | TimeCalendarParityTest | PASS |
| `examples/datetime_lens_test.bas` | [datetime_lens_test.md](../specs/datetime_lens_test.md) | `DatetimeLensTest` | TimeCalendarParityTest | PASS |
| `examples/datetime_modifier_test.bas` | [datetime_modifier_test.md](../specs/datetime_modifier_test.md) | `DatetimeModifierTest` | TimeCalendarParityTest | PASS |
| `examples/datetime_read_layout_test.bas` | [datetime_read_layout_test.md](../specs/datetime_read_layout_test.md) | `DatetimeReadLayoutTest` | TimeCalendarParityTest | PASS |
| `examples/datetime_test.gb` | [datetime_test.md](../specs/datetime_test.md) | `DatetimeTest` | TimeCalendarParityTest | PASS |
| `examples/datetime_zone_test.bas` | [datetime_zone_test.md](../specs/datetime_zone_test.md) | `DatetimeZoneTest` | TimeCalendarParityTest | PASS |
| `examples/duration_modifier_test.bas` | [duration_modifier_test.md](../specs/duration_modifier_test.md) | `DurationModifierTest` | TimeCalendarParityTest | PASS |
| `examples/duration_sign_scale_test.bas` | [duration_sign_scale_test.md](../specs/duration_sign_scale_test.md) | `DurationSignScaleTest` | TimeCalendarParityTest | PASS |
| `examples/duration_test.gb` | [duration_test.md](../specs/duration_test.md) | `DurationTest` | TimeExamplesTest | PASS |
| `examples/epoch_test.bas` | [epoch_test.md](../specs/epoch_test.md) | `EpochTest` | TimeExamplesTest | PASS |
| `examples/monotonic_test.bas` | [monotonic_test.md](../specs/monotonic_test.md) | `MonotonicTest` | TimeExamplesTest | PASS |
| `examples/now_test.bas` | [now_test.md](../specs/now_test.md) | `NowTest` | TimeExamplesTest | PASS |
| `examples/sleep_test.bas` | [sleep_test.md](../specs/sleep_test.md) | `SleepTest` | TimeExamplesTest | PASS |
| `examples/zone_test.bas` | [zone_test.md](../specs/zone_test.md) | `ZoneTest` | TimeExamplesTest | PASS |
| `stdlib/dates.bas` | [dates.md](../specs/dates.md) | `Dates` | DatesTest | UNTESTED |
| `examples/watch_named_test.bas` | [watch_named_test.md](../specs/watch_named_test.md) | `WatchNamedTest` | WatcherExamplesTest | PASS |
| `examples/watch_path_test.bas` | [watch_path_test.md](../specs/watch_path_test.md) | `WatchPathTest` | WatcherExamplesTest | PASS |
| `examples/watch_symmetric_path_test.bas` | [watch_symmetric_path_test.md](../specs/watch_symmetric_path_test.md) | `WatchSymmetricPathTest` | WatcherExamplesTest | PASS |
| `examples/watch_test.gb` | [watch_test.md](../specs/watch_test.md) | `WatchTest` | WatcherExamplesTest | PASS |
| `examples/watcher_cascade_dedup_test.bas` | [watcher_cascade_dedup_test.md](../specs/watcher_cascade_dedup_test.md) | `WatcherCascadeDedupTest` | WatcherExamplesTest | PASS |
| `examples/watcher_cycle_error_test.bas` | [watcher_cycle_error_test.md](../specs/watcher_cycle_error_test.md) | `WatcherCycleErrorTest` | WatcherExamplesTest | PASS |
| `examples/watcher_mutator_notification_test.bas` | [watcher_mutator_notification_test.md](../specs/watcher_mutator_notification_test.md) | `WatcherMutatorNotificationTest` | WatcherExamplesTest | PASS |
| `examples/watcher_value_change_guard_test.bas` | [watcher_value_change_guard_test.md](../specs/watcher_value_change_guard_test.md) | `WatcherValueChangeGuardTest` | WatcherExamplesTest | PASS |
| `examples/xlsx_cookbook/01_open_and_look.bas` | [01_open_and_look.md](../specs/examples/xlsx_cookbook/01_open_and_look.md) | `Example01OpenAndLook` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/02_cells_are_sparse.bas` | [02_cells_are_sparse.md](../specs/examples/xlsx_cookbook/02_cells_are_sparse.md) | `Example02CellsAreSparse` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/03_formula_cells.bas` | [03_formula_cells.md](../specs/examples/xlsx_cookbook/03_formula_cells.md) | `Example03FormulaCells` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/04_edit_and_save.bas` | [04_edit_and_save.md](../specs/examples/xlsx_cookbook/04_edit_and_save.md) | `Example04EditAndSave` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/05_what_writing_refuses.bas` | [05_what_writing_refuses.md](../specs/examples/xlsx_cookbook/05_what_writing_refuses.md) | `Example05WhatWritingRefuses` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/06_check_the_oracle.bas` | [06_check_the_oracle.md](../specs/examples/xlsx_cookbook/06_check_the_oracle.md) | `Example06CheckTheOracle` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/07_recalc_after_an_edit.bas` | [07_recalc_after_an_edit.md](../specs/examples/xlsx_cookbook/07_recalc_after_an_edit.md) | `Example07RecalcAfterAnEdit` | XlsxCookbookBatchTest | PASS |
| `examples/xlsx_cookbook/13_making_a_workbook.bas` | [Example13MakingAWorkbook.md](../specs/Example13MakingAWorkbook.md) | `Example13MakingAWorkbook` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_cookbook/14_a_readable_report.bas` | [Example14AReadableReport.md](../specs/Example14AReadableReport.md) | `Example14AReadableReport` | XlsxWorkbooksBatchTest | FAIL W0-05 |
| `examples/xlsx_crosssheet_test.bas` | [XlsxCrosssheetTest.md](../specs/XlsxCrosssheetTest.md) | `XlsxCrosssheetTest` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_formula_test.bas` | [XlsxFormulaTest.md](../specs/XlsxFormulaTest.md) | `XlsxFormulaTest` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_macro_sheet_test.bas` | [XlsxMacroSheetTest.md](../specs/XlsxMacroSheetTest.md) | `XlsxMacroSheetTest` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_modern_test.bas` | [XlsxModernTest.md](../specs/XlsxModernTest.md) | `XlsxModernTest` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_read_test.bas` | [XlsxReadTest.md](../specs/XlsxReadTest.md) | `XlsxReadTest` | XlsxWorkbooksBatchTest | PASS |
| `examples/xlsx_recalc_test.bas` | [xlsx_recalc_test.md](../specs/xlsx_recalc_test.md) | `XlsxRecalcTest` | WorkbookExamplesTest | PASS |
| `examples/xlsx_shared_formula_test.bas` | [xlsx_shared_formula_test.md](../specs/xlsx_shared_formula_test.md) | `XlsxSharedFormulaTest` | WorkbookExamplesTest | PASS |
| `examples/xlsx_textmath_test.bas` | [xlsx_textmath_test.md](../specs/xlsx_textmath_test.md) | `XlsxTextmathTest` | WorkbookExamplesTest | PASS |
| `examples/xlsx_try_open_test.bas` | [xlsx_try_open_test.md](../specs/xlsx_try_open_test.md) | `XlsxTryOpenTest` | WorkbookExamplesTest | PASS |
| `examples/xlsx_workbook_recalc_test.bas` | [xlsx_workbook_recalc_test.md](../specs/xlsx_workbook_recalc_test.md) | `XlsxWorkbookRecalcTest` | WorkbookExamplesTest | PASS |
| `examples/xlsx_write_test.bas` | [xlsx_write_test.md](../specs/xlsx_write_test.md) | `XlsxWriteTest` | WorkbookExamplesTest | PASS |
| `examples/xml_encode_test.bas` | [xml_encode_test.md](../specs/xml_encode_test.md) | `XmlEncodeTest` | XmlEncodeTestParityTest | PASS |
| `examples/xml_find_paths_test.bas` | [xml_find_paths_test.md](../specs/xml_find_paths_test.md) | `XmlFindPathsTest` | XmlFindPathsTestParityTest | PASS |
| `examples/xml_form4_test.bas` | [xml_form4_test.md](../specs/xml_form4_test.md) | `XmlForm4Test` | XmlForm4TestParityTest | PASS |
| `examples/xml_hard_cases_test.bas` | [xml_hard_cases_test.md](../specs/xml_hard_cases_test.md) | `XmlHardCasesTest` | XmlHardCasesTestParityTest | PASS |
| `examples/xml_parse_html_test.bas` | [xml_parse_html_test.md](../specs/xml_parse_html_test.md) | `XmlParseHtmlTest` | XmlParseHtmlTestParityTest | PASS |
| `examples/xml_parse_test.bas` | [xml_parse_test.md](../specs/xml_parse_test.md) | `XmlParseTest` | XmlExamplesBatchTest | PASS |
| `examples/xml_positions_test.bas` | [xml_positions_test.md](../specs/xml_positions_test.md) | `XmlPositionsTest` | XmlExamplesBatchTest | PASS |
| `examples/xml_reader_test.bas` | [xml_reader_test.md](../specs/xml_reader_test.md) | `XmlReaderTest` | XmlExamplesBatchTest | PASS |
| `examples/xml_refusals_test.bas` | [xml_refusals_test.md](../specs/xml_refusals_test.md) | `XmlRefusalsTest` | XmlExamplesBatchTest | PASS |
| `examples/xml_window_13f_test.bas` | [xml_window_13f_test.md](../specs/xml_window_13f_test.md) | `XmlWindow13FTest` | XmlExamplesBatchTest | PASS |
| `examples/adventure/adventure.bas` | [Adventure.md](../specs/Adventure.md) | `Adventure` | AdventureTest, BagTest | PASS |
| `examples/bag/bag.bas` | [Bag.md](../specs/Bag.md) | `Bag` | BagTest | PASS |
| `examples/bag/generated_adventure.bas` | [GeneratedAdventure.md](../specs/GeneratedAdventure.md) | `GeneratedAdventure` | BagTest | PASS |
| `stdlib/chart.bas` | [Chart.md](../specs/Chart.md) | `Chart` | ChartTest | UNTESTED |
| `stdlib/frame.bas` | [Frame.md](../specs/Frame.md) | `Frame` | FrameTest | UNTESTED |
| `stdlib/matrix.bas` | [Matrix.md](../specs/Matrix.md) | `Matrix` | MatrixTest | UNTESTED |
| `stdlib/finio.bas` | [Finio.md](../specs/Finio.md) | `Finio` | FinioTest | UNTESTED |
| `stdlib/mail.bas` | [Mail.md](../specs/Mail.md) | `Mail` | MailTest | UNTESTED |
| `stdlib/soap.bas` | [Soap.md](../specs/Soap.md) | `Soap` | SoapReplay, SoapWsseTest, SoapWsdlTest, SoapClientTest, SoapInvokeTest | UNTESTED |
| `examples/finio_lab/make_nacha.bas` | [MakeNacha.md](../specs/MakeNacha.md) | `MakeNacha` | FinioLabTest | PASS |
| `examples/finio_lab/provenance_cost.bas` | [ProvenanceCost.md](../specs/ProvenanceCost.md) | `ProvenanceCost` | FinioLabTest | PASS |
| `examples/scratch/exploratory_parser_condition_disambiguation.bas` | [ExploratoryParserConditionDisambiguation.md](../specs/ExploratoryParserConditionDisambiguation.md) | `ExploratoryParserConditionDisambiguation` | ScratchProgramsTest | PASS |
| `examples/scratch/exploratory_precision_equality.bas` | [ExploratoryPrecisionEquality.md](../specs/ExploratoryPrecisionEquality.md) | `ExploratoryPrecisionEquality` | ScratchProgramsTest | PASS |
| `examples/scratch/exploratory_watcher_ordering.bas` | [ExploratoryWatcherOrdering.md](../specs/ExploratoryWatcherOrdering.md) | `ExploratoryWatcherOrdering` | ScratchProgramsTest | PASS |
| `examples/scratch/webclient_playground.bas` | [WebclientPlayground.md](../specs/WebclientPlayground.md) | `WebclientPlayground` | WebclientPlaygroundTest | PASS (loopback baseline) |
| `examples/encode_roundtrip_test.bas` | [EncodeRoundtripTest.md](../specs/EncodeRoundtripTest.md) | `EncodeRoundtripTest` | GoldenExamplesTest | PASS |
| `examples/json_strict_test.bas` | [JsonStrictTest.md](../specs/JsonStrictTest.md) | `JsonStrictTest` | GoldenExamplesTest | PASS |
| `examples/serialization_test.bas` | [SerializationTest.md](../specs/SerializationTest.md) | `SerializationTest` | GoldenExamplesTest | PASS |
