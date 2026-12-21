# Behavioral Specification: `examples/ui/customer.bas`

## 1. Identity & Role

- **Program ID:** `customer`
- **Source Path:** `examples/ui/customer.bas` (105 lines)
- **Migration Wave:** Wave 0 (POC — 1 of 5 interactive `examples/ui/` desktop apps)
- **Target Java Class:** `com.citi.cosmos.gbasic.ui.demos.CustomerDemoProgram`
- **Target Test Class:** `com.citi.cosmos.gbasic.ui.demos.CustomerDemoProgramTest`
- **Domain:** Declarative desktop customer-editing form demonstrating two-block `form to edit` subject binding, currency-typed `{USD}` money fields, boolean checkboxes, `Save`/`Cancel` button handlers, headless/no-display degradation, and automated `check` mode.
- **Callers:** Standalone CLI program (`./gbasic examples/ui/customer.bas [check]`).
- **Callees / External Modules:** Zero `load` directives, zero `CALL`/`RUN` targets. Uses builtin gBASIC `ui` module verbs (`ui.can_display`, `ui.open`, `ui.run`, `ui.stop`), window instance verbs (`customer.read`, `customer.write`, `customer.subject`), and core builtins (`contains`, `string`, `type`, `print`).

---

## 2. Entry Contract

- **Entry Point:** `program main(args)` (`examples/ui/customer.bas:62-105`)
- **Parameters:**
  - `args` (`examples/ui/customer.bas:62`, read-only): Command-line argument array. Checked via `contains(args, "check")` at `examples/ui/customer.bas:86`.
    - When `args` contains `"check"`: executes automated verification path (`examples/ui/customer.bas:86-102`), prints 7 diagnostic lines, calls `ui.stop()`, and returns immediately without entering `ui.run()`.
    - When `args` does not contain `"check"`: opens the window and enters the blocking event loop `ui.run()` (`examples/ui/customer.bas:103`) until `Save` (`examples/ui/customer.bas:45-54`), `Cancel` (`examples/ui/customer.bas:56-59`), or window close terminates it.
- **Global State / Environment:**
  - Display availability queried via `ui.can_display()` (`examples/ui/customer.bas:66`). In native gBASIC/Qt, controlled by `DISPLAY` / `QT_QPA_PLATFORM` (e.g., `QT_QPA_PLATFORM=offscreen`). In Java Swing, `GbUiRuntime.canDisplay()` (`!GraphicsEnvironment.isHeadless()`), with `executeCheck(boolean canDisplay)` accepting an explicit flag for deterministic testing of both branches.
- **Exit Behavior:**
  - Normal exit (0) on all branches: no-display degradation (`examples/ui/customer.bas:66-68`), `check` mode (`examples/ui/customer.bas:86-101`), `Save` press (`examples/ui/customer.bas:53`), and `Cancel` press (`examples/ui/customer.bas:58`).
- **Golden Baselines:**
  - Display available + `check`: `java/src/test/resources/goldens/ui/customer.check.out` (7 lines)
  - Display unavailable: `java/src/test/resources/goldens/ui/customer.nodisplay.out` (2 lines)

---

## 3. Widgets, Forms & Record Layouts

### 3.1 Window & Layout Tree (`examples/ui/customer.bas:18-40`)

No explicit pixel coordinates (`Top`, `Left`, `Width`, `Height`) appear on any child widget; layout is purely declarative.

| Hierarchy Level | Declaration | Properties | Source Lines |
|---|---|---|---|
| Root Window | `window customer` | `title: "Customer"`, `width: 420` (height auto-computed) | `examples/ui/customer.bas:18,60` |
| Root Container | `column` | `margin: 12`, `spacing: 10` | `examples/ui/customer.bas:19,40` |
| Child 1 | `form to edit cust` | Editable form bound to subject `"cust"` | `examples/ui/customer.bas:21-25` |
| Child 1.1 | `field id` | `label: "Account"`, string text field | `examples/ui/customer.bas:22` |
| Child 1.2 | `field name` | `label: "Name"`, string text field | `examples/ui/customer.bas:23` |
| Child 1.3 | `field email` | `label: "Email"`, string text field | `examples/ui/customer.bas:24` |
| Child 2 | `group "Credit"` | Titled group box with caption `"Credit"` | `examples/ui/customer.bas:27,32` |
| Child 2.1 | `form to edit cust` | Second editable form bound to the **same** subject `"cust"` | `examples/ui/customer.bas:28-31` |
| Child 2.1.1 | `field limit` | `label: "Limit"`, `type: {USD}` (exact currency-typed money field) | `examples/ui/customer.bas:29` |
| Child 2.1.2 | `check hold` | `label: "On hold"`, boolean checkbox | `examples/ui/customer.bas:30` |
| Child 3 | `row` | Horizontal box layout | `examples/ui/customer.bas:34,38` |
| Child 3.1 | `stretch()` | Horizontal glue pushing buttons to the right edge | `examples/ui/customer.bas:35` |
| Child 3.2 | `button save` | `text: "Save"`, `default: true` (root pane default button) | `examples/ui/customer.bas:36` |
| Child 3.3 | `button cancel` | `text: "Cancel"` | `examples/ui/customer.bas:37` |

### 3.2 Subject Record Layout: `cust` (`examples/ui/customer.bas:78-80`)

| Field Name | Initial Value | gBASIC Type | Java Runtime Type | Bound Widget | Form Block | Source Line |
|---|---|---|---|---|---|---|
| `id` | `"A-1041"` | `string` | `String` | `field id` (`JTextField`) | Top form (`21-25`) | `examples/ui/customer.bas:78` |
| `name` | `"Ada Lovelace"` | `string` | `String` | `field name` (`JTextField`) | Top form (`21-25`) | `examples/ui/customer.bas:78` |
| `email` | `"ada@example.com"` | `string` | `String` | `field email` (`JTextField`) | Top form (`21-25`) | `examples/ui/customer.bas:79` |
| `limit` | `{USD}"2500.00"` | `money` (`USD`) | `GbMoney` (`BigDecimal`, scale 2, `HALF_EVEN`) | `field limit` (`JTextField`) | Credit group form (`28-31`) | `examples/ui/customer.bas:79` |
| `hold` | `false` | `boolean` | `Boolean` | `check hold` (`JCheckBox`) | Credit group form (`28-31`) | `examples/ui/customer.bas:80` |

### 3.3 Multi-Form Subject Binding Semantics

- Both `form to edit cust` blocks (`examples/ui/customer.bas:21-25` and `examples/ui/customer.bas:28-31`) bind to the same logical subject name `"cust"`.
- `customer.subject("cust")` (`examples/ui/customer.bas:46,93`) folds all 5 widgets from **both** form blocks into a single returned record map.
- Because gBASIC records have value semantics, `customer.subject("cust")` returns a **fresh** record and never mutates the caller's original `cust` map (`examples/ui/customer.bas:93,99`).

---

## 4. Precision & Quirk Notes

1. **Exact Money Semantics (`{USD}`):**
   - `limit` is initialized as `{USD}"2500.00"` (`examples/ui/customer.bas:79`) and bound with `type: {USD}` (`examples/ui/customer.bas:29`).
   - Display formatting (`customer.read("limit")` at `examples/ui/customer.bas:89` and `string(edited.limit)` at `examples/ui/customer.bas:51`) renders exact fixed-scale decimal digits `"2500.00"` (no currency symbol prefix, 2 minor digits for `USD`).
   - Folding via `customer.subject("cust")` parses the text field's digits back into a `GbMoney` (`BigDecimal` with `USD` scale 2 and `RoundingMode.HALF_EVEN`), so `type(back.limit)` and `type(edited.limit)` evaluate to `"money"`, never `"string"` (`examples/ui/customer.bas:51,95-98`).
   - Zero `double` or `float` arithmetic or storage is permitted.
2. **Boolean Display & Type Preservation:**
   - `customer.read("hold")` prints `"false"` (lowercase) in `check` mode (`examples/ui/customer.bas:90`, golden line 4).
   - `edited.hold` folded by `customer.subject("cust")` is a `boolean`, so `string(edited.hold)` is `"false"`/`"true"` and `type(edited.hold)` is `"boolean"` (`examples/ui/customer.bas:52`).
3. **Exact Column Alignment in Printed Output:**
   - `check` mode (`examples/ui/customer.bas:87-99`) pads label prefixes to 15 characters before the value:
     - `"id shows:      "` (6 spaces)
     - `"name shows:    "` (4 spaces)
     - `"limit shows:   "` (3 spaces)
     - `"hold shows:    "` (4 spaces)
     - `"folded name:   "` (3 spaces)
     - `"limit is a:    "` (4 spaces)
     - `"untouched:     "` (5 spaces)
   - `on save.pressed` (`examples/ui/customer.bas:47-52`) pads field names to 10 characters after `"  "`:
     - `"saving:"`
     - `"  account "` (1 space after `account`)
     - `"  name    "` (4 spaces after `name`)
     - `"  email   "` (3 spaces after `email`)
     - `"  limit   "` (3 spaces after `limit`)
     - `"  on hold "` (1 space after `on hold`)
4. **Value Semantics (Immutability of `cust`):**
   - `customer.write("name", "Grace Hopper")` (`examples/ui/customer.bas:92`) mutates only the `name` widget's text.
   - `back = customer.subject("cust")` (`examples/ui/customer.bas:93`) returns a new record where `back.name == "Grace Hopper"`, while `cust.name` remains `"Ada Lovelace"` (`examples/ui/customer.bas:99`).
5. **No `cells` Grid:**
   - `customer.bas` uses `column`, `form`, `group`, `row`, and `stretch` — no `cells` grid. Calling `at(...)` on any part would raise `GbUiException`.

---

## 5. Exhaustive Business Rules & Branches

Every executable line of `examples/ui/customer.bas` is mapped below.

| Rule ID | Source Lines | Trigger Condition | Calculation / State Mutation | Observable Output / Effect |
|---|---|---|---|---|
| `CUSTOMER-R01` | `examples/ui/customer.bas:66-68` | `not ui.can_display()` (headless / no display available) | None; window is never constructed or opened. | Prints exactly 2 lines:<br>`No display is available, so there is no window to open.`<br>`Set QT_QPA_PLATFORM=offscreen to render without one.`<br>Then exits `main`. |
| `CUSTOMER-R02` | `examples/ui/customer.bas:69,78-82` | `ui.can_display()` is `true` | Initializes `cust = { id: "A-1041", name: "Ada Lovelace", email: "ada@example.com", limit: {USD}"2500.00", hold: false }`. Constructs window `customer` (`title: "Customer"`, `width: 420`) with all 5 fields bound across two `form to edit cust` blocks (`18-40`) and calls `ui.open(customer)`. | Window `customer` is open with initial widget values: `id="A-1041"`, `name="Ada Lovelace"`, `email="ada@example.com"`, `limit="2500.00"`, `hold=false`; `save` is default button. |
| `CUSTOMER-R03` | `examples/ui/customer.bas:86-90` | `ui.can_display()` is `true` AND `contains(args, "check")` is `true` | Reads initial widget values via `customer.read("id")`, `customer.read("name")`, `customer.read("limit")`, `customer.read("hold")`. | Prints lines 1–4 of check output:<br>`id shows:      A-1041`<br>`name shows:    Ada Lovelace`<br>`limit shows:   2500.00`<br>`hold shows:    false` |
| `CUSTOMER-R04` | `examples/ui/customer.bas:92-99` | Continuation of `check` branch after `CUSTOMER-R03` | Calls `customer.write("name", "Grace Hopper")`, then `back = customer.subject("cust")`. Folds `name` as `"Grace Hopper"`, `limit` as `GbMoney("USD", "2500.00")` (`type == "money"`), `hold` as `Boolean.FALSE` (`type == "boolean"`), while leaving `cust.name == "Ada Lovelace"`. | Prints lines 5–7 of check output:<br>`folded name:   Grace Hopper`<br>`limit is a:    money`<br>`untouched:     Ada Lovelace` |
| `CUSTOMER-R05` | `examples/ui/customer.bas:100-101` | End of `check` branch | Calls `ui.stop()` and `return` (does **not** call `ui.run()`). | Window `customer` is stopped/closed (`isOpen() == false`, `isStopped() == true`); `main` returns cleanly. |
| `CUSTOMER-R06` | `examples/ui/customer.bas:102-103` | `ui.can_display()` is `true` AND `contains(args, "check")` is `false` | Calls `ui.run()` to enter interactive event loop. | Live interactive window `customer` remains open and responsive to `save.pressed` and `cancel.pressed` events until stopped. |
| `CUSTOMER-R07` | `examples/ui/customer.bas:45-54` | User presses `save` button (`on save.pressed`) | Calls `edited = customer.subject("cust")`, folding all 5 fields from both form blocks (including any user edits to `id`, `name`, `email`, `limit`, `hold`), then calls `ui.stop()`. Original `cust` remains untouched. | Prints 6 lines:<br>`saving:`<br>`  account <edited.id>`<br>`  name    <edited.name>`<br>`  email   <edited.email>`<br>`  limit   <string(edited.limit)> (<type(edited.limit)>)`<br>`  on hold <string(edited.hold)> (<type(edited.hold)>)`<br>Then stops/closes window `customer`. |
| `CUSTOMER-R08` | `examples/ui/customer.bas:56-59` | User presses `cancel` button (`on cancel.pressed`) | Does not read or fold `subject("cust")`; calls `ui.stop()`. | Prints 1 line:<br>`cancelled`<br>Then stops/closes window `customer`. |

### Line Coverage Audit

- Lines `1-17`: Comments and blank line (non-executable).
- Lines `18-40`: Declarative window/widget tree (`CUSTOMER-R02`).
- Lines `41-44`: Blank line and comments.
- Lines `45-54`: `on save.pressed` handler (`CUSTOMER-R07`).
- Line `55`: Blank line.
- Lines `56-59`: `on cancel.pressed` handler (`CUSTOMER-R08`).
- Line `60`: `end window` (plumbing).
- Line `61`: Blank line.
- Line `62`: `program main(args)` (entry plumbing).
- Lines `63-65`: Comments.
- Lines `66-68`: No-display branch (`CUSTOMER-R01`).
- Lines `69-82`: Display-available initialization & `ui.open` (`CUSTOMER-R02`).
- Lines `83-85`: Blank line and comments.
- Lines `86-90`: `check` initial widget reads (`CUSTOMER-R03`).
- Lines `91-99`: `check` programmatic write, subject fold, type check, immutability check (`CUSTOMER-R04`).
- Lines `100-102`: `check` stop & return (`CUSTOMER-R05`).
- Line `103`: Interactive event loop `ui.run()` (`CUSTOMER-R06`).
- Lines `104-105`: `end if` / `end program` (plumbing).

**100% of executable lines accounted for. Zero dead code.**

---

## 6. Event Handlers & Error Propagation

### 6.1 Event Handlers

| Handler | Widget | Trigger | Actions | Side Effects |
|---|---|---|---|---|
| `on save.pressed` (`examples/ui/customer.bas:45-54`) | `button save` (`default: true`) | Click or Enter key (default button) | `edited = customer.subject("cust")` → prints 6-line saving summary → `ui.stop()` | Closes window; `cust` unchanged |
| `on cancel.pressed` (`examples/ui/customer.bas:56-59`) | `button cancel` | Click | Prints `"cancelled"` → `ui.stop()` | Closes window; `cust` unchanged |

### 6.2 Error Propagation

- No explicit `try`/`catch` or `ERR=` traps exist in `examples/ui/customer.bas`.
- Display absence is handled proactively without raising via `if not ui.can_display()` (`examples/ui/customer.bas:66`).
- Invalid money text entered into `field limit` before pressing `Save` will cause `GbMoney.of("USD", text)` inside `window.subject("cust")` to throw `NumberFormatException` (analogous to gBASIC's money parse error on fold).
- Calling `window.at(...)` on any widget in `customer` raises `GbUiException` because none are inside a `cells` grid.

---

## 7. Test-Vector Seed Table

| Vector ID | Rules Covered | Inputs / Actions | Expected Outputs & State |
|---|---|---|---|
| `TV-01` | `CUSTOMER-R01` | `executeCheck(false)` (no display) | Stdout matches `java/src/test/resources/goldens/ui/customer.nodisplay.out` byte-for-byte:<br>`No display is available, so there is no window to open.\nSet QT_QPA_PLATFORM=offscreen to render without one.\n` |
| `TV-02` | `CUSTOMER-R02`, `CUSTOMER-R03`, `CUSTOMER-R04`, `CUSTOMER-R05` | `executeCheck(true)` (display available, `check` mode) | Stdout matches `java/src/test/resources/goldens/ui/customer.check.out` byte-for-byte (7 lines: `id shows:      A-1041` through `untouched:     Ada Lovelace`). |
| `TV-03` | `CUSTOMER-R02`, `CUSTOMER-R07` | Build window with default `cust`, invoke `save` button without editing | Stdout is:<br>`saving:\n  account A-1041\n  name    Ada Lovelace\n  email   ada@example.com\n  limit   2500.00 (money)\n  on hold false (boolean)\n`<br>Window is stopped (`isStopped() == true`, `isOpen() == false`). |
| `TV-04` | `CUSTOMER-R02`, `CUSTOMER-R04`, `CUSTOMER-R07` | Build window with default `cust`, edit `id="B-2099"`, `name="Grace Hopper"`, `email="grace@example.com"`, `limit="4125.50"`, `hold=true`, invoke `save` | Stdout is:<br>`saving:\n  account B-2099\n  name    Grace Hopper\n  email   grace@example.com\n  limit   4125.50 (money)\n  on hold true (boolean)\n`<br>Folded `limit` is `GbMoney("USD", 4125.50)` (`BigDecimal`, scale 2); original `cust` record still has `id="A-1041"`, `name="Ada Lovelace"`, `limit=2500.00`, `hold=false`; window is stopped. |
| `TV-05` | `CUSTOMER-R02`, `CUSTOMER-R07` | Edit `limit` to `"1000.005"` (half-even boundary) and invoke `save` | `GbMoney` rounds half-even to `"1000.00"` (`money`), verifying exact `BigDecimal` `HALF_EVEN` scale-2 money semantics. |
| `TV-06` | `CUSTOMER-R02`, `CUSTOMER-R08` | Build window with default `cust`, edit `name="Ignored Edit"`, invoke `cancel` | Stdout is exactly `cancelled\n`. Window is stopped (`isStopped() == true`). Original `cust` record untouched. |
| `TV-07` | `CUSTOMER-R02`, `CUSTOMER-R06` | Verify window structure: title `"Customer"`, all 5 fields (`id`, `name`, `email`, `limit`, `hold`) and 2 buttons (`save`, `cancel`) registered; `window.isOpen() == true` after `open()` prior to `stop()`. | Window metadata and widget values match `examples/ui/customer.bas:18-40`; `save` text is `"Save"`, `cancel` text is `"Cancel"`. |

---

## 8. Open Questions, Dead Code & Risks

- **Dead Code:** None. All 105 lines are either comments, blank lines, declarative UI structure, or reachable executable statements.
- **Open Questions:** None. All widget names, labels, types, initial values, handler outputs, and golden files are fully specified in `examples/ui/customer.bas` and the committed native goldens.
- **Risks & Mitigations:**
  - *Headless CI environments:* `openInteractive(PrintStream)` creates a real `JFrame` (`showInteractive()`), which requires a non-headless display (`DISPLAY=:0`). Automated JUnit tests should test handlers via `buildWindow(Map<String, Object>, PrintStream)` (which calls `window.open()` without creating a `JFrame`), keeping tests 100% headless-safe while `openInteractive(PrintStream)` exercises the real `JFrame` on desktop.
  - *Money parsing edge cases:* `GbMoney.of("USD", text)` strips optional `$` / `USD` prefixes and commas, and enforces exact `BigDecimal` scale 2 with `RoundingMode.HALF_EVEN`.
