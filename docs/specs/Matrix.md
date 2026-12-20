# Matrix — Wave 0, stdlib/matrix.bas

## Entry and representation

Pure library `matrix` (11–232). All eight exported functions take read-only
values by position and return values; inverse works on an augmented copy.
No files, globals, imports, clocks or output. A matrix is an array of
zero-based row arrays and a vector an array of numbers. Column count
is defined by the first row, not a rectangularity pre-check. References
below are line numbers in `stdlib/matrix.bas`.

## Calculations and branches

| Rule | Lines | Trigger and result |
|---|---|---|
| MX1 | 12–21 | `mat_rows(a)` returns count. `mat_cols(a)` returns zero on empty outer array, else row zero's length. |
| MX2 | 24–43 | `mat_transpose(a)` returns empty when no rows. Iterate first-row columns then rows, yielding `result[j][i] = a[i][j]`. Zero first-row columns also yield empty. |
| MX3 | 46–75 | `mat_mul(a,b)` returns empty for no left rows. Return unknown if right row count is not left row-zero length. Otherwise read right row zero to obtain output width; for each left row and right column, add products in ascending inner-index order from exact zero. No special-case right row-zero lookup when inner size is zero. |
| MX4 | 78–100 | `mat_vec(a,v)` returns empty for no rows, unknown if vector length differs from left row-zero width. Otherwise sum products in ascending index order from exact zero for each row; zero-width rows yield zero. |
| MX5 | 103–121 | `mat_identity(n)` walks integer counters 0 while less than n, returning integer one on diagonal and integer zero elsewhere. Nonpositive n yields empty; positive fractional n stops after ceil(n) iterations. |
| MX6 | 126–155 | `mat_inverse(a)` returns unknown if empty or first row width differs from row count. Copy left n by n into augmented rows and then append identity cells. |
| MX7 | 157–199 | For each column from zero choose largest absolute entry in remaining rows, with strict greater-than preserving earliest tie. Return unknown only when the selected magnitude equals zero (no epsilon). Swap if needed. Divide all 2n pivot-row cells by pivot as binary doubles; for each other row subtract its original column factor times each scaled row cell, left to right. |
| MX8 | 202–216 | Return new rows containing the right half of the augmentation. |
| MX9 | 219–231 | `vec_dot(u,v)` returns unknown for unequal lengths; otherwise accumulate products in order from exact zero, including zero for two empty vectors. |

## Numeric behavior, builtins and errors

Multiplication and addition use gBASIC exact arithmetic when possible;
the shared checked number runtime handles degraded arithmetic and warning
2112. Division is inexact. Unknown shape/singularity is a returned value,
not an exception. Ragged inputs are not validated; execution can reach
an unusable index. No error handlers or dead branches.

## Test seeds

| Rules | Inputs | Expected |
|---|---|---|
| MX1–MX2 | [] and [[1,2],[3,4]] | 0 × 0 and 2 × 2; transpose [] and [[1,3],[2,4]]. |
| MX3–MX4 | [[1,2],[3,4]], [[5],[6]], [5,6]; try a one-element vector or one-row right matrix | [[17],[39]], [17,39]; wrong inner sizes return unknown. |
| MX4–MX5 | [[],[]] and []; identity -1 and 1.1 | [0,0]; [] and 2 × 2 identity. |
| MX6–MX8 | [[0,2],[1,0]], [[1,2],[2,4]], [], [[1,2]] | [[0,1],[0.5,0]], unknown, unknown, unknown. |
| MX9 | [], []; [0.1,9007199254740993] dotted with [10,1]; unequal lengths | 0; exact 9007199254740994; unknown. |

Existing source witness: `examples/matrix_test.bas` and its tracked
stdout assert the ordinary product and inverse paths via `run_examples.sh`.
