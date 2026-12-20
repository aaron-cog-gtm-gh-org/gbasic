# otp — wave 0

## Identity & role
`stdlib/otp.bas`, library declared at line 21. Target: `stdlib.Otp`. Called by `tests/otp_test.bas` and `tests/otp_refusals_test.bas`. Implements HOTP/TOTP enrollment and checking; no BASIC dependencies.

## Entry contract
Read-only arguments. `defaults()` returns a fresh ordered record; `hotp(base32Secret,counter[,options])` and `totp(base32Secret,epochSeconds[,options])` return digit strings; `counter_at(epochSeconds[,options])` returns step number; `check(base32Secret,typed,lastCounter,epochSeconds[,options])` returns ordered fields `ok` (boolean), `counter` (number), `code` (text). `secret([count=20])`, `uri(spec)`, and `recovery_codes([count=10])` produce enrollment text, URI, and fresh codes respectively. No stdout, session globals or implicit time. Caller must persist the returned counter on success.

## Files, keys & layouts
No file channels. Options are `digits,period,algorithm,skew,t0`; URI input adds required `issuer,account,secret`. HOTP counter is eight bytes big-endian. Recovery codes are ten lowercase hex characters apiece.

## Precision, date & quirks
Code text preserves leading zeroes. Time supplied as epoch seconds may be fractional; floor is applied after subtracting t0 and dividing by period. Counter reduction uses floor after division in source, not a decimal computation. Input display normalization strips ASCII space and hyphen only.

## Business rules & branches
Ranges refer to `stdlib/otp.bas`.

| Rule | Lines | Trigger | Calculation and observable result |
|---|---|---|---|
| O01 | 24–44 | Options | Defaults (6,30,sha1,1,0); nonrecord keeps defaults; record overlays keys; unknown key raises with accepted names |
| O02 | 46–63 | Validate options | algorithm must be sha1/sha256/sha512; digits integer 6–8; period positive integer; skew integer 0–10; first failure raises in that order; t0 not validated here |
| O03 | 65–93 | Compute MAC inputs | Select HMAC by algorithm; accumulate eight low-order bytes by mod-256 then divide and floor; reverse |
| O04 | 95–116 | Truncate | Offset = final MAC byte low four bits; read four bytes with high bit masked, reduce modulo 10^digits, pad with initial zeroes |
| O05 | 121–133 | HOTP | Validate options, require nonnegative integral counter, decode Base32 (unknown raises custom error), return truncation |
| O06 | 138–154 | Time to step | TOTP validates and invokes HOTP on counter_at; counter_at validates options and rejects nonnumeric at, else floor((at-t0)/period) |
| O07 | 168–177,207–212 | Check preflight | Validate options then require nonnegative integral last counter; nonstring normalizes to empty, otherwise strip spaces/hyphens; wrong length yields (false,last,`malformed`) before checking timestamp or secret |
| O08 | 178–195 | Match window | Scan max(0,here-skew) through here+skew inclusive; compare every code, retaining highest match; no match yields (false,last,`no_match`) |
| O09 | 196–203 | Match disposition | Match at or below last yields (false,last,`replayed`); otherwise (true,matched,`ok`) |
| O10 | 218–223 | Enrollment secret | Numeric 16–64 required; delegate integer check and randomness to random_bytes; return Base32 with RFC 4648 padding when needed (`src/eval.c:35263–35290`) |
| O11 | 227–245 | Enrollment URI validation | Require record and nonempty strings issuer, account, secret in order; merge only recognized option keys and validate |
| O12 | 246–275 | URI construction | Percent-encode UTF-8 bytes of issuer/account except unreserved ASCII; uppercase hex and algorithm; leave secret as supplied; emit parameters secret, issuer, algorithm, digits, period in order |
| O13 | 281–290 | Recovery codes | Require number 1–50 (does not separately test integrality); for i=1 through bound, draw five bytes and lower-case hex |

## External calls & errors
Core HMAC, Base32, byte operations and random generation; no handlers. Invalid options/inputs raise except the expressly returned check refusals; invalid Base32 yields a specific HOTP error after the core decoder returns unknown. URI does not output or store secrets anywhere except its return value. Recovery codes are intended to be displayed once and stored only as password hashes by the caller.

## Source-derived test seeds
There is no golden for the library as a standalone executable; use the RFC and refusal assertions already exercised by `tests/run_otp.sh`.

| Vector | Rules | Input | Oracle |
|---|---|---|---|
| O-V01 | O01–O05 | RFC 4226 key and counters 0–9; invalid key/counter; alternative digit/algorithm settings | Published codes including 755224 for 0; refusal diagnostics |
| O-V02 | O02,O06 | RFC 6238 times/algorithms; invalid options and nonnumeric timestamp | Published SHA1/256/512 values; option error before timestamp error |
| O-V03 | O07–O09 | Malformed text, unmatched exact-width text, formatted valid code and repeat with returned counter | malformed, no_match, ok with step number, replayed |
| O-V04 | O10,O13 | Defaults and bounds | 32 Base32 chars for default secret, ten ten-character hex recovery codes; out-of-range refusals |
| O-V05 | O11–O12 | Issuer 'Example Inc', account 'a+b', secret 'ABC', defaults; missing or empty fields | `otpauth://totp/Example%20Inc:a%2Bb?secret=ABC&issuer=Example%20Inc&algorithm=SHA1&digits=6&period=30`; exact field diagnostics |

## Open questions, dead code & risks
No dead executable code. Counter sizing and format are intentional; do not infer authentication success from matching code alone, because the saved counter must also allow it. Random enrollment material has format/count assertions, not fixed contents.
