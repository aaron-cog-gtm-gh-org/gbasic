# market — gBASIC parity contract

## Identity & role

Wave 0 `stdlib/market.bas` → `org.gbasic.migration.stdlib.Market`.
Provides daily price/volume frames to downstream stats and finance programs.
Loads the built-in `webclient` (71); test callers include
`tests/market_test.bas` and `tests/run_event_study.sh`.

## Entry contract

| Export | Positional inputs (read-only) | Output |
|---|---|---|
| `stooq` | none | unadjusted handle with empty key |
| `tiingo` | key string | adjusted handle carrying key |
| `offline` | handle, directory | copy with offline directory |
| `with_transport` | handle, function | copy with injected transport |
| `with_timeout` | handle, seconds | copy with timeout |
| `daily` | handle, symbol, from date, to date | `{ok,frame,adjusted,message}` |
| `closes` | same as daily | close column or unknown |

Handle fields: `provider, adjusted, key, timeout, offline_dir, transport`.
Default timeout 30; unset directory/transport unknown. Injected transport
takes (handle, request) and returns status/body. No session variables.

## Files, keys & record layouts

Fixture path is `offline_dir/provider_SYMBOL.ext` with `SYMBOL` uppercase,
trimmed and ext CSV except Tiingo JSON. Missing gives 404/empty body; present
reads lines and joins with LF (135–142). Live and simulated wire responses
carry `status,body` and the request carries `url,symbol`. CSV header keys
are lowercased and trimmed; JSON keys are lowercased only. The output frame
keeps `date,open,high,low,close,volume` in that order. No writes or IOLISTs.

## Precision, date & quirk notes

Date bounds validate order and go into the request; the received rows are
not re-filtered. T separates ISO date from timestamp, case-sensitive.
Sorting is stable ascending (strict greater-than while moving indices).
Provider adjusted status is fixed per handle; the presence of an adjusted
column, not its numerical usefulness, displaces raw for all five metrics.
gBASIC JSON null (nothing) and parser unknown collapse to unknown in a cell.
Tagged decimal numbers stay tagged; the port may not represent prices as
Java float/double directly. Symbol case/whitespace differs between the raw
URL expression and the trimmed uppercase fixture request symbol.

## Exhaustive business rules & branches

Ranges refer to `stdlib/market.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable result |
|---|---|---|---|---|
| MARKET-R01 | 75–124 | construct Stooq/Tiingo or apply one seam | set provider, flags/key or requested field | copied handle/defaults above |
| MARKET-R02 | 128–160 | custom transport set, else fixture dir set, else live | invoke custom; read named fixture or return 404; otherwise webclient GET with handle timeout then project response | transport precedence; outgoing HTTP only on final branch |
| MARKET-R03 | 165–182 | Stooq, Tiingo, or unknown provider | lowercase symbol; append .us for Stooq only if no dot; remove date hyphens only for Stooq. Tiingo includes key as `token` query value | Stooq `https://stooq.com/q/d/l/?s=...&d1=...&d2=...&i=d`; Tiingo `https://api.tiingo.com/tiingo/daily/.../prices?startDate=...&endDate=...&token=...`; else raise `market: unknown provider 'P'` |
| MARKET-R04 | 315–337 | non-string/blank symbol; reversed window; 404; 401/403; 429; other non-200 | reject in this order, after transport only for statuses | failure messages given below; 200 proceeds |
| MARKET-R05 | 186–204,339–347 | trimmed lowercase head from first 400 chars starts `<!doctype`/`<html` | scan full lowercase body for `javascript` or `verify your browser` | web-page failure with challenge or API-key hint |
| MARKET-R06 | 211–240,352–357 | first CSV parsed record, same width, wrong width, or parser error | first defines keys; trim each field; on width mismatch discard all rows with physical record line; trap parse error and use its message | rows or `market: P sent CSV that does not read: ...` |
| MARKET-R07 | 246–271,349–351,358–360 | JSON malformed/non-array; array element not record; no rows | treat malformed/non-array as empty; drop non-record members; lower keys for each record | rows or no-rows failure, same as empty/header-only CSV |
| MARKET-R08 | 276–306,362–383 | row with/without date, value is present/missing or numeric/token | skip undated row; trim date text and cut at T; use date modifier (which can fail); number passes through, other non-string/blank/null/N/A returns unknown; number() may raise for other text | adapted row; all undated is failure |
| MARKET-R09 | 406–421 | adjusted handle and corresponding key present, or fallback | return adjusted value if key exists even if null, otherwise raw key or unknown | one selected value for each of the five metrics |
| MARKET-R10 | 385–392,426–460 | rows remain | stable chronological permutation applied to all columns | `{ok:true, frame:..., adjusted:handle.adjusted, message:""}` |
| MARKET-R11 | 467–473 | result failure vs success | return unknown or close column | does not expose error-message text |

## External calls & error propagation

The CSV parser's trapped errors are captured as values. `try_decode` errors
are reduced to empty rows. Nothing traps the arbitrary injected transport
or errors in date and numeric conversion. The following failures are values
with `ok=false,frame=unknown,adjusted=false`:

| Trigger | message |
|---|---|
| empty symbol | `market.daily needs a non-empty symbol` |
| reversed window | `market.daily: from_date is after to_date` |
| 404 | `market: no data for symbol 'S' from P` |
| 401 / 403 | `market: P refused the request (HTTP N) -- check the API key` |
| 429 | `market: P rate-limited this request (HTTP 429) -- wait, or use a provider with an API key` |
| other non-200 | `market: P returned status N` |
| HTML | `market: P returned a web page rather than data` plus ` (an anti-bot challenge that needs a real browser -- this provider is not usable from an HTTP client; use one with an API key)` or ` (it may require an API key)` |
| no rows / all rows undated | `market: P returned no rows for 'S'` / `market: P rows carried no date column` |

## Test-vector seeds

| Vector | Rules | Inputs | Expected |
|---|---|---|---|
| MARKET-V01 | R01–R04,R11 | copied handles with timeout, nonexistent fixture; injected overrides offline; blank/reversed window; statuses 404,401,403,429,503 | unchanged source handles, no dispatch for invalid inputs, correct request/timeout and exact failure messages; closes unknown |
| MARKET-V02 | R05–R08 | HTML with/without challenge text; CSV wrong width (line 2), malformed quotation, header only, no dates; invalid JSON, object, primitive-only array | precise HTML, CSV, no-rows, and no-date failures |
| MARKET-V03 | R02,R06,R08,R10,R11 | reverse-ordered valid CSV with duplicate date, blanks and N/A, injected in-range request but response contains out-of-range dates | stable ordering, unknown missings, no row clipping; unadjusted close series |
| MARKET-V04 | R03,R07–R11 | Tiingo JSON object array with scalar members, mixed case, full ISO timestamp, adjusted counterparts for all columns incl. null and missing | only records count; date part extracted, adjusted null beats raw, absent adjusted uses raw |

## Open questions, dead code & risks

The migration preserves the source's Tiingo API key in the URL (179),
including the URL seen by injected transports (323–324). This is a security
observation for later remediation: callers and intermediaries must not log
the request URL, since URL logs can expose the key. Java handle/request
display omits the key and URL. The HTML branch only classifies the challenge;
it does not attempt to get through it. Tests use fixtures or injected
responses and never make a live-provider call or use a real key.
