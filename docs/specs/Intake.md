# Intake — stateful file intake

Source: [stdlib/intake.bas](../../stdlib/intake.bas), wave 1 finance/data I/O.
Used by batch importers; loads `persist` inside the library (51–60).
No printing or process entrypoint. Inputs are read-only values; callers must
rebind the ledger returned by a state-changing operation.

## Entries and layouts

| Entry | Inputs → result and effects |
|---|---|
| `open` (193–248), `close` (299–331) | File path and required options → ledger holding run lock; close returns nothing, folds pending journal if the supplied ledger reports writes, releases lock. |
| `arrived`, `repeats` (433–492) | Ledger, directory/root and glob → ordered listing entries `name,path,type,size,modified,relative,identity`; repeats add `repeats` (entry projection) and, for path+content only, `same_content`. |
| `taken` (556–590) | Ledger, scan entry, JSON-encodable meta → updated ledger; appends whole row. |
| `archive` (725–774), `set_aside` (500–534) | Archive takes ledger, taken scan entry and options; moves original and returns updated ledger. Set aside takes repeat entry and options, moves repeat and returns path without ledger mutation. |
| `purge` (884–978) | Ledger and optional options → `dry_run,considered,due,purged,bytes,items,ledger`; entries `identity,archived_to,relative,size,archived`. |
| `seen`, `count_taken`, `entry_for` (983–1028) | Key check with optional precomputed identity, count, or lookup by identity (nothing if absent). Entry projection: `path,relative,size,meta,at,archived_to,archived,keep,purged,modified`. |

Ledger: `path,journal,version,identity,ready,max_hash,taken,replayed`.
Snapshot: `version,identity,taken`; the journal at `path + ".journal"` is
one JSON object per line with `id` followed by row fields. Lock is
`path + ".lock"`, not removed on close. Row fields in construction order:
`at,path,relative,size,modified,meta,archived_at,archived_to,keep_seconds,
purged_at[,content]`. Times stored as integer epoch seconds; absent times
use JSON null. Public projection converts to UTC datetimes and a duration;
absent typed values are unknown, absent archived_to remains nothing.
No monetary operations. Retention uses fixed duration seconds, not a civil
date subtraction, and archive/purge compare inclusive epoch boundaries.

## Rules

| ID | Lines in intake.bas | Trigger → outcome |
|---|---|---|
| O1 | 67–149 | Format 1, hash limit 268435456 bytes. Open requires record; rejects first unknown key (allowed identity, ready, max_hash, rebuild), then absent/invalid identity, missing native SHA-256 capability for content modes, then absent ready. No defaults for these decisions. max_hash and rebuild are read as supplied. |
| O2 | 153–183 | Ready string only renamed/sentinel; record must contain duration stable_for (extra fields permitted); any other type refused. |
| O3 | 189–248 | Ensure parent, create and lock adjacent lockfile before reading snapshot. Missing initializes empty. Corrupt refuses (reason included) unless rebuild truthy, then starts empty and still replays journal. Loaded snapshot checked before replay. |
| O4 | 253–275 | Reject nonrecord or no taken key, then forward format, then differing identity; missing version/identity is accepted. Snapshot taken rows are used as stored (not passed through entry_from). |
| O5 | 280–296, 602–623 | Stream journal after snapshot; skip empty lines, decode every other line, last entry per ID wins; replayed is nonempty-line count. Insert defaults for legacy journal archive fields; optional content copied only if present. No corrupt-journal recovery. |
| O6 | 299–331 | Compact only when this ledger's replayed > 0; reread journal before writing so a stale ledger with a positive count does not discard a later row; write snapshot atomically before deleting journal, then unlock. A count of zero leaves journal for next open. Failed snapshot write leaves journal intact. |
| S1 | 337–353, 410–427 | Renamed accepts; sentinel checks exact path + .done; stability rejects unknown modified and accepts modified <= UTC now minus duration. Normalize root with path builtins; use path below root with basename fallback. |
| S2 | 360–402 | Prefixes path:, stamp:, pathc:, sha256:. Stamp uses original path, size and epoch or ?. Content digest applies to original bytes; reject strictly above cap before reading. Path+content identity never reads body on arrival. |
| S3 | 433–449, 542–550 | List files in platform glob order, attach relative, then check readiness, then existence/identity. Vanished after listing → warning and skip. Return only unseen; scan does not itself take a file. |
| S4 | 466–491 | Return only known IDs, except their original path still awaiting archive or purge. Attach projected row; path+content checks bytes only if stored content exists. |
| W1 | 556–590, 628–639 | Refuse missing identity before validating strict-JSON meta. Record time, path, metadata with empty archive fields; for path+content read and store digest. Append whole row before changing returned view and incrementing replayed. |
| A1 | 647–696, 725–774, 854–866 | Archive validates option record/names/to/keep/duration/collision first; requires scan identity already taken, fixed retention (months/years refused before movement), and not already archived. Mirror relative path; after checked move, stamp and append archive row and increment replayed. |
| A2 | 500–534 | Set-aside requires repeat marker before options; options require to and allow only on_collision; mirror relative path; no journal or retention changes. Both moves default collision to refuse, explicit replace allowed. |
| A3 | 780–838 | Existing target with refusal wins over missing source. Check source and size, make target parents, rename atomically. Other rename failures are refused; cross-filesystem refusal alone triggers copy → check bytes → remove original. Short copy raises and retains source. No fsync/power-loss claim. |
| P1 | 870–924 | Missing options or dry_run defaults true; strict boolean and datetime types; unknown options named. as_of defaults to now. |
| P2 | 937–977 | Count all rows; candidates only archived and not purged, cutoff inclusive. Report size even if archive vanished. Dry run never writes. Real run removes existing target, then appends purge timestamp from actual now (not as_of), drops meta, keeps identity and archived path. Purge itself does not increment replayed. |
| Q1 | 983–1028 | seen uses supplied identity else computes; count keys; absent entry → nothing. Restore times and duration only when stored values not nothing; no exposing persisted digest in entry projection. |

Explicit errors use code 1004/source intake; builtin failures and vanished-file
warnings keep their own context. A native unhandled error exits 1. Java offers
a library with no CLI exit status. Standard SHA-256 is supplied by the JDK; it
does not emulate an interpreter built without libcrypto.
On POSIX the native interpreter uses `flock` but Java uses JDK file locks;
the two runtimes must not operate on a single ledger concurrently.

## Test seeds

| Vector | Rules | Independent oracle |
|---|---|---|
| I01 | O1–O6,Q1 | Native fixture: two relative paths, journal before snapshot; last-row replay, stale close, corrupt/mismatched/forward ledger refusal, rebuild and failed compaction ordering. |
| I02 | S1–S4 | Nested/hidden and .done listings; old/new stable-for; dangling entry warning; same path with new bytes separates identity modes; path+content repeat vs. conflict. |
| I03 | W1,A1–A3 | Strict metadata refusal; unavailable source, collision refusal/replacement, fixed vs. calendar keep, mirror and cross-device bytes preserved. |
| I04 | P1–P2,Q1 | Dry and actual purge at identical cutoff; unarchived and already purged excluded; missing archive still tombstoned, meta discarded but identity retained. |
