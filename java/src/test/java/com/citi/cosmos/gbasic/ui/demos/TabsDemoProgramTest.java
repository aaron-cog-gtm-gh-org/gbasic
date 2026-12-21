package com.citi.cosmos.gbasic.ui.demos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.ui.runtime.GbCellPosition;
import com.citi.cosmos.gbasic.ui.runtime.GbUiException;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * Source-derived JUnit 5 parity and branch tests for {@link TabsDemoProgram},
 * covering every Rule ID ({@code TABS-R01}..{@code TABS-R10}) and Test Vector
 * ({@code TV-01}..{@code TV-07}) in {@code docs/specs/tabs.md}.
 */
class TabsDemoProgramTest {

    private final TabsDemoProgram program = new TabsDemoProgram();

    private static String loadGolden(String resourcePath) throws IOException {
        try (InputStream in = TabsDemoProgramTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing golden resource: " + resourcePath);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * TV-01 — Covers TABS-R01, TABS-R02, TABS-R04, TABS-R05, TABS-R06, TABS-R07, TABS-R08.
     * Source: examples/ui/tabs.bas:24-75, 77-108.
     */
    @Test
    void tv01_checkModeMatchesNativeGoldenByteForByte() throws IOException {
        String expected = loadGolden("/goldens/ui/tabs.check.out");
        String actual = program.executeCheck(true);
        assertEquals(expected, actual);
    }

    /**
     * TV-02 — Covers TABS-R03 (no-display degradation path).
     * Source: examples/ui/tabs.bas:80-84.
     */
    @Test
    void tv02_noDisplayModeMatchesNativeGoldenByteForByte() throws IOException {
        String expected = loadGolden("/goldens/ui/tabs.nodisplay.out");
        String actual = program.executeCheck(false);
        assertEquals(expected, actual);
    }

    /**
     * TV-03 — Covers TABS-R01, TABS-R02 (window structure, 4 tab pages, flat registry,
     * initial widget values, table columns & backing records, no spurious changed event).
     * Source: examples/ui/tabs.bas:24-65, 78-79.
     */
    @Test
    void tv03_windowStructurePagesWidgetsAndFoldersTable() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        GbUiWindow prefs = program.buildWindow(out);
        assertEquals("prefs", prefs.name());
        assertEquals("Preferences", prefs.title());
        assertEquals(4, prefs.read("settings", "count"));
        assertEquals(0, prefs.read("settings", "index"));
        assertEquals(Boolean.FALSE, prefs.read("settings", "movable"));
        assertEquals("", buffer.toString(StandardCharsets.UTF_8));

        // Page 0 ("General")
        assertEquals("", prefs.read("who"));
        assertEquals(Boolean.FALSE, prefs.read("live"));

        // Page 1 ("Appearance")
        assertEquals("Sizes apply after a restart", prefs.read("note"));
        assertEquals("", prefs.read("size"));
        assertEquals("", prefs.read("width"));

        // Page 2 ("Folders") — table places bound to folders
        assertEquals("Kind", prefs.heading("places", "kind"));
        assertEquals("Where", prefs.heading("places", "path"));
        assertEquals("Documents", prefs.cell("places", 0, "kind"));
        assertEquals("~/Documents", prefs.cell("places", 0, "path"));
        assertEquals("Pictures", prefs.cell("places", 1, "kind"));
        assertEquals("~/Pictures", prefs.cell("places", 1, "path"));

        // Page 3 ("Notes")
        assertEquals("Anything you like.", prefs.read("scratch"));

        // Footer row Close button
        assertEquals("Close", prefs.read("close"));
    }

    /**
     * TV-04 — Covers TABS-R01 (`cells` grid inside "Appearance" tab and non-grid refusal).
     * Source: examples/ui/tabs.bas:33-45.
     */
    @Test
    void tv04_appearanceCellsGridCoordinatesAndOutsideRefusal() {
        GbUiWindow prefs = program.buildWindow(new PrintStream(new ByteArrayOutputStream()));

        assertEquals(new GbCellPosition(0, 0, 2), prefs.at("note"));
        assertEquals(new GbCellPosition(1, 1, 1), prefs.at("size"));
        assertEquals(new GbCellPosition(1, 3, 1), prefs.at("width"));

        GbUiException ex = assertThrows(GbUiException.class, () -> prefs.at("who"));
        assertEquals("ui.at: `who` is not in a `cells` in window `prefs`", ex.getMessage());
    }

    /**
     * TV-05 — Covers TABS-R04, TABS-R07 (`movable = true` and `on settings.changed` firing
     * on tab index transitions).
     * Source: examples/ui/tabs.bas:68-70, 91, 104-105.
     */
    @Test
    void tv05_tabSwitchingFiresSettingsChangedHandler() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        GbUiWindow prefs = program.buildWindow(out);
        prefs.open();
        prefs.set("settings", "movable", true);
        assertEquals(Boolean.TRUE, prefs.read("settings", "movable"));

        prefs.set("settings", "index", 2);
        prefs.set("settings", "index", 3);
        prefs.set("settings", "index", 1);
        // Re-selecting the already active index is a no-op (no duplicate event)
        prefs.set("settings", "index", 1);

        assertEquals(1, prefs.read("settings", "index"));
        assertEquals(
                "page is now 2\npage is now 3\npage is now 1\n",
                buffer.toString(StandardCharsets.UTF_8));
        prefs.stop();
    }

    /**
     * TV-06 — Covers TABS-R09, TABS-R10 (interactive window lifecycle and `on close.pressed`
     * stopping the window).
     * Source: examples/ui/tabs.bas:72-74, 85, 91, 109.
     */
    @Test
    void tv06_closeButtonHandlerStopsWindow() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        GbUiWindow prefs = GbUiRuntime.canDisplay()
                ? program.openInteractive(out)
                : openHeadlessInteractive(out);

        assertTrue(prefs.isOpen());
        assertFalse(prefs.isStopped());
        assertEquals(Boolean.TRUE, prefs.read("settings", "movable"));

        prefs.invokePress("close");

        assertTrue(prefs.isStopped());
        assertFalse(prefs.isOpen());
    }

    /**
     * TV-07 — Covers TABS-R01 runtime property error contract (tab captions are not readable
     * as a property on `settings`, per examples/ui/tabs.bas:112-118).
     */
    @Test
    void tv07_unknownTabsPropertyThrowsGbUiException() {
        GbUiWindow prefs = program.buildWindow(new PrintStream(new ByteArrayOutputStream()));

        GbUiException ex = assertThrows(
                GbUiException.class, () -> prefs.read("settings", "tabText"));
        assertEquals("ui.read: unknown tabs property `tabText`", ex.getMessage());
    }

    private GbUiWindow openHeadlessInteractive(PrintStream out) {
        GbUiWindow prefs = program.buildWindow(out);
        prefs.open();
        prefs.set("settings", "movable", true);
        return prefs;
    }
}
