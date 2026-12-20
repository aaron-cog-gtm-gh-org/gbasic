# FinioWatch — financial-format monitoring

Source: [stdlib/finio_watch.bas](../../stdlib/finio_watch.bas), wave 1,
batch `wave-1-05-finance-data-io`. Called by the financial-adapter cookbook
and tutorial and by [the native watch suite](../../tests/run_finio_watch.sh).
The library declares a load of `finio.bas` (27–29) but invokes no library
methods. It does not fetch, persist, read a clock, or change an adapter.
The caller owns the fetched data, last fingerprint, observation log, registry
entries and date. No global state, by-reference writes, or standalone entry.

## Entry and value contracts

| Export | Read-only inputs | Ordered output |
|---|---|---|
| `source_kinds()`, `finding_kinds()`, `observation_kinds()`, `max_detail_bytes()` | None | Lists in vocabulary order, and exact integer maximum. |
| `source(kind, detail)` | Kind; detail with required `reference, watching` and optional `last_seen, last_checked` | `kind, reference, watching`, then supplied optional fields in that order. |
| `check(src, observed, today)` | Source record; observed with required `ok`, successful fetch requires `content`, failure may supply `message`; caller's date | Finding record, variant fields below. Never modifies source. |
| `observation(obs)` | `adapter, revision, kind, detail, seen` required; `where` optional | Validated original value (preserve field order and types). |
| `observe(log, obs)` | Log record keyed by slash-joined observation identity; observation validated as above | Updated log value. Per-key record: `adapter, revision, kind, detail, first_seen, last_seen, occurrences, where` on first sight. |
| `observations_for(log, adapter)` | Log record, adapter identity | Matching rows in log key order. |
| `due(entries, today)` | Registry entries, caller's date | Due records `id, due, priority`; append `why` only for never-scheduled entry. |
| `review_queue(entries, log, today)` | Same inputs as due and the observation log | Rows `id, due, priority, observation_kinds, occurrences, rank, why`, ranked descending. |

## Source-line rules and error propagation

| Rule | Lines | Trigger and observable result |
|---|---|---|
| S01 | 33–57, 59–61 | Source kinds: `version_catalogue, document, changelog, registry_page`; finding kinds: `first_sight, unchanged, changed, unreachable`. Reject invalid kind *before* validating detail: `finio_watch.source: '<kind>' is not one of <list>` (43:9). Validate options, require reference then watching by presence; copy optional fields individually even when unknown. |
| C01 | 72–83 | Validate observed first, then require `ok`. If unequal to true return `finding, reference, watching, checked, why, means`. Finding `unreachable`; use supplied message unchanged or `the caller did not say why`; means `this watch is not working; it says nothing about whether <reference> has moved`. Do not look at content or previous fingerprint. Unknown `ok` fails at 75:5; numeric 1 compares as true. |
| C02 | 84–97 | Require and fingerprint content before inspecting source history. All successful variants return `finding, reference, watching, checked, fingerprint`. Absent `last_seen`: `first_sight`, means `nothing was known about this source before; this is the baseline`. Equal: `unchanged`, empty means. Unequal: `changed`, append `was` (old fingerprint), then means (source watching value). Present unknown history fails at 90:5. A previously supplied `last_checked` is not used. |
| F01 | 108–125 | Start 2166136261. Process every unsigned byte in sequence: XOR, multiply by 16777619, reduce modulo 2^32. Format as decimal byte length, colon, and four big-endian hash bytes as eight lowercase hexadecimal digits. The source's floor/subtract steps produce the same low 32 bits as integer wraparound. Empty is `0:811c9dc5`. Non-string content raises `byte_count: argument must be a string` (110:5). No content retained. |
| O01 | 138–168 | Observation kinds: `unknown_code, unknown_field, unexpected_length, unparsed_region, contradictory_context`. Cap `byte_count(string(detail))` at 64 inclusive, not character count. Validate options first, then required fields in order `adapter, revision, kind, detail, seen`, then kind (160:9), then size (163:9). Return the original record, not the stringified detail. Error for size: `finio_watch.observation: the detail is <n> bytes and an observation records a TOKEN, not content (limit 64). §9: observations record tokens and locations, never the content of a customer record.` |
| O02 | 174–179, 196–206 | Validate before accessing log; key is `string(adapter)/string(revision)/string(kind)/string(detail)`. No separator escaping or identity normalization; if strings coincide they intentionally share a row. On new key initialize both dates from `seen`, occurrences 1 and location list empty or singleton when `where` exists. Preserve key insertion order. |
| O03 | 179–205 | Existing key: increment occurrences, independently update maximum and minimum dates using native comparison of original values (181, 184), then add present location only when fewer than five saved and not already present. Keep first five distinct values, including explicit missing-value sentinels, in encounter order. Missing `where` does not read the stored list. Leave original adapter/revision/kind/detail and unrelated fields alone. |
| O04 | 208–216 | Iterate `keys(log)`, append matching rows comparing `adapter` via native equality. Unknown equality cannot serve as condition (211:9). Empty/no match returns empty. |
| D01 | 222–246 | Default missing priority to `periodic`. Skip exact `dormant` before looking at date or ID. If due date exists, compare `string(next_review_due) <= string(today)` by unsigned UTF-8 lexicographic order (includes equal). Retain original date value (also if unknown/nothing); future dates skip ID read. If date absent append due=unknown and why `no next_review_due has ever been set`. Other priority text is not validated here. Unknown priority fails at 234:9. |
| R01 | 253–271 | For each due row, count matching log rows and sum their occurrence values starting at 0. Positive sum: rank `2 + count(obs)`; why `review is due, and <k> kind(s) of thing this adapter could not explain have been seen <n> time(s)`. Otherwise rank 1 and why `review is due`; discard any due-only why field. Do not deduplicate input due rows. |
| R02 | 275–292 | Walk log keys in encounter order. If adapter already appears anywhere in output, skip. Otherwise add a row with due=unknown, priority `unscheduled`, observation_kinds=1, and occurrences of **only that first row**, even with later rows for same adapter. Rank `2 + occurrences`; why `not due, but production has produced <n> thing(s) this adapter could not explain -- which is the case §13 calls interesting`. A dormant registry entry with observations can appear here. |
| R03 | 298–324 | Select highest remaining rank using strict greater-than; first encounter wins ties. Due rows are inserted before observation-only rows. Empty input returns empty. |
| H01 | 328–352 | Option dictionaries must be records (330:9); reject first extra field in input key order (334:13), listing known keys in the order passed to the helper. Missing required field is `<label> requires '<field>'` (342:9). Default only on absent key. Explicit source errors are code 2000. Missing dotted fields and incompatible conditions/types produce code 1003. No error trap or recovery in the library. |

## Precision and diagnostics

Review counts and ranks start exact. Native exact addition overflow at
180:39, 259:27, and 286:35 can emit warning 2112 and produce an approximate
value using the shared numeric semantics; the Java port forwards the warning.
When adapter identity is compared directly (211:27, 279:21), a number and
numeric-looking text remain unequal and can emit warning 2122. Membership
checks for kinds and saved locations do not emit that warning.
In-range exact values retain their precision. The hash is only a content-change
marker, not a security decision. Dates in the due comparator are lexical strings,
not normalized date parsing. Ordinary valid calls emit neither stdout nor
stderr themselves. Native caller probes print the result and exit 0; unhandled
errors print `runtime error at <source>:<line>:<column>: <message>` and exit 1.
Java exposes these errors as located values for its caller, without printing
a Java stack trace inside the library.

## Test-vector seeds

| Vector | Rules | Input → expected output |
|---|---|---|
| W01 | S01, C01, C02, F01 | Source on empty and multibyte content; baseline `6:039d63cc` for `é😀`, unchanged at repeat, changed to `6:049d655f` for `é😁`, failure with and without message. Compare full ordered native transcript, stderr empty and status 0. |
| W02 | S01, C01, C02, F01, H01 | Invalid kind before options; nonrecord, unknown key, missing required fields; numeric success with nontext content; unknown ok/history; present explicit default values. Assert exact message/code/location. |
| W03 | O01, H01 | Reject wrong kind, extra field, missing required field and 33 `é` (66 bytes); 32 `é` (64 bytes), empty and numeric tokens accepted unchanged. |
| W04 | O02–O04 | New row with/without where; earlier/later/equal sightings; deduplicate locations and cap at five; distinct keys, slash ambiguity, empty/no adapter match, and unknown seen or adapter errors. Inputs and previous output remain unchanged. |
| W05 | D01 | Past/equal/future/no-date, default/active/dormant/unknown priority, explicit missing-value dates, empty input and absent ID on admitted date. |
| W06 | R01–R03 | Due without observations, due with several distinct log rows, repeated observations on not-due adapter use only first log row, dormant observations admitted, stable equal ranks across both passes, zero sum and empty queue. |
| W07 | O03, R01, R02 | Count overflow at each addition location: native 2112 on stderr, successful return with approximate number and no error. |

No original same-stem stdout golden exists; W01/W04/W05/W06 share the native
caller transcript in Java test resources. Existing native semantic, wiring
and structural tests are separate from that transcript.
