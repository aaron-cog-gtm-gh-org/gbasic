# 10_keeping_them_current — Wave 4 FINIO cookbook

## Identity and role

Standalone `program main()` in [examples/finio_cookbook/10_keeping_them_current.bas](../../examples/finio_cookbook/10_keeping_them_current.bas).
Contrasts watch results, token-only production observations and the maintenance queue. Loads finio, finio_all, finio_registry and finio_watch (24–30).
Line references below are to this file unless stated otherwise.

## Entry contract, records and precision

No arguments, globals or return value. Uses synthetic document observations and fixed date strings 2026-09-16 and 2027-10-01 (not wall clock). Source records carry reference, watching and optional last_seen; results carry finding, means, why and fingerprint. Observation log is an in-memory fold keyed by identity, with exact occurrence counts and arrays of locations. No reads, writes or HTTP requests; the URL and HTTP 403 are literal fixtures.

## Rules and branches

| Rule | Lines | Trigger and observable behavior |
| --- | --- | --- |
| M1 | 30–54 | Without last_seen check original content; build watched source with baseline fingerprint, then check original, modified and failed observations in order; print labels, meanings/reason and a blank. |
| M2 | 57–74 | Fold four identical NACHA tokens with distinct batch locations and one BAI2 token; filter by aba.nacha, print evidence and comma-space joined locations, blank line. |
| M3 | 77–88 | Try a 70-byte detail under goto next. On error print refusal heading and exact message then clear; restore stop mode and print blank line. |
| M4 | 91–98 | Derive review queue from entries and log at 2027-10-01, print rank/priority and reason per row, blank line. |
| M5 | 105–115 | Collect queued IDs, print entry and queue counts and print each absent entry with its maintenance priority. |

## Dependencies and error propagation

Uses finio_watch source, check, observe, observations_for and review_queue plus finio_registry.all and finio_all.adapters. Only the oversized observe is trapped; the unsuccessful assignment must not change log. Other failures propagate.

## Test vectors

M1: first_sight, unchanged, changed, unreachable (HTTP 403). M2: 4 occurrences, locations batch 1 through batch 4; BAI2 omitted from this view. M3: token limit 64, fixture length 70; no stderr and no new observation. M4: first NACHA and BAI2 rank 3, then due-only rank 1 in registry order. M5: registry 10, queue 9, iso8583 absent (dormant).
Exact stdout including spacing, blank lines and final LF is in [the tracked oracle](../../examples/finio_cookbook/10_keeping_them_current.out); normal execution has empty stderr and returns 0.

## Scope and risks

Comments are explanatory, not executable. No PRO/5 channels, IOLIST, ENTER or STBL apply. Adapter internals are existing ports, not new example implementations.
