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
import java.awt.Component;
import java.awt.Container;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.CompoundBorder;
import javax.swing.border.TitledBorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Source-derived JUnit 5 tests for {@link LayoutDemoProgram} covering every Rule ID
 * ({@code LAYOUT-R01}..{@code LAYOUT-R15}) and Test Vector in {@code docs/specs/layout.md}.
 */
class LayoutDemoProgramTest {

    private final LayoutDemoProgram program = new LayoutDemoProgram();

    @AfterEach
    void cleanup() {
        GbUiRuntime.resetTheme();
    }

    private static String loadGolden(String resourcePath) throws IOException {
        try (InputStream in = LayoutDemoProgramTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing golden resource: " + resourcePath);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * TV-01: Covers LAYOUT-R01..R05, R08..R14 (examples/ui/layout.bas:24-120).
     */
    @Test
    void tv01_checkModeMatchesNativeGoldenByteForByte() throws IOException {
        String expected = loadGolden("/goldens/ui/layout.check.out");
        String actual = program.executeCheck(true);
        assertEquals(expected, actual);
    }

    /**
     * TV-02: Covers LAYOUT-R07 (examples/ui/layout.bas:83-87).
     */
    @Test
    void tv02_noDisplayModeMatchesNativeGoldenByteForByte() throws IOException {
        String expected = loadGolden("/goldens/ui/layout.nodisplay.out");
        String actual = program.executeCheck(false);
        assertEquals(expected, actual);
    }

    /**
     * TV-03: Covers LAYOUT-R01, LAYOUT-R02, LAYOUT-R05 (examples/ui/layout.bas:24-40,70-74).
     */
    @Test
    void tv03_windowMetadataHeadingGroupsAndRowButtons() {
        GbUiWindow shapes = program.buildWindow();
        shapes.open();
        try {
            assertEquals("shapes", shapes.name());
            assertEquals("Layout", shapes.title());
            assertEquals("Four containers, and what each is for", shapes.readText("heading"));
            assertEquals("Left", shapes.read("left", "text"));
            assertEquals("Middle", shapes.read("middle", "text"));
            assertEquals("Right", shapes.read("right", "text"));
            assertEquals("Close", shapes.read("close", "text"));

            List<String> groupTitles = collectGroupTitles(shapes.rootPanel());
            assertEquals(
                    List.of(
                            "row: packed left to right",
                            "form: a label beside each part",
                            "cells: columns that line up, and spans"),
                    groupTitles);
        } finally {
            shapes.stop();
        }
    }

    /**
     * TV-04: Covers LAYOUT-R03 (examples/ui/layout.bas:44-50,82).
     */
    @Test
    void tv04_readOnlyFormSubjectBinding() {
        GbUiWindow shapes = program.buildWindow();
        shapes.open();
        try {
            assertEquals("", shapes.read("one"));
            assertEquals("", shapes.read("two"));
            assertEquals(Boolean.FALSE, shapes.read("three"));

            Map<String, Object> subject = shapes.subject("nothing_in_particular");
            assertEquals("", subject.get("one"));
            assertEquals("", subject.get("two"));
            assertEquals(Boolean.FALSE, subject.get("three"));

            // Verify form widgets are read-only / disabled (form to show)
            List<JTextField> formFields = new ArrayList<>();
            List<JCheckBox> formChecks = new ArrayList<>();
            collectFormWidgets(shapes.rootPanel(), formFields, formChecks);
            assertTrue(formFields.stream().filter(f -> !f.isEditable()).count() >= 2);
            assertEquals(1, formChecks.size());
            assertFalse(formChecks.get(0).isEnabled());
        } finally {
            shapes.stop();
        }
    }

    /**
     * TV-05: Covers LAYOUT-R04, LAYOUT-R10, LAYOUT-R11, LAYOUT-R12, LAYOUT-R13
     * (examples/ui/layout.bas:54-68,96-107).
     */
    @Test
    void tv05_cellsGridCoordinatesSpanAndAlignment() {
        GbUiWindow shapes = program.buildWindow();
        shapes.open();
        try {
            assertEquals(new GbCellPosition(0, 0, 2), shapes.at("title"));
            assertEquals(new GbCellPosition(1, 1, 1), shapes.at("a"));
            assertEquals(new GbCellPosition(1, 3, 1), shapes.at("b"));
            assertEquals(new GbCellPosition(2, 1, 1), shapes.at("c"));
            assertEquals(new GbCellPosition(2, 3, 1), shapes.at("d"));

            assertEquals(2, shapes.at("title").across());
            assertEquals(0, shapes.at("a").column() - 1);
            assertEquals(shapes.at("b").column(), shapes.at("d").column());
        } finally {
            shapes.stop();
        }
    }

    /**
     * TV-06: Covers LAYOUT-R02, LAYOUT-R05, LAYOUT-R14 (examples/ui/layout.bas:110-119).
     */
    @Test
    void tv06_nonGridPartsRefuseUiAtWithExactMessage() {
        GbUiWindow shapes = program.buildWindow();
        shapes.open();
        try {
            for (String nonGridPart : List.of("left", "middle", "right", "close", "heading", "one")) {
                GbUiException ex = assertThrows(GbUiException.class, () -> shapes.at(nonGridPart));
                assertEquals(
                        "ui.at: `" + nonGridPart + "` is not in a `cells` in window `shapes`",
                        ex.getMessage());
            }
        } finally {
            shapes.stop();
        }
    }

    /**
     * TV-07: Covers LAYOUT-R06, LAYOUT-R08 (examples/ui/layout.bas:76-78,88).
     */
    @Test
    void tv07_closeButtonHandlerStopsWindow() {
        GbUiWindow shapes = program.buildWindow();
        shapes.open();
        assertTrue(shapes.isOpen());
        assertFalse(shapes.isStopped());

        shapes.invokePress("close");

        assertTrue(shapes.isStopped());
        assertFalse(shapes.isOpen());
    }

    /**
     * TV-08: Covers main(String[]) check dispatch (examples/ui/layout.bas:81-120).
     */
    @Test
    void tv08_mainCheckPrintsExpectedGolden() throws IOException {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(captured, true, StandardCharsets.UTF_8));
            LayoutDemoProgram.main(new String[] {"check"});
        } finally {
            System.setOut(originalOut);
        }

        String expectedResource = GbUiRuntime.canDisplay()
                ? "/goldens/ui/layout.check.out"
                : "/goldens/ui/layout.nodisplay.out";
        assertEquals(loadGolden(expectedResource), captured.toString(StandardCharsets.UTF_8));
    }

    /**
     * TV-09: Covers LAYOUT-R06, LAYOUT-R15 interactive window lifecycle when a display is available.
     */
    @Test
    void tv09_openInteractiveDisplaysFrameAndCloseStopsIt() throws Exception {
        Assumptions.assumeTrue(GbUiRuntime.canDisplay(), "Requires a display for live JFrame test");

        GbUiWindow[] holder = new GbUiWindow[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = program.openInteractive(System.out));
        GbUiWindow shapes = holder[0];
        try {
            assertNotNull(shapes.frame());
            assertEquals("Layout", shapes.frame().getTitle());
            assertEquals(520, shapes.frame().getWidth());
            assertEquals(460, shapes.frame().getHeight());
            assertTrue(shapes.isOpen());

            SwingUtilities.invokeAndWait(() -> shapes.invokePress("close"));
            assertTrue(shapes.isStopped());
            assertFalse(shapes.isOpen());
        } finally {
            if (!shapes.isStopped()) {
                SwingUtilities.invokeAndWait(shapes::stop);
            }
        }
    }

    private static List<String> collectGroupTitles(Container root) {
        List<String> titles = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (c instanceof JPanel panel && panel.getBorder() instanceof CompoundBorder cb
                    && cb.getOutsideBorder() instanceof TitledBorder tb) {
                titles.add(tb.getTitle());
            }
            if (c instanceof Container child) {
                titles.addAll(collectGroupTitles(child));
            }
        }
        return titles;
    }

    private static void collectFormWidgets(
            Container root, List<JTextField> fields, List<JCheckBox> checks) {
        for (Component c : root.getComponents()) {
            if (c instanceof JTextField tf) {
                fields.add(tf);
            } else if (c instanceof JCheckBox cb) {
                checks.add(cb);
            }
            if (c instanceof Container child) {
                collectFormWidgets(child, fields, checks);
            }
        }
    }
}
