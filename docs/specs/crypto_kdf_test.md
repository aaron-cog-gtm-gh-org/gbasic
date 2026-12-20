# crypto_kdf_test — wave 0

## Identity & role
`examples/crypto_kdf_test.bas` demonstrates key derivation and derives AES keys from passwords. Target: `examples.CryptoKdfTest`.

## Entry contract
`program main(args)` ignores read-only CLI arguments (14). Output is deterministic; no stdin or globals. Uncaught errors stop execution.

## Files, keys & layouts
None. All inputs are fixture literals, salts and derived keys stay in memory. AES output has a trailing 16-byte tag.

## Precision, date & quirks
Iteration counts, scrypt parameters and output sizes are whole numbers. All printed key material is hex for public known-answer fixtures, not production logging. The two wrong-key operations are separate continuation traps.

## Business rules & branches
Ranges refer to `examples/crypto_kdf_test.bas`.

| Rule | Lines | Trigger | Calculation | Observable |
|---|---|---|---|---|
| KD01 | 16–18 | Fixed password/salt | PBKDF2-HMAC-SHA256 at (1,32) and (4096,32), SHA512 at (4096,64), as (iterations, bytes) | Three exact hexadecimal values in tracked golden |
| KD02 | 23–27 | Length checks | Compare 16-byte derivation to first 32 hex characters of 32-byte derivation; derive 1 and 64 bytes at two iterations | `true`, `1`, `64` |
| KD03 | 34–35 | RFC 7914 vectors 2 and 3 | scrypt password/NaCl (1024,8,16,64); pleaseletmein/SodiumChloride (16384,8,1,64) as (N,r,p,length) | Exact vector hex |
| KD04 | 40 | 64 MiB cost example | scrypt pw/saltsalt (65536,8,1,32) | Exact 32-byte vector hex |
| KD05 | 43–49 | Correct password/salt | SHA256 PBKDF2 at 100000 iterations for a 32-byte key; encrypt then independently rederive and decrypt with 12-byte nonce 10–1b and empty AAD | `32` and `the launch code is 0000` |
| KD06 | 55–59 | Password changes to `correct horse battery stapler` | Same derivation and attempted decrypt; print and clear captured error | `wrong passphrase` plus authentication diagnostic |
| KD07 | 62–66 | Salt changes to `another-salt` | Same original password, new salt, attempted decrypt; print and clear captured error, restore stop | `same pass, new salt` plus authentication diagnostic |

## External calls & errors
PBKDF2 and scrypt are core OpenSSL-backed builtins, not loads. Unexpected derivation failures propagate outside the demonstration traps. The two expected AES tag failures resume at the following print.

## Source-derived test seeds
| Vector | Rules | Input | Oracle |
|---|---|---|---|
| KD-V01 | KD01–KD07 | Run unchanged fixture | Tracked `examples/crypto_kdf_test.out` byte for byte |
| KD-V02 | KD02 | 16/32 bytes; 1/64 bytes | Prefix equality; exact requested lengths |
| KD-V03 | KD05–KD07 | Original, changed password, changed salt | Correct plaintext only for matching derivation; diagnostic exactly as golden otherwise |

## Open questions, dead code & risks
RFC vector 1 (empty salt refused by the source API) and vector 4 (1 GiB) are described but not executed (29–39). Java 17 JCA supplies PBKDF2 but no scrypt; an established, approved scrypt provider is required to run the full golden. PBKDF2 is not a substitute for the scrypt vectors.
