# SmokeAsk

## Identity & role
Wave 1, `examples/llm/smoke_ask.bas` → `org.gbasic.migration.examples.llm.SmokeAsk`. The operator invokes this manual live smoke, not a suite runner (lines 1–9). It loads `../../stdlib/llm.bas` (11).

## Entry contract
Reads the first CLI string only; later strings are ignored (10, 13–16). No stdin or in/out parameters. Remote providers resolve the conventional API key in the process environment (19, 24; `stdlib/llm.bas:146–158`); local needs no key. Success exits 0; an uncaught error stops the program before later prints and exits 1.

## Files, keys & record layouts
No data files. Two POSTs to the selected provider on success. The second call takes an array of one record with `role="user"` and `content=prompt` (35). The used response fields are `text`, nested `usage.input`/`usage.output`, `stop_reason` and `model` (36–38).

## Precision, dates & quirks
Zero-based CLI array. Selection is case-sensitive, and the heading retains the literal selector even if the selector falls through to Anthropic. String conversion of usage is presentation only; no financial arithmetic.

## Exhaustive rules
| ID | Lines in smoke_ask.bas | Trigger and action | Observable result |
|---|---|---|---|
| SM-R01 | 10–16 | No args: use `anthropic`; otherwise take args[0]. | Determines literal first heading. |
| SM-R02 | 18–19 | Exactly `openai`: construct gpt-4o with unknown key. | OpenAI, resolves OPENAI_API_KEY on send. |
| SM-R03 | 20–22 | Exactly `local`: construct llama3.3:70b at http://localhost:11434. | Keyless OpenAI-style request. |
| SM-R04 | 23–26 | All other selectors: construct claude-sonnet-4-6 with unknown key. | Anthropic, resolves ANTHROPIC_API_KEY on send. |
| SM-R05 | 28–32 | Set the terse-financial-analyst system sentence and receivables question verbatim; print heading, call ask. | `== ask (<selector>) ==` then returned text, unless call fails. |
| SM-R06 | 34–39 | Only after ask succeeds, print chat heading and make a fresh call with same system and prompt. | `== chat (full response record) ==`, `text : <text>`, `usage: in=<input> out=<output>`, `stop : <reason>  model: <model>` in order. |

## External calls & errors
Both calls use llm's key resolution, provider parsing and transport/retry behavior. No catch, fallback or third call. A missing key fails before any provider HTTP request.

## Test vectors
| ID | Rules | Input | Expected |
|---|---|---|---|
| SM-V01 | 01,04,05 | No args or `OpenAI ignored`, keys unset | Literal/default heading only; missing ANTHROPIC_API_KEY error; status 1. |
| SM-V02 | 01,02,05 | `openai ignored`, keys unset | OpenAI heading only; missing OPENAI_API_KEY error; status 1. |
| SM-V03 | 01,03,05,06 | `local`, fake first text `first`, follow-up text `second`, usage 4/2, stop `stop` | Two same-prompt calls, heading/first/chat heading/text/usage/stop; status 0. |

## Risks and dead code
Lines 1–9 are comments. No checked-in golden; live provider responses are nondeterministic. No remote provider is contacted during parity tests. The local success vector also runs through native and Java HTTP against a loopback fixture. The provider/transport library errors retain a nonzero exit; arbitrary network failures can have different platform/client wording (native libcurl versus Java HTTP).
