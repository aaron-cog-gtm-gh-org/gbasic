package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.Money;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.file.AccessDeniedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.NoSuchFileException;
import java.nio.file.NotDirectoryException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Finio {
    private static final byte[] EMPTY = new byte[0];
    private static final List<String> READ_OPTIONS = List.of("adapter", "revision", "asof", "framing",
            "record_length", "record_terminator", "origin");
    private Finio() {}

    private static <T> T dispatch(String function, int line, int column, Supplier<T> call) {
        return GbOps.libraryCall("finio", function, site(line, column), call);
    }

    private static GbOps.Site site(int line, int column) { return new GbOps.Site("stdlib/finio.bas", line, column); }

    public record Raw(byte[] bytes) {
        public Raw { bytes = bytes.clone(); }
        public Raw(String text) { this(text.getBytes(UTF_8)); }
        @Override public byte[] bytes() { return bytes.clone(); }
        @Override public String toString() { return new String(bytes, UTF_8); }
        @Override public boolean equals(Object other) { return other instanceof Raw x && Arrays.equals(bytes, x.bytes); }
        @Override public int hashCode() { return Arrays.hashCode(bytes); }
    }

    public record Source(Raw text, List<Raw> records, List<Integer> offsets, List<Raw> terminators,
                         String framing, Object recordLength, Object recordTerminator, Object format, Object revision, Object origin) {
        public Source {
            records = List.copyOf(records);
            offsets = List.copyOf(offsets);
            terminators = List.copyOf(terminators);
        }
    }

    public static Source openText(Raw raw, Map<String, Object> options) {
        String label = "finio.open_text";
        check(options, label, "format revision origin framing record_length record_terminator");
        Object mode = options.getOrDefault("framing", "lines");
        Object length = options.getOrDefault("record_length", 0);
        Object terminator = options.getOrDefault("record_terminator", "");
        boolean fixed = test(GbOps.Comparison.EQ, mode, "fixed", 62, 16, 62, 5);
        boolean terminated = !fixed && test(GbOps.Comparison.EQ, mode, "terminated", 78, 16, 78, 5);
        if (fixed && test(GbOps.Comparison.LE, length, 0, 63, 26, 63, 9))
            throw failAt(label, "framing 'fixed' requires a record_length greater than zero", 64, 13);
        Raw term = terminated ? textValue(terminator, 87, 35) : null;
        if (terminated && term.bytes.length != 1) {
            throw failAt(label, "framing 'terminated' requires a one-byte record_terminator", 88, 13);
        }
        if (!fixed && !terminated && test(GbOps.Comparison.NE, mode, "lines", 121, 20, 121, 9)) {
            throw failAt(label, "framing '" + GbPrint.format(mode) + "' is not one of lines, fixed, terminated", 122, 13);
        }
        String framing = fixed ? "fixed" : terminated ? "terminated" : "lines";
        var records = new ArrayList<Raw>(); var offsets = new ArrayList<Integer>(); var terms = new ArrayList<Raw>();
        byte[] bytes = raw.bytes;
        for (int at = 0; at < bytes.length;) {
            int start = at, end, after;
            byte[] sep = EMPTY;
            if (framing.equals("fixed")) {
                Object take = GbOps.arithmetic(GbOps.Arithmetic.ADD, at, length, site(69, 20));
                if (test(GbOps.Comparison.GT, take, bytes.length, 69, 27, 69, 13))
                    take = bytes.length - at;
                else take = length;
                end = at + sliceLength(GbOps.number(at), GbOps.number(take), bytes.length, site(72, 13));
                after = end;
            } else {
                end = at;
                while (end < bytes.length && bytes[end] != '\n'
                        && (!framing.equals("terminated") || bytes[end] != term.bytes[0])) end++;
                after = end;
                if (end < bytes.length) {
                    after++;
                    if (framing.equals("lines") && end > start && bytes[end - 1] == '\r') end--;
                    sep = Arrays.copyOfRange(bytes, end, after);
                }
                if (framing.equals("terminated")) {
                    while (start < end && (bytes[start] == ' ' || bytes[start] == '\t' || bytes[start] == '\r')) start++;
                }
            }
            if (start != end || !framing.equals("terminated")) {
                records.add(new Raw(Arrays.copyOfRange(bytes, start, end)));
                offsets.add(start);
                terms.add(new Raw(sep));
            }
            at = after;
        }
        return new Source(raw, records, offsets, terms, framing, length, terminator, need(options, "format", label),
                need(options, "revision", label), options.getOrDefault("origin", ""));
    }

    public static Raw sourceText(Source source) { return (Raw) sourceText((Object) source); }

    public static Object sourceText(Object source) {
        return source instanceof Source typed ? typed.text : GbOps.field(source, "text", site(168, 15), site(168, 5));
    }

    public record Field(String concept, int offset, int length) {}

    public static List<Field> layout(List<Field> fields) {
        layout((Object) fields);
        return List.copyOf(fields);
    }

    public static List<Map<String, Object>> layout(Object fields) {
        if (!(fields instanceof List<?> rows)) {
            throw errorAt("finio.layout expects an array of field records", 179, 9);
        }
        if (rows.isEmpty()) throw errorAt("finio.layout expects at least one field", 182, 9);
        var seen = new ArrayList<>();
        var out = new ArrayList<Map<String, Object>>();
        for (Object row : rows) {
            var field = checkedOptions(view(row), List.of("concept", "offset", "length"), "finio.layout");
            Object concept = requiredValue(field, "concept", "finio.layout field");
            if (containsValue(seen, concept, site(189, 9))) {
                throw errorAt("finio.layout: the concept '" + GbPrint.format(concept) + "' appears twice", 190, 13);
            }
            seen.add(concept);
            Object offset = requiredValue(field, "offset", "finio.layout field");
            Object length = requiredValue(field, "length", "finio.layout field");
            if (test(GbOps.Comparison.LT, offset, 0, 195, 14, 195, 9)) {
                throw errorAt("finio.layout: the offset of '" + GbPrint.format(concept) + "' is negative", 196, 13);
            }
            if (test(GbOps.Comparison.LE, length, 0, 198, 14, 198, 9)) {
                throw errorAt("finio.layout: the length of '" + GbPrint.format(concept) + "' must be greater than zero", 199, 13);
            }
            var entry = new LinkedHashMap<String, Object>();
            entry.put("concept", concept);
            entry.put("offset", offset);
            entry.put("length", length);
            out.add(Collections.unmodifiableMap(entry));
        }
        return List.copyOf(out);
    }

    public static List<String> concepts(List<Field> layout) {
        return concepts((Object) layout).stream().map(String.class::cast).toList();
    }

    public static List<?> concepts(Object layout) {
        return GbOps.iterable(layout, site(262, 5)).stream()
                .map(field -> field instanceof Field typed ? typed.concept()
                        : GbOps.field(field, "concept", site(263, 22), site(263, 9))).toList();
    }

    public static Raw render(List<Field> layout, Map<String, ?> values) {
        String label = "finio.render";
        for (String key : values.keySet()) {
            if (!concepts(layout).contains(key)) throw fail(label, "'" + key + "' is not a concept of this layout");
        }
        byte[] out = new byte[layout.stream().mapToInt(f -> f.offset + f.length).max().orElse(0)];
        Arrays.fill(out, (byte) ' ');
        for (Field f : layout) {
            var value = values.get(f.concept);
            if (!values.containsKey(f.concept)) throw failAt(label, "no value for '" + f.concept + "' (" + f.length + " bytes at offset " + f.offset + ")", 241, 13);
            if (!(value instanceof String || value instanceof Raw)) {
                throw fail(label, "'" + f.concept + "' must be text of " + f.length + " bytes; format it first");
            }
            byte[] bytes = raw(value).bytes;
            if (bytes.length != f.length) throw fail(label, "'" + f.concept + "' is " + f.length + " bytes and the value given is "
                    + bytes.length + " -- it is refused, never padded or cut");
            System.arraycopy(bytes, 0, out, f.offset, f.length);
        }
        return new Raw(out);
    }

    private static Raw raw(Object value) { return value instanceof Raw bytes ? bytes : new Raw((String) value); }

    private static Raw textValue(Object value, int line, int column) {
        if (value instanceof Raw || value instanceof String) return raw(value);
        throw site(line, column).error(1003, "byte_count: argument must be a string");
    }
    public static List<String> locationKinds() { return List.of("fixed_width", "delimited", "spreadsheet", "xml", "json"); }

    public static Map<String, Object> location(String kind, Map<String, ?> detail) {
        String[] required = switch (kind) {
            case "fixed_width" -> new String[]{"record", "byte_offset", "byte_length"};
            case "delimited" -> new String[]{"row", "column"};
            case "spreadsheet" -> new String[]{"sheet", "row", "column"};
            case "xml" -> new String[]{"path", "occurrence"};
            case "json" -> new String[]{"json_pointer"};
            default -> throw failAt("finio.location", "'" + kind + "' is not one of " + String.join(", ", locationKinds()), 311, 5);
        };
        String optional = kind.equals("spreadsheet") ? " cell" : kind.equals("xml") ? " line byte_offset byte_length" : "";
        String label = "finio.location(" + kind + ")";
        check(detail, label, String.join(" ", required) + optional);
        var result = new LinkedHashMap<String, Object>();
        result.put("kind", kind);
        for (String field : required) result.put(field, need(detail, field, label));
        for (String field : optional.strip().split(" ")) if (detail.containsKey(field)) result.put(field, detail.get(field));
        return java.util.Collections.unmodifiableMap(result);
    }

    public static String describeLocation(Map<String, ?> loc) {
        return describeLocation((Object) loc);
    }

    public static String describeLocation(Object loc) {
        Object k = requiredValue(loc, "kind", "finio.describe_location");
        if (test(GbOps.Comparison.EQ, k, "fixed_width", 352, 10, 352, 5)) {
            Object record = GbOps.field(loc, "record", site(353, 39), site(353, 9));
            Object offset = GbOps.field(loc, "byte_offset", site(353, 73), site(353, 9));
            Object length = GbOps.field(loc, "byte_length", site(354, 54), site(353, 9));
            Object sum = GbOps.arithmetic(GbOps.Arithmetic.ADD, offset, length, site(354, 49));
            Object end = GbOps.arithmetic(GbOps.Arithmetic.SUBTRACT, sum, 1, site(354, 67));
            return "record " + GbPrint.format(record) + ", bytes " + GbPrint.format(offset) + ".." + GbPrint.format(end);
        }
        if (test(GbOps.Comparison.EQ, k, "delimited", 356, 10, 356, 5)) {
            return "row " + display(loc, "row", 357, 35) + ", column " + display(loc, "column", 357, 67);
        }
        if (test(GbOps.Comparison.EQ, k, "spreadsheet", 359, 10, 359, 5)) {
            if (GbOps.has(loc, "cell", site(360, 9))) {
                return display(loc, "sheet", 361, 27) + "!" + display(loc, "cell", 361, 53);
            }
            return display(loc, "sheet", 363, 26) + " row " + display(loc, "row", 363, 56)
                    + ", column " + display(loc, "column", 363, 88);
        }
        if (test(GbOps.Comparison.EQ, k, "xml", 365, 10, 365, 5)) {
            String out = display(loc, "path", 366, 25) + "[" + display(loc, "occurrence", 366, 50) + "]";
            if (GbOps.has(loc, "line", site(367, 9))) out += " (line " + display(loc, "line", 368, 46) + ")";
            return out;
        }
        if (test(GbOps.Comparison.EQ, k, "json", 372, 10, 372, 5)) return display(loc, "json_pointer", 373, 26);
        throw failAt("finio.describe_location", "unknown location kind '" + GbPrint.format(k) + "'", 375, 5);
    }

    private static String display(Object loc, String key, int line, int col) {
        return GbPrint.format(GbOps.field(loc, key, site(line, col)));
    }

    private static boolean test(GbOps.Comparison comparison, Object left, Object right,
                                int line, int column, int conditionLine, int conditionColumn) {
        return GbOps.condition(GbOps.compare(comparison, left, right, site(line, column)),
                site(conditionLine, conditionColumn));
    }

    private static Object requiredValue(Object record, String field, String label) {
        if (!GbOps.has(record, field, site(1194, 5))) throw errorAt(label + " requires '" + field + "'", 1195, 9);
        return GbOps.index(record, field, site(1197, 15));
    }

    public record SourceValue(Raw raw, Map<String, Object> location, Object format, Object revision) {}

    public static SourceValue sourceValue(Object src, Object layout, Object record, Object concept) {
        Object spec = sourceSpec(layout, concept);
        Object negative = GbOps.compare(GbOps.Comparison.LT, record, 0, site(386, 21));
        Object outside = Boolean.TRUE.equals(negative) ? true : GbOps.compare(GbOps.Comparison.GE, record,
                GbOps.count(sourceField(src, "records", 386, 53, 41), site(386, 41)), site(386, 38));
        if (GbOps.condition(outside, site(386, 5))) {
            throw failAt("finio.source_value", "no record " + GbPrint.format(record) + " in this source", 387, 9);
        }
        Object line = GbOps.index(sourceField(src, "records", 389, 13, 5), record, site(389, 21));
        Object offset = GbOps.field(spec, "offset", site(390, 30), site(390, 5));
        Object length = GbOps.field(spec, "length", site(390, 43), site(390, 5));
        Raw raw = sliceSource(line, offset, length);
        Object base = GbOps.index(sourceField(src, "offsets", 394, 51, 74), record, site(394, 59));
        var where = location("fixed_width", Map.of("record", record, "byte_offset",
                GbOps.arithmetic(GbOps.Arithmetic.ADD, base, offset, site(394, 74)), "byte_length", length));
        return new SourceValue(raw, where, sourceField(src, "format", 396, 25, 391),
                sourceField(src, "revision", 397, 27, 391));
    }

    private static Object sourceSpec(Object layout, Object concept) {
        for (Object row : GbOps.iterable(layout, site(1169, 5))) {
            Object spec = view(row);
            Object name = GbOps.field(spec, "concept", site(1170, 13), site(1170, 22));
            if (test(GbOps.Comparison.EQ, name, concept, 1170, 22, 1170, 9)) return spec;
        }
        String names;
        try {
            names = GbText.join(concepts(layout), ", ");
        } catch (IllegalArgumentException error) {
            throw site(1174, 89).error(1003, error.getMessage());
        }
        throw failAt("finio", "this layout defines no concept '" + GbPrint.format(concept)
                + "' -- it has " + names, 1174, 5);
    }

    private static Object sourceField(Object src, String field, int line, int column, int statementColumn) {
        if (src instanceof Source source) {
            return switch (field) {
                case "records" -> source.records;
                case "offsets" -> source.offsets;
                case "format" -> source.format;
                case "revision" -> source.revision;
                default -> throw new AssertionError(field);
            };
        }
        return GbOps.field(src, field, site(line, column), site(line, statementColumn));
    }

    private static Raw sliceSource(Object line, Object offset, Object length) {
        var site = site(390, 5);
        if (!(line instanceof String || line instanceof Raw))
            throw site.error(1003, "byte_slice: expects a string, a number and an optional number");
        var start = GbOps.number(offset);
        var count = GbOps.number(length);
        byte[] bytes = line instanceof Raw raw ? raw.bytes : GbText.encodeUtf8((String) line);
        int size = sliceLength(start, count, bytes.length, site);
        int first = boundedSliceIndex(start, bytes.length);
        return new Raw(Arrays.copyOfRange(bytes, first, first + size));
    }

    private static int sliceLength(GbNumber start, GbNumber count, int size, GbOps.Site site) {
        if (start == null || count == null)
            throw site.error(1003, "byte_slice: expects a string, a number and an optional number");
        boolean negativeCount = negative(count);
        boolean nanCount = count.kind() == GbNumber.Kind.INEXACT && Double.isNaN(count.doubleValue());
        if (!wholeSliceNumber(start) || !negativeCount && !nanCount && !wholeSliceNumber(count))
            throw site.error(1003, "byte_slice: the start and count must be whole numbers");
        if (negative(start)) throw site.error(1003, "byte_slice: the start may not be negative");
        int available = size - boundedSliceIndex(start, size);
        return negativeCount || nanCount ? available : boundedSliceIndex(count, available);
    }

    private static boolean negative(GbNumber number) {
        return number.kind() == GbNumber.Kind.INEXACT ? number.doubleValue() < 0 : number.exactValue().signum() < 0;
    }

    private static boolean wholeSliceNumber(GbNumber number) {
        if (number.kind() != GbNumber.Kind.INEXACT) {
            BigDecimal value = number.exactValue().abs();
            if (value.stripTrailingZeros().scale() <= 0) return true;
            // Native accepts fractions that round to whole numbers at binary64 precision.
            BigInteger nearest = value.setScale(0, RoundingMode.HALF_EVEN).toBigIntegerExact();
            if (nearest.signum() == 0) return false;
            int exponent = nearest.bitLength() - 1;
            if (exponent >= 52 && value.compareTo(new BigDecimal(BigInteger.ONE.shiftLeft(52))) >= 0) return true;
            BigDecimal delta = value.subtract(new BigDecimal(nearest));
            int halfUlpPower = 53 - exponent + (delta.signum() < 0 && nearest.bitCount() == 1 ? 1 : 0);
            BigDecimal halfUlp = BigDecimal.ONE.divide(new BigDecimal(BigInteger.ONE.shiftLeft(halfUlpPower)));
            int comparison = delta.abs().compareTo(halfUlp);
            return comparison < 0 || comparison == 0 && (exponent < 52 || !nearest.testBit(0));
        }
        double value = number.doubleValue();
        return value == Math.floor(value);
    }

    private static int boundedSliceIndex(GbNumber number, int limit) {
        if (number.kind() != GbNumber.Kind.INEXACT)
            return number.exactValue().min(BigDecimal.valueOf(limit)).setScale(0, RoundingMode.HALF_EVEN).intValueExact();
        double value = number.doubleValue();
        return value >= 0x1p64 ? 0 : (int) Math.min(limit, value);
    }

    public static SourceValue sourceValue(Source src, List<Field> layout, int record, String concept) {
        return sourceValue(src, layout, (Object) record, concept);
    }

    public record SemanticValue(String concept, Object value, List<SourceValue> sources, List<?> transformations) {}

    public static SemanticValue semanticValue(String concept, Object value, List<SourceValue> sources, List<?> transformations) {
        if (sources.isEmpty()) throw failAt("finio.semantic_value", "a value with no source has no provenance (Axiom 2)", 410, 9);
        return new SemanticValue(concept, value, List.copyOf(sources), List.copyOf(transformations));
    }

    public record ReadField(String status, Object value, Raw raw, String reason, SourceValue source) {}

    public static ReadField readField(Source source, List<Field> layout, int record, String concept, String kind) {
        SourceValue sv = sourceValue(source, layout, record, concept);
        byte[] bytes = sv.raw.bytes;
        int lo = 0, hi = bytes.length;
        while (lo < hi && whitespace(bytes[lo])) lo++;
        while (hi > lo && whitespace(bytes[hi - 1])) hi--;
        if (lo == hi) return new ReadField("unknown", UNKNOWN, sv.raw, null, sv);
        var body = new Raw(Arrays.copyOfRange(bytes, lo, hi));
        if (kind.equals("text")) return new ReadField("ok", body, sv.raw, null, sv);
        if (!kind.equals("digits")) throw failAt("finio.read_field", "unknown field kind '" + kind + "'", 457, 5);
        for (int i = lo; i < hi; i++) if (bytes[i] < '0' || bytes[i] > '9') {
            return new ReadField("invalid", UNKNOWN, sv.raw,
                    "expected digits; byte " + (i - lo) + " of the trimmed field is " + Byte.toUnsignedInt(bytes[i]), sv);
        }
        return new ReadField("ok", GbNumber.parse(body.toString()), sv.raw, null, sv);
    }

    private static boolean whitespace(byte b) { return b == ' ' || (b >= '\t' && b <= '\r'); }
    public static List<String> maintenancePriorities() { return List.of("active", "periodic", "dormant"); }
    public static List<String> registryStates() { return List.of("discovered", "spec_obtained", "researched", "implemented", "verified"); }
    public static List<String> acquisitionClasses() { return List.of("OPEN", "CONTROLLED", "PUBLIC_VENDOR", "DE_FACTO", "HUMAN_REQUIRED", "INSUFFICIENT"); }
    public static List<String> sourceTypes() {
        return List.of("specification", "vendor_documentation", "standards_body", "regulator", "public_sample",
                "implementation_guide", "observed_production_data");
    }
    public static List<String> usagePermissions() { return List.of("permitted", "prohibited", "unstated"); }

    public static Map<String, Object> checkSpecificationSource(Map<String, Object> src, String label) {
        check(src, label, "source_type source_url_or_reference date_retrieved note");
        Object type = need(src, "source_type", label);
        if (!sourceTypes().contains(type)) throw failAt(label, "source_type '" + GbPrint.format(type) + "' is not one of " + String.join(", ", sourceTypes()), 508, 9);
        required(src, label, "source_url_or_reference date_retrieved");
        return src;
    }

    public static Map<String, Object> checkTestVector(Map<String, Object> vector, String label) {
        check(vector, label, "name source_url_or_reference date_retrieved licence usage redistribution note");
        required(vector, label, "name source_url_or_reference date_retrieved usage redistribution");
        for (String key : List.of("usage", "redistribution")) {
            if (!usagePermissions().contains(vector.get(key))) {
                throw failAt(label, key + " is '" + GbPrint.format(vector.get(key)) + "', which is not one of " + String.join(", ", usagePermissions()), 550, 13);
            }
        }
        Object usage = vector.get("usage"), name = vector.get("name");
        if (usage.equals("prohibited")) throw fail(label, "'" + name
                + "' carries terms PROHIBITING use, so it may not be a test vector. Remove it; do not record it with a flag.");
        if (vector.get("redistribution").equals("permitted") && !usage.equals("permitted")) {
            throw fail(label, "'" + name + "' claims redistribution is permitted while usage is '" + usage + "'");
        }
        return vector;
    }

    public static boolean checkRegistryEntry(Object value) {
        String label = "finio.check_registry_entry";
        String known = "id name family domain authority description representation transport known_revisions effective_dates "
                + "specification_sources acquisition_class spec_public spec_acquisition_method implementation_allowed "
                + "spec_redistribution_allowed sample_redistribution_allowed state recognition_status read_status write_status validation_status "
                + "test_vectors known_variants known_extensions blocked_by last_reviewed next_review_due last_checked current_known_revision "
                + "next_expected_revision watch_sources maintenance_priority";
        var entry = asMap(checkedOptions(value, List.of(known.split(" ")), label));
        Object id = need(entry, "id", label), state = need(entry, "state", label);
        String prefix = "'" + GbPrint.format(id) + "' ";
        if (!registryStates().contains(state)) throw failAt(label, prefix + "has state '" + GbPrint.format(state) + "', which is not one of " + String.join(", ", registryStates()), 594, 9);
        Object acq = need(entry, "acquisition_class", label);
        if (!acquisitionClasses().contains(acq)) throw failAt(label, prefix + "has acquisition_class '" + GbPrint.format(acq) + "', which is not one of " + String.join(", ", acquisitionClasses()), 598, 9);
        var sources = array(entry, "specification_sources", label, prefix, 604);
        for (int i = 0; i < sources.size(); i++) {
            String itemLabel = label + ": " + prefix + "specification_source " + i;
            if (!(sources.get(i) instanceof Map<?, ?>)) throw errorAt(itemLabel + " expects a record", 1183, 9);
            checkSpecificationSource(asMap(sources.get(i)), itemLabel);
        }
        if (!state.equals("discovered") && sources.isEmpty()) {
            throw failAt(label, prefix + "is '" + state + "' and names no specification_sources -- the state claims a spec is held", 613, 13);
        }
        if (entry.containsKey("maintenance_priority") && !maintenancePriorities().contains(entry.get("maintenance_priority"))) {
            throw failAt(label, prefix + "has maintenance_priority '" + GbPrint.format(entry.get("maintenance_priority")) + "', which is not one of " + String.join(", ", maintenancePriorities()), 621, 13);
        }
        array(entry, "watch_sources", label, prefix, 626);
        var vectors = array(entry, "test_vectors", label, prefix, 630);
        for (int i = 0; i < vectors.size(); i++) {
            String itemLabel = label + ": " + prefix + "test_vector " + i;
            if (!(vectors.get(i) instanceof Map<?, ?>)) throw failAt(itemLabel, "a test vector is a record carrying where it came from, not a bare string", 541, 9);
            checkTestVector(asMap(vectors.get(i)), itemLabel);
        }
        if (List.of("INSUFFICIENT", "HUMAN_REQUIRED").contains(acq)
                && GbPrint.format(entry.getOrDefault("blocked_by", "")).isEmpty()) {
            throw failAt(label, prefix + "is " + acq + " and says nothing in blocked_by -- §10 requires a stopping point that names what is missing", 644, 13);
        }
        if (List.of("implemented", "verified").contains(state)
                && test(GbOps.Comparison.NE, entry.getOrDefault("implementation_allowed", false), true, 650, 61, 650, 9)) {
            throw failAt(label, prefix + "is '" + state + "' without implementation_allowed being true (Axiom 12)", 651, 13);
        }
        return true;
    }

    private static List<?> array(Map<String, Object> entry, String key, String label, String prefix, int line) {
        Object value = entry.getOrDefault(key, List.of());
        if (value instanceof List<?> list) return list;
        throw failAt(label, prefix + "gives a " + GbOps.type(value) + " for " + key + ", which must be an array", line, 9);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) { return (Map<String, Object>) value; }

    public static Map<String, Object> adapterRule(Map<String, Object> rule) {
        String fields = "behavior rule evidence spec_revision authority retrieved";
        check(rule, "finio.adapter_rule", fields);
        required(rule, "finio.adapter_rule", fields);
        return rule;
    }

    public record Adapter(String id, List<?> revisions, Function<Raw, Map<String, Object>> recognise,
                          BiFunction<Source, Object, Map<String, Object>> read, Function<Document, List<Map<String, Object>>> validate,
                          Function<Document, Map<String, Object>> write, Function<Document, Map<String, Object>> classifyWrite,
                          Map<String, Object> registryEntry, boolean byteFidelity, boolean semanticFidelity,
                          DocumentOperations documentOperations) {
        public Adapter(String id, List<?> revisions, Function<Raw, Map<String, Object>> recognise,
                       BiFunction<Source, Object, Map<String, Object>> read, Function<Document, List<Map<String, Object>>> validate,
                       Function<Document, Map<String, Object>> write, Function<Document, Map<String, Object>> classifyWrite,
                       Map<String, Object> registryEntry, boolean byteFidelity, boolean semanticFidelity) {
            this(id, revisions, recognise, read, validate, write, classifyWrite, registryEntry, byteFidelity, semanticFidelity,
                    new DocumentOperations(typedDocument(validate), typedDocument(write), typedDocument(classifyWrite)));
        }

        public Adapter(String id, List<?> revisions, Function<Raw, Map<String, Object>> recognise,
                       BiFunction<Source, Object, Map<String, Object>> read, Function<Document, List<Map<String, Object>>> validate,
                       Function<Document, Map<String, Object>> write, Function<Document, Map<String, Object>> classifyWrite,
                       Map<String, Object> registryEntry, boolean byteFidelity) {
            this(id, revisions, recognise, read, validate, write, classifyWrite, registryEntry, byteFidelity, false);
        }

        public Adapter withDocuments(Function<Object, List<Map<String, Object>>> validate,
                              Function<Object, Map<String, Object>> write,
                              Function<Object, Map<String, Object>> classifyWrite) {
            return new Adapter(id, revisions, recognise, read, this.validate, this.write, this.classifyWrite,
                    registryEntry, byteFidelity, semanticFidelity, new DocumentOperations(validate, write, classifyWrite));
        }
    }

    public record DocumentOperations(Function<Object, List<Map<String, Object>>> validate,
                                     Function<Object, Map<String, Object>> write,
                                     Function<Object, Map<String, Object>> classifyWrite) {}

    private static <T> Function<Object, T> typedDocument(Function<Document, T> callback) {
        if (callback == null) return null;
        return doc -> {
            if (doc instanceof Document d) return callback.apply(d);
            throw site(916, 5).error(1003, "this Java adapter requires a typed Finio.Document");
        };
    }

    public static Adapter adapter(Adapter adapter) {
        adapter((Object) adapter);
        return adapter;
    }

    public static Object adapter(Object spec) {
        String label = "finio.adapter";
        var fields = checkedOptions(spec, List.of("id", "revisions", "recognise", "read", "validate", "write",
                "classify_write", "registry_entry", "byte_fidelity", "semantic_fidelity"), label);
        for (String field : List.of("id", "revisions", "recognise", "read", "registry_entry", "byte_fidelity"))
            requiredValue(fields, field, label);
        String id = GbPrint.format(fields.get("id"));
        if (!(fields.get("revisions") instanceof List<?> revisions) || revisions.isEmpty())
            throw failAt(label, "'" + id + "' must name at least one revision", 700, 9);
        for (String field : List.of("recognise", "read")) {
            Object callback = fields.get(field);
            String type = spec instanceof Adapter && (callback instanceof Function<?, ?> || callback instanceof BiFunction<?, ?, ?>)
                    ? "function" : GbOps.type(callback);
            if (!type.equals("function")) throw failAt(label,
                    "'" + id + "' gives a " + type + " for '" + field + "', which must be a function", 704, 13);
        }
        if (!(fields.get("byte_fidelity") instanceof Boolean))
            throw failAt(label, "'" + id + "' must state byte_fidelity as true or false (§17)", 710, 9);
        dispatch("adapter", 714, 5, () -> checkRegistryEntry(fields.get("registry_entry")));
        return spec;
    }

    public record Registry(List<Adapter> adapters) {
        public Registry { adapters = List.copyOf(adapters); }
        public List<String> ids() { return adapters.stream().map(Adapter::id).toList(); }
    }

    public static Registry registry(List<Adapter> adapters) {
        var seen = new ArrayList<String>();
        for (Adapter adapter : adapters) {
            if (seen.contains(adapter.id)) throw failAt("finio.registry", "the adapter '" + adapter.id + "' is registered twice", 725, 13);
            seen.add(adapter.id);
        }
        return new Registry(adapters);
    }

    public static Adapter findAdapter(Registry registry, String id) {
        return (Adapter) findAdapterValue(registry, id);
    }

    public record Candidate(String adapter, Object revision, String classification, Object framing,
                            Object recordLength, Object recordTerminator, List<?> reasons) {}
    public record Identification(String classification, List<Candidate> candidates, String why) {}
    public static List<String> classifications() { return List.of("exact", "strong", "possible", "ambiguous", "unknown"); }

    public static Identification identify(Registry registry, Raw text) {
        return identifyTyped(registry, text);
    }

    private static Identification identifyTyped(Object registry, Raw text) {
        var value = identify(registry, (Object) text);
        var candidates = new ArrayList<Candidate>();
        for (Object item : (List<?>) value.get("candidates")) {
            var candidate = (Map<?, ?>) item;
            candidates.add(new Candidate((String) candidate.get("adapter"), candidate.get("revision"),
                    (String) candidate.get("classification"), candidate.get("framing"), candidate.get("record_length"),
                    candidate.get("record_terminator"), (List<?>) candidate.get("reasons")));
        }
        return new Identification((String) value.get("classification"), List.copyOf(candidates), (String) value.get("why"));
    }

    public record Document(String adapter, Object revision, String classification, List<?> reasons, Source source,
                           Object records, Object entities, Object loss, Object byteFidelityValue) {
        public boolean byteFidelity() { return Boolean.TRUE.equals(byteFidelityValue); }
    }

    static Object documentField(Object doc, String key, GbOps.Site field, GbOps.Site statement) {
        if (doc instanceof Document d) {
            return switch (key) {
                case "records" -> d.records;
                case "entities" -> d.entities;
                case "source" -> d.source;
                case "adapter" -> d.adapter;
                case "revision" -> d.revision;
                default -> throw new IllegalArgumentException(key);
            };
        }
        return GbOps.field(doc, key, field, statement);
    }

    static Object sourceField(Object source, String key, GbOps.Site field, GbOps.Site statement) {
        if (source instanceof Source s) {
            return switch (key) {
                case "text" -> s.text;
                case "terminators" -> s.terminators;
                default -> throw new IllegalArgumentException(key);
            };
        }
        return GbOps.field(source, key, field, statement);
    }

    static Object documentSourceText(Object doc, GbOps.Site source, GbOps.Site text, GbOps.Site statement) {
        return sourceField(documentField(doc, "source", source, statement), "text", text, statement);
    }

    public static Document readText(Registry registry, Raw text, Map<String, Object> options) {
        return document(readText((Object) registry, text, options));
    }

    private static Document document(Map<String, Object> value) {
        var src = (Map<?, ?>) value.get("source");
        @SuppressWarnings("unchecked") var records = (List<Raw>) src.get("records");
        @SuppressWarnings("unchecked") var offsets = (List<Integer>) src.get("offsets");
        @SuppressWarnings("unchecked") var terminators = (List<Raw>) src.get("terminators");
        var source = new Source((Raw) src.get("text"), records, offsets, terminators, (String) src.get("framing"),
                src.get("record_length"), src.get("record_terminator"), src.get("format"), src.get("revision"), src.get("origin"));
        return new Document((String) value.get("adapter"), value.get("revision"), (String) value.get("classification"),
                List.copyOf((List<?>) value.get("reasons")), source, value.get("records"), value.get("entities"),
                value.get("loss"), (boolean) value.get("byte_fidelity"));
    }

    public static Document readFile(Registry registry, Path path, Map<String, Object> options) throws ReadException {
        return readFile((Object) registry, path, options);
    }

    public static class FileException extends IOException {
        private final int line;

        private FileException(String operation, int line, Path path, String reason, IOException cause) {
            super(operation + ": " + path + " (" + reason + ")", cause);
            this.line = line;
        }

        public String source() { return "stdlib/finio.bas"; }
        public int code() { return 1004; }
        public int line() { return line; }
        public int column() { return 5; }

        public String diagnostic() {
            return new GbRuntimeException(code(), getMessage(), source(), line(), column()).diagnostic();
        }
    }

    public static final class ReadException extends FileException {
        private ReadException(Path path, String reason, IOException cause) {
            super("could not read file", 896, path, reason, cause);
        }
    }

    private static String fileReason(IOException error) {
        if (error instanceof NoSuchFileException) return "No such file or directory";
        if (error instanceof AccessDeniedException) return "Permission denied";
        if (error instanceof NotDirectoryException) return "Not a directory";
        if (error instanceof FileSystemException fs && fs.getReason() != null) {
            String reason = fs.getReason();
            if ("Too many levels of symbolic links or unable to access attributes of symbolic link".equals(reason)) {
                return "Too many levels of symbolic links";
            }
            return reason;
        }
        return error.getMessage();
    }

    private static byte[] readBytes(Path path) throws ReadException {
        return readBytes(path, path);
    }

    private static byte[] readBytes(Path path, Path display) throws ReadException {
        if (Files.isDirectory(path)) throw new ReadException(display, "Is a directory", null);
        try {
            return Files.readAllBytes(path);
        } catch (IOException ex) {
            throw new ReadException(display, fileReason(ex), ex);
        }
    }

    public static List<Map<String, Object>> validate(Registry registry, Document doc) {
        return validate((Object) registry, doc);
    }

    public static List<String> writeClassifications() { return List.of("representable", "lossy", "impossible"); }

    public static Map<String, Object> classifyWrite(Registry registry, Document doc) {
        return classifyWrite((Object) registry, doc);
    }

    public static Map<String, Object> classifyWrite(Object registry, Object doc) {
        Object id = documentField(doc, "adapter", site(968, 30), site(968, 5));
        Object a = findAdapter(registry, id);
        var fields = asRecord(a);
        if (!fields.containsKey("classify_write")) return record("classification", "representable", "losses", List.of(), "impossible", List.of(),
                "why", "adapter '" + GbPrint.format(id) + "' does not classify writes, so nothing is known to be lost");
        Object c = dispatch("classify_write", 974, 5, () -> a instanceof Adapter typed
                ? typed.documentOperations.classifyWrite.apply(doc)
                : GbOps.invokeNamed("fn", fields.get("classify_write"), site(974, 5), doc));
        Object classification = GbOps.field(c, "classification", site(975, 49), site(975, 9));
        if (!writeClassifications().contains(classification)) throw errorAt("finio.classify_write: adapter '" + GbPrint.format(id)
                + "' answered '" + GbPrint.format(classification) + "', which is not one of "
                + String.join(", ", writeClassifications()), 976, 9);
        @SuppressWarnings("unchecked") var result = (Map<String, Object>) asRecord(c);
        return result;
    }

    public record Written(Raw text, Object loss, String classification, String adapter, Object revision, boolean byteFidelity) {}

    public static Written writeText(Registry registry, Document doc) { return writeText(registry, doc, false); }
    public static Written writeText(Registry registry, Document doc, boolean allowLossy) {
        return written(writeText((Object) registry, doc, allowLossy));
    }

    public static Map<String, Object> writeText(Object registry, Object doc) {
        return writeText(registry, doc, false);
    }

    public static Map<String, Object> writeText(Object registry, Object doc, Object allowLossy) {
        Object id = documentField(doc, "adapter", site(992, 30), site(992, 5));
        Object a = findAdapter(registry, id);
        var fields = asRecord(a);
        String name = GbPrint.format(id);
        if (!fields.containsKey("write")) throw errorAt("finio.write_text: adapter '" + name + "' declares no writer", 994, 9);
        var c = dispatch("write_text", 996, 5, () -> classifyWrite(registry, doc));
        String classification = (String) c.get("classification");
        if (classification.equals("impossible")) throw errorAt("finio.write_text: this document CANNOT be written as " + name + " -- "
                + c.get("why") + ". There is no override: the target format does not carry it.", 998, 9);
        if (classification.equals("lossy") && GbOps.condition(
                GbOps.compare(GbOps.Comparison.NE, allowLossy, true, site(1001, 51)), site(1001, 5))) {
            throw errorAt("finio.write_text: writing this document as " + name + " would LOSE information -- " + c.get("why")
                    + ". Pass allow_lossy to write it anyway; the loss is reported either way.", 1002, 9);
        }
        Object out = dispatch("write_text", 1007, 5, () -> a instanceof Adapter typed
                ? typed.documentOperations.write.apply(doc) : GbOps.invokeNamed("fn", fields.get("write"), site(1007, 5), doc));
        if (!GbOps.has(out, "text", site(1008, 5))) throw errorAt("finio.write_text: adapter '" + name + "' returned no text", 1009, 9);
        return record("text", field(out, "text", 1011, 24, 5), "loss", get(out, "loss", List.of()),
                "classification", classification, "adapter", id,
                "revision", documentField(doc, "revision", site(1015, 27), site(1011, 5)),
                "byte_fidelity", field(a, "byte_fidelity", 1019, 30, 5));
    }

    private static Written written(Map<String, Object> result) {
        return new Written(raw(result.get("text")), result.get("loss"), (String) result.get("classification"),
                (String) result.get("adapter"), result.get("revision"), (boolean) result.get("byte_fidelity"));
    }

    public static Written writeFile(Registry registry, Document doc, Path path) throws FileException { return writeFile(registry, doc, path, false); }
    public static Written writeFile(Registry registry, Document doc, Path path, boolean allowLossy) throws FileException {
        return written(writeFile((Object) registry, doc, path, allowLossy));
    }

    public static Map<String, Object> writeFile(Object registry, Object doc, Object path) throws FileException {
        return writeFile(registry, doc, path, false);
    }

    public static Map<String, Object> writeFile(Object registry, Object doc, Object path, Object allowLossy) throws FileException {
        var out = dispatch("write_file", 1023, 5, () -> writeText(registry, doc, allowLossy));
        Path file;
        if (path instanceof Path p) file = p;
        else if (path instanceof String s) file = Path.of(s);
        else throw site(1024, 5).error(1003, "file modifier expects a path string");
        Object text = out.get("text");
        if (!(text instanceof Raw || text instanceof String)) {
            throw site(1025, 5).error(1004, "write expects a path string or file reference, and the text to write");
        }
        try {
            Files.write(file, text instanceof Raw r ? r.bytes : ((String) text).getBytes(UTF_8));
        } catch (IOException error) {
            throw new FileException("could not write file", 1025, file, fileReason(error), error);
        }
        return out;
    }

    public static List<String> lossKinds() { return List.of("uninterpreted", "unrepresentable", "narrowed"); }
    public static Map<String, Object> lossNote(String kind, Map<String, Object> detail) {
        String label = "finio.loss_note", optional = "record concept byte_offset byte_length raw";
        if (!lossKinds().contains(kind)) throw failAt(label, "'" + kind + "' is not one of " + String.join(", ", lossKinds()), 1042, 9);
        check(detail, label, optional + " why");
        var out = new LinkedHashMap<String, Object>();
        out.put("kind", kind);
        for (String f : optional.split(" ")) out.put(f, detail.getOrDefault(f, UNKNOWN));
        out.put("why", need(detail, "why", label));
        return java.util.Collections.unmodifiableMap(out);
    }

    public record Span(int offset, int length) {}
    public record Coverage(List<Span> gaps, List<Span> overlaps, boolean complete) {}

    public static Coverage coverage(Object layout, Object recordLength) {
        var marks = new ArrayList<Object>();
        int i = 0;
        while (test(GbOps.Comparison.LT, i, recordLength, 1067, 13, 1067, 5)) {
            marks.add(0);
            i++;
        }
        for (var field : GbOps.iterable(layout, site(1071, 5))) {
            Object spec = view(field);
            Object j = GbOps.field(spec, "offset", site(1072, 14), site(1072, 9));
            while (test(GbOps.Comparison.LT, j, GbOps.arithmetic(GbOps.Arithmetic.ADD,
                    GbOps.field(spec, "offset", site(1073, 20), site(1073, 9)),
                    GbOps.field(spec, "length", site(1073, 31), site(1073, 9)), site(1073, 28)),
                    1073, 17, 1073, 9)) {
                if (test(GbOps.Comparison.LT, j, recordLength, 1074, 18, 1074, 13)) {
                    int index = GbOps.arrayIndex(marks, j, site(1075, 33));
                    marks.set(index, GbOps.arithmetic(GbOps.Arithmetic.ADD, marks.get(index), 1, site(1075, 37)));
                }
                j = GbOps.arithmetic(GbOps.Arithmetic.ADD, j, 1, site(1077, 19));
            }
        }
        var gaps = new ArrayList<Span>();
        var overlaps = new ArrayList<Span>();
        int start = 0;
        int kind = -1;
        for (i = 0; test(GbOps.Comparison.LE, i, recordLength, 1085, 13, 1085, 5); i++) {
            int next = test(GbOps.Comparison.LT, i, recordLength, 1087, 14, 1087, 9)
                    ? GbOps.number(marks.get(i)).exactValue().min(BigDecimal.valueOf(2)).intValueExact() : -1;
            if (next == kind) continue;
            if (kind == 0) gaps.add(new Span(start, i - start));
            if (kind == 2) overlaps.add(new Span(start, i - start));
            start = i;
            kind = next;
        }
        return new Coverage(List.copyOf(gaps), List.copyOf(overlaps), gaps.isEmpty() && overlaps.isEmpty());
    }

    public static Coverage coverage(List<Field> layout, int recordLength) {
        return coverage(layout, (Object) recordLength);
    }

    public record Ambiguous(Path file, List<Candidate> candidates) {}
    public record Unreadable(Path file, String why) {}
    public record Scan(int examined, List<Path> files, Map<String, Integer> counts, List<Path> unknown,
                       List<Ambiguous> ambiguous, List<Unreadable> unreadable) {}

    public static Scan scan(Registry registry, Path directory) throws FileException {
        return scan((Object) registry, directory);
    }

    public static Scan scan(Object registry, Object directory) throws FileException {
        Path dir;
        if (directory instanceof Path p) {
            dir = p;
        } else if (directory instanceof String s) {
            dir = Path.of(s);
        } else {
            throw site(1123, 5).error(1003, "files expects a string or directory reference");
        }
        var counts = new LinkedHashMap<String, Integer>(); var unknown = new ArrayList<Path>();
        var ambiguous = new ArrayList<Ambiguous>(); var unreadable = new ArrayList<Unreadable>();
        List<Path> files;
        try (var paths = Files.list(dir)) {
            files = paths.filter(path -> !Files.isDirectory(path)).sorted().toList();
        } catch (IOException error) {
            throw new FileException("files could not read directory", 1123, dir, fileReason(error), error);
        } catch (UncheckedIOException error) {
            IOException cause = error.getCause();
            throw new FileException("files could not read directory", 1123, dir, fileReason(cause), cause);
        }
        for (Path path : files) {
            Raw raw;
            try { raw = new Raw(readBytes(path)); }
            catch (ReadException e) { unreadable.add(new Unreadable(path, e.getMessage())); continue; }
            var ident = dispatch("scan", 1141, 9, () -> identifyTyped(registry, raw));
            if (ident.classification.equals("unknown")) unknown.add(path);
            else if (ident.classification.equals("ambiguous")) ambiguous.add(new Ambiguous(path, ident.candidates));
            else {
                var c = ident.candidates.get(0);
                counts.merge(c.adapter + (c.revision == UNKNOWN ? "" : "/" + c.revision), 1, Integer::sum);
            }
        }
        return new Scan(files.size(), files, java.util.Collections.unmodifiableMap(counts), List.copyOf(unknown),
                List.copyOf(ambiguous), List.copyOf(unreadable));
    }

    public static Document readFile(Object registry, Object path, Object options) throws ReadException {
        return document(readFileValue(registry, path, options, Path.of("")));
    }

    public static Map<String, Object> readFile(Object registry, Object path, Object options, Path cwd) {
        try {
            return readFileValue(registry, path, options, cwd);
        } catch (ReadException error) {
            throw site(error.line(), error.column()).error(error.code(), error.getMessage());
        }
    }

    private static Map<String, Object> readFileValue(Object registry, Object path, Object options, Path cwd) throws ReadException {
        Path display;
        try {
            if (path instanceof Path p) display = p;
            else if (path instanceof String name) display = Path.of(name);
            else throw site(895, 5).error(1003, "file modifier expects a path string");
        } catch (InvalidPathException error) {
            throw site(895, 5).error(1003, "file modifier expects a path string");
        }
        Raw raw = new Raw(readBytes(cwd.resolve(display), display));
        Map<?, ?> opts = asRecord(options);
        if (opts == null) throw site(901, 5).error(1003, "has: first argument must be a record");
        var merged = new LinkedHashMap<Object, Object>(opts);
        merged.putIfAbsent("origin", path instanceof String name ? name : display.toString());
        return dispatch("read_file", 897, 5, () -> readText(registry, raw, merged));
    }

    private static Adapter findAdapterValue(Object registry, Object id) {
        Object adapter = findAdapter(registry, id);
        if (adapter instanceof Adapter a) return a;
        throw site(734, 17).error(1003, "adapter requires Java callbacks");
    }

    private static Object field(Object value, String name, int line, int column, int statement) {
        return GbOps.field(view(value), name, site(line, column), site(line, statement));
    }

    private static boolean test(GbOps.Comparison op, Object a, Object b, int line, int column, int statement) {
        return GbOps.condition(GbOps.compare(op, a, b, site(line, column)), site(line, statement));
    }

    static Map<String, Object> record(Object... pairs) {
        var result = new LinkedHashMap<String, Object>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }

    private static Object view(Object value) {
        if (value instanceof Field f) return record("concept", f.concept(), "offset", f.offset(), "length", f.length());
        if (value instanceof Finio.Registry r) return record("adapters", r.adapters(), "ids", r.ids());
        if (value instanceof Finio.Adapter a) {
            var result = record("id", a.id(), "revisions", a.revisions(), "recognise", a.recognise(),
                    "read", a.read(), "registry_entry", a.registryEntry(),
                    "byte_fidelity", a.byteFidelity(), "semantic_fidelity", a.semanticFidelity());
            if (a.documentOperations().validate() != null) result.put("validate", a.documentOperations().validate());
            if (a.documentOperations().classifyWrite() != null) result.put("classify_write", a.documentOperations().classifyWrite());
            if (a.documentOperations().write() != null) result.put("write", a.documentOperations().write());
            return result;
        }
        return value;
    }

    static Map<?, ?> asRecord(Object value) {
        Object viewed = view(value);
        if (viewed instanceof Map<?, ?> map) return map;
        if (viewed instanceof GbRecord rec) {
            var map = new LinkedHashMap<String, Object>();
            for (var f : rec.fields()) map.put(f.name(), f.value());
            return map;
        }
        return null;
    }

    private static Map<?, ?> checkedOptions(Object value, List<String> known, String label) {
        Map<?, ?> map = asRecord(value);
        if (map == null) throw site(1183, 9).error(2000, label + " expects a record");
        for (Object key : map.keySet()) {
            if (!known.contains(key)) throw site(1187, 13).error(2000,
                    label + ": unknown field '" + key + "' (known: " + String.join(", ", known) + ")");
        }
        return map;
    }

    private static Object get(Object value, String name, Object fallback) {
        Map<?, ?> map = asRecord(value);
        if (map == null) throw site(1201, 5).error(1003, "has: first argument must be a record");
        return map.containsKey(name) ? map.get(name) : fallback;
    }

    private static String join(Object value, int line, int col) {
        if (!(value instanceof List<?> list)) throw site(line, col).error(1003, "join expects an array");
        try {
            return GbText.join(list, ", ");
        } catch (IllegalArgumentException error) {
            throw site(line, col).error(1003, error.getMessage());
        }
    }

    private static boolean containsRevision(Object revisions, Object revision) {
        var site = site(858, 5);
        if (revisions instanceof String || revisions instanceof Raw) {
            if (!(revision instanceof String || revision instanceof Raw)) {
                throw site.error(1003, "contains: searching a string expects a string or regex needle, not "
                        + GbOps.type(revision));
            }
            byte[] text = raw(revisions).bytes, needle = raw(revision).bytes;
            for (int i = 0; i <= text.length - needle.length; i++) {
                if (Arrays.equals(text, i, i + needle.length, needle, 0, needle.length)) return true;
            }
            return false;
        }
        if (!(revisions instanceof List<?> list)) throw site.error(1003, "contains expects an array or a string");
        return containsValue(list, revision, site);
    }

    private static boolean containsValue(List<?> values, Object revision, GbOps.Site site) {
        for (Object implemented : values) {
            if (implemented == UNKNOWN || revision == UNKNOWN) {
                if (implemented == revision) return true;
                continue;
            }
            if ((implemented instanceof Money) != (revision instanceof Money)
                    || (implemented instanceof GbDateTime) != (revision instanceof GbDateTime)) continue;
            GbNumber a = GbOps.number(implemented), b = GbOps.number(revision);
            if (a != null && b != null && Double.isNaN(a.doubleValue()) && Double.isNaN(b.doubleValue())) return true;
            if (implemented instanceof Raw || revision instanceof Raw) {
                if ((implemented instanceof Raw || implemented instanceof String)
                        && (revision instanceof Raw || revision instanceof String)
                        && Arrays.equals(raw(implemented).bytes, raw(revision).bytes)) return true;
                continue;
            }
            if ((a != null && revision instanceof String) || (b != null && implemented instanceof String)) continue;
            if (Boolean.TRUE.equals(GbOps.compare(EQ, implemented, revision, site))) return true;
        }
        return false;
    }

    public static Object findAdapter(Object registry, Object id) {
        for (Object adapter : GbOps.iterable(field(registry, "adapters", 733, 22, 5), site(733, 5))) {
            if (test(EQ, field(adapter, "id", 734, 13, 17), id, 734, 17, 9)) return adapter;
        }
        throw site(738, 5).error(2000, "finio: no adapter '" + GbPrint.format(id)
                + "' in this registry -- it holds " + join(field(registry, "ids", 738, 93, 83), 738, 83));
    }

    private static Finio.Raw raw(Object value, GbOps.Site site, String message) {
        if (value instanceof Finio.Raw r) return r;
        if (value instanceof String s) return new Finio.Raw(GbText.encodeUtf8(s));
        throw site.error(1003, message);
    }

    private static Object call(Object fn, int line, int column, Supplier<Object> typed, Object... args) {
        return GbOps.libraryCall("finio", "", site(line, column), () -> {
            if (fn instanceof GbFunction function) return function.invoke(args);
            if (typed != null) return typed.get();
            return GbOps.invokeNamed("fn", fn, site(line, column), args);
        });
    }

    private static Object recognise(Object adapter, Object fn, Object text, int line, int column) {
        return call(fn, line, column, adapter instanceof Finio.Adapter a ? () -> {
            var textSite = switch (a.id()) {
                case "aba.nacha" -> new GbOps.Site("stdlib/finio_nacha.bas", 278, 5);
                case "iso20022.camt053" -> new GbOps.Site("stdlib/finio_camt.bas", 87, 25);
                case "bai2" -> new GbOps.Site("stdlib/finio_bai2.bas", 86, 25);
                case "ofx" -> new GbOps.Site("stdlib/finio_ofx.bas", 69, 25);
                case "iso20022.pain001" -> new GbOps.Site("stdlib/finio_pain001.bas", 54, 25);
                default -> site(line, column);
            };
            return a.recognise().apply(raw(text, textSite, "byte_count: argument must be a string"));
        } : null, text);
    }

    public static Map<String, Object> identify(Object registry, Object text) {
        var candidates = new ArrayList<Map<String, Object>>();
        for (Object adapter : GbOps.iterable(field(registry, "adapters", 755, 22, 5), site(755, 5))) {
            Object recognition = recognise(adapter, field(adapter, "recognise", 756, 15, 9), text, 757, 9);
            Object classification = field(recognition, "classification", 758, 45, 9);
            if (!Finio.classifications().contains(classification)) {
                throw site(759, 13).error(2000, "finio.identify: adapter '" + field(adapter, "id", 759, 51, 13)
                        + "' answered with classification '" + GbPrint.format(classification)
                        + "', which is not one of " + String.join(", ", Finio.classifications()));
            }
            if (!"unknown".equals(classification)) {
                candidates.add(record("adapter", field(adapter, "id", 762, 44, 13),
                        "revision", get(recognition, "revision", UNKNOWN), "classification", classification,
                        "framing", get(recognition, "framing", "lines"), "record_length", get(recognition, "record_length", 0),
                        "record_terminator", get(recognition, "record_terminator", ""), "reasons", get(recognition, "reasons", List.of())));
            }
        }
        if (candidates.isEmpty()) return record("classification", "unknown", "candidates", candidates,
                "why", "no registered adapter recognised this source");
        if (candidates.size() == 1) return record("classification", candidates.get(0).get("classification"),
                "candidates", candidates, "why", GbPrint.format(candidates.get(0).get("adapter"))
                        + " recognised it and no other adapter did");
        return record("classification", "ambiguous", "candidates", candidates, "why",
                "more than one adapter recognised this source: " + String.join(", ", candidates.stream()
                        .map(c -> c.get("adapter") + " (" + c.get("classification") + ")").toList()));
    }

    public static Map<String, Object> readText(Object registry, Object text, Object options) {
        String label = "finio.read_text";
        Map<?, ?> opts = checkedOptions(options, READ_OPTIONS, label);
        Object revision = get(opts, "revision", UNKNOWN);
        Object framing = get(opts, "framing", UNKNOWN);
        Object length = get(opts, "record_length", UNKNOWN);
        Object terminator = get(opts, "record_terminator", UNKNOWN);
        Object classification = "exact";
        var reasons = new ArrayList<>();
        Object chosen;
        if (opts.containsKey("adapter")) {
            Object id = opts.get("adapter");
            chosen = findAdapter(registry, id);
            reasons.add("the caller pinned adapter '" + GbPrint.format(id) + "'");
            if (framing == UNKNOWN) {
                Object recognition = recognise(chosen, field(chosen, "recognise", 818, 24, 13), text, 819, 13);
                framing = get(recognition, "framing", "lines");
                length = get(recognition, "record_length", 0);
                terminator = get(recognition, "record_terminator", "");
            }
        } else {
            var ident = identify(registry, text);
            classification = ident.get("classification");
            if ("unknown".equals(classification)) throw site(827, 13).error(2000,
                    label + ": no registered adapter recognised this source -- the registry holds "
                            + join(field(registry, "ids", 827, 117, 5), 827, 107)
                            + ". Pin one with { adapter: ... } if you know what it is.");
            if ("ambiguous".equals(classification)) throw site(830, 13).error(2000, label + ": " + ident.get("why")
                    + ". Pin one with { adapter: ... } -- a plausible reading is not chosen silently (Axiom 6).");
            Object candidate = GbOps.index(ident.get("candidates"), 0, site(832, 29));
            Object id = field(candidate, "adapter", 833, 38, 9);
            chosen = findAdapter(registry, id);
            reasons.add("recognised as " + id + " (" + classification + ")");
            reasons.addAll(GbOps.iterable(field(candidate, "reasons", 836, 27, 9), site(836, 9)));
            if (revision == UNKNOWN) revision = field(candidate, "revision", 840, 26, 13);
            if (framing == UNKNOWN) {
                framing = field(candidate, "framing", 843, 25, 13);
                length = field(candidate, "record_length", 844, 31, 13);
                terminator = field(candidate, "record_terminator", 845, 28, 13);
            }
        }
        Object revisions = field(chosen, "revisions", revision == UNKNOWN ? 855 : 858, revision == UNKNOWN ? 26 : 28,
                revision == UNKNOWN ? 9 : 5);
        if (revision == UNKNOWN) {
            revision = GbOps.index(revisions, 0, site(855, 36));
            reasons.add("the source carries no revision evidence; read under '" + GbPrint.format(revision) + "', the adapter's default");
        }
        Object id = field(chosen, "id", 870, 45, 5);
        Object desiredRevision = revision;
        if (!containsRevision(revisions, desiredRevision)) {
            throw site(859, 9).error(2000, label + ": adapter '" + GbPrint.format(id)
                    + "' does not implement revision '" + GbPrint.format(revision) + "' -- it has " + join(revisions, 859, 9));
        }
        if (framing == UNKNOWN) framing = "lines";
        if (length == UNKNOWN) length = 0;
        if (terminator == UNKNOWN) terminator = "";
        Object origin = get(opts, "origin", "");
        var input = raw(text, site(61, 5), "byte_count: argument must be a string");
        Source source = openText(input, record("format", id, "revision", revision, "framing", framing,
                "record_length", length, "record_terminator", terminator, "origin", origin));
        var sourceValue = record("text", input, "records", source.records(), "offsets", source.offsets(),
                "terminators", source.terminators(), "framing", framing, "record_length", length,
                "record_terminator", terminator, "format", id, "revision", revision, "origin", origin);
        Object fn = field(chosen, "read", 874, 16, 5);
        Object body = call(fn, 875, 5, chosen instanceof Finio.Adapter a
                ? () -> a.read().apply(source, desiredRevision) : null, sourceValue, revision);
        return record("adapter", id, "revision", revision, "classification", classification, "reasons", reasons,
                "source", sourceValue, "records", get(body, "records", List.of()), "entities", get(body, "entities", Map.of()),
                "loss", get(body, "loss", List.of()), "byte_fidelity", field(chosen, "byte_fidelity", 884, 35, 5));
    }

    public static List<Map<String, Object>> validate(Object registry, Object doc) {
        Object id = documentField(doc, "adapter", site(916, 30), site(916, 5));
        Object adapter = findAdapter(registry, id);
        var fields = asRecord(adapter);
        if (fields == null || !fields.containsKey("validate")) throw site(923, 9).error(2000, "finio.validate: adapter '"
                + GbPrint.format(id) + "' declares no validator, so it cannot say whether this source conforms"
                + " -- an empty issue list would claim that it does");
        Object result = call(fields.get("validate"), 926, 5, adapter instanceof Finio.Adapter a
                ? () -> a.documentOperations().validate().apply(doc)
                : null, doc);
        if (!(result instanceof List<?> issues)) throw site(928, 9).error(2000, "finio.validate: adapter '" + GbPrint.format(id)
                + "' returned a " + GbOps.type(result) + ", not an array of issues");
        var validated = new ArrayList<Map<String, Object>>();
        for (Object issue : issues) {
            var values = checkedOptions(issue, List.of("code", "severity", "message", "record", "concept", "expected", "found"),
                    "finio.validate issue");
            for (String required : List.of("code", "severity", "message")) {
                if (!values.containsKey(required)) throw site(1195, 9).error(2000, "finio.validate issue requires '" + required + "'");
            }
            if (!List.of("error", "warning", "note").contains(values.get("severity"))) throw site(941, 13).error(2000,
                    "finio.validate: adapter '" + GbPrint.format(id) + "' used severity '" + GbPrint.format(values.get("severity"))
                            + "'; the format-conformance vocabulary is error, warning, note (Axiom 9 -- operational severity is the consumer's)");
            var normalized = new LinkedHashMap<String, Object>();
            values.forEach((key, value) -> normalized.put((String) key, value));
            validated.add(normalized);
        }
        return List.copyOf(validated);
    }

    private static void check(Map<String, ?> record, String label, String fields) {
        List<String> known = List.of(fields.split(" "));
        for (String key : record.keySet()) {
            if (!known.contains(key))
                throw failAt(label, "unknown field '" + key + "' (known: " + String.join(", ", known) + ")", 1187, 13);
        }
    }

    private static void required(Map<String, ?> record, String label, String fields) {
        for (String field : fields.split(" ")) need(record, field, label);
    }

    private static Object need(Map<String, ?> record, String field, String label) {
        if (!record.containsKey(field)) throw errorAt(label + " requires '" + field + "'", 1195, 9);
        return record.get(field);
    }

    private static IllegalArgumentException fail(String label, String message) { return new IllegalArgumentException(label + ": " + message); }

    private static GbRuntimeException failAt(String label, String message, int line, int column) {
        return errorAt(label + ": " + message, line, column);
    }

    private static GbRuntimeException errorAt(String message, int line, int column) {
        return new GbRuntimeException(2000, message, "stdlib/finio.bas", line, column);
    }
}
