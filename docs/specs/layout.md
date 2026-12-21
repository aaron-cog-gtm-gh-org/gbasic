# Behavioral Specification: `examples/ui/layout.bas`

## 1. Identity & Role

| Attribute | Value |
|---|---|
| **Program Name** | `layout` |
| **Source Path** | `examples/ui/layout.bas` (122 lines) |
| **Migration Wave** | Wave 0 (POC — 5 interactive `examples/ui/` desktop apps) |
| **Domain** | Qt Desktop UI (`ui.*`) — declarative layout container showcase (`column`, `row` + `stretch()`, `form to show`, `cells` grid with `across:`) |
| **Target Java Class** | `com.citi.cosmos.gbasic.ui.demos.LayoutDemoProgram` |
| **Target Test Class** | `com.citi.cosmos.gbasic.ui.demos.LayoutDemoProgramTest` |
| **Callers** | Standalone CLI entry point (`./gbasic examples/ui/layout.bas [check]`) |
| **Callees / Libraries** | None (`0` `load` directives; uses built-in `ui.*` module verbs, `contains`, `string`, `error.*`) |
| **Golden Baselines** | `java/src/test/resources/goldens/ui/layout.check.out`, `java/src/test/resources/goldens/ui/layout.nodisplay.out` |

## 2. Entry Contract

- **Entry Point:** `program main(args)` (`examples/ui/layout.bas:81-122`).
- **Parameters:**
  - `args` (`list` of `string`, **read-only**): CLI argument list inspected solely via `contains(args, "check")` (`examples/ui/layout.bas:90`).
- **Program / Window-Bound State:**
  - `nothing_in_particular = {}` (`examples/ui/layout.bas:82`): empty record map bound to `form to show nothing_in_particular` (`examples/ui/layout.bas:45`). Never mutated.
- **Display Precondition:**
  - Calls `ui.can_display()` (`examples/ui/layout.bas:83`). If `false`, prints the two-line degradation message (`examples/ui/layout.bas:84-85`) and returns immediately without opening `shapes`.
- **Execution Modes:**
  1. **Check mode** (`contains(args, "check")` is `true`, `examples/ui/layout.bas:90-120`): opens `shapes`, reads `heading` text, queries grid cell positions via `shapes.at(...)`, demonstrates the `on error goto no_coords` refusal on `shapes.at("left")`, stops the UI (`ui.stop()`), and returns.
  2. **Interactive mode** (`contains(args, "check")` is `false`, `examples/ui/layout.bas:88,121`): opens `shapes` and enters `ui.run()`, remaining open until the user presses `Close` (`on close.pressed` -> `ui.stop()`, `examples/ui/layout.bas:76-78`) or closes the window.
- **Exit Codes:** Normal exit (`0`) in all paths (no-display, check mode, and interactive mode).

## 3. Containers, Widgets, Grid Layouts & Data Bindings

No data files, channels, or `IOLIST`s are used. The entire state is the declarative `window shapes` (`examples/ui/layout.bas:24-79`).

### 3.1 Window Declaration

| Property | Value | Source |
|---|---|---|
| Window name | `shapes` | `examples/ui/layout.bas:24` |
| `title` | `"Layout"` | `examples/ui/layout.bas:24` |
| `width` | `520` | `examples/ui/layout.bas:24` |
| `height` | `460` | `examples/ui/layout.bas:24` |

### 3.2 Container Hierarchy & Widget Inventory

| Depth | Container / Widget | Part Name | Properties / Text | Grid Position `(row, col, across)` | Source |
|---|---|---|---|---|---|
| 1 | `column` | — | `margin: 10, spacing: 10` | N/A (box) | `examples/ui/layout.bas:25,74` |
| 2 | `text` | `heading` | `label: "Four containers, and what each is for"` | N/A (box) | `examples/ui/layout.bas:27` |
| 2 | `group` | — | `"row: packed left to right"` | N/A (group) | `examples/ui/layout.bas:32,40` |
| 3 | `row` | — | horizontal box | N/A (box) | `examples/ui/layout.bas:33,39` |
| 4 | `button` | `left` | `text: "Left"` | **None** (`ui.at` refuses) | `examples/ui/layout.bas:34` |
| 4 | `stretch()` | — | horizontal glue | N/A | `examples/ui/layout.bas:35` |
| 4 | `button` | `middle` | `text: "Middle"` | **None** (`ui.at` refuses) | `examples/ui/layout.bas:36` |
| 4 | `stretch()` | — | horizontal glue | N/A | `examples/ui/layout.bas:37` |
| 4 | `button` | `right` | `text: "Right"` | **None** (`ui.at` refuses) | `examples/ui/layout.bas:38` |
| 2 | `group` | — | `"form: a label beside each part"` | N/A (group) | `examples/ui/layout.bas:44,50` |
| 3 | `form to show` | subject `nothing_in_particular` | read-only (`editable = false`), bound to `{}` | N/A (form) | `examples/ui/layout.bas:45,49` |
| 4 | `field` | `one` | `label: "First"`, initial value `""`, read-only | N/A (form) | `examples/ui/layout.bas:46` |
| 4 | `field` | `two` | `label: "Second and longer"`, initial value `""`, read-only | N/A (form) | `examples/ui/layout.bas:47` |
| 4 | `check` | `three` | `label: "A box"`, initial value `false`, disabled | N/A (form) | `examples/ui/layout.bas:48` |
| 2 | `group` | — | `"cells: columns that line up, and spans"` | N/A (group) | `examples/ui/layout.bas:54,68` |
| 3 | `cells` | — | 3-row, 4-column aligned grid | Grid root | `examples/ui/layout.bas:55,67` |
| 4 | `row` (grid row 0) | — | — | row `0` | `examples/ui/layout.bas:56,58` |
| 5 | `text` | `title` | `label: "Spanning two columns"`, `across: 2` | `(0, 0, 2)` | `examples/ui/layout.bas:57` |
| 4 | `row` (grid row 1) | — | — | row `1` | `examples/ui/layout.bas:59,62` |
| 5 | `field` | `a` | `label: "A"` (label at `(1,0)`, input at `(1,1)`) | `(1, 1, 1)` | `examples/ui/layout.bas:60` |
| 5 | `field` | `b` | `label: "B"` (label at `(1,2)`, input at `(1,3)`) | `(1, 3, 1)` | `examples/ui/layout.bas:61` |
| 4 | `row` (grid row 2) | — | — | row `2` | `examples/ui/layout.bas:63,66` |
| 5 | `field` | `c` | `label: "C"` (label at `(2,0)`, input at `(2,1)`) | `(2, 1, 1)` | `examples/ui/layout.bas:64` |
| 5 | `field` | `d` | `label: "D"` (label at `(2,2)`, input at `(2,3)`) | `(2, 3, 1)` | `examples/ui/layout.bas:65` |
| 2 | `row` | — | bottom action bar | N/A (box) | `examples/ui/layout.bas:70,73` |
| 3 | `stretch()` | — | pushes `Close` right | N/A | `examples/ui/layout.bas:71` |
| 3 | `button` | `close` | `text: "Close"` | **None** (`ui.at` refuses) | `examples/ui/layout.bas:72` |

### 3.3 `cells` Grid Coordinate Map

| Grid Row | Col 0 | Col 1 | Col 2 | Col 3 |
|---|---|---|---|---|
| **0** | `title` (`across: 2` → spans Col 0..1) | *(spanned by `title`)* | *(empty)* | *(empty)* |
| **1** | label `"A"` | input `a` `(1,1,1)` | label `"B"` | input `b` `(1,3,1)` |
| **2** | label `"C"` | input `c` `(2,1,1)` | label `"D"` | input `d` `(2,3,1)` |

## 4. Precision, Quirk & Runtime Notes

1. **No floating-point or monetary arithmetic:** The only arithmetic expression in the program is `shapes.at("a").column - 1` (`1 - 1 = 0`, exact integer; `examples/ui/layout.bas:105`).
2. **Labelled `field` 2-cell rule in `cells`:** Every labelled `field` inside a `cells` `row` consumes **two** grid columns: its `JLabel` at `(row, col)` and its `JTextField` at `(row, col + 1)`. Therefore:
   - `a` sits at `(1, 1)` with label `"A"` at `(1, 0)`;
   - `b` sits at `(1, 3)` with label `"B"` at `(1, 2)`;
   - `c` sits at `(2, 1)` with label `"C"` at `(2, 0)`;
   - `d` sits at `(2, 3)` with label `"D"` at `(2, 2)`;
   - `b.column == d.column` evaluates to `3 == 3` → `true` (`examples/ui/layout.bas:106-107`).
3. **Hardcoded `"0,"` row literal in line 105 quirk:** `examples/ui/layout.bas:105` prints:
   ```basic
   print "a's label is at:   0," + string(shapes.at("a").column - 1)
   ```
   Even though `a` is in grid row `1` (so its label is physically at row `1`, col `0`), the source hardcodes `"0,"` before `shapes.at("a").column - 1`, yielding `"a's label is at:   0,0"`. The Java port **must** preserve this exact output string for byte-exact golden parity.
4. **Boolean stringification:** `string(shapes.at("b").column = shapes.at("d").column)` produces lowercase `"true"` (or `"false"`), matching `GbUiRuntime.formatValue(Boolean)`.
5. **Exact column padding in stdout:** Every `print` line in `examples/ui/layout.bas:95-107,116` has fixed spaces to align values at column 19 (except `b and d share a column: ` and `a part in a \`row\` has no grid position: `):
   - `"heading:           "` (11 spaces)
   - `"title spans:       "` (7 spaces)
   - `"a is at:           "` (11 spaces)
   - `"d is at:           "` (11 spaces)
   - `"a's label is at:   0,"` (3 spaces)
   - `"b and d share a column: "` (1 space)
   - `"a part in a `row` has no grid position: "` (1 space)
6. **Exact `ui.at` refusal message:** Querying `shapes.at("left")` raises a runtime error with exact message:
   `ui.at: \`left\` is not in a \`cells\` in window \`shapes\``
   (`GbUiWindow.at(String)` produces this exact string).
7. **No-display message verbatim parity:** Lines 84–85 mention `QT_QPA_PLATFORM=offscreen`. Per `CONVENTIONS.md`, the Java port preserves this exact two-line stdout when `canDisplay == false` to match `layout.nodisplay.out` byte-for-byte.
8. **`form to show` read-only semantics:** `form to show nothing_in_particular` (`examples/ui/layout.bas:45`) creates non-editable text fields (`one`, `two`) and a disabled checkbox (`three`) initialized from `{}` (`""`, `""`, `false`).

## 5. Exhaustive Business Rules & Branches

Comment-only lines: `examples/ui/layout.bas:1-23,29-31,42-43,52-53,91-94,101-104,108-109` (non-executable documentation).

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `LAYOUT-R01` | `examples/ui/layout.bas:24-27,74,79` | Window `shapes` construction | Create `GbUiWindow("shapes", "Layout", 520, 460)`, root `column(margin=10, spacing=10)`, add `text heading(label="Four containers, and what each is for")`. | Window metadata `"shapes"` / `"Layout"` / `520x460`; `shapes.read("heading")` returns `"Four containers, and what each is for"`. |
| `LAYOUT-R02` | `examples/ui/layout.bas:32-40` | Window `shapes` construction | Add `group "row: packed left to right"` containing horizontal `row` with `button left("Left")`, `stretch()`, `button middle("Middle")`, `stretch()`, `button right("Right")`. | Parts `left`, `middle`, `right` registered with texts `"Left"`, `"Middle"`, `"Right"`; none have grid coordinates. |
| `LAYOUT-R03` | `examples/ui/layout.bas:44-50,82` | Window `shapes` construction & `main` init | Initialize `nothing_in_particular = {}`; add `group "form: a label beside each part"` with `form to show nothing_in_particular` (`editable=false`) containing `field one("First")`, `field two("Second and longer")`, `check three("A box")`. | Read-only form parts `one` (`""`), `two` (`""`), `three` (`false`); `shapes.subject("nothing_in_particular")` returns `{one="", two="", three=false}` without mutating original `{}`. |
| `LAYOUT-R04` | `examples/ui/layout.bas:54-68` | Window `shapes` construction | Add `group "cells: columns that line up, and spans"` with `cells` grid: row 0 `text title("Spanning two columns", across=2)`; row 1 `field a("A")`, `field b("B")`; row 2 `field c("C")`, `field d("D")`. | Grid positions recorded: `title=(0,0,2)`, `a=(1,1,1)`, `b=(1,3,1)`, `c=(2,1,1)`, `d=(2,3,1)`. |
| `LAYOUT-R05` | `examples/ui/layout.bas:70-73` | Window `shapes` construction | Add bottom `row` with `stretch()` followed by `button close(text="Close")`. | Part `close` registered with text `"Close"`, right-aligned by leading stretch, not in `cells`. |
| `LAYOUT-R06` | `examples/ui/layout.bas:76-78` | User presses `close` button (`on close.pressed`) | Execute `ui.stop()` on window `shapes`. | Window transitions to `isStopped() == true`, `isOpen() == false`, unregistered from `GbUiRuntime`, and `JFrame` disposed if shown. |
| `LAYOUT-R07` | `examples/ui/layout.bas:81-87` | `not ui.can_display()` (`canDisplay == false`) | Print two-line no-display notice and `return` immediately before `ui.open(shapes)`. | Stdout matches `layout.nodisplay.out` byte-for-byte (2 lines); no window is opened. |
| `LAYOUT-R08` | `examples/ui/layout.bas:88` | `ui.can_display()` is `true` | Execute `ui.open(shapes)`. | Window `shapes` is marked open and registered with `GbUiRuntime` (applying any active theme). |
| `LAYOUT-R09` | `examples/ui/layout.bas:90,95` | `contains(args, "check")` is `true` | Read `shapes.read("heading")`. | Prints `heading:           Four containers, and what each is for`. |
| `LAYOUT-R10` | `examples/ui/layout.bas:96` | Check mode | Query `shapes.at("title").across`. | Prints `title spans:       2`. |
| `LAYOUT-R11` | `examples/ui/layout.bas:97-100` | Check mode | Query `shapes.at("a")` (`row=1, column=1`) and `shapes.at("d")` (`row=2, column=3`). | Prints `a is at:           1,1` and `d is at:           2,3`. |
| `LAYOUT-R12` | `examples/ui/layout.bas:105` | Check mode | Compute `shapes.at("a").column - 1` (`1 - 1 = 0`) and concatenate with `"a's label is at:   0,"`. | Prints `a's label is at:   0,0`. |
| `LAYOUT-R13` | `examples/ui/layout.bas:106-107` | Check mode | Compare `shapes.at("b").column = shapes.at("d").column` (`3 == 3` → `true`). | Prints `b and d share a column: true`. |
| `LAYOUT-R14` | `examples/ui/layout.bas:110-119` | Check mode — `on error goto no_coords` around `shapes.at("left")` | `shapes.at("left")` throws `GbUiException("ui.at: \`left\` is not in a \`cells\` in window \`shapes\`")`; trap transfers control to `no_coords:` (skipping lines 112–114), prints `"a part in a \`row\` has no grid position: " + error.message`, executes `error.clear()`, `ui.stop()`, and `return`. | Prints `a part in a \`row\` has no grid position: ui.at: \`left\` is not in a \`cells\` in window \`shapes\``; window `shapes` is stopped. |
| `LAYOUT-R15` | `examples/ui/layout.bas:90,120-122` | `contains(args, "check")` is `false` and `ui.can_display()` is `true` | Skip check block and invoke `ui.run()` (interactive Swing `JFrame` via `openInteractive`). | Interactive `JFrame` `"Layout"` (`520x460`) displayed and remains open until `Close` pressed or frame closed. |

## 6. External Calls & Error Trap (`on error goto no_coords`)

### 6.1 Runtime Calls

| Call | Source | Java Swing Runtime Mapping |
|---|---|---|
| `ui.can_display()` | `examples/ui/layout.bas:83` | `GbUiRuntime.canDisplay()` (parameterized as `boolean canDisplay` in `executeCheck`) |
| `ui.open(shapes)` | `examples/ui/layout.bas:88` | `shapes.open()` (check mode) / `shapes.showInteractive()` (interactive mode) |
| `shapes.read("heading")` | `examples/ui/layout.bas:95` | `shapes.readText("heading")` |
| `shapes.at("title" \| "a" \| "b" \| "d" \| "left")` | `examples/ui/layout.bas:96-111` | `shapes.at(partName)` → `GbCellPosition` or throws `GbUiException` |
| `ui.stop()` | `examples/ui/layout.bas:77,113,118` | `shapes.stop()` |
| `ui.run()` | `examples/ui/layout.bas:121` | Swing EDT event loop via `shapes.showInteractive()` |
| `contains(args, "check")` | `examples/ui/layout.bas:90` | `Arrays.asList(args).contains("check")` |

### 6.2 Error Trap Map

- **Trap installation:** `on error goto no_coords` (`examples/ui/layout.bas:110`).
- **Guarded call:** `at = shapes.at("left")` (`examples/ui/layout.bas:111`).
- **Normal (non-throwing) continuation (lines 112–114):**
  - `print "a button in a row answered " + string(at)`
  - `ui.stop()`
  - `return`
  - Mapped in Java to the `try` body after `GbCellPosition at = shapes.at("left");`.
- **Trap handler (`no_coords:`, lines 115–119):**
  - Catches `GbUiException ex`.
  - `print "a part in a \`row\` has no grid position: " + ex.getMessage()`.
  - `error.clear()` (implicit when exiting `catch` in Java).
  - `ui.stop()` (`shapes.stop()`).
  - `return`.

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs & Setup | Expected Outputs & Assertions |
|---|---|---|---|
| `TV-01` | `LAYOUT-R01`, `R02`, `R03`, `R04`, `R05`, `R08`, `R09`, `R10`, `R11`, `R12`, `R13`, `R14` | `executeCheck(true)` | Byte-exact match with `java/src/test/resources/goldens/ui/layout.check.out` (all 7 lines + trailing LF). |
| `TV-02` | `LAYOUT-R07` | `executeCheck(false)` | Byte-exact match with `java/src/test/resources/goldens/ui/layout.nodisplay.out` (2 lines + trailing LF). |
| `TV-03` | `LAYOUT-R01`, `R02`, `R05` | Build `shapes` window via `buildWindow()` | `shapes.name().equals("shapes")`, `shapes.title().equals("Layout")`, `shapes.readText("heading")` equals `"Four containers, and what each is for"`, buttons `left`/`middle`/`right`/`close` read `"Left"`, `"Middle"`, `"Right"`, `"Close"`. |
| `TV-04` | `LAYOUT-R03` | Build `shapes` window via `buildWindow()` | `shapes.read("one")` is `""`, `shapes.read("two")` is `""`, `shapes.read("three")` is `false`; `shapes.subject("nothing_in_particular")` returns `{one="", two="", three=false}`. |
| `TV-05` | `LAYOUT-R04`, `R10`, `R11`, `R12`, `R13` | Query `shapes.at(...)` for every `cells` part | `title == (0,0,2)`, `a == (1,1,1)`, `b == (1,3,1)`, `c == (2,1,1)`, `d == (2,3,1)`; `a.column() - 1 == 0`; `b.column() == d.column()`. |
| `TV-06` | `LAYOUT-R02`, `R05`, `R14` | Query `shapes.at("left")`, `shapes.at("middle")`, `shapes.at("right")`, `shapes.at("close")`, `shapes.at("heading")` | Every call throws `GbUiException` with exact message `"ui.at: \`<part>\` is not in a \`cells\` in window \`shapes\`"`. |
| `TV-07` | `LAYOUT-R06`, `R08` | Open `shapes` (`shapes.open()`), then `shapes.invokePress("close")` | Before press: `shapes.isOpen() == true && !shapes.isStopped()`. After press: `shapes.isStopped() == true && !shapes.isOpen()`. |
| `TV-08` | `LAYOUT-R07`, `R09`–`R15` | `LayoutDemoProgram.main(new String[]{"check"})` (with display or headless) | Prints exact `check` or `nodisplay` golden output to `System.out` matching `GbUiRuntime.canDisplay()`. |

## 8. Open Questions, Dead Code & Risks

- **Unreachable fallback (`DEAD` under static layout):** `examples/ui/layout.bas:112-114` (`print "a button in a row answered " + string(at)` / `ui.stop()` / `return`) can never execute as long as `button left` remains inside the box `row` (`examples/ui/layout.bas:33-39`), because `shapes.at("left")` always throws `GbUiException` and jumps to `no_coords:`. The `try` continuation is still preserved in Java for faithful control-flow translation.
- **Unbound buttons:** `left`, `middle`, and `right` (`examples/ui/layout.bas:34,36,38`) have no `on *.pressed` handlers; clicking them is a no-op.
- **Unprinted grid cell `c`:** `field c` (`examples/ui/layout.bas:64`) is placed at `(2,1,1)` in `cells` for visual symmetry with `d`, though `check` mode only prints `title`, `a`, `b`, and `d`. Tests verify `c` at `(2,1,1)` directly.
- **Quirk retention risk:** Line 105's hardcoded `"0,"` row prefix (`a's label is at:   0,0`) looks like a minor author slip in the original BASIC example (since `a` is in row 1). It is intentionally preserved verbatim so golden parity against `layout.check.out` stays 100% byte-exact.
