# crypto — wave 0

## Identity & role
`stdlib/crypto.bas`, library declared at line 21. Target: `stdlib.Crypto`. Consumers include `examples/crypto_compose_test.bas` and `examples/crypto_json_hostile_test.bas`; the library does not load another BASIC file.

## Entry contract
All arguments are read-only and all results are by value. `sha256_hex(bytes)`, `sha512_hex(bytes)`, `random_hex(count)`, `random_token(count)`, `sign_cookie(valueBytes,secretBytes)`, `csrf_token(secretBytes,sessionBytes)`, and `jwt_encode(payload,secretBytes)` return text on success. `verify_cookie(signedText,secretBytes)`, `encrypt(keyBytes,plaintextBytes)`, and `decrypt(keyBytes,blobBytes)` return bytes on success. `json_decode(text)` and `jwt_verify(tokenText,secretBytes)` return ordered records. `csrf_check(tokenText,secretBytes,sessionBytes)` returns boolean. See branch table for `unknown` versus raised errors. No global state, input or stdout.

## Files, keys & layouts
No file records or channels. Signed cookies have value/MAC segments. JWT has header/body/MAC segments. Each segment is Base64url without padding on generation; components are joined by ASCII period. AES key length is 16, 24 or 32; encrypted blobs store 12 nonce bytes, ciphertext bytes and a 16-byte tag.

## Precision, date & quirks
Binary lengths/slices count bytes from zero. JSON number conversion is through gBASIC `number()` (integer/decimal/inexact); nonfinite values are refused by numeric parsing. JWT expiration is epoch seconds with a strict less-than boundary. JSON null decodes to `unknown` *inside* a successful record, distinct from whole-call refusal.

## Business rules & branches
Lines refer to `stdlib/crypto.bas`.

| Rule | Lines | Trigger | Calculation and observable result |
|---|---|---|---|
| C01 | 25–41 | Digest or random helper | Hex of SHA256/SHA512 or random bytes; `random_token` uses unpadded Base64url of count random bytes, not a count of output chars |
| C02 | 47–51 | Cookie generation | Encode value, HMAC-SHA256 the encoded text with supplied secret; encode MAC; join |
| C03 | 53–62 | Cookie verification | Split periods; wrong segment count or byte-unequal signature returns `unknown` before decoding |
| C04 | 70–78 | Authenticated cookie | Decode value; catch/clear decoder error and return `unknown`; otherwise return bytes |
| C05 | 82–88 | CSRF | Token is encoded HMAC-SHA256 over session; check compares bytes against recomputed token |
| C06 | 95–116 | Encrypt | Byte slice helper copies requested positions in order; encryption draws nonce before invoking AES-GCM with empty AAD; clear a trapped error and return `unknown`, else prepend nonce |
| C07 | 118–139 | Decrypt | Under 12 bytes returns `unknown`; split at 12, decrypt with empty AAD; catch/clear failure and return `unknown`, else plaintext |
| C08 | 158–171 | Skip whitespace | Advance over exactly space, LF, TAB and CR; stop at other char or end |
| C09 | 173–207 | Parse quoted string | Return at unescaped quote with next position; backslash maps n/t/r to LF/TAB/CR and copies other escaped chars directly; literal chars copied; missing closer or dangling escape fails |
| C10 | 209–224 | Digit scan | Only ASCII 0–9; return count at first nondigit or end |
| C11 | 244–269 | Start number | Optional minus; require digit; a zero cannot be followed by another digit; consume other leading digits |
| C12 | 270–296 | Number suffix | Optional dot requires at least one digit; optional e/E and sign require at least one exponent digit |
| C13 | 297–307 | Convert scanned number | Call number on scanned substring; return failed parse if v-v differs from zero, else numeric value and next position |
| C14 | 309–337 | Parse value | Skip whitespace; end fails; quote dispatches to string; t/f/n require exact true/false/null prefix, with null's value `unknown`; all other prefixes dispatch to number |
| C15 | 339–357 | Decode root | Nonstring, blank or missing opening brace returns `unknown`; after brace and whitespace, immediate closer returns empty ordered record |
| C16 | 358–395 | Object pairs | Require quoted key, colon and successful value; insert/update, then require comma to continue or brace to return; other char/end returns `unknown` |
| C17 | 412–442 | JWT generation | Nonrecord, non-JSON-encodable or nested array/record field returns `unknown`; otherwise encode with fixed HS256/JWT header, sign ASCII header-dot-body with HMAC-SHA256 and return 3 segments |
| C18 | 444–468 | JWT verification | Wrong segment count or unequal MAC returns `unknown`; after valid MAC catch/clear failed body decode; refuse decoder failure |
| C19 | 469–478 | Expiration | A present numeric exp before current epoch returns `unknown`; otherwise return decoded record |

## External calls & errors
Encoders/decoders, digests, HMAC, `random_bytes`, byte operations, JSON preflight/encoding, numeric conversion, reflection, time and AES are core functions. The decoder traps on the malformed cookie/JWT Base64url layer and AES operations are frame-local continuation handlers that clear the error before restoring stop mode. Randomness, type errors or other calls outside those traps propagate; JWT encoder runs JSON preflight before encoding.

## Source-derived test seeds
Use unchanged `examples/crypto_compose_test.out` where applicable; no standalone golden for this library.

| Vector | Rules | Input | Oracle |
|---|---|---|---|
| C-V01 | C01 | hello world, 8 random bytes | Digests agree with foundation golden; hex length 16, URL token length 11 |
| C-V02 | C02–C05 | Cookie 'user=42' with same/wrong secret; invalid shape; CSRF same/wrong session | source fixture cookie and token; user=42, unknown, unknown; true/false |
| C-V03 | C06–C07 | Valid key and binary value; short blob, wrong key, invalid key length | Original bytes, unknown, unknown, unknown; empty plaintext allowed |
| C-V04 | C08–C16 | Whitespace, empty and valid mixed flat object; missing quote, key, colon, value or brace; invalid number or keyword | Ordered empty/mixed records; unknown on refused cases; compare `examples/crypto_json_hostile_test.out` |
| C-V05 | C17–C19 | Flat signed body, nonrecord/nested body, wrong secret, malformed token, future and past numeric expiration | Valid body returned, refused shapes/token, future accepted and past refused |

## Open questions, dead code & risks
Lines 141–156 document the removed historical encoder, not executable code. Read the parser rules as implemented: it returns on the first accepted closing brace, and its string escapes are not a general JSON string decoder. The JWT contract here is the source library, not a complete application-level identity/claims policy; no random bytes are a reproducible oracle.
