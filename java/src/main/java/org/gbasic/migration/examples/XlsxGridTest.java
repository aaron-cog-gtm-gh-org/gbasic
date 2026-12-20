package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;

import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.stdlib.Frame;
import org.gbasic.migration.stdlib.Grid;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;

public final class XlsxGridTest {
    private static final String SOURCE = "examples/xlsx_grid_test.bas";
    public static final String MESSY = "examples/fixtures/xlsx/messy.xlsx";

    private XlsxGridTest() {}

    public static void main(String[] args) {
        int status = new Report(SOURCE, System.out, System.err)
                .run(report -> render(report, GbXlsx.resolvePath(MESSY)));
        if (status != 0) System.exit(status);
    }

    private static void render(Report report, Path workbook) {
        GbXlsx wb = report.open(workbook, MESSY, 25);
        Grid grid = report.grid(wb, "Report");
        report.print("== the sheet's structure, as blank rows reveal it ==");
        report.blocks(grid);

        report.print("");
        report.print("== the automatic path: a guess, with its confidence and reasons ==");
        report.tables(grid, "  ", true);

        report.print("");
        report.print("== the spec path: exactly what it is told ==");
        var result = grid.extract(Map.of("header_row", 4, "header_rows", 2, "drop_totals", true));
        report.print("ok = " + result.get("ok") + "   data rows " + bounds(result));
        Frame frame = report.frame(result);
        report.print("columns: " + columns(frame));
        report.print("row count: " + frame.shape().get(0) + "   (6 data rows minus 2 totals)");
        for (var row : frame.toRows()) {
            report.print("  " + format(row.getOrDefault("Region", UNKNOWN))
                    + "  Q1 " + format(row.getOrDefault("Q1 Units", UNKNOWN))
                    + "/" + format(row.getOrDefault("Q1 Value", UNKNOWN))
                    + "   Q2 " + format(row.getOrDefault("Q2 Units", UNKNOWN))
                    + "/" + format(row.getOrDefault("Q2 Value", UNKNOWN)));
        }

        report.print("");
        report.print("== the totals are gone from the data, so the sum is the data's own ==");
        report.print("sum of Q1 Units   = " + format(report.sum(frame, "Q1 Units", 73, 32)));
        report.print("sheet's TOTAL row = " + format(grid.at(11, 1)));

        report.print("");
        report.print("== anchoring by content, not row number ==");
        Frame adjustments = report.frame(grid.extract(Map.of("starts", "Adjustments", "header_row", 16)));
        report.print("second table columns: " + columns(adjustments));
        report.print("second table rows:    " + adjustments.shape().get(0));

        report.print("");
        report.print("== a clean sheet needs no spec at all ==");
        for (var table : report.grid(wb, "Clean").tables()) {
            report.print("  confidence " + table.get("confidence") + "  columns: " + columns(report.frame(table)));
        }

        report.print("");
        report.print("== a spec that matches nothing REPORTS, it does not guess ==");
        var miss = grid.extract(Map.of("starts", "No Such Section"));
        report.print("ok = " + miss.get("ok") + "   message = " + miss.get("message"));
    }

    public static String columns(Frame frame) {
        return String.join(" | ", frame.columns());
    }

    public static String bounds(Map<String, Object> table) {
        return table.get("first_row") + ".." + table.get("last_row");
    }

    public static final class Report {
        private static final String NOT_ZIP = "xlsx: not a ZIP container (no end-of-central-directory record)";
        private final String source;
        private final PrintStream out;
        private final PrintStream err;
        private final Set<String> warnings = new HashSet<>();

        public Report(String source, PrintStream out, PrintStream err) {
            this.source = source;
            this.out = out;
            this.err = err;
        }

        public int run(Consumer<Report> body) {
            try {
                body.accept(this);
                return 0;
            } catch (Failure error) {
                GbPrint.print(err, error.getMessage());
                return 1;
            }
        }

        public void print(String line) {
            GbPrint.print(out, line);
        }

        public GbXlsx open(Path path, String relative, int line) {
            try (var zip = new ZipFile(path.toFile())) {
                return GbXlsx.open(path);
            } catch (ZipException error) {
                String message = switch (error.getMessage()) {
                    case "zip END header not found", "zip file is empty" -> NOT_ZIP;
                    default -> "xlsx: invalid ZIP container";
                };
                throw fail(line, 3, message);
            } catch (IOException | UncheckedIOException error) {
                throw fail(line, 3, "xlsx.open: cannot read " + relative);
            } catch (IllegalArgumentException error) {
                throw fail(line, 3, error.getMessage());
            }
        }

        public Grid grid(GbXlsx workbook, String sheet) {
            try {
                return Grid.ofWithNativeNumbers(workbook, sheet);
            } catch (IllegalArgumentException error) {
                if (!error.getMessage().startsWith("xlsx: no such sheet: ")) throw error;
                throw new Failure("runtime error at stdlib/grid.bas:62:9: " + error.getMessage());
            }
        }

        public Frame frame(Map<String, Object> result) {
            if (result.get("frame") instanceof Frame frame) return frame;
            throw new Failure("runtime error at stdlib/frame.bas:82:9: keys: argument must be a record");
        }

        public void blocks(Grid grid) {
            for (var block : grid.blocks()) print("  rows " + block.firstRow() + ".." + block.lastRow());
        }

        public void tables(Grid grid, String space, boolean showColumns) {
            for (var table : grid.tables()) {
                Object header = table.get("header_row");
                print("  rows " + bounds(table) + space + "confidence " + table.get("confidence")
                        + space + (header == UNKNOWN ? "(no header)" : "header row " + header));
                for (Object note : (List<?>) table.get("notes")) print("      ! " + note);
                if (showColumns && table.get("frame") instanceof Frame frame) {
                    print("      columns: " + columns(frame));
                }
            }
        }

        public Object sum(Frame frame, String column, int line, int col) {
            List<Object> values = frame.values().get(column);
            if (values == null) throw fail(line, col, "sum expects a numeric array");
            var present = new ArrayList<>();
            for (Object item : values) if (item != UNKNOWN && item != NOTHING) present.add(item);
            int missing = values.size() - present.size();
            if (missing > 0) {
                if (present.isEmpty()) {
                    warn(line, col, 2111, "sum has nothing to work with: all " + missing
                            + " values are absent, so the answer is `unknown`");
                    return UNKNOWN;
                }
                warn(line, col, 2111, "sum skipped " + missing + " absent value" + (missing == 1 ? "" : "s")
                        + " of " + values.size() + ", so the answer is over the " + present.size()
                        + " that are present -- wrap the list in present() to say you meant that");
            }
            if (present.isEmpty()) throw fail(line, col, "sum expects a non-empty array");
            var numbers = new ArrayList<GbNumber>();
            BigDecimal backedTotal = null;
            for (int i = 0; i < present.size(); i++) {
                Object item = present.get(i);
                if (item instanceof BigDecimal decimal) {
                    backedTotal = backedTotal == null ? decimal : backedTotal.add(decimal);
                    continue;
                }
                if (!(item instanceof GbNumber number)) {
                    String kind = item instanceof String ? "a string" : item instanceof Boolean ? "a boolean"
                            : item instanceof GbDuration ? "a duration" : "a datetime";
                    throw fail(line, col, "sum expects a numeric array; element " + i + " is " + kind);
                }
                numbers.add(number);
            }
            if (backedTotal != null) {
                double nonFinite = 0;
                for (var item : numbers) {
                    if (item.kind() != GbNumber.Kind.INEXACT) {
                        backedTotal = backedTotal.add(item.exactValue());
                    } else {
                        double binary = item.doubleValue();
                        if (Double.isFinite(binary)) backedTotal = backedTotal.add(new BigDecimal(binary));
                        else nonFinite += binary;
                    }
                }
                return Double.isFinite(nonFinite) ? backedTotal : GbNumber.inexact(nonFinite);
            }
            if (numbers.stream().allMatch(n -> n.kind() == GbNumber.Kind.INTEGER)) {
                GbNumber total = GbNumber.integer(0);
                for (var item : numbers) {
                    total = total.calculate(GbNumber.Operator.ADD, item, ignored -> {});
                    if (total.kind() == GbNumber.Kind.INEXACT) break;
                }
                if (total.kind() != GbNumber.Kind.INEXACT) return total;
                warn(line, col, 2112, "this sum of exact integers does not fit a whole number the runtime can hold,"
                        + " so the answer is approximate from here on");
            }
            double total = 0;
            for (var item : numbers) total += item.doubleValue();
            return GbNumber.inexact(total);
        }

        public void warn(int line, int column, int code, String message) {
            String site = source + ":" + line + ":" + column;
            if (warnings.add(site + ":" + code)) GbPrint.print(err, "warning: " + message + " at " + site + " [" + code + "]");
        }

        public RuntimeException fail(int line, int column, String message) {
            return new Failure("runtime error at " + source + ":" + line + ":" + column + ": " + message);
        }

        private static final class Failure extends RuntimeException {
            private Failure(String message) {
                super(message);
            }
        }
    }
}
