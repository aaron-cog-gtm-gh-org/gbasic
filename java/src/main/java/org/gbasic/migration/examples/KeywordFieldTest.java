package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;

import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;

public final class KeywordFieldTest {
    private KeywordFieldTest() {}

    public static void main(String[] args) {
        var r = numbered("end", "on", "to", "as", "in", "error");
        GbPrint.print(concatenate(r, "end", "on", "to", "as", "in", "error"));

        var k = numbered("function", "program", "library", "modifier", "watch", "watchers");
        GbPrint.print(concatenate(k, "function", "program", "library", "modifier", "watch", "watchers"));

        var v = numbered("step", "unknown", "unwatch", "spawn", "export", "consider");
        GbPrint.print(concatenate(v, "step", "unknown", "unwatch", "spawn", "export", "consider"));

        r.put("end", 9);
        var n = Map.of("on", Map.of("to", Map.of("error", "deep")));
        GbPrint.print("assigned " + GbPrint.format(r.get("end")) + ", nested " + n.get("on").get("to").get("error"));
        GbPrint.print("bracket agrees: " + GbPrint.format(r.get("end")));
        printControlFlow(System.out, 1, 1);
    }

    private static Map<String, Integer> numbered(String... fields) {
        Map<String, Integer> record = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i++) {
            record.put(fields[i], i + 1);
        }
        return record;
    }

    private static String concatenate(Map<String, Integer> record, String... keys) {
        var text = new StringBuilder();
        for (String key : keys) {
            text.append(GbPrint.format(record.get(key)));
        }
        return text.toString();
    }

    static void printControlFlow(PrintStream out, int left, int right) {
        if (left == right) {
            GbPrint.print(out, "control flow intact");
        }
    }
}
