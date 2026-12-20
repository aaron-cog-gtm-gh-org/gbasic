package org.gbasic.migration.examples;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbKinds;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.AriDiscover;

/**
 * Port of {@code examples/ari_discover_infer.bas}.
 */
public final class AriDiscoverInfer {
    private static final String SOURCE = "examples/ari_discover_infer.bas";

    private AriDiscoverInfer() {}

    public static void main(String[] args) {
        try {
            run(AriDiscoverInput.CWD, args);
        } catch (GbError error) {
            AriDiscoverInput.fail(error);
        }
    }

    @SuppressWarnings("unchecked")
    static void run(Path cwd, String[] args) {
        String dir = "examples/fixtures/ari_discover/";
        GbNumber want = GbNumber.integer(8);
        if (args != null && args.length > 0) {
            want = parseCount(args[0]);
        }

        byte[] truthText = AriDiscoverInput.readBytes(cwd, dir + "truth.json", SOURCE, 24, 5);
        if (truthText.length >= 3 && truthText[0] == (byte) 0xef && truthText[1] == (byte) 0xbb
                && truthText[2] == (byte) 0xbf) {
            GbPrint.print(System.err, "warning: decode: the text begins with a UTF-8 byte-order mark "
                    + "(EF BB BF, written by Windows tools before the first character); it was skipped at "
                    + SOURCE + ":24:5 [2132]");
        }
        Object truth;
        try {
            truth = GbCodec.decode(truthText);
        } catch (GbError error) {
            throw error(error.getMessage(), 24, 5);
        }
        List<Map<String, Object>> sources = new ArrayList<>();
        if (GbNumber.integer(0).compare(want) == GbNumber.Order.LESS) {
            Object truthSources = field(truth, "sources", 28, 14, 27);
            if (truthSources instanceof List<?> list) {
                for (int i = 0; i < list.size() && GbNumber.integer(i).compare(want) == GbNumber.Order.LESS; i++) {
                    Object src = list.get(i);
                    String path = dir + GbPrint.format(field(src, "file", 29, 27, 45));
                    if (path.indexOf('\0') >= 0) {
                        throw new GbError("file modifier: a path cannot contain an interior NUL byte",
                                1004, SOURCE, 29, 13);
                    }
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", field(src, "id", 30, 33, 51));
                    item.put("text", AriDiscoverInput.read(cwd, path, SOURCE, 30, 13));
                    sources.add(item);
                }
            } else if (truthSources instanceof Map<?, ?> record) {
                if (!record.isEmpty()) throw error("indexing a record expected string but got number", 29, 42);
            } else if (truthSources instanceof String text) {
                if (!text.isEmpty()) {
                    throw error("indexing expected array or record but got string; use mid for part of a string", 29, 42);
                }
            } else {
                throw error("count: argument must be a string, array, or record", 28, 14);
            }
        }

        for (boolean allow : new boolean[] {false, true}) {
            Map<String, Object> opts = new LinkedHashMap<>();
            opts.put("allow_fixed_columns", allow);
            Map<String, Object> p = AriDiscover.infer(sources, opts);
            GbPrint.print("=== allow_fixed_columns: " + GbPrint.format(allow) + " ===");
            if (!Boolean.TRUE.equals(p.get("ok"))) {
                GbPrint.print("  refused: " + p.get("message"));
                GbPrint.print("");
                continue;
            }
            GbPrint.print(p.get("spec"));
            GbPrint.print("");
            Map<String, Object> sc = (Map<String, Object>) p.get("scorecard");
            GbPrint.print("  sources parsed        " + GbPrint.format(sc.get("parsed"))
                    + "/" + GbPrint.format(sc.get("sources")));
            GbPrint.print("  rows extracted        " + GbPrint.format(sc.get("rows")));
            GbPrint.print("  unknown rate          " + GbPrint.format(sc.get("unknown_rate")));
            GbPrint.print("  positional dependence " + GbPrint.format(sc.get("positional_dependence")));
            GbPrint.print("  anchor stability      " + GbPrint.format(sc.get("anchor_stability"))
                    + "   (" + GbPrint.format(sc.get("layouts")) + " distinct column layouts)");
            GbPrint.print("  not computable        " + GbText.join((List<?>) sc.get("not_computable"), ", "));
            for (Map<String, Object> q : (List<Map<String, Object>>) p.get("questions")) {
                GbPrint.print("  QUESTION [" + q.get("field") + "] " + q.get("why"));
                for (Object opt : (List<?>) q.get("options")) {
                    GbPrint.print("      - " + opt);
                }
            }
            GbPrint.print("");
        }
    }

    private static GbNumber parseCount(String arg) {
        String text = arg.replaceFirst("^[ \\t\\n\\r\\f\\x0b]+", "");
        if (text.matches("(?i)[+-]?nan(?:\\([a-z0-9_]*\\))?")) {
            return GbNumber.inexact(Double.NaN);
        }
        if (text.matches("(?i)[+-]?inf(?:inity)?")) {
            return GbNumber.inexact(text.startsWith("-") ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY);
        }
        if (text.matches("(?i)[+-]?0x(?:[a-f0-9]+(?:\\.[a-f0-9]*)?|\\.[a-f0-9]+)(?:p[+-]?[0-9]+)?")) {
            return GbNumber.inexact(Double.parseDouble(text.toLowerCase(Locale.ROOT).contains("p")
                    ? text : text + "p0"));
        }
        try {
            if (!text.equals(text.strip())) throw new NumberFormatException();
            return GbNumber.parse(text);
        } catch (NumberFormatException ignored) {
            throw error("number conversion failed: invalid numeric string", 20, 9);
        }
    }

    private static Object field(Object value, String field, int line, int recordColumn, int fieldColumn) {
        if (value instanceof List<?> rows) {
            List<Object> projected = new ArrayList<>(rows.size());
            for (int i = 0; i < rows.size(); i++) {
                Object row = rows.get(i);
                if (!(row instanceof Map<?, ?> record)) {
                    throw error("projection `." + field + "` expects every element to be a record; element "
                            + i + " is " + kindPhrase(row), line, recordColumn);
                }
                projected.add(record.containsKey(field) ? record.get(field) : GbPrint.Missing.UNKNOWN);
            }
            return projected;
        }
        if (!(value instanceof Map<?, ?> record)) {
            throw error("field access expects a record", line, recordColumn);
        }
        if (!record.containsKey(field)) throw error("unknown record field: " + field, line, fieldColumn);
        return record.get(field);
    }

    private static String kindPhrase(Object value) {
        if (value instanceof GbPrint.Missing) return GbPrint.format(value);
        String kind = value instanceof Number ? "number" : GbKinds.type(value);
        return (value instanceof List<?> ? "an " : "a ") + kind;
    }

    private static GbError error(String message, int line, int column) {
        return new GbError(message, 1003, SOURCE, line, column);
    }
}
