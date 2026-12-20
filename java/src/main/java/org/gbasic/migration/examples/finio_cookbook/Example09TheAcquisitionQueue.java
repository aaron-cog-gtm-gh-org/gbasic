package org.gbasic.migration.examples.finio_cookbook;

import java.util.List;
import java.util.stream.Collectors;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioRegistry;

public final class Example09TheAcquisitionQueue {
    private static final String SOURCE = "examples/finio_cookbook/09_the_acquisition_queue.bas";

    private Example09TheAcquisitionQueue() {}

    public static void main(String[] args) {
        try {
            run(FinioAll.adapters());
        } catch (GbRuntimeException error) {
            GbPrint.print(System.err, error.diagnostic());
            System.exit(1);
        }
    }

    static void run(Object adapters) {
        List<Object> entries;
        try {
            entries = FinioRegistry.all(adapters);
        } catch (GbError error) {
            throw new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column());
        }

        GbPrint.print("-- what the queue holds");
        var coverage = FinioRegistry.coverage(entries);
        GbPrint.print("  formats:   " + GbPrint.format(field(coverage, "entries", 33, 41)));
        GbPrint.print("  families:  " + join(field(coverage, "families_present", 34, 39), 34, 31));
        GbPrint.print("  §14 names " + GbPrint.format(field(coverage, "design_domains", 35, 41)) + " candidate domains");
        GbPrint.print("");

        GbPrint.print("-- by acquisition class");
        var groups = FinioRegistry.byAcquisitionClass(entries);
        for (String kind : Finio.acquisitionClasses()) {
            Object ids = GbOps.index(groups, kind, site(41, 22));
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.GT,
                    GbOps.count(ids, site(42, 12)), GbNumber.integer(0), site(42, 23)), site(42, 9))) {
                GbPrint.print("  " + kind + ": " + join(ids, 43, 41));
            }
        }
        GbPrint.print("");

        GbPrint.print("-- what can be built from what we legitimately hold");
        GbPrint.print("  implementable: " + GbOps.count(FinioRegistry.implementable(entries), site(49, 43)));
        GbPrint.print("  blocked:       " + GbOps.count(FinioRegistry.blocked(entries), site(50, 43)));
        for (var blocked : FinioRegistry.blocked(entries)) {
            GbPrint.print("    " + field(blocked, "id", 52, 25)
                    + " (" + field(blocked, "acquisition_class", 52, 38) + ")");
            GbPrint.print("      " + field(blocked, "blocked_by", 53, 27));
        }
        GbPrint.print("");

        GbPrint.print("-- the evidence behind one shipped adapter");
        for (var entry : entries) {
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ,
                    field(entry, "id", 61, 13), "bai2", site(61, 17)), site(61, 9))) {
                for (var source : GbOps.iterable(field(entry, "specification_sources", 62, 29), site(62, 13))) {
                    GbPrint.print("  " + field(source, "source_type", 63, 32)
                            + ", retrieved " + field(source, "date_retrieved", 63, 66));
                }
                GbPrint.print("  implementation allowed:       " + GbPrint.format(field(entry, "implementation_allowed", 65, 68)));
                GbPrint.print("  spec may be redistributed:    " + GbPrint.format(field(entry, "spec_redistribution_allowed", 66, 68)));
                GbPrint.print("  samples may be redistributed: " + GbPrint.format(field(entry, "sample_redistribution_allowed", 67, 68)));
            }
        }
        GbPrint.print("");

        GbPrint.print("-- one entry, two axes");
        for (var entry : entries) {
            if (GbOps.condition(GbOps.compare(GbOps.Comparison.EQ,
                    field(entry, "id", 81, 13), "aba.nacha", site(81, 17)), site(81, 9))) {
                GbPrint.print("  state              " + field(entry, "state", 82, 46));
                GbPrint.print("  acquisition class  " + field(entry, "acquisition_class", 83, 46));
                GbPrint.print("  recognition        " + field(entry, "recognition_status", 84, 46));
                GbPrint.print("  read               " + field(entry, "read_status", 85, 46));
                GbPrint.print("  validation         " + field(entry, "validation_status", 86, 46));
                GbPrint.print("  write              " + field(entry, "write_status", 87, 46));
            }
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static Object field(Object record, String key, int line, int column) {
        return GbOps.field(record, key, site(line, column));
    }

    private static String join(Object values, int line, int column) {
        return GbOps.iterable(values, site(line, column)).stream().map(GbPrint::format)
                .collect(Collectors.joining(", "));
    }
}
