# LlmAskJsonTest

## Identity & role
Wave 1, `examples/llm_ask_json_test.bas` → `org.gbasic.migration.examples.LlmAskJsonTest`. Standalone structured-output exercise with an injected transport for every case (lines 5–34).

## Entry contract
No inputs (args unused), mutable parameters or globals. Successful completion exits 0. Invalid model reply is data, not an uncaught error for these fixtures.

## Files, keys & record layouts
No input/output file other than stdout. Each transport takes model and request (uses only `req.body` in retry_ok), returns `{status:200,headers:{},body:<encoded record>}` with model, text content block, usage 1/1, and stop_reason end_turn (38–45). Parsed values: verdict string and score integer, ok boolean, unknown sentinel, or integer array.

## Precision, dates & quirks
No arithmetic beyond array length. Index 0 is first; LF delimits fences. Retry matching is case-sensitive substring search (`find != nothing`).

## Exhaustive rules
| ID | Lines in llm_ask_json_test.bas | Trigger and action | Observable result |
|---|---|---|---|
| JS-R01 | 5–8,38–45 | Create Anthropic test handle and encode each fixture as a standard successful response. | No HTTP or wait. |
| JS-R02 | 10–13,47–49 | Clean buy, score 9. | `clean:  verdict=buy score=9`. |
| JS-R03 | 15–18,51–53 | Fenced JSON sell, score 2. | `fenced: verdict=sell score=2`. |
| JS-R04 | 20–23,59–65 | No corrective phrase → malformed reply; phrase found → object with ok true. | `retry:  ok=true (parsed on the corrective retry)`. |
| JS-R05 | 25–28,67–69 | Send prose even after correction. | `garbage: is_unknown=true`. |
| JS-R06 | 30–34,55–57 | Send [10,20,30] for `give list`; use count and first element. | `list:   count=3 first=10`. |

## External calls & errors
llm.anthropic, with_transport, ask_json and JSON encoding. `stdlib/llm.bas:1582–1610` handles parsing and corrective retry; caller announces unknown after both tries fail, never tries a third time.

## Test vectors
| ID | Rules | Input | Expected |
|---|---|---|---|
| JS-V01 | 01–06 | Unmodified fixtures and no CLI input | Five exact golden lines, stderr empty, 0. |
| JS-V02 | 04 | Request without/with exact corrective phrase | Prose / `{"ok":true}` encoded as text in HTTP 200. |

## Risks and dead code
Header says four cases but lines 30–33 execute the fifth; prose header is not authoritative.
