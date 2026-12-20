# monitor_harness_test

## 1. Identity & Role

- **Source:** [`examples/edgar/monitor_harness_test.bas`](../../examples/edgar/monitor_harness_test.bas) (lines 1–63)
- **Target Java class:** `org.gbasic.migration.examples.edgar.MonitorHarnessTest`
- **Wave / Batch:** Wave 3 (`wave-3-04-deposits-cookbook`)
- **Domain:** Offline reactive watcher harness for the EDGAR filing monitor: replays 5 synthetic filings through a watched inbox and two cursor-based watched alert channels (`critical`, `warning`), classifying rolling history via `monitor_alerts` and deduplicating alerts by `monitor_alerts.key`.
- **Callers:** CLI (`GBASIC_PATH=stdlib ./gbasic examples/edgar/monitor_harness_test.bas`).
- **Callees:** `examples/edgar/monitor_alerts.bas` (`load`, `classify`, `key`, `severity`, `line`) → `org.gbasic.migration.examples.edgar.MonitorAlerts`.

## 2. Entry Contract

- `program main(args)` (`10–63`) accepts CLI `args` (unused), reads no stdin, writes 7 lines to stdout, emits one located `[2102]` import warning to stderr on `load monitor_alerts`, and exits 0.

## 3. Files, Keys & Record Layouts

No files or network I/O. In-memory structures:
- `board` (`13`): `{ inbox: List<Map<String, Object>>, critical: List<String>, warning: List<String> }`.
- `alerted` (`14`): `Map<String, Boolean>` keyed by `monitor_alerts.key(ev, i)` (`"<accession>|<kind>"`) for deduplication across rolling re-classifications.
- `crit_seen` (`15`), `warn_seen` (`16`): integer cursors (`0`) into `board.critical` and `board.warning`.
- Synthetic filing rows (`55–59`): `{ form, filed, accession, period, items }`.

## 4. Precision, Date & Quirk Notes

- **Located `[2102]` import warning (`11`):** `load monitor_alerts from "monitor_alerts.bas"` emits to stderr:
  `note: function 'key' from library 'monitor_alerts' has the same name as a built-in; inside 'monitor_alerts' unqualified calls use this function, outside it they use the built-in, and 'monitor_alerts.key' is explicit either way at examples/edgar/monitor_alerts.bas:51:5 [2102]`
  In Java, `MonitorAlerts.load()` emits this exact line to `System.err`.
- **Watcher semantics (`18–51`):**
  - Appending to `board.inbox` (`55–59`) triggers `watch(board.inbox)` (`32–51`).
  - Inside `watch(board.inbox)`, appending to `board.critical` (`43`) or `board.warning` (`45`) triggers the corresponding channel watcher (`18–23` or `25–30`), which drains from `crit_seen`/`warn_seen` up to `count(...)` and prints `[CRITICAL] <ln>` or `[WARNING]  <ln>` (note two spaces after `[WARNING]`).
  - Because `alerted` deduplicates by `accession|kind`, re-classifying the growing inbox only emits newly discovered events on each arrival.
- **Synthetic stream order (`55–59`):**
  1. `10-K` `2024-02-28` → no event.
  2. `8-K` `2024-04-20` items `"4.02,9.01"` → `[CRITICAL] non_reliance`.
  3. `NT 10-K` `2024-05-10` → `[CRITICAL] nt_filing`.
  4. `8-K` `2024-05-01` items `"5.02"` → single 5.02 does not cluster yet; no new event.
  5. `8-K` `2024-05-20` items `"5.02,9.01"` → two 5.02 filings within 90 days trigger two `[WARNING]  officer_exodus` alerts (for `2024-05-01` and `2024-05-20`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
| --- | --- | --- | --- | --- |
| `MH-R01` | `11` | `load monitor_alerts from "monitor_alerts.bas"`. | Calls `MonitorAlerts.load()`. | Single located `[2102]` warning on stderr. |
| `MH-R02` | `13–30` | Initialize `board`, `alerted`, `crit_seen = 0`, `warn_seen = 0`, and register `critical` and `warning` channel drainers. | Drains `board.critical` from `crit_seen` printing `"[CRITICAL] " + ln`; drains `board.warning` from `warn_seen` printing `"[WARNING]  " + ln`. | Ordered alert lines on stdout as channels receive entries. |
| `MH-R03` | `32–51` | `watch(board.inbox)` on each inbox append. | If `count(board.inbox) > 0`: `ev = monitor_alerts.classify(board.inbox)`; for `i = 0 .. count(ev["kind"]) - 1`, compute `k = monitor_alerts.key(ev, i)`; if `!alerted.containsKey(k)`, mark `alerted[k] = true`, get `sev = monitor_alerts.severity(ev["kind"][i])` and `ln = monitor_alerts.line(ev, i)`, route `"critical"` to `board.critical` else to `board.warning`. | Deduplicated critical/warning events drained immediately. |
| `MH-R04` | `54–62` | Print header, append 5 synthetic filings to `board.inbox`, then print totals footer. | Prints `"== EDGAR monitor: synthetic filing stream =="`, appends rows `55–59`, prints `"== totals =="` and `"critical: " + count(board.critical) + " warning: " + count(board.warning)`. | 7 stdout lines (`critical: 2 warning: 2`). |

## 6. External Calls & Error Propagation

- Delegates to `MonitorAlerts.load`, `MonitorAlerts.classify`, `MonitorAlerts.key`, `MonitorAlerts.severity`, and `MonitorAlerts.line`. Default `on error stop`.

## 7. Test-Vector Seed Table

| Vector ID | Rules | Inputs & Seeded Records | Expected Outputs & Mutations |
| --- | --- | --- | --- |
| `MH-V01` | `MH-R01`–`MH-R04` | `MonitorHarnessTest.main(new String[0])` | Stdout byte-identical to [`examples/edgar/monitor_harness_test.out`](../../examples/edgar/monitor_harness_test.out); stderr contains exact located `[2102]` line; exit 0. |
| `MH-V02` | `MH-R02`, `MH-R03` | Helper/programmatic replay with duplicate filing arrival or empty inbox | Duplicate event key is suppressed (emitted once); empty inbox emits no alerts. |

## 8. Open Questions, Dead Code & Risks

- Lines `1–9`, `53` are comments. No dead code, no network/sleep/file side effects.
