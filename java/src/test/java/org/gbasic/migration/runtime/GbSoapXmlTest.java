package org.gbasic.migration.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * GbSoapXml against the native xml module's answers to the same inputs
 * (fixtures/xml/oracle.bas, its stdout oracle.out). Where the JDK's parser
 * words a malformed document differently from libxml2, only the "xml: "
 * prefix is held; GbSoapXml's canonicalize reads the four options soap uses.
 */
class GbSoapXmlTest {
    private static final String SIGNED = "<e:Env xmlns:e='urn:e' xmlns:u='urn:u'><e:B u:Id='b1'><m:x xmlns:m='urn:m'>1</m:x></e:B>"
            + "<e:H ID='h1'><m:y xmlns:m='urn:m' xmlns:e='urn:e'/></e:H></e:Env>";

    private static List<String> oracle() throws Exception {
        String text = Files.readString(Path.of("src/test/resources/fixtures/xml/oracle.out"), StandardCharsets.UTF_8);
        List<String> out = new ArrayList<>();
        StringBuilder cur = null;
        for (String line : text.split("\n", -1)) {
            if (line.matches("^(C14N|ID|IDATTR|INSIDE|ELEMENT|ELEMENTBARE|REFUSED|PARSE|KEEP|NS|ENCODE) .*|^REFUSED $")) {
                if (cur != null) {
                    out.add(cur.toString());
                }
                cur = new StringBuilder(line);
            } else if (cur != null) {
                cur.append('\n').append(line);
            }
        }
        out.add(cur.toString().replaceAll("\n$", ""));
        return out;
    }

    private static String refused(Runnable f) {
        try {
            f.run();
            return "REFUSED ";
        } catch (GbError e) {
            return "REFUSED " + e.getMessage();
        }
    }

    @Test
    void canonicalizeParseAndEncodeAnswerAsTheNativeModule() throws Exception {
        List<String> want = oracle();
        List<String> got = new ArrayList<>();
        for (String d : List.of("<?pi  data ?><!-- c --><r b='2' a=\"1\"><e/><!-- x --><f>t&amp;&lt;&gt;\"</f></r><?after?>",
                "<r xmlns='urn:d' xmlns:a='urn:a' xmlns:z='urn:unused'><a:e a:k='v&#9;&#10;&#13;' z='&quot;&lt;&amp;'>x&#13;y</a:e></r>",
                "<p:r xmlns:p='urn:p' xmlns:q='urn:q'><q:s><p:t q:at='1'/></q:s></p:r>",
                "<r><![CDATA[a<b&c]]>  <s>  </s></r>")) {
            got.add("C14N " + GbSoapXml.canonicalize(d, Map.of()));
        }
        got.add("ID " + GbSoapXml.canonicalize(SIGNED, GbValues.record("id", "b1", "id_attribute", "{urn:u}Id")));
        got.add("IDATTR " + GbSoapXml.canonicalize(SIGNED, GbValues.record("id", "h1")));
        got.add("INSIDE " + GbSoapXml.canonicalize(SIGNED, GbValues.record("id", "h1", "element", "y", "namespace", "urn:m")));
        got.add("ELEMENT " + GbSoapXml.canonicalize(SIGNED, GbValues.record("element", "x", "namespace", "urn:m")));
        got.add("ELEMENTBARE " + GbSoapXml.canonicalize(SIGNED, GbValues.record("element", "y")));
        Object[][] tries = {{"<r/>", GbValues.record("nope", "x")}, {"<r/>", GbValues.record("id", "")},
            {"<r/>", GbValues.record("namespace", "urn:x")}, {"<r/>", GbValues.record("id_attribute", "ID")},
            {"<!DOCTYPE r [<!ENTITY e 'x'>]><r>&e;</r>", Map.of()}, {"<r><a u:Id='x' xmlns:u='urn:u'/><b Id='x'/></r>",
                GbValues.record("id", "x")}, {"<r><a/><a/></r>", GbValues.record("element", "a")},
            {"<r/>", GbValues.record("element", "a")}, {"<r>", Map.of()}, {"<r a='1' a='2'/>", Map.of()}};
        for (Object[] t : tries) {
            @SuppressWarnings("unchecked")
            Map<String, Object> o = (Map<String, Object>) t[1];
            got.add(refused(() -> GbSoapXml.canonicalize((String) t[0], o)));
        }
        got.add("PARSE " + GbCodec.jsonEncode(GbSoapXml.parse("<r a='1'>  <s> x </s>\n  <t/> tail <u>  </u></r>", false)));
        got.add("KEEP " + GbCodec.jsonEncode(GbSoapXml.parse("<r a='1'>  <s> x </s>\n  <t/></r>", true)));
        got.add("NS " + GbCodec.jsonEncode(GbSoapXml.parse("<p:r xmlns:p='urn:p' xmlns='urn:d'><s p:k='v'/></p:r>", false)));
        got.add("ENCODE " + GbSoapXml.encode(GbSoapXml.parse("<r a='&lt;&quot;&amp;'>a &amp; b &lt; c &gt; \"q\"<e/><f>x</f></r>", false)));
        got.add(refused(() -> GbSoapXml.parse("<r><a></r>", false)));
        got.add(refused(() -> GbSoapXml.parse("<!DOCTYPE r SYSTEM 'file:///etc/passwd'><r/>", false)));
        got.add(refused(() -> GbSoapXml.parse("", false)));

        assertEquals(want.size(), got.size());
        for (int i = 0; i < want.size(); i++) {
            String w = want.get(i);
            String g = got.get(i);
            if (w.startsWith("REFUSED xml.canonicalize has no option")) {
                assertEquals("REFUSED xml.canonicalize has no option `nope` in this runtime; its options are id, id_attribute,"
                        + " element and namespace (Exclusive C14N 1.0 without comments)", g);
            } else if (w.startsWith("REFUSED xml: ")) {
                assertTrue(g.startsWith("REFUSED xml: "), g);
            } else if (w.equals("REFUSED ")) {
                // native xml.parse reads past a DOCTYPE without fetching it; GbSoapXml refuses every DTD
                assertTrue(g.startsWith("REFUSED xml: "), g);
            } else {
                assertEquals(w, g);
            }
        }
    }

    @Test
    void aSignedIdHeldTwiceIsRefusedAsAWrappingAttack() {
        String twice = "<r xmlns:u='urn:u'><a u:Id='x'/><b u:Id='x'/></r>";
        GbError e = assertThrows(GbError.class, () -> GbSoapXml.canonicalize(twice, GbValues.record("id", "x", "id_attribute", "{urn:u}Id")));
        assertEquals("xml.canonicalize: 2 elements have {urn:u}Id=\"x\", and a signed ID must be one element's"
                + " (two is how a signature is wrapped round other content)", e.getMessage());
        assertThrows(GbError.class, () -> GbSoapXml.canonicalize("<r>\0</r>", Map.of()));
        assertThrows(GbError.class, () -> GbSoapXml.encode("text"));
        assertThrows(GbError.class, () -> GbSoapXml.encode(GbValues.record("name", "r")));
    }

    @Test
    void anExternalEntityIsNeverRead() {
        String xxe = "<?xml version='1.0'?><!DOCTYPE r [<!ENTITY x SYSTEM 'file:///etc/hostname'>]><r>&x;</r>";
        assertThrows(GbError.class, () -> GbSoapXml.parse(xxe, false));
        assertThrows(GbError.class, () -> GbSoapXml.canonicalize(xxe, Map.of()));
    }

    @Test
    void encodeWritesTextChildrenAndEscapes() {
        Map<String, Object> node = GbValues.record("name", "r", "qname", "p:r", "ns", "urn:p",
                "attrs", GbValues.record("k", "a\"<&>"), "children", GbValues.array("1 < 2 & 3 > 2",
                        GbValues.record("name", "e", "attrs", GbValues.record(), "children", GbValues.array())));
        assertEquals("<p:r k=\"a&quot;&lt;&amp;&gt;\">1 &lt; 2 &amp; 3 &gt; 2<e/></p:r>", GbSoapXml.encode(node));
    }
}
