package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;

public final class XmlHardCasesTest {
    static final String FIXTURE = "examples/fixtures/xml/hard_cases.xml";

    private XmlHardCasesTest() {}

    public static void main(String[] args) {
        try {
            run(System.out, Path.of(System.getProperty("gbasic.repo.root", "")).resolve(FIXTURE));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    static void run(PrintStream out, Path fixture) throws IOException {
        var doc = GbXml.parse(Files.readString(fixture, StandardCharsets.UTF_8));
        GbPrint.print(out, "root: " + doc.get("name") + " qname=" + doc.get("qname"));
        printAttributes(out, doc);
        printChildren(out, doc);
        printTextAndEncoding(out, doc);
    }

    static void printAttributes(PrintStream out, Map<String, Object> doc) {
        GbPrint.print(out, "attrs: " + GbPrint.format(doc.get("attrs")));
        var ids = GbXml.parse("<s xmlns:r=\"urn:r\" id=\"plain\" r:id=\"rel\"/>");
        GbPrint.print(out, "both ids: " + GbPrint.format(ids.get("attrs")));
    }

    static void printChildren(PrintStream out, Map<String, Object> doc) {
        var children = (List<?>) doc.get("children");
        GbPrint.print(out, "children: " + children.size());
        for (int i = 0; i < children.size(); i++) {
            Object child = children.get(i);
            if (child instanceof Map<?, ?> record) {
                GbPrint.print(out, i + " elem " + record.get("name") + " qname=" + record.get("qname")
                        + " text=[" + GbXml.text(child) + "]");
            } else {
                GbPrint.print(out, i + " text [" + GbPrint.format(child) + "]");
            }
        }
    }

    static void printTextAndEncoding(PrintStream out, Object doc) {
        GbPrint.print(out, "--- text() ---");
        printText(out, doc, "mixed:    ", "mixed");
        printText(out, doc, "entities: ", "entities");
        printText(out, doc, "cdata:    ", "cdata");
        printText(out, doc, "spaced:   ", "spaced");
        printText(out, doc, "utf8:     ", "utf8");
        printText(out, doc, "deep:     ", "nested/a/b/c");
        printText(out, doc, "empty:    ", "empty");
        GbPrint.print(out, "dups:     " + GbXml.findAll(doc, "dup").size());
        GbPrint.print(out, "--- encode ---");
        GbPrint.print(out, GbXml.encode(doc));
    }

    private static void printText(PrintStream out, Object doc, String label, String path) {
        GbPrint.print(out, label + "[" + GbXml.text(GbXml.find(doc, path)) + "]");
    }
}
