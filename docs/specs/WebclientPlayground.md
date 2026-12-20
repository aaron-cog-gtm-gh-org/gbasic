# WebclientPlayground — `examples/scratch/webclient_playground.bas`

## 1. Identity
| | |
|---|---|
| Source | 57 lines, wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.examples.scratch.WebclientPlayground` over runtime `GbWebClient` |
| Role | Demonstrates `webclient.get`, `webclient.post`, `webclient.request` and a non-raising 404 against `https://httpbin.org` |
| Callers / callees | none / `load webclient` (:6), `encode`, `len`, `is_unknown`, `print`; native `src/eval.c` `webclient_eval_get/post/request`, `webclient_perform`, `webclient_response_value`, `json_strict_decode` |
| Golden | none tracked: httpbin bodies vary by client and over time. Baseline captured from `./gbasic` against the local fixture `java/src/test/resources/fixtures/webclient_playground/server.py` (base URL substituted in a temp copy; the tracked source is unchanged): `baselines/scratch/webclient_playground.fixture.out` |

## 2. Interface
Top-level script, no arguments, global `base = "https://httpbin.org"` (:8). Java `main` uses that base and `GbWebClient.jdk()`; `run(base, client)` takes both so a fixture can stand in.

## 3. Files
None. Network only.

## 4. Behaviour
| Lines | Request | Prints |
|---|---|---|
| :10-18 | `GET base/get?language=gbasic` | `Status: <status> <reason>`, `Content-Type: <headers["content-type"]>`, `Body bytes: <len(body)>`; if `json` present, `Query parameter: <json.args.language>` |
| :20-30 | `POST base/post`, body `encode({name:"Ada", language:"gBASIC", active:true})` | `Status`, `Response body bytes` |
| :32-51 | `request({method:"POST", url: base/anything, headers {Accept, Content-Type: application/json, X-Demo: webclient-playground}, body, timeout: 15})` | `Status`; if `json` present, `Header received by server: <json.headers["X-Demo"]>`, `Parsed JSON name: <json.json.name>` |
| :53-57 | `GET base/status/404` | `404 request returned status: 404`, `Execution continued after the HTTP error response.` |

Branches: `is_unknown(response["json"])` (:16, :48) — `json` is present only when the body parses as strict JSON; when the content type contains `json` and it does not parse, `json_error` is set instead (native `webclient_response_value`).

## 5. gBASIC semantics
- `"text" + value` renders the value with `string()`; `+ unknown` yields `unknown` text, not an error (observed) — so a missing `content-type` prints `Content-Type: unknown`.
- `record["k"]` of a missing field is `unknown`; `record.k` raises `unknown record field: k` (observed).
- `len(body)` counts codepoints, named "bytes" by the source; equal for ASCII bodies.
- Response record: `status` exact integer, `reason` text after the status code ("" over HTTP/2 or when the server sends none), `headers` with lower-case names (last value of a repeated name), `body`, then `json` or `json_error`.
- Non-2xx statuses are values, not errors. Transport failures (DNS, TLS, connect, timeout) raise `webclient request failed: <libcurl text>`.
- Request defaults (native): method GET, timeout 30 s, connect timeout ≤ 10 s, follow redirects, response cap 32 MiB, `User-Agent: gBASIC/1.0.0-rc1 webclient` unless given. libcurl adds `Content-Type: application/x-www-form-urlencoded` to a POST body that names none.

## 6. Request validation (native order; Java `GbWebClient.request`)
unknown field → `unknown webclient request field: <f>`; no url → `webclient.request requires a url field`; url type; URL empty / scheme / malformed; method type / token; headers record / name token / value string / CR-LF; body string; timeout number-or-duration and > 0; follow boolean.

## 7. Test vectors
| ID | Case | Expect |
|---|---|---|
| WP-V01 | program against the fixture over the real `java.net.http` adapter | `webclient_playground.fixture.out`; requests carry the User-Agent and form content type |
| WP-R02 | non-JSON and empty JSON bodies; 404; missing header | `json_error` text; `unknown` |
| WP-R03 | every validation refusal; transport failure | messages above |
| WP-R04 | custom method upper-cased; repeated header; reason passed through | |
| Live | `./gbasic` against httpbin.org (session run) | `Status: 200 `, `Body bytes: 309`, `Response body bytes: 483`, header and name echoed, 404 — not reproducible byte-for-byte, so not a test |

## 8. Risks / unverifiable
- R1: The JDK adapter preserves the received HTTP/1.1 reason phrase through `HttpURLConnection`. For methods it cannot send (such as PATCH, or GET with a body), the `java.net.http` fallback does not expose a reason phrase. Both adapters share one deadline per request, spanning connection, redirects, and response-body reads. The standard-method adapter follows same-protocol redirects.
- R2: transport-failure messages are JDK text, not libcurl's.
- R3: header record order follows the JDK's (sorted) header map, not wire order; this program reads headers by name only.
- R4: libcurl's automatic decompression (`Accept-Encoding`) is not replicated.
