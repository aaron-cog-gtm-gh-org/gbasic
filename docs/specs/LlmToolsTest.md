# LlmToolsTest

## Identity & role
Wave 1, `examples/llm_tools_test.bas` → `org.gbasic.migration.examples.LlmToolsTest`. Standalone offline test of the Anthropic and OpenAI tool protocols; loads llm (lines 1–11).

## Entry contract
Args unused, no stdin. Program state `SCRIPT` has integer `i` (next response) and array `bodies` of JSON strings (13–14, 131–151). Normal success 0 including tool failures represented as records.

## Files, keys & record layouts
No files, actual providers, or database. HTTP-shaped fixtures use status 200/empty headers/body. Registry entries include name, description, object schema, and function; schema orders `type,properties,required` and requires integer `id` (17–27). Normalized calls expose `id,name,arguments`; results expose `id,name,is_error,content` (156–166). Anthropic fixtures use ordered content blocks `type,id,name,input` for tools and `type,text` for final messages, model, input/output tokens and stop_reason; OpenAI uses choices[0].message with role/content/tool_calls, id/type/function{name,arguments(JSON string)}, finish_reason, and prompt/completion tokens (170–225).

## Precision, dates & quirks
Exact integer IDs, balances, counters and token counts; no decimal calculations. Script index is zero-based. JSON field order and escaping are observable. Tool errors are data, and unregistered names and ordinary text cannot dispatch.

## Exhaustive rules
| ID | Lines in llm_tools_test.bas | Trigger and action | Observable result |
|---|---|---|---|
| TL-R01 | 10–36 | Initialize script and four schema-sharing tools, attach registry to both test handles, set user turn `Who is customer 42?`. | Headings and request JSON for Anthropic then OpenAI; tool names/descriptions exactly as lines 23–26. |
| TL-R02 | 38–44,156–160,170–172,211–213 | Chat separately with single-call fixtures. | `toolu_1` and `call_1` normalize to get_customer with args {"id":42}; show_calls prints each under its heading. |
| TL-R03 | 46–54,113–115 | Execute each normalized call and append results before building next body. | Ordered continuation JSON with assistant call and provider-specific result containing id 42/name Ada Lovelace. |
| TL-R04 | 56–62,182–184,223–225 | Each single call followed by final text (Anthropic 20/6 tokens, OpenAI 20/6). | Two headed `text=Customer 42 is Ada Lovelace. rounds=1` lines. |
| TL-R05 | 64–71,113–119,178–180,215–217 | Two calls per provider: customer id 1 then balance id 2 (1200). | Ordered successful results with ids toolu_a/toolu_b or call_a/call_b and serialized content. |
| TL-R06 | 73–77,174–176 | Two separate Anthropic rounds (customer, then balance id 42, call toolu_2) followed by final. | Same final text, rounds=2, transcript turns=5. |
| TL-R07 | 79–84 | Final Anthropic fixture first. | Same final text, rounds=0, tool_calls=0. |
| TL-R08 | 86–88,186–188 | Unregistered structured call name drop_tables, id toolu_x. | is_error=true, `unknown tool 'drop_tables'`, no dispatch. |
| TL-R09 | 90–91,219–221 | OpenAI call_bad arguments string `{id: 42}`. | is_error=true, `malformed tool arguments (not valid JSON)`. |
| TL-R10 | 93–94,190–192 | toolu_m get_customer input {}. | is_error=true, `invalid arguments: missing required field 'id'`. |
| TL-R11 | 96–97,194–196 | toolu_w get_customer id string forty-two. | is_error=true, `invalid arguments: field 'id' should be integer`. |
| TL-R12 | 99–100,121–123,198–200 | toolu_e explode with id 7 returns llm.tool_error. | is_error=true, `no such customer`. |
| TL-R13 | 102–103,125–127,202–204 | toolu_u receives object containing live get_customer function. | is_error=true, `tool result is not serializable`. |
| TL-R14 | 105–109,206–209 | Text `I would call get_customer({id: 42}) now.`, not a call block. | `tool_calls=0 text=I would call get_customer({id: 42}) now.`, no dispatch. |
| TL-R15 | 129–152,162–166 | For each demonstration reset i to 0 and install the supplied bodies; on send read prior i, increment then select body. For each result print ordered id/name/is_error/content. | One fixture consumed per chat, one line per result. |

## External calls & errors
llm's tool, with_tools, _build_body, with_transport, chat, tool_calls, execute_tools, append_tool_results, run_tools and tool_error drive all behavior. encode handles argument record rendering only. No caller catch; source fixtures never exhaust the script. Named tool failure branches report normalized content instead of aborting.

## Test vectors
| ID | Rules | Input | Expected |
|---|---|---|---|
| TL-V01 | 01–15 | Full CLI with the source fixture sequence | Exact sibling golden including request/continuation order, all error lines and transcript counts; stderr empty, 0. |
| TL-V02 | 03–07,14–15 | Anthropic [customer, balance, final], then fresh [text naming tool] | First run 2 rounds/5 turns; second run 0 rounds, no tool calls (consumed from start). |

## Risks and dead code
Comment lines are scaffolding. Source bad tool name is just a fixture string; it is never installed in the registry. Tool function values intentionally fail JSON serialization.
