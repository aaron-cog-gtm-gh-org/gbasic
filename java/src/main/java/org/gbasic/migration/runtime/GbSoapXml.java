package org.gbasic.migration.runtime;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;
import org.w3c.dom.Attr;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.xml.sax.Attributes;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.XMLReader;
import org.xml.sax.helpers.DefaultHandler;

/**
 * The parts of gBASIC's xml module the migrated programs use: xml.parse into
 * node records, xml.encode back to text, and xml.canonicalize (Exclusive XML
 * Canonicalization 1.0, without comments) of an element chosen by ID or name.
 * Parsing never resolves external entities and refuses a DTD.
 */
public final class GbSoapXml {
    private static final String XMLNS_NS = "http://www.w3.org/2000/xmlns/";

    private GbSoapXml() {}

    /**
     * xml.parse(text, { keep_space }): the root element as a node record
     * { name, qname, ns, attrs, children }; ns is nothing outside a namespace,
     * attrs keyed as written with the namespace declarations first, children
     * element records and coalesced text.
     */
    public static Map<String, Object> parse(String text, boolean keepSpace) {
        try {
            SAXParserFactory f = SAXParserFactory.newInstance();
            f.setNamespaceAware(true);
            harden(f);
            XMLReader reader = f.newSAXParser().getXMLReader();
            reader.setFeature("http://xml.org/sax/features/namespace-prefixes", true);
            Builder b = new Builder(keepSpace);
            reader.setContentHandler(b);
            reader.setErrorHandler(QUIET);
            reader.parse(new InputSource(new StringReader(text)));
            if (b.root == null) {
                throw new GbError("xml: document is not well-formed: it has no root element");
            }
            return b.root;
        } catch (SAXException e) {
            throw new GbError("xml: document is not well-formed: " + e.getMessage(), e);
        } catch (IOException | ParserConfigurationException e) {
            throw new GbError("xml: " + e.getMessage(), e);
        }
    }

    private static void harden(SAXParserFactory f) throws ParserConfigurationException, SAXException {
        f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        f.setFeature("http://xml.org/sax/features/external-general-entities", false);
        f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
        f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
        f.setXIncludeAware(false);
    }

    private static final ErrorHandler QUIET = new ErrorHandler() {
        @Override
        public void warning(SAXParseException e) {}

        @Override
        public void error(SAXParseException e) throws SAXException {
            throw e;
        }

        @Override
        public void fatalError(SAXParseException e) throws SAXException {
            throw e;
        }
    };

    private static final class Builder extends DefaultHandler {
        private final boolean keepSpace;
        private final List<Map<String, Object>> stack = new ArrayList<>();
        private final List<StringBuilder> texts = new ArrayList<>();
        private final List<Boolean> hasText = new ArrayList<>();
        private Map<String, Object> root;

        Builder(boolean keepSpace) {
            this.keepSpace = keepSpace;
        }

        @Override
        public void startElement(String uri, String local, String qname, Attributes atts) {
            flush(false);
            Map<String, Object> rec = new LinkedHashMap<>();
            rec.put("name", local);
            rec.put("qname", qname);
            rec.put("ns", uri == null || uri.isEmpty() ? GbPrint.Missing.NOTHING : uri);
            Map<String, Object> attrs = new LinkedHashMap<>();
            for (int i = 0; i < atts.getLength(); i++) {
                String n = atts.getQName(i);
                if (n.equals("xmlns") || n.startsWith("xmlns:")) {
                    attrs.put(n, atts.getValue(i));
                }
            }
            for (int i = 0; i < atts.getLength(); i++) {
                String n = atts.getQName(i);
                if (!(n.equals("xmlns") || n.startsWith("xmlns:"))) {
                    attrs.put(n, atts.getValue(i));
                }
            }
            rec.put("attrs", attrs);
            rec.put("children", new ArrayList<Object>());
            if (!stack.isEmpty()) {
                children(stack.get(stack.size() - 1)).add(rec);
            } else {
                root = rec;
            }
            stack.add(rec);
            texts.add(new StringBuilder());
            hasText.add(false);
        }

        @Override
        public void endElement(String uri, String local, String qname) {
            flush(true);
            int top = stack.size() - 1;
            Map<String, Object> rec = stack.remove(top);
            texts.remove(top);
            boolean keepHere = keepSpace || hasText.remove(top);
            if (!keepHere) {
                children(rec).removeIf(c -> c instanceof String s && isBlank(s));
            }
        }

        @Override
        public void characters(char[] ch, int start, int length) {
            if (!stack.isEmpty()) {
                texts.get(texts.size() - 1).append(ch, start, length);
            }
        }

        @Override
        public void ignorableWhitespace(char[] ch, int start, int length) {
            characters(ch, start, length);
        }

        private void flush(boolean closing) {
            if (stack.isEmpty()) {
                return;
            }
            int top = stack.size() - 1;
            StringBuilder t = texts.get(top);
            if (t.length() > 0) {
                String s = t.toString();
                if (!isBlank(s)) {
                    hasText.set(top, true);
                }
                children(stack.get(top)).add(s);
                t.setLength(0);
            }
        }
    }

    private static boolean isBlank(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private static List<Object> children(Map<String, Object> rec) {
        return (List<Object>) rec.get("children");
    }

    /** xml.encode(node): the element as text, tag as written, attrs in order, empty as "/>". */
    public static String encode(Object node) {
        StringBuilder out = new StringBuilder();
        if (!isElement(node)) {
            throw new GbError("xml.encode: node must be an element record");
        }
        write(out, node);
        return out.toString();
    }

    private static boolean isElement(Object v) {
        return v instanceof Map<?, ?> m && m.get("name") instanceof String && m.get("children") instanceof List<?>;
    }

    private static void write(StringBuilder out, Object value) {
        if (!isElement(value)) {
            throw new GbError("xml.encode: an element record needs a string name and a children list");
        }
        Map<?, ?> elem = (Map<?, ?>) value;
        String tag = elem.get("qname") instanceof String q ? q : (String) elem.get("name");
        out.append('<').append(tag);
        if (elem.get("attrs") instanceof Map<?, ?> attrs) {
            for (Map.Entry<?, ?> a : attrs.entrySet()) {
                out.append(' ').append(a.getKey()).append("=\"");
                escapeTo(out, GbText.concat(a.getValue()), true);
                out.append('"');
            }
        }
        List<?> kids = (List<?>) elem.get("children");
        if (kids.isEmpty()) {
            out.append("/>");
            return;
        }
        out.append('>');
        for (Object k : kids) {
            if (isElement(k)) {
                write(out, k);
            } else if (k instanceof String s) {
                escapeTo(out, s, false);
            }
        }
        out.append("</").append(tag).append('>');
    }

    private static void escapeTo(StringBuilder out, String s, boolean attr) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append(attr ? "&quot;" : "\"");
                default -> out.append(c);
            }
        }
    }

    /**
     * xml.canonicalize(text, options) with the options id, id_attribute,
     * element and namespace: Exclusive C14N 1.0 without comments of the one
     * element they choose (or of the document). A DTD, an ID two elements
     * hold, and a name matched twice are refused, as the source refuses them.
     */
    public static String canonicalize(String text, Map<String, ?> options) {
        String id = null;
        String idAttr = null;
        String element = null;
        String ns = null;
        if (options != null) {
            for (Map.Entry<String, ?> o : options.entrySet()) {
                String k = o.getKey();
                if (!(k.equals("id") || k.equals("id_attribute") || k.equals("element") || k.equals("namespace"))) {
                    throw new GbError("xml.canonicalize has no option `" + k + "` in this runtime; its options are "
                            + "id, id_attribute, element and namespace (Exclusive C14N 1.0 without comments)");
                }
                if (!(o.getValue() instanceof String s) || s.isEmpty() || s.indexOf('\0') >= 0) {
                    throw new GbError("xml.canonicalize: `" + k + "` is text, not empty and with no NUL");
                }
                switch (k) {
                    case "id" -> id = s;
                    case "id_attribute" -> idAttr = s;
                    case "element" -> element = s;
                    default -> ns = s;
                }
            }
        }
        if (text.indexOf('\0') >= 0) {
            throw new GbError("xml.canonicalize: the document contains an interior NUL, which XML forbids");
        }
        if (ns != null && element == null) {
            throw new GbError("xml.canonicalize: `namespace` is the namespace of `element`, and no `element` was given");
        }
        if (idAttr != null && id == null) {
            throw new GbError("xml.canonicalize: `id_attribute` names where to find `id`, and no `id` was given");
        }
        Document doc = parseDom(text);
        if (doc.getDoctype() != null) {
            throw new GbError("xml.canonicalize: the document has a DTD (<!DOCTYPE>), which it refuses: SAML "
                    + "forbids one, and an entity the DTD declares would be read differently by xml.parse");
        }
        Element top = null;
        if (id != null) {
            String attr = idAttr != null ? idAttr : "ID";
            List<Element> found = new ArrayList<>();
            findId(doc.getDocumentElement(), attr, id, found);
            if (found.isEmpty()) {
                throw new GbError("xml.canonicalize: no element has " + attr + "=\"" + id + "\"");
            }
            if (found.size() > 1) {
                throw new GbError("xml.canonicalize: " + found.size() + " elements have " + attr + "=\"" + id
                        + "\", and a signed ID must be one element's (two is how a signature is wrapped round other content)");
            }
            top = found.get(0);
        }
        if (element != null) {
            List<Element> found = new ArrayList<>();
            findNamed(top != null ? top : doc.getDocumentElement(), element, ns, found);
            if (found.size() != 1) {
                throw new GbError("xml.canonicalize: " + (found.isEmpty() ? "no" : "more than one") + " element is named "
                        + element + (ns != null ? " in " + ns : "") + (top != null ? " inside the element with that ID" : "")
                        + ", and the one to canonicalize must be the only one");
            }
            top = found.get(0);
        }
        StringBuilder out = new StringBuilder();
        if (top != null) {
            c14n(out, top, new TreeMap<>());
        } else {
            boolean seenRoot = false;
            for (Node n = doc.getFirstChild(); n != null; n = n.getNextSibling()) {
                if (n.getNodeType() == Node.ELEMENT_NODE) {
                    c14n(out, (Element) n, new TreeMap<>());
                    seenRoot = true;
                } else if (n.getNodeType() == Node.PROCESSING_INSTRUCTION_NODE) {
                    if (seenRoot) {
                        out.append('\n');
                    }
                    pi(out, n);
                    if (!seenRoot) {
                        out.append('\n');
                    }
                }
            }
        }
        return out.toString();
    }

    private static Document parseDom(String text) {
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            f.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            f.setFeature("http://xml.org/sax/features/external-general-entities", false);
            f.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            f.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            f.setXIncludeAware(false);
            f.setExpandEntityReferences(false);
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            f.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            DocumentBuilder b = f.newDocumentBuilder();
            b.setErrorHandler(QUIET);
            return b.parse(new InputSource(new StringReader(text)));
        } catch (SAXException e) {
            throw new GbError("xml: document is not well-formed: " + e.getMessage(), e);
        } catch (IOException | ParserConfigurationException e) {
            throw new GbError("xml: " + e.getMessage(), e);
        }
    }

    private static void findId(Element e, String attr, String value, List<Element> found) {
        String ns = null;
        String local = attr;
        if (attr.startsWith("{") && attr.indexOf('}') > 0) {
            ns = attr.substring(1, attr.indexOf('}'));
            local = attr.substring(attr.indexOf('}') + 1);
        }
        NamedNodeMap attrs = e.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Attr a = (Attr) attrs.item(i);
            String aNs = a.getNamespaceURI();
            String aLocal = a.getLocalName() != null ? a.getLocalName() : a.getName();
            if (XMLNS_NS.equals(aNs) || !aLocal.equals(local)) {
                continue;
            }
            boolean nsMatches = ns == null ? aNs == null : ns.equals(aNs);
            if (nsMatches && a.getValue().equals(value)) {
                found.add(e);
            }
        }
        for (Node c = e.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element ce) {
                findId(ce, attr, value, found);
            }
        }
    }

    private static void findNamed(Element e, String name, String ns, List<Element> found) {
        if (name.equals(e.getLocalName()) && (ns == null || ns.equals(e.getNamespaceURI()))) {
            found.add(e);
        }
        for (Node c = e.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (c instanceof Element ce) {
                findNamed(ce, name, ns, found);
            }
        }
    }

    /** One element of the output: `rendered` holds the namespaces its output ancestors declared. */
    private static void c14n(StringBuilder out, Element e, TreeMap<String, String> rendered) {
        TreeMap<String, String> mine = new TreeMap<>(rendered);
        TreeMap<String, String> decls = new TreeMap<>();
        String prefix = e.getPrefix() == null ? "" : e.getPrefix();
        String uri = e.getNamespaceURI() == null ? "" : e.getNamespaceURI();
        utilize(prefix, uri, mine, decls);
        List<Attr> attrs = new ArrayList<>();
        NamedNodeMap all = e.getAttributes();
        for (int i = 0; i < all.getLength(); i++) {
            Attr a = (Attr) all.item(i);
            if (XMLNS_NS.equals(a.getNamespaceURI())) {
                continue;
            }
            attrs.add(a);
            if (a.getPrefix() != null && !a.getPrefix().equals("xml")) {
                utilize(a.getPrefix(), a.getNamespaceURI(), mine, decls);
            }
        }
        attrs.sort(Comparator.comparing((Attr a) -> a.getNamespaceURI() == null ? "" : a.getNamespaceURI())
                .thenComparing(a -> a.getLocalName() != null ? a.getLocalName() : a.getName()));
        out.append('<').append(e.getTagName());
        for (Map.Entry<String, String> d : decls.entrySet()) {
            out.append(d.getKey().isEmpty() ? " xmlns" : " xmlns:" + d.getKey()).append("=\"");
            attrEscape(out, d.getValue());
            out.append('"');
        }
        for (Attr a : attrs) {
            out.append(' ').append(a.getName()).append("=\"");
            attrEscape(out, a.getValue());
            out.append('"');
        }
        out.append('>');
        for (Node c = e.getFirstChild(); c != null; c = c.getNextSibling()) {
            switch (c.getNodeType()) {
                case Node.ELEMENT_NODE -> c14n(out, (Element) c, mine);
                case Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> textEscape(out, c.getNodeValue());
                case Node.PROCESSING_INSTRUCTION_NODE -> pi(out, c);
                default -> { }
            }
        }
        out.append("</").append(e.getTagName()).append('>');
    }

    private static void utilize(String prefix, String uri, TreeMap<String, String> mine, TreeMap<String, String> decls) {
        String have = mine.getOrDefault(prefix, "");
        if (!have.equals(uri) || (!prefix.isEmpty() && !mine.containsKey(prefix))) {
            mine.put(prefix, uri);
            decls.put(prefix, uri);
        }
    }

    private static void pi(StringBuilder out, Node n) {
        out.append("<?").append(n.getNodeName());
        String data = n.getNodeValue();
        if (data != null && !data.isEmpty()) {
            out.append(' ').append(data);
        }
        out.append("?>");
    }

    private static void attrEscape(StringBuilder out, String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '"' -> out.append("&quot;");
                case '\t' -> out.append("&#x9;");
                case '\n' -> out.append("&#xA;");
                case '\r' -> out.append("&#xD;");
                default -> out.append(c);
            }
        }
    }

    private static void textEscape(StringBuilder out, String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '\r' -> out.append("&#xD;");
                default -> out.append(c);
            }
        }
    }
}
