# method_test — record methods and field policies

## Identity & role
Wave 0; [examples/method_test.bas](../../examples/method_test.bas) is a standalone example of record method dispatch, receiver binding, and prototype field policies.

## Entry contract
The CLI runs the top-level body; no declared parameters or external globals. Functions are stored as values in records. Each call receives its record as `this`; `deposit(amount)`, `outer(other)`, `setbox(v)`, and `setname(v)` read their argument. The setters write a receiver field, not their argument, and their fall-through result is unused. Expected exit is 0.

## Files, keys & record layouts
No files or channels. Records: account has string `name`, numeric `balance`, and functions `deposit` and `describe`; `a` and `b` have string `text` and function `say`; `x` and `y` have string `tag` and function `inner`, and only `x` has `outer`. Prototype `shared` has a linked string `box` and function `setbox`; `proto` has a copied string `name` and function `setname`.

## Precision, dates & quirks
The balance uses exact integer addition in the fixture; `string` displays the updated value as decimal digits. No rounding, dates, or substring operations. Linking shares a writable slot; copying starts each instance with the prototype value in a private slot.

## Rules & branches
All line ranges are in `examples/method_test.bas`.

| Rule | Lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| MT-R01 | 6–9, 15–17 | Call the account's deposit field with 100, then 50 | Start at 0; add amount to the live receiver balance and return the updated value | `100`, then `150` |
| MT-R02 | 11–13, 18–20 | Call describe, then read the account field | Concatenate receiver name, colon-space, and string form of balance | `checking: 150`, then `150` |
| MT-R03 | 23–25, 29, 31 | Call `a.say()` | The field holds `loud`; uppercase receiver text | `HELLO` |
| MT-R04 | 26–28, 30, 32 | Call `b.say()` | The same field name holds `soft`; lowercase receiver text | `hello` |
| MT-R05 | 35–43 | Call `x.outer(y)` | Concatenate X, slash, and `y.inner()`, whose receiver is Y | `X/Y` |
| MT-R06 | 47–55 | Create two instances of the link prototype and write through the first | `this.box = "new"` changes the linked slot | Both reads print `new` |
| MT-R07 | 57–65 | Create two instances of the copy prototype and write through the first | `this.name = "changed"` changes only the first private slot | `changed`, then `orig` |

## Calls & error propagation
Calls are the same-file functions above and the builtins `string` (line 12), `upper` (24), `lower` (27), and print. No external libraries or traps; no failures are expected for the fixed inputs.

## Test vectors
| Vector | Rules | Inputs | Expected |
| --- | --- | --- | --- |
| MT-V01 | MT-R01–R07 | CLI with no arguments, fresh state | Exact eleven lines in `examples/method_test.out` |
| MT-V02 | MT-R01–R02 | Checking account, deposits 100 and 50 | Returns 100 then 150; balance 150; describes as `checking: 150` |
| MT-V03 | MT-R03–R04 | Both record texts `Hello`, different `say` field values | `HELLO` versus `hello` |
| MT-V04 | MT-R05 | Outer receiver X; argument receiver Y | `X/Y` |
| MT-V05 | MT-R06–R07 | Linked `old` to `new`; copied `orig` to `changed` via method assignment | Sibling values `new` and `orig` respectively |

## Open questions, dead code & risks
None for this fixture. Lines 1–4, 19, 22, 34, and 45–46 are comments. This example does not exercise other prototype policies or bare calls to detached methods.
