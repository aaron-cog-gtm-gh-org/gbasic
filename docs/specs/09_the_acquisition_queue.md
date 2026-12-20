# 09_the_acquisition_queue — Wave 4 FINIO cookbook

## Identity and role

Standalone `program main()` in [examples/finio_cookbook/09_the_acquisition_queue.bas](../../examples/finio_cookbook/09_the_acquisition_queue.bas).
Reports registry provenance, implementation permissions and capability status as distinct axes. Loads finio, finio_all and finio_registry (24–29).
Line references below are to this file unless stated otherwise.

## Entry contract, records and precision

No arguments, globals or return value. Uses fresh in-memory registry entries synthesized from registered adapters plus public queue entries. No file/network I/O or persistence. Entries hold id, acquisition class, capabilities, blocked reason, source arrays and independent permission booleans. Coverage counts are exact.

## Rules and branches

| Rule | Lines | Trigger and observable behavior |
| --- | --- | --- |
| Q1 | 29–36 | Get registry coverage; print entry count, insertion-order families joined by comma-space, and design-domain count; blank line. |
| Q2 | 38–46 | For each supported acquisition class in finio order, index the grouping; print only when count > 0; blank line. |
| Q3 | 48–55 | Print implementable and blocked counts, then each blocked id and class with reason on its own indented line; blank line. |
| Q4 | 59–70 | For bai2 only, print source type and retrieval date per source, then the three permission booleans aligned as in the golden; blank line. |
| Q5 | 79–89 | For aba.nacha only, print state, class, then recognition/read/validation/write status; do not infer state from capability. |

## Dependencies and error propagation

Uses finio_all.adapters, finio.acquisition_classes, finio_registry all, coverage, by_acquisition_class, implementable and blocked. No local trap or warning statement; validating an unsupported registry fixture is upstream behavior and is not an additional example branch.

## Test vectors

Q1: 10 entries, six families, 22 candidate domains. Q2: print OPEN, CONTROLLED and DE_FACTO only. Q3: 7 implementable, 3 blocked (x12.820, iso8583, x12.835) in order. Q4: three sources retrieved 2026-09-15, permissions true/false/false. Q5: researched and DE_FACTO; verified recognition/read, implemented validation, re-emission-only write.
Exact stdout including spacing, blank lines and final LF is in [the tracked oracle](../../examples/finio_cookbook/09_the_acquisition_queue.out); normal execution has empty stderr and returns 0.

## Scope and risks

The Java test entry point accepts an injected adapter collection without changing the CLI contract. Differential fixtures cover queue-only, adapter subsets, a custom vendor entry and both ID clashes. A separate differential registry audit adds a custom adapter carrying a dated citation to the production registry path and compares all 28 assertions from `tests/finio/registry_test.bas`, plus the citation totals and survey report from `tests/run_finio_registry.sh`.

Comments are explanatory, not executable. No PRO/5 channels, IOLIST, ENTER or STBL apply. Adapter internals are existing ports, not new example implementations.
