package org.gbasic.migration.runtime;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;

public final class GbXmlReader implements AutoCloseable {
    static final int MAX_DEPTH = 256;

    private InputStream stream;
    private XMLStreamReader reader;
    private boolean closed;
    private boolean positioned;
    private boolean eof;
    private final Deque<Integer> startLines = new ArrayDeque<>();
    private final Set<String> declaredEntities = new HashSet<>();
    private int depth = -1;

    private GbXmlReader(InputStream stream, XMLStreamReader reader) {
        this.stream = stream;
        this.reader = reader;
    }

    static GbXmlReader open(Path path) {
        InputStream in;
        try {
            in = Files.newInputStream(path);
        } catch (IOException e) {
            throw new GbXmlException("xml.reader: could not open '" + path + "' as XML", e);
        }
        try {
            XMLInputFactory factory = GbXml.newHardenedInputFactory();
            XMLStreamReader sr = factory.createXMLStreamReader(in, "UTF-8");
            return new GbXmlReader(in, sr);
        } catch (XMLStreamException e) {
            try {
                in.close();
            } catch (IOException ignored) {
                // best effort cleanup
            }
            throw new GbXmlException("xml.reader: could not open '" + path + "' as XML", e);
        }
    }

    private void ensureOpen(String fn) {
        if (closed || reader == null) {
            throw new GbXmlException("xml." + fn + " on a closed reader");
        }
    }

    private boolean advance() {
        try {
            if (!reader.hasNext()) {
                eof = true;
                positioned = false;
                return false;
            }
            int type = reader.next();
            positioned = true;
            if (type == XMLStreamConstants.DTD) {
                GbXml.collectDeclaredEntities(reader, declaredEntities);
            } else if (type == XMLStreamConstants.START_ELEMENT) {
                depth++;
                startLines.push(reader.getLocation().getLineNumber());
            } else if (type == XMLStreamConstants.END_ELEMENT) {
                // depth and startLines are popped after emitting/consuming END_ELEMENT
            }
            return true;
        } catch (XMLStreamException e) {
            throw GbXml.translateStreamException(e, "xml.read: parse error");
        }
    }

    private void finishCurrentIfEnd() {
        if (positioned && reader.getEventType() == XMLStreamConstants.END_ELEMENT) {
            if (!startLines.isEmpty()) {
                startLines.pop();
            }
            depth--;
        }
    }

    public Map<String, Object> read() {
        ensureOpen("read");
        if (eof) {
            return null;
        }
        while (true) {
            finishCurrentIfEnd();
            if (!advance()) {
                return null;
            }
            int type = reader.getEventType();
            int currentDepth = (type == XMLStreamConstants.START_ELEMENT || type == XMLStreamConstants.END_ELEMENT)
                    ? depth
                    : depth + 1;
            if (currentDepth > MAX_DEPTH) {
                throw new GbXmlException("xml.read: maximum nesting depth (" + MAX_DEPTH + ") exceeded");
            }
            if (type == XMLStreamConstants.ENTITY_REFERENCE) {
                String name = reader.getLocalName() != null ? reader.getLocalName() : "";
                throw GbXml.entityRefException("xml.read", declaredEntities, name, reader.getLocation());
            }
            if (type == XMLStreamConstants.START_ELEMENT) {
                return buildElementOrEndEvent("element", currentDepth, startLines.peek());
            }
            if (type == XMLStreamConstants.END_ELEMENT) {
                int line = startLines.isEmpty() ? reader.getLocation().getLineNumber() : startLines.peek();
                return buildElementOrEndEvent("end", currentDepth, line);
            }
            if (type == XMLStreamConstants.CHARACTERS || type == XMLStreamConstants.CDATA) {
                String text = reader.getText();
                if (text == null || GbXml.isAllWhitespace(text)) {
                    continue;
                }
                Map<String, Object> ev = new LinkedHashMap<>();
                ev.put("kind", "text");
                ev.put("depth", GbNumber.integer(currentDepth));
                ev.put("line", GbNumber.integer(reader.getLocation().getLineNumber()));
                ev.put("text", text);
                return ev;
            }
        }
    }

    public boolean skipTo(String localName) {
        ensureOpen("skip_to");
        if (localName == null) {
            throw new GbXmlException("xml.skip_to name must be a string");
        }
        if (eof) {
            return false;
        }
        while (true) {
            if (positioned && reader.getEventType() == XMLStreamConstants.START_ELEMENT) {
                if (localName.equals(reader.getLocalName())) {
                    return true;
                }
            }
            finishCurrentIfEnd();
            if (!advance()) {
                return false;
            }
            if (depth > MAX_DEPTH) {
                throw new GbXmlException("xml.skip_to: maximum nesting depth (" + MAX_DEPTH + ") exceeded");
            }
        }
    }

    public Map<String, Object> subtree() {
        ensureOpen("subtree");
        if (!positioned || reader.getEventType() != XMLStreamConstants.START_ELEMENT) {
            throw new GbXmlException("xml.subtree requires the cursor on a start element");
        }
        Map<String, Object> node = readElementSubtree(0);
        // Advance cursor to the next node past the materialized element's END_ELEMENT
        finishCurrentIfEnd();
        advance();
        return node;
    }

    private Map<String, Object> readElementSubtree(int relDepth) {
        if (relDepth > MAX_DEPTH) {
            throw new GbXmlException("xml: maximum nesting depth (" + MAX_DEPTH + ") exceeded");
        }
        String local = reader.getLocalName();
        String prefix = reader.getPrefix();
        String qname = (prefix != null && !prefix.isEmpty()) ? prefix + ":" + local : local;
        String nsUri = reader.getNamespaceURI();
        Map<String, Object> attrs = extractAttributes(reader);

        java.util.List<Object> rawChildren = new java.util.ArrayList<>();
        StringBuilder textBuf = null;
        boolean hasNonWsText = false;

        while (true) {
            if (!advance()) {
                throw new GbXmlException("xml.subtree: unexpected end of document");
            }
            int type = reader.getEventType();
            if (type == XMLStreamConstants.END_ELEMENT) {
                if (textBuf != null) {
                    rawChildren.add(textBuf.toString());
                }
                break;
            }
            if (type == XMLStreamConstants.START_ELEMENT) {
                if (textBuf != null) {
                    rawChildren.add(textBuf.toString());
                    textBuf = null;
                }
                rawChildren.add(readElementSubtree(relDepth + 1));
                finishCurrentIfEnd();
            } else if (type == XMLStreamConstants.CHARACTERS || type == XMLStreamConstants.CDATA) {
                String chunk = reader.getText();
                if (chunk != null && !chunk.isEmpty()) {
                    if (!GbXml.isAllWhitespace(chunk)) {
                        hasNonWsText = true;
                    }
                    if (textBuf == null) {
                        textBuf = new StringBuilder();
                    }
                    textBuf.append(chunk);
                }
            } else if (type == XMLStreamConstants.ENTITY_REFERENCE) {
                String name = reader.getLocalName() != null ? reader.getLocalName() : "";
                throw GbXml.entityRefException("xml", declaredEntities, name, reader.getLocation());
            }
        }

        java.util.List<Object> children = new java.util.ArrayList<>();
        for (Object item : rawChildren) {
            if (item instanceof String s) {
                if (hasNonWsText || !GbXml.isAllWhitespace(s)) {
                    children.add(s);
                }
            } else {
                children.add(item);
            }
        }

        Map<String, Object> rec = new LinkedHashMap<>();
        rec.put("name", local);
        rec.put("qname", qname);
        rec.put("ns", (nsUri != null && !nsUri.isEmpty()) ? nsUri : GbPrint.Missing.NOTHING);
        rec.put("attrs", attrs);
        rec.put("children", children);
        return rec;
    }

    private Map<String, Object> buildElementOrEndEvent(String kind, int evDepth, int line) {
        Map<String, Object> ev = new LinkedHashMap<>();
        ev.put("kind", kind);
        ev.put("depth", GbNumber.integer(evDepth));
        ev.put("line", GbNumber.integer(line));
        String local = reader.getLocalName() != null ? reader.getLocalName() : "";
        String prefix = reader.getPrefix();
        String qname = (prefix != null && !prefix.isEmpty()) ? prefix + ":" + local : local;
        String ns = reader.getNamespaceURI();
        ev.put("name", local);
        ev.put("qname", qname);
        ev.put("ns", (ns != null && !ns.isEmpty()) ? ns : GbPrint.Missing.NOTHING);
        ev.put("attrs", "element".equals(kind) ? extractAttributes(reader) : new LinkedHashMap<String, Object>());
        return ev;
    }

    static Map<String, Object> extractAttributes(XMLStreamReader sr) {
        Map<String, Object> attrs = new LinkedHashMap<>();
        int nsCount = sr.getNamespaceCount();
        for (int i = 0; i < nsCount; i++) {
            String p = sr.getNamespacePrefix(i);
            String uri = sr.getNamespaceURI(i);
            String key = (p != null && !p.isEmpty()) ? "xmlns:" + p : "xmlns";
            attrs.put(key, uri != null ? uri : "");
        }
        int attrCount = sr.getAttributeCount();
        for (int i = 0; i < attrCount; i++) {
            String p = sr.getAttributePrefix(i);
            String local = sr.getAttributeLocalName(i);
            String key = (p != null && !p.isEmpty()) ? p + ":" + local : local;
            String val = sr.getAttributeValue(i);
            attrs.put(key, val != null ? val : "");
        }
        return attrs;
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        if (reader != null) {
            try {
                reader.close();
            } catch (XMLStreamException ignored) {
                // idempotent close
            }
            reader = null;
        }
        if (stream != null) {
            try {
                stream.close();
            } catch (IOException ignored) {
                // idempotent close
            }
            stream = null;
        }
    }
}
