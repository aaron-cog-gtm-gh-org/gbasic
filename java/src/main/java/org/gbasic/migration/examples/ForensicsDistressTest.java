package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Supplier;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbFiles;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.stdlib.Forensics;
import org.gbasic.migration.stdlib.Fundamentals;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbText.concat;

public final class ForensicsDistressTest {
    private static final String SOURCE = "examples/forensics_distress_test.bas";
    static final String APPLE = "companyfacts_CIK0000320193.json";
    static final String FORENSICS_SOURCE = "examples/../stdlib/forensics.bas";
    static final String FIXTURE_DIR = "examples/fixtures/edgar/";

    private ForensicsDistressTest() {}

    public static void main(String[] args) {
        launch(ForensicsDistressTest::run);
    }

    private static void run(Path root, PrintStream out) {
        var aapl = new Fixtures(root, SOURCE).facts(APPLE, 8, 43, 46);
        var z = model(SOURCE, 46, () -> Forensics.altman(aapl));
        int zi = last(z);
        Object end = at(z, "end", zi, SOURCE, 48, 17);
        GbPrint.print(out, concat("altman Z\" AAPL ", end));
        GbPrint.print(out, "  x1_wc=" + r4(z.get("x1_working_capital").get(zi))
                + " x2_re=" + r4(z.get("x2_retained_earnings").get(zi)) + " x3_ebit=" + r4(z.get("x3_ebit").get(zi))
                + " x4_bookeq=" + r4(z.get("x4_book_equity").get(zi)));
        GbPrint.print(out, concat("  zscore=", r4(z.get("zscore").get(zi)), " zone=", z.get("zone").get(zi)));
        GbPrint.print(out, concat("  ingredients ", end, ": ca=", fyAt(aapl, "current_assets", end),
                " cl=", fyAt(aapl, "current_liabilities", end), " ta=", fyAt(aapl, "total_assets", end)));
        GbPrint.print(out, concat("    re=", fyAt(aapl, "retained_earnings", end),
                " ebit=", fyAt(aapl, "operating_income", end), " book_equity=", fyAt(aapl, "book_equity", end),
                " total_liabilities=", fyAt(aapl, "total_liabilities", end)));

        var prices = GbValues.record("date", List.of(end), "close", List.of(GbNumber.parse("250.0")));
        var classic = model(SOURCE, 59, () -> Forensics.altmanClassic(aapl, prices));
        int ci = last(classic);
        GbPrint.print(out, concat("altman classic Z AAPL ", end, " (synthetic close=250)"));
        GbPrint.print(out, concat("  x4_mkt=", r4(at(classic, "x4_market_equity", ci, SOURCE, 62, 50)),
                " x5_sales=", r4(classic.get("x5_sales").get(ci)), " zscore=", r4(classic.get("zscore").get(ci)),
                " zone=", classic.get("zone").get(ci)));

        var dilution = model(SOURCE, 65, () -> Forensics.dilution(aapl));
        int di = last(dilution);
        GbPrint.print(out, concat("dilution AAPL ", at(dilution, "end", di, SOURCE, 67, 38),
                " prior=", dilution.get("prior_end").get(di)));
        GbPrint.print(out, concat("  shares=", dilution.get("shares").get(di), " prior_shares=", dilution.get("prior_shares").get(di),
                " shares_change=", dilution.get("shares_change").get(di)));
        GbPrint.print(out, concat("  sbc=", dilution.get("sbc").get(di), " buybacks=", dilution.get("buybacks").get(di),
                " net=", dilution.get("net").get(di)));
    }

    private static String r4(Object value) {
        return value == UNKNOWN ? "unknown" : GbPrint.format(((GbNumber) value).round(4));
    }

    static Object fyAt(Map<String, ?> facts, String concept, Object end) {
        if (!(Fundamentals.series(facts, concept) instanceof Map<?, ?> frame)) return UNKNOWN;
        var ends = (List<?>) frame.get("end");
        var periods = (List<?>) frame.get("fp");
        for (int i = 0; i < ends.size(); i++) {
            if (end.equals(ends.get(i)) && "FY".equals(periods.get(i))) {
                return ((List<?>) frame.get("value")).get(i);
            }
        }
        return UNKNOWN;
    }

    static int last(Map<String, List<Object>> frame) {
        return frame.get("end").size() - 1;
    }

    static Object at(Map<String, ? extends List<?>> frame, String key, int index, String source, int line, int column) {
        List<?> values = frame.get(key);
        if (index < 0 || index >= values.size()) throw error(source, line, column, "array index out of range");
        return values.get(index);
    }

    static String round(Object value, int places, String source, int line, int column) {
        if (!(value instanceof GbNumber number)) throw error(source, line, column, "round expects a number");
        return GbPrint.format(number.round(places));
    }

    static GbError error(String source, int line, int column, String message) {
        return locatedError(source, line, column, message, 1003);
    }

    private static GbError locatedError(String source, long line, long column, String message, long code) {
        return new GbError(message, code, source, line, column);
    }

    static <T> T model(String source, int line, Supplier<T> call) {
        try {
            return call.get();
        } catch (GbError failure) {
            if (!failure.source().equals("stdlib/fundamentals.bas")) throw failure;
            throw locatedError("examples/../" + failure.source(), failure.line(), failure.column(),
                    failure.getMessage() + "\n  in library forensics\n  in main  " + source + ":" + line + ":5",
                    failure.code());
        }
    }

    static void launch(BiConsumer<Path, PrintStream> program) {
        try {
            Forensics.withSourcePath(FORENSICS_SOURCE,
                    () -> program.accept(Path.of(System.getProperty("gbasic.repo.root", ".")), System.out));
        } catch (GbError failure) {
            String message = failure.getMessage();
            if (!failure.source().isEmpty()) {
                message = "runtime error at " + failure.source() + ":" + failure.line() + ":" + failure.column()
                        + ": " + message;
            }
            GbPrint.print(System.err, message);
            System.exit(1);
        }
    }

    @SuppressWarnings("unchecked")
    static Map<String, ?> record(Object value) {
        return (Map<String, ?>) value;
    }

    static Object member(Object value, String key, String source, int line, int column) {
        if (!(value instanceof Map<?, ?> map)) {
            throw error(source, line, 5, "field access expects a record");
        }
        if (!map.containsKey(key)) throw error(source, line, column, "unknown record field: " + key);
        return map.get(key);
    }

    static final class Fixtures {
        private final GbFiles files;
        private final String source;
        private final Set<Integer> bomSites = new HashSet<>();

        Fixtures(Path root, String source) {
            this.files = new GbFiles(root, source, 5);
            this.source = source;
        }

        Object decode(String name, int line, int callLine) {
            try {
                String text = new String(files.read(FIXTURE_DIR + name, line), StandardCharsets.UTF_8);
                if (text.startsWith("\ufeff")) {
                    if (bomSites.add(line)) {
                        GbPrint.print(System.err, "warning: read_lines: the text begins with a UTF-8 byte-order mark "
                                + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                                + source + ":" + line + ":5 [2132]");
                    }
                    text = text.substring(1);
                }
                if (text.endsWith("\n")) text = text.substring(0, text.length() - 1);
                if (text.endsWith("\r")) text = text.substring(0, text.length() - 1);
                return GbCodec.decode(text.replace("\r\n", "\n"));
            } catch (IOException failure) {
                throw new GbError(failure.getMessage() + stack(line, callLine));
            } catch (GbError failure) {
                throw error(source, line, 5, failure.getMessage() + stack(line, callLine));
            }
        }

        Map<String, ?> facts(String name, int line, int callLine, int modelLine) {
            return factsRecord(decode(name, line, callLine), modelLine);
        }

        Map<String, ?> factsRecord(Object value, int modelLine) {
            if (!(value instanceof Map<?, ?> root)) {
                if (value instanceof List<?>) throw factsError(64, 20, modelLine, "indexing an array expected number but got string");
                throw factsError(63, 9, modelLine, "field access expects a record");
            }
            if (!root.containsKey("facts")) throw factsError(63, 21, modelLine, "unknown record field: facts");
            Object taxonomy = root.get("facts");
            if (!(taxonomy instanceof Map<?, ?> tags)) {
                if (taxonomy instanceof List<?>) throw factsError(64, 20, modelLine, "indexing an array expected number but got string");
                String hint = taxonomy instanceof String ? "; use mid for part of a string" : "";
                throw factsError(64, 20, modelLine, "indexing expected array or record but got " + GbKinds.type(taxonomy) + hint);
            }
            if (!(tags.get("us-gaap") instanceof Map<?, ?>)) {
                throw factsError(67, 13, modelLine, "has: first argument must be a record");
            }
            return record(root);
        }

        private GbError factsError(int line, int column, int modelLine, String message) {
            return error("examples/../stdlib/fundamentals.bas", line, column,
                    message + "\n  in library forensics\n  in main  " + source + ":" + modelLine + ":5");
        }

        Map<String, ?> submissions(String name, int line) {
            Object decoded = decode(name, line, 0);
            if (!(decoded instanceof Map<?, ?>)) {
                throw error(FORENSICS_SOURCE, 681, 9, "has: first argument must be a record");
            }
            return record(decoded);
        }

        private String stack(int line, int callLine) {
            if (callLine == 0) return "";
            return "\n  in load_facts  " + source + ":" + line + ":5\n  in main  " + source + ":" + callLine + ":5";
        }
    }
}
