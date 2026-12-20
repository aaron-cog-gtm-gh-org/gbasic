package org.gbasic.migration.runtime;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** A record value with fields in declaration order, including repeated names. */
public final class GbRecord {
    public record Field(String name, Object value) {
        public Field {
            Objects.requireNonNull(name);
            Objects.requireNonNull(value);
        }
    }

    @FunctionalInterface
    public interface Method {
        Object apply(GbRecord receiver, Object... args);
    }

    private final List<Field> fields;

    private GbRecord(List<Field> fields) {
        this.fields = List.copyOf(fields);
    }

    public static GbRecord of(Field... fields) {
        return new GbRecord(List.of(fields));
    }

    public List<Field> fields() {
        return fields;
    }

    public Object get(String name) {
        int index = slot(name);
        if (index < 0) {
            throw new IllegalArgumentException("unknown record field: " + name);
        }
        return fields.get(index).value();
    }

    public GbRecord with(String name, Object value) {
        int index = slot(name);
        Field field = new Field(name, value);
        List<Field> updated = new ArrayList<>(fields);
        if (index < 0) {
            updated.add(field);
        } else {
            updated.set(index, field);
        }
        return new GbRecord(updated);
    }

    public List<String> keys() {
        return fields.stream().map(Field::name).toList();
    }

    public List<Object> values() {
        return fields.stream().map(Field::value).toList();
    }

    public boolean has(String name) {
        return slot(name) >= 0;
    }

    public GbRecord removeKey(String name) {
        return new GbRecord(fields.stream().filter(field -> !field.name().equals(name)).toList());
    }

    public Object call(String name, Object... args) {
        if (get(name) instanceof Method method) {
            return method.apply(this, args);
        }
        throw new IllegalArgumentException("not a record method: " + name);
    }

    private int slot(String name) {
        for (int i = 0; i < fields.size(); i++) {
            // examples/record_string_keys_test.bas:17-18: the first declaration wins.
            if (fields.get(i).name().equals(name)) {
                return i;
            }
        }
        return -1;
    }
}
