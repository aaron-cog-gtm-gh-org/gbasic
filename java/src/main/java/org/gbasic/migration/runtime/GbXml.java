package org.gbasic.migration.runtime;

import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import org.xml.sax.helpers.DefaultHandler;

public final class GbXml {
    static final int MAX_DEPTH = 256;

    private GbXml() {}

    public static final class XmlException extends RuntimeException {
        XmlException(String message) {
            super(message);
        }

        private XmlException(String message, Throwable cause) {
            super(message, cause);
        }

        public int code() {
            return 5001;
        }
    }

    public static LinkedHashMap<String, Object> parse(String xml) {
        if (xml == null) {
            throw new XmlException("xml.parse expects a string");
        }
        if (xml.indexOf(0) >= 0) {
            throw new XmlException("xml: the document contains an interior NUL, which XML forbids");
        }
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newDefaultInstance();
            factory.setNamespaceAware(true);
            factory.setCoalescing(true);
            factory.setIgnoringComments(true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setAttribute("http://www.oracle.com/xml/jaxp/properties/maxElementDepth", MAX_DEPTH);
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler() {
                @Override
                public void error(SAXParseException error) throws SAXException {
                    throw error;
                }

                @Override
                public void fatalError(SAXParseException error) throws SAXException {
                    throw error;
                }
            });
            Element element = builder.parse(new InputSource(new StringReader(xml))).getDocumentElement();
            return fromDom(element, attributeOrder(xml));
        } catch (SAXParseException error) {
            throw new XmlException("xml: " + error.getMessage() + " (line " + error.getLineNumber()
                    + ", column " + error.getColumnNumber() + ")", error);
        } catch (SAXException | IOException | ParserConfigurationException | XMLStreamException error) {
            throw new XmlException("xml: " + error.getMessage(), error);
        }
    }

    // DOM's NamedNodeMap has no source-order contract.
    private static Deque<List<String>> attributeOrder(String xml) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLConstants.ACCESS_EXTERNAL_DTD, "");
        Deque<List<String>> order = new ArrayDeque<>();
        XMLStreamReader reader = factory.createXMLStreamReader(new StringReader(xml));
        try {
            while (reader.hasNext()) {
                if (reader.next() != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }
                List<String> keys = new ArrayList<>();
                for (int i = 0; i < reader.getNamespaceCount(); i++) {
                    String prefix = reader.getNamespacePrefix(i);
                    keys.add(prefix == null ? "xmlns" : "xmlns:" + prefix);
                }
                for (int i = 0; i < reader.getAttributeCount(); i++) {
                    String prefix = reader.getAttributePrefix(i);
                    String name = reader.getAttributeLocalName(i);
                    keys.add(prefix == null || prefix.isEmpty() ? name : prefix + ":" + name);
                }
                order.addLast(keys);
            }
        } finally {
            reader.close();
        }
        return order;
    }

    private static LinkedHashMap<String, Object> fromDom(Element element, Deque<List<String>> attributeOrder) {
        LinkedHashMap<String, Object> attrs = new LinkedHashMap<>();
        for (String key : attributeOrder.removeFirst()) {
            attrs.put(key, element.getAttribute(key));
        }
        List<Object> children = new ArrayList<>();
        boolean hasDirectText = false;
        for (Node child = element.getFirstChild(); child != null; child = child.getNextSibling()) {
            switch (child.getNodeType()) {
                case Node.ELEMENT_NODE -> children.add(fromDom((Element) child, attributeOrder));
                case Node.TEXT_NODE, Node.CDATA_SECTION_NODE -> {
                    String value = child.getNodeValue();
                    hasDirectText |= !isWhitespace(value);
                    appendText(children, value);
                }
                case Node.ENTITY_REFERENCE_NODE -> throw new XmlException(
                        "xml: a DTD-declared entity in text is not expanded: &" + child.getNodeName() + ";");
                default -> { }
            }
        }
        if (!hasDirectText) {
            children.removeIf(child -> child instanceof String value && isWhitespace(value));
        }
        return element(element.getLocalName(), element.getTagName(), element.getNamespaceURI(), attrs, children);
    }

    static LinkedHashMap<String, Object> element(String name, String qname, String ns,
            LinkedHashMap<String, Object> attrs, List<Object> children) {
        LinkedHashMap<String, Object> element = new LinkedHashMap<>();
        element.put("name", name);
        element.put("qname", qname);
        element.put("ns", ns == null ? GbPrint.Missing.NOTHING : ns);
        element.put("attrs", attrs);
        element.put("children", children);
        return element;
    }

    public static LinkedHashMap<String, Object> parseHtml(String html) {
        return GbHtml.parse(html);
    }

    public static Object find(Object node, String path) {
        List<Object> matches = findMatches(node, path, "find", true);
        return matches.isEmpty() ? null : matches.get(0);
    }

    public static List<Object> findAll(Object node, String path) {
        return findMatches(node, path, "find_all", false);
    }

    private static List<Object> findMatches(Object node, String path, String verb, boolean firstOnly) {
        if (path == null) {
            throw new XmlException("xml." + verb + " path must be a string");
        }
        List<Object> matches = new ArrayList<>();
        if (isElement(node)) {
            List<String> steps = pathSteps(path, verb);
            if (!steps.isEmpty()) {
                walk((Map<?, ?>) node, steps, 0, firstOnly, matches);
            }
        }
        return matches;
    }

    private static List<String> pathSteps(String path, String verb) {
        int nul = path.indexOf(0);
        String effectivePath = nul < 0 ? path : path.substring(0, nul);
        int bytes = effectivePath.getBytes(StandardCharsets.UTF_8).length;
        if (bytes > 1023) {
            throw new XmlException("xml." + verb + ": the path is " + bytes
                    + " bytes, and a path may be at most 1023");
        }
        List<String> steps = new ArrayList<>();
        for (String part : effectivePath.split("/")) {
            if (!part.isEmpty()) {
                if (steps.size() == 64) {
                    throw new XmlException("xml." + verb + ": the path has more than 64 steps");
                }
                steps.add(part);
            }
        }
        return steps;
    }

    private static boolean walk(Map<?, ?> node, List<String> steps, int offset, boolean firstOnly,
            List<Object> matches) {
        String step = steps.get(offset);
        for (Object child : children(node)) {
            if (child instanceof Map<?, ?> element && element.get("name") instanceof String name
                    && (step.equals("*") || step.equals(name))) {
                if (offset + 1 == steps.size()) {
                    matches.add(child);
                    if (firstOnly) {
                        return true;
                    }
                } else if (walk(element, steps, offset + 1, firstOnly, matches)) {
                    return true;
                }
            }
        }
        return false;
    }

    public static String text(Object node) {
        if (node == null || node == GbPrint.Missing.UNKNOWN) {
            throw new XmlException("xml.text was given unknown, which is what xml.find answers when nothing "
                    + "matched (a path is a chain of child names from the element it starts at); "
                    + "check the find with is_unknown first if a miss is expected");
        }
        if (!(node instanceof String) && !isElement(node)) {
            throw new XmlException("xml.text expects an element or a text child, not " + valueKind(node));
        }
        StringBuilder result = new StringBuilder();
        gatherText(node, result);
        int start = 0;
        int end = result.length();
        while (start < end && isWhitespace(result.charAt(start))) {
            start++;
        }
        while (end > start && isWhitespace(result.charAt(end - 1))) {
            end--;
        }
        return result.substring(start, end);
    }

    private static void gatherText(Object node, StringBuilder out) {
        if (node instanceof String value) {
            out.append(value);
        } else if (isElement(node)) {
            for (Object child : children((Map<?, ?>) node)) {
                gatherText(child, out);
            }
        }
    }

    public static Object attr(Object node, String key) {
        return attr(node, key, null);
    }

    public static Object attr(Object node, String key, Object defaultVal) {
        if (key == null) {
            throw new XmlException("xml.attr name must be a string");
        }
        if (isElement(node) && ((Map<?, ?>) node).get("attrs") instanceof Map<?, ?> attrs
                && attrs.containsKey(key)) {
            return attrs.get(key);
        }
        return defaultVal;
    }

    public static String encode(Object node) {
        return encode(node, false);
    }

    public static String encode(Object node, boolean pretty) {
        if (!isElement(node)) {
            throw new XmlException("xml.encode: node must be an element record");
        }
        StringBuilder out = new StringBuilder();
        writeElement((Map<?, ?>) node, out, pretty, 0);
        return out.toString();
    }

    private static void writeElement(Map<?, ?> element, StringBuilder out, boolean pretty, int depth) {
        if (!(element.get("name") instanceof String name)
                || !(element.get("children") instanceof List<?> children)) {
            throw new XmlException("xml.encode: an element record needs a string name and a children list");
        }
        String tag = element.get("qname") instanceof String qname ? qname : name;
        out.append('<').append(tag);
        if (element.get("attrs") instanceof Map<?, ?> attrs) {
            attrs.forEach((key, value) -> {
                out.append(' ').append(key).append("=\"");
                escape(attributeText(value), out, true);
                out.append('"');
            });
        }
        if (children.isEmpty()) {
            out.append("/>");
            return;
        }
        boolean indent = pretty && children.stream().anyMatch(GbXml::isElement);
        out.append('>');
        for (Object child : children) {
            if (isElement(child)) {
                if (indent) {
                    indent(out, depth + 1);
                }
                writeElement((Map<?, ?>) child, out, pretty, depth + 1);
            } else if (child instanceof String value && (!indent || !isWhitespace(value))) {
                if (indent) {
                    indent(out, depth + 1);
                }
                escape(value, out, false);
            }
        }
        if (indent) {
            indent(out, depth);
        }
        out.append("</").append(tag).append('>');
    }

    private static String attributeText(Object value) {
        if (value == null) {
            return "nothing";
        }
        if (value instanceof Float number) {
            return GbPrint.formatDouble(number.doubleValue());
        }
        if (value instanceof BigDecimal number) {
            return number.stripTrailingZeros().toPlainString();
        }
        if (value instanceof Number && !(value instanceof Double)) {
            return value.toString();
        }
        return GbPrint.format(value);
    }

    private static void indent(StringBuilder out, int depth) {
        out.append('\n').append("  ".repeat(depth));
    }

    private static void escape(String text, StringBuilder out, boolean attribute) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> out.append("&amp;");
                case '<' -> out.append("&lt;");
                case '>' -> out.append("&gt;");
                case '"' -> out.append(attribute ? "&quot;" : "\"");
                default -> out.append(ch);
            }
        }
    }

    private static boolean isElement(Object node) {
        return node instanceof Map<?, ?> record && record.containsKey("name");
    }

    private static List<?> children(Map<?, ?> node) {
        return node.get("children") instanceof List<?> children ? children : List.of();
    }

    static boolean isWhitespace(char ch) {
        return ch == ' ' || ch >= '\t' && ch <= '\r';
    }

    static boolean isWhitespace(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (!isWhitespace(text.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    static void appendText(List<Object> children, String text) {
        if (!text.isEmpty()) {
            int last = children.size() - 1;
            if (last >= 0 && children.get(last) instanceof String prior) {
                children.set(last, prior + text);
            } else {
                children.add(text);
            }
        }
    }

    private static String valueKind(Object value) {
        if (value == GbPrint.Missing.NOTHING) {
            return "nothing";
        }
        if (value instanceof Number || value instanceof GbNumber) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Map<?, ?>) {
            return "record";
        }
        return value.getClass().getSimpleName();
    }
}
