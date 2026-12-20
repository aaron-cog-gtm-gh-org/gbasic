package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrototype;

import java.util.List;

public final class PbiCowTest {
    private PbiCowTest() {}

    public static void main(String[] args) {
        var base = new GbPrototype().put("name", "base").put("tags", List.of("x"))
                .put("inner", new GbPrototype().put("n", 1));

        var a = base.copy();
        a.put("name", "a");
        GbPrint.print(base.get("name"));
        GbPrint.print(a.get("name"));

        var b = base.copy();
        b.append("tags", "y");
        GbPrint.print(((List<?>) base.get("tags")).size());
        GbPrint.print(((List<?>) b.get("tags")).size());

        var c = base.copy();
        c.get("inner", GbPrototype.class).put("n", 99);
        GbPrint.print(base.get("inner", GbPrototype.class).get("n"));
        GbPrint.print(c.get("inner", GbPrototype.class).get("n"));

        var d = base.copy();
        d.put("name", "d");
        GbPrint.print(base.get("name"));
        GbPrint.print(d.get("name"));

        var proto = new GbPrototype().put("v", "orig");
        var i1 = proto.derive();
        proto.put("v", "changed proto");
        GbPrint.print(i1.get("v"));
        GbPrint.print(proto.get("v"));

        var shared = new GbPrototype().link("box", "old");
        var s1 = shared.derive();
        s1.put("box", "new");
        GbPrint.print(shared.get("box"));
        GbPrint.print(s1.get("box"));
    }
}
