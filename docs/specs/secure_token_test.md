# secure_token_test — wave 0

## Identity & role
`examples/secure_token_test.bas` exercises random URL-safe tokens. Target: `examples.SecureTokenTest`.

## Entry contract
Top-level statements; no parameters, stdin, globals or explicit exit status. Prints length and alphabet observations only.

## Files, keys & layouts
No files. Each token is ASCII from the 64-character alphabet `ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_`.

## Precision, date & quirks
`mid` indexes are zero-based; `find` returns `nothing` rather than -1. Token lengths are character counts and equal byte counts.

## Business rules & branches
Ranges refer to `examples/secure_token_test.bas`.

| Rule | Lines | Trigger | Calculation | Observable |
|---|---|---|---|---|
| ST01 | 1–4 | Always | Generate 32 chars; initialize flag by length equality, index zero | Flag initialized before loop |
| ST02 | 5–10 | Each character | Set flag false if outside alphabet, leave flag unchanged otherwise; always advance | Final flag is true for correct length and entirely allowed characters |
| ST03 | 12–14 | After loop | Print flag, then independently generate and print lengths for 1 and 64 | `true`, `1`, `64` |

## External calls & errors
`secure_token` accepts whole lengths 1–4096, draws one secure random byte per character and maps its low six bits (`src/eval.c:42389–42440`). Invalid input or entropy failure raises; this fixture does not trap.

## Source-derived test seeds
| Vector | Rules | Input | Oracle |
|---|---|---|---|
| ST-V01 | ST01–ST03 | Run unchanged fixture | Exact `examples/secure_token_test.out` |
| ST-V02 | ST01–ST02 | 32 allowed chars; 32 with one `+`; 31 allowed chars | true; false; false |
| ST-V03 | ST03 | Lengths 1, 64, 4096; 0, 4097, and 1.5 | Exact allowed lengths; the invalid inputs raise |

## Open questions, dead code & risks
The rejection branch is reachable with an invalid token supplied to the check, but not with a functioning builtin. Test its predicate separately; do not replace nondeterministic generation with fixed tokens.
