# Program Specification: `orders` (`examples/ui/orders.bas`)

## 1. Identity & Role

- **Program name:** `orders`
- **Source path:** `examples/ui/orders.bas` (91 lines)
- **Migration wave:** Wave 0 (POC — interactive desktop UI demos)
- **Target Java class:** `com.citi.cosmos.gbasic.ui.demos.OrdersDemoProgram`
- **Target test class:** `com.citi.cosmos.gbasic.ui.demos.OrdersDemoProgramTest`
- **Domain:** Master-detail business order viewer — a read-only (`to show`) order list `table` (`lines_view`) feeding a read-only (`to show`) detail `form` (`chosen`) inside a titled `group` (`"The order"`).
- **Callers:** Invoked directly as a standalone CLI/desktop program (`./gbasic examples/ui/orders.bas [check]`). No other `.bas` program calls or loads `orders.bas`.
- **Callees / external modules:**
  - Builtin `ui` module: `ui.can_display()`, `ui.open(orders)`, `ui.run()`, `ui.stop()`
  - Window instance methods on `orders`: `orders.select(table, row)`, `orders.selected(table)`, `orders.cell(table, row, field)`, `orders.heading(table, fieldOrIndex)`, `orders.write(part, value)`
  - Builtin functions: `is_unknown(val)`, `contains(args, item)`, `len(list)`, `string(val)`
  - `load` directives: none (`0`).

## 2. Entry Contract

| Entry Point | Parameters | Mutability | Return / Observable Behavior | Source Lines |
|---|---|---|---|---|
| `program main(args)` | `args` (list of CLI strings) | Read-only | Inspects `ui.can_display()`; if false, prints 2-line no-display message and exits. If true, populates `lines` & `chosen`, opens `orders`, selects row `0`, then either runs `"check"` verification (printing 7 lines, calling `ui.stop()`, and returning) or enters interactive `ui.run()`. | `examples/ui/orders.bas:55-91` |

- **Java dual-mode contract (`CONVENTIONS.md` §2):**
  - `executeCheck(boolean canDisplay)` — executes `main(["check"])` with display availability controlled by `canDisplay`; returns exact stdout string matching `orders.check.out` (`canDisplay == true`) or `orders.nodisplay.out` (`canDisplay == false`).
  - `openInteractive(PrintStream out)` — builds `orders` window with `lines` and empty `chosen`, opens it interactively (`showInteractive()`), selects row `0` (triggering `lines_view.chosen`), and returns the live `GbUiWindow`.
  - `main(String[] args)` — if `args` contains `"check"`, prints `executeCheck(GbUiRuntime.canDisplay())`; otherwise if `!GbUiRuntime.canDisplay()`, prints the exact 2-line no-display message, else launches `openInteractive(System.out)` on the Swing EDT.
- **Global state / `STBL()` / files:** None. All state is in-memory (`lines` list, `chosen` record, `orders` window).

## 3. Widgets, Table & Form Layouts

### 3.1 Window & Container Hierarchy (`examples/ui/orders.bas:14-35`)

| Level | Declaration | Name / Caption | Attributes | Source Lines |
|---|---|---|---|---|
| 0 | `window orders` | `orders` / `"Orders"` | `width: 560`, `height: 380` | `examples/ui/orders.bas:14,53` |
| 1 | `column` | — | `margin: 10`, `spacing: 10` | `examples/ui/orders.bas:15,35` |
| 2 | `table lines_view to show lines` | `lines_view` | Read-only (`to show`), single-selection, bound to `lines` | `examples/ui/orders.bas:17-21` |
| 2 | `group "The order"` | `"The order"` | Titled border container | `examples/ui/orders.bas:23,28` |
| 3 | `form to show chosen` | subject `chosen` | Read-only (`to show`, fields non-editable), bound to `chosen` | `examples/ui/orders.bas:24-27` |
| 2 | `row` | — | Horizontal bar | `examples/ui/orders.bas:30,33` |
| 3 | `stretch()` | — | Horizontal glue pushing `done` to the right | `examples/ui/orders.bas:31` |
| 3 | `button done` | `done` / `"Close"` | Non-default push button | `examples/ui/orders.bas:32` |

### 3.2 Table Columns (`lines_view`, `examples/ui/orders.bas:17-21`)

| Col Index | Field Name | Label (Heading) | Type | Editable | Source Line |
|---:|---|---|---|---|---|
| 0 | `placed` | `"Date"` | `string` (ISO date text) | `false` | `examples/ui/orders.bas:18` |
| 1 | `who` | `"Customer"` | `string` | `false` | `examples/ui/orders.bas:19` |
| 2 | `total` | `"Total"` | `money` (`{USD}`, scale 2) | `false` | `examples/ui/orders.bas:20` |

### 3.3 Detail Form Fields (`form to show chosen`, `examples/ui/orders.bas:24-27`)

| Field Name | Label | Type | Editable | Initial Value (from `chosen = {}`) | Source Line |
|---|---|---|---|---|---|
| `who` | `"Customer"` | `string` | `false` | `""` (missing key in `{}`) | `examples/ui/orders.bas:25` |
| `total` | `"Total"` | `money` (`{USD}`, scale 2) | `false` | `""` (missing key in `{}`) | `examples/ui/orders.bas:26` |

### 3.4 Seed Data (`lines` & `chosen`, `examples/ui/orders.bas:60-66`)

| Row Index | `placed` | `who` | `total` (`{USD}`) | Formatted `total` | Source Line |
|---:|---|---|---|---|---|
| 0 | `"2026-01-04"` | `"Ada Lovelace"` | `GbMoney.of("USD", "120.50")` | `"120.50"` | `examples/ui/orders.bas:60` |
| 1 | `"2026-01-09"` | `"Grace Hopper"` | `GbMoney.of("USD", "88.00")` | `"88.00"` | `examples/ui/orders.bas:61` |
| 2 | `"2026-02-02"` | `"Alan Turing"` | `GbMoney.of("USD", "1500.00")` | `"1500.00"` | `examples/ui/orders.bas:62` |

- `chosen = {}` (`examples/ui/orders.bas:66`): empty map; fields absent from `chosen` render as `""` until `orders.select("lines_view", 0)` triggers `on lines_view.chosen`.

## 4. Precision, Date & Quirk Notes

- **Exact `{USD}` Money Semantics (`examples/ui/orders.bas:20,26,60-62`):**
  - All `total` values are currency-typed `{USD}` money literals (`"120.50"`, `"88.00"`, `"1500.00"`).
  - In Java, these MUST be represented with `GbMoney.of("USD", ...)` (`BigDecimal` with currency minor-unit scale `2` and `RoundingMode.HALF_EVEN`), never `double` or `float`.
  - Formatting via `GbMoney.format()` / `GbUiRuntime.formatValue()` produces plain decimal strings with 2 fractional digits and no currency symbol or thousands separator (`"120.50"`, `"88.00"`, `"1500.00"`).
- **Date Field Representation (`examples/ui/orders.bas:18,60-62`):**
  - `placed` is declared as a plain untyped field holding ISO-8601 string literals (`"2026-01-04"`, `"2026-01-09"`, `"2026-02-02"`). No `JUL()`/`DATE()` conversion occurs.
- **0-Based Indexing (`examples/ui/orders.bas:44,71,76,82,83,85`):**
  - gBASIC list indices, table row indices (`orders.select`, `orders.selected`, `orders.cell`), and table column indices (`orders.heading("lines_view", 1)`) are all **0-based**.
  - Column 1 of `lines_view` is `who` (`"Customer"`), matching `orders.heading("lines_view", "who")`.
- **Read-Only Table Is Still Selectable (`examples/ui/orders.bas:17,37-40`):**
  - `table lines_view to show lines` disables cell editing (`isCellEditable == false`) while keeping single-row selection enabled (`ListSelectionModel.SINGLE_SELECTION`).
- **Programmatic `select()` Fires `on lines_view.chosen` (`examples/ui/orders.bas:41-48,71,83`):**
  - Calling `orders.select("lines_view", 0)` immediately after `ui.open(orders)` fires `on lines_view.chosen`, populating the detail form before the user clicks anything.
  - Calling `orders.select("lines_view", 2)` in `check` mode likewise fires `on lines_view.chosen`, updating `"who"` to `"Alan Turing"` and `"total"` to `"1500.00"`.
- **Empty Subject Map Initial State (`examples/ui/orders.bas:63-66`):**
  - Binding `form to show chosen` to `{}` is valid and produces empty string `""` in both `who` and `total` fields prior to row selection.
- **Exact Output Alignment (`examples/ui/orders.bas:74-85`):**
  - Each of the 7 `check`-mode output lines pads its label to 15 characters before the value (`"rows:          "`, `"chosen row:    "`, `"its customer:  "`, `"its heading:   "`, `"by position:   "`, `"after select:  "`, `"that customer: "`).

## 5. Exhaustive Business Rules & Branches

| Rule ID | Lines | Trigger | Calculation / Mutation | Observable Output |
|---|---|---|---|---|
| `ORDERS-R01` | `examples/ui/orders.bas:14-35,53` | Window declaration `orders` constructed | Creates `GbUiWindow("orders", "Orders", 560, 380)` with root `column(margin=10, spacing=10)` containing: (1) read-only `table lines_view` (`placed`/`"Date"`, `who`/`"Customer"`, `total`/`"Total"` `{USD}`), (2) `group "The order"` wrapping read-only `form to show chosen` (`who`/`"Customer"`, `total`/`"Total"` `{USD}`), (3) `row` with leading `stretch()` and `button done` (`"Close"`, non-default). | Window title `"Orders"`, size `560x380`, 3 table columns, 2 read-only form fields, 1 `"Close"` button. |
| `ORDERS-R02` | `examples/ui/orders.bas:56-58` | `not ui.can_display()` (`canDisplay == false`) | Skips window creation, data loading, and event loop. | Prints exactly 2 lines: `"No display is available, so there is no window to open.\nSet QT_QPA_PLATFORM=offscreen to render without one.\n"` (matches `orders.nodisplay.out`). |
| `ORDERS-R03` | `examples/ui/orders.bas:59-66` | `ui.can_display()` is true (`canDisplay == true`) | Initializes `lines` with 3 exact-money `{USD}` order records (`Ada Lovelace` `120.50`, `Grace Hopper` `88.00`, `Alan Turing` `1500.00`) and `chosen = {}`. | `len(lines) == 3`; `total` values are `GbMoney` (`"USD"`, scale 2); form fields start blank before selection. |
| `ORDERS-R04` | `examples/ui/orders.bas:68-71` | Window opened (`ui.open(orders)`) then `orders.select("lines_view", 0)` | Opens window and programmatically selects row `0`, firing `on lines_view.chosen`. | `orders.selected("lines_view") == 0`; detail form shows `who = "Ada Lovelace"`, `total = "120.50"`. |
| `ORDERS-R05` | `examples/ui/orders.bas:41-48` | `on lines_view.chosen` fired when `orders.selected("lines_view")` is not `unknown` (`at != null`) | Looks up `row = lines[at]`; writes `row.who` to part `"who"` and `row.total` to part `"total"`. | Detail form `"who"` equals `lines[at].who` and `"total"` equals `GbUiRuntime.formatValue(lines[at].total)`. |
| `ORDERS-R06` | `examples/ui/orders.bas:42-47` | `on lines_view.chosen` invoked when `orders.selected("lines_view")` is `unknown` (`at == null`) | Guard `if not is_unknown(at)` evaluates to false; body skipped. | No exception; detail form fields `"who"` and `"total"` remain unchanged. |
| `ORDERS-R07` | `examples/ui/orders.bas:50-52` | `on done.pressed` (user clicks `"Close"` or `invokePress("done")`) | Calls `ui.stop()` on window `orders`. | Window transitions to stopped/closed (`isStopped() == true`, `isOpen() == false`). |
| `ORDERS-R08` | `examples/ui/orders.bas:73-76` | `contains(args, "check")` is true (initial inspection) | Queries `len(lines)`, `orders.selected("lines_view")`, and `orders.cell("lines_view", 0, "who")`. | Prints lines 1–3: `rows:          3`, `chosen row:    0`, `its customer:  Ada Lovelace`. |
| `ORDERS-R09` | `examples/ui/orders.bas:81-82` | `contains(args, "check")` is true (heading inspection) | Queries `orders.heading("lines_view", "who")` (by field name) and `orders.heading("lines_view", 1)` (by 0-based column index). | Prints lines 4–5: `its heading:   Customer`, `by position:   Customer`. |
| `ORDERS-R10` | `examples/ui/orders.bas:83-85` | `contains(args, "check")` is true (row 2 re-selection) | Calls `orders.select("lines_view", 2)` (firing `on lines_view.chosen`), then queries `orders.selected("lines_view")` and `orders.cell("lines_view", 2, "who")`. | Prints lines 6–7: `after select:  2`, `that customer: Alan Turing`; detail form updates to `who = "Alan Turing"`, `total = "1500.00"`. |
| `ORDERS-R11` | `examples/ui/orders.bas:86-87` | End of `check` branch | Calls `ui.stop()` and returns without entering `ui.run()`. | Window is stopped; stdout matches `orders.check.out` byte-for-byte. |
| `ORDERS-R12` | `examples/ui/orders.bas:73,89` | `contains(args, "check")` is false (interactive mode) | Does not print `check` output; leaves window open with row `0` selected and enters `ui.run()` interactive loop. | Live Swing `JFrame` (`"Orders"`, `560x380`) remains open until `"Close"` is pressed or frame is closed. |

*Line coverage audit:* Lines `1-12`, `37-40`, `63-65`, `69-70`, `77-80` are comments; lines `13,16,22,29,34,36,49,54` are blank; all executable lines (`14-15`, `17-21`, `23-28`, `30-33`, `35`, `41-48`, `50-53`, `55-62`, `66`, `68`, `71`, `73-76`, `81-91`) are mapped to `ORDERS-R01` through `ORDERS-R12`. Zero `DEAD` lines.

## 6. Event Handlers & Error Propagation

| Handler / Operation | Trigger | Action | Error / Boundary Behavior | Source Lines |
|---|---|---|---|---|
| `on lines_view.chosen` | Table selection changes (user click or `orders.select("lines_view", idx)`) | Reads `at = orders.selected("lines_view")`; if not unknown, writes `lines[at].who` to `"who"` and `lines[at].total` to `"total"`. | Unknown (`null`) selection is safely ignored via `if not is_unknown(at)`. | `examples/ui/orders.bas:41-48` |
| `on done.pressed` | `"Close"` button pressed | Calls `ui.stop()` | Idempotent close/dispose via `GbUiWindow.stop()`. | `examples/ui/orders.bas:50-52` |
| `orders.select("lines_view", idx)` | Out-of-bounds row index (`idx < 0` or `idx >= 3`) | Raises `GbUiException` (`ui.select: row <idx> out of range for \`lines_view\``) | Propagates unchecked `GbUiException` (no `ERR=` trap in `orders.bas`). | `examples/ui/orders.bas:71,83` |
| `orders.heading("lines_view", col)` | Unknown field name or out-of-range column index | Raises `GbUiException` | Propagates unchecked `GbUiException`. | `examples/ui/orders.bas:81-82` |

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs / Preconditions | Expected Outputs & State Mutations |
|---|---|---|---|
| `ORDERS-V01` | `ORDERS-R02` | `executeCheck(false)` (`canDisplay = false`) | Stdout equals `orders.nodisplay.out` byte-for-byte (2 lines). |
| `ORDERS-V02` | `ORDERS-R01`, `ORDERS-R03`, `ORDERS-R04`, `ORDERS-R05`, `ORDERS-R08`, `ORDERS-R09`, `ORDERS-R10`, `ORDERS-R11` | `executeCheck(true)` (`canDisplay = true`, `args = ["check"]`) | Stdout equals `orders.check.out` byte-for-byte (7 lines). |
| `ORDERS-V03` | `ORDERS-R01`, `ORDERS-R03`, `ORDERS-R04`, `ORDERS-R05` | Build window (`openWindowForTest()`), inspect initial state after row `0` select | `selected("lines_view") == 0`; `readText("who") == "Ada Lovelace"`; `readText("total") == "120.50"`; `subject("chosen").get("total")` is `GbMoney.of("USD", "120.50")` (`typeOf == "money"`). |
| `ORDERS-V04` | `ORDERS-R05` | Select row `1` (`Grace Hopper`), then row `2` (`Alan Turing`), then row `0` (`Ada Lovelace`) | Detail form updates each time: (`"Grace Hopper"`, `"88.00"`), (`"Alan Turing"`, `"1500.00"`), (`"Ada Lovelace"`, `"120.50"`). |
| `ORDERS-V05` | `ORDERS-R06` | Clear table selection (`clearSelection()`) and trigger `onChosen` handler directly | No exception; `"who"` and `"total"` remain unchanged. |
| `ORDERS-V06` | `ORDERS-R01`, `ORDERS-R09` | Query table headings by field name (`"placed"`, `"who"`, `"total"`) and by position (`0`, `1`, `2`) and verify cells across all 3 rows | Headings `"Date"`, `"Customer"`, `"Total"`; cells match seed table (`"2026-01-04"`, `"Ada Lovelace"`, `"120.50"`, etc.); table and form fields are non-editable (`to show`). |
| `ORDERS-V07` | `ORDERS-R07`, `ORDERS-R12` | Open window in interactive/non-check state, verify `isOpen() == true`, then invoke `"done"` (`Close` button) | `isStopped() == true`, `isOpen() == false`. |
| `ORDERS-V08` | Error propagation | Call `select("lines_view", 3)` or `heading("lines_view", 9)` | Throws `GbUiException`. |

## 8. Open Questions, Dead Code & Risks

- **Dead code:** None. Every executable line of `examples/ui/orders.bas` is reachable.
- **Unresolved dynamic calls:** None.
- **Headless CI vs. desktop display:** `GbUiWindow.open()` works without an X11 display so `executeCheck(true)` and unit tests run in headless environments; `openInteractive(PrintStream)` calls `showInteractive()` which requires a display (or `GraphicsEnvironment.isHeadless() == false`).
- **Detail form `chosen` subject folding:** When `chosen` starts empty (`{}`) and before any row is selected, `total` text is `""`. Once row `0` is selected via `orders.select("lines_view", 0)`, `total` holds `"120.50"`, so `window.subject("chosen")` folds `total` back as `GbMoney.of("USD", "120.50")`.
