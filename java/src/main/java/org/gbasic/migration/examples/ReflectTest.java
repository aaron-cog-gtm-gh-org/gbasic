package org.gbasic.migration.examples;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;

import static org.gbasic.migration.runtime.GbPrint.print;

public final class ReflectTest {
    private ReflectTest() {}

    public static void main(String[] args) {
        Map<String, Object> scope = new HashMap<>();
        Object num = GbNumber.integer(42);
        String str = "hi";
        List<Integer> arr = List.of(10, 20, 30);
        Map<String, Object> rec = record("alpha", 1, "beta", record("deep", 2), "gamma", List.of(true, false));
        scope.put("num", num);
        scope.put("str", str);
        scope.put("flag", true);
        scope.put("none", Missing.NOTHING);
        scope.put("unk", Missing.UNKNOWN);
        scope.put("arr", arr);
        scope.put("rec", rec);

        print("== variables ==");
        List<String> vars = variables(scope);
        scope.put("vars", vars);
        vars.forEach(GbPrint::print);

        print("== scalars ==");
        print(kind(num) + " " + category(num) + " ser=" + serializable(num));
        print(kind(str) + " count=" + count(str));
        print(kind(get(scope, "flag")));
        print(kind(get(scope, "none")));
        print(kind(get(scope, "unk")));

        print("== get ==");
        print(get(scope, "num"));
        print(kind(get(scope, "rec")));

        print("== record ==");
        print("count=" + count(rec));
        fields(rec).forEach(GbPrint::print);
        Object beta = field(rec, "beta");
        scope.put("beta", beta);
        print("beta.count=" + count(beta));
        print(field(beta, "deep"));

        print("== array ==");
        print("count=" + count(arr));
        print(element(arr, 0));
        print(element(arr, 2));
        Object gamma = field(rec, "gamma");
        scope.put("gamma", gamma);
        print(kind(gamma) + " count=" + count(gamma));
        print(element(gamma, 1));

        print("== inspect ==");
        Descriptor info = inspect(rec);
        scope.put("info", info);
        print(info.kind() + " " + info.type() + " " + info.category() + " ser=" + info.serializable()
                + " count=" + info.count());
        Descriptor si = inspect(str);
        scope.put("si", si);
        print(si.kind() + " " + si.category() + " count=" + si.count());

        print("== serializable ==");
        print(serializable(rec));
        print(serializable(arr));

        print("== cycle ==");
        scope.put("cyc", record());
        // The RHS is the pre-assignment value (examples/reflect_test.bas:66–67).
        Map<String, Object> cyc = record("self", get(scope, "cyc"));
        scope.put("cyc", cyc);
        print(kind(field(cyc, "self")));
        print(serializable(cyc));

        print("== recover ==");
        try {
            scope.put("bad", get(scope, "does_not_exist"));
        } catch (ReflectionError handled) {
            print("true");
        }
        print("continued");
    }

    private static Map<String, Object> record(Object... fields) {
        Map<String, Object> record = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) {
            record.put((String) fields[i], fields[i + 1]);
        }
        return Collections.unmodifiableMap(record);
    }

    static List<String> variables(Map<String, Object> scope) {
        return scope.keySet().stream().sorted().toList();
    }

    static Object get(Map<String, Object> scope, String name) {
        if (!scope.containsKey(name)) {
            throw new ReflectionError("reflect.get: unknown variable: " + name);
        }
        return scope.get(name);
    }

    static final class ReflectionError extends IllegalArgumentException {
        ReflectionError(String message) {
            super(message);
        }
    }

    private static String kind(Object value) {
        if (value instanceof GbNumber || value instanceof Integer) return "number";
        if (value instanceof String) return "string";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof Missing missing) return missing.toString();
        if (value instanceof List<?>) return "array";
        if (value instanceof Map<?, ?>) return "record";
        throw new ReflectionError("unsupported reflection value");
    }

    private static String category(Object value) {
        return value instanceof Map<?, ?> || value instanceof List<?> ? "container" : "scalar";
    }

    static int count(Object value) {
        if (value instanceof Map<?, ?> map) return map.size();
        if (value instanceof List<?> list) return list.size();
        if (value instanceof String text) return text.getBytes(StandardCharsets.UTF_8).length;
        throw new ReflectionError("reflect.count expects an array, record, or string");
    }

    private static List<String> fields(Map<String, Object> record) {
        return List.copyOf(record.keySet());
    }

    static Object field(Object value, String name) {
        if (!(value instanceof Map<?, ?> record)) {
            throw new ReflectionError("reflect.field expects a record and a field-name string");
        }
        if (!record.containsKey(name)) {
            throw new ReflectionError("reflect.field: unknown field: " + name);
        }
        return record.get(name);
    }

    static Object element(Object value, int index) {
        if (!(value instanceof List<?> list)) {
            throw new ReflectionError("reflect.element expects an array and a numeric index");
        }
        if (index < 0 || index >= list.size()) {
            throw new ReflectionError("reflect.element: index out of range");
        }
        return list.get(index);
    }

    static boolean serializable(Object value) {
        return serializable(value, 0);
    }

    private static boolean serializable(Object value, int depth) {
        if (depth > 256) return false;
        if (value instanceof List<?> list) return list.stream().allMatch(item -> serializable(item, depth + 1));
        if (value instanceof Map<?, ?> map) return map.values().stream().allMatch(item -> serializable(item, depth + 1));
        return value instanceof GbNumber || value instanceof Integer || value instanceof Boolean
                || value instanceof String || value instanceof Missing;
    }

    private static Descriptor inspect(Object value) {
        String kind = kind(value);
        return new Descriptor(kind, kind, category(value), serializable(value), count(value));
    }

    private record Descriptor(String kind, String type, String category, boolean serializable, int count) {}
}
