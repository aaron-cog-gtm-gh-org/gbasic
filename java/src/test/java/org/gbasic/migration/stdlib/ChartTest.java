package org.gbasic.migration.stdlib;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartTest {
    @Test
    void gappedLineUsesSeparateMovesAndPreservesMarkKeys() {
        var spec = Chart.y(Chart.x(Chart.spec("line",
                Map.of("x", List.of(0, 1, 2), "y", List.of(1, UNKNOWN, 3))), "x"), "y");
        String svg = Chart.render(Chart.options(spec, Map.of("markers", true, "mark_keys", true, "title", "<&")));
        assertTrue(svg.contains("data-series=\"y\" data-key=\"0\""));
        assertTrue(svg.contains("data-series=\"y\" data-key=\"2\""));
        assertFalse(svg.contains("data-key=\"1\""));
        assertTrue(svg.contains(">&lt;&amp;</text>"));
        assertEquals(2, svg.split("<circle ", -1).length - 1);
        assertTrue(svg.matches(".*<path d=\"M[^LM]+ M[^LM]+\".*"));
    }

    @Test
    void categoricalAxisRefusesNumericOptionsAndMisspellings() {
        var s = Chart.y(Chart.x(Chart.spec("scatter", Map.of("x", List.of("A", "B"), "y", List.of(1, 2))), "x"), "y");
        assertTrue(Chart.render(s).contains(">A</text>"));
        assertEquals("chart: x_decimals/x_scale format numbers and this x axis is not numeric",
                assertThrows(IllegalArgumentException.class, () -> Chart.render(Chart.options(s, Map.of("x_scale", 2)))).getMessage());
        assertEquals("chart: no option 'ylabel'; did you mean 'y_label'?",
                assertThrows(IllegalArgumentException.class, () -> Chart.options(s, Map.of("ylabel", "wrong"))).getMessage());
    }

    @Test
    void groupedBarsAllowNegativesButStackedBarsAndDuplicateNamesRefuse() {
        var s = Chart.y(Chart.x(Chart.spec("bar", Map.of("x", List.of("A", "B"), "y", List.of(-1, 2))), "x"), "y");
        assertEquals(2, Chart.render(s).split("<rect ", -1).length - 1);
        assertEquals("chart: stacked bars with negative values are refused (a naive stack overlaps); use grouped bars",
                assertThrows(IllegalArgumentException.class, () -> Chart.render(Chart.options(s, Map.of("stacked", true)))).getMessage());
        assertEquals("chart: category 'A' appears twice; aggregate before charting",
                assertThrows(IllegalArgumentException.class, () -> Chart.barXy(List.of("A", "A"), List.of(1, 2))).getMessage());
    }

    @Test
    void histogramIncludesMaximumAndPieUsesWholeCircleBranch() {
        var s = Chart.x(Chart.spec("histogram", Map.of("v", List.of(0, 1, 2))), "v");
        String hist = Chart.render(Chart.options(s, Map.of("bins", 2, "mark_keys", true)));
        assertTrue(hist.contains("data-series=\"v\" data-key=\"0..1\""));
        assertTrue(hist.contains("data-series=\"v\" data-key=\"1..2\""));
        String pie = Chart.pie(Map.of("x", List.of("A", "B"), "y", List.of(1, 0)), "x", "y");
        assertTrue(pie.contains("<circle "));
        assertTrue(pie.contains(">A 100%</text>"));
        assertTrue(pie.contains(">B 0%</text>"));
    }

    @Test
    void heatmapAndSparklineKeepGapAndEscapeSemantics() {
        String heat = Chart.heatmapGrid(List.of("r&"), List.of("x", "y", "z"), List.of(List.of(1, UNKNOWN, 5)));
        assertTrue(heat.contains("fill=\"#2166ac\""));
        assertTrue(heat.contains("fill=\"#eeeeee\""));
        assertTrue(heat.contains("fill=\"#b2182b\""));
        assertTrue(heat.contains(">r&amp;</text>"));
        assertTrue(Chart.sparkline(List.of(1, UNKNOWN, 2)).contains("d=\"M2 22 M118 2\""));
    }
}
