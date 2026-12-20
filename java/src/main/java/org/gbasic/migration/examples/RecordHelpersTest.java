package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;

public final class RecordHelpersTest {
    private RecordHelpersTest() {}

    public static void main(String[] args) {
        Field x = new Field("x", 1L);
        Field y = new Field("y", 2L);
        GbPrint.print(GbRecord.of(x, y).keys());
        GbPrint.print(GbRecord.of().keys());
        GbPrint.print(GbRecord.of(x, y).values());
        GbPrint.print(GbRecord.of().values());
        GbPrint.print(GbRecord.of(x).has("x"));
        GbPrint.print(GbRecord.of(x).has("z"));
        GbPrint.print(GbRecord.of().has("x"));
        GbPrint.print(GbRecord.of(x, y).removeKey("x"));
        GbPrint.print(GbRecord.of(x, y).removeKey("z"));
        GbPrint.print(GbRecord.of().removeKey("x"));
    }
}
