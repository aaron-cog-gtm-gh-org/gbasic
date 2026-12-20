package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrototype;

public final class PbiDeriveTest {
    private long seed = 5;

    public static void main(String[] args) {
        new PbiDeriveTest().run();
    }

    private void run() {
        var account = new GbPrototype().put("owner", "proto").link("bank", "Shared Bank")
                .reset("id", 0, () -> seed * 2).exclude("scratch", "temp");

        var a = account.derive();
        seed = 7;
        var b = account.derive();
        GbPrint.print(a.get("id"));
        GbPrint.print(b.get("id"));
        GbPrint.print(account.get("id"));

        a.put("owner", "Ada");
        GbPrint.print(a.get("owner"));
        GbPrint.print(b.get("owner"));

        GbPrint.print(a.has("scratch"));
        GbPrint.print(account.has("scratch"));

        a.put("bank", "Changed Bank");
        GbPrint.print(account.get("bank"));
        GbPrint.print(b.get("bank"));

        var d = account.derive(() -> new GbPrototype().put("id", 42).put("label", "custom"));
        GbPrint.print(d.get("id"));
        GbPrint.print(d.get("label"));

        seed = 100;
        var engine = new GbPrototype().reset("serial", 0, () -> seed);
        var car = new GbPrototype().put("motor", engine.derive());
        seed = 200;
        var c1 = car.derive();
        seed = 300;
        var c2 = car.derive();
        GbPrint.print(c1.get("motor", GbPrototype.class).get("serial"));
        GbPrint.print(c2.get("motor", GbPrototype.class).get("serial"));
        GbPrint.print(car.get("motor", GbPrototype.class).get("serial"));
    }
}
