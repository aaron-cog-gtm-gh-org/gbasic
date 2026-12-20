package org.gbasic.migration.stdlib;

import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.LE;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

final class FinioValues {
    private static final String SOURCE = "stdlib/finio.bas";
    private static final List<String> READ_OPTIONS = List.of("adapter", "revision", "asof", "framing",
            "record_length", "record_terminator", "origin");

    private FinioValues() {}

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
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
        if (value instanceof Finio.Registry r) return record("adapters", r.adapters(), "ids", r.ids());
        if (value instanceof Finio.Adapter a) {
            var result = record("id", a.id(), "revisions", a.revisions(), "recognise", a.recognise(),
                    "read", a.read(), "byte_fidelity", a.byteFidelity(), "semantic_fidelity", a.semanticFidelity());
            if (a.validate() != null) result.put("validate", a.validate());
            return result;
        }
        if (value instanceof Finio.Document d) return record("adapter", d.adapter(), "revision", d.revision(),
                "classification", d.classification(), "reasons", d.reasons(), "source", d.source(),
                "records", d.records(), "entities", d.entities(), "loss", d.loss(), "byte_fidelity", d.byteFidelity());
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

    static Object findAdapter(Object registry, Object id) {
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
            throw site(line, column).error(1003, "undefined function: fn -- no function, library function or builtin of that name "
                    + "is in scope at this call (has_builtin(\"fn\") asks without raising)");
        });
    }

    private static Object recognise(Object adapter, Object fn, Object text, int line, int column) {
        return call(fn, line, column, adapter instanceof Finio.Adapter a ? () -> {
            var textSite = new GbOps.Site("stdlib/finio_nacha.bas", 278, 5);
            return a.recognise().apply(raw(text, textSite, "byte_count: argument must be a string"));
        } : null, text);
    }

    static Map<String, Object> identify(Object registry, Object text) {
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

    static Object readFile(Object registry, Object path, Object options, Path cwd) {
        if (!(path instanceof String name)) throw site(895, 5).error(1003, "file modifier expects a path string");
        var file = new Finio.Raw(readBytes(name, cwd));
        Map<?, ?> opts = asRecord(options);
        if (opts == null) throw site(901, 5).error(1003, "has: first argument must be a record");
        var merged = new LinkedHashMap<Object, Object>(opts);
        if (!merged.containsKey("origin")) merged.put("origin", name);
        return readText(registry, file, merged);
    }

    private static byte[] readBytes(String name, Path cwd) {
        try {
            Path path = Path.of(name);
            return Finio.readBytes(cwd.resolve(path), path);
        } catch (Finio.ReadException error) {
            throw site(896, 5).error(error.code(), error.getMessage());
        } catch (InvalidPathException error) {
            throw site(895, 5).error(1003, "file modifier expects a path string");
        }
    }

    static Object readText(Object registry, Object text, Object options) {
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
                Object recognition = recognise(chosen, field(chosen, "recognise", 818, 25, 13), text, 819, 13);
                framing = get(recognition, "framing", "lines");
                length = get(recognition, "record_length", 0);
                terminator = get(recognition, "record_terminator", "");
            }
        } else {
            var ident = identify(registry, text);
            classification = ident.get("classification");
            if ("unknown".equals(classification)) throw site(827, 13).error(2000,
                    label + ": no registered adapter recognised this source -- the registry holds "
                            + join(field(registry, "ids", 827, 108, 13), 827, 13)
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
        if (!(revisions instanceof List<?> list)) throw site(858, 5).error(1003, "contains: first argument must be an array or string");
        Object desiredRevision = revision;
        if (!list.contains(desiredRevision)) {
            throw site(859, 9).error(2000, label + ": adapter '" + GbPrint.format(id)
                    + "' does not implement revision '" + GbPrint.format(revision) + "' -- it has " + join(revisions, 859, 9));
        }
        if (framing == UNKNOWN) framing = "lines";
        if (length == UNKNOWN) length = 0;
        if (terminator == UNKNOWN) terminator = "";
        Object origin = get(opts, "origin", "");
        var input = raw(text, site(61, 5), "byte_count: argument must be a string");
        int width = 0;
        var separator = new Finio.Raw("");
        if (test(EQ, framing, "fixed", 62, 16, 5)) {
            if (test(LE, length, 0, 63, 26, 9)) throw site(64, 13).error(2000,
                    "finio.open_text: framing 'fixed' requires a record_length greater than zero");
            var numericLength = GbOps.number(length);
            if (numericLength == null) throw site(69, 20).error(1003, "arithmetic requires numbers");
            double count = numericLength.doubleValue();
            width = (int) Math.min(Math.max(count, 1), Math.max(input.bytes().length, 1));
        } else if (test(EQ, framing, "terminated", 78, 16, 5)) {
            separator = raw(terminator, site(87, 35), "byte_count: argument must be a string");
            if (separator.bytes().length != 1) throw site(88, 13).error(2000,
                    "finio.open_text: framing 'terminated' requires a one-byte record_terminator");
        } else if (test(NE, framing, "lines", 121, 20, 9)) {
            throw site(122, 13).error(2000, "finio.open_text: framing '" + GbPrint.format(framing)
                    + "' is not one of lines, fixed, terminated");
        }
        Finio.Source source = Finio.openText(input, record("format", id, "revision", revision, "framing", framing,
                "record_length", width, "record_terminator", separator, "origin", origin instanceof String s ? s : ""));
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

    static Object validate(Object registry, Object doc) {
        Object id = field(doc, "adapter", 916, 30, 5);
        Object adapter = findAdapter(registry, id);
        var fields = asRecord(adapter);
        if (fields == null || !fields.containsKey("validate")) throw site(923, 9).error(2000, "finio.validate: adapter '"
                + GbPrint.format(id) + "' declares no validator, so it cannot say whether this source conforms"
                + " -- an empty issue list would claim that it does");
        Object result = call(fields.get("validate"), 926, 5, adapter instanceof Finio.Adapter a
                ? () -> validateAdapter(a, doc)
                : null, doc);
        if (!(result instanceof List<?> issues)) throw site(928, 9).error(2000, "finio.validate: adapter '" + GbPrint.format(id)
                + "' returned a " + GbOps.type(result) + ", not an array of issues");
        for (Object issue : issues) {
            var values = checkedOptions(issue, List.of("code", "severity", "message", "record", "concept", "expected", "found"),
                    "finio.validate issue");
            for (String required : List.of("code", "severity", "message")) {
                if (!values.containsKey(required)) throw site(1195, 9).error(2000, "finio.validate issue requires '" + required + "'");
            }
            if (!List.of("error", "warning", "note").contains(values.get("severity"))) throw site(941, 13).error(2000,
                    "finio.validate: adapter '" + GbPrint.format(id) + "' used severity '" + GbPrint.format(values.get("severity"))
                            + "'; the format-conformance vocabulary is error, warning, note (Axiom 9 -- operational severity is the consumer's)");
        }
        return issues;
    }

    private static Object validateAdapter(Finio.Adapter adapter, Object doc) {
        if ("aba.nacha".equals(adapter.id())) return FinioNacha.validateValue(view(doc));
        if (doc instanceof Finio.Document typed) return adapter.validate().apply(typed);
        FinioValueValidator validator = switch (adapter.id()) {
            case "bai2" -> new FinioBai2Values();
            case "iso20022.camt053" -> new FinioCamtValues();
            case "ofx" -> new FinioOfxValues();
            case "iso20022.pain001" -> new FinioPain001Values();
            default -> throw site(926, 5).error(1003, "finio.validate: adapter '" + adapter.id()
                    + "' requires a typed document");
        };
        return validator.validate(doc);
    }
}
