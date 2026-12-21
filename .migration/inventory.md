# Qt Desktop UI Migration Inventory (`aaron-cog-gtm-gh-org/gbasic`)

Generated mechanically from `.migration/call_graph.json` following `basic-cosmos-migration:codebase-inventory`.

## 1. 100% Coverage Arithmetic

- **Total BASIC files in repository:** `1,952`
- **Total Qt desktop UI programs (`ui.*`):** **`43`**
  - `examples/ui/*.bas`: **14** interactive desktop apps (every one supports interactive `ui.run()` and automated `check` mode)
  - `examples/ui_cookbook/*.bas`: **27** cookbook recipes (every one has a committed `.out` golden file)
  - `examples/bag/*.bas` (UI apps): **2** desktop applications (`editor.bas`, `gui.bas`)
- **Reconciliation:** `14 + 27 + 2 = 43` (100% accounted for; `0` binary files, `0` unresolved dynamic `CALL`/`RUN` targets, `0` `load` directives across all 43 files).
- **Non-UI false-positive exclusions verified:** `stdlib/llm.bas` (comment mention of `ui.run()`) and `stdlib/web.bas` (`swagger-ui.css` string literal).

## 2. Shared UI Runtime Choke Points (Port Once in Wave 0)

Every wave depends on the shared Java 17 Swing + `BigDecimal` runtime under `java/src/main/java/com/citi/cosmos/gbasic/ui/runtime/`:
- `GbMoney` (`BigDecimal`-backed exact currency value with `RoundingMode.HALF_EVEN`, zero `double`/`float` money math).
- `GbUiWindow` (Swing `JFrame` + declarative widget registry: `column`, `row`, `stretch`, `group`, `cells` grid with `across:` cell-coordinate tracking, `form` record binding, `table` master-detail view, `tabs`/`tab` tabbed pane, `field`, `button`, `text`, `check`, `memo`, `emphasis` styling).
- `GbUiRuntime` (`canDisplay()`, `open()`, `run()`, `stop()`, `theme()`/`theme(sheet)`, headless-safe `check` mode + live interactive Swing desktop mode).

## 3. Leaf-First Migration Wave Schedule (`Wave 0..6`, 43 Programs)

| Wave | Scope | Count | Programs |
|---|---|---:|---|
| **Wave 0 (POC)** | 5 interactive `examples/ui/` desktop apps (selected at STOP 1) | 5 | `examples/ui/customer.bas`, `examples/ui/orders.bas`, `examples/ui/layout.bas`, `examples/ui/tabs.bas`, `examples/ui/theme.bas` |
| **Wave 1** | Remaining 9 interactive `examples/ui/` desktop apps | 9 | `properties.bas`, `clock.bas`, `menus.bas`, `editor.bas`, `invoice.bas`, `shell.bas`, `dialogs.bas`, `browser.bas`, `notes.bas` |
| **Wave 2** | `examples/ui_cookbook/` recipes `01`–`07` | 7 | `01_first_window.bas` .. `07_choosing.bas` |
| **Wave 3** | `examples/ui_cookbook/` recipes `08`–`14` | 7 | `08_keeping_current.bas` .. `14_asking_first.bas` |
| **Wave 4** | `examples/ui_cookbook/` recipes `15`–`21` | 7 | `15_choosing_a_file.bas` .. `21_icons.bas` |
| **Wave 5** | `examples/ui_cookbook/` recipes `22`–`27` | 6 | `22_a_big_result.bas` .. `27_a_window_that_tests_itself.bas` |
| **Wave 6** | Full BAG desktop applications (`examples/bag/*.bas`) | 2 | `examples/bag/editor.bas`, `examples/bag/gui.bas` |
| **Total** | **All Qt desktop UI programs** | **43** | `5 + 9 + 7 + 7 + 7 + 6 + 2 = 43` (100%) |
