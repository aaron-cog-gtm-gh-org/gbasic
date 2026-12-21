# Deep Behavioral Specification: `examples/ui/theme.bas`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program Name** | `theme` (`examples/ui/theme.bas`) |
| **Migration Wave** | Wave 0 (POC — 5/5 of Wave 0 interactive `examples/ui/` desktop apps) |
| **Domain** | Application-level UI theming (`ui.theme`), headless/no-display stylesheet persistence, per-widget `emphasis` isolation, and live stylesheet updates |
| **Target Java Class** | `com.citi.cosmos.gbasic.ui.demos.ThemeDemoProgram` |
| **Target Test Class** | `com.citi.cosmos.gbasic.ui.demos.ThemeDemoProgramTest` |
| **Callers** | Standalone CLI entry point (`./gbasic examples/ui/theme.bas [check]`); no other `.bas` program `CALL`s or `load`s this file |
| **Callees / Dependencies** | Builtin `ui` module (`ui.theme`, `ui.can_display`, `ui.open`, `ui.run`, `ui.stop`, window method `styled.read`), builtins `contains`, `string`, `len`. Zero `load` directives, zero external `.bas` callees, zero file I/O |
| **Native Golden Baselines** | `java/src/test/resources/goldens/ui/theme.check.out` (display available + `check`), `java/src/test/resources/goldens/ui/theme.nodisplay.out` (no display + `check`) |

---

## 2. Entry Contract

### Entry Signature
- `program main(args)` (`examples/ui/theme.bas:50`)
  - `args` (read-only string array/list): CLI arguments passed after the script path.
  - Checked via `contains(args, "check")` at `examples/ui/theme.bas:61` and `examples/ui/theme.bas:76`.
  - No `ENTER` parameters, no `STBL()` globals, no environment variables read directly by the `.bas` program (`QT_QPA_PLATFORM` / `DISPLAY` are read indirectly by the `ui` runtime's `ui.can_display()`).

### Global / Runtime State Mutated
- **Global application theme stylesheet (`ui.theme`):**
  - Written at `examples/ui/theme.bas:59` with initial `sheet` (4 QSS rules) **before** `ui.can_display()` is queried and before any window is opened.
  - Read at `examples/ui/theme.bas:65`, `66`, `77`, `84`.
  - Overwritten while window `styled` is open at `examples/ui/theme.bas:83` with `sheet + "QPushButton { padding: 6px 14px; }"`.
- **Program-local record `it`:**
  - Initialized at `examples/ui/theme.bas:51` to `{ one: "", two: "" }`, bound as the editable subject of `form to edit it` (`examples/ui/theme.bas:33`).

### Execution Modes & Exit Behavior
| Mode | Condition | Behavior | Exit |
|---|---|---|---|
| **Check + Display** | `contains(args, "check") == true` and `ui.can_display() == true` | Sets initial theme, prints 2 pre-open checks, opens `styled`, prints 3 post-open checks, updates theme live while open, prints 1 live-update check, calls `ui.stop()`, returns | Normal return (`examples/ui/theme.bas:86`) |
| **Check + No Display** | `contains(args, "check") == true` and `ui.can_display() == false` | Sets initial theme, prints 2 pre-open checks, prints 2-line no-display degradation message, returns without opening any window | Normal return (`examples/ui/theme.bas:72`) |
| **Interactive + Display** | `contains(args, "check") == false` and `ui.can_display() == true` | Sets initial theme, opens `styled`, enters event loop `ui.run()` until `close.pressed` (or window close) calls `ui.stop()` | Normal return (`examples/ui/theme.bas:89`) |
| **Interactive + No Display** | `contains(args, "check") == false` and `ui.can_display() == false` | Sets initial theme, prints 2-line no-display degradation message, returns without opening any window | Normal return (`examples/ui/theme.bas:72`) |

### Java Dual-Mode API Contract (per `CONVENTIONS.md`)
- `public String executeCheck(boolean canDisplay)` — executes `main(["check"])` with `canDisplay` controlling the `ui.can_display()` branch; returns exact stdout matching `theme.check.out` (`true`) or `theme.nodisplay.out` (`false`).
- `public GbUiWindow openInteractive(PrintStream out)` — sets the initial `sheet` via `GbUiRuntime.theme(sheet)`, builds and opens the live interactive Swing `JFrame` (`styled`), and returns the `GbUiWindow`.
- `public static void main(String[] args)` — if `args` contains `"check"`, prints `executeCheck(GbUiRuntime.canDisplay())` (using `System.out.print(...)` so no extra trailing newline is appended); otherwise if `!GbUiRuntime.canDisplay()`, sets `GbUiRuntime.theme(sheet)` and prints the 2-line no-display message; else launches `openInteractive(System.out)` on the Swing EDT.

---

## 3. Widgets, Form, Theme & Emphasis Layouts

*(No files, channels, or `IOLIST`s exist in `examples/ui/theme.bas`; this section documents the window widget hierarchy, form subject record, stylesheet rules, and emphasis attributes.)*

### Window Declaration (`examples/ui/theme.bas:22-48`)
- **Window ID:** `styled`
- **Title:** `"Theme"`
- **Dimensions:** `width: 440`, `height: 320`

### Widget Hierarchy
| Line(s) | Container / Widget | Name | Properties / Text | Emphasis | Notes |
|---|---|---|---|---|---|
| `22` | `window` | `styled` | `title: "Theme"`, `width: 440`, `height: 320` | — | Top-level window |
| `23` | `column` | *(anon)* | `margin: 12`, `spacing: 10` | — | Root layout container |
| `25` | `text` | `heading` | `label: "Themed by the application"` | `"none"` (default) | Inherits application `QLabel` rule |
| `26` | `text` | `ordinary` | `label: "This label takes the application sheet."` | `"none"` (default) | Verified via `styled.read("ordinary", "emphasis")` -> `"none"` |
| `30` | `text` | `special` | `label: "This one stands out."` | `"outline"` | Accent styling; must not leak to `heading`, `ordinary`, or form/button widgets |
| `32` | `group` | *(anon)* | Caption: `"Entries"` | — | Styled by `QGroupBox { font-weight: bold; }` |
| `33` | `form` | subject `it` | Mode: `to edit it` (editable) | — | Binds record `{ one: "", two: "" }` |
| `34` | `field` | `one` | `label: "First"` | `"none"` | Editable text field bound to `it.one`; styled by `QLineEdit` rule |
| `35` | `field` | `two` | `label: "Second"` | `"none"` | Editable text field bound to `it.two`; styled by `QLineEdit` rule |
| `39` | `row` | *(anon)* | default spacing | — | Bottom action bar |
| `40` | `stretch()` | *(anon)* | horizontal glue | — | Pushes `close` button to right edge |
| `41` | `button` | `close` | `text: "Close"` | `"none"` | Styled by `QPushButton` rule when live theme update runs |

### Form Subject Record (`it`, `examples/ui/theme.bas:51`)
| Field | Type | Initial Value | Bound Widget | Label |
|---|---|---|---|---|
| `one` | `string` | `""` | `field one` (`examples/ui/theme.bas:34`) | `"First"` |
| `two` | `string` | `""` | `field two` (`examples/ui/theme.bas:35`) | `"Second"` |

### Stylesheet Definitions
1. **Initial `sheet` (`examples/ui/theme.bas:55-58`):**
   Exact concatenated string (zero whitespace between rules):
   ```css
   QWidget { font-size: 11pt; }QGroupBox { font-weight: bold; }QLabel { color: #2e3440; }QLineEdit { background: #eceff4; padding: 3px; }
   ```
   - `QWidget { font-size: 11pt; }` -> derives component fonts to `11 * 1.25f` in `GbUiRuntime.applyThemeToTree`.
   - `QGroupBox { font-weight: bold; }` -> sets `TitledBorder` title font to `Font.BOLD`.
   - `QLabel { color: #2e3440; }` -> sets foreground to `#2e3440` on plain `JLabel`s (skips labels with `gb_emphasis` of `"outline"` or `"strong"`).
   - `QLineEdit { background: #eceff4; padding: 3px; }` -> sets `JTextField` background to `#eceff4` and compound border with 3px vertical / 5px horizontal inner padding.
2. **Updated `sheet` while open (`examples/ui/theme.bas:83`):**
   ```css
   QWidget { font-size: 11pt; }QGroupBox { font-weight: bold; }QLabel { color: #2e3440; }QLineEdit { background: #eceff4; padding: 3px; }QPushButton { padding: 6px 14px; }
   ```
   - Appends `QPushButton { padding: 6px 14px; }` -> sets `JButton` margin to `Insets(6, 14, 6, 14)` on open windows immediately.

---

## 4. Precision, Formatting & Quirk Notes

- **No numeric/money/date calculations:** `examples/ui/theme.bas` performs no arithmetic, currency, or date operations. `len(ui.theme()) > 0` compares integer string length (`131 > 0`).
- **Boolean stringification (`string(...)`):** gBASIC formats booleans as lowercase `"true"` / `"false"` (matching `Boolean.toString(...)` / `GbUiRuntime.formatValue`).
- **Exact label-column alignment in `print` statements:** Every `check` output line pads its prefix to **28 characters** before the value:
  - `"themed with no window open: "` (28 chars, 1 space after `:`) — line 65
  - `"it is the sheet we set:     "` (28 chars, 5 spaces after `:`) — line 66
  - `"still the same after open:  "` (28 chars, 2 spaces after `:`) — line 77
  - `"a plain label's emphasis:   "` (28 chars, 3 spaces after `:`) — line 80
  - `"the special one's:          "` (28 chars, 10 spaces after `:`) — line 81
  - `"changed while open:         "` (28 chars, 9 spaces after `:`) — line 84
- **Exact no-display degradation message (`examples/ui/theme.bas:70-71`):**
  ```
  No display, so nothing is opened -- but the theme was set and
  read back above, which is the half that needs no display.
  ```
  Note the double hyphen `--` (ASCII, not em-dash) and two separate lines terminated by `\n`.
- **Headless / no-display persistence quirk (`examples/ui/theme.bas:9-13, 59-73`):** `ui.theme(sheet)` MUST succeed and store `sheet` even when `ui.can_display()` is `false` and no window exists. Calling `ui.theme()` with no arguments returns the stored string verbatim. When a window is later opened (`ui.open(styled)`), the remembered theme is applied to it without altering the stored string.
- **Emphasis non-leakage quirk (`examples/ui/theme.bas:28-30, 78-81`):** Setting `emphasis: "outline"` on `special` sets `gb_emphasis = "outline"` and accent foreground/border ONLY on `special`. Sibling `ordinary` (and `heading`, fields, `close` button) MUST still report `"none"`, and applying `QLabel { color: #2e3440; }` via `GbUiRuntime.applyThemeToTree` MUST NOT overwrite `special`'s accent foreground.
- **Global static state in `GbUiRuntime`:** Because `GbUiRuntime.currentTheme` is static, tests that inspect theme state should isolate/reset via `GbUiRuntime.resetTheme()` in `@BeforeEach` / `@AfterEach`.

---

## 5. Exhaustive Business Rules & Branches

Every executable line in `examples/ui/theme.bas` (lines 22–89) is mapped below. Lines 1–20, 28–29, 53–54, 62–64, 78–79, 82 are comments; blank lines are 21, 24, 27, 31, 38, 44, 49, 52, 60, 68, 75.

| Rule ID | Lines (`examples/ui/theme.bas`) | Trigger / Condition | Calculation / State Mutation | Observable Output / Effect |
|---|---|---|---|---|
| `THEME-R01` | `51` | Program entry (`main(args)`) | Initialize record `it = { one: "", two: "" }` | Subject map ready for `form to edit it` |
| `THEME-R02` | `55-59` | Program entry (unconditional, before `can_display()`) | Construct `sheet` = `"QWidget { font-size: 11pt; }QGroupBox { font-weight: bold; }QLabel { color: #2e3440; }QLineEdit { background: #eceff4; padding: 3px; }"`; call `ui.theme(sheet)` | `GbUiRuntime.theme()` equals `sheet` (`length == 131`) with zero open windows and regardless of display availability |
| `THEME-R03` | `61-67` | `contains(args, "check") == true` (pre-display check) | Evaluate `len(ui.theme()) > 0` and `ui.theme() = sheet` before `ui.can_display()` | Prints:<br>`themed with no window open: true`<br>`it is the sheet we set:     true` |
| `THEME-R04` | `61, 67` (false branch) | `contains(args, "check") == false` | Skip pre-open check prints | No stdout lines emitted before `can_display()` check |
| `THEME-R05` | `69-73` | `not ui.can_display()` (`canDisplay == false`) | Early return; do NOT call `ui.open(styled)` or `ui.run()` | Prints:<br>`No display, so nothing is opened -- but the theme was set and`<br>`read back above, which is the half that needs no display.`<br>and returns immediately |
| `THEME-R06` | `22-43, 48, 74` | `ui.can_display() == true` | Construct window `styled` (`"Theme"`, 440x320) with column (`margin: 12, spacing: 10`), texts `heading`, `ordinary` (`emphasis: "none"`), `special` (`emphasis: "outline"`), group `"Entries"` with editable form `it` (`one`/`"First"`, `two`/`"Second"`), bottom row (`stretch()`, button `close`/`"Close"`), and call `ui.open(styled)` | Window `styled` is open (`isOpen() == true`); active theme `sheet` is applied to its Swing component tree; `GbUiRuntime.theme()` remains `sheet` |
| `THEME-R07` | `76-77` | `contains(args, "check") == true` and `ui.can_display() == true` | Evaluate `ui.theme() = sheet` after `ui.open(styled)` | Prints:<br>`still the same after open:  true` |
| `THEME-R08` | `30, 80-81` | `contains(args, "check") == true` and `ui.can_display() == true` | Read `styled.read("ordinary", "emphasis")` and `styled.read("special", "emphasis")` | Prints:<br>`a plain label's emphasis:   none`<br>`the special one's:          outline`<br>(proving `outline` does not leak from `special` to `ordinary`) |
| `THEME-R09` | `83-84` | `contains(args, "check") == true` and `ui.can_display() == true` | Call `ui.theme(sheet + "QPushButton { padding: 6px 14px; }")`; evaluate `ui.theme() != sheet` | Active theme updated live on open window (`close` button margin becomes `(6, 14, 6, 14)`); prints:<br>`changed while open:         true` |
| `THEME-R10` | `85-86` | `contains(args, "check") == true` and `ui.can_display() == true` | Call `ui.stop()` and `return` | Window `styled` is stopped/unregistered (`isOpen() == false`, `isStopped() == true`); program exits without entering `ui.run()` |
| `THEME-R11` | `76, 87-88` | `contains(args, "check") == false` and `ui.can_display() == true` | Skip post-open check block; enter interactive event loop `ui.run()` (Swing `showInteractive()`) | Window `styled` remains open and visible for interactive user input |
| `THEME-R12` | `45-47` | Interactive event `on close.pressed` | Execute `ui.stop()` | Stops and closes `styled` (`isOpen() == false`, `isStopped() == true`) |

---

## 6. Event Handlers & No-Display Half

### Event Handlers
| Handler | Lines | Trigger | Action | Error Handling |
|---|---|---|---|---|
| `on close.pressed` | `examples/ui/theme.bas:45-47` | User clicks `Close` button (`close`) or test invokes `window.invokePress("close")` | Calls `ui.stop()` -> `window.stop()`, unregistering the window from `GbUiRuntime` and disposing the `JFrame` if shown | None (`ui.stop()` is idempotent) |

### No-Display Half
- Setting and reading the theme (`ui.theme(sheet)` at line 59, `ui.theme()` at lines 65–66) executes **before** `ui.can_display()` (line 69).
- When `ui.can_display()` returns `false`:
  - `ui.open(styled)` (line 74), `styled.read(...)` (lines 80–81), the live theme update (line 83), `ui.stop()` (line 85), and `ui.run()` (line 88) are **never** executed.
  - The 2-line no-display explanation (lines 70–71) is printed and `main` returns (line 72).
  - `GbUiRuntime.theme()` still retains the initial `sheet`.

### External Calls & Error Propagation
- No `CALL`, `RUN`, `ERR=`, `DOM=`, `END=`, or `SETERR` constructs exist in `examples/ui/theme.bas`.
- Runtime errors would only occur on invalid widget property names or unknown part names (`GbUiException`), none of which are triggered by valid execution of `theme.bas`.

---

## 7. Test-Vector Seed Table

| Vector ID | Rule IDs Covered | Inputs & Initial State | Expected Outputs & State Mutations |
|---|---|---|---|
| `TV-01` | `THEME-R01`, `THEME-R02`, `THEME-R03`, `THEME-R06`, `THEME-R07`, `THEME-R08`, `THEME-R09`, `THEME-R10` | `executeCheck(true)` with `GbUiRuntime.resetTheme()` beforehand | Stdout matches `java/src/test/resources/goldens/ui/theme.check.out` byte-for-byte (6 lines); `GbUiRuntime.theme()` equals `INITIAL_SHEET + "QPushButton { padding: 6px 14px; }"` |
| `TV-02` | `THEME-R01`, `THEME-R02`, `THEME-R03`, `THEME-R05` | `executeCheck(false)` with `GbUiRuntime.resetTheme()` beforehand | Stdout matches `java/src/test/resources/goldens/ui/theme.nodisplay.out` byte-for-byte (4 lines); `GbUiRuntime.theme()` equals `INITIAL_SHEET` (NOT updated with `QPushButton`) |
| `TV-03` | `THEME-R02` | Reset theme, call `GbUiRuntime.theme(INITIAL_SHEET)` with no window open | `GbUiRuntime.theme()` is non-empty (`length == 131`) and equals `INITIAL_SHEET` |
| `TV-04` | `THEME-R01`, `THEME-R06`, `THEME-R08` | Build and open `styled` window after setting `INITIAL_SHEET` | `styled.title()` is `"Theme"`; `styled.read("ordinary", "emphasis")` is `"none"`; `styled.read("heading", "emphasis")` is `"none"`; `styled.read("special", "emphasis")` is `"outline"`; `styled.subject("it")` has `one=""`, `two=""`; `ordinary` foreground is `#2e3440` while `special` foreground keeps accent `#0052CC` |
| `TV-05` | `THEME-R09` | With `styled` open and `INITIAL_SHEET` active, call `GbUiRuntime.theme(UPDATED_SHEET)` | `GbUiRuntime.theme()` equals `UPDATED_SHEET` (`!= INITIAL_SHEET`); `close` button margin updated to `Insets(6, 14, 6, 14)`; `special` emphasis remains `"outline"` and `ordinary` remains `"none"` |
| `TV-06` | `THEME-R11`, `THEME-R12` | Build and open `styled` window, invoke `styled.invokePress("close")` | Before press: `styled.isOpen() == true`, `styled.isStopped() == false`. After press: `styled.isOpen() == false`, `styled.isStopped() == true` |
| `TV-07` | `THEME-R04`, `THEME-R05` | Non-check execution with `canDisplay == false` (`execute(false, false)`) | Prints ONLY the 2-line no-display message (no `themed with no window open:` lines); `GbUiRuntime.theme()` equals `INITIAL_SHEET` |
| `TV-08` | `THEME-R01`, `THEME-R06` | Edit form fields `one` = `"Alpha"`, `two` = `"Beta"` on `styled` | `styled.subject("it")` returns `{ one: "Alpha", two: "Beta" }` while initial record remains unmodified (value semantics) |

---

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None. Every non-comment, non-blank line in `examples/ui/theme.bas` (lines 22–89) is reachable across the 4 execution modes.
- **Unresolved dynamic calls / missing templates:** None (`0` `CALL`/`RUN`, `0` `load`, `0` `IOLIST`).
- **Low-severity risks / notes:**
  - `GbUiRuntime.theme(...)` mutates process-wide static state (`currentTheme`). Parallel JUnit tests sharing the same JVM could interfere unless tests reset `GbUiRuntime.resetTheme()` in setup/teardown (and `ThemeDemoProgram.executeCheck` always sets `INITIAL_SHEET` at start, so its own assertions are self-contained).
  - `main(String[] args)` in interactive mode (`!contains(args, "check")`) with `canDisplay == true` calls `openInteractive(System.out)` on the Swing EDT; when `canDisplay == false`, it prints the exact 2-line no-display message matching `examples/ui/theme.bas:69-73`.
