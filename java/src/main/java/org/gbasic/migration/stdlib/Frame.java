package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbConsole;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Frame {
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)");
    private static final Pattern IDENTIFIER_NUMBER = Pattern.compile("[+-]?(?:0[0-9]+|[0-9]{16,})");
    private final Map<String, List<Object>> fields;

    public Frame(Map<String, ? extends List<?>> columns) {
        var copied = new LinkedHashMap<String, List<Object>>();
        columns.forEach((name, cells) -> copied.put(name, List.copyOf(cells)));
        fields = Collections.unmodifiableMap(copied);
    }

    public Map<String, List<Object>> values() {
        return fields;
    }

    public List<String> columns() {
        return List.copyOf(fields.keySet());
    }

    public List<Integer> shape() {
        return List.of(rows(), fields.size());
    }

    private int rows() {
        return fields.isEmpty() ? 0 : fields.values().iterator().next().size();
    }

    public Map<String, String> dtypes() {
        var types = new LinkedHashMap<String, String>();
        fields.forEach((name, values) -> types.put(name, values.stream().filter(value -> !absent(value))
                .findFirst().map(Frame::type).orElse("unknown")));
        return Collections.unmodifiableMap(types);
    }

    static boolean absent(Object value) {
        return value == UNKNOWN || value == NOTHING;
    }

    static String type(Object value) {
        if (value instanceof GbNumber || value instanceof Number) return "number";
        if (value instanceof String) return "text";
        if (value instanceof Money) return "money";
        if (value instanceof GbDateTime) return "datetime";
        if (value instanceof GbDuration) return "duration";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof List<?>) return "array";
        if (value instanceof Map<?, ?>) return "record";
        if (value == NOTHING) return "nothing";
        if (value == UNKNOWN) return "unknown";
        throw new IllegalArgumentException("Not a gBASIC frame value: " + value);
    }

    public Frame head(int n) {
        var out = new LinkedHashMap<String, List<Object>>();
        fields.forEach((name, column) -> out.put(name, column.subList(0, Math.min(Math.max(n, 0), column.size()))));
        return new Frame(out);
    }

    private Map<String, Object> row(int index) {
        var row = new LinkedHashMap<String, Object>();
        fields.forEach((name, column) -> row.put(name, column.get(index)));
        return Collections.unmodifiableMap(row);
    }

    public List<Map<String, Object>> toRows() {
        var out = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < rows(); i++) out.add(row(i));
        return List.copyOf(out);
    }

    public static Frame fromRows(List<? extends Map<String, ?>> rows) {
        var out = new LinkedHashMap<String, List<Object>>();
        if (!rows.isEmpty()) {
            for (String name : rows.get(0).keySet()) {
                var column = new ArrayList<Object>();
                for (Map<String, ?> row : rows) column.add(row.containsKey(name) ? row.get(name) : UNKNOWN);
                out.put(name, column);
            }
        }
        return new Frame(out);
    }

    public record Field(String name, UnaryOperator<Object> convert, Object defaultValue) {}

    public record RowShape(List<Field> fields) {
        public RowShape {
            fields = List.copyOf(fields);
        }
    }

    public record ShapeWarning(int code, String field) {}

    public List<Map<String, Object>> toRows(RowShape shape, java.util.function.Consumer<ShapeWarning> warnings) {
        return shaped("to_rows", shape, warnings, false);
    }

    public Frame conform(RowShape shape, java.util.function.Consumer<ShapeWarning> warnings) {
        return shapedFrame(shape, shaped("conform", shape, warnings, false));
    }

    private static Frame shapedFrame(RowShape shape, List<Map<String, Object>> rows) {
        var out = new LinkedHashMap<String, List<Object>>();
        for (Field field : shape.fields()) {
            out.put(field.name(), rows.stream().map(row -> row.get(field.name())).toList());
        }
        return new Frame(out);
    }

    private static String loose(String name) {
        return GbConsole.lower(name.replace(" ", "").replace("_", ""));
    }

    private Map<String, String> match(String verb, RowShape shape) {
        var result = new LinkedHashMap<String, String>();
        for (Field field : shape.fields()) {
            if (fields.containsKey(field.name())) result.put(field.name(), field.name());
        }
        var allFields = shape.fields().stream().map(Field::name).toList();
        for (String f : allFields) {
            if (fields.containsKey(f)) continue;
            for (String c : fields.keySet()) {
                if (allFields.contains(c) || !loose(c).equals(loose(f))) continue;
                for (var entry : result.entrySet()) {
                    if (entry.getValue().equals(c)) {
                        throw new IllegalArgumentException(verb + ": the column '" + c + "' matches both '"
                                + entry.getKey() + "' and '" + f + "'");
                    }
                }
                if (result.containsKey(f)) {
                    throw new IllegalArgumentException(verb + ": columns '" + result.get(f) + "' and '" + c
                            + "' both match the field '" + f + "'");
                }
                result.put(f, c);
            }
        }
        return result;
    }

    private List<Map<String, Object>> shaped(String verb, RowShape shape,
            java.util.function.Consumer<ShapeWarning> warnings, boolean csv) {
        var matched = match("frame." + verb, shape);
        for (String name : fields.keySet()) {
            if (!matched.containsValue(name)) warnings.accept(new ShapeWarning(2126, name));
        }
        for (Field field : shape.fields()) {
            if (!matched.containsKey(field.name())) warnings.accept(new ShapeWarning(2127, field.name()));
        }
        var out = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < rows(); i++) {
            var row = new LinkedHashMap<String, Object>();
            for (Field field : shape.fields()) {
                String column = matched.get(field.name());
                Object cell = column == null ? field.defaultValue() : fields.get(column).get(i);
                try {
                    row.put(field.name(), column == null ? cell : field.convert().apply(cell));
                } catch (RuntimeException e) {
                    throw new IllegalArgumentException("frame." + verb + ": " + (csv ? "CSV " : "")
                            + "row " + (i + 1) + ": " + e.getMessage(), e);
                }
            }
            out.add(Collections.unmodifiableMap(row));
        }
        return List.copyOf(out);
    }

    public Frame select(List<String> names) {
        var out = new LinkedHashMap<String, List<Object>>();
        for (String name : names) if (fields.containsKey(name)) out.put(name, fields.get(name));
        return new Frame(out);
    }

    public Frame drop(List<String> names) {
        return select(fields.keySet().stream().filter(name -> !names.contains(name)).toList());
    }

    public Frame rename(Map<String, String> mapping) {
        var out = new LinkedHashMap<String, List<Object>>();
        fields.forEach((name, values) -> out.put(mapping.getOrDefault(name, name), values));
        return new Frame(out);
    }

    private Frame take(List<Integer> indices) {
        var out = new LinkedHashMap<String, List<Object>>();
        fields.forEach((name, values) -> out.put(name, indices.stream().map(values::get).toList()));
        return new Frame(out);
    }

    public Frame filter(Predicate<Map<String, Object>> predicate) {
        var indices = new ArrayList<Integer>();
        for (int i = 0; i < rows(); i++) if (predicate.test(row(i))) indices.add(i);
        return take(indices);
    }

    public Frame withColumn(String name, Function<Map<String, Object>, Object> fn) {
        return replaceColumn(name, toRows().stream().map(fn).toList());
    }

    private Frame replaceColumn(String name, List<Object> values) {
        var out = new LinkedHashMap<>(fields);
        out.put(name, values);
        return new Frame(out);
    }

    public Frame coerce(String name, String typename) {
        return replaceColumn(name, fields.get(name).stream().map(value -> {
            if (absent(value)) return value;
            if (!typename.equals("number")) return GbPrint.format(value);
            if (type(value).equals("number")) return value;
            String text = GbConsole.trim(GbPrint.format(value));
            return DECIMAL.matcher(text).matches() ? GbNumber.parse(text) : UNKNOWN;
        }).toList());
    }

    public Frame fillMissing(String name, Object replacement) {
        return replaceColumn(name, fields.get(name).stream().map(value -> absent(value) ? replacement : value).toList());
    }

    public Frame dropMissing() {
        return filter(row -> row.values().stream().noneMatch(Frame::absent));
    }

    public Frame dedupe() {
        if (rows() == 0) return head(0);
        var unique = new ArrayList<Map<String, Object>>();
        for (var row : toRows()) if (unique.stream().noneMatch(other -> sameValue(row, other))) unique.add(row);
        return fromRows(unique);
    }

    private static boolean sameValue(Object a, Object b) {
        if (a instanceof GbNumber x && b instanceof GbNumber y) {
            return x.compare(y) == GbNumber.Order.EQUAL || Double.isNaN(x.doubleValue()) && Double.isNaN(y.doubleValue());
        }
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!sameValue(x.get(i), y.get(i))) return false;
            return true;
        }
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) {
            return x.keySet().equals(y.keySet())
                    && x.entrySet().stream().allMatch(entry -> sameValue(entry.getValue(), y.get(entry.getKey())));
        }
        return a.equals(b);
    }

    public Frame sortBy(String by) {
        return sortBy(List.of(by), List.of());
    }

    public Frame sortBy(List<String> by, List<String> descending) {
        if (rows() == 0) return head(0);
        for (String name : by) {
            String kind = null;
            Object first = null;
            for (Object value : fields.getOrDefault(name, List.of())) {
                if (absent(value)) continue;
                String next = type(value);
                if (next.equals("array") || next.equals("record")) {
                    throw new IllegalArgumentException("sort by `" + name + "` supports only scalar array values");
                }
                if (kind != null && !kind.equals(next)) {
                    throw new IllegalArgumentException("sort by `" + name + "` requires ordinary values to have the same type");
                }
                if (first == null) first = value;
                if (value instanceof Money money) money.compareTo((Money) first);
                if (value instanceof GbDuration duration) duration.totalSeconds();
                kind = next;
            }
        }
        var indices = new ArrayList<Integer>();
        for (int i = 0; i < rows(); i++) indices.add(i);
        indices.sort((i, j) -> {
            for (String name : by) {
                List<Object> column = fields.get(name);
                if (column == null) continue;
                Object a = column.get(i);
                Object b = column.get(j);
                if (absent(a) || absent(b)) {
                    if (absent(a) != absent(b)) return absent(a) ? 1 : -1;
                } else {
                    int cmp = scalarCompare(a, b);
                    if (cmp != 0) return descending.contains(name) ? -cmp : cmp;
                }
            }
            return 0;
        });
        return take(indices);
    }

    private static int scalarCompare(Object a, Object b) {
        if (a instanceof GbNumber x && b instanceof GbNumber y) {
            return switch (x.compare(y)) {
                case LESS -> -1;
                case GREATER -> 1;
                case EQUAL -> 0;
                case UNORDERED -> Double.compare(x.doubleValue(), y.doubleValue());
            };
        }
        if (a instanceof Number x && b instanceof Number y) return Double.compare(x.doubleValue(), y.doubleValue());
        if (a instanceof Money x && b instanceof Money y) return x.compareTo(y);
        if (a instanceof GbDateTime x && b instanceof GbDateTime y) return x.value().compareTo(y.value());
        if (a instanceof GbDuration x && b instanceof GbDuration y) return Long.compare(x.totalSeconds(), y.totalSeconds());
        if (a instanceof Boolean x && b instanceof Boolean y) return Boolean.compare(x, y);
        if (a instanceof String x && b instanceof String y) {
            return Integer.signum(java.util.Arrays.compareUnsigned(
                    x.getBytes(StandardCharsets.UTF_8), y.getBytes(StandardCharsets.UTF_8)));
        }
        throw new IllegalArgumentException("Cannot compare " + a + " and " + b);
    }

    private record NumberSignature(GbNumber.Kind kind, Object value) {}
    private record RecordEntry(String name, Object value) {}

    private static Object signature(Object value, boolean topLevel) {
        if (value instanceof GbNumber n) {
            if (topLevel && n.compare(GbNumber.inexact(n.doubleValue())) == GbNumber.Order.EQUAL) {
                return new NumberSignature(GbNumber.Kind.INEXACT, Double.doubleToRawLongBits(n.doubleValue()));
            }
            return new NumberSignature(n.kind(), n.kind() == GbNumber.Kind.INEXACT
                    ? Double.doubleToRawLongBits(n.doubleValue()) : n.exactValue());
        }
        if (value instanceof List<?> list) return list.stream().map(item -> signature(item, false)).toList();
        if (value instanceof Map<?, ?> map) return map.entrySet().stream()
                .map(entry -> new RecordEntry((String) entry.getKey(), signature(entry.getValue(), false))).toList();
        return value;
    }

    public Frame summarize(String by, Map<String, Function<Frame, Object>> aggregations) {
        var out = new LinkedHashMap<String, List<Object>>();
        out.put(by, new ArrayList<>());
        aggregations.keySet().forEach(name -> out.put(name, new ArrayList<>()));
        if (rows() != 0) {
            var keys = fields.get(by);
            for (List<Integer> indices : index(keys).values()) {
                out.get(by).add(keys.get(indices.get(0)));
                Frame group = take(indices);
                aggregations.forEach((name, fn) -> out.get(name).add(fn.apply(group)));
            }
        }
        return new Frame(out);
    }

    private static Map<Object, List<Integer>> index(List<Object> keys) {
        var result = new LinkedHashMap<Object, List<Integer>>();
        for (int i = 0; i < keys.size(); i++) {
            result.computeIfAbsent(signature(keys.get(i), true), unused -> new ArrayList<>()).add(i);
        }
        return result;
    }

    public Frame join(Frame right, String key) {
        var out = new LinkedHashMap<String, List<Object>>();
        fields.keySet().forEach(name -> out.put(name, new ArrayList<>()));
        var rightNames = new LinkedHashMap<String, String>();
        for (String name : right.fields.keySet()) {
            if (name.equals(key)) continue;
            String outputName = out.containsKey(name) ? name + "_right" : name;
            out.put(outputName, new ArrayList<>());
            rightNames.put(name, outputName);
        }
        if (rows() == 0 || right.rows() == 0) return new Frame(out);
        var leftIndices = new ArrayList<Integer>();
        var rightIndices = new ArrayList<Integer>();
        var matching = index(right.fields.get(key));
        var leftKeys = fields.get(key);
        for (int i = 0; i < leftKeys.size(); i++) {
            for (int j : matching.getOrDefault(signature(leftKeys.get(i), true), List.of())) {
                leftIndices.add(i);
                rightIndices.add(j);
            }
        }
        out.putAll(take(leftIndices).fields);
        Frame rightRows = right.take(rightIndices);
        rightNames.forEach((name, destination) -> out.put(destination, rightRows.fields.get(name)));
        return new Frame(out);
    }

    private record CsvRecord(int line, List<String> cells) {}

    public static Frame readCsv(Path path) throws IOException {
        var records = csvRead(path);
        if (records.isEmpty()) return new Frame(Map.of());
        var names = records.get(0).cells().stream().map(GbConsole::trim).toList();
        var raw = csvColumns(path, records, names);
        var out = new LinkedHashMap<String, List<Object>>();
        raw.forEach((name, cells) -> {
            var present = cells.stream().map(GbConsole::trim).filter(cell -> !cell.isEmpty()).toList();
            boolean numeric = !present.isEmpty() && present.stream().allMatch(
                    cell -> DECIMAL.matcher(cell).matches() && !IDENTIFIER_NUMBER.matcher(cell).matches());
            out.put(name, cells.stream().<Object>map(cell -> {
                String trimmed = GbConsole.trim(cell);
                return trimmed.isEmpty() ? UNKNOWN : numeric ? GbNumber.parse(trimmed) : cell;
            }).toList());
        });
        return new Frame(out);
    }

    public static Frame readCsv(Path path, RowShape shape, java.util.function.Consumer<ShapeWarning> warnings)
            throws IOException {
        var records = csvRead(path);
        if (records.isEmpty()) return shapedFrame(shape, List.of());
        Frame raw = new Frame(csvColumns(path, records, records.get(0).cells()));
        return shapedFrame(shape, raw.shaped("read_csv", shape, warnings, true));
    }

    private static Map<String, List<String>> csvColumns(Path path, List<CsvRecord> records, List<String> names) {
        var columns = new ArrayList<List<String>>();
        for (String name : names) columns.add(new ArrayList<>());
        for (int i = 1; i < records.size(); i++) {
            CsvRecord record = records.get(i);
            if (record.cells().size() != names.size()) {
                throw new IllegalArgumentException("frame.read_csv: line " + record.line() + " of " + path + " has "
                        + record.cells().size() + " fields where the header has " + names.size());
            }
            for (int j = 0; j < names.size(); j++) columns.get(j).add(record.cells().get(j));
        }
        var result = new LinkedHashMap<String, List<String>>();
        for (int i = 0; i < names.size(); i++) result.put(names.get(i), columns.get(i));
        return result;
    }

    private static List<CsvRecord> csvRead(Path path) throws IOException {
        String text = Files.readString(path, StandardCharsets.UTF_8);
        int at = text.startsWith("\ufeff") ? 1 : 0;
        int line = 1;
        var records = new ArrayList<CsvRecord>();
        while (at < text.length()) {
            int startLine = line;
            var cells = new ArrayList<String>();
            if (text.charAt(at) != '\r' && text.charAt(at) != '\n') {
                boolean more;
                do {
                    var cell = new StringBuilder();
                    if (at < text.length() && text.charAt(at) == '"') {
                        at++;
                        boolean closed = false;
                        while (at < text.length()) {
                            char c = text.charAt(at++);
                            if (c == '"') {
                                if (at == text.length() || text.charAt(at) != '"') {
                                    closed = true;
                                    break;
                                }
                                at++;
                            }
                            if (c == '\n' || c == '\r' && (at == text.length() || text.charAt(at) != '\n')) line++;
                            cell.append(c);
                        }
                        if (!closed) throw new IllegalArgumentException("csv.records: unterminated quoted field on line " + startLine);
                        if (at < text.length() && ",\r\n".indexOf(text.charAt(at)) == -1) {
                            throw new IllegalArgumentException("csv.records: text after closing quote on line " + line);
                        }
                    } else {
                        while (at < text.length() && ",\r\n".indexOf(text.charAt(at)) == -1) {
                            char c = text.charAt(at++);
                            if (c == '"') throw new IllegalArgumentException("csv.records: unexpected quote on line " + line);
                            cell.append(c);
                        }
                    }
                    cells.add(cell.toString());
                    more = at < text.length() && text.charAt(at) == ',';
                    if (more) at++;
                } while (more);
                records.add(new CsvRecord(startLine, cells));
            }
            if (at < text.length()) {
                if (text.charAt(at++) == '\r' && at < text.length() && text.charAt(at) == '\n') at++;
                line++;
            }
        }
        return records;
    }

    public Path writeCsv(Path path) throws IOException {
        var content = new StringBuilder();
        csvRecord(content, columns());
        for (var row : toRows()) csvRecord(content, List.copyOf(row.values()));
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path;
    }

    private static void csvRecord(StringBuilder b, List<?> values) {
        var fields = new StringJoiner(",");
        for (Object value : values) {
            if (value instanceof List<?> || value instanceof Map<?, ?>) {
                throw new IllegalArgumentException("csv.write: a compound value is not one field");
            }
            String s = absent(value) ? "" : value instanceof Money m ? m.text() : GbPrint.format(value);
            if ((s.isEmpty() && values.size() == 1) || s.chars().anyMatch(c -> ",\"\r\n".indexOf(c) >= 0)) {
                s = '"' + s.replace("\"", "\"\"") + '"';
            }
            fields.add(s);
        }
        b.append(fields).append('\n');
    }

    public Frame show(PrintStream out) {
        var names = columns();
        var widths = new LinkedHashMap<String, Integer>();
        fields.forEach((name, values) -> {
            int width = codePoints(name);
            for (int i = 0; i < rows(); i++) width = Math.max(width, codePoints(cell(values.get(i))));
            widths.put(name, width);
        });
        GbPrint.print(out, String.join("  ", names.stream().map(name -> pad(name, widths.get(name))).toList()));
        GbPrint.print(out, String.join("  ", names.stream().map(name -> "-".repeat(widths.get(name))).toList()));
        for (var row : toRows()) {
            GbPrint.print(out, String.join("  ", names.stream().map(name -> pad(cell(row.get(name)), widths.get(name))).toList()));
        }
        return this;
    }

    private static String cell(Object value) {
        return absent(value) ? "" : GbPrint.format(value);
    }

    private static int codePoints(String s) {
        return s.codePointCount(0, s.length());
    }

    private static String pad(String s, int width) {
        return s + " ".repeat(width - codePoints(s));
    }
}
