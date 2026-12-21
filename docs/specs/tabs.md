# Behavioral Specification: `examples/ui/tabs.bas`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program ID** | `tabs` |
| **Source path** | `examples/ui/tabs.bas` (118 lines) |
| **Migration wave** | Wave 0 (POC) |
| **Domain** | Desktop UI — tabbed Preferences dialog demonstrating `tabs` / `tab` containers, nested `cells` grid, embedded `table`, `memo`, flat part registry across pages, runtime tab properties (`count`, `index`, `movable`), and `on <tabs>.changed` / `on <button>.pressed` event handlers |
| **Target Java class** | `com.citi.cosmos.gbasic.ui.demos.TabsDemoProgram` |
| **Target test class** | `com.citi.cosmos.gbasic.ui.demos.TabsDemoProgramTest` |
| **Native golden baselines** | `java/src/test/resources/goldens/ui/tabs.check.out`, `java/src/test/resources/goldens/ui/tabs.nodisplay.out` |
| **Callers** | Top-level entry point (`program main(args)` at `examples/ui/tabs.bas:77-110`); invoked via `./gbasic examples/ui/tabs.bas` or `QT_QPA_PLATFORM=offscreen ./gbasic examples/ui/tabs.bas check` |
| **Callees / External dependencies** | Built-in `ui` module (`ui.can_display`, `ui.open`, `ui.run`, `ui.stop`), window instance verbs (`prefs.set`, `prefs.read`, `prefs.cell`), and core builtins (`contains`, `string`, `print`). Zero `load` directives; zero external `CALL`/`RUN` targets. |

---

## 2. Entry Contract

### Entry Point (`examples/ui/tabs.bas:77-110`)

| Parameter / State | Kind | Mutability | Type | Notes |
|---|---|---|---|---|
| `args` (`examples/ui/tabs.bas:77`) | Program argument list | Read-only | `List<String>` | Inspected via `contains(args, "check")` (`examples/ui/tabs.bas:93`). Any other arguments are ignored. |
| `ui.can_display()` (`examples/ui/tabs.bas:80`) | Environment / display probe | Read-only | `boolean` | When `false`, prints 2-line degradation notice and returns immediately without opening `prefs`. |
| `folders` (`examples/ui/tabs.bas:78-79`) | Program-local data list | Read-only after init | `List<Map<String, Object>>` | 2-element list of records bound to `table places to show folders` (`examples/ui/tabs.bas:50`). |
| `prefs` (`examples/ui/tabs.bas:24-75`) | Declared window instance | Mutated via UI verbs & events | `GbUiWindow` | Opened via `ui.open(prefs)` (`examples/ui/tabs.bas:85`), configured with `movable = true` (`examples/ui/tabs.bas:91`), and stopped via `ui.stop()` (`examples/ui/tabs.bas:73`, `examples/ui/tabs.bas:106`). |
| `stdout` | Standard output stream | Append-only | `PrintStream` | Receives no-display notice, `check` inspection lines, and `on settings.changed` notifications. |

### Exit Codes & Execution Modes

1. **No-display mode (`!ui.can_display()`, `examples/ui/tabs.bas:80-84`):** Prints the two-line degradation message and returns cleanly (exit 0). Window `prefs` is never opened.
2. **Automated check mode (`ui.can_display()` and `contains(args, "check")`, `examples/ui/tabs.bas:85-108`):** Opens `prefs`, sets `movable = true`, prints 6 inspection lines, programmatically sets `index = 2` (synchronously firing `on settings.changed`, which prints `page is now 2`), prints `after setting:     2`, calls `ui.stop()`, and returns cleanly (exit 0).
3. **Interactive mode (`ui.can_display()` and `!contains(args, "check")`, `examples/ui/tabs.bas:85-92, 109`):** Opens `prefs`, sets `movable = true`, and enters `ui.run()` until the user activates `close` (`on close.pressed` calls `ui.stop()`) or closes the window frame.

### Java API Mapping (`CONVENTIONS.md`)

- `public String executeCheck(boolean canDisplay)` — runs `program main(["check"])` with display availability parameterized by `canDisplay` and returns exact stdout matching `tabs.check.out` (`true`) or `tabs.nodisplay.out` (`false`).
- `public GbUiWindow openInteractive(PrintStream out)` — builds `prefs`, binds `folders` and both event handlers (writing `on settings.changed` output to `out`), sets `movable = true`, and calls `showInteractive()`.
- `public static void main(String[] args)` — dispatches `"check"` to `executeCheck(GbUiRuntime.canDisplay())` or interactive mode via Swing EDT (printing the no-display degradation message if `!GbUiRuntime.canDisplay()`).

---

## 3. Tabs, Pages, Widgets & Table Layouts

### Window & Root Layout (`examples/ui/tabs.bas:24-65`)

- **Window:** `prefs` (`examples/ui/tabs.bas:24`) — `title: "Preferences"`, `width: 460`, `height: 360`.
- **Root container:** `column( margin: 10, spacing: 8 )` (`examples/ui/tabs.bas:25, 65`).
  - Child 1: `tabs settings` (`examples/ui/tabs.bas:27-59`).
  - Child 2: `row` (`examples/ui/tabs.bas:61-64`) containing `stretch()` (`examples/ui/tabs.bas:62`) followed by `button close( text: "Close" )` (`examples/ui/tabs.bas:63`).

### Tab Pages (`tabs settings`, `examples/ui/tabs.bas:27-59`)

Each `tab` carries a caption only (no widget name) and has an implicit column layout (`examples/ui/tabs.bas:7-17`):

| Tab Index | Caption | Source Lines | Page Contents & Part Registry Entries |
|---:|---|---|---|
| `0` | `"General"` | `examples/ui/tabs.bas:28-31` | `field who( label: "Your name" )` (line 29, initial value `""`), `check live( label: "Check for updates" )` (line 30, initial value `false`) |
| `1` | `"Appearance"` | `examples/ui/tabs.bas:33-45` | `cells` grid (lines 35–44): Row 0: `text note( label: "Sizes apply after a restart", across: 2 )` (lines 37–38, cell `(row=0, col=0, across=2)`). Row 1: `field size( label: "Font size" )` (line 41, label at col 0, input at `(row=1, col=1, across=1)`), `field width( label: "Line width" )` (line 42, label at col 2, input at `(row=1, col=3, across=1)`). |
| `2` | `"Folders"` | `examples/ui/tabs.bas:47-54` | `table places to show folders` (lines 50–53): Column 0 `field kind( label: "Kind" )` (line 51), Column 1 `field path( label: "Where" )` (line 52). |
| `3` | `"Notes"` | `examples/ui/tabs.bas:56-58` | `memo scratch( label: "Anything you like." )` (line 57, initial text `"Anything you like."`). |

### Data Fixture & Table Record Layout (`folders`, `examples/ui/tabs.bas:78-79`)

No files or database channels are opened. The in-memory table backing list `folders` contains 2 records:

| Row Index (0-based) | `kind` (`"Kind"`) | `path` (`"Where"`) | Source Line |
|---:|---|---|---|
| `0` | `"Documents"` | `"~/Documents"` | `examples/ui/tabs.bas:78` |
| `1` | `"Pictures"` | `"~/Pictures"` | `examples/ui/tabs.bas:79` |

---

## 4. Precision, Quirk & Runtime Semantics Notes

1. **No monetary or floating-point arithmetic:** `examples/ui/tabs.bas` uses only integer tab/row indices (`0`, `1`, `2`, `4`), booleans (`true`, `false`), and strings. No `PRECISION`, `ROUND`, or `GbMoney` operations occur.
2. **Flat part registry across tab pages (`examples/ui/tabs.bas:97-102`):** Every named widget inside any `tab` page (`who`, `live`, `note`, `size`, `width`, `places`, `scratch`) is registered directly in `prefs`'s flat part map, so `prefs.read("note")`, `prefs.read("scratch")`, and `prefs.cell("places", 1, "kind")` succeed regardless of which tab index is currently selected (e.g., while `index == 0`).
3. **Name-or-options rule for containers (`examples/ui/tabs.bas:19-22, 87-91`):** `tabs settings` cannot declare `movable: true` inline; instead `prefs.set("settings", "movable", true)` is executed after `ui.open(prefs)`. Before that call, `movable` defaults to `false`.
4. **0-based tab & table indexing (`examples/ui/tabs.bas:95, 102, 104-105`):** Tab indices are 0-based (`0..3`, initial index `0` = `"General"`). Table row indices for `prefs.cell("places", 1, "kind")` are 0-based (row `1` = `"Pictures"`).
5. **Synchronous handler firing on programmatic index change (`examples/ui/tabs.bas:68-70, 103-105`):** `prefs.set("settings", "index", 2)` fires `on settings.changed` immediately before returning, so `"page is now 2"` is printed *before* `"after setting:     2"` (`tabs.check.out:7-8`). Adding tab pages during window construction must NOT fire `on settings.changed` (`GbUiWindow.addTabPage` suppresses events during setup).
6. **Memo `label:` initial text (`examples/ui/tabs.bas:57, 101`):** `memo scratch( label: "Anything you like." )` initializes the memo text to `"Anything you like."`, which `prefs.read("scratch")` returns verbatim (`tabs.check.out:5`).
7. **Column-aligned check output spacing (`examples/ui/tabs.bas:94-96, 100-102, 105`):** All seven inspection lines align their values at column 19 (1-based column 20):
   - `"page count:        "` (8 spaces)
   - `"on page:           "` (11 spaces)
   - `"movable:           "` (11 spaces)
   - `"a part on page 2:  "` (2 spaces)
   - `"a part on page 4:  "` (2 spaces)
   - `"a cell of page 3:  "` (2 spaces)
   - `"after setting:     "` (5 spaces)
8. **Tab captions are not readable as a property (`examples/ui/tabs.bas:112-118`):** Only `count`, `index`, and `movable` are exposed as readable properties on `settings`; unknown properties raise `GbUiException`.
9. **`cells` grid positioning inside `"Appearance"` (`examples/ui/tabs.bas:35-44`):** `note` spans 2 columns at `(0, 0, 2)`; `size` occupies label col 0 + field col 1 -> `at("size") = (1, 1, 1)`; `width` occupies label col 2 + field col 3 -> `at("width") = (1, 3, 1)`. Parts outside `cells` (e.g., `who`, `scratch`, `close`) raise `GbUiException` on `at(...)`.

---

## 5. Exhaustive Business Rules & Branches

Every executable line of `examples/ui/tabs.bas` (lines 24–110) is mapped below. Lines 1–22, 34, 48–49, 67, 87–90, 97–99, 103, and 112–118 are documentation comments (no executable statements; zero `DEAD` code).

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output / Result |
|---|---|---|---|---|
| `TABS-R01` | `examples/ui/tabs.bas:24-65` | Window `prefs` construction | Creates window `prefs` (`"Preferences"`, `460x360`), root `column(margin=10, spacing=8)`, `tabs settings` with 4 pages (`"General"`, `"Appearance"`, `"Folders"`, `"Notes"`), widgets (`who`, `live`, `note` with `across: 2`, `size`, `width`, `table places` with `kind`/`path`, `memo scratch`), and bottom `row` with `stretch()` + `button close("Close")`. | `prefs` window graph built; `settings.count == 4`, `settings.index == 0`, `settings.movable == false`; no `changed` event fired during construction. |
| `TABS-R02` | `examples/ui/tabs.bas:78-79` | `main(args)` entry | Initializes `folders` with 2 records: `{kind: "Documents", path: "~/Documents"}` (row 0) and `{kind: "Pictures", path: "~/Pictures"}` (row 1). | `table places` displays 2 rows with columns `"Kind"` (`kind`) and `"Where"` (`path`). |
| `TABS-R03` | `examples/ui/tabs.bas:80-84` | `not ui.can_display()` | Short-circuits before `ui.open(prefs)` and returns immediately. | Prints exact 2 lines: `No display is available, so there is no window to open.\nSet QT_QPA_PLATFORM=offscreen to render without one.\n` (matches `tabs.nodisplay.out`). Window never opened. |
| `TABS-R04` | `examples/ui/tabs.bas:85, 91` | `ui.can_display()` is `true` | Opens `prefs` (`ui.open(prefs)`) and sets `prefs.set("settings", "movable", true)`. | `prefs.isOpen() == true`; `prefs.read("settings", "movable") == true`. |
| `TABS-R05` | `examples/ui/tabs.bas:93-96` | `contains(args, "check")` is `true` | Reads `settings` properties `count`, `index`, `movable` via `prefs.read("settings", ...)`. | Prints:<br>`page count:        4`<br>`on page:           0`<br>`movable:           true` |
| `TABS-R06` | `examples/ui/tabs.bas:100-102` | `contains(args, "check")` is `true` | Reads parts across inactive pages via flat registry: `prefs.read("note")` (page 2), `prefs.read("scratch")` (page 4), and `prefs.cell("places", 1, "kind")` (page 3, row 1). | Prints:<br>`a part on page 2:  Sizes apply after a restart`<br>`a part on page 4:  Anything you like.`<br>`a cell of page 3:  Pictures` |
| `TABS-R07` | `examples/ui/tabs.bas:68-70, 104-105` | `prefs.set("settings", "index", 2)` (or user switching tabs) | Changes `settings` active tab index to `2` (`"Folders"`), synchronously triggering `on settings.changed`; then reads updated `index`. | Handler prints `page is now 2`; check block then prints `after setting:     2`. `prefs.read("settings", "index") == 2`. |
| `TABS-R08` | `examples/ui/tabs.bas:106-107` | End of `check` branch | Calls `ui.stop()` and returns from `main`. | `prefs.isStopped() == true`, `prefs.isOpen() == false`; full check stdout matches `tabs.check.out` byte-for-byte. |
| `TABS-R09` | `examples/ui/tabs.bas:93, 109` | `ui.can_display()` is `true` and `not contains(args, "check")` | Skips `check` block and enters interactive event loop (`ui.run()`). | Live `Preferences` `JFrame` (`460x360`) remains open with `movable == true`, initial tab `0`, and active handlers. |
| `TABS-R10` | `examples/ui/tabs.bas:72-74` | `on close.pressed` (user clicks `Close` button or `invokePress("close")`) | Calls `ui.stop()`. | `prefs` stops and disposes (`prefs.isStopped() == true`, `prefs.isOpen() == false`). |

---

## 6. Event Handlers & Error Propagation

### Event Handlers

| Handler | Source Lines | Trigger | Action | Side Effects |
|---|---|---|---|---|
| `on settings.changed` | `examples/ui/tabs.bas:68-70` | `JTabbedPane` selection index changes (user tab click or programmatic `prefs.set("settings", "index", n)` to a different index) | `print "page is now " + string(prefs.read("settings", "index"))` | Appends `page is now <index>\n` to the output stream. |
| `on close.pressed` | `examples/ui/tabs.bas:72-74` | `button close` activated (`ActionListener` / `invokePress("close")`) | `ui.stop()` | Marks `prefs` stopped, unregisters it from `GbUiRuntime`, and disposes any open `JFrame`. |

### Error Propagation

`examples/ui/tabs.bas` contains no `try`/`catch` or error traps; runtime errors from invalid UI verbs propagate directly as `GbUiException` (or `IndexOutOfBoundsException` from Swing `JTabbedPane.setSelectedIndex` for out-of-range tab index):
- Reading an unknown property on `settings` (e.g., `prefs.read("settings", "tabText")`) throws `GbUiException("ui.read: unknown tabs property `tabText`")`.
- Calling `prefs.at(part)` on a non-`cells` widget (e.g., `who`, `close`, `scratch`) throws `GbUiException("ui.at: `<part>` is not in a `cells` in window `prefs`")`.

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs / Actions | Expected Outputs & State Mutations |
|---|---|---|---|
| `TV-01` | `TABS-R01`, `TABS-R02`, `TABS-R04`, `TABS-R05`, `TABS-R06`, `TABS-R07`, `TABS-R08` | `executeCheck(true)` | Exact byte-for-byte match with `java/src/test/resources/goldens/ui/tabs.check.out` (8 lines: `page count:        4` through `after setting:     2`). |
| `TV-02` | `TABS-R03` | `executeCheck(false)` | Exact byte-for-byte match with `java/src/test/resources/goldens/ui/tabs.nodisplay.out` (2 lines). |
| `TV-03` | `TABS-R01`, `TABS-R02` | Build `prefs` window without setting `movable` | `prefs.name() == "prefs"`, `prefs.title() == "Preferences"`, `settings.count == 4`, `settings.index == 0`, `settings.movable == false`; `who == ""`, `live == false`, `note == "Sizes apply after a restart"`, `scratch == "Anything you like."`; `places` headings `("Kind", "Where")`, cells `(0, kind)="Documents"`, `(0, path)="~/Documents"`, `(1, kind)="Pictures"`, `(1, path)="~/Pictures"`. |
| `TV-04` | `TABS-R01` | Inspect `cells` grid coordinates in `"Appearance"` tab | `at("note") == (0, 0, 2)`, `at("size") == (1, 1, 1)`, `at("width") == (1, 3, 1)`; `at("who")` throws `GbUiException` naming `prefs`. |
| `TV-05` | `TABS-R04`, `TABS-R07` | Open `prefs`, set `movable = true`, then switch `settings` index `0 -> 2 -> 3 -> 1` | Output receives `"page is now 2\npage is now 3\npage is now 1\n"`; final `read("settings", "index") == 1`; `read("settings", "movable") == true`. |
| `TV-06` | `TABS-R09`, `TABS-R10` | Open `prefs` in interactive configuration, verify `isOpen() == true`, then `invokePress("close")` | `prefs.isStopped() == true`, `prefs.isOpen() == false`. |
| `TV-07` | `TABS-R01` (runtime error contract) | `prefs.read("settings", "tabText")` | Throws `GbUiException` (`unknown tabs property`). |

---

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None. Every executable line (`examples/ui/tabs.bas:24-110`) is reachable and mapped to `TABS-R01` through `TABS-R10`.
- **Swing `movable` visual drag behavior:** `GbUiWindow` tracks `movable` as a boolean property on `TabsBinding` (`read("settings", "movable")` / `set("settings", "movable", true)`), which satisfies exact programmatic parity with `examples/ui/tabs.bas`. Standard `JTabbedPane` does not natively drag-reorder tabs by mouse without a custom drag handler; this does not affect `check` parity or programmatic tab switching.
- **Same-index `set("settings", "index", current)`:** Swing's `JTabbedPane.setSelectedIndex(current)` is a no-op and does not fire `ChangeListener`, matching Qt's `QTabWidget::currentChanged` which only fires when the index actually changes.
- **Headless CI vs X11 desktop:** `executeCheck(boolean canDisplay)` uses `prefs.open()` (headless-safe) rather than `showInteractive()` (which instantiates `JFrame`), ensuring `mvn -B test` passes identically in both headless and X11 environments.
