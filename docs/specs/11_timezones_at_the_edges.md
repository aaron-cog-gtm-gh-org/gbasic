# 11_timezones_at_the_edges

## 1. Identity & Role

`examples/datetime_cookbook/11_timezones_at_the_edges.bas`, wave 1 (`wave-1-09-time-calendar`), target `org.gbasic.migration.examples.datetime_cookbook.Example11TimezonesAtTheEdges`. Cookbook recipe 11 keeps recurrence in civil time and projects each occurrence to UTC and Berlin. Standalone/cookbook-suite entry, loading `dates` by search path (`examples/datetime_cookbook/11_timezones_at_the_edges.bas:1-16`).

## 2. Entry Contract

`main(args)` ignores args. No stdin, globals or state mutations. Native stdout matches all eleven LF-terminated lines of `examples/datetime_cookbook/11_timezones_at_the_edges.out`, including two blank lines; exit 0, no stderr.

## 3. Data Structures / Types

Rule record `{every:"month",when:{nth:3,weekday:"thursday"},at:"14:00"}`, empty-options calendar, DAY bounds `{from:2026-09-01,through:2026-12-31}`. Meeting array contains second-precision civil datetimes. Named IANA zones are exact literals. `zone_offset` returns a signed duration; `zone_resolve` returns `{kind,utc,earlier,later}` with string discriminator and UTC datetimes (the recipe reads only `kind` for the gap). No files, channels, keys, or templates beyond the import; timezone rules come from the named-zone database (`examples/datetime_cookbook/11_timezones_at_the_edges.bas:11-43`).

## 4. Precision, Date & Quirk Notes

Do not use the host default zone or save a fixed UTC clock. Chicago 14:00 maps to 19:00 UTC before its November transition, 20:00 afterward. At these four dates Berlin stays at 21:00 because it also changes offset between the October and November meetings. Datetime text contains a space and seconds, not `T` or a built-in `Z`; each printed UTC `Z` is explicitly appended in BASIC (`examples/datetime_cookbook/11_timezones_at_the_edges.bas:19-27,43`). Offset durations render `-5 hours` and `-6 hours`. No monetary or decimal paths.

## 5. Exhaustive Business Rules & Branches

| Rule ID | Source | Trigger | Calculation / mutation | Observable output |
|---|---|---|---|---|
| D11-R01 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas:10-18` | Entry | Load dates, create calendar/rule and Sep–Dec bounds; print literal header. | Golden 1: `Board meets every 3rd Thursday, 14:00 America/Chicago:`. |
| D11-R02 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas:19-27` | Each monthly series result | For each third Thursday, at 14:00 Chicago civil, convert to UTC, then Berlin civil using each date's offsets. Loop ends after December. | Golden 2–5: Sep 17, Oct 15, Nov 19, Dec 17; UTC 19:00, 19:00, 20:00, 20:00 respectively, Berlin 21:00 always; all with seconds, prefix two spaces and exact separators. |
| D11-R03 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas:29-33` | Compare offsets | Construct Oct 15 and Nov 15 at noon, resolve each as Chicago civil and print its difference from UTC. | Golden 6 blank; 7–8 `Chicago offset in Oct: -5 hours`, `Chicago offset in Nov: -6 hours`. |
| D11-R04 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas:35-40` | Resolve New York spring gap | Mar 8 02:30 local is nonexistent; print only discriminator. | Golden 9 blank; 10 `2026-03-08 02:30 New York is nonexistent`. |
| D11-R05 | `examples/datetime_cookbook/11_timezones_at_the_edges.bas:41-44` | Resolve New York autumn fold | Nov 1 01:30 local has two UTC images; print discriminator and both sorted instants, then return. | Golden 11 `2026-11-01 01:30 New York is ambiguous (earlier 2026-11-01 05:30:00Z, later 2026-11-01 06:30:00Z)`. |

## 6. External Calls & Error Propagation

Use upstream `Dates.calendar`, `Dates.series`, and `GbZones.fromZone/toZone/zoneOffset/resolve` (native timezone dispatch in `src/eval.c:9772-9915`; summarized in `docs/reference.md:9108-9118`). Compatible native conversion chooses the earlier instant for a fold and shifts forward for a gap. The zone resolution record exposes the classification independently. Unknown zones or a date lacking time raise errors; there are no traps in this program. Native day-only `from_zone` probe raised `from_zone requires a time of day (hour precision or finer); an all-day value has no instant` and exited 1. Main's literals do not take this path.

## 7. Test-Vector Seed Table

| Vector | Rules | Input | Expected |
|---|---|---|---|
| D11-V01 | R01–R03 | Fixed Sep–Dec series and Chicago offset probes | Exact golden 1–8; UTC shifts by an hour, Berlin and Chicago wall times do not. |
| D11-V02 | R04–R05 | Fixed New York gap/fold | Exact golden 9–11, status 0, stderr empty. Direct resolution additionally yields gap UTC=07:30, earlier=06:30, later=07:30 on Mar 8; fold UTC=earlier=05:30 and later=06:30 on Nov 1 (all UTC, seconds `:00`), observed natively. |
| D11-V03 | R02, R04–R05 | Direct New York `from_zone` on gap, fold, and separately a day-only Mar 8 | 07:30 UTC and 05:30 UTC respectively; day-only raises §6 error with empty stdout. Native probes; extra outside fixed main. |

## 8. Open Questions, Dead Code & Risks

No dead executable code or unresolved calls. Java's bundled IANA data is a separate implementation from native; test the named dates against the golden rather than assuming matching DST behavior. Do not use Java's default datetime string formatting or reduce the fold to only one UTC image.
