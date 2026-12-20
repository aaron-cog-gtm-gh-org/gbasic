# mod_concat_merge_test

## 1. Identity & role

`examples/mod_concat_merge_test.bas` → `org.gbasic.migration.examples.ModConcatMergeTest`, Wave 0, batch `wave-0-06-core-builtins`. Demonstrates floored remainder, fresh array concatenation and shallow record merge. Invoked by the CLI/example harness; no user-program callees.

## 2. Entry contract

`main(args)` ignores CLI arguments (line 8). All arrays and records are created locally. Output is LF-terminated stdout; normal completion returns success.

## 3. Files, keys & record layouts

No files, channels, persistent keys or record templates.

## 4. Precision, date & quirk notes

Integer `mod` preserves the exact integer tag; the decimal example uses the binary `a−floor(a/b)×b` path (`src/eval.c:44959–45023`). `concat` and `merge` copy values; replacement is by entire field, not recursive; first insertion determines field order. No date arithmetic.

## 5. Rules & branches

| Rule | Source lines | Trigger | Calculation / mutation | Observable output |
| --- | --- | --- | --- | --- |
| R01 | `examples/mod_concat_merge_test.bas:8–13` | Always | Evaluate `mod` for all combinations of signs on 7 and 3, then `mod(-1,5)` and `mod(7.5,2)`. Compare `mod(-7,3)` to the explicit floor formula. | `1 2 -2 -1`, `4` after the cyclic-index prefix, `1.5` after `reals: `, and `true` after the idiom prefix. |
| R02 | `examples/mod_concat_merge_test.bas:15–23` | Always | Print a separator and header. Append `[1,2]`, `[3]`, `[4,5]` in order. Render the untouched inputs, concat empty pieces around `[1]`, and copy `[1,2]` with one argument. | Compact arrays, with no separator between the two input arrays. |
| R03 | `examples/mod_concat_merge_test.bas:25–32` | Always | Print separator and header. Merge `{a:1,b:2}` with `{b:20,c:3}`; merge three records with key `k` set to 1, 2, 3. | `a=1 b=20 c=3`; original `b=2`; `three-way: 3`. |
| R04 | `examples/mod_concat_merge_test.bas:34–39` | Always | Print separator and final header. Add `id:7` to `{status:200,body:"ok"}` without modifying it; finish. | `status=200 id=7`. |

## 6. External calls & error propagation

Core `mod`, `floor`, `string`, `concat`, `merge`, `print`. A zero divisor would raise 1002, and empty variadic calls would raise 1003, but the program never supplies either; no handlers.

## 7. Test-vector seeds

| Vector | Rules | Inputs (no file fixtures) | Expected outcome |
| --- | --- | --- | --- |
| V01 | 01–04 | No arguments | `examples/mod_concat_merge_test.out`. |
| V02 | 01 | Additional operand pair exact `9007199254740993`, `2` | Exact integer remainder `1`. |
| V03 | 02–04 | Additional helper vector: empty array copy, and merge `{a:{x:1},b:2}` with `{a:{y:3},c:4}` | Fresh empty list; keys `a,b,c`, `a` holds only `y:3`, first input unchanged. |

## 8. Open questions, dead code & risks

No dynamic calls or dead executable code. Non-executable comments and blank lines do not change output.
