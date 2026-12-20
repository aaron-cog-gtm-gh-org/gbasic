package org.gbasic.migration.stdlib;

import java.math.BigDecimal;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.XlsxCookbookWorkbook;
import org.gbasic.migration.runtime.XlsxWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridTest {
    @TempDir Path directory;

    @Test
    void southFixtureUsesMergesAndReportsEveryDroppedRow() {
        Grid grid = Grid.of(south(), "South");
        assertEquals(2, grid.merges().size());
        assertEquals(List.of(new Grid.Block(1, 5), new Grid.Block(7, 9)), grid.blocks());
        assertEquals("text", grid.kindAt(2, 0));
        assertEquals("number", grid.kindAt(3, 7));
        assertSame(UNKNOWN, grid.at(6, 0));
        assertEquals("blank", grid.kindAt(6, 0));
        assertTrue(grid.isBlank(6, 0));
        assertTrue(grid.rowIsBlank(6));
        assertEquals(8, grid.rowWidth(2));
        assertEquals("{\"row\":7,\"col\":26}", GbPrint.format(Grid.splitRef("AA7")));

        var extracted = grid.extract(record("header_rows", 2, "drop_totals", true, "break_on_blank", false,
                "carry_parents", false));
        assertEquals(List.of("Visit Serial", "Visit Date", "Visit Tech", "Labour Hours", "Labour Rate", "Parts Cost",
                "Warranty", "Hours"), columnNames(extracted));
        assertEquals("[3,4,7]", GbPrint.format(extracted.get("rows")));
        assertEquals(List.of("5 total", "6 blank", "8 total", "9 total"),
                records(extracted.get("dropped")).stream().map(d -> d.get("row") + " " + d.get("why")).toList());
        assertEquals("Garza subtotal", records(extracted.get("dropped")).get(0).get("label"));
        assertEquals("{\"name\":\"Hours\",\"col\":7}", GbPrint.format(records(extracted.get("header")).get(7)));
        assertEquals(List.of(3, 8), ((Frame) extracted.get("frame")).shape());
        assertTrue(((List<?>) grid.tables().get(0).get("notes"))
                .contains("contains 1 row(s) that look like totals: pass drop_totals: true"));
    }

    @Test
    void southDuplicateHeadingsAndCustomLabelColumn() {
        Grid grid = Grid.of(south(), "South");
        var duplicate = grid.extract(record("header_row", 2, "drop_totals", true, "break_on_blank", false));
        assertEquals(List.of("Serial", "Date", "Tech", "Hours", "Rate", "Cost", "Warranty", "Hours (2)"),
                columnNames(duplicate));
        assertEquals(List.of("the heading \"Hours\" is written twice; its column 7 is \"Hours (2)\""),
                duplicate.get("notes"));
        assertEquals("0.5", GbPrint.format(((Frame) duplicate.get("frame")).toRows().get(0).get("Hours (2)")));
        var custom = grid.extract(record("header_row", 2, "label_col", 2, "break_on_blank", false,
                "drop_matching", Pattern.compile("^Okafor$")));
        assertEquals(2, records(custom.get("dropped")).size());
        for (String name : List.of("Garza subtotal", "Okafor Subtotal", "Total", "Grand total", "sub-total:", "Total hours")) {
            assertTrue(Grid.totalPattern().matcher(name).find());
        }
        assertFalse(Grid.totalPattern().matcher("Totalling machine").find());
        assertFalse(Grid.totalPattern().matcher("Garza").find());
    }

    @Test
    void detectsNotesAndTablesAndAllowsExplicitUnmergedExtraction() {
        var workbook = GbXlsx.create("Sheet");
        put(workbook, "A1", "note", "A3", 1, "B3", 2, "A5", "title", "A6", "Name", "B6", "Cost",
                "A7", "East", "B7", 1, "A9", "Name", "B9", "Cost", "A10", "West", "B10", 2,
                "A12", "Group", "B12", "Sales", "A13", "Name", "B13", "Qty", "C13", "Cost",
                "A14", "East", "B14", 6, "C14", 12, "A15", "Stop", "B15", 9);
        Grid grid = Grid.of(workbook, "Sheet");
        assertEquals(List.of("none", "none", "medium", "high", "low"),
                grid.tables().stream().map(c -> c.get("confidence")).toList());
        assertEquals(record("ok", false, "message", "no row matched `starts`", "frame", UNKNOWN),
                grid.extract(record("starts", "Missing")));
        var result = grid.extract(record("starts", Pattern.compile("^Group$"), "header_rows", 2, "ends", "Stop",
                "columns", List.of("region", "quantity")));
        assertEquals(List.of("Group Name", "Sales Qty", "Sales Cost"), columnNames(result));
        assertEquals(List.of("region", "quantity", "Sales Cost"), ((Frame) result.get("frame")).columns());
        assertEquals("[14]", GbPrint.format(result.get("rows")));
        var noCarry = grid.extract(record("header_row", 12, "header_rows", 2, "carry_parents", false,
                "first_row", 15, "last_row", 15, "ends", "Stop"));
        assertEquals(List.of("Group Name", "Sales Qty", "Cost"), columnNames(noCarry));
        assertEquals("[15]", GbPrint.format(noCarry.get("rows")));
        assertEquals("xlsx: no such sheet: missing",
                assertThrows(IllegalArgumentException.class, () -> Grid.of(workbook, "missing")).getMessage());
        assertFalse(Grid.of(GbXlsx.create(), "Sheet1").any());
    }

    @Test
    void nativeNumbersPreserveMoneyBackedCells() {
        var workbook = GbXlsx.create("Sheet");
        workbook.set("Sheet", "A1", Money.of("USD", "9007199254740.993"));
        workbook.set("Sheet", "B1", Money.of("USD", "9007199254740.993"), GbXlsx.CellStyleOptions.format("General"));
        Path path = directory.resolve("money.xlsx");
        workbook.save(path);
        for (var input : List.of(workbook, GbXlsx.open(path))) {
            var grid = Grid.ofWithNativeNumbers(input, "Sheet");
            assertEquals(new BigDecimal("9007199254740.993"), grid.at(1, 0));
            assertEquals(new BigDecimal("9007199254740.993"), grid.at(1, 1));
        }
    }

    @Test
    void nativeNumbersPreserveExactDecimalsInMemoryButNotAfterReopening() throws Exception {
        var workbook = GbXlsx.create("Sheet");
        var amount = new BigDecimal("9007199254740.993");
        workbook.set("Sheet", "A1", amount);
        workbook.set("Sheet", "B1", GbNumber.parse("1.00000000000000001"), GbXlsx.CellStyleOptions.format("0.0%"));
        workbook.freeze("Sheet", 1, 0);
        var inMemory = Grid.ofWithNativeNumbers(workbook, "Sheet");
        assertEquals(amount, inMemory.at(1, 0));
        assertEquals(new BigDecimal("1.00000000000000001"), inMemory.at(1, 1));
        Path path = directory.resolve("decimal.xlsx");
        workbook.save(path);
        assertFalse(sheetXml(path).contains("gbm:decimal="));
        var reopened = Grid.ofWithNativeNumbers(GbXlsx.open(path), "Sheet");
        assertNativeNumber(reopened.at(1, 0), GbNumber.Kind.INEXACT, "9007199254740.992", "plain decimal");
        assertNativeNumber(reopened.at(1, 1), GbNumber.Kind.INTEGER, "1", "near-one percent");
        assertEquals("percent", reopened.kindAt(1, 1));
    }

    @Test
    void nativeNumbersStillRoundOrdinaryCellsEvenWithCurrencyFormatting() {
        var workbook = GbXlsx.create("Sheet");
        var format = GbXlsx.CellStyleOptions.format("#,##0.00 \"USD\"");
        workbook.set("Sheet", "A1", new BigDecimal("9007199254740993"), format);
        workbook.set("Sheet", "A1", 9007199254740993L, format);
        Path path = directory.resolve("ordinary.xlsx");
        workbook.save(path);
        for (var input : List.of(workbook, GbXlsx.open(path))) {
            var value = assertInstanceOf(GbNumber.class, Grid.ofWithNativeNumbers(input, "Sheet").at(1, 0));
            assertEquals(GbNumber.Kind.INTEGER, value.kind());
            assertEquals("9007199254740992", value.toString());
            assertEquals(new BigDecimal("9007199254740993"), Grid.of(input, "Sheet").at(1, 0));
        }
    }

    @Test
    void allEditorsReplaceExactCellProvenanceAcrossSaveAndReopen() throws Exception {
        var exact = new BigDecimal("9007199254740.993");
        for (String editor : List.of("gbasic", "workbook", "cookbook")) {
            Path path = directory.resolve(editor + ".xlsx");
            var workbook = GbXlsx.create("Sheet");
            workbook.set("Sheet", "A1", exact);
            workbook.set("Sheet", "B1", Money.of("USD", exact.toPlainString()));
            workbook.set("Sheet", "C1", 9007199254740993L);
            workbook.set("Sheet", "D1", 9007199254740993L,
                    GbXlsx.CellStyleOptions.format("#,##0.00 \"USD\""));
            workbook.set("Sheet", "E1", exact);
            workbook.freeze("Sheet", 1, 0);
            workbook.save(path);
            addLegacyDecimalMarker(path, "A1");
            assertNativeNumber(Grid.ofWithNativeNumbers(GbXlsx.open(path), "Sheet").at(1, 0),
                    GbNumber.Kind.INEXACT, "9007199254740.992", "legacy decimal marker");

            switch (editor) {
                case "gbasic" -> {
                    var edit = GbXlsx.open(path);
                    replaceValues(edit::set, exact);
                    edit.save(path);
                }
                case "workbook" -> {
                    var edit = XlsxWorkbook.open(path);
                    replaceValues(edit::set, exact);
                    edit.save(path);
                }
                case "cookbook" -> {
                    var edit = XlsxCookbookWorkbook.open(path);
                    replaceValues(edit::set, exact);
                    edit.save(path);
                }
                default -> throw new AssertionError(editor);
            }

            var grid = Grid.ofWithNativeNumbers(GbXlsx.open(path), "Sheet");
            for (int col = 0; col < 2; col++) {
                var value = assertInstanceOf(GbNumber.class, grid.at(1, col), editor + " column " + col);
                assertEquals(GbNumber.Kind.INTEGER, value.kind());
                assertEquals("9007199254740992", value.toString());
            }
            assertNativeNumber(grid.at(1, 2), GbNumber.Kind.INEXACT, "9007199254740.992", editor);
            assertEquals(0, exact.compareTo(assertInstanceOf(BigDecimal.class, grid.at(1, 3), editor)));
            assertNativeNumber(grid.at(1, 4), GbNumber.Kind.INEXACT, "9007199254740.992", editor);
            assertFalse(sheetXml(path).contains("gbm:decimal="), editor);
        }
    }

    @Test
    void formulaSettersClearAuthoredProvenance() throws Exception {
        for (boolean useGbXlsx : List.of(true, false)) {
            Path path = directory.resolve("formula-" + useGbXlsx + ".xlsx");
            var workbook = GbXlsx.create("Sheet");
            workbook.set("Sheet", "A1", new BigDecimal("9007199254740.993"));
            workbook.set("Sheet", "B1", Money.of("USD", "9007199254740.993"));
            workbook.save(path);
            addLegacyDecimalMarker(path, "A1");
            if (useGbXlsx) {
                var edit = GbXlsx.open(path);
                edit.setFormula("Sheet", "A1", "1+1");
                edit.setFormula("Sheet", "B1", "1+1");
                edit.save(path);
            } else {
                var edit = XlsxWorkbook.open(path);
                edit.setFormula("Sheet", "A1", "1+1");
                edit.setFormula("Sheet", "B1", "1+1");
                edit.save(path);
            }
            String xml = sheetXml(path);
            assertFalse(xml.contains("gbm:decimal="));
            assertFalse(xml.contains("gbm:money="));
        }
    }

    @Test
    void allRecalculatorsReplaceCachedValueProvenance() throws Exception {
        for (String editor : List.of("gbasic", "workbook", "cookbook")) {
            Path path = directory.resolve(editor + "-recalc.xlsx");
            var workbook = GbXlsx.create("Sheet");
            workbook.set("Sheet", "A1", new BigDecimal("9007199254740993"));
            workbook.set("Sheet", "B1", Money.of("USD", "9007199254740.993"), GbXlsx.CellStyleOptions.format("General"));
            workbook.setFormula("Sheet", "C1", "D1");
            workbook.set("Sheet", "D1", Money.of("USD", "9007199254740.993"));
            workbook.save(path);
            addLegacyDecimalMarker(path, "A1");
            try (var zip = FileSystems.newFileSystem(path)) {
                Path part = zip.getPath("/xl/worksheets/sheet1.xml");
                String xml = Files.readString(part)
                        .replace("<v>9007199254740993</v>", "<f>9007199254740993</f><v>9007199254740993</v>")
                        .replaceFirst("<v>9007199254740\\.993</v>", "<f>9007199254740993</f><v>9007199254740.993</v>");
                Files.writeString(part, xml);
            }
            switch (editor) {
                case "gbasic" -> {
                    var edit = GbXlsx.open(path);
                    edit.recalc();
                    edit.save(path);
                }
                case "workbook" -> {
                    var edit = XlsxWorkbook.open(path);
                    edit.recalc();
                    edit.save(path);
                }
                case "cookbook" -> {
                    var edit = XlsxCookbookWorkbook.open(path);
                    edit.recalc();
                    edit.save(path);
                }
                default -> throw new AssertionError(editor);
            }
            var grid = Grid.ofWithNativeNumbers(GbXlsx.open(path), "Sheet");
            for (int col = 0; col < 2; col++) {
                var value = assertInstanceOf(GbNumber.class, grid.at(1, col), editor + " column " + col);
                assertEquals("9007199254740992", value.toString());
            }
            assertEquals(0, new BigDecimal("9007199254740.993")
                    .compareTo(assertInstanceOf(BigDecimal.class, grid.at(1, 2), editor)));
            assertFalse(sheetXml(path).contains("gbm:decimal="), editor);
        }
    }

    private static void assertNativeNumber(Object value, GbNumber.Kind kind, String text, String context) {
        GbNumber number = assertInstanceOf(GbNumber.class, value, context);
        assertEquals(kind, number.kind(), context);
        assertEquals(text, number.toString(), context);
    }

    private static String sheetXml(Path path) throws Exception {
        try (var zip = FileSystems.newFileSystem(path)) {
            return Files.readString(zip.getPath("/xl/worksheets/sheet1.xml"));
        }
    }

    private static void addLegacyDecimalMarker(Path path, String ref) throws Exception {
        try (var zip = FileSystems.newFileSystem(path)) {
            Path part = zip.getPath("/xl/worksheets/sheet1.xml");
            String cell = "<c r=\"" + ref + "\"";
            String legacyMarker = " xmlns:gbm=\"urn:gbasic:xlsx:formula-value:1\" gbm:decimal=\"1\"";
            String xml = Files.readString(part);
            assertTrue(xml.contains(cell));
            Files.writeString(part, xml.replace(cell, cell + legacyMarker));
        }
    }

    private static void replaceValues(CellWriter editor, BigDecimal exact) {
        editor.set("Sheet", "A1", 9007199254740993L);
        editor.set("Sheet", "B1", 9007199254740993L);
        editor.set("Sheet", "C1", exact);
        editor.set("Sheet", "D1", Money.of("USD", exact.toPlainString()));
    }

    @FunctionalInterface
    private interface CellWriter {
        void set(String sheet, String ref, Object value);
    }

    @Test
    void typedCellsAndMergeRangesSurviveEditorSave() {
        var workbook = south();
        var before = Grid.of(workbook, "South");
        workbook.set("South", "J10", 0.5, GbXlsx.CellStyleOptions.format("0.0%"));
        workbook.set("South", "K10", 0.5, GbXlsx.CellStyleOptions.format("hh:mm:ss"));
        workbook.set("South", "L10", 1.5, GbXlsx.CellStyleOptions.format("[h]:mm:ss"));
        workbook.set("South", "M10", 45300.5, GbXlsx.CellStyleOptions.format("yyyy-mm-dd hh:mm:ss"));
        workbook.setFormula("South", "N10", "SUM(1,2)");
        Path target = directory.resolve("south.xlsx");
        workbook.save(target);
        var grid = Grid.of(GbXlsx.open(target), "South");
        assertEquals(before.merges(), grid.merges());
        assertEquals(List.of("percent", "time", "duration", "datetime", "blank"),
                List.of(grid.kindAt(10, 9), grid.kindAt(10, 10), grid.kindAt(10, 11), grid.kindAt(10, 12), grid.kindAt(10, 13)));
        assertEquals("0.5", GbPrint.format(grid.at(10, 9)));
    }

    private static void put(GbXlsx workbook, Object... cells) {
        for (int i = 0; i < cells.length; i += 2) {
            workbook.set("Sheet", (String) cells[i], cells[i + 1]);
        }
    }

    private static GbXlsx south() {
        return GbXlsx.open(Path.of(System.getProperty("gbasic.repo.root"))
                .resolve("examples/fixtures/xlsx/south.xlsx"));
    }

    private static List<?> columnNames(Map<String, Object> result) {
        return records(result.get("header")).stream().map(name -> name.get("name")).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> records(Object value) {
        return (List<Map<String, Object>>) value;
    }
}
