package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.gbasic.migration.runtime.GbXmlReader;

/**
 * Converted from {@code examples/xml_refusals_test.bas}.
 * Spec: {@code docs/specs/xml_refusals_test.md}.
 */
public final class XmlRefusalsTest {
    private static final String TEMP_PATH = "examples/tmp_xml_refusals.xml";

    private XmlRefusalsTest() {}

    private static final class ErrorTrap {
        private String message;

        void capture(Runnable action) {
            try {
                action.run();
            } catch (GbXmlException e) {
                this.message = e.getMessage();
            }
        }

        boolean hasError() {
            return message != null;
        }

        String message() {
            return message == null ? "" : message;
        }

        void clear() {
            message = null;
        }
    }

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        // XMLREF-R01: on error goto next
        ErrorTrap err = new ErrorTrap();

        // XMLREF-R02: declared entity in text (line 1)
        err.capture(() -> GbXml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a>&y;</a>"));
        GbPrint.print("declared entity in text: " + err.message());
        err.clear();

        // XMLREF-R03: declared entity on line 3 between text
        err.capture(() -> GbXml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]>\n<a>\n<b>x &y; z</b></a>"));
        GbPrint.print("declared entity, line 3, between text: " + err.message());
        err.clear();

        // XMLREF-R04: predefined entities and character references expand
        GbPrint.print("[" + GbXml.text(GbXml.parse("<a>&lt;&gt;&amp;&apos;&quot;&#65;&#x42;</a>")) + "]");

        // XMLREF-R05: unused DTD entity parses cleanly
        Map<String, Object> unused = GbXml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a>plain</a>");
        GbPrint.print(((List<Object>) unused.get("children")).get(0));

        // XMLREF-R06: internal DTD entity in attribute expands
        Map<String, Object> inAttr = GbXml.parse("<!DOCTYPE a [<!ENTITY y 'Y'>]><a k='1&y;2'/>");
        GbPrint.print(((Map<String, Object>) inAttr.get("attrs")).get("k"));

        // XMLREF-R07: undeclared entity is a well-formedness error
        err.capture(() -> GbXml.parse("<a>&q;</a>"));
        GbPrint.print("undeclared entity: " + err.message());
        err.clear();

        // XMLREF-R08..R10: file, reader, and subtree refusals
        String doc = "<!DOCTYPE a [<!ENTITY y 'Y'>]>\n<a><b>ok</b><c>&y;</c></a>";
        Path f = GbXml.resolvePath(TEMP_PATH);
        try {
            Files.writeString(f, doc, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        err.capture(() -> GbXml.parseFile(f));
        GbPrint.print("parse_file: " + err.message());
        err.clear();

        GbXmlReader r = GbXml.reader(f);
        Map<String, Object> e = GbXml.read(r);
        GbPrint.print("reader before it: " + e.get("name"));
        GbXml.read(r);
        e = GbXml.read(r);
        GbPrint.print("reader text before it: " + e.get("text"));
        GbXml.read(r);
        GbXml.read(r);
        err.capture(() -> GbXml.read(r));
        GbPrint.print("reader at it: " + err.message());
        err.clear();
        GbXml.close(r);

        GbXmlReader r2 = GbXml.reader(f);
        GbXml.skipTo(r2, "b");
        GbPrint.print("subtree before it: " + GbXml.text(GbXml.subtree(r2)));
        GbXml.skipTo(r2, "c");
        err.capture(() -> GbXml.subtree(r2));
        GbPrint.print("subtree holding it: " + err.message());
        err.clear();
        GbXml.close(r2);

        try {
            Files.deleteIfExists(f);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }

        // XMLREF-R11: xml.text of a miss (unknown) and of a number
        Map<String, Object> t = GbXml.parse("<a><b><c>x</c></b><e></e></a>");
        err.capture(() -> GbXml.text(GbXml.find(t, "c")));
        GbPrint.print("text of a miss: " + err.message());
        err.clear();

        err.capture(() -> GbXml.text(GbNumber.integer(5)));
        GbPrint.print("text of a number: " + err.message());
        err.clear();

        // XMLREF-R12: accepted neighbours
        GbPrint.print("[" + GbXml.text(GbXml.find(t, "b/c")) + "]");
        GbPrint.print("[" + GbXml.text(GbXml.find(t, "e")) + "]");
        GbPrint.print("[" + GbXml.text(GbXml.find(t, "b")) + "]");
        Map<String, Object> bc = (Map<String, Object>) GbXml.find(t, "b/c");
        GbPrint.print("[" + GbXml.text(((List<Object>) bc.get("children")).get(0)) + "]");

        // XMLREF-R13: checking miss with is_unknown leaves error clear
        Object n = GbXml.find(t, "c");
        if (GbXml.isUnknown(n)) {
            GbPrint.print("a miss is decided before xml.text");
        }
        GbPrint.print("no error after it: " + (!err.hasError()));
    }
}
