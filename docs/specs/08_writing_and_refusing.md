# 08_writing_and_refusing — Wave 4 FINIO cookbook

## Identity and role

Standalone `program main()` in [examples/finio_cookbook/08_writing_and_refusing.bas](../../examples/finio_cookbook/08_writing_and_refusing.bas).
Demonstrates SEPA scheme limits and all three writer classifications; loads finio, finio_all and finio_pain001 (23–28).
Line references below are to this file unless stated otherwise.

## Entry contract, records and precision

No arguments, globals or return value. Read `tests/finio/pain/{payments,long_name,mixed_currency}.xml` with registry defaults; repeat reads of long and mixed fixtures for override. Read/write use raw bytes, with no files created. Scheme limits are a record (ordered compact render); document counts and lengths are exact integers, transfer amounts are Money in the parsed currency.

## Rules and branches

| Rule | Lines | Trigger and observable behavior |
| --- | --- | --- |
| W1 | 30–38 | Print ordered scheme limits and a blank line; for each fixture in source order, print name, classification and why. |
| W2 | 39–51 | Call write_text with default allow_lossy=false under goto next. If error, print its exact message and clear; otherwise print byte count and fidelity. Restore stop mode and print blank line. |
| W3 | 54–59 | Repeat long_name with true; print byte count, classification, and loss count without catching. |
| W4 | 62–71 | Try mixed_currency with true under goto next; print fixed still-refused line and clear on failure, otherwise print the explicit WROTE IT bug sentinel; restore stop mode. |

## Dependencies and error propagation

Uses finio read_file, classify_write and write_text. Reads/classifications are not trapped. Default lossy refusal advises allow_lossy; impossible refusal has no override. Those trapped errors do not emit stderr or affect final status.

## Test vectors

W1/W2: payments representable (3155 bytes, true, identical input bytes); 73-character creditor name lossy (70-character limit, truncates 3); USD under EUR-only SEPA impossible. W3: 1833 bytes, lossy, one note; compare artifact bytes. W4: no artifact even with override. Replace mixed input with the representable fixture in a disposable copy to exercise the source’s success sentinel.
Exact stdout including spacing, blank lines and final LF is in [the tracked oracle](../../examples/finio_cookbook/08_writing_and_refusing.out); normal execution has empty stderr and returns 0.

## Scope and risks

Comments are explanatory, not executable. No PRO/5 channels, IOLIST, ENTER or STBL apply. Adapter internals are existing ports, not new example implementations.
