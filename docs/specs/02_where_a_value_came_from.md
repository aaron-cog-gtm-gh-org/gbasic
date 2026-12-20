# 02_where_a_value_came_from — Wave 4 FINIO cookbook

## Identity and role

Standalone `program main()` in [examples/finio_cookbook/02_where_a_value_came_from.bas](../../examples/finio_cookbook/02_where_a_value_came_from.bas).
Reads a fixed-width ACH fixture and demonstrates retained byte provenance; loads finio, finio_all and finio_nacha (16–22).
Line references below are to this file unless stated otherwise.

## Entry contract, records and precision

No arguments, globals or return value. Resolves `tests/finio/nacha/payroll.ach` from the working directory, reading the raw file with registry defaults (`{}`). No writes. Records carry index, kind, byte length, absolute byte offset and keyed field records (`value`, `raw`); locations are reconstructed, not stored per field. Indices and offsets are exact, zero-based; descriptions show inclusive end bytes. Keep padding and amount’s exact decimal formatting.

## Rules and branches

| Rule | Lines | Trigger and observable behavior |
| --- | --- | --- |
| P1 | 21–27 | Read and select index 2; print record number, kind, width and offset then blank line. |
| P2 | 31–40 | Select kind-specific layout and visit individual_name, amount, trace_number in that order; print concept, formatted value, bracketed raw and reconstructed location, then blank line. |
| P3 | 45–49 | Re-query amount; slice entire retained source by the returned offset/length, print slice and comparison with field’s raw bytes. |

## Dependencies and error propagation

No local error trap; file read, absent record/field and invalid location failures propagate. Uses `finio.read_file`, `finio.source_value`, `finio.source_text`, `finio.describe_location`, `finio_nacha.layout_for` and `byte_slice`.

## Test vectors

P1: payroll index 2 is entry_detail, 94 bytes at offset 190. P2: ranges 244..265, 219..228, 269..283; ALICE MERCER padded to 22 bytes, 1250.00 and 021000021000001. Replacing the first name byte with FF preserves that byte in both rendered value and raw, without diagnostics. P3: slice `0000125000`, equal to raw; mutate only amount bytes in a copy and require the new bytes/value and matching slice. Missing file: native refusal.
Exact stdout including spacing, blank lines and final LF is in [the tracked oracle](../../examples/finio_cookbook/02_where_a_value_came_from.out); normal execution has empty stderr and returns 0.

## Scope and risks

Comments are explanatory, not executable. No PRO/5 channels, IOLIST, ENTER or STBL apply. Adapter internals are existing ports, not new example implementations.
