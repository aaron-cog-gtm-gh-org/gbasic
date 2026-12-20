package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlReader;

/**
 * Converted from {@code examples/xml_reader_test.bas}.
 * Spec: {@code docs/specs/xml_reader_test.md}.
 */
public final class XmlReaderTest {
    private static final String TEMP_PATH = "examples/tmp_xml_reader.xml";

    private XmlReaderTest() {}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        // XMLREAD-R01: write temp XML file (removing any pre-existing file first)
        String src = "<catalog>\n  <book id=\"b1\">\n    <title>XML</title>\n  </book>\n"
                + "  <book id=\"b2\">\n    <title>Streaming</title>\n  </book>\n</catalog>\n";
        Path f = GbXml.resolvePath(TEMP_PATH);
        try {
            if (Files.exists(f)) {
                Files.delete(f);
            }
            Files.writeString(f, src, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }

        // XMLREAD-R02..R05: stream events until EOF
        GbXmlReader r = GbXml.reader(f);
        int n = 0;
        while (true) {
            Map<String, Object> ev = GbXml.read(r);
            if (GbXml.isNothing(ev)) {
                break;
            }
            n++;
            String kind = (String) ev.get("kind");
            if ("text".equals(kind)) {
                GbPrint.print(kind + " [" + ev.get("text") + "] depth=" + GbPrint.format(ev.get("depth"))
                        + " line=" + GbPrint.format(ev.get("line")));
            } else {
                String attrnote = "";
                if ("element".equals(kind)) {
                    Map<String, Object> attrs = (Map<String, Object>) ev.get("attrs");
                    if (attrs.containsKey("id")) {
                        attrnote = " id=" + attrs.get("id");
                    }
                }
                GbPrint.print(kind + " " + ev.get("name") + attrnote + " depth=" + GbPrint.format(ev.get("depth"))
                        + " line=" + GbPrint.format(ev.get("line")));
            }
        }
        GbPrint.print("total_events=" + n);

        // XMLREAD-R06: idempotent close
        GbXml.close(r);
        GbXml.close(r);
        GbPrint.print("double_close_ok=true");

        // XMLREAD-R07: delete temp file
        try {
            Files.deleteIfExists(f);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
