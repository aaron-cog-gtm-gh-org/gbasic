# Evidence: gbasic-java-migration — Standalone Java migration

## Summary

Port the non-deferred gBASIC standard library and examples to standalone
Java 17/Maven across five dependency-ordered waves. Retain the native sources
and goldens as parity oracles, and compare outputs, diagnostics, status, and
where relevant artifacts. This is a rollup of the tested scope, not a claim
that every inventoried program or live integration was converted.

## Traceability

| Item | Value |
|---|---|
| Ticket | `gbasic-java-migration` (repository planning key; no external ticket linked) |
| Plan | [Approved AIDLC plan](plan.md), approved by the requesting user on 2026-12-20 |
| Plan changes after approval | Maven-first, then all waves with child-session fan-out; see the plan’s “Plan changes” |
| Branch / tested head | `devin/1797735878-java-migration` / `5130e8108e531742ef98f2fdd8a9bed556d75ffe` (before this evidence-only commit) |
| Rollup base | `origin/master` / `58c96c9a432c9b7a154f2a48578509b2255543ae` |
| Risk rating | High |

## Acceptance criteria

| Criterion | Proven by |
|---|---|
| Standalone Java for the non-deferred scope; retain all 544 source units in the inventory | [Inventory](../../../.migration/inventory.md), [batch manifest](../../../.migration/batches.json), [Java build](../../../java/pom.xml), and the five wave audits below. 419 units are in the active batches; 125 remain deferred. |
| Use inventory, deep specs, conversion, and independent audits | Batch ownership manifest, [program specifications](../../specs/), per-batch evidence in this directory, and independent audits. |
| Preserve results, exact Money, outputs, diagnostics, and side effects | Standalone and matrix tests against native goldens and captures; see the accepted divergences and audit gaps below. |
| Disclose deferred or untested paths | [Progress ledger](../../../.migration/progress.md) and the remaining scope below; neither deferred units nor untested live paths are counted as completed. |

## Verification

| Check | Result | Detail |
|---|---|---|
| Unit and integration tests | PASS — 26,533 tests; 0 failures, errors, or skips | `cd java && mvn -B verify`; tested Java tree is identical to the rollup head |
| Changed-line coverage | Gate not applied (exit 0); not a gate pass | No `.aidlc/config.yml`. JaCoCo measured 93.28% of executable main-Java lines; details below |
| Security scan | INCOMPLETE — SAST, SCA, and dedicated secret scan not available | Targeted manual review and data scanner only; see Security |
| Data-handling scan | Nonzero — 55 hits, all triaged as false positives | Standard invocation hit a UTF-8 decode error; lossless retry found 48 numeric and 7 synthetic email matches |
| Design system / accessibility | Not applicable | No changed UI surface in the rollup scope; UI adapter work remains deferred |
| End-to-end (local stack) | Not applicable | Standalone CLI and library migration; use native parity evidence below |
| Full native repository gate | OPEN — not passed | Seven lane-1 failures reproduced on clean earlier bases; neither full lane has a passing stamp |

Maven 3.6.3 / JDK 17:

```text
[INFO] Tests run: 26533, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

The recorded run was on `aaa32133`. `git diff --exit-code aaa32133 5130e810 -- java/`
returned zero with no output. The replay-evidence commit and merge made no Java
changes.

## Coverage

Command: `python3 "<aidlc plugin root>/hooks/coverage_gate.py" check /home/ubuntu/repos/gbasic --markdown`.
Exit 0; the complete output was:

```text
/home/ubuntu/repos/gbasic has no .aidlc/config.yml; the aidlc coverage gate does not apply.
```

The plan calls for 80% changed-line coverage. JaCoCo 0.8.12, run by Maven on
the same Java tree, reported 48,649 of 52,156 executable lines covered
(93.28%) and 24,410 of 31,007 branches covered (78.72%). The rollup base has
no `java/` tree, so the measured main-Java lines are all new. This aggregate
is supporting evidence, not a substitute for an enforced changed-line gate.

## Security

| Scanner | Version | Critical | High | Medium | Low |
|---|---|---|---|---|---|
| Snyk MCP / CLI (SAST and SCA) | Not connected / not installed | Not assessed | Not assessed | Not assessed | Not assessed |
| Semgrep (OWASP Top Ten / secrets) | Not installed | Not assessed | Not assessed | Not assessed | Not assessed |
| Gitleaks | Not installed | Not assessed | Not assessed | Not assessed | Not assessed |
| Targeted source search and review | ripgrep 15.2.0 / manual | Not rated | Not rated | Not rated | Not rated |

The targeted review looked for Java process execution, native Java object
deserialization, JDBC access, custom trust/hostname verification, XML
external-entity settings, environment credentials, and HTTP call sites.
The only HTTP-client construction matches were in `GbWebClient`,
`FinioRates`, `Market`, and `LlmTransport`. The standalone WebClient and
local LLM configuration accept caller-selected URLs as part of their CLI
contract. Do not treat this as service-facing egress/SSRF approval; such use
requires host controls and a separate review. The data scanner found no
key/token patterns in the added text, which is not a dedicated secret-history
scan. No automated severity totals are available; obtain SAST/SCA and
dedicated secret-scan evidence before merge.

## Data handling

The libraries accept account, balance, payment, transaction, and portfolio
values; committed parity inputs use synthetic examples and native-derived
captures. No production dataset, storage migration, or new telemetry is
part of this rollup. CLI output intentionally preserves the native data
contract; use synthetic inputs for parity and do not expose CLI output or
errors containing real data as shared logs. No new masking is claimed here.

Command: `python3 "<aidlc plugin root>/skills/data-handling/scan_diff.py" /home/ubuntu/repos/gbasic --base origin/master`.
The unmodified invocation exited 1 with
`UnicodeDecodeError: 'utf-8' codec can't decode byte 0xed in position 9579143: invalid continuation byte`.
The diff includes intentionally malformed UTF-8 test bytes. The same scanner
and base were rerun with only Git subprocess decoding changed to UTF-8
`surrogateescape` (no excluded files or changed rules). Masked values are
omitted from this summary:

```text
data-handling scan: 55 finding(s) (base origin/master)
```

| Hit type | Count | Disposition |
|---|---:|---|
| Card number | 48 | Luhn coincidences: exact decimal coefficients and outputs, Money and signed-integer boundaries, numeric fixture identifiers (including synthetic SOAP IDs and an SEC-style accession), and runs of small numbers in sample arrays/record-code text. Reviewed the matched source contexts; none is a PAN. |
| Email address | 7 | Reserved `.example` addresses not recognized by the scanner allowlist: four docs/Java occurrences of two native demo inputs and three synthetic Java test occurrences. |

## End-to-end validation

Not applicable: no deployed service, browser journey, or recording. The CLI
equivalent is the checked-in standalone parity tests and native matrices
under [Java tests](../../../java/src/test/), backed by the wave audits.

| Wave | Active units | Audit | Observed result |
|---:|---:|---|---|
| 0 | 225 | [#33](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/33) | PASS WITH GAPS at `d0cb2ec0`; 810 Maven tests |
| 1 | 80 | [#47](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/47) | PASS WITH GAPS at `48b7d0f3`; 58 goldens matched, 1,128 Maven tests |
| 2 | 67 | [#57](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/57) | PASS WITH GAPS at `11254766`; 54 goldens matched, 1,528 Maven tests |
| 3 | 26 | [#62](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/62) / [#65](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/65) | Original FAIL; final PASS WITH GAPS at `c88d7ece`; 8,780 Maven tests |
| 4 | 21 | [#70](https://github.com/aaron-cog-gtm-gh-org/gbasic/pull/70) | Original FAIL at `75cd7ff1` despite 21/21 standalone matches. Fix replay: bulk 9,743/9,744, strict 1,275/1,275, focused 129/130; zero unresolved after 256 isolated reruns. The same accepted F4 input occurs in bulk and focused. Independent re-audit pending. |

### Native lane-1 failures reproduced on clean bases

All seven suites exited 1 on both `7e47ca60` and `5d92c03e`, before the
Wave 3 audit fixes. This is historical baseline evidence, not a fresh
full native-gate result at the rollup head.

| Suite | Baseline failure |
|---|---|
| `run_csv` | Embedded CR/LF roundtrip reads 800 records after 770 are written. |
| `run_doc_examples` | Tutorial stale exemptions at lines 1537 and 1614; reference stale at line 6352 on both bases and 4861 at `7e47ca60`; the example at reference line 8447 also cannot find `gbasic` as a subprocess. |
| `run_limitations` | “Rules' node and call counters stay zero” lacks a probe. |
| `run_net` | Keepalive reports 0.006952 and 10, wanting at most 7 and 11. |
| `run_stdlib_docs` | Documented `finance.gl_entry` and `tools.double` calls have no defining library. |
| `run_time_given` | SMTP refusal wording differs: `Connection refused` versus `Could not connect to server`. |
| `run_ui_vocabulary` | Headless TUI cannot open its test window without a terminal. |

Run `./tests/run_all.sh` and `GBASIC_COMPILE=all ./tests/run_all.sh` on
the final rollup after provision/fixes. The full native gate remains open.

### Accepted divergences, deferrals, and open gaps

- **Exact Money and decimal arithmetic:** W0-01 scalar multiplication;
  Wave 1 FV guard digits, tiny-rate PV/FV/PMT and Acctexport quantities;
  W2-06-01 Money-backed XLSX cells; W4-F4 wide exact-rate accrual.
  For F4, Java stores `17650551237.528871` versus native
  `17650551237.528869`; Java retains mathematically exact scaling.
- **Other accepted differences:** W0-05 XLSX ampersand escaping; Wave 1
  Fake lognormal last-ULP results and malformed Ownership XML wording;
  Wave 2 pain.001 StAX fallback and MD&A empty-year diagnostic wording.
  See the [progress ledger](../../../.migration/progress.md) for repros.
- **Deferred, not converted:** 123 adapter programs (92/19/9/3 across
  Waves 0–3), plus `examples/crypto_kdf_test.bas` and
  `examples/password_hash_test.bas`, awaiting scrypt/yescrypt library
  approval (PR #13). No additional crypto work is proposed here.
- **Open evidence gaps:** Live WebClient and LLM/provider contracts; very
  large/infinite Infer and other unbounded inputs; rare PCRE2 syntax and
  diagnostics, legacy strict malformed UTF-8 handling, and exhaustive
  malformed-input/adapter coverage. Full earlier-wave native baselines,
  Valgrind, platform/time-zone combinations, and optional native modules
  were not exhaustively rerun. The independent Wave 4 re-audit, full
  native gate, and automated security evidence remain open.
- **Rollup diff hygiene:** `git diff --check origin/master...HEAD` exited
  2: 1,200 trailing-whitespace lines and one new blank line at EOF across
  11 previously integrated files, mostly parity fixtures and TSV columns.
  No byte-preserving fixture was rewritten during this evidence pass.

## Risk and rollback

The main risks are numeric drift, diagnostic and encoding differences, and
unobserved behavior outside the deterministic fixtures. Exact Money,
negative-path matrices, independent audits, and explicitly named gaps
constrain those risks; they do not replace the open gates above. Roll back
by reverting the additive migration commits or final merge. Original
`stdlib/`, `examples/`, and `tests/` are unchanged relative to the rollup
base; there is no production schema or data rollback.

## AI disclosure

Devin (AI) authored this change following the AIDLC workflow. The requesting
user approved the plan before implementation. Human code review and final
sign-off are required before merge.
