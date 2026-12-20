# crypto_compose_test

## 1. Identity & Role

`examples/crypto_compose_test.bas` · Wave 1 · CLI interoperability driver using `stdlib/crypto.bas` (6).

## 2. Entry Contract

`program` receives the CLI argument array. The source does not read the arguments. There is no PRO/5 ENTER, STBL or channel state. On normal completion stdout ends with LF and exit is 0.

## 3. Files, Keys & Record Layouts

No files, permissions, live accounts or external services; the source's inputs are public fixture literals.

## 4. Precision, Date & Quirk Notes

UTF-8 byte strings; expiry uses current epoch seconds. Random encryption bytes do not appear on stdout; only envelope size and recovered plaintext.

## 5. Exhaustive Business Rules & Branches

| Rule | Source | Trigger | Calculation / mutation | Observable |
|---|---|---|---|---|
| R01 | `examples/crypto_compose_test.bas:7–9` | Always | Compute SHA-256 hex of hello world. | sha256_hex line. |
| R02 | `examples/crypto_compose_test.bas:12–17` | Valid cookie, then wrong key, changed cookie and missing separator | Sign user=42 with fixture secret; call verify for each. | cookie and user=42; three unknowns. |
| R03 | `examples/crypto_compose_test.bas:20–23` | Matching then different session | Issue/check token under the same fixture secret with sess-abc and sess-xyz. | csrf token, true, false. |
| R04 | `examples/crypto_compose_test.bas:31–39` | Valid ordered JSON, malformed object, dialect nothing, non-finite token | Encode ordered sub/name/admin/age fields using builtin; read strict flat object and print fields; print three refusal results. | Compact ordered JSON, field text, then unknown for all invalid cases. |
| R05 | `examples/crypto_compose_test.bas:42–57` | Valid flat claims, wrong key, incomplete token, nested claim, unrepresentable claim | JWT encode/verify the ordered sub/name/admin claims; invoke the listed refusal cases. | Token, three recovered claim fields; four unknowns. |
| R06 | `examples/crypto_compose_test.bas:61–64` | Live at 4000000000, expired at 1000000000 | Sign both sub=u1 records and verify at current time. | u1 and unknown on today's clock. |
| R07 | `examples/crypto_compose_test.bas:67–75` | Valid envelope, different key, too-short input | Decode each fixture key, encrypt the literal plaintext, count bytes, decrypt all three cases. | 51 bytes, original text, unknown, unknown. |

## 6. External Calls & Error Propagation

Reuse the upstream Crypto API for cryptographic operations and strict composition decoding; missing results render unknown. Builtin json_encode comes from GbCodec. No handler for an unexpected failure.

## 7. Test-Vector Seed Table

| Vector | Rules | Inputs & seeded state | Expected |
|---|---|---|---|
| V01 | R01 | Always; literals in rule | sha256_hex line. |
| V02 | R02 | Valid cookie, then wrong key, changed cookie and missing separator; literals in rule | cookie and user=42; three unknowns. |
| V03 | R03 | Matching then different session; literals in rule | csrf token, true, false. |
| V04 | R04 | Valid ordered JSON, malformed object, dialect nothing, non-finite token; literals in rule | Compact ordered JSON, field text, then unknown for all invalid cases. |
| V05 | R05 | Valid flat claims, wrong key, incomplete token, nested claim, unrepresentable claim; literals in rule | Token, three recovered claim fields; four unknowns. |
| V06 | R06 | Live at 4000000000, expired at 1000000000; literals in rule | u1 and unknown on today's clock. |
| V07 | R07 | Valid envelope, different key, too-short input; literals in rule | 51 bytes, original text, unknown, unknown. |

## 8. Open Questions, Dead Code & Risks

The live expiry becomes invalid in 2096; tests must pin a historical clock independently. Exact printed values are in `examples/crypto_compose_test.out`.
