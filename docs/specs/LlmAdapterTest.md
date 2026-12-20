# LlmAdapterTest

## Identity & role
Wave 1, `examples/llm_adapter_test.bas` → `org.gbasic.migration.examples.LlmAdapterTest`; standalone, offline wire-adapter demo (lines 1–9); loads llm.

## Entry contract
Ignores CLI args (8); no stdin or returned data. Success 0; uncaught errors exit 1.

## Files, keys & record layouts
Reads UTF-8 `examples/fixtures/llm/{anthropic,openai}_response.json` relative to working directory, Anthropic twice and OpenAI once (21–24, 36; `stdlib/llm.bas:295–302`). No writes, locks or keyed records. Input messages use ordered `role,content` fields. Uses response `text,usage:{input,output},stop_reason,model` (26–36); request records serialize to compact ordered JSON.

## Precision, dates & quirks
Usage counts are integers; display needs no rounding. Adapter fixture directory does not resolve relative to the executable.

## Exhaustive rules
| ID | Lines in llm_adapter_test.bas | Trigger and action | Observable result |
|---|---|---|---|
| AD-R01 | 8–15 | Always: create claude-sonnet-4-6 and gpt-4o with test keys; system `You are a forensic analyst.`, user content `Summarize the accruals.`. | Handles and one-element array. |
| AD-R02 | 16–19 | Render bodies and print headed Anthropic then OpenAI. | Anthropic places system at top level; OpenAI prepends system turn; max tokens 1024, temperature 0, key not printed. |
| AD-R03 | 21–24 | Attach offline dir and fetch both before printing either response. | Missing fixture stops here after both request blocks. |
| AD-R04 | 26–34 | Both chats succeed. | Per headed response, print `text=`, `usage in=… out=…`, `stop=… model=…` in order. |
| AD-R05 | 35–37 | Both response blocks printed; ask Anthropic `Give me one line.` | Ask heading, then the same Anthropic fixture text. |

## External calls & errors
llm provider constructors, _build_body, offline, chat, ask; errors propagate, no catch. Absent file throws `llm: offline fixture missing (expected <path>)` before it is read.

## Test vectors
| ID | Rules | Input | Expected |
|---|---|---|---|
| AD-V01 | 01–05 | Run from repo root; tracked fixtures | Exact sibling golden, stderr empty, 0. |
| AD-V02 | 01–03 | Working directory without fixture tree | First four golden lines only, missing Anthropic fixture error, 1. |

## Risks and dead code
Only header/blank lines are non-executable. Test keys are placeholders; offline seam precludes HTTP.
