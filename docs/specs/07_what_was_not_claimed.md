# 07_what_was_not_claimed — Wave 4 FINIO cookbook

## Identity and role

Standalone `program main()` in [examples/finio_cookbook/07_what_was_not_claimed.bas](../../examples/finio_cookbook/07_what_was_not_claimed.bas).
Contrasts layout coverage gaps with reader loss notes; loads finio, finio_all and finio_nacha (20–25).
Line references below are to this file unless stated otherwise.

## Entry contract, records and precision

No arguments, globals or return value. Raw read of `tests/finio/nacha/payroll.ach` from working directory; no writes. Layout fields have concept, offset and length; coverage returns complete, gaps and overlaps. Numbers are exact, counts/offsets are in bytes. Loss notes carry kind, record, byte_offset, byte_length and why.

## Rules and branches

| Rule | Lines | Trigger and observable behavior |
| --- | --- | --- |
| C1 | 27–34 | Compute 94-byte coverage in file_header, entry_detail, batch_control order; print boolean, gap and overlap counts and a blank line. |
| C2 | 36–49 | Keep each entry_detail field whose concept is not individual_name, revalidate layout and print completeness, count and each gap’s offset and length, then blank line. |
| C3 | 54–66 | Replace literal 705PAYROLL with 405PAYROLL in memory, read with registry defaults, print counts and each loss kind/range followed by its reason. |

## Dependencies and error propagation

Uncaught file/read/layout errors propagate. Uses finio coverage, layout and read_text, finio_nacha layout_for, and raw read/replace. No filesystem or network access beyond reading the fixture.

## Test vectors

C1: three complete layouts, 0 gaps and overlaps. C2: offset 54, 22 bytes, incomplete. C3: 140 records, one loss at record 4 offset 380 length 94, reason names type 4 and retained bytes; an isolated copy that already contains 405PAYROLL also yields that note. Missing file: native refusal.
Exact stdout including spacing, blank lines and final LF is in [the tracked oracle](../../examples/finio_cookbook/07_what_was_not_claimed.out); normal execution has empty stderr and returns 0.

## Scope and risks

Comments are explanatory, not executable. No PRO/5 channels, IOLIST, ENTER or STBL apply. Adapter internals are existing ports, not new example implementations.
