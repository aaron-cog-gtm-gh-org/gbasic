package org.gbasic.migration.runtime;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.xml.stream.Location;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import javax.xml.stream.events.EntityDeclaration;

public final class GbXml {
    static final int MAX_DEPTH = 256;
    private static final int MAX_PATH_BYTES = 1023;
    private static final int MAX_PATH_STEPS = 64;
    private static final Pattern UNDECLARED_ENTITY =
            Pattern.compile("The entity \"([^\"]+)\" was referenced, but not declared\\.");

    private GbXml() {}

    public static LinkedHashMap<String, Object> parseHtml(String html) {
        return GbHtml.parse(html);
    }

    public static final class HtmlSession {
        private String lastError;

        public LinkedHashMap<String, Object> parse(String html) {
            return GbHtml.parse(html, lastError, message -> lastError = message);
        }

        public LinkedHashMap<String, Object> parseBytes(byte[] html) {
            return parse(decodeHtmlBytes(html));
        }
    }

    /** Parse file-backed HTML using only meta charset and Content-Type declarations. */
    public static LinkedHashMap<String, Object> parseHtmlBytes(byte[] html) {
        return parseHtml(decodeHtmlBytes(html));
    }

    private static String decodeHtmlBytes(byte[] html) {
        String probe = new String(html, StandardCharsets.ISO_8859_1);
        int nul = probe.indexOf(0);
        if (nul >= 0) probe = probe.substring(0, nul);
        String encoding = GbHtml.metaCharset(probe);
        Charset charset = encoding == null ? StandardCharsets.UTF_8 : htmlCharset(encoding);
        if (!charset.equals(StandardCharsets.UTF_8)) {
            var decoder = charset.newDecoder();
            var decoded = CharBuffer.allocate((int) Math.ceil(html.length * (double) decoder.maxCharsPerByte()));
            var result = decoder.decode(ByteBuffer.wrap(html), decoded, true);
            if (result.isUnderflow()) decoder.flush(decoded);
            return decoded.flip().toString();
        }
        return decodeHtmlUtf8(html);
    }

    private static Charset htmlCharset(String name) {
        try {
            return Charset.forName(name);
        } catch (IllegalArgumentException ignored) {
            return StandardCharsets.UTF_8;
        }
    }

    private static String decodeHtmlUtf8(byte[] html) {
        var bytes = ByteBuffer.wrap(html);
        var chars = CharBuffer.allocate(html.length);
        var result = StandardCharsets.UTF_8.newDecoder().decode(bytes, chars, true);
        chars.flip();
        String text = chars.toString();
        if (result.isError()) {
            text += new String(html, bytes.position(), bytes.remaining(), StandardCharsets.ISO_8859_1);
        }
        return text;
    }

    static LinkedHashMap<String, Object> element(String name, String qname, String ns,
            Map<String, Object> attrs, List<Object> children) {
        var record = new LinkedHashMap<String, Object>();
        record.put("name", name);
        record.put("qname", qname);
        record.put("ns", (ns != null && !ns.isEmpty()) ? ns : GbPrint.Missing.NOTHING);
        record.put("attrs", attrs);
        record.put("children", children);
        return record;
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

    public static Path resolvePath(String path) {
        Path p = Path.of(path);
        if (p.isAbsolute() || Files.exists(p)) {
            return p;
        }
        String repoRoot = System.getProperty("gbasic.repo.root");
        if (repoRoot != null && !repoRoot.isEmpty()) {
            return Path.of(repoRoot).resolve(p);
        }
        return p;
    }

    static XMLInputFactory newHardenedInputFactory() {
        XMLInputFactory factory = XMLInputFactory.newInstance();
        // Hardened defaults: no external entities, no network access, no DTD entity expansion in text.
        // SUPPORT_DTD stays true so internal DTD declarations are recognized (allowing unused DTDs,
        // internal attribute entity expansion, and explicit refusal of DTD entities in text), while
        // IS_SUPPORTING_EXTERNAL_ENTITIES=false and a rejecting XMLResolver block all external/XXE access.
        factory.setProperty(XMLInputFactory.IS_NAMESPACE_AWARE, Boolean.TRUE);
        factory.setProperty(XMLInputFactory.IS_COALESCING, Boolean.FALSE);
        factory.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, Boolean.FALSE);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.TRUE);
        factory.setXMLResolver((publicID, systemID, baseURI, namespace) -> {
            throw new XMLStreamException("External entities are forbidden");
        });
        return factory;
    }

    static String dtdEntityRefusal(String prefix, int line, String entityName) {
        if ("xml.read".equals(prefix)) {
            return "xml.read: line " + line + " uses the entity &" + entityName
                    + "; in text, which the document's DTD declares, and xml expands no DTD entity in text, "
                    + "so its text would be lost; write the text in place of the entity";
        }
        return prefix + ": line " + line + " uses the entity &" + entityName
                + "; in text, which the document's DTD declares, and xml expands no DTD entity in text "
                + "(that is how XXE and billion-laughs attacks work), so its text would be lost; "
                + "write the text in place of the entity";
    }

    static GbXmlException entityRefException(
            String prefix, Set<String> declaredEntities, String entityName, Location loc) {
        int line = loc != null ? loc.getLineNumber() : -1;
        int col = loc != null ? loc.getColumnNumber() : -1;
        if (declaredEntities.contains(entityName)) {
            return new GbXmlException(dtdEntityRefusal(prefix, line, entityName));
        }
        if (line > 0) {
            return new GbXmlException(
                    "xml: Entity '" + entityName + "' not defined (line " + line + ", column " + col + ")");
        }
        return new GbXmlException("xml: Entity '" + entityName + "' not defined");
    }

    @SuppressWarnings("unchecked")
    static void collectDeclaredEntities(XMLStreamReader sr, Set<String> declaredEntities) {
        Object prop = sr.getProperty("javax.xml.stream.entities");
        if (prop instanceof List<?> list) {
            for (Object item : list) {
                if (item instanceof EntityDeclaration decl && decl.getName() != null) {
                    declaredEntities.add(decl.getName());
                }
            }
        }
    }

    /**
     * Reproduces libxml2's XML_PARSE_BIG_LINES line number reporting: libxml2 uses 65535 as a
     * sentinel in its 16-bit node->line field and stores a 1-based offset in node->psvi, which
     * shifts reported lines >= 65535 by +1 (see examples/xml_positions_test.bas:46 and .out:12).
     */
    static long libxml2Line(int line) {
        return line >= 65535 ? (long) line + 1L : (long) line;
    }

    static GbXmlException translateStreamException(XMLStreamException e, String fallback) {
        String raw = e.getMessage();
        Location loc = e.getLocation();
        int line = loc != null ? loc.getLineNumber() : -1;
        int col = loc != null ? loc.getColumnNumber() : -1;
        if (raw != null) {
            Matcher m = UNDECLARED_ENTITY.matcher(raw);
            if (m.find()) {
                String entity = m.group(1);
                if (line > 0) {
                    return new GbXmlException(
                            "xml: Entity '" + entity + "' not defined (line " + line + ", column " + col + ")", e);
                }
                return new GbXmlException("xml: Entity '" + entity + "' not defined", e);
            }
            if (line > 0) {
                return new GbXmlException("xml: " + raw + " (line " + line + ", column " + col + ")", e);
            }
            return new GbXmlException("xml: " + raw, e);
        }
        return new GbXmlException(fallback, e);
    }

    static boolean isAllWhitespace(String s) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (!isWhitespace(c)) {
                return false;
            }
        }
        return true;
    }

    static boolean isWhitespace(char ch) {
        return ch == ' ' || ch >= '\t' && ch <= '\r';
    }

    public static Map<String, Object> parse(String text) {
        return parse(text, false, false);
    }

    public static Map<String, Object> parse(String text, boolean keepSpace) {
        return parse(text, keepSpace, false);
    }

    public static Map<String, Object> parse(String text, Map<String, Object> options) {
        boolean[] flags = parseOptions(options);
        return parse(text, flags[0], flags[1]);
    }

    public static Map<String, Object> parseFile(String path) {
        return parseFile(resolvePath(path), false, false);
    }

    public static Map<String, Object> parseFile(Path path) {
        return parseFile(path, false, false);
    }

    public static Map<String, Object> parseFile(Path path, Map<String, Object> options) {
        boolean[] flags = parseOptions(options);
        return parseFile(path, flags[0], flags[1]);
    }

    private static boolean[] parseOptions(Map<String, Object> options) {
        boolean keepSpace = false;
        boolean wantPos = false;
        if (options != null) {
            for (Map.Entry<String, Object> entry : options.entrySet()) {
                String k = entry.getKey();
                if ("keep_space".equals(k)) {
                    keepSpace = isTruthy(entry.getValue());
                } else if ("positions".equals(k)) {
                    wantPos = isTruthy(entry.getValue());
                } else {
                    throw new GbXmlException(
                            "xml.parse: unknown option '" + k + "' (known: keep_space, positions)");
                }
            }
        }
        return new boolean[] {keepSpace, wantPos};
    }

    private static boolean isTruthy(Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        if (value == null || value == GbPrint.Missing.NOTHING || value == GbPrint.Missing.UNKNOWN) {
            return false;
        }
        if (value instanceof Number n) {
            return n.doubleValue() != 0.0;
        }
        if (value instanceof String s) {
            return !s.isEmpty();
        }
        return true;
    }

    private static Map<String, Object> parseFile(Path path, boolean keepSpace, boolean wantPos) {
        byte[] bytes;
        try {
            bytes = Files.readAllBytes(path);
        } catch (IOException e) {
            throw new GbXmlException("xml: could not read file as XML", e);
        }
        return parseBytes(bytes, keepSpace, wantPos);
    }

    private static Map<String, Object> parse(String text, boolean keepSpace, boolean wantPos) {
        if (text == null) {
            throw new GbXmlException("xml.parse expects a string");
        }
        if (text.indexOf(0) >= 0) {
            throw new GbXmlException("xml: the document contains an interior NUL, which XML forbids");
        }
        return parseBytes(text.getBytes(StandardCharsets.UTF_8), keepSpace, wantPos);
    }

    private static Map<String, Object> parseBytes(byte[] bytes, boolean keepSpace, boolean wantPos) {
        XMLInputFactory factory = newHardenedInputFactory();
        XMLStreamReader sr = null;
        Set<String> declaredEntities = new HashSet<>();
        try {
            sr = factory.createXMLStreamReader(new ByteArrayInputStream(bytes), "UTF-8");
            while (sr.hasNext()) {
                int type = sr.next();
                if (type == XMLStreamConstants.DTD) {
                    collectDeclaredEntities(sr, declaredEntities);
                } else if (type == XMLStreamConstants.START_ELEMENT) {
                    List<ByteRange> ranges = wantPos ? scanByteRanges(bytes) : null;
                    int[] rangeIdx = new int[] {0};
                    Map<String, Object> root = readElement(
                            sr, 1, keepSpace, wantPos, bytes, ranges, rangeIdx, declaredEntities);
                    // Drain trailing tokens to ensure document well-formedness past root
                    while (sr.hasNext()) {
                        sr.next();
                    }
                    return root;
                }
            }
            throw new GbXmlException("xml: document has no root element");
        } catch (XMLStreamException e) {
            String message = e.getMessage();
            Location location = e.getLocation();
            if (message != null && location != null) {
                if (message.contains("Content is not allowed in prolog.")) {
                    throw new GbXmlException("xml: Start tag expected, '<' not found (line " + location.getLineNumber()
                            + ", column " + location.getColumnNumber() + ")", e);
                }
                if (message.contains("The markup in the document following the root element must be well-formed.")) {
                    throw new GbXmlException("xml: Extra content at the end of the document (line " + location.getLineNumber()
                            + ", column " + (location.getColumnNumber() - 1) + ")", e);
                }
            }
            throw translateStreamException(e, "xml: document is not well-formed");
        } finally {
            if (sr != null) {
                try {
                    sr.close();
                } catch (XMLStreamException ignored) {
                    // ignore
                }
            }
        }
    }

    private static Map<String, Object> readElement(
            XMLStreamReader sr,
            int depth,
            boolean keepSpace,
            boolean wantPos,
            byte[] bytes,
            List<ByteRange> ranges,
            int[] rangeIdx,
            Set<String> declaredEntities)
            throws XMLStreamException {
        if (depth > MAX_DEPTH) {
            throw new GbXmlException("xml: maximum nesting depth (" + MAX_DEPTH + ") exceeded");
        }
        int myIdx = wantPos ? rangeIdx[0]++ : -1;
        int line = sr.getLocation().getLineNumber();
        String local = sr.getLocalName();
        String prefix = sr.getPrefix();
        String qname = (prefix != null && !prefix.isEmpty()) ? prefix + ":" + local : local;
        String nsUri = sr.getNamespaceURI();
        Map<String, Object> attrs = GbXmlReader.extractAttributes(sr);

        List<Object> rawChildren = new ArrayList<>();
        StringBuilder textBuf = null;
        boolean hasNonWsText = false;

        while (sr.hasNext()) {
            int type;
            try {
                type = sr.next();
            } catch (XMLStreamException e) {
                if (e.getLocation() != null && e.getMessage() != null
                        && e.getMessage().contains("XML document structures must start and end within the same entity.")) {
                    Location end = e.getLocation();
                    throw new GbXmlException("xml: Premature end of data in tag " + qname + " line " + line
                            + " (line " + end.getLineNumber() + ", column " + end.getColumnNumber() + ")", e);
                }
                if (e.getLocation() != null && e.getMessage() != null
                        && e.getMessage().contains("must be terminated by the matching end-tag")) {
                    Location end = e.getLocation();
                    String[] lines = new String(bytes, StandardCharsets.UTF_8).split("\\r\\n|\\r|\\n", -1);
                    int row = end.getLineNumber(), start = end.getColumnNumber() - 1;
                    if (row > 0 && row <= lines.length && start >= 2 && start < lines[row - 1].length()) {
                        String endLine = lines[row - 1];
                        int close = endLine.indexOf('>', start);
                        if (close > start && endLine.substring(start - 2, start).equals("</")) {
                            String actual = endLine.substring(start, close).stripTrailing();
                            throw new GbXmlException("xml: Opening and ending tag mismatch: " + qname + " line "
                                    + line + " and " + actual + " (line " + row + ", column "
                                    + (endLine.codePointCount(0, close + 1) + 1) + ")", e);
                        }
                    }
                }
                throw e;
            }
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
                rawChildren.add(readElement(
                        sr, depth + 1, keepSpace, wantPos, bytes, ranges, rangeIdx, declaredEntities));
            } else if (type == XMLStreamConstants.CHARACTERS || type == XMLStreamConstants.CDATA) {
                String chunk = sr.getText();
                if (chunk != null && !chunk.isEmpty()) {
                    if (!isAllWhitespace(chunk)) {
                        hasNonWsText = true;
                    }
                    if (textBuf == null) {
                        textBuf = new StringBuilder();
                    }
                    textBuf.append(chunk);
                }
            } else if (type == XMLStreamConstants.ENTITY_REFERENCE) {
                String entName = sr.getLocalName() != null ? sr.getLocalName() : "";
                throw entityRefException("xml", declaredEntities, entName, sr.getLocation());
            }
        }

        boolean keepHere = keepSpace || hasNonWsText;
        List<Object> children = new ArrayList<>();
        for (Object item : rawChildren) {
            if (item instanceof String s) {
                if (keepHere || !isAllWhitespace(s)) {
                    children.add(s);
                }
            } else {
                children.add(item);
            }
        }

        Map<String, Object> rec = element(local, qname, nsUri, attrs, children);

        if (wantPos) {
            rec.put("line", GbNumber.integer(libxml2Line(line)));
            if (ranges != null && myIdx >= 0 && myIdx < ranges.size()) {
                ByteRange r = ranges.get(myIdx);
                if (r.start >= 0 && r.end > r.start) {
                    rec.put("byte_start", GbNumber.integer(r.start));
                    rec.put("byte_end", GbNumber.integer(r.end));
                    if (r.contentStart >= r.start && r.contentEnd >= r.contentStart) {
                        rec.put("content_start", GbNumber.integer(r.contentStart));
                        rec.put("content_end", GbNumber.integer(r.contentEnd));
                    }
                    rec.put("attribute_bytes", scanAttributeBytes(bytes, r.start, r.tagEnd));
                }
            }
        }
        return rec;
    }

    private static final class ByteRange {
        final int start;
        final int tagEnd;
        int end = -1;
        int contentStart;
        int contentEnd = -1;

        ByteRange(int start, int tagEnd, int contentStart) {
            this.start = start;
            this.tagEnd = tagEnd;
            this.contentStart = contentStart;
        }
    }

    private static List<ByteRange> scanByteRanges(byte[] buf) {
        List<ByteRange> items = new ArrayList<>();
        Deque<ByteRange> open = new ArrayDeque<>();
        int n = buf.length;
        int i = 0;
        while (i < n) {
            if (buf[i] != '<') {
                i++;
                continue;
            }
            if (i + 3 < n && buf[i + 1] == '!' && buf[i + 2] == '-' && buf[i + 3] == '-') {
                // Comment <!-- ... -->
                i += 4;
                while (i + 2 < n && !(buf[i] == '-' && buf[i + 1] == '-' && buf[i + 2] == '>')) {
                    i++;
                }
                i = Math.min(n, i + 3);
            } else if (i + 8 < n && matchesAscii(buf, i, "<![CDATA[")) {
                i += 9;
                while (i + 2 < n && !(buf[i] == ']' && buf[i + 1] == ']' && buf[i + 2] == '>')) {
                    i++;
                }
                i = Math.min(n, i + 3);
            } else if (i + 1 < n && buf[i + 1] == '?') {
                i += 2;
                while (i + 1 < n && !(buf[i] == '?' && buf[i + 1] == '>')) {
                    i++;
                }
                i = Math.min(n, i + 2);
            } else if (i + 1 < n && buf[i + 1] == '!') {
                // DOCTYPE or markup declaration (may contain [...] internal subset)
                i += 2;
                int bracketDepth = 0;
                byte quote = 0;
                while (i < n) {
                    byte b = buf[i++];
                    if (quote != 0) {
                        if (b == quote) {
                            quote = 0;
                        }
                    } else if (b == '"' || b == '\'') {
                        quote = b;
                    } else if (b == '[') {
                        bracketDepth++;
                    } else if (b == ']' && bracketDepth > 0) {
                        bracketDepth--;
                    } else if (b == '>' && bracketDepth == 0) {
                        break;
                    }
                }
            } else if (i + 1 < n && buf[i + 1] == '/') {
                // End tag </...>
                int tagStart = i;
                i += 2;
                while (i < n && buf[i] != '>') {
                    i++;
                }
                int tagEnd = Math.min(n, i + 1);
                i = tagEnd;
                if (!open.isEmpty()) {
                    ByteRange r = open.pop();
                    r.contentEnd = tagStart;
                    r.end = tagEnd;
                }
            } else {
                // Start tag <name ...> or <name .../>
                int tagStart = i;
                int gt = i + 1;
                byte quote = 0;
                while (gt < n && (quote != 0 || buf[gt] != '>')) {
                    byte b = buf[gt];
                    if (quote != 0) {
                        if (b == quote) {
                            quote = 0;
                        }
                    } else if (b == '"' || b == '\'') {
                        quote = b;
                    }
                    gt++;
                }
                int tagEnd = Math.min(n, gt + 1);
                boolean selfClosing = gt > tagStart && buf[gt - 1] == '/';
                ByteRange r = new ByteRange(tagStart, tagEnd, selfClosing ? tagEnd : tagEnd);
                if (selfClosing) {
                    r.end = tagEnd;
                    r.contentStart = tagEnd;
                    r.contentEnd = tagEnd;
                } else {
                    open.push(r);
                }
                items.add(r);
                i = tagEnd;
            }
        }
        return items;
    }

    private static boolean matchesAscii(byte[] buf, int offset, String ascii) {
        if (offset + ascii.length() > buf.length) {
            return false;
        }
        for (int j = 0; j < ascii.length(); j++) {
            if (buf[offset + j] != (byte) ascii.charAt(j)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isAsciiSpace(byte b) {
        return b == ' ' || b == '\t' || b == '\n' || b == '\r' || b == '\f' || b == 0x0B;
    }

    private static Map<String, Object> scanAttributeBytes(byte[] buf, int start, int tagEnd) {
        Map<String, Object> out = new LinkedHashMap<>();
        int i = start + 1;
        while (i < tagEnd && !isAsciiSpace(buf[i]) && buf[i] != '>' && buf[i] != '/') {
            i++;
        }
        while (true) {
            while (i < tagEnd && isAsciiSpace(buf[i])) {
                i++;
            }
            if (i >= tagEnd || buf[i] == '>' || buf[i] == '/') {
                break;
            }
            int nameStart = i;
            while (i < tagEnd && buf[i] != '=' && !isAsciiSpace(buf[i])) {
                i++;
            }
            int nameEnd = i;
            while (i < tagEnd && (isAsciiSpace(buf[i]) || buf[i] == '=')) {
                i++;
            }
            if (i >= tagEnd || (buf[i] != '"' && buf[i] != '\'')) {
                break;
            }
            byte quote = buf[i++];
            int valueStart = i;
            while (i < tagEnd && buf[i] != quote) {
                i++;
            }
            String attrName = new String(buf, nameStart, nameEnd - nameStart, StandardCharsets.UTF_8);
            Map<String, Object> range = new LinkedHashMap<>();
            range.put("byte_start", GbNumber.integer(valueStart));
            range.put("byte_end", GbNumber.integer(i));
            out.put(attrName, range);
            i++;
        }
        return out;
    }

    // ===== Navigation helpers =================================================

    @SuppressWarnings("unchecked")
    private static boolean isElement(Object value) {
        return value instanceof Map<?, ?> map && map.containsKey("name");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asElement(Object value) {
        return (Map<String, Object>) value;
    }

    private static List<String> splitPath(String verb, String path) {
        int nul = path.indexOf(0);
        if (nul >= 0) {
            path = path.substring(0, nul);
        }
        int byteLen = path.getBytes(StandardCharsets.UTF_8).length;
        if (byteLen > MAX_PATH_BYTES) {
            throw new GbXmlException(
                    "xml." + verb + ": the path is " + byteLen + " bytes, and a path may be at most " + MAX_PATH_BYTES);
        }
        List<String> steps = new ArrayList<>();
        int i = 0;
        int n = path.length();
        while (i < n) {
            while (i < n && path.charAt(i) == '/') {
                i++;
            }
            if (i >= n) {
                break;
            }
            if (steps.size() == MAX_PATH_STEPS) {
                throw new GbXmlException("xml." + verb + ": the path has more than " + MAX_PATH_STEPS + " steps");
            }
            int start = i;
            while (i < n && path.charAt(i) != '/') {
                i++;
            }
            steps.add(path.substring(start, i));
        }
        return steps;
    }

    private static boolean pathWalk(
            Map<String, Object> elem,
            List<String> steps,
            int idx,
            boolean firstOnly,
            List<Map<String, Object>> results) {
        Object chObj = elem.get("children");
        if (!(chObj instanceof List<?> children)) {
            return false;
        }
        String wanted = steps.get(idx);
        for (Object item : children) {
            if (!isElement(item)) {
                continue;
            }
            Map<String, Object> child = asElement(item);
            Object nmObj = child.get("name");
            if (!(nmObj instanceof String nm)) {
                continue;
            }
            if (!"*".equals(wanted) && !wanted.equals(nm)) {
                continue;
            }
            if (idx + 1 == steps.size()) {
                results.add(child);
                if (firstOnly) {
                    return true;
                }
            } else if (pathWalk(child, steps, idx + 1, firstOnly, results)) {
                return true;
            }
        }
        return false;
    }

    public static Object find(Object node, String path) {
        if (path == null) {
            throw new GbXmlException("xml.find path must be a string");
        }
        if (!isElement(node)) {
            return GbPrint.Missing.UNKNOWN;
        }
        List<String> steps = splitPath("find", path);
        if (steps.isEmpty()) {
            return GbPrint.Missing.UNKNOWN;
        }
        List<Map<String, Object>> results = new ArrayList<>(1);
        if (!pathWalk(asElement(node), steps, 0, true, results)) {
            return GbPrint.Missing.UNKNOWN;
        }
        return results.get(0);
    }

    public static List<Map<String, Object>> findAll(Object node, String path) {
        if (path == null) {
            throw new GbXmlException("xml.find_all path must be a string");
        }
        if (!isElement(node)) {
            return new ArrayList<>();
        }
        List<String> steps = splitPath("find_all", path);
        if (steps.isEmpty()) {
            return new ArrayList<>();
        }
        List<Map<String, Object>> results = new ArrayList<>();
        pathWalk(asElement(node), steps, 0, false, results);
        return results;
    }

    public static String text(Object node) {
        if (node == null || isUnknown(node)) {
            throw new GbXmlException(
                    "xml.text was given unknown, which is what xml.find answers when nothing matched "
                            + "(a path is a chain of child names from the element it starts at); "
                            + "check the find with is_unknown first if a miss is expected");
        }
        if (!(node instanceof String) && !isElement(node)) {
            throw new GbXmlException("xml.text expects an element or a text child, not " + gbasicTypeName(node));
        }
        StringBuilder sb = new StringBuilder();
        gatherText(node, sb);
        int start = 0;
        int end = sb.length();
        while (start < end && isWhitespace(sb.charAt(start))) {
            start++;
        }
        while (end > start && isWhitespace(sb.charAt(end - 1))) {
            end--;
        }
        return sb.substring(start, end);
    }

    private static void gatherText(Object node, StringBuilder sb) {
        if (node instanceof String s) {
            sb.append(s);
            return;
        }
        if (isElement(node)) {
            Object chObj = asElement(node).get("children");
            if (chObj instanceof List<?> children) {
                for (Object c : children) {
                    gatherText(c, sb);
                }
            }
        }
    }

    private static String gbasicTypeName(Object value) {
        if (value == null || value == GbPrint.Missing.NOTHING) {
            return "nothing";
        }
        if (value == GbPrint.Missing.UNKNOWN) {
            return "unknown";
        }
        if (value instanceof GbNumber || value instanceof Number) {
            return "number";
        }
        if (value instanceof Boolean) {
            return "boolean";
        }
        if (value instanceof String) {
            return "string";
        }
        if (value instanceof List<?>) {
            return "array";
        }
        if (value instanceof Map<?, ?>) {
            return "record";
        }
        return value.getClass().getSimpleName();
    }

    public static Object attr(Object node, String name) {
        return attr(node, name, GbPrint.Missing.UNKNOWN);
    }

    public static Object attr(Object node, String name, Object defaultValue) {
        if (name == null) {
            throw new GbXmlException("xml.attr name must be a string");
        }
        if (isElement(node)) {
            Object attrsObj = asElement(node).get("attrs");
            if (attrsObj instanceof Map<?, ?> attrs && attrs.containsKey(name)) {
                return attrs.get(name);
            }
        }
        return defaultValue;
    }

    // ===== Encoding ===========================================================

    public static String encode(Object node) {
        return encode(node, false);
    }

    public static String encode(Object node, boolean pretty) {
        if (!isElement(node)) {
            throw new GbXmlException("xml.encode: node must be an element record");
        }
        StringBuilder sb = new StringBuilder();
        writeElement(sb, asElement(node), 0, pretty);
        return sb.toString();
    }

    private static void writeElement(StringBuilder sb, Map<String, Object> elem, int depth, boolean pretty) {
        Object nameObj = elem.get("name");
        Object chObj = elem.get("children");
        if (!(nameObj instanceof String local) || !(chObj instanceof List<?> children)) {
            throw new GbXmlException("xml.encode: an element record needs a string name and a children list");
        }
        Object qnObj = elem.get("qname");
        String tag = (qnObj instanceof String qn) ? qn : local;

        sb.append('<').append(tag);
        Object attrsObj = elem.get("attrs");
        if (attrsObj instanceof Map<?, ?> attrs) {
            for (Map.Entry<?, ?> entry : attrs.entrySet()) {
                sb.append(' ').append(entry.getKey()).append("=\"");
                appendEscaped(sb, attributeText(entry.getValue()), true);
                sb.append('"');
            }
        }
        if (children.isEmpty()) {
            sb.append("/>");
            return;
        }
        boolean hasElem = false;
        for (Object c : children) {
            if (isElement(c)) {
                hasElem = true;
                break;
            }
        }
        sb.append('>');
        if (pretty && hasElem) {
            for (Object c : children) {
                if (isElement(c)) {
                    sb.append('\n');
                    indent(sb, depth + 1);
                    writeElement(sb, asElement(c), depth + 1, true);
                } else if (c instanceof String s && !isAllWhitespace(s)) {
                    sb.append('\n');
                    indent(sb, depth + 1);
                    appendEscaped(sb, s, false);
                }
            }
            sb.append('\n');
            indent(sb, depth);
        } else {
            for (Object c : children) {
                if (isElement(c)) {
                    writeElement(sb, asElement(c), depth + 1, pretty);
                } else if (c instanceof String s) {
                    appendEscaped(sb, s, false);
                }
            }
        }
        sb.append("</").append(tag).append('>');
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

    private static void indent(StringBuilder sb, int depth) {
        for (int i = 0; i < depth; i++) {
            sb.append("  ");
        }
    }

    private static void appendEscaped(StringBuilder sb, String s, boolean isAttr) {
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append(isAttr ? "&quot;" : "\"");
                default -> sb.append(c);
            }
        }
    }

    // ===== Streaming reader facade ============================================

    public static GbXmlReader reader(String path) {
        return GbXmlReader.open(resolvePath(path));
    }

    public static GbXmlReader reader(Path path) {
        return GbXmlReader.open(path);
    }

    public static Map<String, Object> read(GbXmlReader reader) {
        if (reader == null) {
            throw new GbXmlException("xml.read expects an xml reader");
        }
        return reader.read();
    }

    public static boolean skipTo(GbXmlReader reader, String localName) {
        if (reader == null) {
            throw new GbXmlException("xml.skip_to expects an xml reader");
        }
        return reader.skipTo(localName);
    }

    public static Map<String, Object> subtree(GbXmlReader reader) {
        if (reader == null) {
            throw new GbXmlException("xml.subtree expects an xml reader");
        }
        return reader.subtree();
    }

    public static void close(GbXmlReader reader) {
        if (reader == null) {
            throw new GbXmlException("xml.close expects an xml reader");
        }
        reader.close();
    }

    public static boolean isNothing(Object value) {
        return value == null || value == GbPrint.Missing.NOTHING;
    }

    public static boolean isUnknown(Object value) {
        return value == GbPrint.Missing.UNKNOWN;
    }
}
