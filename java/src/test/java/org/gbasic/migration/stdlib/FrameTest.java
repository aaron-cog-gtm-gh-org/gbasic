package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FrameTest {
    @Test
    void rowConstructionUsesFirstRowColumnsAndPreservesMissingCells() {
        var frame = Frame.fromRows(List.of(Map.of("first", 1), Map.of("later", 2)));
        assertEquals(List.of("first"), frame.columns());
        assertEquals(List.of(1, org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN), frame.values().get("first"));
    }

    @TempDir Path directory;

    @Test
    void orderedInspectionProjectionAndMissingValues() {
        var cols = new LinkedHashMap<String, List<?>>();
        cols.put("b", List.of(NOTHING, GbNumber.integer(2)));
        cols.put("a", List.of("x", "y"));
        var frame = new Frame(cols);
        assertEquals(List.of(2, 2), frame.shape());
        assertEquals(Map.of("b", "number", "a", "text"), frame.dtypes());
        assertEquals(List.of("a", "b"), frame.select(List.of("a", "b", "missing")).columns());
        assertEquals(List.of("a"), frame.drop(List.of("b")).columns());
        assertEquals(List.of("b"), frame.rename(Map.of("a", "b")).columns());
        assertEquals(List.of("x", "y"), frame.rename(Map.of("a", "b")).values().get("b"));
        assertEquals(List.of(1, 2), frame.head(1).shape());
        assertEquals(List.of(1, 2), frame.dropMissing().shape());
        assertEquals("[3,2]", GbPrint.format(frame.fillMissing("b", GbNumber.integer(3)).values().get("b")));
    }

    @Test
    void shapeMatchingReportsOnceAndConflictsRefuse() {
        var shape = new Frame.RowShape(List.of(new Frame.Field("invoice_date", Object::toString, NOTHING),
                new Frame.Field("flag", x -> x, true)));
        var cols = new LinkedHashMap<String, List<?>>();
        cols.put("Invoice Date", List.of("2026-01-01", "2026-01-02"));
        cols.put("ignored", List.of(1, 2));
        var warnings = new ArrayList<Frame.ShapeWarning>();
        Frame conformed = new Frame(cols).conform(shape, warnings::add);
        assertEquals(List.of("invoice_date", "flag"), conformed.columns());
        assertEquals(List.of(true, true), conformed.values().get("flag"));
        assertEquals(List.of(new Frame.ShapeWarning(2126, "ignored"), new Frame.ShapeWarning(2127, "flag")), warnings);
        cols.put("invoice date", List.of("another", "other"));
        assertEquals("frame.conform: columns 'Invoice Date' and 'invoice date' both match the field 'invoice_date'",
                assertThrows(IllegalArgumentException.class, () -> new Frame(cols).conform(shape, warnings::add)).getMessage());
    }

    @Test
    void conversionDedupeAndStableOrdering() {
        var frame = new Frame(Map.of("a", List.of("1e2", ".2", ".2")));
        var coerced = frame.coerce("a", "number");
        assertEquals("[unknown,0.2,0.2]", GbPrint.format(coerced.values().get("a")));
        assertEquals("[unknown,0.2]", GbPrint.format(coerced.dedupe().values().get("a")));
        assertEquals("[0.2,0.2,unknown]", GbPrint.format(coerced.sortBy(List.of("a"), List.of("a")).values().get("a")));
        assertEquals(List.of("a", "derived"), frame.withColumn("derived", row -> row.get("a")).columns());
        assertEquals(List.of(0, 1), frame.filter(row -> false).shape());
    }

    @Test
    void groupingAndJoiningNormalizeRepresentableNumericKeysOnly() {
        var left = new Frame(Map.of("key", List.of(GbNumber.integer(3), GbNumber.inexact(3),
                GbNumber.integer(9007199254740993L))));
        var grouped = left.summarize("key", Map.of("count", group -> group.shape().get(0)));
        assertEquals("[3,9007199254740993]", GbPrint.format(grouped.values().get("key")));
        assertEquals(List.of(2, 1), grouped.values().get("count"));
        var right = new Frame(Map.of("key", List.of(GbNumber.inexact(3), GbNumber.integer(3)),
                "tag", List.of("first", "second")));
        assertEquals(List.of("first", "second", "first", "second"), left.join(right, "key").values().get("tag"));
    }

    @Test
    void csvPreservesIdentifiersAndQuotedTextAndRefusesShortRow() throws Exception {
        Path in = directory.resolve("input.csv");
        Files.writeString(in, "id,amount,note\n001, 1.20 ,\"a,b\"\n002,,test\n");
        var frame = Frame.readCsv(in);
        assertEquals(List.of("001", "002"), frame.values().get("id"));
        assertEquals("[1.2,unknown]", GbPrint.format(frame.values().get("amount")));
        assertEquals(List.of("a,b", "test"), frame.values().get("note"));
        Path out = directory.resolve("output.csv");
        assertEquals(out, frame.writeCsv(out));
        assertEquals("id,amount,note\n001,1.2,\"a,b\"\n002,,test\n", Files.readString(out));
        Files.writeString(in, "id,amount,note\n001, 1.20 ,\"a\nb\"\n002,5\n");
        assertEquals("frame.read_csv: line 4 of " + in + " has 2 fields where the header has 3",
                assertThrows(IllegalArgumentException.class, () -> Frame.readCsv(in)).getMessage());
    }

    @Test
    void showUsesBlankPaddedMissingCells() {
        var frame = new Frame(Map.of("a", List.of(UNKNOWN)));
        var bytes = new ByteArrayOutputStream();
        assertSame(frame, frame.show(new PrintStream(bytes, true, UTF_8)));
        assertEquals("a\n-\n \n", bytes.toString(UTF_8));
    }
}
