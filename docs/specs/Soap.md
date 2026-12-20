# Soap — `stdlib/soap.bas`

## 1. Identity
| | |
|---|---|
| Source | `stdlib/soap.bas` (2558 lines), wave 0, batch `wave-0-32-finance-data-io` |
| Java | `org.gbasic.migration.stdlib.Soap` (+ runtime `GbSoapXml`, `GbWebClient`, `GbError`) |
| Role | A SOAP 1.1/1.2 client library: envelopes, posting, reading answers and Faults, WSDL 1.1 document/literal services with typed calls, and WS-Security (UsernameToken, Timestamp, RSA signing and verifying). No server (:4-15, `docs/soap_design.md`). |
| Callers | `tests/soap/soap_test.bas`, `wsdl_test.bas`, `invoke_test.bas`, `wsse_test.bas`, `describe.bas`, `calls.bas` (driven by `tests/run_soap.sh` against `tests/soap/service.py`, spyne). No example program loads it. |
| Callees | `load xml` (`xml.parse`, `xml.encode`, `xml.canonicalize`), `load webclient` (`webclient.request`) (:17-18); builtins `sha1`/`sha256`/`sha512`, `rsa_from_pem`, `rsa_sign`/`rsa_verify`, `x509_parse`, `random_bytes`, `base64_*`, `now`, `regex`/`match`. |
| Golden | none tracked for the library. Baselines: the native suite's stdout and its 323 HTTP exchanges with spyne, recorded by `java/src/test/resources/fixtures/soap/capture.py` (suite run on the unchanged source: soap 61 / wsdl 22 / invoke 44 / wsse 30 checks, 0 mismatches; 6 describe outputs; 200 typed calls). |

## 2. Interface (public functions; the rest are `_`-private)
| gBASIC | Java | Lines |
|---|---|---|
| `client(endpoint, options)` | `Map client(Object, Object)` | :32-69 |
| `escape(t)` | `static String escape(Object)` | :88-106 |
| `element(name, content, options)` | `String element(Object, Object, Object)` | :108-193 |
| `envelope(c, body, header)` | `String envelope(Map, String, List)` | :195-211 |
| `http_headers(c, action)` | `Map httpHeaders(Map, String)` | :213-233 |
| `call(c, action, body, options)` | `Object call(Object, Object, Object, Object)` | :235-262 |
| `reply(c, status, text)` | `Object reply(Map, Object, String)` | :267-314 |
| `values(node)` | `Object values(Object)` | :416-452 |
| `service(wsdl, options)` | `Service service(Object, Object)`; `svc.call(op, args)` → `Service.call` | :480-531, :1384 |
| `describe(svc)` | `String describe(Object)` | :1248-1346 |
| `invoke(svc, operation, args, options = nothing)` | `Object invoke(Object, String, Object, Object)` | :1396-1434 |

Values: a client is an ordered record `{ endpoint, version, headers, header, timeout, security }` (:36); a service record `{ endpoint, version, port, client, operations, types, call }` (:528) is the Java `Service` (accessors of the same names). Answers are `xml.parse` element records `{ name, qname, ns, attrs, children }`. Errors are `error "..."` → `GbError` with the identical message; a Fault is `Soap.Fault` (a `GbError`) whose `details()` is the source's `error.details` record (:390-414).

No globals; the library holds no state between calls. Java's constructor injects what the source takes from the process: the HTTP transport (`GbWebClient`), the clock (`now()` for Timestamps and expiry), the directory relative file paths resolve against, and the warning sink (`warning "..."`).

## 3. Files and external calls
| What | Where | Lines |
|---|---|---|
| WSDL/XSD from a `{file}` (`exists`, `read`) | `_load` | :548-555 |
| WSDL/XSD over HTTP GET, timeout 60, status must be 200 | `_load` | :543-547 |
| POST of the envelope, `timeout: c.timeout` | `call` | :258-261 |
Every network call goes through `GbWebClient.request`; tests replace its transport with the recorded exchanges (no live network). No file is written.

## 4. Behaviour
### 4.1 client (:32-69)
- Endpoint must be nonempty text, else `soap.client expects the service's address as text, ...`.
- Defaults version `"1.1"`, headers `{}`, header `[]`, timeout `60`, security `{}`; `unknown`/`nothing` options return the defaults.
- Options in insertion order: `version` ∈ {"1.1","1.2"}; `headers` a record; `header` via `_header_blocks` (:71-86: one XML string or an array of them); `timeout` a number > 0; `security` via `_security` (:2229-2272). Anything else: `soap.client: unknown option 'K' (the options are: version, headers, header, timeout, security)`.

### 4.2 escape / element (:88-193)
- `escape`: `string(t)`, NUL refused (`soap: a value holds a NUL byte, which XML cannot carry`), then `& < > " '` escaped.
- `element`: name must match `^[A-Za-z_][A-Za-z0-9_.-]*$` (:136-142) else `soap.element: 'N' is not an XML element name`; options `ns`, `prefix` (default `m` with a namespace), `qualify` (default true: children carry the prefix), `attrs`. Content: `unknown`/`nothing` → `xsi:nil="true"`; a string/number → escaped text; boolean → `true`/`false`; a record → one child per field in order; an array → its items' XML fragments concatenated (an empty array is the empty element `<m:x ...></m:x>`, never `<x/>`).

### 4.3 envelope / http_headers / call / reply (:195-314)
- `envelope`: `<?xml version="1.0" encoding="UTF-8"?><soap:Envelope xmlns:soap=NS>` + `<soap:Header>` (client blocks then the call's, only if any) + `<soap:Body>` + body. With `security`, `_secured_envelope` (:2329-2375).
- `http_headers`: 1.1 → `Content-Type: text/xml; charset=utf-8`, `SOAPAction: "A"`; 1.2 → `Content-Type: application/soap+xml; charset=utf-8; action="A"`, no SOAPAction; the client's headers after.
- `call` refuses a non-client, non-text action, a non-text body (`... not record`), an action with `"`/CR/LF, an option other than `header`.
- `_reply_body` (:271-314) in order: not XML → `HTTP S from E, and not a SOAP envelope: BRIEF` when S≠200 else `the answer from E is not XML: BRIEF`; root not `Envelope` → the HTTP-S message; other envelope namespace → `E answered a SOAP V envelope to a SOAP W request; give the client { version: "V" }`; no Body; the Body's first element a Fault in the envelope namespace → raise (any status, 200 included); status ≠ 200 → `... with a SOAP answer that is not a Fault`; `verify` configured → `_verify_answer`. `_brief` (:326-336) folds CR/LF to spaces, trims, cuts at 117 + `...`. Empty Body → `unknown`.
- `_raise_fault` (:390-414): 1.1 `faultcode/faultstring/faultactor/detail`; 1.2 `Code/Value`, `Subcode/Value`, `Reason/Text`, `Node`, `Detail`; message `soap.call: E answered a fault: CODE: REASON`; details `{ status, fault, subfault, reason, actor, detail }` with detail as inner XML.

### 4.4 values (:416-452)
`unknown` → `unknown`; not an element → refused; `xsi:nil` true → `unknown`; no element children → the text (spaces kept: answers are parsed with `keep_space: true`, :316-324); else an ordered record by child name, a repeated name becoming a zero-based array in document order; attributes dropped.

### 4.5 service (:480-531) and loading (:535-760)
- Options `port`, `version`, `endpoint`, `base` (text) and client options passed through; unknown option refused by name. WSDL is a `{file}`, an `http(s)://` URL, or text starting `<` (with `base` for its relative imports); else `'BRIEF' is not a URL ...`.
- `_load` follows `wsdl:import`, `xs:import`, `xs:include` (chameleon namespace) once per location, at most 50 documents (:540). Relative locations resolve against the importing file/URL (`_resolve`, :641-672; `_url_tidy` removes `.`/`..`); text without a base cannot import (`... which is relative to nothing; give the option base`).
- WSDL 2.0 refused; `_choose_port` (:867-900): a port's binding must exist; SOAP ports only; exactly one match of port/version or the "has N SOAP ports, so say which" / "no port matches" refusals listing `NAME (SOAP V)`.
- `_operations` (:902-945): document/literal only (`rpc style` and `use="encoded"` refused), action from `soap:operation soapAction`, message parts by element.
- `_compile_all` (:955-1246): XML Schema compiled to a type table: built-ins, named/anonymous simple types (restriction, enumeration, list, union → string), complex types (sequence, choice, all, group refs, element refs, `any`, attributes, attribute groups, complexContent extension/restriction, simpleContent), `minOccurs`/`maxOccurs`, `nillable`. Unread constructs (e.g. `xs:assert`) refused naming the type and file; an undeclared prefix or undefined type refused.

### 4.6 describe (:1248-1346)
One line per operation (`name (action)`), then input/output elements and their fields, indented by two per level: `{ns}name : TYPE [min..max]`, ` nillable`, enumerations in parentheses, `list of`, attributes `@{ns}name : TYPE required|optional`. Recursion is cut at a type already on the chain (:1352).

### 4.7 invoke / typed calls (:1384-2204)
- Unknown operation → `the service has no operation 'X'; its operations are ...`. Arguments are a record of parts (`_out_parts`) or the single part's fields.
- `_out_content` (:1497-1607) checks, in order: unknown part/field (with a near-miss `did you mean`, :1641-1648), a record where the schema wants one (`is a string, and the WSDL makes it a record of: ...`), required attributes, required children, choices (two given → refused), `maxOccurs`, nil only when nillable.
- `_xsd_text` (:1701-1781): ints by range per built-in (`_int_types` :1692-1699), fractions refused for integer types, decimals never with an exponent (`_plain_number` :1783-1811), doubles `INF`/`-INF`/`NaN`, booleans from `true/false/1/0`, dates/times/dateTimes as UTC (`_instant_text`), durations ISO 8601 with one sign (`_iso_duration`), base64/hex from bytes, enumerations enforced.
- Reading (`_in_value` :1930-2033, `_xsd_value` :2066-2140): `xsi:type` selects a derived type; unknown elements warned and dropped; a repeated single element refused; integers past exact range warned (:2101-2103); a fraction of a second cut with a warning; a dateTime without offset read as UTC with a warning; an offset applied; a date's/time's zone dropped; an enumeration miss kept with a warning; an unparseable value refused with its type.

### 4.8 WS-Security (:2206-2558)
- `_security` (:2229-2272): fields `username`, `password`, `password_type` (`text`|`digest`), `timestamp` (whole seconds ≥ 1), `sign`, `verify`, plus test-only `fixed_nonce`/`fixed_created`; pairing rules for username/password.
- `_sign_options` (:2288-2327): `key` (PEM text or an RSA key), `certificate` (PEM or DER), `digest` sha256 (default) or sha512; SHA-1 refused; key and certificate must share modulus and exponent.
- `_secured_envelope` (:2329-2375): Timestamp (`TS-1`, ttl `timestamp` or 300 when signing), BinarySecurityToken (`X509-1`), UsernameToken (digest = Base64(SHA-1(nonce + created + password)), 16-byte nonce), Signature over `#TS-1` and `#id-Body` with Exclusive C14N and RSA-SHA256/512; `mustUnderstand` `1` (1.1) / `true` (1.2).
- `_verify_answer` (:2419-2503): refusals, in order: encrypted, no Security header, no Signature, more than one, another certificate, no SignedInfo, a canonicalization other than Exclusive C14N, a signature method other than RSA-SHA1/256/512, a reference not to an element, a transform other than exc-c14n, a digest other than SHA-1/256/512, a changed element, a Body not covered, a bad signature, an expired Timestamp (by the injected clock). A duplicated signed ID is refused by `xml.canonicalize`.

## 5. Value semantics carried into Java
- Records are `LinkedHashMap` (insertion order is output order: element children, describe lines, values); arrays zero-based `ArrayList`.
- `unknown` vs `nothing`: both mean "absent" for options and nil; `values` answers `unknown`; Java uses `GbPrint.Missing`.
- Numbers are `GbNumber`: exact integers/decimals stay exact; `xs:float/double` are the double (`GbNumber.inexact`), as gBASIC's `number * 1e0`.
- Dates are `GbDateTime` (whole seconds, UTC), durations `GbDuration` (authored components).

## 6. Test-vector seeds (all used by the Java tests)
- `tests/soap/*.bas` stdout, byte-exact: `fixtures/soap/{soap_test,wsdl_test,invoke_test,wsse_test}.out`, `describe_0..5.out`, `calls.out` (200 generated cases, `cases.json`).
- Each request the Java library sends is held byte-identical (method, path, body, Content-Type, SOAPAction, Authorization) to the native library's recorded one, except fresh nonces and per-run signatures.

## 7. Divergences, unsupported behaviour, risks
- **Malformed XML wording**: libxml2's parser messages (e.g. `Premature end of data in tag r line 1`) are not reproduced; the JDK's are given after the same `xml:` prefix. SOAP's own messages are unaffected (an unparseable answer is reported by SOAP's text).
- **DTDs**: native `xml.parse` reads past a `<!DOCTYPE>` without fetching it; `GbSoapXml.parse` refuses every DTD (hardening against XXE/billion-laughs). An answer with a DTD is therefore "not XML" in Java.
- **`xml.canonicalize` subset**: `GbSoapXml.canonicalize` implements Exclusive C14N 1.0 without comments and the options `id`, `id_attribute`, `element`, `namespace` — all the library uses. `exclusive: false`, `comments`, `inclusive_prefixes`, `exclude_signature`, `signed_info` are refused naming the runtime.
- **Signatures in tests**: the native run's signed requests were checked by xmlsec; the Java ones by the JDK's XML Signature validator (secure validation on), using keys keytool makes per run. The signed answers are the native run's recordings, read at their recorded time (`clock.txt`).
- Dead code: none found; `_text_or_empty` (:356-362) is used by Fault reading only.
- Risk: WS-Security uses RSA PKCS#1 v1.5 as the source does; SHA-1 is accepted only for verifying (as the source).
