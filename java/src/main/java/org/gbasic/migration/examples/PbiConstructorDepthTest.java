package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrototype;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class PbiConstructorDepthTest {
    private final List<String> builds = new ArrayList<>();
    private final List<String> assemblies = new ArrayList<>();
    private final List<String> serials = new ArrayList<>();

    public static void main(String[] args) {
        new PbiConstructorDepthTest().run(System.out);
    }

    private int nextSerial() {
        serials.add("s");
        return serials.size();
    }

    private void buildEngine(GbPrototype receiver) {
        builds.add("b");
        receiver.put("built", builds.size());
    }

    private void assembleCar(GbPrototype receiver) {
        assemblies.add("a");
        receiver.put("assembled", assemblies.size());
    }

    static Object fieldOr(GbPrototype record, String name, Object fallback) {
        return record.has(name) ? record.get(name) : fallback;
    }

    static void check(PrintStream out, String label, Object got, Object want) {
        if (Objects.equals(got, want)) {
            GbPrint.print(out, "ok   " + label);
        } else {
            GbPrint.print(out, "MISMATCH " + label + ": got " + GbPrint.format(got) + ", want " + GbPrint.format(want));
        }
    }

    private void run(PrintStream out) {
        var engine = new GbPrototype().reset("serial", 0, this::nextSerial).constructor(this::buildEngine);
        var car = new GbPrototype().put("motor_a", engine.derive()).put("motor_b", engine)
                .constructor(this::assembleCar);

        check(out, "the literal's own `new engine` ran the constructor once", builds.size(), 1);
        check(out, "and the outer constructor has not run yet", assemblies.size(), 0);

        var c1 = car.derive();
        var c2 = car.derive();

        check(out, "outer constructor ran for c1", fieldOr(c1, "assembled", -1), 1);
        check(out, "outer constructor ran for c2", fieldOr(c2, "assembled", -1), 2);
        check(out, "outer constructor ran exactly twice", assemblies.size(), 2);

        var c1motorA = c1.get("motor_a", GbPrototype.class);
        var c2motorA = c2.get("motor_a", GbPrototype.class);
        var c1motorB = c1.get("motor_b", GbPrototype.class);
        var c2motorB = c2.get("motor_b", GbPrototype.class);

        check(out, "nested constructor never re-fired", builds.size(), 1);
        check(out, "c1.motor_a.built is the literal's value", fieldOr(c1motorA, "built", -1), 1);
        check(out, "c2.motor_a.built is the same value", fieldOr(c2motorA, "built", -1), 1);

        check(out, "nested reset re-fired for c1", c1motorA.get("serial"), 2);
        check(out, "nested reset re-fired for c2", c2motorA.get("serial"), 4);

        check(out, "nested prototype re-derives too (c1)", c1motorB.get("serial"), 3);
        check(out, "nested prototype re-derives too (c2)", c2motorB.get("serial"), 5);
        check(out, "and it has no constructor-written field", c2motorB.has("built"), false);

        check(out, "total engine constructor runs for two cars", builds.size(), 1);

        GbPrint.print(out, "engine constructor runs: " + builds.size());
        GbPrint.print(out, "car constructor runs: " + assemblies.size());
        GbPrint.print(out, "serials issued: " + serials.size());
    }
}
