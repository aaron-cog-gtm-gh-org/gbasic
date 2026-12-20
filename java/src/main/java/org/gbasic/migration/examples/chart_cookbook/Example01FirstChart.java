package org.gbasic.migration.examples.chart_cookbook;

import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Chart;

import java.io.PrintStream;
import java.nio.file.Path;
import java.util.List;

public final class Example01FirstChart {
    private Example01FirstChart() {}

    public static void main(String[] args) {
        GbFiles.launch(Example01FirstChart::run);
    }

    static void run(Path root, PrintStream out) throws GbFiles.Failure {
        String svg = Chart.lineXy(List.of(1, 2, 3, 4, 5), List.of(3, 5, 4, 7, 6));
        GbPrint.print(out, svg.substring(0, svg.offsetByCodePoints(0, 44)));
        GbPrint.print(out, svg.codePointCount(0, svg.length()) + " chars of SVG in total");

        GbFiles files = new GbFiles(root, "examples/chart_cookbook/01_first_chart.bas", 5);
        String file = "examples/chart_cookbook/tmp_first.svg";
        files.write(file, svg, 18);
        GbPrint.print(out, "saved: " + files.fileSize(file, 19) + " bytes");
        files.delete(file, 20);
    }
}
