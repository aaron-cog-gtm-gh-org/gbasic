# MatrixTest

## Identity & role
Wave 1, `examples/matrix_test.bas`; a standalone demonstration of Matrix, imported explicitly at line 4. No program callers.

## Entry contract
`demo(args)` ignores the read-only command-line array. Prints labeled lines and ends normally; no globals or returned data.

## Files, keys & record layouts
No files opened; input matrices are arrays of row arrays and vectors are zero-based arrays.

## Precision, date & quirk notes
Integer fixtures use exact integers; inversion and multiplication by the inverse use inexact arithmetic. Only printed inverse and inverse check cells are rounded to six places. Unknown prints as `unknown`.

## Business rules & branches

| ID | Source lines | Trigger and result |
|---|---|---|
| MXT-R01 | examples/matrix_test.bas:3–14 | With A=[[4,7],[2,6]], print rows 2 and cols 2; transpose [[1,2,3],[4,5,6]], print cells [0][0]=1 and [2][1]=6. |
| MXT-R02 | examples/matrix_test.bas:16–31 | Multiply [[1,2],[3,4]] by [[5,6],[7,8]]; print 19,22,43,50 in row order. Multiply the left matrix by [5,6]; print 17,39. Build identity of order 3; print 1 at [1][1] and 0 at [1][2]. |
| MXT-R03 | examples/matrix_test.bas:33–42 | Invert A, round and print the four cells in row order (0.6,-0.7,-0.2,0.4). Multiply A by the original inverse and round cells [0][0], [0][1], [1][1] for display: 1,0,1. |
| MXT-R04 | examples/matrix_test.bas:44–49 | Dot [1,2,3] and [4,5,6] to print 32; invert singular [[1,2],[2,4]] to print unknown; end. |

## External calls & error propagation
All matrix calls use the imported library. No handler or explicit error exit; singularity returns a value (R04).

## Test vectors

| Vector | Rules | Input and observable output |
|---|---|---|
| MXT-V01 | R01–R04 | No arguments; compare all lines to matrix_test.out, stderr empty and status 0. The last line covers singularity independently of ordinary inversion. |

## Open questions, dead code & risks
None in this fixed input program.
