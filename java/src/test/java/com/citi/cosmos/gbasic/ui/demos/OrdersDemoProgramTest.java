package com.citi.cosmos.gbasic.ui.demos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.ui.runtime.GbMoney;
import com.citi.cosmos.gbasic.ui.runtime.GbUiException;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.awt.Component;
import java.awt.Container;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JTable;
import javax.swing.JTextField;
import org.junit.jupiter.api.Test;

/**
 * Source-derived JUnit 5 parity and branch tests for {@link OrdersDemoProgram}
 * covering every Rule ID ({@code ORDERS-R01}..{@code ORDERS-R12}) in
 * {@code docs/specs/orders.md} and byte-exact golden parity against
 * {@code orders.check.out} and {@code orders.nodisplay.out}.
 */
class OrdersDemoProgramTest {

    private static String loadGolden(String resourcePath) throws IOException {
        try (InputStream in = OrdersDemoProgramTest.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new IllegalStateException("Missing golden resource: " + resourcePath);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static <T extends Component> List<T> findComponents(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component c : root.getComponents()) {
            if (type.isInstance(c)) {
                found.add(type.cast(c));
            }
            if (c instanceof Container child) {
                found.addAll(findComponents(child, type));
            }
        }
        return found;
    }

    @Test
    void ordersV01_noDisplayGoldenParity_R02() throws IOException {
        OrdersDemoProgram program = new OrdersDemoProgram();
        String expected = loadGolden("/goldens/ui/orders.nodisplay.out");
        assertEquals(expected, program.executeCheck(false));
    }

    @Test
    void ordersV02_checkModeGoldenParity_R01_R03_R04_R05_R08_R09_R10_R11() throws IOException {
        OrdersDemoProgram program = new OrdersDemoProgram();
        String expected = loadGolden("/goldens/ui/orders.check.out");
        assertEquals(expected, program.executeCheck(true));
    }

    @Test
    void ordersV03_initialRowZeroSelectionAndExactUsdMoney_R01_R03_R04_R05() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        GbUiWindow orders = program.openHeadlessWindow();
        try {
            assertEquals("orders", orders.name());
            assertEquals("Orders", orders.title());
            assertEquals(0, orders.selected("lines_view"));
            assertEquals("Ada Lovelace", orders.readText("who"));
            assertEquals("120.50", orders.readText("total"));

            Map<String, Object> chosen = orders.subject("chosen");
            assertEquals("Ada Lovelace", chosen.get("who"));
            assertEquals(GbMoney.of("USD", "120.50"), chosen.get("total"));
            assertEquals("money", GbUiRuntime.typeOf(chosen.get("total")));
            assertEquals(new BigDecimal("120.50"), ((GbMoney) chosen.get("total")).amount());
        } finally {
            orders.stop();
        }
    }

    @Test
    void ordersV04_rowSelectionUpdatesDetailFormAcrossAllRows_R05_R10() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        GbUiWindow orders = program.openHeadlessWindow();
        try {
            orders.select("lines_view", 1);
            assertEquals(1, orders.selected("lines_view"));
            assertEquals("Grace Hopper", orders.readText("who"));
            assertEquals("88.00", orders.readText("total"));
            assertEquals(GbMoney.of("USD", "88.00"), orders.subject("chosen").get("total"));

            orders.select("lines_view", 2);
            assertEquals(2, orders.selected("lines_view"));
            assertEquals("Alan Turing", orders.readText("who"));
            assertEquals("1500.00", orders.readText("total"));
            assertEquals(GbMoney.of("USD", "1500.00"), orders.subject("chosen").get("total"));

            orders.select("lines_view", 0);
            assertEquals(0, orders.selected("lines_view"));
            assertEquals("Ada Lovelace", orders.readText("who"));
            assertEquals("120.50", orders.readText("total"));
        } finally {
            orders.stop();
        }
    }

    @Test
    void ordersV05_unknownSelectionGuardIsNoOp_R03_R06() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        List<Map<String, Object>> lines = OrdersDemoProgram.seedLines();
        GbUiWindow orders = program.buildWindow(lines);
        orders.open();
        try {
            // Before any selection, chosen = {} leaves form fields empty and selected is null (unknown)
            assertNull(orders.selected("lines_view"));
            assertEquals("", orders.readText("who"));
            assertEquals("", orders.readText("total"));

            // Invoking on lines_view.chosen with unknown selection must be a safe no-op
            OrdersDemoProgram.onLineChosen(orders, lines);
            assertEquals("", orders.readText("who"));
            assertEquals("", orders.readText("total"));

            // After selecting row 0 and clearing selection, onLineChosen leaves fields intact
            orders.select("lines_view", 0);
            JTable table = findComponents(orders.rootPanel(), JTable.class).get(0);
            table.clearSelection();
            assertNull(orders.selected("lines_view"));
            OrdersDemoProgram.onLineChosen(orders, lines);
            assertEquals("Ada Lovelace", orders.readText("who"));
            assertEquals("120.50", orders.readText("total"));
        } finally {
            orders.stop();
        }
    }

    @Test
    void ordersV06_tableHeadingsCellsAndReadOnlyWidgets_R01_R08_R09() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        GbUiWindow orders = program.openHeadlessWindow();
        try {
            assertEquals("Date", orders.heading("lines_view", "placed"));
            assertEquals("Customer", orders.heading("lines_view", "who"));
            assertEquals("Total", orders.heading("lines_view", "total"));
            assertEquals("Date", orders.heading("lines_view", 0));
            assertEquals("Customer", orders.heading("lines_view", 1));
            assertEquals("Total", orders.heading("lines_view", 2));

            assertEquals("2026-01-04", orders.cell("lines_view", 0, "placed"));
            assertEquals("Ada Lovelace", orders.cell("lines_view", 0, "who"));
            assertEquals("120.50", orders.cell("lines_view", 0, "total"));

            assertEquals("2026-01-09", orders.cell("lines_view", 1, "placed"));
            assertEquals("Grace Hopper", orders.cell("lines_view", 1, "who"));
            assertEquals("88.00", orders.cell("lines_view", 1, "total"));

            assertEquals("2026-02-02", orders.cell("lines_view", 2, "placed"));
            assertEquals("Alan Turing", orders.cell("lines_view", 2, "who"));
            assertEquals("1500.00", orders.cell("lines_view", 2, "total"));

            // Both table and detail form are `to show` (read-only)
            List<JTable> tables = findComponents(orders.rootPanel(), JTable.class);
            assertEquals(1, tables.size());
            assertFalse(tables.get(0).isCellEditable(0, 0));
            assertFalse(tables.get(0).isCellEditable(0, 1));
            assertFalse(tables.get(0).isCellEditable(0, 2));

            List<JTextField> fields = findComponents(orders.rootPanel(), JTextField.class);
            assertEquals(2, fields.size());
            for (JTextField tf : fields) {
                assertFalse(tf.isEditable());
            }
        } finally {
            orders.stop();
        }
    }

    @Test
    void ordersV07_closeButtonStopsWindow_R07_R12() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        GbUiWindow orders = program.openHeadlessWindow();
        assertTrue(orders.isOpen());
        assertFalse(orders.isStopped());
        assertEquals("Close", orders.read("done", "text"));

        orders.invokePress("done");
        assertTrue(orders.isStopped());
        assertFalse(orders.isOpen());
    }

    @Test
    void ordersV08_outOfBoundsSelectAndHeadingThrowGbUiException() {
        OrdersDemoProgram program = new OrdersDemoProgram();
        GbUiWindow orders = program.openHeadlessWindow();
        try {
            assertThrows(GbUiException.class, () -> orders.select("lines_view", -1));
            assertThrows(GbUiException.class, () -> orders.select("lines_view", 3));
            assertThrows(GbUiException.class, () -> orders.heading("lines_view", 3));
            assertThrows(GbUiException.class, () -> orders.heading("lines_view", "missing"));
        } finally {
            orders.stop();
        }
    }

    @Test
    void ordersV09_mainCheckModePrintsExpectedGolden() throws IOException {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
            OrdersDemoProgram.main(new String[] { "check" });
        } finally {
            System.setOut(originalOut);
        }
        String expectedResource = GbUiRuntime.canDisplay()
                ? "/goldens/ui/orders.check.out"
                : "/goldens/ui/orders.nodisplay.out";
        assertEquals(loadGolden(expectedResource), buffer.toString(StandardCharsets.UTF_8));
    }
}
