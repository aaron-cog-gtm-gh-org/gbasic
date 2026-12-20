# constructor_test

## Identity & role
Wave 0 standalone example, [source](../../examples/constructor_test.bas), [stdout oracle](../../examples/constructor_test.out).
No gBASIC callers or loaded modules in this program. Prototype derivation and constructor dispatch. The callbacks receive mutable implicit `this` and return no usable value. `deposit(amount)` reads numeric amount and mutates the instance.

## Entry contract
No arguments, stdin, `ENTER`, or `STBL` state. Output is one LF-terminated line per `print`; normal completion has status 0 and no stderr. No state survives invocation.

## Files, keys & record layouts
No file channels, keyed files or `IOLIST` templates. Any in-memory field names and types are shown in the rules below.

## Precision, date & quirk notes
Zero-based indices; arrays and records are value types. No external inputs, rounding directive, or locale-sensitive output.

## Exhaustive business rules & branches
Rule IDs are local to this program. Line ranges link to the original source.

| Rule | Lines | Trigger | Mutation and observable result |
| --- | --- | --- | --- |
| R01 | [5–14](../../examples/constructor_test.bas#L5) | Construct Account with overrides | Install alice/100 before invoking `constructor`; copy `opening` into `balance`, build `label = "acct:" + name`; print `100`, `acct:alice`. |
| R02 | [16–18](../../examples/constructor_test.bas#L16) | Independent instance | Install bob/50 on new Account, run same constructor; print `50`, `acct:bob`. |
| R03 | [21–27](../../examples/constructor_test.bas#L21) | Deposit on initialized instance | Construct carol with opening=10; deposit 5 adds exact values, writes balance, returns and prints `15`. |
| R04 | [30–37](../../examples/constructor_test.bas#L30) | Inherited default constructor | Derive Base; run base hook setting `kind=base`; print `base`. |
| R05 | [38–39](../../examples/constructor_test.bas#L38) | Override before constructor dispatch | Derive Derived with replacement hook setting `kind=derived`; next derivation inherits that hook, runs it again, prints `derived`. |
| R06 | [42–43](../../examples/constructor_test.bas#L42) | No hook | Plain derivation retains copied `x=1`; print `1`. |

## External calls & error propagation
Only gBASIC builtins and the local functions listed above, if any. No external calls, `ERR=`, `DOM=`, `END=`, or source-level error handlers. Refusals from a builtin would propagate; the fixed entry point supplies valid inputs.

## Test-vector seed table
Each rule row also defines a seed: use the stated literal/state in the linked lines and expect the mutation/output in that row.

| Vector | Rules | Seed | Expected |
| --- | --- | --- | --- |
| V01 | All | Run source without arguments or seeded files | Byte-exact same-stem `.out` |
| V02 | R01–R06 | Exercise the operations with the stated values separately from stdout | Check return values, mutation and independence directly where applicable |

## Open questions, dead code & risks
No dynamic external callees or unreachable statements. Comments and separators have no runtime behavior; unselected print guards are covered above where present.
