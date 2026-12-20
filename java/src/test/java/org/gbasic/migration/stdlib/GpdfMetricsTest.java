package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GpdfMetricsTest {
    @Test
    void unknownFontNameDoesNotFallBackToHelvetica() {
        assertEquals(UNKNOWN, GpdfMetrics.widths("Helvetica Neue"));
    }

    @Test
    void gA_everyWidthAtItsOriginalIndex() throws IOException {
        var fonts = List.of("Helvetica", "Helvetica-Bold", "Helvetica-Oblique", "Helvetica-BoldOblique",
                "Times-Roman", "Times-Bold", "Times-Italic", "Times-BoldItalic",
                "Courier", "Courier-Bold", "Courier-Oblique", "Courier-BoldOblique");
        assertEquals(fonts, GpdfMetrics.fonts());
        var repo = Path.of(System.getProperty("gbasic.repo.root"));
        var source = Files.readString(repo.resolve("stdlib/gpdf_metrics.bas"));
        for (String font : fonts) {
            var table = Pattern.compile("function _w_" + font.replace('-', '_')
                    + "\\(\\)\\s+return \\[(.*?)]", Pattern.DOTALL).matcher(source);
            assertTrue(table.find(), font);
            var expected = Arrays.stream(table.group(1).split(",")).map(String::strip).map(Integer::valueOf).toList();
            assertEquals(256, expected.size(), font);
            assertEquals(expected, GpdfMetrics.widths(font), font);
        }
    }

    @Test
    void gB_exactNameAndErrors() {
        for (Object name : List.of("", "helvetica", "Symbol", "ZapfDingbats", "Courier ", 1, NOTHING)) {
            assertSame(UNKNOWN, GpdfMetrics.widths(name));
        }
        assertEquals("unknown cannot be used as a condition",
                assertThrows(IllegalArgumentException.class, () -> GpdfMetrics.widths(UNKNOWN)).getMessage());
        assertEquals("money comparison requires money values",
                assertThrows(IllegalArgumentException.class, () -> GpdfMetrics.widths(Money.of("USD", "1"))).getMessage());
        var date = GbDateTime.date(LocalDate.of(2026, 5, 1), GbDateTime.Precision.DAY);
        assertEquals("date/time comparison requires date/time values",
                assertThrows(IllegalArgumentException.class, () -> GpdfMetrics.widths(date)).getMessage());
    }
}
