package org.gbasic.migration.examples.libs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbRuntimeException;

public final class ClauseProbe {
    private ClauseProbe() {}

    public static String kind(Object... arguments) {
        GbRuntimeException.requireArity("kind", 1, arguments.length);
        return "record";
    }

    public static Object one(Object... arguments) {
        GbRuntimeException.requireArity("one", 1, arguments.length);
        return copyValue(arguments[0]);
    }

    private static Object copyValue(Object value) {
        if (value instanceof List<?> array) {
            List<Object> copy = new ArrayList<>(array.size());
            array.forEach(element -> copy.add(copyValue(element)));
            return copy;
        }
        if (value instanceof Map<?, ?> record) {
            Map<Object, Object> copy = new LinkedHashMap<>();
            record.forEach((key, field) -> copy.put(key, copyValue(field)));
            return copy;
        }
        if (value instanceof byte[] text) {
            return text.clone();
        }
        return value;
    }
}
