package org.gbasic.migration.examples;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.gbasic.migration.runtime.GbPrint;

public final class PbiNestedArrayTest {
    private PbiNestedArrayTest() {}

    static final class Serials {
        private final List<String> entries = new ArrayList<>();

        long next() {
            entries.add("s");
            return count();
        }

        long count() {
            return entries.size();
        }
    }

    record Field(String name, Object value, Supplier<?> reset) {
        static Field copy(String name, Object value) {
            return new Field(name, value, null);
        }

        Field derive() {
            return new Field(name, reset == null ? deriveValue(value) : reset.get(), reset);
        }
    }

    record Prototype(List<Field> fields) {
        static Prototype of(Field... fields) {
            return new Prototype(List.of(fields));
        }

        Prototype derive() {
            return new Prototype(fields.stream().map(Field::derive).toList());
        }

        Object get(String name) {
            return fields.stream().filter(field -> field.name().equals(name))
                    .findFirst().orElseThrow().value();
        }

        Prototype append(String name, String item) {
            return new Prototype(fields.stream().map(field -> {
                if (!field.name().equals(name)) {
                    return field;
                }
                List<Object> appended = new ArrayList<>((List<?>) field.value());
                appended.add(item);
                return new Field(name, List.copyOf(appended), field.reset());
            }).toList());
        }
    }

    private static Object deriveValue(Object value) {
        if (value instanceof Prototype prototype) {
            return prototype.derive();
        }
        if (value instanceof List<?> list && containsPrototype(list)) {
            return list.stream().map(PbiNestedArrayTest::deriveValue).toList();
        }
        return value;
    }

    private static boolean containsPrototype(Object value) {
        return value instanceof Prototype
                || (value instanceof List<?> list && list.stream().anyMatch(PbiNestedArrayTest::containsPrototype));
    }

    static Prototype engine(Serials serials) {
        return Prototype.of(new Field("serial", 0L, serials::next), Field.copy("rpm", 0L));
    }

    static String check(String label, long got, long want) {
        if (got == want) {
            return "ok   " + label;
        }
        return "MISMATCH " + label + ": got " + got + ", want " + want;
    }

    static long serialAt(Prototype container, String field, int... indices) {
        Object value = container.get(field);
        for (int index : indices) {
            value = ((List<?>) value).get(index);
        }
        return (long) ((Prototype) value).get("serial");
    }

    public static void main(String[] args) {
        Serials serials = new Serials();
        Prototype engine = engine(serials);
        Prototype car = Prototype.of(Field.copy("make", "Forda"), Field.copy("motor", engine.derive()));
        Prototype c1 = car.derive();
        Prototype c2 = car.derive();
        GbPrint.print(check("record field re-derives (c1)", serialAt(c1, "motor"), 2));
        GbPrint.print(check("record field re-derives (c2)", serialAt(c2, "motor"), 3));

        Prototype fleet = Prototype.of(Field.copy("motors", List.of(engine.derive())));
        Prototype f1 = fleet.derive();
        Prototype f2 = fleet.derive();
        GbPrint.print(check("array element re-derives (f1)", serialAt(f1, "motors", 0), 5));
        GbPrint.print(check("array element re-derives (f2)", serialAt(f2, "motors", 0), 6));

        Prototype depot = Prototype.of(Field.copy("racks", List.of(List.of(engine.derive()))));
        Prototype d1 = depot.derive();
        Prototype d2 = depot.derive();
        GbPrint.print(check("nested array re-derives (d1)", serialAt(d1, "racks", 0, 0), 8));
        GbPrint.print(check("nested array re-derives (d2)", serialAt(d2, "racks", 0, 0), 9));

        Prototype plain = Prototype.of(Field.copy("tags", List.of("x", "y")));
        Prototype p1 = plain.derive().append("tags", "z");
        GbPrint.print(check("plain array still forks on write (source)", ((List<?>) plain.get("tags")).size(), 2));
        GbPrint.print(check("plain array still forks on write (copy)", ((List<?>) p1.get("tags")).size(), 3));

        Prototype g1 = f1.derive();
        GbPrint.print(check("a derived instance is still a prototype", serialAt(g1, "motors", 0), 10));
        GbPrint.print("new_serial calls: " + serials.count());
    }
}
