# FinioRates — published benchmark and exchange rates

Source: [stdlib/finio_rates.bas](../../stdlib/finio_rates.bas), wave 1,
batch `wave-1-05-finance-data-io`. Called by the finance examples and
[offline native suite](../../tests/run_finio_rates.sh). Loads `finio` for
provenance and `webclient` for transport (37–45). This is a library, not a
standalone program; it prints nothing itself. The caller controls the replay
directory and the money rate table used by subsequent conversions.

## Entry contracts and layouts

All arguments are read-only; all records below are in construction order.

| Export (source lines) | Arguments and result |
|---|---|
| `sources`, `source_ids`, `source` (57–115) | No args for the lists; identifier for lookup. Source entries: `id, name, publisher, keyless, url, revisions`; ECB inserts `kind` before URL. |
| `default_options`, `offline` (123–152) | Defaults: `limit:30, offline_dir:nothing, timeout:30, from:nothing, to:nothing`; offline returns just `offline_dir` (as given). |
| `fetch` (187–218, 324–380) | Source ID, optional options record. Interest success: `ok, source, publisher, fetched_at, observations`. JSON failure substitutes `observations:[], message` for the timestamp and observations. ECB success: `ok, source, publisher, kind:"fx", base:"EUR", from, to, fetched_at, observations, excluded`; missing required columns yields `ok:false, source, publisher, kind:"fx", observations:[], excluded:[], message`. |
| `default_fx_options`, `fx_on` (305–322, 467–490) | Default is `max_age:7 days`. Series, from code, to code, requested date, and optional FX options record. Returns unknown or `from, to, date, rate, value, derived, [how], via, on, age`. |
| `load_fx` (505–553) | Series and ordered `{from,to}` pairs. Writes into the session's `money.rate` table. Returns `loaded, pairs, skipped`; accepted entries `from,to,derived,how,dates`, skipped entries `from,to,why`. |
| `on_date`, `latest`, `revisions` (565–604) | Series and requested date for `on_date`, series only for the others. Return an original observation or unknown, or an ordered list of original revised observations. |

| Feed | Input layout and observation record |
|---|---|
| NY Fed (225–258) | JSON `refRates[]`: read required `effectiveDate`, optional `percentRate, revisionIndicator`. Output `date,rate,value,revised,location`. Location is `{kind:"json",json_pointer:"/refRates/<zero-based index>"}`. |
| Treasury (263–293) | JSON `data[]`: required `record_date,security_desc` and optional `avg_interest_rate_amt`. Output `date,rate,value,revised,security,location`. Location pointer uses `/data/<zero-based index>`. |
| ECB (345–380) | CSV header names read verbatim by name: `CURRENCY,OBS_VALUE,OBS_COM,TIME_PERIOD,CURRENCY_DENOM`. Capture `date,rate,value,base,quote,derived,revised,location`. Location is `{kind:"delimited",row:<1-based physical start line>,column:"OBS_VALUE"}`. No synthesized rates enter the observations list. |

## Line-cited rules

| Rule | Source lines | Trigger → observable behavior |
|---|---|---|
| S01 | 57–115 | Fixed keyless catalogue in order: NY Fed SOFR, EFFR, OBFR (secured SOFR; unsecured EFFR/OBFR; `last/{n}.json`; revisions supported); Treasury FiscalData average interest (`/v2/accounting/od/avg_interest_rates`, no revisions); ECB EXR daily EUR reference rates (`D..EUR.SP00.A?startPeriod={from}&endPeriod={to}&format=csvdata`, no revisions). ID match is case-sensitive; unmatched ID errors at 113:5 listing all known IDs. |
| S02 | 121–152, 187–194, 305–322 | Nothing takes defaults. Fetch rejects nonrecord at 133:9 and the first unknown key at 138:13; FX lookup uses native `keys` (nonrecord at 314:5), rejecting unknown key at 316:13. Values overlay without validation at this stage. Fetch validates options before resolving ID; ECB dispatches by source kind. |
| T01 | 154–169, 196–198, 345–348 | Replay reads `string(offline_dir)/<id>.<json or csv>`; missing file is an error at 158:13, not an empty series or live fallback. Live uses GET with supplied timeout; only status 200 is accepted (other status raises at 166:9). NY Fed fills `{n}` with stringified limit; Treasury URL has no substitution. Interest feeds ignore window. |
| I01 | 199–218 | Decode replay/HTTP body with gBASIC JSON rules. A leading UTF-8 BOM is skipped with warning 2132. Decode refusal yields an unsuccessful result with an empty observation list and `the publisher's response was not JSON: <decoder message>`. Successful decode dispatches on NY Fed ID prefix vs Treasury. Stamp current time after shaping. |
| I02 | 225–258 | Absent `refRates` → empty. For every row, string-convert date; absent/null percent rate → unknown rate and value, otherwise keep value and stringify it. Missing revision field → unknown; present field → true iff trimmed string conversion is nonempty (explicit null becomes `nothing`, not empty). |
| I03 | 263–293 | Absent `data` → empty. Missing or trimmed empty average rate → unknown text/value; otherwise preserve trimmed publisher text including zeros, and parse numeric value. Explicit null stringifies to `nothing` and fails conversion. Date and security stringify; no publisher revision flag means unknown. |
| F01 | 324–338 | End absent → today; otherwise apply native date modifier. Start absent → end minus `limit × 1 day`; otherwise parse start. Substitution produces a date window, but replay does not filter the actual returned rows. |
| F02 | 345–380 | Iterate CSV lazily in source order. A delivered row missing CURRENCY or OBS_VALUE returns structured failure, discarding earlier rows/exclusions; header-only/empty has no row to reject. Exact OBS_COM `Indicative rate` → record currency once in encounter order and skip. Trim OBS_VALUE; skip empty. Otherwise capture original fields with decimal numeric value and CSV provenance. Malformed CSV raises; tolerated header spaces/unnamed tail can warn 2133. |
| F03 | 384–403, 407–440 | Identity takes precedence and returns text `1`, value 1, no origins. For the first exact quote/date match, base→quote uses original rate/value, inverse uses reciprocal, and cross uses destination per base divided by origin per base. Missing either required side → unknown. Derived results include explanatory `how` and one or two observations (origin before destination). Zero divisor raises; non-positive quotient is refused by log10. |
| F04 | 443–490 | Deduplicate and sort publication dates; iterate dates on/before stringified requested date, retaining the last usable answer (not simply the latest row). No answer → unknown. If a result exists, parse its publication date and subtract it from requested date. Only ages strictly greater than the duration cap are refused; otherwise append requested date and civil duration. |
| L01 | 505–540 | For each pair in input order and each sorted unique date, skip unknown rates; call the recorder for each known rate and stop that pair at first refusal. Successful registration before refusal is not undone, but a skipped pair's dates do not add to `loaded`. No usable date yields `the series carries no publication with both currencies`. Successful pair uses last known derived flag and last derived explanation (initially empty). |
| L02 | 544–553 | Convert date and call `money.rate` on the ordered pair and rate string. On error, capture only its message, clear it, return text, and continue other pairs. Without a date cap the money table can carry rates forward indefinitely; use fx_on for stale-rate refusal. |
| Q01 | 565–590 | Scan in encounter order. `on_date` compares original observation date to stringified request and takes maximum eligible date; `latest` has no bound. Strict greater on replacements means first row wins equal dates. No eligible observation → unknown. |
| Q02 | 594–604 | Skip unknown revision; append each row whose remaining revision flag is truthy, preserving encounter order. |

## Precision, errors, and Java boundary

The native rate text/value split is deliberate (19–36, 236–245, 261–262).
Published decimals remain decimal in Java, including exponent-form numbers;
text feeds do not lose lexical padding. When the original number's display
uses scientific notation, Java retains that display beside the exact decimal.
The native binary formatter can round input beyond its numeric precision;
Java intentionally retains those input digits. For a derived rate (397–403), the
source computes `max(0,9 − floor(log10(quotient)))` fractional places and then
rounds. Use integer/decimal magnitude and division with half-away-from-zero
rounding rather than importing native binary rounding noise. Civil age is
an elapsed duration, not a count of publication days. Lexical date comparisons
use UTF-8 byte ordering before any explicitly called conversion.

There are no output statements, retries, authentication, persistent writes or
global state other than the rate registration. Native unhandled errors produce
located stderr and exit 1; Java returns records or raises located stackless
`GbError` for a caller to handle. Status and warning probes should not depend
on live publisher access. No executable dead code.

## Test-vector seeds

| Vector | Rules | Inputs → oracle |
|---|---|---|
| R01 | S01–S02,T01 | Catalogue/defaults; unknown ID, nonrecord and extra options; missing OBFR replay, transport status other than 200. |
| R02 | I01–I03,Q01–Q02 | Recorded SOFR/Treasury opening rows, padded Treasury text, null/missing/blank inputs, revised/unknown flags, malformed and empty JSON, bounds and date ties. |
| R03 | F01–F02 | ECB replay 354 observations with USD row 343; explicit/default windows; multiline CSV provenance; blank/indicative rows; missing columns, malformed body and header warning. |
| R04 | F03–F04 | EUR/USD 1.1642; reciprocal 0.8589589418; USD/GBP 0.7405616357 on Dec 27 using Dec 24, age 3 days; identity, missing side, zero divisor, negative quotient, stale/overridden BGN, indicative exclusions. |
| R05 | L01–L02 | USD/GBP and EUR/USD load 24 rows total, EUR/BGN is skipped by money with its reason, conversions use rates after their date; missing/identity pairs and partial registration. |
