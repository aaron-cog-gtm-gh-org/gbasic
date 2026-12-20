package org.gbasic.migration.examples;

import java.io.PrintStream;
import java.util.List;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;

public final class XmlFindPathsTest {
    static final String SOURCE = "<a><s><x>0</x></s><s><n>1</n><n>2</n></s><t><n>t</n></t>"
            + "<s><n>3</n><g><n>deep</n></g></s></a>";
    static final List<String> PATHS = List.of("s/n", "*/n", "s/*", "s/g/n", "t/n", "s/x", "*", "*/*", "*/*/n");

    private XmlFindPathsTest() {}

    public static void main(String[] args) {
        run(System.out);
    }

    static void run(PrintStream out) {
        var doc = GbXml.parse(SOURCE);
        for (String path : List.of("s/n", "*/n", "s/*", "s/g/n")) {
            GbPrint.print(out, path + ": " + texts(GbXml.findAll(doc, path)));
        }
        GbPrint.print(out, "s: " + GbXml.findAll(doc, "s").size());
        for (String path : List.of("s/n", "s/g/n", "*/n")) {
            GbPrint.print(out, "find " + path + ": " + GbXml.text(GbXml.find(doc, path)));
        }
        for (String path : List.of("n", "s/q")) {
            GbPrint.print(out, "find " + path + " misses: " + (GbXml.find(doc, path) == GbPrint.Missing.UNKNOWN));
            GbPrint.print(out, "find_all " + path + ": " + GbXml.findAll(doc, path).size());
        }
        GbPrint.print(out, "//s//n//: " + texts(GbXml.findAll(doc, "//s//n//")));
        GbPrint.print(out, "find is find_all's first for each: " + agree(out, doc));
        printLimits(out, doc);
    }

    static String texts(List<?> matches) {
        var result = new StringBuilder();
        for (Object element : matches) {
            result.append('[').append(GbXml.text(element)).append(']');
        }
        return result.toString();
    }

    static boolean agree(PrintStream out, Object doc) {
        boolean agree = true;
        for (String path : PATHS) {
            var all = GbXml.findAll(doc, path);
            if (!GbXml.text(GbXml.find(doc, path)).equals(GbXml.text(all.get(0)))) {
                agree = false;
                GbPrint.print(out, "differs: " + path);
            }
        }
        return agree;
    }

    static void printLimits(PrintStream out, Object doc) {
        GbPrint.print(out, "65 steps: " + errorMessage(() -> GbXml.find(doc, "s/".repeat(64) + "n")));
        GbPrint.print(out, "1024 bytes: " + errorMessage(() -> GbXml.findAll(doc, "x".repeat(1024))));
        GbPrint.print(out, "64 steps: " + (GbXml.find(doc, "s/".repeat(63) + "n") == GbPrint.Missing.UNKNOWN));
        GbPrint.print(out, "1023 bytes: " + GbXml.findAll(doc, "x".repeat(1023)).size());
    }

    private static String errorMessage(Runnable operation) {
        try {
            operation.run();
            return "";
        } catch (GbXmlException error) {
            return error.getMessage();
        }
    }
}
