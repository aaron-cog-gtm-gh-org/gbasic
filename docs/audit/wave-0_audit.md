# Wave 0 Parity Audit Report — Qt Desktop UI → Java 17 Swing

- **Repository:** `aaron-cog-gtm-gh-org/gbasic`
- **Audited Branch / Commit:** `origin/devin/1797870791-gbasic-qt-ui-migration` (`73c2624b`)
- **Audit Scope:** All 5 Wave 0 `examples/ui/*.bas` programs, `docs/specs/*.md`, `CONVENTIONS.md`, shared UI runtime (`java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/*.java`), and JUnit 5 test suites
- **Audit Date:** 2026-12-21
- **Verdict:** **PASS WITH GAPS** (10/10 golden parity checks and 45/45 JUnit tests PASS with 0 `HIGH` findings; 1 `MEDIUM` visual stylesheet-application defect in shared runtime, 2 `LOW` interactive/runtime gaps, 2 `LOW` spec naming discrepancies, and 3 `UNTESTED` live-`JFrame` interactive launches)

---

## 1. Completeness Check

| Wave 0 Program | Basic Source | Deep Spec | Java Implementation | JUnit 5 Test Suite | Native Goldens | Status |
|---|---|---|---|---|---|---|
| `customer` | `examples/ui/customer.bas` | `docs/specs/customer.md` | `CustomerDemoProgram.java` | `CustomerDemoProgramTest.java` (7 tests) | `customer.check.out`, `customer.nodisplay.out` | Complete |
| `orders` | `examples/ui/orders.bas` | `docs/specs/orders.md` | `OrdersDemoProgram.java` | `OrdersDemoProgramTest.java` (9 tests) | `orders.check.out`, `orders.nodisplay.out` | Complete |
| `layout` | `examples/ui/layout.bas` | `docs/specs/layout.md` | `LayoutDemoProgram.java` | `LayoutDemoProgramTest.java` (9 tests) | `layout.check.out`, `layout.nodisplay.out` | Complete |
| `tabs` | `examples/ui/tabs.bas` | `docs/specs/tabs.md` | `TabsDemoProgram.java` | `TabsDemoProgramTest.java` (7 tests) | `tabs.check.out`, `tabs.nodisplay.out` | Complete |
| `theme` | `examples/ui/theme.bas` | `docs/specs/theme.md` | `ThemeDemoProgram.java` | `ThemeDemoProgramTest.java` (8 tests) | `theme.check.out`, `theme.nodisplay.out` | Complete |
| Shared runtime | `ui.*` module | `CONVENTIONS.md` | `GbMoney`, `GbUiRuntime`, `GbUiWindow`, `GbUiException`, `GbCellPosition` | `GbUiRuntimeTest.java` (5 tests) | — | Complete (form/table bindings are inner classes of `GbUiWindow`) |

### Mandatory Invariant Checks

- **Zero `double`/`float` for money (`{USD}`):** Verified via ripgrep across `java/src/`. `GbMoney.java` uses `BigDecimal` with currency minor-unit scale (`USD` = 2) and `RoundingMode.HALF_EVEN`. The only `Float` in `java/src/` is `GbUiRuntime.java:86,101,142,144` for parsing CSS `font-size: 11pt` for AWT `Font.deriveFont(float)`.
- **Zero stubs / `TODO` / `FIXME` / `UnsupportedOperationException`:** Verified via ripgrep across `java/src/` (0 matches).
- **Immutability (`subject("cust")`):** `GbUiWindow.subject` (`GbUiWindow.java:649-669`) copies `orig` into a fresh `LinkedHashMap`, folds both `form to edit cust` blocks (`customer.bas:21-32`), preserves `GbMoney` (`"money"`) and `Boolean` (`"boolean"`), and returns `Collections.unmodifiableMap(folded)` without mutating the caller's map.
- **Exact error trap wording (`ui.at`):** `GbUiWindow.at` (`GbUiWindow.java:671-679`) throws `GbUiException("ui.at: `" + partName + "` is not in a `cells` in window `" + name + "`")`, matching `ui.at: \`left\` is not in a \`cells\` in window \`shapes\`` byte-for-byte.
- **Tab events (`page is now 2`):** `GbUiWindow.addTabPage` (`GbUiWindow.java:548-556`) suppresses events during page construction; `set("settings", "index", 2)` fires `on settings.changed` synchronously before returning, printing `page is now 2` before `after setting:     2`.
- **Theme persistence with no display:** `GbUiRuntime.theme(sheet)` (`GbUiRuntime.java:40-45`) stores `currentTheme` without requiring a display or open window and applies it on subsequent `window.open()`.
- **Emphasis isolation:** `GbUiWindow.addText` (`GbUiWindow.java:216-222`) sets `gb_emphasis` per component only; `GbUiRuntime.applyRecursive` (`GbUiRuntime.java:116-121`) skips overriding foreground color on labels with `"outline"` or `"strong"` emphasis.

---

## 2. Hands-On Verification Evidence

1. **Maven build & JUnit 5 suite:**
   - Command: `unset JDK_JAVA_OPTIONS && mvn -B test` (in `java/`)
   - Result: `BUILD SUCCESS` — **Tests run: 45, Failures: 0, Errors: 0, Skipped: 0**
     - `GbUiRuntimeTest`: 5/5 passed
     - `CustomerDemoProgramTest`: 7/7 passed
     - `OrdersDemoProgramTest`: 9/9 passed
     - `LayoutDemoProgramTest`: 9/9 passed
     - `TabsDemoProgramTest`: 7/7 passed
     - `ThemeDemoProgramTest`: 8/8 passed
2. **Direct CLI `main("check")` byte-for-byte golden diffs:**
   - Display-available command: `unset JDK_JAVA_OPTIONS && java -cp java/target/classes com.citi.cosmos.gbasic.ui.demos.<Class> check`
   - Headless command: `unset JDK_JAVA_OPTIONS && java -Djava.awt.headless=true -cp java/target/classes com.citi.cosmos.gbasic.ui.demos.<Class> check`
   - All 5 programs exited `0` with `0` bytes on `stderr` and matched both `*.check.out` and `*.nodisplay.out` byte-for-byte via `diff -u`.

---

## 3. Case Results Table

| Case ID | Source | Outcome | Diff & Basic `file:line` |
|---|---|---|---|
| `W0-CUST-CHECK` | Golden (`customer.check.out`) + CLI `CustomerDemoProgram check` | **PASS** | Byte-exact match (`examples/ui/customer.bas:69-102`) |
| `W0-CUST-NODISP` | Golden (`customer.nodisplay.out`) + headless CLI | **PASS** | Byte-exact match (`examples/ui/customer.bas:66-68`) |
| `W0-CUST-HANDLERS` | Spec (`CUSTOMER-R01`..`R08`, `TV-03`..`TV-07`) | **PASS** | Save default, Save edited + immutability + `HALF_EVEN`, Cancel, non-grid `at` refusal (`examples/ui/customer.bas:45-59`) |
| `W0-CUST-JFRAME` | Spec (`CUSTOMER-R06`, `openInteractive`) | **UNTESTED** | No JUnit test invokes `CustomerDemoProgram.openInteractive()` to verify live `JFrame` creation/disposal |
| `W0-ORD-CHECK` | Golden (`orders.check.out`) + CLI `OrdersDemoProgram check` | **PASS** | Byte-exact match (`examples/ui/orders.bas:59-88`) |
| `W0-ORD-NODISP` | Golden (`orders.nodisplay.out`) + headless CLI | **PASS** | Byte-exact match (`examples/ui/orders.bas:56-58`) |
| `W0-ORD-HANDLERS` | Spec (`ORDERS-R01`..`R12`, `ORDERS-V03`..`V09`) | **PASS** | Row 0/1/2 selection, `{USD}` `GbMoney`, unknown selection no-op, read-only table/fields, Close button (`examples/ui/orders.bas:41-52`) |
| `W0-ORD-JFRAME` | Spec (`ORDERS-R12`, `openInteractive`) | **UNTESTED** | No JUnit test invokes `OrdersDemoProgram.openInteractive()` to verify live `JFrame` creation/disposal |
| `W0-LAY-CHECK` | Golden (`layout.check.out`) + CLI `LayoutDemoProgram check` | **PASS** | Byte-exact match including literal `"0,"` quirk and `on error goto no_coords` message (`examples/ui/layout.bas:90-120`) |
| `W0-LAY-NODISP` | Golden (`layout.nodisplay.out`) + headless CLI | **PASS** | Byte-exact match (`examples/ui/layout.bas:83-87`) |
| `W0-LAY-HANDLERS` | Spec (`LAYOUT-R01`..`R15`, `TV-03`..`TV-09`) | **PASS** | Grid coords (`title`, `a`, `b`, `c`, `d`), 6 non-grid refusals, read-only form, Close button, live `JFrame` (`tv09`) (`examples/ui/layout.bas:24-79`) |
| `W0-TABS-CHECK` | Golden (`tabs.check.out`) + CLI `TabsDemoProgram check` | **PASS** | Byte-exact match including synchronous `page is now 2` (`examples/ui/tabs.bas:85-108`) |
| `W0-TABS-NODISP` | Golden (`tabs.nodisplay.out`) + headless CLI | **PASS** | Byte-exact match (`examples/ui/tabs.bas:80-84`) |
| `W0-TABS-HANDLERS` | Spec (`TABS-R01`..`R10`, `TV-03`..`TV-07`) | **PASS** | 4 pages, flat registry, `cells` in Appearance, `settings.changed` transitions, unknown property refusal, Close button (`tv06` exercises `openInteractive` when display available) (`examples/ui/tabs.bas:24-75`) |
| `W0-THEME-CHECK` | Golden (`theme.check.out`) + CLI `ThemeDemoProgram check` | **PASS** | Byte-exact match (`examples/ui/theme.bas:50-87`) |
| `W0-THEME-NODISP` | Golden (`theme.nodisplay.out`) + headless CLI | **PASS** | Byte-exact match (`examples/ui/theme.bas:50-73`) |
| `W0-THEME-HANDLERS` | Spec (`THEME-R01`..`R12`, `TV-03`..`TV-08`) | **PASS** | No-window persistence, emphasis isolation (`QLabel` `#2e3440` vs `special` accent), `QLineEdit` `#eceff4`, live `QPushButton` padding, Close button, form immutability (`examples/ui/theme.bas:22-89`) |
| `W0-THEME-GROUPBOX` | Spec (`THEME-R02`, `THEME-R06`, `docs/specs/theme.md:87`) | **FAIL** | `QGroupBox { font-weight: bold; }` is never applied to `group "Entries"` because `GbUiWindow.createGroup` wraps `TitledBorder` in a `CompoundBorder` (`examples/ui/theme.bas:32,56`) |
| `W0-THEME-JFRAME` | Spec (`THEME-R11`, `openInteractive`) | **UNTESTED** | No JUnit test invokes `ThemeDemoProgram.openInteractive()` to verify live `JFrame` creation/disposal |

---

## 4. Audit Findings by Severity

### HIGH
None.

### MEDIUM

1. **`QGroupBox { font-weight: bold; }` stylesheet rule is silently never applied to `createGroup` panels**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/GbUiRuntime.java:110-115` and `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/GbUiWindow.java:201-208`
   - **Basic:** `examples/ui/theme.bas:32,56` (`group "Entries"` + `"QGroupBox { font-weight: bold; }"`)
   - **Detail:** `GbUiWindow.createGroup` sets a `CompoundBorder` whose outside border is a `TitledBorder` (`BorderFactory.createCompoundBorder(BorderFactory.createTitledBorder(caption), ...)`). However, `GbUiRuntime.applyRecursive` checks `panel.getBorder() instanceof TitledBorder tb`, which is always `false` for `CompoundBorder`. As a result, `QGroupBox { font-weight: bold; }` never bolds any group box title in Swing. `ThemeDemoProgramTest.tv04` asserted `QLabel` color and `QLineEdit` background, but did not assert `TitledBorder` font weight.
   - **Recommended fix (for `program-convert`):** Unwrap `CompoundBorder` (`cb.getOutsideBorder() instanceof TitledBorder tb`) in `GbUiRuntime.applyRecursive`, and add an assertion in `ThemeDemoProgramTest.tv04` verifying the `"Entries"` `TitledBorder` title font is bold.

### LOW

1. **`GbUiWindow.applyEmphasis` does not reset visual styling when switching emphasis back to `"none"`**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/GbUiWindow.java:683-700`
   - **Basic:** `examples/ui/theme.bas:30` (declaration-time only; does not dynamically clear emphasis)
   - **Detail:** Calling `window.set(part, "emphasis", "none")` after `"outline"` or `"strong"` updates the `gb_emphasis` client property to `"none"` but leaves the accent border, foreground, background, and opaque flag in place. Not triggered by Wave 0 programs, but can affect later waves if emphasis is toggled dynamically.

2. **`tabs` `movable` property does not enable interactive mouse tab drag-reordering in Swing**
   - **Java:** `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/GbUiWindow.java:630-632`
   - **Basic:** `examples/ui/tabs.bas:91` (`prefs.set("settings", "movable", true)`)
   - **Detail:** `TabsBinding.movable` stores and returns the boolean state for exact `read`/`set` parity, but Swing's `JTabbedPane` does not support drag-reordering tabs natively without a custom drag listener. Already documented as a known Swing limitation in `docs/specs/tabs.md:150`.

3. **Live `JFrame` interactive launch (`openInteractive`) not covered by JUnit tests for 3 of 5 Wave 0 demos**
   - **Java:** `CustomerDemoProgramTest.java`, `OrdersDemoProgramTest.java`, `ThemeDemoProgramTest.java` (compare `LayoutDemoProgramTest.java:212-233` and `TabsDemoProgramTest.java:150-166`)
   - **Basic:** `examples/ui/customer.bas:103`, `examples/ui/orders.bas:89`, `examples/ui/theme.bas:88`
   - **Detail:** Interactive handlers are thoroughly tested via `buildWindow()`/`open()`, but `openInteractive(PrintStream)` itself is only exercised by JUnit in `LayoutDemoProgramTest.tv09` and `TabsDemoProgramTest.tv06`.

---

## 5. Spec Discrepancies

1. **`docs/specs/orders.md:125`:** Test vector `ORDERS-V03` references helper method `openWindowForTest()`, whereas `OrdersDemoProgram.java:82` defines `openHeadlessWindow()`. Behavior matches the spec.
2. **`docs/specs/theme.md:172`:** Test vector `TV-07` references `execute(false, false)`, whereas `ThemeDemoProgram.java:137` implements `executeNoDisplayInteractive()`. Behavior matches the spec.
3. **`CONVENTIONS.md:10`:** Lists `GbFormBinding` and `GbTableBinding` alongside the top-level runtime classes in `com.citi.cosmos.gbasic.ui.runtime`; in the implementation, form and table bindings are encapsulated as private inner classes (`FormFieldBinding`, `TableBinding`) inside `GbUiWindow.java:730-753`.

---

## 6. Test Quality & Tautology Audit

All 45 JUnit 5 tests across `GbUiRuntimeTest` and the 5 `*DemoProgramTest` classes were audited:
- **Zero tautological tests found:** Every test asserts concrete expected values derived from the Basic sources, specs, or native golden baselines (`*.check.out`, `*.nodisplay.out`).
- **No mocked-away core logic:** All tests instantiate real Swing components (`JTextField`, `JCheckBox`, `JTable`, `JTabbedPane`, `JTextArea`, `JLabel`, `JButton`) and real `GbMoney` (`BigDecimal`) values.
- **Gap noted above:** `ThemeDemoProgramTest.tv04` did not assert `TitledBorder` bold font weight, which allowed the `MEDIUM` `CompoundBorder`/`TitledBorder` bug in `GbUiRuntime.java:110` to slip past tests.
