package org.gbasic.migration.examples.chart_cookbook;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Chart;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartCookbookTest {
    private static final String SOURCE_DIR = "examples/chart_cookbook/";

    @Test
    void pieV01() throws Exception {
        assertRecipe("07_pie", Example07Pie.class, Example07Pie::main);
    }

    @Test
    void pieV02LegendChecksAreIndependent() {
        // 07_pie.bas:14
        assertEquals("legend shares: false true", Example07Pie.legendSummary("<text>Ops 10%</text>"));
    }

    @Test
    void pieV03RefusesUnknownNegativeAndZeroTotal() {
        // stdlib/chart.bas:1262-1274, called by 07_pie.bas:12
        assertEquals("chart: category 'Eng' has an unknown value; a pie needs every share (a missing share misstates the others)",
                assertThrows(IllegalArgumentException.class, () -> Example07Pie.render(List.of(UNKNOWN, 0, 0))).getMessage());
        assertEquals("chart: category 'Eng' is negative; a pie cannot show a negative share",
                assertThrows(IllegalArgumentException.class, () -> Example07Pie.render(List.of(-1, 0, 0))).getMessage());
        assertEquals("chart: the shares sum to zero; there is nothing to divide",
                assertThrows(IllegalArgumentException.class, () -> Example07Pie.render(List.of(0, 0, 0))).getMessage());
    }

    @Test
    void heatmapV01() throws Exception {
        assertRecipe("08_heatmap", Example08Heatmap.class, Example08Heatmap::main);
    }

    @Test
    void heatmapV02UsesHotStopAndDoesNotLabelGrayCells() {
        // 08_heatmap.bas:13-21; stdlib/chart.bas:1451-1465
        String svg = Example08Heatmap.render();
        assertEquals(9, count(svg, "<rect "));
        assertEquals(3, count(svg, "fill=\"#b2182b\""));
        assertEquals(2, count(svg, "fill=\"#eeeeee\""));
        assertEquals(0, count(svg, "fill=\"#2166ac\""));
        assertEquals(7, count(svg, ">-?[0-9.]+</text>"));
    }

    @Test
    void sparklineV01() throws Exception {
        assertRecipe("09_sparklines", Example09Sparklines.class, Example09Sparklines::main);
    }

    @Test
    void sparklineV02OmitsPathForAllMissingOrSingleton() {
        // 09_sparklines.bas:10 delegates to stdlib/chart.bas:1516-1539.
        String empty = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"120\" height=\"24\""
                + " viewBox=\"0 0 120 24\"></svg>";
        assertEquals(empty, Chart.sparkline(List.of(UNKNOWN, UNKNOWN)));
        assertEquals(empty, Chart.sparkline(List.of(3)));
    }

    @Test
    void specLayerV01() throws Exception {
        assertRecipe("10_the_spec_layer", Example10TheSpecLayer.class, Example10TheSpecLayer::main);
    }

    @Test
    void specLayerV02KeepsEarlierSettingsAndDefaultsUntitledPage() {
        // 10_the_spec_layer.bas:13-24; stdlib/chart.bas:1604-1609
        Chart.Spec spec = Example10TheSpecLayer.spec();
        assertEquals(List.of("actual", "plan"), spec.y());
        String svg = Chart.render(spec);
        assertTrue(svg.contains("width=\"480\" height=\"240\""));
        assertTrue(svg.contains(">Actual vs plan</text>"));
        assertEquals(8, count(svg, "<circle "));
        String html = Chart.page(spec);
        assertTrue(html.contains("<title>Actual vs plan</title>"));
        assertTrue(html.endsWith("<body>" + svg + "</body></html>"));
        var untitled = Chart.y(Chart.x(Chart.spec("line", spec.df()), spec.x()), spec.y());
        assertTrue(Chart.page(untitled).contains("<title>chart</title>"));
    }

    @Test
    void dashboardAxesV01() throws Exception {
        assertRecipe("11_dashboard_axes", Example11DashboardAxes.class, Example11DashboardAxes::main);
    }

    @Test
    void dashboardAxesV02SharesBandCentersAndKeepsScalingInLabels() {
        // 11_dashboard_axes.bas:8-14,27-38
        var frame = Example11DashboardAxes.revenue();
        String line = Chart.line(frame, "month", "revenue");
        var barSpec = Chart.y(Chart.x(Chart.spec("bar", frame), "month"), "revenue");
        String unkeyed = Chart.render(barSpec);
        String keyed = Chart.render(Chart.options(barSpec, Map.of("mark_keys", true)));

        var linePoints = Pattern.compile("[ML]([0-9.]+) [0-9.]+").matcher(path(line));
        var rectangles = Pattern.compile("<rect x=\"([0-9.]+)\" y=\"[0-9.]+\" width=\"([0-9.]+)\"").matcher(unkeyed);
        for (int i = 0; i < frame.get("month").size(); i++) {
            assertTrue(linePoints.find());
            assertTrue(rectangles.find());
            BigDecimal center = new BigDecimal(rectangles.group(1))
                    .add(new BigDecimal(rectangles.group(2)).divide(BigDecimal.valueOf(2)));
            assertTrue(center.subtract(new BigDecimal(linePoints.group(1))).abs().compareTo(new BigDecimal("0.01")) <= 0);
        }
        assertFalse(linePoints.find());
        assertFalse(rectangles.find());
        var keys = Pattern.compile(" data-series=\"revenue\" data-key=\"([^\"]+)\"");
        assertEquals(frame.get("month"), keys.matcher(keyed).results().map(match -> match.group(1)).toList());
        assertEquals(unkeyed, keys.matcher(keyed).replaceAll(""));

        // Native chart.bas:665-669 sizes the automatic left margin from the formatted tick labels.
        var rates = Chart.options(Example11DashboardAxes.margin(), Map.of("margin_left", 50));
        String percent = Chart.render(Chart.options(rates, Map.of("y_scale", 100, "y_suffix", "%", "y_decimals", 0)));
        String fraction = Chart.render(rates);
        assertTrue(percent.contains(">50%<"));
        assertTrue(fraction.contains(">0.5<"));
        assertEquals(path(fraction), path(percent));
    }

    private static long count(String svg, String pattern) {
        return Pattern.compile(pattern).matcher(svg).results().count();
    }

    private static String path(String svg) {
        return Pattern.compile("<path d=\"([^\"]+)\"").matcher(svg).results().findFirst().orElseThrow().group(1);
    }

    private static void assertRecipe(String stem, Class<?> type, Consumer<String[]> main) throws Exception {
        GoldenTestSupport.assertStdout(SOURCE_DIR + stem + ".bas", main, "ignored");
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path classes = Path.of(type.getProtectionDomain().getCodeSource().getLocation().toURI());
        var command = new ProcessBuilder(java.toString(), "-cp", classes.toString(), type.getName(), "ignored");
        for (String launcherOption : List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS")) {
            command.environment().remove(launcherOption);
        }
        Process cli = command.start();
        try {
            assertTrue(cli.waitFor(15, TimeUnit.SECONDS), "standalone recipe timed out");
            assertEquals(0, cli.exitValue());
            assertEquals(-1, cli.getErrorStream().read(), "standalone stderr must be empty");
        } finally {
            cli.destroyForcibly();
        }
    }
}
