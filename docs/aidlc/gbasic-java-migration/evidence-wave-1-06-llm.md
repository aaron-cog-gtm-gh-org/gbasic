# Evidence: gBASIC Java migration, wave 1 LLM examples

## Scope and traceability

Batch `wave-1-06-llm` in [batches.json](../../../.migration/batches.json);
[approved migration plan](plan.md). Base `devin/1797735878-java-migration`
at `0d3206c3`. Five Java 17 entry points reuse the existing Llm library
and runtime; no changes to the native source, goldens or shared runtime.

| Port/spec | Source and parity vectors |
|---|---|
| [SmokeAsk](../../specs/SmokeAsk.md) | `examples/llm/smoke_ask.bas`: `SmokeAskParityTest`, SM-V01–03 |
| [LlmAdapterTest](../../specs/LlmAdapterTest.md) | `examples/llm_adapter_test.bas`: `LlmExamplesParityTest`, AD-V01–02 |
| [LlmAskJsonTest](../../specs/LlmAskJsonTest.md) | `examples/llm_ask_json_test.bas`: `LlmExamplesParityTest`, JS-V01–02 |
| [LlmRetryTest](../../specs/LlmRetryTest.md) | `examples/llm_retry_test.bas`: `LlmExamplesParityTest`, RT-V01–02 |
| [LlmToolsTest](../../specs/LlmToolsTest.md) | `examples/llm_tools_test.bas`: `LlmExamplesParityTest`, TL-V01–02 |

## Observed checks

| Check | Result |
|---|---|
| `cd java && mvn -B verify` | `Tests run: 822, Failures: 0, Errors: 0, Skipped: 0`; `BUILD SUCCESS` |
| Changed-line coverage | JaCoCo: 175/205 executable lines (85.4%), above the plan's 80% fallback; the hook does not apply without `.aidlc/config.yml`. In-process tests cover the execution paths; the agent does not credit subprocess-only CLI lines. |
| `make` and native-vs-Java diffs | All four offline examples: byte-identical stdout (also matches tracked goldens), empty stderr, exit 0. Missing adapter fixture: matching partial stdout, located stderr and exit 1. |
| Smoke native-vs-Java diffs | Default selector, `openai`, and mixed-case `OpenAI` with keys removed: matching stdout, located stderr and exit 1. Keyless local with no listener: matching refusal on this VM, exit 1. Keyless local with a loopback fixture: matching stdout, empty stderr and exit 0. |
| Data handling | `data-handling scan: clean (base origin/devin/1797735878-java-migration)` |
| Security | Manual changed-code review; no Snyk connector or Snyk, Semgrep or Gitleaks binary available. |
| Design system | Not applicable: terminal-only examples. |

## Local validation and limits

Native runs used `GBASIC_PATH=stdlib ./gbasic <source>`. The smoke's
loopback substitute accepted exactly four POSTs (two per executable) at
`/v1/chat/completions` with the authored model and prompt, no authorization
header and synthetic responses; it was stopped after use. No remote model,
real credential, customer data or service was used during testing. The
four offline programs use only tracked fixtures or injected transports;
the scripted tool example installs four fixed synthetic handlers and
does not execute unregistered names or text. The only added subprocess
invocations are test JVMs started with argument lists.

No checked-in smoke golden exists; its nondeterministic real-provider
behavior was not run. Platform-specific failures outside the tested paths
can differ in wording between Java HTTP and native libcurl. The default
offline fixture directory remains relative to the process working directory.
Maven Central returned HTTP 429 from this VM; a user-level mirror resolved
the pinned dependencies without any repository build changes.

## Rollback and disclosure

Revert the batch to remove the Java entry points, tests and specifications;
the native examples remain usable. Authored by Devin under the approved
AIDLC plan; independent parity audit and human review remain pending.
