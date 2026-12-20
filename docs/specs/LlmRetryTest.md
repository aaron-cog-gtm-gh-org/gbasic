# LlmRetryTest

## Identity & role
Wave 1, `examples/llm_retry_test.bas` → `org.gbasic.migration.examples.LlmRetryTest`. Offline backoff demonstration (lines 1–7); calls llm.

## Entry contract
No input other than unused args. Success 0; library failures would propagate. No global mutable state.

## Files, keys & record layouts
No files or external hosts. Transport reads `req.attempt` and returns `status,headers,body` (19–30); second response header has exact key `Retry-After` and string value `5`. Final body has model, text block, usage 3/2 and stop end_turn. Final print uses text and usage only.

## Precision, dates & quirks
Retry decisions operate on attempt numbers 0 and 1. Delay is seconds, formatted as gBASIC string; no real wait or money arithmetic. Third branch covers any attempt other than 0 or 1.

## Exhaustive rules
| ID | Lines in llm_retry_test.bas | Trigger and action | Observable result |
|---|---|---|---|
| RT-R01 | 6–13 | Make Anthropic test handle, inject flaky transport and tick sleeper, chat with sys and a user turn `go`. | llm starts at attempt zero. |
| RT-R02 | 18–22,32–35 | Attempt 0 → 500, no header, empty body; llm exponential backoff. | tick prints `backoff 1s`. |
| RT-R03 | 23–27,32–35 | Attempt 1 → 503 with Retry-After 5, empty body; llm prefers header. | tick prints `backoff 5s`. |
| RT-R04 | 14–16,28–30 | Other attempt → 200, completed fixture. | Prints `result text: done` then `usage in=3 out=2`. |

## External calls & errors
llm.anthropic, with_transport, with_sleep and chat. `stdlib/llm.bas:419–448` runs the retry loop, not the caller. tick returns implicitly; it doesn't sleep, throw or mutate model/request state.

## Test vectors
| ID | Rules | Input | Expected |
|---|---|---|---|
| RT-V01 | 01–04 | Normal run | Four golden lines; stderr empty, 0. |
| RT-V02 | 02–04 | Transport invoked at attempts 0, 1, 2 | Status 500/no header, 503/Retry-After, 200/done. |

## Risks and dead code
No dead executable code. Sleeper interface is library-owned, and is not a monetary/decimal path.
