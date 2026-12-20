# password_hash_test — wave 0

## Identity & role
`examples/password_hash_test.bas` checks creation and verification of salted password hashes. Target: `examples.PasswordHashTest`.

## Entry contract
Top-level statements, no parameters, input or global session keys. No explicit status; errors stop execution.

## Files, keys & layouts
No files. The two hashes are modular crypt text kept in memory and not printed.

## Precision, date & quirks
No arithmetic. The hashes differ because each call generates a fresh salt. Output is deterministic in intent despite the random salt.

## Business rules & branches
Ranges below refer to `examples/password_hash_test.bas`.

| Rule | Lines | Trigger | Calculation | Observable |
|---|---|---|---|---|
| PH01 | 1–3 | Always | Hash `correct horse battery staple` twice with fresh salts | Two in-memory hashes |
| PH02 | 5 | First hash | Check for a leading dollar sign | `true` |
| PH03 | 6–7 | Correct then wrong password | Verify with same first hash | `true`, then `false` |
| PH04 | 8 | Compare hashes | String inequality | `true` |

## External calls & errors
`password_hash` and `password_verify` are core builtins backed by libxcrypt or the vendored implementation; the default password format is yescrypt. Invalid types, a NUL-containing password, unsupported verifier format on the vendored backend, and hashing failures are not caught here (see `src/eval.c:42007–42136`). A normal nonmatch is `false`.

## Source-derived test seeds
| Vector | Rules | Input | Oracle |
|---|---|---|---|
| PH-V01 | PH01–PH04 | Run fixture unchanged | `examples/password_hash_test.out`: true, true, false, true |
| PH-V02 | PH02–PH04 | Same password twice, known-good source-produced hash and wrong password | Modular format, distinct salts, accepts matching credentials only |

## Open questions, dead code & risks
Java 17 does not supply a compatible yescrypt/modular-crypt provider. Approval is needed for a backend that interoperates with existing hashes. An unrelated KDF could print the same four booleans but would not preserve the password format.
