# crypto_test — wave 0

## Identity & role
`examples/crypto_test.bas` is the primitive encoding, hashing, HMAC, equality and random length fixture. Target: `examples.CryptoTest`.

## Entry contract
`program demo(args)` takes unused, read-only CLI arguments (6); no stdin or globals. It prints LF-delimited output; normally ends without an explicit status.

## Files, keys & layouts
No files; raw inputs, digests and MACs are byte strings. Hex and Base64 are ASCII renderings.

## Precision, date & quirks
Byte counts are exact; random content is deliberately not printed. Text inputs here are ASCII.

## Business rules & branches
Ranges below refer to `examples/crypto_test.bas`.

| Rule | Lines | Trigger | Calculation | Observable |
|---|---|---|---|---|
| CF01 | 7–13 | `hello world` | Base64/hex encode then decode | `b64`, `b64rt`, `hex`, `hexrt` lines |
| CF02 | 16–20 | bytes ff fe fd 00 10 | Unpadded Base64url and round-trip through each decoder | `__79ABA`, `fffefd0010`, `fffefd0010` |
| CF03 | 23–24 | Empty byte string | Encode using Base64 and hex | `b64_empty []`, `hex_empty []` |
| CF04 | 27–31 | Message and empty input | Hex SHA256, SHA512, SHA1, MD5, and SHA256(empty) | Five exact digests in tracked fixture |
| CF05 | 34–35 | Key `key`, same message | Hex HMAC-SHA256 and HMAC-SHA512 | Two exact MACs in tracked fixture |
| CF06 | 38–41 | Same bytes, same-length mismatch, length mismatch, digest equality | Constant-time byte equality | true, false, false, true |
| CF07 | 44–45 | Draw 16 and 1 bytes | Report lengths only | `rb16 16`, `rb1 1` |
| CF08 | 56–66 | `@@@@` Base64, `abc` or `zz` hex | For each invalid decode, resume, print and clear error; then restore stop | `base64_decode: not valid base64`; `hex_decode: not valid hexadecimal` twice |
| CF09 | 70–71 | `hi` | Successful decoding controls after error tests | `good_b64 hi`, `good_hex hi` |

## External calls & errors
All calls are builtins. Only CF08 uses `on error goto next`; malformed encoding raises rather than returning a sentinel. All other failures stop.

## Source-derived test seeds
| Vector | Rules | Input | Oracle |
|---|---|---|---|
| CF-V01 | CF01–CF09 | Run fixture unchanged | Tracked `examples/crypto_test.out` byte for byte |
| CF-V02 | CF02–CF03, CF08–CF09 | Binary url alphabet, empty and bad encodings, valid hello control | Bytes and diagnostics above, no exceptions for valid/empty input |
| CF-V03 | CF06–CF07 | Same/different bytes and normal/random bounds | Exact booleans, 1/16 bytes, invalid lengths refused by builtin |

## Open questions, dead code & risks
No dead executable code. SHA1 and MD5 checks are compatibility vectors, not new credential protections.
