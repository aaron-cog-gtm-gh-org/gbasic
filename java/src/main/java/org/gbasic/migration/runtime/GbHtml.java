package org.gbasic.migration.runtime;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.text.html.parser.DTD;
import javax.swing.text.html.parser.Entity;
import javax.swing.text.html.parser.ParserDelegator;

final class GbHtml {
    private static final Set<String> VOID = Set.of("area", "base", "basefont", "br", "col", "embed", "frame",
            "hr", "img", "input", "isindex", "link", "meta", "param", "source", "track", "wbr");
    private static final Set<String> HEAD_CONTENT = Set.of("base", "isindex", "link", "meta",
            "script", "style", "title");
    private static final Set<String> HEADINGS = Set.of("h1", "h2", "h3", "h4", "h5", "h6");
    private static final Set<String> BLOCKS = Set.of("address", "blockquote", "center", "dir", "div", "dl",
            "fieldset", "form", "h1", "h2", "h3", "h4", "h5", "h6", "hr", "li", "listing", "menu",
            "ol", "p", "pre", "table", "ul", "xmp");
    private static final Set<String> TABLE_GROUPS = Set.of("thead", "tbody", "tfoot");
    private static final Set<String> CELLS = Set.of("td", "th");
    private static final Set<String> DESCRIPTION_ITEMS = Set.of("dt", "dd");
    private static final Set<String> BOOLEAN_ATTRS = Set.of("checked", "compact", "declare", "defer", "disabled",
            "ismap", "multiple", "nohref", "noresize", "noshade", "nowrap", "readonly", "selected");
    private static final Set<String> PARAGRAPH = Set.of("p");
    private static final Set<String> TABLE = Set.of("table");
    private static final Set<String> RAW_TEXT = Set.of("script", "style");
    private static final Set<String> HTML4_ADDITIONS = Set.of("abbr", "acronym", "bdo", "button", "col", "colgroup",
            "del", "fieldset", "iframe", "ins", "label", "legend", "object", "optgroup", "q", "tbody", "tfoot", "thead");
    private static final Pattern CONTENT_CHARSET = Pattern.compile(
            "(?:^|;)\\s*charset\\s*=\\s*(?:\"([^\"]*)\"|'([^']*)'|([^;\\s]+))",
            Pattern.CASE_INSENSITIVE);

    private final String input;
    private final Consumer<String> recoveredError;
    private final List<Frame> open = new ArrayList<>();
    private Frame root;
    private boolean hasHead;
    private boolean hasBody;
    private int next;

    private GbHtml(String input, Consumer<String> recoveredError) {
        this.input = input;
        this.recoveredError = recoveredError;
    }

    static LinkedHashMap<String, Object> parse(String html) {
        return parse(html, null, null);
    }

    static LinkedHashMap<String, Object> parse(String html, String lastError, Consumer<String> recoveredError) {
        if (html == null) {
            throw new GbXmlException("xml.parse_html expects a string");
        }
        int nul = html.indexOf(0);
        String source = nul < 0 ? html : html.substring(0, nul);
        if (source.isEmpty()) {
            throw new GbXmlException(lastError == null ? "xml: could not parse HTML" : lastError);
        }
        return new GbHtml(source, recoveredError).parse();
    }

    static String metaCharset(String source) {
        return new GbHtml(source, null).findMetaCharset();
    }

    private String findMetaCharset() {
        while ((next = input.indexOf('<', next)) >= 0) {
            if (input.startsWith("<!--", next)) {
                skipComment();
            } else if (input.startsWith("<!", next) || input.startsWith("<?", next)) {
                skipDeclaration();
            } else if (++next < input.length() && asciiLetter(input.charAt(next))) {
                String name = readName();
                var attrs = new LinkedHashMap<String, Object>();
                boolean closed = readAttributes(attrs);
                if (name.equals("meta")) {
                    String charset = (String) attrs.getOrDefault("charset", "");
                    if (!charset.isBlank()) return charset.strip();
                    if ("content-type".equalsIgnoreCase(((String) attrs.getOrDefault("http-equiv", "")).strip())) {
                        var match = CONTENT_CHARSET.matcher((String) attrs.getOrDefault("content", ""));
                        if (match.find()) {
                            for (int i = 1; i <= 3; i++) {
                                if (match.group(i) != null) return match.group(i).strip();
                            }
                        }
                    }
                } else if (!closed && RAW_TEXT.contains(name)) {
                    next = rawTextEnd(name);
                }
            }
        }
        return null;
    }

    private LinkedHashMap<String, Object> parse() {
        String invalidTag = null;
        int invalidOffset = -1;
        if (input.charAt(0) == '\uFEFF') {
            next++;
        }
        while (next < input.length()) {
            if (input.charAt(next) != '<') {
                int start = next;
                next = input.indexOf('<', next);
                if (next < 0) {
                    next = input.length();
                }
                text(decodeEntities(input.substring(start, next)));
            } else if (input.startsWith("<!--", next)) {
                skipComment();
            } else if (input.startsWith("<!", next) || input.startsWith("<?", next)) {
                skipDeclaration();
            } else if (input.startsWith("</", next)) {
                next += 2;
                String name = localName(readName());
                next = tagEnd(next);
                closeInScope(Set.of(name), Set.of());
            } else if (next + 1 < input.length() && asciiLetter(input.charAt(next + 1))) {
                next++;
                String tag = readName().toLowerCase(Locale.ROOT);
                String name = localName(tag);
                LinkedHashMap<String, Object> attributes = new LinkedHashMap<>();
                boolean closed = readAttributes(attributes);
                if (recoveredError != null && !Entities.TABLE.elementHash.containsKey(tag)
                        && !HTML4_ADDITIONS.contains(tag)) {
                    invalidTag = tag;
                    invalidOffset = next > 0 && input.charAt(next - 1) == '>' ? next - (closed ? 2 : 1) : next;
                }
                startElement(name, attributes, closed);
                if (!closed && RAW_TEXT.contains(name)) {
                    int end = rawTextEnd(name);
                    GbXml.appendText(top().children, input.substring(next, end));
                    next = end;
                }
            } else {
                next++;
                text("<");
            }
        }
        if (invalidTag != null) {
            int start = input.lastIndexOf('\n', invalidOffset - 1) + 1;
            int line = 1;
            for (int i = 0; i < start; i++) if (input.charAt(i) == '\n') line++;
            int column = input.codePointCount(start, invalidOffset) + 1;
            recoveredError.accept("xml: Tag " + invalidTag + " invalid (line " + line + ", column " + column + ")");
        }
        if (root == null) {
            throw new GbXmlException("xml: HTML document has no root element");
        }
        trimIndentation(root.children);
        return root.record;
    }

    private void skipComment() {
        int end = input.indexOf("-->", next + 4);
        next = end < 0 ? input.length() : end + 3;
    }

    private static void trimIndentation(List<Object> children) {
        boolean mixed = children.stream().anyMatch(child -> child instanceof String s && !GbXml.isAllWhitespace(s));
        if (!mixed) {
            children.removeIf(child -> child instanceof String);
        }
        for (Object child : children) {
            if (child instanceof java.util.Map<?, ?> node) {
                @SuppressWarnings("unchecked")
                List<Object> nested = (List<Object>) node.get("children");
                trimIndentation(nested);
            }
        }
    }

    private void skipDeclaration() {
        boolean instruction = input.startsWith("<?", next);
        next += 2;
        char quote = 0;
        int brackets = 0;
        while (next < input.length()) {
            char ch = input.charAt(next++);
            if (quote != 0) {
                if (ch == quote) {
                    quote = 0;
                }
            } else if (ch == '\'' || ch == '"') {
                quote = ch;
            } else if (!instruction && ch == '[') {
                brackets++;
            } else if (!instruction && ch == ']' && brackets > 0) {
                brackets--;
            } else if (ch == '>' && brackets == 0) {
                return;
            }
        }
    }

    private int tagEnd(int offset) {
        int end = input.indexOf('>', offset);
        return end < 0 ? input.length() : end + 1;
    }

    private int rawTextEnd(String name) {
        int size = name.length();
        for (int i = input.indexOf('<', next); i >= 0; i = input.indexOf('<', i + 1)) {
            int after = i + 2 + size;
            if (after <= input.length() && input.charAt(i + 1) == '/'
                    && input.regionMatches(true, i + 2, name, 0, size)
                    && (after == input.length() || input.charAt(after) == '>'
                    || GbXml.isWhitespace(input.charAt(after)))) {
                return i;
            }
        }
        return input.length();
    }

    private boolean readAttributes(LinkedHashMap<String, Object> attrs) {
        while (next < input.length()) {
            skipSpace();
            if (next == input.length() || input.charAt(next) == '<') {
                return false;
            }
            if (input.startsWith("/>", next)) {
                next += 2;
                return true;
            }
            if (input.charAt(next) == '>') {
                next++;
                return false;
            }
            int start = next;
            while (next < input.length() && !GbXml.isWhitespace(input.charAt(next))
                    && "/=><\"'".indexOf(input.charAt(next)) < 0) {
                next++;
            }
            if (start == next) {
                next++;
                continue;
            }
            String name = input.substring(start, next).toLowerCase(Locale.ROOT);
            skipSpace();
            String value = BOOLEAN_ATTRS.contains(name) ? name : "";
            if (next < input.length() && input.charAt(next) == '=') {
                next++;
                skipSpace();
                value = readAttributeValue();
            }
            attrs.putIfAbsent(name, value);
        }
        return false;
    }

    private String readAttributeValue() {
        if (next == input.length()) {
            return "";
        }
        char quote = input.charAt(next);
        if (quote == '\'' || quote == '"') {
            int start = ++next;
            int end = input.indexOf(quote, next);
            next = end < 0 ? input.length() : end + 1;
            return decodeEntities(input.substring(start, end < 0 ? next : end));
        }
        int start = next;
        while (next < input.length() && !GbXml.isWhitespace(input.charAt(next))
                && input.charAt(next) != '>' && input.charAt(next) != '<') {
            next++;
        }
        return decodeEntities(input.substring(start, next));
    }

    private void skipSpace() {
        while (next < input.length() && GbXml.isWhitespace(input.charAt(next))) {
            next++;
        }
    }

    private String readName() {
        int start = next;
        while (next < input.length()) {
            char ch = input.charAt(next);
            if (!asciiLetter(ch) && !(ch >= '0' && ch <= '9') && ch != '-' && ch != ':' && ch != '_' && ch != '.') {
                break;
            }
            next++;
        }
        return input.substring(start, next).toLowerCase(Locale.ROOT);
    }

    private static String localName(String name) {
        return name.substring(name.indexOf(':') + 1);
    }

    private void startElement(String name, LinkedHashMap<String, Object> attrs, boolean closed) {
        if (name.equals("html")) {
            if (root == null) {
                openRoot(attrs);
            }
            return;
        }
        if (root == null) {
            openRoot(new LinkedHashMap<>());
        }
        if (name.equals("head")) {
            if (!hasHead && !hasBody) {
                add(name, attrs, closed);
                hasHead = true;
            }
            return;
        }
        if (name.equals("body") || name.equals("frameset")) {
            if (!hasBody) {
                resetToRoot();
                add(name, attrs, closed);
                hasBody = true;
            }
            return;
        }

        if (!hasHead && !hasBody && top() == root && HEAD_CONTENT.contains(name)) {
            add("head", new LinkedHashMap<>(), false);
            hasHead = true;
        } else if (!hasBody && !HEAD_CONTENT.contains(name) && !inHeadContent()) {
            openBody();
        }

        if (BLOCKS.contains(name)) {
            closeInScope(PARAGRAPH, Set.of("body", "td", "th"));
        }
        if (BLOCKS.contains(name)) {
            closeInScope(HEADINGS, Set.of("body", "td", "th", "div"));
        }
        switch (name) {
            case "li" -> closeInScope(Set.of("li"), Set.of("ul", "ol", "menu"));
            case "dt", "dd" -> closeInScope(DESCRIPTION_ITEMS, Set.of("dl"));
            case "option" -> closeInScope(Set.of("option"), Set.of("select", "datalist"));
            case "optgroup" -> {
                closeInScope(Set.of("option"), Set.of("select"));
                closeInScope(Set.of("optgroup"), Set.of("select"));
            }
            case "td", "th" -> closeInScope(CELLS, Set.of("tr", "table"));
            case "tr" -> closeInScope(Set.of("tr"), TABLE);
            case "thead", "tbody", "tfoot" -> {
                closeInScope(Set.of("tr"), TABLE);
                closeInScope(TABLE_GROUPS, TABLE);
            }
            default -> { }
        }
        add(name, attrs, closed || VOID.contains(name));
    }

    private boolean inHeadContent() {
        return open.size() > 2 && open.get(1).name.equals("head");
    }

    private void text(String text) {
        if (root == null) {
            if (GbXml.isAllWhitespace(text)) {
                return;
            }
            openRoot(new LinkedHashMap<>());
        }
        if (top() == root && !hasBody && !GbXml.isAllWhitespace(text)) {
            openBody();
            add("p", new LinkedHashMap<>(), false);
        }
        GbXml.appendText(top().children, text);
    }

    private void openRoot(LinkedHashMap<String, Object> attrs) {
        root = new Frame("html", attrs);
        open.add(root);
    }

    private void openBody() {
        resetToRoot();
        add("body", new LinkedHashMap<>(), false);
        hasBody = true;
    }

    private void resetToRoot() {
        open.clear();
        open.add(root);
    }

    private Frame top() {
        return open.get(open.size() - 1);
    }

    private void add(String name, LinkedHashMap<String, Object> attrs, boolean closed) {
        if (open.size() >= GbXml.MAX_DEPTH) {
            throw new GbXmlException("xml: maximum nesting depth (" + GbXml.MAX_DEPTH + ") exceeded");
        }
        Frame frame = new Frame(name, attrs);
        top().children.add(frame.record);
        if (!closed) {
            open.add(frame);
        }
    }

    private void closeInScope(Set<String> names, Set<String> boundary) {
        for (int i = open.size() - 1; i > 0; i--) {
            String name = open.get(i).name;
            if (names.contains(name)) {
                open.subList(i, open.size()).clear();
                return;
            }
            if (boundary.contains(name)) {
                return;
            }
        }
    }

    private static final class Frame {
        private final String name;
        private final List<Object> children = new ArrayList<>();
        private final LinkedHashMap<String, Object> record;

        private Frame(String name, LinkedHashMap<String, Object> attrs) {
            this.name = name;
            record = GbXml.element(name, name, null, attrs, children);
        }
    }

    private static boolean asciiLetter(char ch) {
        return ch >= 'a' && ch <= 'z' || ch >= 'A' && ch <= 'Z';
    }

    private static String decodeEntities(String text) {
        int amp = text.indexOf('&');
        if (amp < 0) {
            return text;
        }
        StringBuilder out = new StringBuilder(text.length());
        int start = 0;
        while (amp >= 0) {
            out.append(text, start, amp);
            int index = amp + 1;
            if (index < text.length() && text.charAt(index) == '#') {
                int digits = ++index;
                int radix = 10;
                if (digits < text.length() && (text.charAt(digits) == 'x' || text.charAt(digits) == 'X')) {
                    radix = 16;
                    digits = ++index;
                }
                int codepoint = 0;
                while (index < text.length() && text.charAt(index) < 128) {
                    int digit = Character.digit(text.charAt(index), radix);
                    if (digit < 0) {
                        break;
                    }
                    if (codepoint <= Character.MAX_CODE_POINT) {
                        codepoint = codepoint * radix + digit;
                    }
                    index++;
                }
                if (index != digits) {
                    if (codepoint != 0 && Character.isValidCodePoint(codepoint)
                            && (codepoint < Character.MIN_SURROGATE || codepoint > Character.MAX_SURROGATE)) {
                        out.appendCodePoint(codepoint);
                    }
                    start = index < text.length() && text.charAt(index) == ';' ? index + 1 : index;
                    amp = text.indexOf('&', start);
                    continue;
                }
            } else {
                while (index < text.length() && (asciiLetter(text.charAt(index))
                        || text.charAt(index) >= '0' && text.charAt(index) <= '9')) {
                    index++;
                }
                if (index < text.length() && text.charAt(index) == ';' && index > amp + 1) {
                    String name = text.substring(amp + 1, index);
                    String replacement = namedEntity(name);
                    if (replacement != null) {
                        out.append(replacement);
                        start = index + 1;
                        amp = text.indexOf('&', start);
                        continue;
                    }
                }
            }
            out.append('&');
            start = amp + 1;
            amp = text.indexOf('&', start);
        }
        return out.append(text, start, text.length()).toString();
    }

    private static String namedEntity(String name) {
        if (name.equals("apos")) {
            return "'";
        }
        Entity entity = Entities.TABLE.getEntity(name);
        return entity == null ? null : entity.getString();
    }

    private static final class Entities {
        private static final DTD TABLE = load();

        private static DTD load() {
            // Use the JDK's built-in entity table, not its whitespace-normalizing tree parser.
            new ParserDelegator();
            try {
                return DTD.getDTD("html32");
            } catch (IOException error) {
                throw new IllegalStateException("Cannot load JDK HTML entity table", error);
            }
        }
    }
}
