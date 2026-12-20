package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartCookbookBasicsTest {
    private static final String COOKBOOK = "examples/chart_cookbook/";
    private static final String FIRST = COOKBOOK + "01_first_chart.bas";
    private static final String SVG_FILE = COOKBOOK + "tmp_first.svg";

    @TempDir Path root;

    @Test
    void firstChartV01WritesAndDeletesSvg() throws IOException {
        Files.createDirectories(root.resolve(COOKBOOK));
        assertStdout(FIRST, this::runFirstChart);
        assertFalse(Files.exists(root.resolve(SVG_FILE)));
    }

    @Test
    void firstChartV02TruncatesAnExistingSvg() throws IOException {
        Files.createDirectories(root.resolve(COOKBOOK));
        Files.writeString(root.resolve(SVG_FILE), "old!".repeat(1000));
        assertStdout(FIRST, this::runFirstChart);
        assertFalse(Files.exists(root.resolve(SVG_FILE)));
    }

    @Test
    void firstChartV03StopsOnWriteFailure() throws IOException {
        assertWriteFailure("No such file or directory");
        assertFalse(Files.exists(root.resolve(COOKBOOK)));

        Path collision = Files.createDirectories(root.resolve(SVG_FILE));
        assertWriteFailure("Is a directory");
        assertTrue(Files.isDirectory(collision));
    }

    private void assertWriteFailure(String reason) {
        var stdout = new ByteArrayOutputStream();
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8)) {
            var error = assertThrows(GbFiles.Failure.class, () -> Example01FirstChart.run(root, out));
            assertEquals("runtime error at " + FIRST + ":18:5: could not write file: " + SVG_FILE + " (" + reason + ")",
                    error.getMessage());
        }
        assertEquals("<svg xmlns=\"http://www.w3.org/2000/svg\" widt\n1734 chars of SVG in total\n",
                stdout.toString(StandardCharsets.UTF_8));
    }

    private void runFirstChart(String[] args) {
        try {
            Example01FirstChart.run(root, System.out);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    @Test
    void framesAndSeriesV01MatchesGolden() throws IOException {
        assertStdout(COOKBOOK + "02_frames_and_series.bas", Example02FramesAndSeries::main, "ignored");
    }

    @Test
    void framesAndSeriesV02OnlyRevenueRestartsAfterTheGap() {
        String svg = Example02FramesAndSeries.render();
        var paths = Pattern.compile("<path d=\"([^\"]+)\"").matcher(svg);
        assertTrue(paths.find());
        assertEquals(2, paths.group(1).chars().filter(c -> c == 'M').count());
        assertTrue(paths.find());
        assertEquals(1, paths.group(1).chars().filter(c -> c == 'M').count());
        assertFalse(paths.find());
        assertTrue(svg.contains(">cost</text>"));
    }

    @Test
    void datesOnTheAxisV01MatchesGolden() throws IOException {
        assertStdout(COOKBOOK + "03_dates_on_the_axis.bas", Example03DatesOnTheAxis::main);
    }

    @Test
    void datesOnTheAxisV02UsesCivilDatesNotDayOffsets() {
        String svg = Example03DatesOnTheAxis.render();
        assertTrue(svg.contains(">2026-01-31</text>"));
        assertTrue(svg.contains(">2026-02-10</text>"));
        assertFalse(svg.contains(">10</text>"));
    }

    @Test
    void moneyAtFaceValueV01MatchesGolden() throws IOException {
        assertStdout(COOKBOOK + "04_money_at_face_value.bas", Example04MoneyAtFaceValue::main);
    }

    @Test
    void moneyAtFaceValueV02RejectsTextBalances() {
        var error = assertThrows(IllegalArgumentException.class, () ->
                Example04MoneyAtFaceValue.render(List.of(Money.of("USD", "1200.50"), "1350.25", Money.of("USD", "1180.75"))));
        assertEquals("chart: column 'balance' holds text values; charts plot numbers (categories belong on a bar chart's x axis)",
                error.getMessage());
    }

    @Test
    void barsV01MatchesGolden() throws IOException {
        assertStdout(COOKBOOK + "05_bars.bas", Example05Bars::main);
    }

    @Test
    void barsV02RefusesNegativeStacksAndDuplicateCategories() {
        var negative = Example05Bars.frame(List.of("Q1", "Q2", "Q3", "Q4"), new BigDecimal("-0.4"));
        var error = assertThrows(IllegalArgumentException.class, () -> Example05Bars.stacked(negative));
        assertEquals("chart: stacked bars with negative values are refused (a naive stack overlaps); use grouped bars",
                error.getMessage());
        var duplicate = Example05Bars.frame(List.of("Q1", "Q1", "Q3", "Q4"), new BigDecimal("0.4"));
        assertEquals("chart: category 'Q1' appears twice; aggregate before charting",
                assertThrows(IllegalArgumentException.class, () -> Example05Bars.grouped(duplicate)).getMessage());
    }

    @Test
    void histogramV01MatchesGolden() throws IOException {
        assertStdout(COOKBOOK + "06_histogram.bas", Example06Histogram::main);
    }

    @Test
    void histogramV02SkipsUnknownAndUsesWholeCountTicks() {
        var observations = Example06Histogram.observations();
        String auto = Example06Histogram.auto(observations);
        String fixed = Example06Histogram.fixed(observations);
        assertEquals(auto, Example06Histogram.auto(observations.subList(0, 9)));
        assertEquals(3, Pattern.compile("<rect ").matcher(auto).results().count());
        assertEquals(4, Pattern.compile("<rect ").matcher(fixed).results().count());
        Pattern wholeCounts = Pattern.compile("<text [^>]+text-anchor=\"end\"[^>]*>\\d+</text>");
        Pattern allCounts = Pattern.compile("<text [^>]+text-anchor=\"end\"[^>]*>");
        for (String svg : List.of(auto, fixed)) {
            long ticks = allCounts.matcher(svg).results().count();
            assertTrue(ticks > 0);
            assertEquals(ticks, wholeCounts.matcher(svg).results().count());
        }
    }
}
