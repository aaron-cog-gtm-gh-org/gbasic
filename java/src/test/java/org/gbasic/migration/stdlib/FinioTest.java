package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinioTest {
    @Test
    void terminatedFramingRejectsAMultibyteTerminator() {
        assertThrows(IllegalArgumentException.class,
                () -> Finio.openText(new Finio.Raw("aé"), Map.of("framing", "terminated", "record_terminator", "é")));
    }

    @TempDir Path dir;

    @Test
    void fixedAndTerminatedFramingRetainRawBytesAndOffsets() {
        var raw = new Finio.Raw("é12z");
        var fixed = Finio.openText(raw, Map.of("format", "test", "revision", 1, "framing", "fixed", "record_length", 4));
        assertEquals(raw, Finio.sourceText(fixed));
        assertEquals(List.of(new Finio.Raw("é12"), new Finio.Raw("z")), fixed.records());
        assertEquals(List.of(0, 4), fixed.offsets());
        var term = Finio.openText(new Finio.Raw("x/  é/\n y"), Map.of("format", "test", "revision", 1,
                "framing", "terminated", "record_terminator", "/"));
        assertEquals(List.of(0, 4, 9), term.offsets());
        assertEquals(List.of(new Finio.Raw("/"), new Finio.Raw("/"), new Finio.Raw("")), term.terminators());
    }

    @Test
    void fieldProvenanceUsesDeclaredWidthAndDifferentiatesInvalidFromUnknown() {
        var src = Finio.openText(new Finio.Raw("é12\r\n   \n"), Map.of("format", "test", "revision", 1));
        var fields = Finio.layout(List.of(new Finio.Field("id", 0, 2), new Finio.Field("amount", 2, 2)));
        assertEquals("expected digits; byte 0 of the trimmed field is 195", Finio.readField(src, fields, 0, "id", "digits").reason());
        assertEquals("12", Finio.readField(src, fields, 0, "amount", "digits").value().toString());
        var blank = Finio.readField(src, fields, 1, "amount", "digits");
        assertEquals(UNKNOWN, blank.value());
        assertEquals("record 1, bytes 8..9", Finio.describeLocation(blank.source().location()));
    }

    @Test
    void renderRefusesWrongByteWidthAndCoverageReportsBothKinds() {
        var layout = Finio.layout(List.of(new Finio.Field("one", 0, 2), new Finio.Field("two", 1, 1)));
        assertEquals(new Finio.Raw("AB"), Finio.render(layout, Map.of("one", "AZ", "two", "B")));
        assertThrows(IllegalArgumentException.class, () -> Finio.render(layout, Map.of("one", "AZ", "two", "é")));
        assertEquals(new Finio.Coverage(List.of(new Finio.Span(2, 1)), List.of(new Finio.Span(1, 1)), false),
                Finio.coverage(layout, 3));
    }

    @Test
    void ambiguityRefusesAndExplicitPinBypassesRecognizer() {
        var called = new AtomicInteger();
        var first = adapter("first", "lossy", called, new AtomicInteger());
        var second = adapter("second", "impossible", called, new AtomicInteger());
        var registry = Finio.registry(List.of(first, second));
        var text = new Finio.Raw("record");
        assertEquals("ambiguous", Finio.identify(registry, text).classification());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Finio.readText(registry, text, Map.of()))
                .getMessage().contains("a plausible reading is not chosen silently"));
        assertEquals(4, called.get());
        var doc = Finio.readText(registry, text, Map.of("adapter", "second", "framing", "lines"));
        assertEquals("v1", doc.revision());
        assertEquals("second", doc.adapter());
        assertEquals(4, called.get());
        assertTrue(assertThrows(IllegalArgumentException.class, () -> Finio.validate(registry, doc)).getMessage().contains("declares no validator"));
    }

    @Test
    void writeGuardsRunBeforeAnyOutputAndOptInReportsLoss() throws Exception {
        var writes = new AtomicInteger();
        var registry = Finio.registry(List.of(adapter("first", "lossy", new AtomicInteger(), writes),
                adapter("second", "impossible", new AtomicInteger(), writes)));
        var input = new Finio.Raw("record");
        var file = dir.resolve("record.txt");
        var first = Finio.readText(registry, input, Map.of("adapter", "first"));
        assertThrows(IllegalArgumentException.class, () -> Finio.writeFile(registry, first, file));
        assertFalse(Files.exists(file));
        assertEquals(0, writes.get());
        assertEquals(List.of("lost"), Finio.writeFile(registry, first, file, true).loss());
        assertEquals("record", Files.readString(file));
        var second = Finio.readText(registry, input, Map.of("adapter", "second"));
        assertThrows(IllegalArgumentException.class, () -> Finio.writeFile(registry, second, file, true));
        assertEquals(1, writes.get());
    }

    private static Finio.Adapter adapter(String id, String classification, AtomicInteger called, AtomicInteger writes) {
        return Finio.adapter(new Finio.Adapter(id, List.of("v1"),
                raw -> { called.incrementAndGet(); return Map.of("classification", "exact"); },
                (source, revision) -> Map.of(), null,
                doc -> { writes.incrementAndGet(); return Map.of("text", doc.source().text(), "loss", List.of("lost")); },
                doc -> Map.of("classification", classification, "why", "synthetic"),
                Map.of("id", id, "state", "discovered", "acquisition_class", "OPEN"), true));
    }
}
