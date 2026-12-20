# llm

## Identity and entry contract

Wave 0, batch `wave-0-16-stdlib-utilities`. `stdlib/llm.bas:4-28` is a
synchronous JSON client for Anthropic Messages and OpenAI-compatible Chat
Completions. Local inference uses the OpenAI adapter, not a third wire format.
Consumers include the transcript, replay, embedding, pricing and split-request
fixtures (`tests/run_llm_transcript.sh:67-127`). The module loads webclient;
it holds no transcript, credentials, retry counters or registries globally.
All setters return updated handle values; they do not mutate the input handle.

| Entry points (arguments in order) | Result / effect | Source |
|---|---|---|
| anthropic(model,key), openai(model,key), local(base_url,model) | Ordered model handle; local is keyless | stdlib/llm.bas:35-75 |
| offline(m,dir), replay(m,dir), with_transport(m,fn), with_sleep(m,fn), with_tools(m,tools), with_max_tool_rounds(m,n), with_embed_model(m,name), with_volatile(m,paths), with_prices(m,prices) | Handle with one replaced field, with validation where shown below | stdlib/llm.bas:79-126,765-771,1033-1049,1244-1255 |
| request(m,system,messages), answer(m,response), chat(m,system,messages) | HTTP request record; normalize response; send then normalize | stdlib/llm.bas:1087-1141 |
| text(s), tool_call(id,name,args), tool_result(id,content,is_error), message(role,parts) | Canonical transcript construction | stdlib/llm.bas:471-504 |
| parts_of(msg), text_of(msg), to_wire(m,messages), from_response(m,response) | Canonical parts, concatenated text, provider wire turns, canonical assistant turn | stdlib/llm.bas:506-748 |
| embed(m,texts), count_tokens(m,system,messages) | Input-ordered embeddings; Anthropic exact preflight count | stdlib/llm.bas:786-846,1260-1283 |
| canonical_request(m,request), fingerprint(m,request) | Canonical text, lowercase eight-digit 32-bit FNV-1a filename key | stdlib/llm.bas:865-1030 |
| ask(m,system,prompt), ask_json(m,system,prompt) | One user turn, yielding text or decoded JSON; one JSON correction turn on syntax failure | stdlib/llm.bas:1286-1290,1314-1598 |
| cost(usage,price), add_usage(a,b) | Currency-checked exact money or unknown; four-field usage sum | stdlib/llm.bas:1149-1240 |
| tool(name,description,schema,fn), tool_error(message), tool_calls(response), execute_tools(m,calls), append_tool_results(m,messages,response,results), run_tools(m,system,messages) | Definition / controlled error / normalized calls / ordered results / transcript / bounded loop | stdlib/llm.bas:1637-1810,1812-2099 |

## Records, files and external calls

- Handle order: format, base_url, model, key, keyless, env_var, temperature
  (0), max_tokens (1024), timeout (60 seconds), retries (3), offline_dir,
  replay_dir, embed_model, volatile (empty array), transport, sleep_fn, tools,
  max_tool_rounds (8), prices. Unspecified seam fields are unknown. API origins
  are `https://api.anthropic.com` and `https://api.openai.com`; local uses
  the supplied origin verbatim. Environment keys are `ANTHROPIC_API_KEY`
  and `OPENAI_API_KEY` (`stdlib/llm.bas:35-75,146-159`).
- Split request order: method, url, headers, body, timeout; retry seam:
  url, headers, body, attempt, fingerprint, canonical. Response seam:
  status, headers, body. Common output: raw, model, text, usage, stop_reason,
  tool_calls, optional cost; the loop appends rounds then messages.
  Usage/price order for calculations: input, output, cache_read, cache_write.
  (`stdlib/llm.bas:238-285,419-449,1118-1141,1181-1239,2078-2099`).
- Offline reads `<dir>/<format>_response.json` into body, status 200,
  empty headers. Replay reads `<dir>/<key>-<attempt>.json`, decodes,
  checks optional request, uses optional status (default 200), JSON-encodes
  body and sets empty headers. Reads join lines with LF; neither seam writes
  files. Missing files refuse with the expected path (`stdlib/llm.bas:295-318,1058-1081`).
- Part records: kind/text/raw, kind/id/name/args/raw (optional args_error),
  kind/id/content/is_error/raw. Message: role, parts. Definition:
  name/description/schema/fn; normalized call: id/name/arguments/error;
  execution result: id/name/content/is_error (`stdlib/llm.bas:471-504,522-588,1696-1701,1755-1770,1960-1970`).

## Branch and error map

| Rule | Source | Trigger and observable result |
|---|---|---|
| L1 | stdlib/llm.bas:79-159,765-771,1033-1049 | Setters replace values. Tools require array, checked definitions and unique names; round cap numeric and at least one; embedding model string; paths array of strings. Field/array readers return unknown for absent or wrong shape. Keyless returns empty key; otherwise nonempty string key wins, then nonempty environment value, else refuse before sending, even in replay/offline. |
| L2 | stdlib/llm.bas:162-222,1118-1121 | POST to Anthropic /v1/messages or OpenAI /v1/chat/completions. content-type first; Anthropic x-api-key and version 2023-06-01, OpenAI Bearer only if nonempty. Anthropic order model/max_tokens/temperature/[system]/messages/[tools]; OpenAI order model/temperature/max_tokens/messages/[tools], with optional first system turn. Include system only if nonempty string; include tools if array, even empty. Wire JSON preserves insertion order. |
| L3 | stdlib/llm.bas:225-285,1127-1141 | Require status and body; status other than 200 raises with provider reason and details. Decode body as supplied. Anthropic concatenates text blocks (no separator), absent content array gives unknown; OpenAI reads only choice zero. Missing model/stop/text fields stay unknown; JSON null stays nothing. Missing usage yields all unknown; Anthropic absent cache counts are zero; OpenAI cached prompt count is removed from prompt total and cache_write is zero. Cost appears only with a record price table and uses the requested model. |
| L4 | stdlib/llm.bas:289-451 | Injected transport > replay > offline > webclient. A direct transport exception propagates. Status 200 succeeds; only 429 or >=500 retries within budget; delay is a digit-only Retry-After (uppercase spelling first, then lowercase on unknown), else 1,2,4,… capped at 30. Budget counts sleeps/extra attempts; attempt starts at zero. Provider error reason is error.message or string error, kind error.type, otherwise first 300 characters of trimmed body; absent body gives empty reason/kind. Failure carries message/source/status/reason/kind/body; split answer has no retries. |
| L5 | stdlib/llm.bas:471-602 | Message validates role string, parts array, record parts with recognized kind. Any record with parts array counts as already canonical. Legacy input: nonrecord gives []; nonempty string content gives text; tool role produces one result (JSON-encoding non-string content); array content converts recognized Anthropic text/use/result blocks and drops others, concatenating nested tool-result text. Append OpenAI tool calls after content, preserve each raw block, keep args_error if normalization fails. text_of concatenates only text. |
| L6 | stdlib/llm.bas:604-748 | Pass legacy wire turns untouched. Anthropic emits one message, emits each part's record raw verbatim if present, otherwise translates and includes is_error only when true. OpenAI concatenates text, serializes args into a JSON string unless a raw call is present, groups calls in head turn, emits tool result messages after head; omit empty head when no calls. Decode assistant responses using Anthropic text/use blocks only or OpenAI nonempty text and calls; retain raw. |
| L7 | stdlib/llm.bas:773-846 | Validate nonempty array of strings before provider/model checks. Anthropic refuses. OpenAI POST /v1/embeddings with model/input, same transport and canonical fingerprint. Fence/JSON preflight; no data array or wrong count refuses. Validate numeric in-range index then array vector; assign by provider index, then refuse holes (including duplicate-index batches). Vector elements themselves are not checked. |
| L8 | stdlib/llm.bas:865-1030,1058-1110 | Strip volatile dotted paths in list order: record names and numeric array positions, removing array entries (later indices shift). Missing/scalar paths leave original value; invalid array numeric conversion raises. Canonical uses lexically sorted record keys, skips raw at every depth, uses array order, s+character length+colon+value for strings, native string form otherwise. 32-bit FNV-1a reads UTF-8 bytes but stops after the number of characters, not the byte length. The hash is only a filename. Compare the optional recorded canonical request before using the body; mismatch refuses. Chat canonical fields model/system/messages/tools, independent of HTTP headers/endpoint. |
| L9 | stdlib/llm.bas:1149-1255 | Price must be record with only known usage keys, nonnegative money per million in one currency. Unknown price returns unknown before usage validation. Known-unknown counts or nonzero counts without price give unknown. Absent/nothing counts are zero. Multiply each rate by count, sum checked money then divide by a million once (half-even at guard precision); no tokens gives zero in first price currency, or unknown if no rates. add_usage similarly maps omitted/nothing to zero and propagates explicit unknown through arithmetic. |
| L10 | stdlib/llm.bas:1260-1289 | Only Anthropic supports counting; send /v1/messages/count_tokens without temperature/max_tokens with separate canonical count_tokens=true; response input_tokens must be numeric. ask returns text from one legacy user message. |
| L11 | stdlib/llm.bas:1314-1598 | JSON scanner requires one complete array/object/string/number/true/false/null, JSON whitespace and recognized escapes; no trailing data/comma, leading plus/zeros or incomplete fraction/exponent. String scanner checks escape syntax but not raw controls or surrogate pairs. Decoder can still reject accepted syntax (e.g. duplicate keys). Fence stripping trims, recognizes leading triple ticks, removes first line if newline exists and truncates at first remaining triple tick. Non-string/scanner miss yields unknown, triggering exactly one corrective chat with original prompt, prior assistant text and fixed correction. This is independent of HTTP retries; the second miss returns unknown. |
| L12 | stdlib/llm.bas:1637-1796 | Tool names are 1–64 ASCII letters/digits/_/-, description string, schema record, callback function. Advertise name/description/input_schema or type=function/function(name,description,parameters), never callback. Normalize raw arguments: record unchanged; blank, nothing or unknown -> {}; malformed syntax or decoded non-record -> different diagnostic with empty arguments; missing call arrays give []. |
| L13 | stdlib/llm.bas:1798-2012 | For each call in order: argument parse error first, then exact registered name, then schema required strings before properties in field order; implemented type names string/boolean/array/object/number/integer, other names unconstrained. One record argument; callback exceptions propagate. A returned record with string error is a controlled failure; otherwise only recursive scalar/absent/array/record allowed. Raw string stays string; non-encodable serializable value yields the string null. |
| L14 | stdlib/llm.bas:1924-1947,2014-2099 | Append original messages, provider's raw assistant turn after removing unknown record fields recursively (not array entries), then Anthropic one user turn containing results or one OpenAI tool message per result. Loop checks empty calls before cap, checks cap before running callbacks, increments after appending results. Final answer carries rounds and input to the final call; it does not append that final assistant turn. |

## Parity vectors and limits

| Vector | Rules | Inputs and observations |
|---|---|---|
| Split request | L1–L4,L10 | `tests/llm_split_test.bas:65-170`: compare injected URL/headers/body with split request; check non-200 detail records, missing fields and usage. |
| Canonical transcript | L5–L6,L8,L12 | `tests/llm_transcript_test.bas`: mixed text/call/result, legacy passthrough and raw fidelity; key order and volatile paths; non-ASCII byte lengths. |
| Fixtures | L4,L8 | `tests/llm_replay_test.bas:25-93`: two turns differ in replay, are equal offline; 429 then success; changed volatile system still matches, different message misses, stale canonical refuses. |
| Batch and count | L7,L10 | `tests/llm_embed_test.bas`: shuffled rows placed by index, duplicate leaves a hole; test missing model and malformed replies. Same content hashes differently for count/chat. |
| Price | L3,L9 | `tests/llm_cost_test.bas`: zero, unknown and cache splits; sum usage before division to avoid rounding each call; reject bad rate keys/types/currencies. |
| Tool and JSON refusals | L11–L14 | `tests/negative_llm_tool_*.bas`: duplicate/non-callable/round cap; test schema required/type, model-supplied unknown name, invalid args, callback error, non-serializable response, one corrective turn. |

The Java transport is synchronous and injectable; callers can separately use
request/answer with their own async transport. Tests need neither provider
accounts nor network access to providers. Raw Java strings cover UTF-8 text,
not arbitrary invalid UTF-8 bytes. The JDK and libcurl can differ in
redirect limits, content-encoding negotiation, and OS/TLS failure diagnostics
(`src/eval.c:24475-24555`). The replay key is not an authentication
mechanism; volatile paths and user-selected fixture directories are trusted
configuration. Only explicitly registered application callbacks can be invoked.
Native function values have a name in canonical rendering
(`src/eval.c:20265`); Java tool callbacks can override
`ToolFunction.replayName()` when naming a fixture shared with a native run.
