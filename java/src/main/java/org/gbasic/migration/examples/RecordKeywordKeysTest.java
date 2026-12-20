package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;

public final class RecordKeywordKeysTest {
    private RecordKeywordKeysTest() {}

    static GbRecord reservedKeys() {
        return GbRecord.of(new Field("from", "src"), new Field("to", "dst"),
                new Field("next", 1L), new Field("end", 2L), new Field("error", "none"),
                new Field("for", 3L), new Field("if", 4L), new Field("in", 5L), new Field("not", 6L),
                new Field("print", 7L), new Field("while", 8L), new Field("function", 9L),
                new Field("as", "money"));
    }

    static GbRecord nonIdentifierKey() {
        return GbRecord.of().with("Rate (%)", 5L);
    }

    public static void main(String[] args) {
        GbRecord r = reservedKeys();
        GbPrint.print("from  = " + r.get("from"));
        GbPrint.print("to    = " + r.get("to"));
        GbPrint.print("next  = " + r.get("next"));
        GbPrint.print("end   = " + r.get("end"));
        GbPrint.print("error = " + r.get("error"));
        GbPrint.print("for   = " + r.get("for"));
        GbPrint.print("if    = " + r.get("if"));
        GbPrint.print("not   = " + r.get("not"));
        GbPrint.print("print = " + r.get("print"));
        GbPrint.print("as    = " + r.get("as"));

        long i = 0;
        while (i < 2) {
            i = i + 1;
        }
        GbPrint.print("keywords still parse as keywords: i = " + i);
        GbPrint.print("non-identifier key = " + nonIdentifierKey().get("Rate (%)"));
    }
}
