package com.citi.cosmos.gbasic.ui.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GbUiRuntimeTest {

    @AfterEach
    void cleanup() {
        GbUiRuntime.resetTheme();
    }

    @Test
    void moneyUsesExactBigDecimalRounding() {
        GbMoney m = GbMoney.of("USD", "2500.00");
        assertEquals("2500.00", m.format());
        assertEquals(new BigDecimal("2500.00"), m.amount());
        assertEquals("money", GbUiRuntime.typeOf(m));
    }

    @Test
    void formSubjectFoldsTypesWithoutMutatingOriginal() {
        Map<String, Object> orig = new LinkedHashMap<>();
        orig.put("name", "Ada Lovelace");
        orig.put("limit", GbMoney.of("USD", "2500.00"));
        orig.put("hold", false);

        GbUiWindow w = new GbUiWindow("customer", "Customer", 420, 240);
        w.setContent(w.createForm("cust", true, orig)
                .field("name", "Name")
                .field("limit", "Limit", "USD")
                .check("hold", "On hold")
                .build());
        w.open();

        w.write("name", "Grace Hopper");
        w.write("limit", GbMoney.of("USD", "4000.00"));
        w.write("hold", true);

        Map<String, Object> back = w.subject("cust");
        assertEquals("Grace Hopper", back.get("name"));
        assertEquals(GbMoney.of("USD", "4000.00"), back.get("limit"));
        assertEquals("money", GbUiRuntime.typeOf(back.get("limit")));
        assertEquals(Boolean.TRUE, back.get("hold"));
        assertEquals("Ada Lovelace", orig.get("name"));
        w.stop();
    }

    @Test
    void cellsGridCoordinatesAndRefusalOutsideGrid() {
        GbUiWindow w = new GbUiWindow("shapes", "Layout", 520, 460);
        var col = w.createColumn(10, 10);
        var row = w.createRow(6);
        w.addToRow(row, w.addButton("left", "Left", false));
        w.addToColumn(col, row);
        var cells = w.createCells()
                .newRow().text("title", "Span", 2)
                .newRow().field("a", "A").field("b", "B")
                .build();
        w.addToColumn(col, cells);
        w.setContent(col);
        w.open();

        assertEquals(new GbCellPosition(0, 0, 2), w.at("title"));
        assertEquals(new GbCellPosition(1, 1, 1), w.at("a"));
        assertEquals(new GbCellPosition(1, 3, 1), w.at("b"));

        GbUiException ex = assertThrows(GbUiException.class, () -> w.at("left"));
        assertEquals("ui.at: `left` is not in a `cells` in window `shapes`", ex.getMessage());
        w.stop();
    }

    @Test
    void tableSelectionAndTabsChangeEvent() {
        GbUiWindow w = new GbUiWindow("prefs", "Preferences", 460, 360);
        AtomicInteger tabChanges = new AtomicInteger();
        var tabs = w.addTabs("settings", tabChanges::incrementAndGet);
        w.addTabPage("settings", "One", w.createColumn(4, 4));
        var page2 = w.createColumn(4, 4);
        w.addToColumn(page2, w.addTable(
                "places",
                List.of(new GbUiWindow.TableColumnSpec("kind", "Kind")),
                List.of(Map.of("kind", "Docs"), Map.of("kind", "Pics")),
                null));
        w.addTabPage("settings", "Two", page2);
        w.setContent(tabs);
        w.open();

        w.set("settings", "movable", true);
        assertEquals(2, w.read("settings", "count"));
        assertEquals(0, w.read("settings", "index"));
        assertTrue((Boolean) w.read("settings", "movable"));
        assertEquals("Pics", w.cell("places", 1, "kind"));

        w.set("settings", "index", 1);
        assertEquals(1, tabChanges.get());
        assertEquals(1, w.read("settings", "index"));
        w.stop();
    }

    @Test
    void themePersistsWithoutWindowAndEmphasisDoesNotLeak() {
        String sheet = "QWidget { font-size: 11pt; }";
        GbUiRuntime.theme(sheet);
        assertEquals(sheet, GbUiRuntime.theme());

        GbUiWindow w = new GbUiWindow("styled", "Theme", 440, 320);
        var col = w.createColumn(10, 10);
        w.addToColumn(col, w.addText("ordinary", "Plain"));
        w.addToColumn(col, w.addText("special", "Accent", "outline"));
        w.setContent(col);
        w.open();

        assertEquals("none", w.read("ordinary", "emphasis"));
        assertEquals("outline", w.read("special", "emphasis"));
        assertFalse(GbUiRuntime.theme().isEmpty());
        w.stop();
    }

    @Test
    void groupBoxBoldThemeAppliesThroughCompoundBorder() {
        GbUiRuntime.theme("QGroupBox { font-weight: bold; }");
        GbUiWindow w = new GbUiWindow("styled", "Theme", 440, 320);
        var group = w.createGroup("Entries", w.addText("lbl", "Inside"));
        w.setContent(group);
        w.open();

        var cb = (javax.swing.border.CompoundBorder) group.getBorder();
        var tb = (javax.swing.border.TitledBorder) cb.getOutsideBorder();
        assertTrue(tb.getTitleFont().isBold());
        w.stop();
    }
}
