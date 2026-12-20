package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.List;

import org.gbasic.migration.runtime.GbXml;
import org.gbasic.migration.runtime.GbXmlException;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.*;

class XmlEncodeTestParityTest {
    @Test
    void encV01Golden() throws IOException {
        assertStdout("examples/xml_encode_test.bas", XmlEncodeTest::main);
    }

    // examples/xml_encode_test.bas:4-7,32-34
    @Test
    void encV02EmptyAndNamespacedTreesRoundTrip() {
        for (String xml : List.of("<e/>", "<p:r xmlns:p='urn:x'><p:v>1</p:v></p:r>",
                "<r xmlns='urn:d'><v>1</v></r>")) {
            assertTrue(XmlEncodeTest.roundtrips(xml), xml);
        }
        assertEquals(List.of(), GbXml.parse("<e/>").get("children"));
        var node = GbXml.parse(GbXml.encode(GbXml.parse("<p:r xmlns:p='urn:x'/>")));
        assertEquals("p:r", node.get("qname"));
        assertEquals("urn:x", node.get("ns"));
    }

    // examples/xml_encode_test.bas:17-28
    @Test
    void encV03EscapesAttributeAndTextContexts() {
        assertEquals("<n note=\"a &quot;b&quot; &amp; c\">5 &lt; 10 &amp; 3 &gt; 1</n>",
                GbXml.encode(GbXml.parse(XmlEncodeTest.ESCAPED)));
        assertEquals("<x n=\"5\" s=\"a&lt;b&amp;c\">hello &amp; &lt;world&gt;</x>",
                GbXml.encode(XmlEncodeTest.handbuiltNode()));
    }

    // examples/xml_encode_test.bas:13-14,38-39
    @Test
    void encV04PrettyIndentsElementsButNotTheirText() {
        var order = GbXml.parse(XmlEncodeTest.ORDER);
        assertEquals("<order id=\"A1\"><item>Widget</item><item>Gadget</item></order>", GbXml.encode(order));
        assertEquals("<order id=\"A1\">\n  <item>Widget</item>\n  <item>Gadget</item>\n</order>",
                GbXml.encode(order, true));
    }

    // examples/xml_encode_test.bas:4-7
    @Test
    void encV05InvalidInputDoesNotProduceAComparison() {
        assertThrows(GbXmlException.class, () -> XmlEncodeTest.roundtrips("<e>"));
    }
}
