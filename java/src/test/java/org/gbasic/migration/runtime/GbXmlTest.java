package org.gbasic.migration.runtime;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GbXmlTest {
    @Test
    void strictXmlKeepsSourceOrderAndQualifiedNames() {
        var root = GbXml.parse("<r z='Z' xmlns:p='urn:p' b='B' xmlns='urn:d' p:a='A' a='plain'>"
                + "<p:n id='first'/> <n id='second'/></r>");
        assertEquals(List.of("name", "qname", "ns", "attrs", "children"), List.copyOf(root.keySet()));
        assertEquals("urn:d", root.get("ns"));
        assertInstanceOf(LinkedHashMap.class, root.get("attrs"));
        var attrs = (Map<?, ?>) root.get("attrs");
        assertEquals(List.of("xmlns:p", "xmlns", "z", "b", "p:a", "a"), List.copyOf(attrs.keySet()));
        assertEquals("A", GbXml.attr(root, "p:a"));
        assertEquals("plain", GbXml.attr(root, "a"));
        var first = assertInstanceOf(LinkedHashMap.class, GbXml.find(root, "n"));
        assertEquals("p:n", first.get("qname"));
        assertEquals("urn:p", first.get("ns"));
        assertEquals(List.of("first", "second"), GbXml.findAll(root, "n").stream()
                .map(n -> GbXml.attr(n, "id")).toList());
        assertTrue(GbXml.isUnknown(GbXml.find(root, "p:n")));
        assertTrue(GbXml.isUnknown(GbXml.find(root, "N")));
        assertEquals(root, GbXml.parse(GbXml.encode(root)));
    }

    @Test
    void strictXmlCoalescesMixedContentAndLeavesStoredWhitespaceIntact() throws Exception {
        var root = GbXml.parse(Files.readString(fixture("xml/hard_cases.xml")));
        assertEquals(GbPrint.Missing.NOTHING, root.get("ns"));
        assertEquals(10, ((List<?>) root.get("children")).size());
        assertEquals("text bold tail ital end", GbXml.text(GbXml.find(root, "mixed")));
        assertEquals("& < > \" é A", GbXml.text(GbXml.find(root, "entities")));
        assertEquals("raw <not> parsed & kept", GbXml.text(GbXml.find(root, "cdata")));
        assertEquals("leading and trailing", GbXml.text(GbXml.find(root, "spaced")));
        assertEquals("héllo — 日本語", GbXml.text(GbXml.find(root, "utf8")));
        assertEquals("", GbXml.text(GbXml.find(root, "empty")));
        assertEquals("<spaced>   leading and trailing   </spaced>", GbXml.encode(GbXml.find(root, "spaced")));
        var mixed = GbXml.parse("<r>  <!-- skip --><![CDATA[hi]]><?pi skip?> there<b>x</b> <i>y</i> </r>");
        assertEquals("hi therex y", GbXml.text(mixed));
        assertEquals("<r>  hi there<b>x</b> <i>y</i> </r>", GbXml.encode(mixed));
    }

    @Test
    void strictXmlRefusesMalformedInputAndDoesNotExpandDeclaredEntities() {
        assertEquals(5001, assertThrows(GbXmlException.class, () -> GbXml.parse("<r>")).errorCode());
        assertEquals("xml: the document contains an interior NUL, which XML forbids",
                error(() -> GbXml.parse("<r>\0</r>")));
        assertEquals("<r/>", GbXml.encode(GbXml.parse("<!DOCTYPE r [<!ELEMENT r EMPTY>]><r/>")));
        assertThrows(GbXmlException.class,
                () -> GbXml.parse("<!DOCTYPE r [<!ENTITY phrase 'sample'>]><r>&phrase;</r>"));
    }

    @Test
    void childPathsTraverseEveryMatchingParentInDocumentOrder() {
        var root = GbXml.parse("<a><s><x>0</x></s><s><n>1</n><n>2</n></s>"
                + "<t><n>t</n></t><s><n>3</n><g><n>deep</n></g></s></a>");
        assertEquals(List.of("1", "2", "3"), texts(GbXml.findAll(root, "//s//n//")));
        assertEquals(List.of("1", "2", "t", "3"), texts(GbXml.findAll(root, "*/n")));
        assertEquals(List.of("0", "1", "2", "3", "deep"), texts(GbXml.findAll(root, "s/*")));
        assertEquals("deep", GbXml.text(GbXml.find(root, "s/g/n")));
        assertEquals("1", GbXml.text(GbXml.find(root, "s/n")));
        for (String miss : List.of("", "///", "n", "s/q")) {
            assertTrue(GbXml.isUnknown(GbXml.find(root, miss)));
            assertEquals(List.of(), GbXml.findAll(root, miss));
        }
        assertTrue(GbXml.isUnknown(GbXml.find(GbPrint.Missing.UNKNOWN, "x".repeat(1024))));
        assertEquals(List.of(), GbXml.findAll(null, "x"));
    }

    @Test
    void pathValidationChecksUtf8BytesBeforeNonemptySteps() {
        var root = GbXml.parse("<r/>");
        assertEquals("xml.find: the path has more than 64 steps",
                error(() -> GbXml.find(root, "s/".repeat(64) + "n")));
        assertEquals("xml.find_all: the path is 1024 bytes, and a path may be at most 1023",
                error(() -> GbXml.findAll(root, "x".repeat(1024))));
        assertEquals("xml.find_all: the path is 1024 bytes, and a path may be at most 1023",
                error(() -> GbXml.findAll(root, "é".repeat(512))));
        assertEquals("xml.find: the path is 1096 bytes, and a path may be at most 1023",
                error(() -> GbXml.find(root, "s/".repeat(64) + "é".repeat(484))));
        assertTrue(GbXml.isUnknown(GbXml.find(root, "s/".repeat(63) + "n")));
        assertEquals(List.of(), GbXml.findAll(root, "x".repeat(1023)));
    }

    @Test
    void textAndAttributesDistinguishEmptyMissingAndDefaultValues() throws Exception {
        var root = GbXml.parse(Files.readString(fixture("edgar/form4_sample.xml")));
        assertEquals("0000320193", GbXml.text(GbXml.find(root, "issuer/*")));
        var txns = GbXml.findAll(root, "nonDerivativeTable/nonDerivativeTransaction");
        assertEquals(2, txns.size());
        String price = "transactionAmounts/transactionPricePerShare/value";
        assertTrue(GbXml.isUnknown(GbXml.find(txns.get(0), price)));
        assertEquals("296.42", GbXml.text(GbXml.find(txns.get(1), price)));
        assertEquals("\u00a0x\u00a0", GbXml.text(" \u00a0x\u00a0\t"));
        assertTrue(error(() -> GbXml.text(null)).startsWith("xml.text was given unknown"));
        assertTrue(error(() -> GbXml.text(GbPrint.Missing.UNKNOWN)).startsWith("xml.text was given unknown"));
        assertEquals("xml.text expects an element or a text child, not number", error(() -> GbXml.text(5)));

        var rec = GbXml.parse("<rec id='42' empty=''/>");
        assertEquals("42", GbXml.attr(rec, "id", "ignored"));
        assertEquals("", GbXml.attr(rec, "empty", "ignored"));
        assertTrue(GbXml.isUnknown(GbXml.attr(rec, "ID")));
        assertEquals("none", GbXml.attr(rec, "missing", "none"));
        assertEquals(0, GbXml.attr(null, "absent", 0));
    }

    @Test
    void compactAndPrettyEncodingMatchTheSourceRules() {
        var attrs = new LinkedHashMap<String, Object>();
        attrs.put("n", GbNumber.integer(5));
        attrs.put("d", 2.0);
        attrs.put("s", "a<b&c\"");
        var handbuilt = Map.of("name", "x", "attrs", attrs, "children", List.of("hello & <world> \""));
        assertEquals("<x n=\"5\" d=\"2\" s=\"a&lt;b&amp;c&quot;\">hello &amp; &lt;world&gt; \"</x>",
                GbXml.encode(handbuilt));
        assertEquals("<x n=\"5\" d=\"2\" s=\"a&lt;b&amp;c&quot;\">hello &amp; &lt;world&gt; \"</x>",
                GbXml.encode(handbuilt, true));
        assertEquals("<order id=\"A1\">\n  <item>Widget</item>\n  <item>Gadget</item>\n</order>",
                GbXml.encode(GbXml.parse("<order id='A1'><item>Widget</item><item>Gadget</item></order>"), true));
        assertEquals("<a>\n  ←\n  <b/>\n  <c/>\n</a>",
                GbXml.encode(GbXml.parse("<a>←<b/> <c/></a>"), true));
        assertEquals("xml.encode: node must be an element record", error(() -> GbXml.encode("text")));
        assertEquals("xml.encode: an element record needs a string name and a children list",
                error(() -> GbXml.encode(Map.of("name", "x"))));
    }

    @Test
    void htmlRecoversBrokenNestingAndKeepsInlineXbrlText() throws Exception {
        var filing = GbXml.parseHtml(String.join("\n", Files.readAllLines(fixture("edgar/tenk_10ka_sample.htm"))));
        assertEquals("html", filing.get("name"));
        var text = GbXml.text(filing);
        assertTrue(text.contains("SECURITIES AND EXCHANGE COMMISSION"));
        assertTrue(text.contains("For the fiscal year ended March 31, 2026"));
        assertTrue(text.contains("Emerging growth company"));

        var soup = GbXml.parseHtml("<html><body><h1>Title<p>Para one<b>bold<i>italic</body>");
        assertEquals("html", soup.get("name"));
        assertEquals("TitlePara onebolditalic", GbXml.text(soup));
        assertEquals("Title", GbXml.text(GbXml.find(soup, "body/h1")));
        assertEquals("italic", GbXml.text(GbXml.find(soup, "body/p/b/i")));
    }

    @Test
    void htmlHandlesDeclarationsVoidsOptionalEndsAndEntitiesWithoutLayout() {
        var root = GbXml.parseHtml("<!DOCTYPE html><?pi x?><HTML><BODY>"
                + "<P> A<BR><!--skip--><IX:NonNumeric FOO='x&amp;y'>x</IX:NonNumeric>"
                + "<SPAN/> y &nbsp;&copy;&euro;&apos;&#65 &#x1f642; &nope;</P>"
                + "<UL><LI>one<LI>two</UL><script>a < b && c</script></BODY>");
        assertEquals("x&y", GbXml.attr(GbXml.find(root, "body/p/nonnumeric"), "foo"));
        assertEquals(List.of("one", "two"), texts(GbXml.findAll(root, "body/ul/li")));
        assertEquals(List.of(), GbXml.findAll(root, "body/p/br/*"));
        assertEquals(List.of(), GbXml.findAll(root, "body/p/span/*"));
        assertEquals("Ax y \u00a0©€'A 🙂 &nope;onetwoa < b && c", GbXml.text(root));
        assertEquals("xml: could not parse HTML", error(() -> GbXml.parseHtml("")));
        assertEquals("xml: HTML document has no root element", error(() -> GbXml.parseHtml("  <!-- x --> ")));
    }

    @Test
    void htmlBytesHonorMetaCharsetAndHttpEquiv() {
        assertEquals("€", htmlByteText("<META CHARSET='WiNdOwS-1252'>", "\u0080"));
        assertEquals("€", htmlByteText(
                "<meta content='text/html; CHARSET = \"windows-1252\"' http-equiv=Content-Type>", "\u0080"));
        assertEquals("é\u0080", htmlByteText("<meta charset=iso-8859-1>", "\u00e9\u0080"));
        assertEquals("€", htmlByteText("<meta charset=utf-8>", "\u00e2\u0082\u00ac"));
        assertEquals("x", htmlByteText("<meta charset=windows-1252>", "x\u0081suffix"));
    }

    @Test
    void htmlBytesIgnoreXmlEncodingWithoutMetaCharset() {
        assertEquals("\u0080", htmlByteText("<?xml version='1.0' encoding='windows-1252'?>", "\u0080"));
    }

    @Test
    void htmlBytesHonorFirstMetaCharsetDespiteConflictingXmlEncoding() {
        assertEquals("€", htmlByteText("<?xml version='1.0' encoding='iso-8859-1'?>"
                + "<meta charset=windows-1252><meta charset=iso-8859-1>", "\u0080"));
    }

    @Test
    void htmlBytesIgnoreCharsetDecoysAndUseLenientUtf8Fallback() {
        assertEquals("€", htmlByteText("<!-- <meta charset=iso-8859-1> -->"
                + "<meta charset=windows-1252>", "\u0080"));
        assertEquals("\u0080", htmlByteText("<meta content='text/html; charset=windows-1252'>", "\u0080"));
        assertEquals("é cafÃ© ÿ", htmlByteText("<meta charset=utf-8>", "\u00e9 caf\u00c3\u00a9 \u00ff"));
        assertEquals("é", htmlByteText("<meta charset='unknown-charset'>", "\u00e9"));
        assertEquals("é", htmlByteText("<meta charset='invalid/name'>", "\u00e9"));
        assertEquals("éÿ", htmlByteText("", "\u00c3\u00a9\u00ff"));
    }

    private static String htmlByteText(String declaration, String bytes) {
        return GbXml.text(GbXml.parseHtmlBytes(
                (declaration + "<p>" + bytes + "</p>").getBytes(StandardCharsets.ISO_8859_1)));
    }

    private static String error(Runnable action) {
        var error = assertThrows(GbXmlException.class, action::run);
        assertEquals(5001, error.errorCode());
        return error.getMessage();
    }

    private static List<String> texts(List<?> nodes) {
        return nodes.stream().map(GbXml::text).toList();
    }

    private static Path fixture(String name) {
        return Path.of(System.getProperty("gbasic.repo.root"), "examples", "fixtures", name);
    }
}
