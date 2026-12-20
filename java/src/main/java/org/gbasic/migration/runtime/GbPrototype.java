package org.gbasic.migration.runtime;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class GbPrototype {
    private enum Policy { COPY, LINK, RESET, EXCLUDE }

    private static final class Cell {
        private Object value;

        private Cell(Object value) {
            this.value = value;
        }
    }

    private record Field(Policy policy, Cell cell, Supplier<?> reset) {}

    private final Map<String, Field> fields = new LinkedHashMap<>();

    public GbPrototype put(String key, Object value) {
        Field existing = fields.get(key);
        if (existing == null) {
            fields.put(key, new Field(Policy.COPY, new Cell(value), null));
        } else {
            existing.cell.value = value;
        }
        return this;
    }

    public GbPrototype link(String key, Object value) {
        fields.put(key, new Field(Policy.LINK, new Cell(value), null));
        return this;
    }

    public GbPrototype constructor(Consumer<GbPrototype> constructor) {
        return link("constructor", (Constructor) constructor::accept);
    }

    private interface Constructor {
        void run(GbPrototype instance);
    }

    public GbPrototype reset(String key, Object initial, Supplier<?> expression) {
        fields.put(key, new Field(Policy.RESET, new Cell(initial), expression));
        return this;
    }

    public GbPrototype exclude(String key, Object value) {
        fields.put(key, new Field(Policy.EXCLUDE, new Cell(value), null));
        return this;
    }

    public boolean has(String key) {
        return fields.containsKey(key);
    }

    public Object get(String key) {
        Field field = fields.get(key);
        if (field == null) {
            throw new IllegalArgumentException("unknown record field: " + key);
        }
        return field.cell.value;
    }

    public <T> T get(String key, Class<T> type) {
        return type.cast(get(key));
    }

    public void append(String key, Object element) {
        List<Object> array = new ArrayList<>((List<?>) get(key));
        array.add(element);
        put(key, array);
    }

    public GbPrototype copy() {
        return copyFields(false);
    }

    public GbPrototype derive() {
        return derive(GbPrototype::new);
    }

    public GbPrototype derive(Supplier<GbPrototype> overrides) {
        // src/eval.c:50094-50156 derives first, applies fresh overrides, then invokes this level's constructor.
        GbPrototype instance = copyFields(true);
        overrides.get().fields.forEach((key, field) -> instance.fields.put(key,
                new Field(field.policy, new Cell(copyValue(field.cell.value, false)), field.reset)));
        Field constructor = instance.fields.get("constructor");
        if (constructor != null && constructor.cell.value instanceof Constructor callback) {
            callback.run(instance);
        }
        return instance;
    }

    private GbPrototype copyFields(boolean deriving) {
        GbPrototype result = new GbPrototype();
        fields.forEach((key, field) -> {
            if (deriving && field.policy == Policy.EXCLUDE) {
                return;
            }
            if (field.policy == Policy.LINK) {
                result.fields.put(key, field);
            } else {
                Object value = deriving && field.policy == Policy.RESET
                        ? field.reset.get() : copyValue(field.cell.value, deriving);
                result.fields.put(key, new Field(field.policy, new Cell(value), field.reset));
            }
        });
        return result;
    }

    private static Object copyValue(Object value, boolean deriving) {
        if (value instanceof GbPrototype record) {
            return record.copyFields(deriving);
        }
        if (value instanceof List<?> list) {
            List<Object> result = new ArrayList<>(list.size());
            list.forEach(element -> result.add(copyValue(element, deriving)));
            return result;
        }
        return value;
    }
}
