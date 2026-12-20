package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GbXmlRuntimeTest {
    @Test
    void parsesOptionsAndRefusesUnknownOption() {
        Map<String, Object> opts = new LinkedHashMap<>();
        opts.put("keep_space", Boolean.TRUE);
        opts.put("positions", Boolean.TRUE);
        Map<String, Object> node = GbXml.parse("<p> <x/> </p>", opts);
        assertEquals(3, ((List<?>) node.get("children")).size());
        assertTrue(node.containsKey("line"));

        GbXmlException ex = assertThrows(
                GbXmlException.class,
                () -> GbXml.parse("<p/>", Map.of("unknown_opt", Boolean.TRUE)));
        assertEquals(GbXmlException.ERROR_CODE, ex.errorCode());
        assertEquals(GbXmlException.DOMAIN, ex.domain());
        assertEquals("xml.parse: unknown option 'unknown_opt' (known: keep_space, positions)", ex.getMessage());
    }

    @Test
    void blocksExternalEntityAndDtdFetch() {
        String xxe = "<!DOCTYPE foo [<!ENTITY ext SYSTEM \"file:///etc/passwd\">]><foo>&ext;</foo>";
        assertThrows(GbXmlException.class, () -> GbXml.parse(xxe));
    }

    @Test
    void enforcesNavigationWildcardsAndPathLimits() {
        Map<String, Object> doc = GbXml.parse("<a><s><n>1</n></s><s><n>2</n></s></a>");
        List<Map<String, Object>> all = GbXml.findAll(doc, "s/n");
        assertEquals(2, all.size());
        assertEquals("1", GbXml.text(all.get(0)));
        assertEquals("2", GbXml.text(all.get(1)));
        assertEquals("1", GbXml.text(GbXml.find(doc, "*/n")));
        assertEquals(GbPrint.Missing.UNKNOWN, GbXml.find(doc, ""));
        assertEquals(GbPrint.Missing.UNKNOWN, GbXml.find("not-an-element", "a"));
        assertTrue(GbXml.findAll("not-an-element", "a").isEmpty());

        String tooLong = "a".repeat(1024);
        assertThrows(GbXmlException.class, () -> GbXml.find(doc, tooLong));

        StringBuilder manySteps = new StringBuilder();
        for (int i = 0; i < 65; i++) {
            if (i > 0) {
                manySteps.append('/');
            }
            manySteps.append('a');
        }
        assertThrows(GbXmlException.class, () -> GbXml.find(doc, manySteps.toString()));
    }

    @Test
    void handlesAttrAndEncodeCompactAndPretty() {
        Map<String, Object> doc = GbXml.parse("<root id=\"1&quot;2\"><a>hi &amp; bye</a><b/></root>");
        assertEquals("1\"2", GbXml.attr(doc, "id"));
        assertEquals(GbPrint.Missing.UNKNOWN, GbXml.attr(doc, "missing"));
        assertEquals("fallback", GbXml.attr(doc, "missing", "fallback"));

        assertEquals("<root id=\"1&quot;2\"><a>hi &amp; bye</a><b/></root>", GbXml.encode(doc));
        String pretty = GbXml.encode(doc, true);
        assertEquals("<root id=\"1&quot;2\">\n  <a>hi &amp; bye</a>\n  <b/>\n</root>", pretty);

        assertThrows(GbXmlException.class, () -> GbXml.encode("not-an-element"));
    }

    @Test
    void readerGuardsUseAfterCloseAndAdjacentSubtrees(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("adj.xml");
        Files.writeString(file, "<r><item>A</item><item>B</item></r>", StandardCharsets.UTF_8);

        try (GbXmlReader r = GbXml.reader(file)) {
            assertTrue(GbXml.skipTo(r, "item"));
            assertEquals("A", GbXml.text(GbXml.subtree(r)));
            assertTrue(GbXml.skipTo(r, "item"));
            assertEquals("B", GbXml.text(GbXml.subtree(r)));
            assertFalse(GbXml.skipTo(r, "item"));
            assertNull(GbXml.read(r));
            GbXml.close(r);
            GbXml.close(r);
            GbXmlException ex = assertThrows(GbXmlException.class, () -> GbXml.read(r));
            assertEquals("xml.read on a closed reader", ex.getMessage());
        }
    }

    @Test
    void gbStringsHandlesUtf8BytesAndCodepoints() {
        String s = "héllo — 日本語";
        assertEquals(11, GbStrings.codepointLength(s));
        assertEquals(20, GbStrings.byteCount(s));
        assertEquals("héllo", GbStrings.byteSlice(s, 0, 6));
        assertEquals("héllo", GbStrings.mid(s, 0, 5));
        assertEquals("", GbStrings.byteSlice(s, 100, 5));
        assertEquals("", GbStrings.byteSlice(s, 0, 0));
        assertEquals("", GbStrings.mid(s, 100, 5));
        assertEquals("", GbStrings.mid(s, 0, 0));
    }

    @Test
    void handlesParseFileErrorsAndTypeRefusals(@TempDir Path dir) throws Exception {
        Path xml = dir.resolve("sample.xml");
        Files.writeString(xml, "<?xml version=\"1.0\"?><doc a='1'><child>ok</child></doc>", StandardCharsets.UTF_8);

        Map<String, Object> parsed = GbXml.parseFile(xml.toString());
        assertEquals("doc", parsed.get("name"));
        Map<String, Object> withPos = GbXml.parseFile(xml, Map.of("positions", Boolean.TRUE));
        assertTrue(withPos.containsKey("byte_start"));

        assertThrows(GbXmlException.class, () -> GbXml.parseFile(dir.resolve("missing.xml")));
        assertThrows(GbXmlException.class, () -> GbXml.parse("<unclosed>"));
        assertThrows(GbXmlException.class, () -> GbXml.parse((String) null));
        assertThrows(GbXmlException.class, () -> GbXml.reader(dir.resolve("missing.xml")));

        assertThrows(GbXmlException.class, () -> GbXml.text(GbPrint.Missing.NOTHING));
        assertThrows(GbXmlException.class, () -> GbXml.text(Boolean.TRUE));
        assertThrows(GbXmlException.class, () -> GbXml.text(List.of()));
        assertThrows(GbXmlException.class, () -> GbXml.text(Map.of("other", "v")));
        assertThrows(GbXmlException.class, () -> GbXml.read(null));
        assertThrows(GbXmlException.class, () -> GbXml.skipTo(null, "a"));
        assertThrows(GbXmlException.class, () -> GbXml.subtree(null));
        assertThrows(GbXmlException.class, () -> GbXml.close(null));

        try (GbXmlReader r = GbXml.reader(xml)) {
            assertThrows(GbXmlException.class, () -> GbXml.subtree(r));
        }
    }
}
