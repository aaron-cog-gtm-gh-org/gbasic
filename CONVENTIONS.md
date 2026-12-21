# Java 17 Swing Desktop UI Migration Conventions (`CONVENTIONS.md`)

## 1. Platform & Build

- **Java version:** Java 17 (`maven.compiler.release=17`)
- **UI Toolkit:** Standard JDK **Java Swing (`javax.swing.*`)** — zero native external UI dependencies; runs both interactively on X11 (`DISPLAY=:0`) and in automated offscreen/headless tests.
- **Build tool:** Maven 3.6.3+ in `java/` (`unset JDK_JAVA_OPTIONS && mvn -B test`)
- **Module layout:**
  - `java/pom.xml`
  - `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/` — shared Swing desktop UI & `BigDecimal` money runtime (`GbMoney`, `GbUiWindow`, `GbUiRuntime`, `GbUiException`, `GbCellPosition`, `GbFormBinding`, `GbTableBinding`)
  - `java/src/main/java/com/citi/cosmos/gbasic/ui/demos/` — migrated `examples/ui/*.bas` interactive desktop apps (Wave 0 & Wave 1)
  - `java/src/main/java/com/citi/cosmos/gbasic/ui/cookbook/` — migrated `examples/ui_cookbook/*.bas` recipes (Waves 2–5)
  - `java/src/main/java/com/citi/cosmos/gbasic/ui/bag/` — migrated `examples/bag/*.bas` apps (Wave 6)
  - `java/src/test/java/com/citi/cosmos/gbasic/ui/...` — JUnit 5 source-derived branch & golden-file tests
  - `docs/specs/<PROGRAM_ID>.md` — dense `file:line`-cited behavioral specs (`program-deep-doc`)
  - `docs/audit/<WAVE>_audit.md` — independent parity audit report (`parity-audit`)

## 2. Program → Class Naming & Dual Execution Modes

- Each Wave 0 program maps to `public final class <PascalCaseName>DemoProgram` in `com.citi.cosmos.gbasic.ui.demos`:
  - `examples/ui/customer.bas` → `CustomerDemoProgram`
  - `examples/ui/orders.bas` → `OrdersDemoProgram`
  - `examples/ui/layout.bas` → `LayoutDemoProgram`
  - `examples/ui/tabs.bas` → `TabsDemoProgram`
  - `examples/ui/theme.bas` → `ThemeDemoProgram`
- Every program class MUST expose:
  - `public String executeCheck(boolean canDisplay)` — executes the program with `args = ["check"]` using real Swing components and returns exact stdout matching `./gbasic examples/ui/<name>.bas check` (both when `canDisplay == true` and when `canDisplay == false`).
  - `public GbUiWindow openInteractive(PrintStream out)` — builds and displays the live interactive Swing `JFrame` window (`setVisible(true)`) wired with all handlers (button clicks, form Save/Cancel, table row selection, tab switching, Close button) so a user can operate it interactively on desktop.
  - `public static void main(String[] args)` — if `args` contains `"check"`, prints `executeCheck(GbUiRuntime.canDisplay())` to `System.out`; otherwise launches `openInteractive(System.out)` on the Swing EDT (or prints the exact no-display degradation message if `!GbUiRuntime.canDisplay()`).

## 3. Exact Money, Layout, Tabs, & Theme Semantics (Mandatory)

- **Never** use `double` or `float` for monetary values (`{USD}`, etc.). All money values use `GbMoney` (`BigDecimal` with currency minor-unit scale and `RoundingMode.HALF_EVEN`).
- `form to edit <subject>` / `form to show <subject>`:
  - `window.subject("<name>")` returns a **new** record map (preserving gBASIC value semantics: caller's original record is untouched).
  - Typed fields (`type: {USD}`, `check` boolean) fold back as `GbMoney` (type `"money"`) and `Boolean` (type `"boolean"`), never raw widget strings.
- `cells` grid layout:
  - A labelled `field` occupies **2 cells** (label at `col`, input at `col + 1`); `across: N` spans `N` columns.
  - `window.at("<name>")` returns `GbCellPosition(row, column, across)` for widgets inside `cells`, and throws `GbUiException` with the exact native gBASIC message for widgets not in a `cells` grid.
- `tabs`:
  - Named `JTabbedPane` supporting `count`, `index`, `movable` properties via `read(name, prop)` / `set(name, prop, val)`, firing `on <name>.changed` handlers when `index` changes.
- `theme` & `emphasis`:
  - `GbUiRuntime.theme(sheet)` / `GbUiRuntime.theme()` works with **no display** and persists across window opens; applies stylesheet rules (font size, bold group boxes, label colors, text field background, button padding) to Swing components.
  - Per-widget `emphasis` (`"none"`, `"outline"`, `"strong"`) applies only to that widget without leaking to neighbours.

## 4. Testing, Golden Parity & Commits

- Every Rule ID in `docs/specs/<PROGRAM_ID>.md` must have at least one JUnit 5 test derived from the Basic source and spec (never derived from Java output).
- Every Wave 0 program MUST include golden parity tests asserting exact stdout match against the native `./gbasic examples/ui/<name>.bas check` baseline (both display-available and no-display degradation paths) plus interactive handler unit tests (e.g., Save/Cancel, row selection, tab switch, Close).
- Keep changes strictly scoped to each program's files (spec, Java class, JUnit test) so parallel child PRs merge with zero conflicts.
- All git commits must be GPG-signed per enterprise environment instructions.
