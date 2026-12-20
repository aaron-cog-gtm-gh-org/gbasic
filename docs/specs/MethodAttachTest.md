# MethodAttachTest

## 1. Identity & Role

Wave `wave-0-14-scope-functions` (wave 0); implicit top-level program in `examples/method_attach_test.bas:6-40`; Java target `org.gbasic.migration.examples.MethodAttachTest`. Entered by running the file directly. There are no library imports or source-level callers. Callees are local `pct`, attached `deposit`, `tip`, `who`, and builtin `type`; `new` and `print` are language constructs.

## 2. Entry Contract

- No `program` block, so there is no gBASIC CLI argument binding (`docs/reference.md:950-952`); Java's `main(String[] args)` ignores its arguments. No explicit exit or process return value.
- `pct(n,p)`: two required, read-only parameters, no receiver; computes `(n * p) / 100`, using numeric operands here and returning an inexact number (`examples/method_attach_test.bas:6-8,19`).
- `account.deposit(amount)`: required read-only amount, read-only binding `this` to the live call-site record; mutates its `balance` field and returns the updated number. The first definition adds `amount`, the replacement adds `amount * 2` (`examples/method_attach_test.bas:12-15,36-39`).
- `account.tip()`: no explicit parameters, reads `this.balance` and returns `pct(this.balance, 10)`; no receiver mutation (`examples/method_attach_test.bas:18-20`).
- `proto.who()`: no explicit parameters, returns `this.tag`; the source invokes the copied method on `inst` (`examples/method_attach_test.bas:29-33`).

## 3. Files, Keys & Record Layouts

No data files, storage keys, stdin, or filesystem side effects. Stdout is pinned by `examples/method_attach_test.out:1-5`.

| Record | Fields in creation/attachment order | Source |
|---|---|---|
| `account` | `name`: string `"checking"`; `balance`: exact integer, starts at `0`; `deposit`: function field assigned then replaced; `tip`: function field | `examples/method_attach_test.bas:10-20,36-39` |
| `proto` | `tag`: string `"P"`; `who`: function field | `examples/method_attach_test.bas:28-31` |
| `inst` | Derived copy with `tag` and `who`; no overrides or constructor | `examples/method_attach_test.bas:28-33` |

## 4. Precision, Date & Quirk Notes

Exact literals and checked `+` / `*` give balances `200` then `220`; `pct` multiplies exact inputs to `2000`, then division by `100` yields an inexact `20` displayed without `.0` (`examples/method_attach_test.bas:6-7,13,19,22-23,37,40`; `src/eval.c:49655-49749`). Use `GbNumber` for arithmetic and gBASIC display; no money, dates, or explicit rounding. Dotted definitions execute in order, writing a function value into a field; only bare `pct` is hoisted. Method bodies have no captured receiver: a field call binds `this` to its current record, and the binding is read-only even though its fields can change (`docs/first_class_functions_design.md:75-91,128-145`). `new proto` copies the ordinary fields, including the function value, instead of permanently binding that value to `proto`.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| MA-R01 | `examples/method_attach_test.bas:6-8` | Before top-level execution / whenever `pct` is called | Register bare function; on call multiply `n * p`, then divide by 100 | At line 19 returns inexact `20` |
| MA-R02 | `examples/method_attach_test.bas:10` | First executable assignment | Create account with `"checking"` and exact zero balance | Account exists; no stdout |
| MA-R03 | `examples/method_attach_test.bas:12-15,22` | Reach first attach, then call `account.deposit(200)` | Store function in `deposit`; bind `this = account`; write `0 + 200`; return new balance | Balance exact `200`; first stdout line `200\n` |
| MA-R04 | `examples/method_attach_test.bas:18-20,23` | Reach tip attach, then call `account.tip()` | Store `tip`; read live balance; invoke `pct(200,10)`; do not change balance | Second line `20\n` |
| MA-R05 | `examples/method_attach_test.bas:24` | Evaluate field access inside `type` | Inspect stored function value without calling it | Third line `function\n` |
| MA-R06 | `examples/method_attach_test.bas:28-31` | Reach prototype assignment and attach | Create `proto` with tag `"P"`, then install `who`; its body returns current receiver's tag when called | No stdout at declaration/attach time |
| MA-R07 | `examples/method_attach_test.bas:32-33` | Prototype and method are ready | Derive a distinct record with copied fields; call copied `who` with `this = inst` | Fourth line `P\n` |
| MA-R08 | `examples/method_attach_test.bas:36-40` | Reach second attach, then call `account.deposit(10)` | Replace existing `deposit` function; retain balance `200`; add `10 * 2`; return new balance | Balance exact `220`; fifth line `220\n` |
| MA-R09 | `examples/method_attach_test.bas:12,18,29,36` | Counterfactual attach target is not a record | Ordinary field assignment refuses the target | Located runtime error 1003; no successful attachment |
| MA-R10 | `examples/method_attach_test.bas:13,19,30,37` | Counterfactual detached invocation reaches a read of `this` | No receiver is bound | Runtime error 1003, `this is only bound inside a method call` |

## 6. External Calls & Error Propagation

No external calls, imports, or error traps. `type` reports the function kind (`src/eval.c:19524-19539`). Dotted attach uses ordinary field assignment (`src/eval.c:55303-55327,54265-54282`); an undefined target raises 1001 before the record check (`src/eval.c:54133-54140`). The missing-receiver check is `src/eval.c:8215-8225`. The written fixture initializes all targets and calls methods through valid record fields; MA-R09 and MA-R10 characterize the underlying semantics, not alternative CLI paths. Arithmetic overflow follows normal exactness warning rules, but none of these fixed operands overflow and the `pct` divisor is always `100`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs | Expected Outputs |
|---|---|---|---|
| MA-V01 | MA-R01–MA-R08 | Run complete program with no args | Exactly `200\n20\nfunction\nP\n220\n` from `examples/method_attach_test.out` |
| MA-V02 | MA-R03, MA-R04, MA-R08 | Isolate deposit, tip and replacement steps on the same initially zero-balance record | Deposit returns and stores `200`; tip yields inexact `20` without changing balance; replacement does not reset balance; next deposit returns and stores `220` |
| MA-V03 | MA-R06, MA-R07 | Derive instance and change its tag to `"I"` after the copy, in an isolated probe | Instance `who()` returns `"I"`; prototype `who()` returns `"P"`; proves the call site binds the receiver |
| MA-V04 | MA-R09 | Isolated attach probe uses exact integer `0` as the target | Error 1003 `field assignment target expects a record`; no attached field |
| MA-V05 | MA-R10 | Read the function value from `proto.who`; call it without a field receiver in an isolated probe | Error 1003 `this is only bound inside a method call` |

## 8. Open Questions, Dead Code & Risks

`examples/method_attach_test.bas:1-4,17,26-27,35` are comments; lines 5, 9, 11, 16, 21, 25, and 34 are blank. No dead executable code. Do not preattach the replacement, reuse the prototype as the instance, bind the method to its definition record, or print a Java callable's identity. The unchanged `"P"` in the golden alone cannot distinguish correct receiver binding from a captured prototype; MA-V03 supplies that distinction.
