package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.List;

/**
 * Port of {@code stdlib/finio_all.bas} — every finio adapter this build carries, in canonical order.
 */
public final class FinioAll {
    private FinioAll() {}

    public static List<Finio.Adapter> adapters() {
        List<Finio.Adapter> out = new ArrayList<>(5);
        out.add(FinioNacha.adapter());
        out.add(FinioCamt.adapter());
        out.add(FinioBai2.adapter());
        out.add(FinioOfx.adapter());
        out.add(FinioPain001.adapter());
        return out;
    }

    public static Finio.Registry registry() {
        return Finio.registry(adapters());
    }

    public static List<String> ids() {
        List<String> out = new ArrayList<>(5);
        for (Finio.Adapter a : adapters()) {
            out.add(a.id());
        }
        return out;
    }
}
