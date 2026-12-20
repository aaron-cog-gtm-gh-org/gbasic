package org.gbasic.migration.examples.finio_cookbook;

import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;

public final class Example02WhereAValueCameFrom {
    private static final String SOURCE = "examples/finio_cookbook/02_where_a_value_came_from.bas";
    private static final String PAYROLL = "tests/finio/nacha/payroll.ach";

    private Example02WhereAValueCameFrom() {}

    public static void main(String[] args) {
        try {
            run();
        } catch (GbRuntimeException error) {
            GbPrint.print(System.err, error.diagnostic());
            System.exit(1);
        }
    }

    static void run() {
        var registry = FinioAll.registry();
        var doc = read(registry);
        var record = GbOps.index(doc.records(), GbNumber.integer(2), site(24, 20));
        var index = field(record, "index", 25, 33);
        var kind = field(record, "kind", 25, 54);
        GbPrint.print("record " + GbPrint.format(index) + " is a " + GbPrint.format(kind)
                + ", " + GbPrint.format(field(record, "byte_length", 26, 29))
                + " bytes at offset " + GbPrint.format(field(record, "byte_offset", 26, 75)));
        GbPrint.print("");

        var layout = FinioNacha.layoutFor((String) kind);
        for (String concept : List.of("individual_name", "amount", "trace_number")) {
            var value = GbOps.index(field(record, "fields", 33, 17), concept, site(33, 23));
            var source = Finio.sourceValue(doc.source(), layout, GbOps.number(index).exactValue().intValueExact(), concept);
            GbPrint.print(concept + ":");
            GbPrint.print("  value  " + GbPrint.format(field(value, "value", 36, 41)));
            GbPrint.print("  raw    [" + GbPrint.format(field(value, "raw", 37, 35)) + "]");
            GbPrint.print("  where  " + Finio.describeLocation(source.location()));
        }
        GbPrint.print("");

        var text = Finio.sourceText(doc.source()).bytes();
        var amount = Finio.sourceValue(doc.source(), layout, GbOps.number(index).exactValue().intValueExact(), "amount");
        int offset = GbOps.number(field(amount.location(), "byte_offset", 47, 40)).exactValue().intValueExact();
        int length = GbOps.number(field(amount.location(), "byte_length", 47, 65)).exactValue().intValueExact();
        int start = Math.min(offset, text.length);
        String cut = GbText.decodeUtf8(Arrays.copyOfRange(text, start, start + Math.min(length, text.length - start)));
        GbPrint.print("slicing the whole file at that range gives [" + cut + "]");
        Object raw = field(field(field(record, "fields", 49, 67), "amount", 49, 74), "raw", 49, 81);
        GbPrint.print("which is the bytes the field reported: "
                + GbPrint.format(GbOps.compare(GbOps.Comparison.EQ, cut, raw, site(49, 64))));
    }

    private static Finio.Document read(Finio.Registry registry) {
        try {
            return Finio.readFile(registry, Path.of(PAYROLL), Map.of());
        } catch (Finio.ReadException error) {
            throw new GbRuntimeException(error.code(), error.getMessage(), error.source(), error.line(), error.column());
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static Object field(Object value, String key, int line, int column) {
        return GbOps.field(value, key, site(line, column));
    }
}
