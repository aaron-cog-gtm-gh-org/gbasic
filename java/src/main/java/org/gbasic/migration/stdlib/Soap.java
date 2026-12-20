package org.gbasic.migration.stdlib;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GbWebClient;
import org.gbasic.migration.runtime.GbSoapXml;

/**
 * stdlib/soap.bas: a SOAP 1.1/1.2 client (increment 1), a service read from
 * its WSDL 1.1 with typed calls and answers (increment 2), and WS-Security
 * UsernameTokens, Timestamps, RSA signatures and signed answers checked
 * against a pinned certificate (increment 3).
 *
 * gBASIC values are modelled as: records LinkedHashMap, arrays List, numbers
 * GbNumber, unknown/nothing {@link Missing}, {file} a {@link Path},
 * datetimes GbDateTime, durations GbDuration, and xs:base64Binary/hexBinary
 * bytes byte[]. A client is its record; a service is {@link Service}.
 */
public final class Soap {
    private static final Object UNKNOWN = Missing.UNKNOWN;
    private static final Object NOTHING = Missing.NOTHING;
    private static final String XS = "http://www.w3.org/2001/XMLSchema";
    private static final String WSDL = "http://schemas.xmlsoap.org/wsdl/";
    private static final String XSI = "http://www.w3.org/2001/XMLSchema-instance";
    private static final String WSSE = "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-secext-1.0.xsd";
    private static final String WSU = "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-wssecurity-utility-1.0.xsd";
    private static final String DS = "http://www.w3.org/2000/09/xmldsig#";
    private static final String EXC_C14N = "http://www.w3.org/2001/10/xml-exc-c14n#";
    private static final Pattern NAME = Pattern.compile("^[A-Za-z_][A-Za-z0-9_.-]*$");
    private static final Pattern NUMBER_TEXT =
            Pattern.compile("^[+-]?([0-9]+(\\.[0-9]*)?|\\.[0-9]+)([eE][+-]?[0-9]+)?$|^-?INF$|^NaN$");
    private static final Pattern DURATION_TEXT =
            Pattern.compile("^-?P(?=\\d|T\\d)(\\d+Y)?(\\d+M)?(\\d+W)?(\\d+D)?(T(\\d+H)?(\\d+M)?(\\d+(\\.\\d+)?S)?)?$");
    private static final Pattern WHOLE = Pattern.compile("^[+-]?[0-9]+$");
    private static final Pattern DECIMAL = Pattern.compile("^[+-]?([0-9]+(\\.[0-9]*)?|\\.[0-9]+)$");
    private static final Pattern FLOAT = Pattern.compile("^[+-]?([0-9]+(\\.[0-9]*)?|\\.[0-9]+)([eE][+-]?[0-9]+)?$");
    private static final Pattern DATE = Pattern.compile("^(-?[0-9]{4,})-([0-9]{2})-([0-9]{2})(Z|[+-][0-9]{2}:[0-9]{2})?$");
    private static final Pattern DATETIME = Pattern.compile(
            "^(-?[0-9]{4,}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2})(\\.[0-9]+)?(Z|[+-][0-9]{2}:[0-9]{2})?$");
    private static final Pattern TIME = Pattern.compile("^([0-9]{2}:[0-9]{2}:[0-9]{2})(\\.[0-9]+)?(Z|[+-][0-9]{2}:[0-9]{2})?$");
    private static final Pattern ISO_DURATION = Pattern.compile("^(-)?P(?=[0-9]|T[0-9])(?:([0-9]+)Y)?(?:([0-9]+)M)?"
            + "(?:([0-9]+)W)?(?:([0-9]+)D)?(?:T(?:([0-9]+)H)?(?:([0-9]+)M)?(?:([0-9]+)(\\.[0-9]+)?S)?)?$");
    private static final List<String> FACETS = List.of("enumeration", "pattern", "length", "minLength", "maxLength",
            "minInclusive", "maxInclusive", "minExclusive", "maxExclusive", "totalDigits", "fractionDigits", "whiteSpace");

    private final GbWebClient web;
    private final Clock clock;
    private final Path dir;
    private final Consumer<String> warnings;
    private final SecureRandom random;

    /** A SOAP library over the JDK's HTTP client, the system clock, the working directory and stderr warnings. */
    public Soap() {
        this(GbWebClient.jdk(), Clock.systemUTC(), Path.of(""), w -> System.err.println("warning: " + w));
    }

    public Soap(GbWebClient web, Clock clock, Path dir, Consumer<String> warnings) {
        this.web = Objects.requireNonNull(web);
        this.clock = Objects.requireNonNull(clock);
        this.dir = Objects.requireNonNull(dir);
        this.warnings = Objects.requireNonNull(warnings);
        this.random = new SecureRandom();
    }

    /** A Fault raised by a call: soap.bas's error record, its parts in {@link #details()}. */
    public static final class Fault extends GbError {
        private static final long serialVersionUID = 1L;
        private final transient Map<String, Object> details;

        Fault(String message, Map<String, Object> details) {
            super(message);
            this.details = details;
        }

        public Map<String, Object> details() {
            return details;
        }
    }

    /** soap.service's record: its endpoint, version, port, client, operations and compiled types. */
    public static final class Service {
        private final Soap soap;
        private final String endpoint;
        private final String version;
        private final String port;
        private final Map<String, Object> client;
        private final List<Object> operations;
        private final Map<String, Object> types;

        Service(Soap soap, String endpoint, String version, String port, Map<String, Object> client,
                List<Object> operations, Map<String, Object> types) {
            this.soap = soap;
            this.endpoint = endpoint;
            this.version = version;
            this.port = port;
            this.client = client;
            this.operations = operations;
            this.types = types;
        }

        public String endpoint() {
            return endpoint;
        }

        public String version() {
            return version;
        }

        public String port() {
            return port;
        }

        public Map<String, Object> client() {
            return client;
        }

        public List<Object> operations() {
            return operations;
        }

        public Map<String, Object> types() {
            return types;
        }

        /** svc.call(operation, args): soap.invoke with no options. */
        public Object call(String operation, Object args) {
            return soap.invoke(this, operation, args, NOTHING);
        }
    }

    // ---- value helpers: gBASIC's builtins over the Java value model ----

    private static GbError err(String message) {
        return new GbError(message);
    }

    private static boolean unk(Object v) {
        return v == null || v == UNKNOWN;
    }

    private static boolean absent(Object v) {
        return unk(v) || v == NOTHING;
    }

    private static Object def(Object v, Object d) {
        return absent(v) ? d : v;
    }

    private static boolean isRec(Object v) {
        return v instanceof Map<?, ?>;
    }

    private static boolean isArr(Object v) {
        return v instanceof List<?>;
    }

    private static boolean isNum(Object v) {
        return v instanceof GbNumber || v instanceof Integer || v instanceof Long || v instanceof BigDecimal
                || v instanceof Double;
    }

    private static GbNumber num(Object v) {
        if (v instanceof GbNumber n) {
            return n;
        }
        if (v instanceof Integer || v instanceof Long) {
            return GbNumber.integer(((Number) v).longValue());
        }
        if (v instanceof BigDecimal b) {
            return GbNumber.parse(b.toPlainString());
        }
        return GbNumber.inexact(((Number) v).doubleValue());
    }

    private static GbNumber n(long v) {
        return GbNumber.integer(v);
    }

    private static int cmp(GbNumber a, GbNumber b) {
        return switch (a.compare(b)) {
            case LESS -> -1;
            case EQUAL -> 0;
            case GREATER -> 1;
            case UNORDERED -> 2;
        };
    }

    private static boolean eq(GbNumber a, long b) {
        return cmp(a, n(b)) == 0;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> rec(Object v) {
        if (v instanceof Map<?, ?> m) {
            return (Map<String, Object>) m;
        }
        throw err("expected a record, not " + type(v));
    }

    @SuppressWarnings("unchecked")
    private static List<Object> arr(Object v) {
        if (v instanceof List<?> l) {
            return (List<Object>) l;
        }
        throw err("expected an array, not " + type(v));
    }

    private static Map<String, Object> record(Object... kv) {
        return GbValues.record(kv);
    }

    private static Map<String, Object> copy(Object m) {
        return new LinkedHashMap<>(rec(m));
    }

    private static Object get(Object m, String k) {
        if (!(m instanceof Map<?, ?> map) || !map.containsKey(k)) {
            return UNKNOWN;
        }
        Object v = map.get(k);
        return v == null ? UNKNOWN : v;
    }

    private static String s(Object m, String k) {
        return (String) get(m, k);
    }

    private static boolean has(Object m, String k) {
        return m instanceof Map<?, ?> map && map.containsKey(k);
    }

    static String str(Object v) {
        if (v instanceof String t) {
            return t;
        }
        if (v == null) {
            return "unknown";
        }
        if (v instanceof byte[] b) {
            return new String(b, StandardCharsets.UTF_8);
        }
        if (v instanceof Path p) {
            return p.toString();
        }
        if (v instanceof Map<?, ?> || v instanceof List<?>) {
            try {
                return GbPrint.format(v);
            } catch (IllegalArgumentException e) {
                return String.valueOf(v);
            }
        }
        return String.valueOf(v);
    }

    static String type(Object v) {
        if (v instanceof String || v instanceof byte[]) {
            return "string";
        }
        if (isNum(v)) {
            return "number";
        }
        if (v instanceof Boolean) {
            return "boolean";
        }
        if (v instanceof Map<?, ?>) {
            return "record";
        }
        if (v instanceof List<?>) {
            return "array";
        }
        if (v instanceof GbDateTime) {
            return "datetime";
        }
        if (v instanceof GbDuration) {
            return "duration";
        }
        if (v instanceof Path) {
            return "file";
        }
        if (v == NOTHING) {
            return "nothing";
        }
        return unk(v) ? "unknown" : v.getClass().getSimpleName();
    }

    private static List<String> keys(Object m) {
        List<String> out = new ArrayList<>();
        for (Object k : rec(m).keySet()) {
            out.add((String) k);
        }
        return out;
    }

    private static String join(List<?> items, String sep) {
        List<String> out = new ArrayList<>();
        for (Object o : items) {
            out.add(str(o));
        }
        return String.join(sep, out);
    }

    private static int find(String s, String what) {
        int at = s.indexOf(what);
        return at < 0 ? -1 : s.codePointCount(0, at);
    }

    private static String nsOf(Object node) {
        Object v = get(node, "ns");
        return absent(v) ? null : (String) v;
    }

    private static boolean nsIs(Object node, String ns) {
        return Objects.equals(nsOf(node), ns);
    }

    private static String nameOf(Object node) {
        return s(node, "name");
    }

    private static Map<String, Object> attrs(Object node) {
        return rec(get(node, "attrs"));
    }

    private static String attr(Object node, String name, String dflt) {
        Object v = get(attrs(node), name);
        return absent(v) ? dflt : (String) v;
    }

    private static List<Object> children(Object node) {
        return arr(get(node, "children"));
    }

    private static GbDateTime now(Clock clock) {
        return GbDateTime.utc(clock.instant().truncatedTo(ChronoUnit.SECONDS));
    }

    private static GbNumber number(String text) {
        String t = text.strip();
        if (t.equalsIgnoreCase("nan") || t.equalsIgnoreCase("inf") || t.equalsIgnoreCase("-inf")
                || t.equalsIgnoreCase("-nan") || t.equalsIgnoreCase("+inf") || t.equalsIgnoreCase("+nan")) {
            t = t.toLowerCase(Locale.ROOT);
        }
        return GbValues.number(t);
    }

    private static GbNumber floor(GbNumber v) {
        if (v.kind() == GbNumber.Kind.INEXACT) {
            return GbNumber.inexact(Math.floor(v.doubleValue()));
        }
        return GbNumber.parse(v.exactValue().setScale(0, RoundingMode.FLOOR).toPlainString());
    }

    // ---- increment 1: a client, envelopes, a call and its answer ----

    private static String versionNs(String version) {
        return "1.2".equals(version) ? "http://www.w3.org/2003/05/soap-envelope" : "http://schemas.xmlsoap.org/soap/envelope/";
    }

    /** soap.client(endpoint, options): options version, headers, header, timeout, security. */
    public Map<String, Object> client(Object endpoint, Object options) {
        if (!(endpoint instanceof String e) || e.isEmpty()) {
            throw err("soap.client expects the service's address as text, such as \"https://vendor.example/service\"");
        }
        Map<String, Object> c = record("endpoint", e, "version", "1.1", "headers", new LinkedHashMap<String, Object>(),
                "header", new ArrayList<Object>(), "timeout", n(60), "security", new LinkedHashMap<String, Object>());
        if (absent(options)) {
            return c;
        }
        if (!isRec(options)) {
            throw err("soap.client's options are a record, such as { version: \"1.2\" }, not " + type(options));
        }
        for (String k : keys(options)) {
            Object v = get(options, k);
            switch (k) {
                case "version" -> {
                    if (!"1.1".equals(v) && !"1.2".equals(v)) {
                        throw err("soap.client: version is \"1.1\" or \"1.2\", not " + str(v));
                    }
                    c.put("version", v);
                }
                case "headers" -> {
                    if (!isRec(v)) {
                        throw err("soap.client: headers is a record of HTTP headers, such as { Authorization: \"Basic ...\" }");
                    }
                    c.put("headers", copy(v));
                }
                case "header" -> c.put("header", headerBlocks(v, "soap.client"));
                case "timeout" -> {
                    if (!isNum(v) || cmp(num(v), n(0)) <= 0) {
                        throw err("soap.client: timeout is a number of seconds, more than 0");
                    }
                    c.put("timeout", num(v));
                }
                case "security" -> c.put("security", security(v));
                default -> throw err("soap.client: unknown option '" + k
                        + "' (the options are: version, headers, header, timeout, security)");
            }
        }
        return c;
    }

    private static List<Object> headerBlocks(Object v, String who) {
        if (v instanceof String) {
            return new ArrayList<>(List.of(v));
        }
        if (!isArr(v)) {
            throw err(who + ": header is a SOAP Header block as XML text, or an array of them");
        }
        for (Object b : arr(v)) {
            if (!(b instanceof String)) {
                throw err(who + ": each SOAP Header block is XML text, such as one soap.element made");
            }
        }
        return new ArrayList<>(arr(v));
    }

    /** soap.escape: text safe in an element or an attribute's quotes; a NUL is refused. */
    public static String escape(Object t) {
        String s = str(t);
        if (s.indexOf('\0') >= 0) {
            throw err("soap: a value holds a NUL byte, which XML cannot carry");
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("'", "&apos;");
    }

    /** soap.element(name, content, options): options ns, prefix, qualify, attrs. */
    public String element(Object name, Object content, Object options) {
        Object ns = "";
        Object prefix = "m";
        Object qualify = true;
        Object attrs = new LinkedHashMap<String, Object>();
        if (isRec(options)) {
            for (String k : keys(options)) {
                Object v = get(options, k);
                switch (k) {
                    case "ns" -> ns = v;
                    case "prefix" -> prefix = v;
                    case "qualify" -> qualify = v;
                    case "attrs" -> attrs = v;
                    default -> throw err("soap.element: unknown option '" + k
                            + "' (the options are: ns, prefix, qualify, attrs)");
                }
            }
        } else if (!absent(options)) {
            throw err("soap.element's options are a record, such as { ns: \"urn:quotes\" }");
        }
        if (!isName(name)) {
            throw err("soap.element: '" + str(name) + "' is not an XML element name");
        }
        return element((String) name, content, str(ns), str(prefix), !Boolean.FALSE.equals(qualify), rec(attrs), true);
    }

    private static boolean isName(Object n) {
        return n instanceof String t && !t.isEmpty() && NAME.matcher(t).find();
    }

    private String element(String name, Object content, String ns, String prefix, boolean qualify,
                           Map<String, Object> attrs, boolean top) {
        String tag = name;
        StringBuilder open = new StringBuilder();
        if (!ns.isEmpty() && (top || qualify)) {
            tag = prefix + ":" + name;
            if (top) {
                open.append(" xmlns:").append(prefix).append("=\"").append(escape(ns)).append('"');
            }
        }
        for (String a : keys(attrs)) {
            open.append(' ').append(a).append("=\"").append(escape(attrs.get(a))).append('"');
        }
        if (absent(content)) {
            return "<" + tag + open + " xsi:nil=\"true\" xmlns:xsi=\"" + XSI + "\"/>";
        }
        StringBuilder inner = new StringBuilder();
        if (isArr(content)) {
            for (Object child : arr(content)) {
                if (!(child instanceof String t)) {
                    throw err("soap.element: an array's elements are XML texts, such as soap.element makes; this is "
                            + type(child));
                }
                inner.append(t);
            }
        } else if (isRec(content)) {
            for (String k : keys(content)) {
                if (!isName(k)) {
                    throw err("soap.element: the field '" + k + "' is not an XML element name");
                }
                Object v = get(content, k);
                if (isArr(v)) {
                    for (Object one : arr(v)) {
                        inner.append(element(k, one, ns, prefix, qualify, new LinkedHashMap<>(), false));
                    }
                } else {
                    inner.append(element(k, v, ns, prefix, qualify, new LinkedHashMap<>(), false));
                }
            }
        } else if (content instanceof Boolean b) {
            inner.append(b ? "true" : "false");
        } else {
            inner.append(escape(content));
        }
        return "<" + tag + open + ">" + inner + "</" + tag + ">";
    }

    /** soap.envelope(c, body, header): the client's Header blocks, then the call's, then the body. */
    public String envelope(Map<String, Object> c, String body, List<?> header) {
        List<Object> blocks = new ArrayList<>(arr(c.get("header")));
        blocks.addAll(header);
        if (!rec(def(get(c, "security"), new LinkedHashMap<>())).isEmpty()) {
            return securedEnvelope(c, body, blocks);
        }
        StringBuilder e = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        e.append("<soap:Envelope xmlns:soap=\"").append(versionNs(s(c, "version"))).append("\">");
        if (!blocks.isEmpty()) {
            e.append("<soap:Header>").append(join(blocks, "")).append("</soap:Header>");
        }
        return e + "<soap:Body>" + body + "</soap:Body></soap:Envelope>";
    }

    /** soap.http_headers(c, action): SOAPAction for 1.1, the content type's action for 1.2, then the client's. */
    public Map<String, Object> httpHeaders(Map<String, Object> c, String action) {
        Map<String, Object> h = new LinkedHashMap<>();
        if ("1.2".equals(c.get("version"))) {
            h.put("Content-Type", "application/soap+xml; charset=utf-8; action=\"" + action + "\"");
        } else {
            h.put("Content-Type", "text/xml; charset=utf-8");
            h.put("SOAPAction", "\"" + action + "\"");
        }
        for (String k : keys(c.get("headers"))) {
            h.put(k, get(c.get("headers"), k));
        }
        return h;
    }

    /** soap.call(c, action, body, options): the Body's first element (a node), or unknown; a Fault raised. */
    public Object call(Object c, Object action, Object body, Object options) {
        if (!isRec(c) || !has(c, "endpoint")) {
            throw err("soap.call expects a client from soap.client first");
        }
        if (!(action instanceof String a)) {
            throw err("soap.call: the action is text (a SOAPAction, such as \"urn:quotes#GetQuote\"); \"\" for none");
        }
        if (!(body instanceof String b)) {
            throw err("soap.call: the body is XML text, such as soap.element makes, not " + type(body));
        }
        if (a.contains("\"") || a.contains("\n") || a.contains("\r")) {
            throw err("soap.call: the action cannot hold a quote or a line break");
        }
        List<Object> header = new ArrayList<>();
        if (isRec(options)) {
            for (String k : keys(options)) {
                if (k.equals("header")) {
                    header = headerBlocks(get(options, k), "soap.call");
                } else {
                    throw err("soap.call: unknown option '" + k + "' (the option is: header)");
                }
            }
        }
        Map<String, Object> cl = rec(c);
        GbWebClient.Response resp = post(cl, httpHeaders(cl, a), envelope(cl, b, header));
        return reply(cl, resp.status(), resp.body());
    }

    private GbWebClient.Response post(Map<String, Object> c, Map<String, Object> headers, String body) {
        return web.request(record("method", "POST", "url", c.get("endpoint"), "headers", headers, "body", body,
                "timeout", c.get("timeout")));
    }

    /** soap.reply(c, status, text): what an HTTP answer means for a client of that version. */
    public Object reply(Map<String, Object> c, Object status, String text) {
        Object first = replyBody(c, status, text).get("first");
        return first == null ? UNKNOWN : first;
    }

    private Map<String, Object> replyBody(Map<String, Object> c, Object status, String text) {
        String endpoint = s(c, "endpoint");
        boolean ok = isNum(status) && eq(num(status), 200);
        Map<String, Object> doc = parse(text);
        if (doc == null) {
            if (!ok) {
                throw err("soap.call: HTTP " + str(status) + " from " + endpoint + ", and not a SOAP envelope: " + brief(text));
            }
            throw err("soap.call: the answer from " + endpoint + " is not XML: " + brief(text));
        }
        if (!"Envelope".equals(nameOf(doc))) {
            throw err("soap.call: HTTP " + str(status) + " from " + endpoint + ", and not a SOAP envelope: " + brief(text));
        }
        String version = s(c, "version");
        if (!nsIs(doc, versionNs(version))) {
            String other;
            if (nsIs(doc, versionNs("1.1"))) {
                other = "1.1";
            } else if (nsIs(doc, versionNs("1.2"))) {
                other = "1.2";
            } else {
                other = "an unknown";
            }
            throw err("soap.call: " + endpoint + " answered a SOAP " + other + " envelope to a SOAP " + version
                    + " request; give the client { version: \"" + other + "\" }");
        }
        Map<String, Object> b = child(doc, "Body", nsOf(doc));
        if (b == null) {
            throw err("soap.call: the envelope from " + endpoint + " has no Body");
        }
        Map<String, Object> first = null;
        for (Object k : children(b)) {
            if (isRec(k) && first == null) {
                first = rec(k);
            }
        }
        if (first != null && "Fault".equals(nameOf(first)) && nsIs(first, nsOf(doc))) {
            raiseFault(c, status, first);
        }
        if (!ok) {
            throw err("soap.call: HTTP " + str(status) + " from " + endpoint + " with a SOAP answer that is not a Fault");
        }
        if (has(def(get(c, "security"), new LinkedHashMap<>()), "verify")) {
            verifyAnswer(c, text, doc, b);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("first", first);
        out.put("body", b);
        out.put("scope", scope(scope(new LinkedHashMap<>(), doc), b));
        return out;
    }

    private static Map<String, Object> parse(String text) {
        try {
            return GbSoapXml.parse(text, true);
        } catch (GbError e) {
            return null;
        }
    }

    private static String brief(Object text) {
        String t = GbText.trim(str(text).replace("\r", " ").replace("\n", " "));
        if (GbText.len(t) > 120) {
            return GbText.left(t, 117) + "...";
        }
        if (t.isEmpty()) {
            return "(an empty body)";
        }
        return t;
    }

    private static Map<String, Object> child(Object node, String name, String ns) {
        if (!isRec(node)) {
            return null;
        }
        String want = ns == null ? "" : ns;
        for (Object k : children(node)) {
            if (isRec(k) && name.equals(nameOf(k))) {
                String kns = nsOf(k) == null ? "" : nsOf(k);
                if (kns.equals(want)) {
                    return rec(k);
                }
            }
        }
        return null;
    }

    private static String textOrEmpty(Object node) {
        return node == null ? "" : GbText.trim(textOf(node));
    }

    private static String textOf(Object node) {
        if (node == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Object k : children(node)) {
            if (k instanceof String t) {
                out.append(t);
            }
        }
        return out.toString();
    }

    private static String innerXml(Object node) {
        if (node == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (Object k : children(node)) {
            out.append(isRec(k) ? GbSoapXml.encode(k) : escape(k));
        }
        return out.toString();
    }

    private static void raiseFault(Map<String, Object> c, Object status, Map<String, Object> f) {
        String code;
        String subcode = "";
        String reason;
        String actor;
        String detail;
        if ("1.2".equals(c.get("version"))) {
            String ns = nsOf(f);
            Map<String, Object> cd = child(f, "Code", ns);
            code = textOrEmpty(child(cd, "Value", ns));
            subcode = textOrEmpty(child(child(cd, "Subcode", ns), "Value", ns));
            reason = textOrEmpty(child(child(f, "Reason", ns), "Text", ns));
            actor = textOrEmpty(child(f, "Node", ns));
            detail = innerXml(child(f, "Detail", ns));
        } else {
            code = textOrEmpty(child(f, "faultcode", ""));
            reason = textOrEmpty(child(f, "faultstring", ""));
            actor = textOrEmpty(child(f, "faultactor", ""));
            detail = innerXml(child(f, "detail", ""));
        }
        String message = "soap.call: " + c.get("endpoint") + " answered a fault: " + code + ": " + reason;
        throw new Fault(message, record("message", message, "source", "soap", "fault", code, "subfault", subcode,
                "reason", reason, "actor", actor, "detail", detail, "status", status, "version", c.get("version")));
    }

    /** soap.values(node): text-only elements as text, xsi:nil as unknown, element children as a record. */
    public Object values(Object node) {
        if (unk(node)) {
            return UNKNOWN;
        }
        if (!isRec(node) || !has(node, "children")) {
            throw err("soap.values expects an element, such as soap.call answers");
        }
        if (isNil(node)) {
            return UNKNOWN;
        }
        boolean hasElements = false;
        for (Object k : children(node)) {
            if (isRec(k)) {
                hasElements = true;
            }
        }
        if (!hasElements) {
            return textOf(node);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        Set<String> seen = new LinkedHashSet<>();
        for (Object k : children(node)) {
            if (isRec(k)) {
                Object v = values(k);
                String name = nameOf(k);
                if (out.containsKey(name)) {
                    if (seen.add(name)) {
                        out.put(name, new ArrayList<>(List.of(out.get(name))));
                    }
                    arr(out.get(name)).add(v);
                } else {
                    out.put(name, v);
                }
            }
        }
        return out;
    }

    private static boolean isNil(Object node) {
        for (String a : keys(attrs(node))) {
            Object v = get(attrs(node), a);
            if ((a.equals("nil") || a.endsWith(":nil")) && ("true".equals(v) || "1".equals(v))) {
                return true;
            }
        }
        return false;
    }

    // ---- increment 2: a service from its WSDL ----

    private static final class Loading {
        final Set<String> docs = new LinkedHashSet<>();
        final List<Map<String, Object>> wsdls = new ArrayList<>();
        final List<Map<String, Object>> schemas = new ArrayList<>();
        int count;
    }

    /** soap.service(wsdl, options): wsdl a URL, a {file} (Path), or the text. */
    public Service service(Object wsdl, Object options) {
        Map<String, Object> o = record("port", "", "version", "", "endpoint", "", "base", "",
                "client", new LinkedHashMap<String, Object>());
        if (isRec(options)) {
            for (String k : keys(options)) {
                Object v = get(options, k);
                if (k.equals("port") || k.equals("version") || k.equals("endpoint") || k.equals("base")) {
                    if (!(v instanceof String)) {
                        throw err("soap.service: " + k + " is text");
                    }
                    o.put(k, v);
                } else if (k.equals("headers") || k.equals("header") || k.equals("timeout") || k.equals("security")) {
                    rec(o.get("client")).put(k, v);
                } else {
                    throw err("soap.service: unknown option '" + k
                            + "' (the options are: port, version, endpoint, base, headers, header, timeout, security)");
                }
            }
        } else if (!absent(options)) {
            throw err("soap.service's options are a record, such as { port: \"QuoteSoap12\" }");
        }
        String version = s(o, "version");
        if (!version.isEmpty() && !version.equals("1.1") && !version.equals("1.2")) {
            throw err("soap.service: version is \"1.1\" or \"1.2\", not " + version);
        }
        Loading st = new Loading();
        if (wsdl instanceof Path p) {
            load(st, p.toString(), "file", "");
        } else if (!(wsdl instanceof String w)) {
            throw err("soap.service expects the WSDL's URL, a {file}, or its text, not " + type(wsdl));
        } else if (w.startsWith("http://") || w.startsWith("https://")) {
            load(st, w, "url", "");
        } else if (GbText.trim(w).startsWith("<")) {
            loadText(st, w, s(o, "base"));
        } else {
            throw err("soap.service: '" + brief(w) + "' is not a URL (http:// or https://), a {file}, or WSDL text");
        }
        if (st.wsdls.isEmpty()) {
            throw err("soap.service: no WSDL definitions were read (a schema alone has no operations)");
        }
        Map<String, Object> t = index(st);
        Map<String, Object> w = wsdlTables(st);
        Map<String, Object> port = choosePort(w, o);
        List<Object> ops = operations(w, port);
        Map<String, Object> compiled = compileAll(t, ops);
        String endpoint = s(port, "address");
        if (!s(o, "endpoint").isEmpty()) {
            endpoint = s(o, "endpoint");
        }
        Map<String, Object> copts = copy(o.get("client"));
        copts.put("version", port.get("version"));
        Map<String, Object> c = client(endpoint, copts);
        return new Service(this, endpoint, s(port, "version"), s(port, "name"), c, ops, compiled);
    }

    private void load(Loading st, String location, String how, String chameleon) {
        if (st.docs.contains(location)) {
            return;
        }
        st.count++;
        if (st.count > 50) {
            throw err("soap.service: more than 50 documents are imported; " + location + " is the 51st");
        }
        st.docs.add(location);
        String text;
        if (how.equals("url")) {
            GbWebClient.Response resp = web.request(record("method", "GET", "url", location, "timeout", n(60)));
            if (!eq(resp.status(), 200)) {
                throw err("soap.service: HTTP " + resp.status() + " fetching " + location);
            }
            text = resp.body();
        } else {
            Path file = dir.resolve(location);
            if (!Files.exists(file)) {
                throw err("soap.service: there is no file " + location);
            }
            try {
                text = Files.readString(file, StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new GbError("soap.service: " + location + " cannot be read: " + e.getMessage(), e);
            }
        }
        readDoc(st, text, location, how, chameleon);
    }

    private void loadText(Loading st, String text, String base) {
        String how = "text";
        if (base.startsWith("http://") || base.startsWith("https://")) {
            how = "url";
        } else if (!base.isEmpty()) {
            how = "file";
        }
        st.docs.add("#text");
        readDoc(st, text, base, how, "");
    }

    private void readDoc(Loading st, String text, String where, String how, String chameleon) {
        Map<String, Object> doc = parse(text);
        if (doc == null) {
            throw err("soap.service: " + where(where) + " is not XML: " + brief(text));
        }
        Map<String, Object> scope = scope(new LinkedHashMap<>(), doc);
        if ("definitions".equals(nameOf(doc)) && nsIs(doc, WSDL)) {
            st.wsdls.add(record("node", doc, "scope", scope, "where", where));
            for (Object k : children(doc)) {
                if (isRec(k) && nsIs(k, WSDL) && "import".equals(nameOf(k))) {
                    String loc = attr(k, "location", "");
                    if (loc.isEmpty()) {
                        throw err("soap.service: a wsdl:import in " + where(where) + " names no location");
                    }
                    String[] r = resolve(where, how, loc);
                    load(st, r[0], r[1], "");
                } else if (isRec(k) && nsIs(k, WSDL) && "types".equals(nameOf(k))) {
                    Map<String, Object> tscope = scope(scope, k);
                    for (Object sc : children(k)) {
                        if (isRec(sc) && nsIs(sc, XS) && "schema".equals(nameOf(sc))) {
                            schema(st, rec(sc), tscope, where, how, "");
                        }
                    }
                }
            }
            return;
        }
        if ("schema".equals(nameOf(doc)) && nsIs(doc, XS)) {
            schema(st, doc, new LinkedHashMap<>(), where, how, chameleon);
            return;
        }
        if (nsIs(doc, "http://www.w3.org/ns/wsdl")) {
            throw err("soap.service: " + where(where) + " is WSDL 2.0, which is not read (WSDL 1.1 is what services publish)");
        }
        throw err("soap.service: " + where(where) + " is neither a WSDL nor an XML Schema: its root is <"
                + doc.get("qname") + ">");
    }

    private static String where(String where) {
        return where.isEmpty() ? "the WSDL text" : where;
    }

    private void schema(Loading st, Map<String, Object> node, Map<String, Object> outer, String where, String how,
                        String chameleon) {
        Map<String, Object> scope = scope(outer, node);
        String tns = attr(node, "targetNamespace", chameleon);
        st.schemas.add(record("node", node, "scope", scope, "tns", tns, "where", where,
                "efd", attr(node, "elementFormDefault", "unqualified").equals("qualified"),
                "afd", attr(node, "attributeFormDefault", "unqualified").equals("qualified")));
        for (Object k : children(node)) {
            if (isRec(k) && nsIs(k, XS)) {
                String name = nameOf(k);
                if (name.equals("import") || name.equals("include")) {
                    String loc = attr(k, "schemaLocation", "");
                    if (!loc.isEmpty()) {
                        String[] r = resolve(where, how, loc);
                        load(st, r[0], r[1], name.equals("include") ? tns : "");
                    }
                } else if (name.equals("redefine")) {
                    throw err("soap.service: xs:redefine in " + where(where) + " is not read");
                }
            }
        }
    }

    private static String[] resolve(String where, String how, String loc) {
        if (loc.startsWith("http://") || loc.startsWith("https://")) {
            return new String[] {loc, "url"};
        }
        if (how.equals("text")) {
            throw err("soap.service: the WSDL text imports '" + loc
                    + "', which is relative to nothing; give the option base (the WSDL's own URL or file)");
        }
        if (how.equals("url")) {
            String b = where;
            int q = find(b, "?");
            if (q >= 0) {
                b = GbText.left(b, q);
            }
            if (loc.startsWith("/")) {
                int at = find(GbText.mid(b, 8), "/");
                if (at < 0) {
                    return new String[] {b + loc, "url"};
                }
                return new String[] {GbText.left(b, 8 + at) + loc, "url"};
            }
            String cut = b;
            while (!cut.endsWith("/") && GbText.len(cut) > 0) {
                cut = GbText.left(cut, GbText.len(cut) - 1);
            }
            return new String[] {urlTidy(cut + loc), "url"};
        }
        if (Path.of(loc).isAbsolute()) {
            return new String[] {normalPath(loc), "file"};
        }
        Path parent = Path.of(where).getParent();
        String d = parent == null ? "." : parent.toString();
        return new String[] {normalPath(d + "/" + loc), "file"};
    }

    private static String normalPath(String p) {
        String out = Path.of(p).normalize().toString();
        return out.isEmpty() ? "." : out;
    }

    private static String urlTidy(String u) {
        int at = find(GbText.mid(u, 8), "/");
        if (at < 0) {
            return u;
        }
        String head = GbText.left(u, 8 + at);
        List<String> out = new ArrayList<>();
        for (String part : GbText.mid(u, 8 + at + 1).split("/", -1)) {
            if (part.equals("..")) {
                if (!out.isEmpty()) {
                    out.remove(out.size() - 1);
                }
            } else if (!part.equals(".")) {
                out.add(part);
            }
        }
        return head + "/" + String.join("/", out);
    }

    private static Map<String, Object> scope(Map<String, Object> outer, Object node) {
        Map<String, Object> sc = new LinkedHashMap<>(outer);
        for (String a : keys(attrs(node))) {
            if (a.equals("xmlns")) {
                sc.put("#default", get(attrs(node), a));
            } else if (a.startsWith("xmlns:")) {
                sc.put(GbText.mid(a, 6), get(attrs(node), a));
            }
        }
        return sc;
    }

    private static String qname(Map<String, Object> scope, Object value, String where) {
        String text = absent(value) ? "" : str(value);
        int at = find(text, ":");
        if (at < 0) {
            return "{" + str(def(get(scope, "#default"), "")) + "}" + text;
        }
        String p = GbText.left(text, at);
        if (!scope.containsKey(p)) {
            throw err("soap.service: the prefix '" + p + "' in '" + text + "' (" + where(where) + ") is not declared");
        }
        return "{" + scope.get(p) + "}" + GbText.mid(text, at + 1);
    }

    private static String local(String key) {
        int at = find(key, "}");
        return at < 0 ? key : GbText.mid(key, at + 1);
    }

    private static String nsOfKey(String key) {
        int at = find(key, "}");
        return at < 0 ? "" : GbText.mid(key, 1, at - 1);
    }

    private static Map<String, Object> index(Loading st) {
        Map<String, Object> t = record("types", new LinkedHashMap<String, Object>(),
                "elements", new LinkedHashMap<String, Object>(), "groups", new LinkedHashMap<String, Object>(),
                "attribute_groups", new LinkedHashMap<String, Object>(), "attributes", new LinkedHashMap<String, Object>());
        for (Map<String, Object> sc : st.schemas) {
            Map<String, Object> ctx = record("scope", sc.get("scope"), "tns", sc.get("tns"), "efd", sc.get("efd"),
                    "afd", sc.get("afd"), "where", sc.get("where"));
            for (Object k : children(sc.get("node"))) {
                if (isRec(k) && nsIs(k, XS) && has(attrs(k), "name")) {
                    String key = "{" + sc.get("tns") + "}" + attr(k, "name", "");
                    Map<String, Object> c = copy(ctx);
                    c.put("scope", scope(rec(sc.get("scope")), k));
                    Map<String, Object> entry = record("node", k, "ctx", c);
                    String table = switch (nameOf(k)) {
                        case "complexType", "simpleType" -> "types";
                        case "element" -> "elements";
                        case "group" -> "groups";
                        case "attributeGroup" -> "attribute_groups";
                        case "attribute" -> "attributes";
                        default -> null;
                    };
                    if (table != null) {
                        rec(t.get(table)).put(key, entry);
                    }
                }
            }
        }
        return t;
    }

    private static Map<String, Object> wsdlTables(Loading st) {
        Map<String, Object> messages = new LinkedHashMap<>();
        Map<String, Object> portTypes = new LinkedHashMap<>();
        Map<String, Object> bindings = new LinkedHashMap<>();
        List<Object> ports = new ArrayList<>();
        for (Map<String, Object> d : st.wsdls) {
            String where = s(d, "where");
            String tns = attr(d.get("node"), "targetNamespace", "");
            for (Object k : children(d.get("node"))) {
                if (!isRec(k) || !nsIs(k, WSDL)) {
                    continue;
                }
                Map<String, Object> scope = scope(rec(d.get("scope")), k);
                String key = "{" + tns + "}" + attr(k, "name", "");
                switch (nameOf(k)) {
                    case "message" -> {
                        List<Object> parts = new ArrayList<>();
                        for (Object p : kids(k, WSDL, "part")) {
                            Map<String, Object> ps = scope(scope, p);
                            Map<String, Object> part = record("name", attr(p, "name", ""), "element", "", "type", "");
                            if (has(attrs(p), "element")) {
                                part.put("element", qname(ps, get(attrs(p), "element"), where));
                            } else if (has(attrs(p), "type")) {
                                part.put("type", qname(ps, get(attrs(p), "type"), where));
                            }
                            parts.add(part);
                        }
                        messages.put(key, parts);
                    }
                    case "portType" -> {
                        Map<String, Object> ops = new LinkedHashMap<>();
                        for (Object op : kids(k, WSDL, "operation")) {
                            Map<String, Object> io = record("input", "", "output", "");
                            for (String which : List.of("input", "output")) {
                                for (Object m : kids(op, WSDL, which)) {
                                    io.put(which, qname(scope(scope, m), get(attrs(m), "message"), where));
                                }
                            }
                            ops.put(attr(op, "name", ""), io);
                        }
                        portTypes.put(key, ops);
                    }
                    case "binding" -> bindings.put(key, binding(k, scope, where));
                    case "service" -> {
                        for (Object p : kids(k, WSDL, "port")) {
                            for (Object a : children(p)) {
                                if (isRec(a) && "address".equals(nameOf(a))
                                        && (nsIs(a, bindingNs("1.1")) || nsIs(a, bindingNs("1.2")))) {
                                    ports.add(record("name", attr(p, "name", ""), "service", attr(k, "name", ""),
                                            "binding", qname(scope(scope, p), get(attrs(p), "binding"), where),
                                            "address", attr(a, "location", "")));
                                }
                            }
                        }
                    }
                    default -> { }
                }
            }
        }
        return record("messages", messages, "port_types", portTypes, "bindings", bindings, "ports", ports);
    }

    private static String bindingNs(String version) {
        return "1.2".equals(version) ? "http://schemas.xmlsoap.org/wsdl/soap12/" : "http://schemas.xmlsoap.org/wsdl/soap/";
    }

    private static List<Object> kids(Object node, String ns, String name) {
        List<Object> out = new ArrayList<>();
        if (node == null) {
            return out;
        }
        for (Object k : children(node)) {
            if (isRec(k) && nsIs(k, ns) && name.equals(nameOf(k))) {
                out.add(k);
            }
        }
        return out;
    }

    private static Map<String, Object> binding(Object k, Map<String, Object> scope, String where) {
        Map<String, Object> b = record("type", qname(scope, get(attrs(k), "type"), where), "version", "",
                "style", "document", "ops", new LinkedHashMap<String, Object>());
        for (Object c : children(k)) {
            if (isRec(c) && "binding".equals(nameOf(c)) && (nsIs(c, bindingNs("1.1")) || nsIs(c, bindingNs("1.2")))) {
                b.put("version", nsIs(c, bindingNs("1.1")) ? "1.1" : "1.2");
                b.put("style", attr(c, "style", "document"));
            }
        }
        for (Object op : kids(k, WSDL, "operation")) {
            Map<String, Object> o = record("action", "", "style", b.get("style"), "use", "literal",
                    "headers", new ArrayList<Object>());
            for (Object c : children(op)) {
                if (isRec(c) && "operation".equals(nameOf(c)) && !nsIs(c, WSDL)) {
                    o.put("action", attr(c, "soapAction", ""));
                    o.put("style", attr(c, "style", s(b, "style")));
                } else if (isRec(c) && nsIs(c, WSDL) && ("input".equals(nameOf(c)) || "output".equals(nameOf(c)))) {
                    for (Object bb : children(c)) {
                        if (isRec(bb) && "body".equals(nameOf(bb))) {
                            if (attr(bb, "use", "literal").equals("encoded")) {
                                o.put("use", "encoded");
                            }
                        } else if (isRec(bb) && "header".equals(nameOf(bb)) && "input".equals(nameOf(c))) {
                            arr(o.get("headers")).add(attr(bb, "part", ""));
                        }
                    }
                }
            }
            rec(b.get("ops")).put(attr(op, "name", ""), o);
        }
        return b;
    }

    private static Map<String, Object> choosePort(Map<String, Object> w, Map<String, Object> o) {
        List<Map<String, Object>> soapPorts = new ArrayList<>();
        Map<String, Object> bindings = rec(w.get("bindings"));
        for (Object p0 : arr(w.get("ports"))) {
            Map<String, Object> p = copy(p0);
            if (!bindings.containsKey(s(p, "binding"))) {
                throw err("soap.service: port " + p.get("name") + " names the binding " + p.get("binding")
                        + ", which is not defined");
            }
            Object b = bindings.get(s(p, "binding"));
            if (!s(b, "version").isEmpty()) {
                p.put("version", s(b, "version"));
                soapPorts.add(p);
            }
        }
        if (soapPorts.isEmpty()) {
            throw err("soap.service: the WSDL has no SOAP port (a port whose binding is soap or soap12)");
        }
        List<Map<String, Object>> kept = new ArrayList<>();
        for (Map<String, Object> p : soapPorts) {
            if ((s(o, "port").isEmpty() || p.get("name").equals(o.get("port")))
                    && (s(o, "version").isEmpty() || p.get("version").equals(o.get("version")))) {
                kept.add(p);
            }
        }
        if (kept.size() == 1) {
            return kept.get(0);
        }
        List<String> names = new ArrayList<>();
        for (Map<String, Object> p : soapPorts) {
            names.add(p.get("name") + " (SOAP " + p.get("version") + ")");
        }
        if (kept.isEmpty()) {
            throw err("soap.service: no port matches; the SOAP ports are " + String.join(", ", names));
        }
        throw err("soap.service: the WSDL has " + kept.size() + " SOAP ports, so say which with the option port or version: "
                + String.join(", ", names));
    }

    private static List<Object> operations(Map<String, Object> w, Map<String, Object> port) {
        Map<String, Object> b = rec(rec(w.get("bindings")).get(s(port, "binding")));
        Map<String, Object> portTypes = rec(w.get("port_types"));
        if (!portTypes.containsKey(s(b, "type"))) {
            throw err("soap.service: the binding names the port type " + b.get("type") + ", which is not defined");
        }
        Map<String, Object> pt = rec(portTypes.get(s(b, "type")));
        Map<String, Object> messages = rec(w.get("messages"));
        List<Object> ops = new ArrayList<>();
        for (String name : keys(b.get("ops"))) {
            Map<String, Object> bo = rec(rec(b.get("ops")).get(name));
            if ("rpc".equals(bo.get("style"))) {
                throw err("soap.service: operation " + name + " is rpc style, which is not read (document/literal is)");
            }
            if ("encoded".equals(bo.get("use"))) {
                throw err("soap.service: operation " + name
                        + " is SOAP-encoded (use=\"encoded\"), which is not read (literal is)");
            }
            if (!pt.containsKey(name)) {
                throw err("soap.service: the binding's operation " + name + " is not in its port type");
            }
            Map<String, Object> op = record("name", name, "action", bo.get("action"), "input", new ArrayList<Object>(),
                    "output", new ArrayList<Object>(), "headers", new ArrayList<Object>());
            for (String which : List.of("input", "output")) {
                String mkey = s(pt.get(name), which);
                if (!mkey.isEmpty()) {
                    if (!messages.containsKey(mkey)) {
                        throw err("soap.service: operation " + name + "'s " + which + " names the message " + mkey
                                + ", which is not defined");
                    }
                    for (Object part : arr(messages.get(mkey))) {
                        if (s(part, "element").isEmpty()) {
                            throw err("soap.service: operation " + name + "'s part " + s(part, "name")
                                    + " is given by type=, not element=, which only rpc style means");
                        }
                        Map<String, Object> p = record("name", s(part, "name"), "element", s(part, "element"));
                        if (which.equals("input") && arr(bo.get("headers")).contains(s(part, "name"))) {
                            arr(op.get("headers")).add(p);
                        } else {
                            arr(op.get(which)).add(p);
                        }
                    }
                }
            }
            ops.add(op);
        }
        return ops;
    }

    private static boolean isBuiltin(String key) {
        return key.startsWith("{" + XS + "}");
    }

    private static Map<String, Object> compileAll(Map<String, Object> t, List<Object> ops) {
        Map<String, Object> out = record("elements", new LinkedHashMap<String, Object>(),
                "types", new LinkedHashMap<String, Object>());
        List<Map<String, Object>> todo = new ArrayList<>();
        for (Object op : ops) {
            for (String which : List.of("input", "output", "headers")) {
                for (Object part : arr(get(op, which))) {
                    todo.add(record("key", s(part, "element"), "what", "element"));
                }
            }
        }
        while (!todo.isEmpty()) {
            Map<String, Object> item = todo.remove(todo.size() - 1);
            String table = "element".equals(item.get("what")) ? "elements" : "types";
            String key = s(item, "key");
            if (!rec(out.get(table)).containsKey(key) && !isBuiltin(key)) {
                Compiled r = compileItem(t, item);
                rec(out.get(table)).put(key, r.entry);
                todo.addAll(r.todo);
            }
        }
        return out;
    }

    private static final class Compiled {
        Map<String, Object> entry;
        String type;
        final List<Map<String, Object>> todo = new ArrayList<>();
        int choice;
    }

    private static Compiled compileItem(Map<String, Object> t, Map<String, Object> item) {
        Object node;
        Map<String, Object> ctx;
        String key = s(item, "key");
        if (item.containsKey("node")) {
            node = item.get("node");
            ctx = rec(item.get("ctx"));
        } else {
            Map<String, Object> table = rec(t.get("element".equals(item.get("what")) ? "elements" : "types"));
            if (!table.containsKey(key)) {
                throw err("soap.service: the " + item.get("what") + " " + key
                        + " is not defined in the WSDL or the schemas it imports");
            }
            node = get(table.get(key), "node");
            ctx = rec(get(table.get(key), "ctx"));
        }
        switch (nameOf(node)) {
            case "element" -> {
                Compiled r = elementType(node, ctx, key);
                r.entry = record("kind", "element", "name", local(key), "ns", nsOfKey(key), "type", r.type,
                        "nillable", attr(node, "nillable", "false").equals("true"));
                return r;
            }
            case "complexType" -> {
                return complex(t, node, ctx, key);
            }
            case "simpleType" -> {
                return simple(node, ctx, key);
            }
            default -> throw err("soap.service: " + key + " is an xs:" + nameOf(node) + ", not a type ("
                    + where(s(ctx, "where")) + ")");
        }
    }

    private static Compiled elementType(Object node, Map<String, Object> ctx, String owner) {
        Compiled r = new Compiled();
        if (has(attrs(node), "type")) {
            r.type = qname(rec(ctx.get("scope")), get(attrs(node), "type"), s(ctx, "where"));
            r.todo.add(record("key", r.type, "what", "type"));
            return r;
        }
        for (Object c : children(node)) {
            if (isRec(c) && nsIs(c, XS) && ("complexType".equals(nameOf(c)) || "simpleType".equals(nameOf(c)))) {
                r.type = owner + "#type";
                r.todo.add(record("key", r.type, "what", "type", "node", c, "ctx", sub(ctx, c)));
                return r;
            }
        }
        r.type = "{" + XS + "}anyType";
        return r;
    }

    private static Map<String, Object> sub(Map<String, Object> ctx, Object node) {
        Map<String, Object> c = copy(ctx);
        c.put("scope", scope(rec(ctx.get("scope")), node));
        return c;
    }

    private static Compiled complex(Map<String, Object> t, Object node, Map<String, Object> ctx, String key) {
        Compiled r = new Compiled();
        r.entry = record("kind", "complex", "fields", new ArrayList<Object>(), "attrs", new ArrayList<Object>(),
                "base", "", "value", "");
        String where = s(ctx, "where");
        for (Object c : children(node)) {
            if (!isRec(c) || !nsIs(c, XS)) {
                continue;
            }
            Map<String, Object> cc = sub(ctx, c);
            String cn = nameOf(c);
            if (cn.equals("sequence") || cn.equals("all") || cn.equals("choice") || cn.equals("group")) {
                particle(t, c, cc, key, r, false, false, 0);
            } else if (cn.equals("attribute") || cn.equals("attributeGroup")) {
                attribute(t, c, cc, key, r);
            } else if (cn.equals("complexContent") || cn.equals("simpleContent")) {
                for (Object d : children(c)) {
                    if (!(isRec(d) && nsIs(d, XS) && ("extension".equals(nameOf(d)) || "restriction".equals(nameOf(d))))) {
                        continue;
                    }
                    Map<String, Object> dc = sub(cc, d);
                    String base = qname(rec(dc.get("scope")), get(attrs(d), "base"), where);
                    if (cn.equals("simpleContent")) {
                        r.entry.put("value", base);
                        r.todo.add(record("key", base, "what", "type"));
                    } else if ("extension".equals(nameOf(d))) {
                        r.entry.put("base", base);
                        r.todo.add(record("key", base, "what", "type"));
                    }
                    for (Object e : children(d)) {
                        if (!isRec(e) || !nsIs(e, XS)) {
                            continue;
                        }
                        Map<String, Object> ec = sub(dc, e);
                        String en = nameOf(e);
                        if (en.equals("sequence") || en.equals("all") || en.equals("choice") || en.equals("group")) {
                            particle(t, e, ec, key, r, false, false, 0);
                        } else if (en.equals("attribute") || en.equals("attributeGroup")) {
                            attribute(t, e, ec, key, r);
                        } else if (!en.equals("annotation") && !en.equals("anyAttribute")
                                && !(cn.equals("simpleContent") && FACETS.contains(en))) {
                            throw err("soap.service: xs:" + en + " in the type " + key + " is not read (" + where(where) + ")");
                        }
                    }
                }
            } else if (!cn.equals("annotation") && !cn.equals("anyAttribute")) {
                throw err("soap.service: xs:" + cn + " in the type " + key + " is not read (" + where(where) + ")");
            }
        }
        return r;
    }

    private static GbNumber[] occurs(Object node) {
        GbNumber mn = number(attr(node, "minOccurs", "1"));
        String mx = attr(node, "maxOccurs", "1");
        return new GbNumber[] {mn, mx.equals("unbounded") ? n(-1) : number(mx)};
    }

    @SuppressWarnings("unchecked")
    private static void particle(Map<String, Object> t, Object c, Map<String, Object> ctx, String owner, Compiled r,
                                 boolean optional, boolean repeated, int choice) {
        GbNumber[] oc = occurs(c);
        boolean opt = optional || eq(oc[0], 0);
        boolean rep = repeated || !eq(oc[1], 1);
        String cn = nameOf(c);
        String where = s(ctx, "where");
        Map<String, Object> scope = rec(ctx.get("scope"));
        List<Object> fields = (List<Object>) r.entry.get("fields");
        switch (cn) {
            case "element" -> {
                Map<String, Object> f = record("name", "", "ns", "", "type", "", "element", "", "min", oc[0],
                        "max", oc[1], "nillable", false, "choice", choice);
                if (has(attrs(c), "ref")) {
                    String g = qname(scope, get(attrs(c), "ref"), where);
                    f.put("name", local(g));
                    f.put("ns", nsOfKey(g));
                    f.put("element", g);
                    r.todo.add(record("key", g, "what", "element"));
                } else {
                    f.put("name", attr(c, "name", ""));
                    String form = attr(c, "form", Boolean.TRUE.equals(ctx.get("efd")) ? "qualified" : "unqualified");
                    f.put("ns", form.equals("qualified") ? ctx.get("tns") : "");
                    Compiled et = elementType(c, ctx, owner + "/" + f.get("name"));
                    f.put("type", et.type);
                    r.todo.addAll(et.todo);
                    f.put("nillable", attr(c, "nillable", "false").equals("true"));
                }
                if (optional) {
                    f.put("min", n(0));
                }
                if (repeated) {
                    f.put("max", n(-1));
                }
                fields.add(f);
            }
            case "any" -> fields.add(record("name", "#any", "ns", attr(c, "namespace", "##any"),
                    "type", "{" + XS + "}anyType", "element", "", "min", optional ? n(0) : oc[0],
                    "max", repeated ? n(-1) : oc[1], "nillable", false, "choice", choice));
            case "group" -> {
                String g = qname(scope, get(attrs(c), "ref"), where);
                Map<String, Object> groups = rec(t.get("groups"));
                if (!groups.containsKey(g)) {
                    throw err("soap.service: the group " + g + " is not defined (" + where(where) + ")");
                }
                Object gd = groups.get(g);
                for (Object m : children(get(gd, "node"))) {
                    if (isRec(m) && nsIs(m, XS) && List.of("sequence", "choice", "all").contains(nameOf(m))) {
                        particle(t, m, sub(rec(get(gd, "ctx")), m), owner, r, opt, rep, choice);
                    }
                }
            }
            case "sequence", "all", "choice" -> {
                int ch = choice;
                if (cn.equals("choice")) {
                    r.choice++;
                    ch = r.choice;
                    opt = true;
                }
                for (Object m : children(c)) {
                    if (isRec(m) && nsIs(m, XS) && !"annotation".equals(nameOf(m))) {
                        particle(t, m, sub(ctx, m), owner, r, opt, rep, ch);
                    }
                }
            }
            case "annotation" -> { }
            default -> throw err("soap.service: xs:" + cn + " in the type " + owner + " is not read (" + where(where) + ")");
        }
    }

    @SuppressWarnings("unchecked")
    private static void attribute(Map<String, Object> t, Object c, Map<String, Object> ctx, String owner, Compiled r) {
        String where = s(ctx, "where");
        Map<String, Object> scope = rec(ctx.get("scope"));
        if ("attributeGroup".equals(nameOf(c))) {
            String g = qname(scope, get(attrs(c), "ref"), where);
            Map<String, Object> groups = rec(t.get("attribute_groups"));
            if (!groups.containsKey(g)) {
                throw err("soap.service: the attributeGroup " + g + " is not defined (" + where(where) + ")");
            }
            Object gd = groups.get(g);
            for (Object m : children(get(gd, "node"))) {
                if (isRec(m) && nsIs(m, XS) && ("attribute".equals(nameOf(m)) || "attributeGroup".equals(nameOf(m)))) {
                    attribute(t, m, sub(rec(get(gd, "ctx")), m), owner, r);
                }
            }
            return;
        }
        Map<String, Object> a = record("name", "", "ns", "", "type", "{" + XS + "}string",
                "required", attr(c, "use", "optional").equals("required"));
        if (has(attrs(c), "ref")) {
            String g = qname(scope, get(attrs(c), "ref"), where);
            a.put("name", local(g));
            a.put("ns", nsOfKey(g));
            Map<String, Object> attributes = rec(t.get("attributes"));
            if (attributes.containsKey(g) && has(attrs(get(attributes.get(g), "node")), "type")) {
                Object gd = attributes.get(g);
                Map<String, Object> gctx = rec(get(gd, "ctx"));
                String type = qname(rec(gctx.get("scope")), get(attrs(get(gd, "node")), "type"), s(gctx, "where"));
                a.put("type", type);
                r.todo.add(record("key", type, "what", "type"));
            }
        } else {
            a.put("name", attr(c, "name", ""));
            String form = attr(c, "form", Boolean.TRUE.equals(ctx.get("afd")) ? "qualified" : "unqualified");
            a.put("ns", form.equals("qualified") ? ctx.get("tns") : "");
            if (has(attrs(c), "type")) {
                String type = qname(scope, get(attrs(c), "type"), where);
                a.put("type", type);
                r.todo.add(record("key", type, "what", "type"));
            } else {
                for (Object st : children(c)) {
                    if (isRec(st) && nsIs(st, XS) && "simpleType".equals(nameOf(st))) {
                        String type = owner + "/@" + a.get("name") + "#type";
                        a.put("type", type);
                        r.todo.add(record("key", type, "what", "type", "node", st, "ctx", sub(ctx, st)));
                    }
                }
            }
        }
        ((List<Object>) r.entry.get("attrs")).add(a);
    }

    @SuppressWarnings("unchecked")
    private static Compiled simple(Object node, Map<String, Object> ctx, String key) {
        Compiled r = new Compiled();
        r.entry = record("kind", "simple", "base", "{" + XS + "}string", "enum", new ArrayList<Object>(), "list", "");
        String where = s(ctx, "where");
        for (Object c : children(node)) {
            if (!isRec(c) || !nsIs(c, XS)) {
                continue;
            }
            String cn = nameOf(c);
            if (cn.equals("restriction")) {
                Map<String, Object> cc = sub(ctx, c);
                if (has(attrs(c), "base")) {
                    String base = qname(rec(cc.get("scope")), get(attrs(c), "base"), where);
                    r.entry.put("base", base);
                    r.todo.add(record("key", base, "what", "type"));
                } else {
                    for (Object st : children(c)) {
                        if (isRec(st) && nsIs(st, XS) && "simpleType".equals(nameOf(st))) {
                            r.entry.put("base", key + "#base");
                            r.todo.add(record("key", key + "#base", "what", "type", "node", st, "ctx", sub(cc, st)));
                        }
                    }
                }
                for (Object e : kids(c, XS, "enumeration")) {
                    ((List<Object>) r.entry.get("enum")).add(attr(e, "value", ""));
                }
            } else if (cn.equals("list")) {
                Map<String, Object> cc = sub(ctx, c);
                if (has(attrs(c), "itemType")) {
                    String item = qname(rec(cc.get("scope")), get(attrs(c), "itemType"), where);
                    r.entry.put("list", item);
                    r.todo.add(record("key", item, "what", "type"));
                } else {
                    for (Object st : children(c)) {
                        if (isRec(st) && nsIs(st, XS) && "simpleType".equals(nameOf(st))) {
                            r.entry.put("list", key + "#item");
                            r.todo.add(record("key", key + "#item", "what", "type", "node", st, "ctx", sub(cc, st)));
                        }
                    }
                }
            } else if (!cn.equals("union") && !cn.equals("annotation")) {
                throw err("soap.service: xs:" + cn + " in the simple type " + key + " is not read (" + where(where) + ")");
            }
        }
        return r;
    }

    // ---- what a service holds, as text ----

    /** soap.describe(svc): each operation, its action, and its input's and output's elements. */
    public String describe(Object svc) {
        if (!(svc instanceof Service sv)) {
            throw err("soap.describe expects a service from soap.service");
        }
        List<String> lines = new ArrayList<>();
        for (Object op : sv.operations) {
            lines.add("operation " + s(op, "name") + " action=\"" + s(op, "action") + "\"");
            for (String which : List.of("input", "output")) {
                lines.add("  " + which);
                for (Object part : arr(get(op, which))) {
                    describeElement(sv.types, s(part, "element"), "    ", lines, new ArrayList<>());
                }
            }
        }
        return String.join("\n", lines);
    }

    private static Map<String, Object> types(Map<String, Object> tb) {
        return rec(tb.get("types"));
    }

    private static Map<String, Object> elements(Map<String, Object> tb) {
        return rec(tb.get("elements"));
    }

    private static Object typeOf(Map<String, Object> tb, String key) {
        return types(tb).get(key);
    }

    private static boolean isKind(Map<String, Object> tb, String key, String kind) {
        return !isBuiltin(key) && types(tb).containsKey(key) && kind.equals(s(typeOf(tb, key), "kind"));
    }

    private static void describeElement(Map<String, Object> tb, String key, String pad, List<String> lines,
                                        List<String> path) {
        Object e = elements(tb).get(key);
        String line = pad + "element " + key + " :" + typeText(tb, s(e, "type"));
        if (Boolean.TRUE.equals(get(e, "nillable"))) {
            line += " nillable";
        }
        lines.add(line);
        describeType(tb, s(e, "type"), pad + "  ", lines, path);
    }

    private static String typeText(Map<String, Object> tb, String key) {
        String k = key;
        List<Object> en = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            if (isBuiltin(k)) {
                String out = " " + local(k);
                if (!en.isEmpty()) {
                    out += " (" + join(en, "|") + ")";
                }
                return out;
            }
            if (!types(tb).containsKey(k)) {
                return " " + k + " (not defined)";
            }
            Object ty = typeOf(tb, k);
            if ("simple".equals(s(ty, "kind")) && !s(ty, "list").isEmpty()) {
                return " list of" + typeText(tb, s(ty, "list"));
            }
            if (!"simple".equals(s(ty, "kind"))) {
                if ("complex".equals(s(ty, "kind")) && !s(ty, "value").isEmpty()) {
                    k = s(ty, "value");
                } else {
                    return "";
                }
            } else {
                if (en.isEmpty()) {
                    en = arr(get(ty, "enum"));
                }
                k = s(ty, "base");
            }
        }
        return " (a simple type deeper than 20)";
    }

    private static void describeType(Map<String, Object> tb, String key, String pad, List<String> lines,
                                     List<String> outerPath) {
        if (!isKind(tb, key, "complex")) {
            return;
        }
        if (outerPath.contains(key)) {
            lines.add(pad + "(" + key + " again, as above)");
            return;
        }
        List<String> path = new ArrayList<>(outerPath);
        path.add(key);
        for (Object f : allFields(tb, key)) {
            GbNumber max = (GbNumber) get(f, "max");
            String occ = " [" + get(f, "min") + ".." + (eq(max, -1) ? "unbounded" : max.toString()) + "]";
            if ("#any".equals(s(f, "name"))) {
                lines.add(pad + "any" + occ);
            } else if (!s(f, "element").isEmpty()) {
                Object ge = elements(tb).get(s(f, "element"));
                String line = pad + "{" + s(f, "ns") + "}" + s(f, "name") + " :" + typeText(tb, s(ge, "type")) + occ;
                if (Boolean.TRUE.equals(get(ge, "nillable"))) {
                    line += " nillable";
                }
                lines.add(line);
                describeType(tb, s(ge, "type"), pad + "  ", lines, path);
            } else {
                String line = pad + "{" + s(f, "ns") + "}" + s(f, "name") + " :" + typeText(tb, s(f, "type")) + occ;
                if (Boolean.TRUE.equals(get(f, "nillable"))) {
                    line += " nillable";
                }
                lines.add(line);
                describeType(tb, s(f, "type"), pad + "  ", lines, path);
            }
        }
        for (Object a : allAttrs(tb, key)) {
            lines.add(pad + "@{" + s(a, "ns") + "}" + s(a, "name") + " :" + typeText(tb, s(a, "type"))
                    + (Boolean.TRUE.equals(get(a, "required")) ? " required" : ""));
        }
    }

    private static List<Object> allFields(Map<String, Object> tb, String key) {
        List<String> chain = new ArrayList<>();
        String k = key;
        while (!k.isEmpty() && types(tb).containsKey(k) && "complex".equals(s(typeOf(tb, k), "kind"))) {
            if (chain.contains(k) || chain.size() > 50) {
                throw err("soap: the type " + key + " extends itself");
            }
            chain.add(k);
            k = s(typeOf(tb, k), "base");
        }
        List<Object> out = new ArrayList<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            out.addAll(arr(get(typeOf(tb, chain.get(i)), "fields")));
        }
        return out;
    }

    private static List<Object> allAttrs(Map<String, Object> tb, String key) {
        List<String> chain = new ArrayList<>();
        String k = key;
        while (!k.isEmpty() && types(tb).containsKey(k) && "complex".equals(s(typeOf(tb, k), "kind")) && chain.size() < 50) {
            chain.add(k);
            k = s(typeOf(tb, k), "base");
        }
        List<Object> out = new ArrayList<>();
        for (int i = chain.size() - 1; i >= 0; i--) {
            out.addAll(arr(get(typeOf(tb, chain.get(i)), "attrs")));
        }
        return out;
    }

    // ---- a call made from the schema, and its answer read by it ----

    /** soap.invoke(svc, operation, args, options): options header; warnings go to this library's sink. */
    public Object invoke(Object svc, String operation, Object args, Object options) {
        if (!(svc instanceof Service sv)) {
            throw err("soap.invoke expects a service from soap.service first");
        }
        Object op = null;
        List<Object> names = new ArrayList<>();
        for (Object o : sv.operations) {
            names.add(s(o, "name"));
            if (s(o, "name").equals(operation)) {
                op = o;
            }
        }
        if (op == null) {
            throw err("soap: the service has no operation '" + str(operation) + "'; its operations are " + join(names, ", "));
        }
        List<Object> header = new ArrayList<>();
        if (isRec(options)) {
            for (String k : keys(options)) {
                if (k.equals("header")) {
                    header = headerBlocks(get(options, k), "soap.invoke");
                } else {
                    throw err("soap.invoke: unknown option '" + k + "' (the option is: header)");
                }
            }
        }
        String body = outParts(sv.types, op, args);
        Map<String, Object> c = sv.client;
        GbWebClient.Response resp = post(c, httpHeaders(c, s(op, "action")), envelope(c, body, header));
        Map<String, Object> r = replyBody(c, resp.status(), resp.body());
        Object[] got = inParts(sv.types, op, r);
        for (String note : keys(got[1])) {
            warnings.accept("soap: " + note);
        }
        return got[0];
    }

    private String outParts(Map<String, Object> tb, Object op, Object args) {
        List<Object> parts = arr(get(op, "input"));
        String opName = s(op, "name");
        if (parts.isEmpty()) {
            return "";
        }
        if (parts.size() == 1) {
            return outElement(tb, s(parts.get(0), "element"), args, opName);
        }
        if (!isRec(args)) {
            throw err("soap: " + opName + " takes " + parts.size()
                    + " parts, so its arguments are a record of them by name");
        }
        for (String k : keys(args)) {
            boolean found = false;
            for (Object p : parts) {
                if (s(p, "name").equals(k)) {
                    found = true;
                }
            }
            if (!found) {
                throw err("soap: " + opName + " has no part '" + k + "'");
            }
        }
        StringBuilder out = new StringBuilder();
        for (Object p : parts) {
            out.append(outElement(tb, s(p, "element"), get(args, s(p, "name")), opName + "." + s(p, "name")));
        }
        return out.toString();
    }

    private String outElement(Map<String, Object> tb, String key, Object value, String path) {
        Object e = elements(tb).get(key);
        Object v = value;
        boolean nillable = Boolean.TRUE.equals(get(e, "nillable"));
        if (absent(v) && !nillable && isKind(tb, s(e, "type"), "complex")) {
            v = new LinkedHashMap<String, Object>();
        }
        return outTag(tb, s(e, "name"), s(e, "ns"), s(e, "type"), nillable, v, path, "");
    }

    private String outTag(Map<String, Object> tb, String name, String ns, String tkey, boolean nillable, Object value,
                          String path, String parentNs) {
        String decl = ns.equals(parentNs) ? "" : " xmlns=\"" + escape(ns) + "\"";
        if (absent(value)) {
            if (!nillable) {
                throw err("soap: " + path + " is absent, and the WSDL says it cannot be nil");
            }
            return "<" + name + decl + " xsi:nil=\"true\" xmlns:xsi=\"" + XSI + "\"/>";
        }
        String[] r = outContent(tb, tkey, value, path, ns);
        return "<" + name + decl + r[1] + ">" + r[0] + "</" + name + ">";
    }

    private String[] outContent(Map<String, Object> tb, String tkey, Object value, String path, String ns) {
        if (isBuiltin(tkey) || !types(tb).containsKey(tkey) || "simple".equals(s(typeOf(tb, tkey), "kind"))) {
            return new String[] {escape(outSimple(tb, tkey, value, path)), ""};
        }
        Object t = typeOf(tb, tkey);
        Object recv = value;
        if (!s(t, "value").isEmpty() && !isRec(value)) {
            recv = record("#value", value);
        }
        if (!isRec(recv)) {
            throw err("soap: " + path + " is " + kindWords(value) + ", and the WSDL makes it a record of: "
                    + join(fieldNames(tb, tkey), ", "));
        }
        Map<String, Object> rv = rec(recv);
        List<Object> fields = allFields(tb, tkey);
        List<Object> attrs = allAttrs(tb, tkey);
        List<String> known = new ArrayList<>(List.of("#value", "#any"));
        for (Object f : fields) {
            known.add(s(f, "name"));
        }
        for (Object a : attrs) {
            known.add("@" + s(a, "name"));
        }
        for (String k : keys(rv)) {
            if (!known.contains(k)) {
                throw err("soap: " + path + " has a field '" + k + "', which the WSDL does not; its fields are "
                        + join(fieldNames(tb, tkey), ", ") + near(k, known));
            }
        }
        StringBuilder at = new StringBuilder();
        int n = 0;
        for (Object a : attrs) {
            String k = "@" + s(a, "name");
            if (rv.containsKey(k) && !absent(rv.get(k))) {
                String text = escape(outSimple(tb, s(a, "type"), rv.get(k), path + "." + k));
                if (s(a, "ns").isEmpty()) {
                    at.append(' ').append(s(a, "name")).append("=\"").append(text).append('"');
                } else {
                    at.append(" xmlns:a").append(n).append("=\"").append(escape(s(a, "ns"))).append("\" a").append(n)
                            .append(':').append(s(a, "name")).append("=\"").append(text).append('"');
                    n++;
                }
            } else if (Boolean.TRUE.equals(get(a, "required"))) {
                throw err("soap: " + path + " needs its attribute '" + k + "' (required by the WSDL)");
            }
        }
        if (!s(t, "value").isEmpty() || !valueType(tb, tkey).isEmpty()) {
            String vt = valueType(tb, tkey);
            return new String[] {escape(outSimple(tb, vt, def(get(rv, "#value"), ""), path)), at.toString()};
        }
        Map<String, String> chosen = new LinkedHashMap<>();
        for (Object f : fields) {
            int choice = (Integer) get(f, "choice");
            String fname = s(f, "name");
            if (choice > 0 && rv.containsKey(fname) && !unk(rv.get(fname))) {
                String ck = Integer.toString(choice);
                if (chosen.containsKey(ck)) {
                    throw err("soap: " + path + " gives both '" + chosen.get(ck) + "' and '" + fname
                            + "', which are a choice: give one");
                }
                chosen.put(ck, fname);
            }
        }
        StringBuilder text = new StringBuilder();
        for (Object f : fields) {
            String fname = s(f, "name");
            if (fname.equals("#any")) {
                if (rv.containsKey("#any")) {
                    Object xs = rv.get("#any");
                    if (xs instanceof String) {
                        xs = List.of(xs);
                    }
                    for (Object x : arr(xs)) {
                        text.append(str(x));
                    }
                }
                continue;
            }
            String fns = s(f, "ns");
            String ftype = s(f, "type");
            boolean fnil = Boolean.TRUE.equals(get(f, "nillable"));
            if (!s(f, "element").isEmpty()) {
                Object ge = elements(tb).get(s(f, "element"));
                ftype = s(ge, "type");
                fnil = Boolean.TRUE.equals(get(ge, "nillable"));
            }
            String fpath = path + "." + fname;
            boolean present = rv.containsKey(fname) && rv.get(fname) != NOTHING;
            Object v = present ? (rv.get(fname) == null ? UNKNOWN : rv.get(fname)) : UNKNOWN;
            GbNumber min = (GbNumber) get(f, "min");
            GbNumber max = (GbNumber) get(f, "max");
            if (!present || (unk(v) && !fnil)) {
                if (cmp(min, n(0)) == 1 && (Integer) get(f, "choice") == 0) {
                    throw err("soap: " + fpath + " is required by the WSDL, and is not given");
                }
            } else if (!eq(max, 1)) {
                List<Object> items = isArr(v) ? arr(v) : List.of(v);
                if (cmp(n(items.size()), min) == -1) {
                    throw err("soap: " + fpath + " has " + items.size() + " items; the WSDL needs at least " + min);
                }
                if (cmp(max, n(0)) == 1 && cmp(n(items.size()), max) == 1) {
                    throw err("soap: " + fpath + " has " + items.size() + " items; the WSDL allows at most " + max);
                }
                int i = 0;
                for (Object one : items) {
                    text.append(outTag(tb, fname, fns, ftype, fnil, one, fpath + "[" + i + "]", ns));
                    i++;
                }
            } else {
                if (isArr(v) && !isList(tb, ftype)) {
                    throw err("soap: " + fpath + " is an array, and the WSDL allows one " + fname);
                }
                text.append(outTag(tb, fname, fns, ftype, fnil, v, fpath, ns));
            }
        }
        return new String[] {text.toString(), at.toString()};
    }

    private static String valueType(Map<String, Object> tb, String key) {
        String k = key;
        for (int i = 1; i <= 20; i++) {
            if (isBuiltin(k) || !types(tb).containsKey(k) || "simple".equals(s(typeOf(tb, k), "kind"))) {
                return i > 1 ? k : "";
            }
            if (s(typeOf(tb, k), "value").isEmpty()) {
                return "";
            }
            k = s(typeOf(tb, k), "value");
        }
        return "";
    }

    private static boolean isList(Map<String, Object> tb, String key) {
        return isKind(tb, key, "simple") && !s(typeOf(tb, key), "list").isEmpty();
    }

    private static List<Object> fieldNames(Map<String, Object> tb, String key) {
        List<Object> out = new ArrayList<>();
        for (Object f : allFields(tb, key)) {
            if (!"#any".equals(s(f, "name"))) {
                out.add(s(f, "name"));
            }
        }
        for (Object a : allAttrs(tb, key)) {
            out.add("@" + s(a, "name"));
        }
        return out;
    }

    private static String near(String k, List<String> known) {
        for (String n : known) {
            if (GbText.lower(n).equals(GbText.lower(k))) {
                return " -- did you mean '" + n + "'?";
            }
        }
        return "";
    }

    private static String kindWords(Object v) {
        if (isArr(v)) {
            return "an array";
        }
        if (isRec(v)) {
            return "a record";
        }
        return "a " + type(v);
    }

    private String outSimple(Map<String, Object> tb, String key, Object value, String path) {
        if (isBuiltin(key)) {
            return xsdText(local(key), value, path);
        }
        if (!types(tb).containsKey(key)) {
            throw err("soap: " + path + "'s type " + key + " is not defined");
        }
        Object t = typeOf(tb, key);
        if ("complex".equals(s(t, "kind"))) {
            String vt = valueType(tb, key);
            if (vt.isEmpty()) {
                throw err("soap: " + path + " is a value, and the WSDL makes it a record of: " + join(fieldNames(tb, key), ", "));
            }
            return outSimple(tb, vt, value, path);
        }
        if (!s(t, "list").isEmpty()) {
            List<Object> items = isArr(value) ? arr(value) : List.of(value);
            List<String> out = new ArrayList<>();
            for (Object one : items) {
                out.add(outSimple(tb, s(t, "list"), one, path));
            }
            return String.join(" ", out);
        }
        String text = outSimple(tb, s(t, "base"), value, path);
        List<Object> en = arr(get(t, "enum"));
        if (!en.isEmpty() && !en.contains(text)) {
            throw err("soap: " + path + " is '" + text + "', and the WSDL allows only " + join(en, ", "));
        }
        return text;
    }

    private static final Map<String, GbNumber[]> INT_TYPES = intTypes();

    private static Map<String, GbNumber[]> intTypes() {
        Map<String, GbNumber[]> m = new LinkedHashMap<>();
        m.put("integer", new GbNumber[] {});
        m.put("int", new GbNumber[] {n(-2147483648L), n(2147483647L)});
        m.put("long", new GbNumber[] {n(Long.MIN_VALUE), n(Long.MAX_VALUE)});
        m.put("short", new GbNumber[] {n(-32768), n(32767)});
        m.put("byte", new GbNumber[] {n(-128), n(127)});
        m.put("unsignedLong", new GbNumber[] {n(0), GbNumber.parse("18446744073709551615")});
        m.put("unsignedInt", new GbNumber[] {n(0), n(4294967295L)});
        m.put("unsignedShort", new GbNumber[] {n(0), n(65535)});
        m.put("unsignedByte", new GbNumber[] {n(0), n(255)});
        m.put("nonNegativeInteger", new GbNumber[] {n(0)});
        m.put("positiveInteger", new GbNumber[] {n(1)});
        m.put("nonPositiveInteger", new GbNumber[] {null, n(0)});
        m.put("negativeInteger", new GbNumber[] {null, n(-1)});
        return m;
    }

    private String xsdText(String t, Object v, String path) {
        if (isRec(v) || isArr(v)) {
            throw err("soap: " + path + " is " + kindWords(v) + ", and the WSDL makes it an xs:" + t);
        }
        if (INT_TYPES.containsKey(t) || t.equals("decimal") || t.equals("float") || t.equals("double")) {
            Object nv = v;
            if (v instanceof String text) {
                if (!NUMBER_TEXT.matcher(GbText.trim(text)).find()) {
                    throw err("soap: " + path + " is '" + text + "', which is not a number (xs:" + t + ")");
                }
                nv = number(GbText.trim(text).replace("INF", "inf"));
            }
            if (!isNum(nv)) {
                throw err("soap: " + path + " is a " + type(v) + ", and the WSDL makes it an xs:" + t);
            }
            GbNumber n = num(nv);
            String sn = n.toString();
            if (t.equals("float") || t.equals("double")) {
                return switch (sn) {
                    case "inf" -> "INF";
                    case "-inf" -> "-INF";
                    case "nan" -> "NaN";
                    default -> sn;
                };
            }
            if (sn.equals("inf") || sn.equals("-inf") || sn.equals("nan")) {
                throw err("soap: " + path + " is " + sn + ", which an xs:" + t + " cannot be");
            }
            if (t.equals("decimal")) {
                return plainNumber(n);
            }
            if (cmp(n, floor(n)) != 0) {
                throw err("soap: " + path + " is " + sn + ", and an xs:" + t + " is a whole number");
            }
            GbNumber[] r = INT_TYPES.get(t);
            if ((r.length > 0 && r[0] != null && cmp(n, r[0]) == -1) || (r.length > 1 && cmp(n, r[1]) == 1)) {
                throw err("soap: " + path + " is " + plainNumber(n) + ", outside an xs:" + t + "'s range");
            }
            return plainNumber(n);
        }
        switch (t) {
            case "boolean" -> {
                if (v instanceof Boolean b) {
                    return b ? "true" : "false";
                }
                if ("true".equals(v) || "1".equals(v)) {
                    return "true";
                }
                if ("false".equals(v) || "0".equals(v)) {
                    return "false";
                }
                throw err("soap: " + path + " is " + str(v) + ", and an xs:boolean is true or false");
            }
            case "date", "dateTime", "time" -> {
                Object d = v;
                if (v instanceof String text) {
                    d = readInstant(t, text, path, new LinkedHashMap<>())[0];
                }
                if (!(d instanceof GbDateTime dt)) {
                    throw err("soap: " + path + " is a " + type(v) + ", and the WSDL makes it an xs:" + t);
                }
                return instantText(t, dt, path);
            }
            case "duration" -> {
                if (v instanceof GbDuration d) {
                    return isoDuration(d, path);
                }
                if (v instanceof String text && DURATION_TEXT.matcher(text).find()) {
                    return text;
                }
                throw err("soap: " + path + " is " + str(v)
                        + ", and an xs:duration is a duration (or ISO 8601 text, such as P1DT2H)");
            }
            case "base64Binary" -> {
                return Base64.getEncoder().encodeToString(bytes(v));
            }
            case "hexBinary" -> {
                return HexFormat.of().formatHex(bytes(v));
            }
            default -> {
                return str(v);
            }
        }
    }

    private static byte[] bytes(Object v) {
        return v instanceof byte[] b ? b : str(v).getBytes(StandardCharsets.UTF_8);
    }

    private static String plainNumber(GbNumber n) {
        String s = n.toString();
        int e = find(GbText.lower(s), "e");
        if (e < 0) {
            return s;
        }
        String mant = GbText.left(s, e);
        long ex = number(GbText.mid(s, e + 1)).exactValue().longValueExact();
        boolean neg = mant.startsWith("-");
        if (neg) {
            mant = GbText.mid(mant, 1);
        }
        int dot = find(mant, ".");
        String digits = mant;
        long point = GbText.len(mant);
        if (dot >= 0) {
            digits = GbText.left(mant, dot) + GbText.mid(mant, dot + 1);
            point = dot;
        }
        point += ex;
        String out;
        if (point <= 0) {
            out = "0." + GbText.repeat("0", -point) + digits;
        } else if (point >= GbText.len(digits)) {
            out = digits + GbText.repeat("0", point - GbText.len(digits));
        } else {
            out = GbText.left(digits, point) + "." + GbText.mid(digits, point);
        }
        return (neg ? "-" : "") + out;
    }

    private static String two(long n) {
        return GbText.right("0" + n, 2);
    }

    private static boolean hasHour(GbDateTime d) {
        return d.timeOnly() || d.precision().ordinal() >= GbDateTime.Precision.HOUR.ordinal();
    }

    private static String instantText(String t, GbDateTime d, String path) {
        LocalDateTime v = d.value();
        String dpart = "";
        if (!d.timeOnly()) {
            dpart = GbText.right("000" + v.getYear(), 4) + "-" + two(v.getMonthValue()) + "-" + two(v.getDayOfMonth());
        }
        String tpart = "00:00:00";
        if (hasHour(d)) {
            tpart = two(v.getHour()) + ":" + two(v.getMinute()) + ":" + two(v.getSecond());
        }
        if (t.equals("date")) {
            if (dpart.isEmpty()) {
                throw err("soap: " + path + " is a time of day, and the WSDL makes it an xs:date");
            }
            return dpart;
        }
        if (t.equals("time")) {
            return tpart;
        }
        if (dpart.isEmpty()) {
            throw err("soap: " + path + " is a time of day, and the WSDL makes it an xs:dateTime");
        }
        return dpart + "T" + tpart + "Z";
    }

    private static String isoDuration(GbDuration d, String path) {
        long[] parts = {d.years(), d.months(), 7L * d.weeks() + d.days(), d.hours(), d.minutes(), d.seconds()};
        boolean neg = false;
        boolean pos = false;
        for (long p : parts) {
            if (p < 0) {
                neg = true;
            } else if (p > 0) {
                pos = true;
            }
        }
        if (neg && pos) {
            throw err("soap: " + path + " is " + d + ", which mixes signs; an xs:duration has one");
        }
        String[] units = {"Y", "M", "D", "H", "M", "S"};
        StringBuilder out = new StringBuilder("P");
        for (int i = 0; i <= 2; i++) {
            if (parts[i] != 0) {
                out.append(Math.abs(parts[i])).append(units[i]);
            }
        }
        StringBuilder tp = new StringBuilder();
        for (int i = 3; i <= 5; i++) {
            if (parts[i] != 0) {
                tp.append(Math.abs(parts[i])).append(units[i]);
            }
        }
        if (tp.length() > 0) {
            out.append('T').append(tp);
        }
        String result = out.toString().equals("P") ? "PT0S" : out.toString();
        return (neg ? "-" : "") + result;
    }

    // -- the answer --

    private Object[] inParts(Map<String, Object> tb, Object op, Map<String, Object> r) {
        Map<String, Object> notes = new LinkedHashMap<>();
        List<Object> parts = arr(get(op, "output"));
        if (parts.isEmpty()) {
            return new Object[] {NOTHING, notes};
        }
        List<Object> kids = new ArrayList<>();
        for (Object k : children(r.get("body"))) {
            if (isRec(k)) {
                kids.add(k);
            }
        }
        Map<String, Object> scope = rec(r.get("scope"));
        String opName = s(op, "name");
        if (parts.size() == 1) {
            if (kids.isEmpty()) {
                return new Object[] {UNKNOWN, notes};
            }
            return inElement(tb, s(parts.get(0), "element"), kids.get(0), opName, scope);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        for (Object p : parts) {
            Object e = elements(tb).get(s(p, "element"));
            out.put(s(p, "name"), UNKNOWN);
            for (Object k : kids) {
                String kns = nsOf(k) == null ? "" : nsOf(k);
                if (s(e, "name").equals(nameOf(k)) && kns.equals(s(e, "ns"))) {
                    Object[] g = inElement(tb, s(p, "element"), k, opName + "." + s(p, "name"), scope);
                    out.put(s(p, "name"), g[0]);
                    notes.putAll(rec(g[1]));
                }
            }
        }
        return new Object[] {out, notes};
    }

    private Object[] inElement(Map<String, Object> tb, String key, Object node, String path, Map<String, Object> scope) {
        Object e = elements(tb).get(key);
        String nodeNs = nsOf(node) == null ? "" : nsOf(node);
        if (!s(e, "name").equals(nameOf(node)) || !nodeNs.equals(s(e, "ns"))) {
            throw err("soap: " + path + " answered <" + s(node, "qname") + "> in {" + nodeNs + "}, where the WSDL says {"
                    + s(e, "ns") + "}" + s(e, "name"));
        }
        return inValue(tb, s(e, "type"), node, path, scope);
    }

    private Object[] inValue(Map<String, Object> tb, String tkey, Object node, String path, Map<String, Object> outer) {
        Map<String, Object> scope = scope(outer, node);
        Map<String, Object> notes = new LinkedHashMap<>();
        if (isNil(node)) {
            return new Object[] {UNKNOWN, notes};
        }
        String k = tkey;
        Map<String, Object> na = attrs(node);
        for (String a : keys(na)) {
            if (a.endsWith(":type")) {
                String p = GbText.left(a, GbText.len(a) - 5);
                if (XSI.equals(def(get(scope, p), ""))) {
                    String k2 = qname(scope, na.get(a), "the answer");
                    if (types(tb).containsKey(k2) || isBuiltin(k2)) {
                        k = k2;
                    } else {
                        notes.put(path + " says it is of type " + k2 + ", which the WSDL does not reach; it was read as "
                                + tkey, true);
                    }
                }
            }
        }
        if (isBuiltin(k) || !types(tb).containsKey(k) || "simple".equals(s(typeOf(tb, k), "kind"))) {
            return inSimple(tb, k, textOf(node), path);
        }
        Map<String, Object> out = new LinkedHashMap<>();
        for (Object a : allAttrs(tb, k)) {
            Object av = UNKNOWN;
            String aname = s(a, "name");
            for (String an : keys(na)) {
                if ((an.equals(aname) || an.endsWith(":" + aname)) && !an.startsWith("xmlns")) {
                    Object[] g = inSimple(tb, s(a, "type"), (String) na.get(an), path + ".@" + aname);
                    av = g[0];
                    notes.putAll(rec(g[1]));
                }
            }
            out.put("@" + aname, av);
        }
        if (!valueType(tb, k).isEmpty()) {
            Object[] g = inSimple(tb, valueType(tb, k), textOf(node), path);
            out.put("#value", g[0]);
            notes.putAll(rec(g[1]));
            return new Object[] {out, notes};
        }
        List<Object> kids = new ArrayList<>();
        for (Object c : children(node)) {
            if (isRec(c)) {
                kids.add(c);
            }
        }
        boolean[] used = new boolean[kids.size()];
        boolean hasAny = false;
        for (Object f : allFields(tb, k)) {
            String fname = s(f, "name");
            if (fname.equals("#any")) {
                hasAny = true;
                continue;
            }
            String ftype = s(f, "element").isEmpty() ? s(f, "type") : s(elements(tb).get(s(f, "element")), "type");
            List<Object> vals = new ArrayList<>();
            for (int i = 0; i < kids.size(); i++) {
                Object c = kids.get(i);
                String cns = nsOf(c) == null ? "" : nsOf(c);
                if (!used[i] && fname.equals(nameOf(c)) && cns.equals(s(f, "ns"))) {
                    used[i] = true;
                    Object[] g = inValue(tb, ftype, c, path + "." + fname, scope);
                    vals.add(g[0]);
                    notes.putAll(rec(g[1]));
                }
            }
            if (!eq((GbNumber) get(f, "max"), 1)) {
                out.put(fname, vals);
            } else if (vals.isEmpty()) {
                out.put(fname, UNKNOWN);
            } else {
                if (vals.size() > 1) {
                    throw err("soap: " + path + " answered " + vals.size() + " <" + fname + ">, where the WSDL allows one");
                }
                out.put(fname, vals.get(0));
            }
        }
        List<Object> extra = new ArrayList<>();
        for (int i = 0; i < kids.size(); i++) {
            if (!used[i]) {
                extra.add(kids.get(i));
            }
        }
        if (hasAny) {
            List<Object> xs = new ArrayList<>();
            for (Object c : extra) {
                xs.add(GbSoapXml.encode(c));
            }
            out.put("#any", xs);
        } else {
            for (Object c : extra) {
                notes.put(path + " answered <" + s(c, "qname") + ">, which the WSDL does not declare; it was left out", true);
            }
        }
        return new Object[] {out, notes};
    }

    private Object[] inSimple(Map<String, Object> tb, String key, String text, String path) {
        if (isBuiltin(key)) {
            return xsdValue(local(key), text, path);
        }
        if (!types(tb).containsKey(key)) {
            return new Object[] {text, new LinkedHashMap<String, Object>()};
        }
        Object t = typeOf(tb, key);
        if ("complex".equals(s(t, "kind"))) {
            return inSimple(tb, valueType(tb, key), text, path);
        }
        if (!s(t, "list").isEmpty()) {
            List<Object> out = new ArrayList<>();
            Map<String, Object> notes = new LinkedHashMap<>();
            for (String one : GbText.trim(text.replace("\n", " ").replace("\t", " ")).split(" ", -1)) {
                if (!one.isEmpty()) {
                    Object[] g = inSimple(tb, s(t, "list"), one, path);
                    out.add(g[0]);
                    notes.putAll(rec(g[1]));
                }
            }
            return new Object[] {out, notes};
        }
        Object[] g = inSimple(tb, s(t, "base"), text, path);
        List<Object> en = arr(get(t, "enum"));
        String trimmed = GbText.trim(text);
        if (!en.isEmpty() && !en.contains(trimmed)) {
            Map<String, Object> notes = new LinkedHashMap<>(rec(g[1]));
            notes.put(path + " answered '" + trimmed + "', which is not one of the WSDL's " + join(en, ", "), true);
            g = new Object[] {g[0], notes};
        }
        return g;
    }

    private Object[] xsdValue(String t, String text, String path) {
        Map<String, Object> notes = new LinkedHashMap<>();
        String s = GbText.trim(text);
        String bad = "soap: " + path + " answered '" + brief(text) + "', which is not an xs:" + t;
        if (INT_TYPES.containsKey(t)) {
            if (!WHOLE.matcher(s).find()) {
                throw err(bad);
            }
            GbNumber n = number(s);
            if (!n.toString().equals(plainNumber(n)) || n.toString().contains("e")) {
                notes.put(path + " is " + s + ", past what a whole number holds exactly; it was read as " + n, true);
            }
            return new Object[] {n, notes};
        }
        switch (t) {
            case "decimal" -> {
                if (!DECIMAL.matcher(s).find()) {
                    throw err(bad);
                }
                return new Object[] {number(s), notes};
            }
            case "float", "double" -> {
                if (s.equals("INF") || s.equals("+INF")) {
                    return new Object[] {GbNumber.inexact(Double.POSITIVE_INFINITY), notes};
                }
                if (s.equals("-INF")) {
                    return new Object[] {GbNumber.inexact(Double.NEGATIVE_INFINITY), notes};
                }
                if (s.equals("NaN")) {
                    return new Object[] {GbNumber.inexact(Double.NaN), notes};
                }
                if (!FLOAT.matcher(s).find()) {
                    throw err(bad);
                }
                return new Object[] {GbNumber.inexact(number(s).doubleValue()), notes};
            }
            case "boolean" -> {
                if (s.equals("true") || s.equals("1")) {
                    return new Object[] {true, notes};
                }
                if (s.equals("false") || s.equals("0")) {
                    return new Object[] {false, notes};
                }
                throw err(bad);
            }
            case "date", "dateTime", "time" -> {
                return readInstant(t, s, path, notes);
            }
            case "duration" -> {
                return readDuration(s, path, notes);
            }
            case "base64Binary" -> {
                try {
                    return new Object[] {Base64.getDecoder().decode(s.replace("\n", "").replace("\r", "").replace(" ", "")),
                        notes};
                } catch (IllegalArgumentException e) {
                    throw err(bad);
                }
            }
            case "hexBinary" -> {
                try {
                    return new Object[] {HexFormat.of().parseHex(GbText.lower(s)), notes};
                } catch (IllegalArgumentException e) {
                    throw err(bad);
                }
            }
            default -> {
                return new Object[] {text, notes};
            }
        }
    }

    private static Object[] readInstant(String t, String s, String path, Map<String, Object> notes) {
        Pattern pat = t.equals("dateTime") ? DATETIME : t.equals("time") ? TIME : DATE;
        Matcher m = pat.matcher(s);
        if (!m.find()) {
            throw err("soap: " + path + " is '" + brief(s) + "', which is not an xs:" + t);
        }
        try {
            GbDateTime v;
            if (t.equals("date")) {
                v = GbDateTime.date(LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)),
                        Integer.parseInt(m.group(3))), GbDateTime.Precision.DAY);
                return new Object[] {v, notes};
            }
            String fraction = m.group(2) == null ? "" : m.group(2);
            if (!fraction.isEmpty()) {
                notes.put(path + " has a fraction of a second (" + fraction
                        + "), which was cut: gBASIC's times stop at whole seconds", true);
            }
            if (t.equals("time")) {
                v = GbDateTime.time(LocalTime.parse(m.group(1)), GbDateTime.Precision.SECOND);
            } else {
                String zone = m.group(3) == null ? "" : m.group(3);
                if (zone.isEmpty()) {
                    notes.put(path + " is " + s + ", with no offset; it was read as UTC", true);
                }
                String g0 = m.group(1);
                int tee = g0.indexOf('T');
                String datePart = g0.substring(0, tee);
                int d2 = datePart.lastIndexOf('-');
                int d1 = datePart.lastIndexOf('-', d2 - 1);
                LocalDateTime local = LocalDateTime.of(LocalDate.of(Integer.parseInt(datePart.substring(0, d1)),
                        Integer.parseInt(datePart.substring(d1 + 1, d2)), Integer.parseInt(datePart.substring(d2 + 1))),
                        LocalTime.parse(g0.substring(tee + 1)));
                ZoneOffset offset = zone.isEmpty() || zone.equals("Z") ? ZoneOffset.UTC : ZoneOffset.of(zone);
                v = GbDateTime.utc(local.toInstant(offset));
            }
            return new Object[] {v, notes};
        } catch (DateTimeException | NumberFormatException e) {
            throw err("soap: " + path + " is '" + s + "', which is not an xs:" + t + " (" + e.getMessage() + ")");
        }
    }

    private static Object[] readDuration(String s, String path, Map<String, Object> notes) {
        Matcher m = ISO_DURATION.matcher(s);
        if (!m.find()) {
            throw err("soap: " + path + " is '" + brief(s) + "', which is not an xs:duration");
        }
        int sign = m.group(1) != null ? -1 : 1;
        int[] c = new int[7];
        try {
            for (int i = 0; i < 7; i++) {
                String g = m.group(i + 2);
                c[i] = g == null ? 0 : sign * Integer.parseInt(g);
            }
        } catch (NumberFormatException e) {
            throw err("soap: " + path + " is '" + brief(s) + "', which is past what a duration holds");
        }
        if (m.group(9) != null && !m.group(9).isEmpty()) {
            notes.put(path + " has a fraction of a second (" + m.group(9)
                    + "), which was cut: gBASIC's durations count whole seconds", true);
        }
        return new Object[] {new GbDuration(c[0], c[1], c[2], c[3], c[4], c[5], c[6]), notes};
    }

    // ---- increment 3: WS-Security ----

    private static String wssProfile(String what) {
        return switch (what) {
            case "text" -> "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordText";
            case "digest" -> "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-username-token-profile-1.0#PasswordDigest";
            case "base64" -> "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-soap-message-security-1.0#Base64Binary";
            default -> "http://docs.oasis-open.org/wss/2004/01/oasis-200401-wss-x509-token-profile-1.0#X509v3";
        };
    }

    private static Map<String, Object> security(Object v) {
        if (absent(v)) {
            return new LinkedHashMap<>();
        }
        if (!isRec(v)) {
            throw err("soap: security is a record, such as { username: \"u\", password: \"p\" }");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        for (String k : keys(v)) {
            Object x = get(v, k);
            switch (k) {
                case "username", "password" -> {
                    if (!(x instanceof String t) || t.isEmpty()) {
                        throw err("soap: security's " + k + " is text, not empty");
                    }
                    out.put(k, x);
                }
                case "password_type" -> {
                    if (!"text".equals(x) && !"digest".equals(x)) {
                        throw err("soap: security's password_type is \"text\" or \"digest\", not " + str(x));
                    }
                    out.put(k, x);
                }
                case "timestamp" -> {
                    if (!isNum(x) || cmp(num(x), n(1)) == -1 || cmp(num(x), floor(num(x))) != 0) {
                        throw err("soap: security's timestamp is the whole seconds a message is good for, from 1");
                    }
                    out.put(k, num(x));
                }
                case "sign" -> out.put("sign", signOptions(x));
                case "verify" -> out.put("verify", certificate(x, "security's verify"));
                case "fixed_nonce", "fixed_created" -> out.put(k, x);
                default -> throw err("soap: security has no field '" + k
                        + "' (its fields are: username, password, password_type, timestamp, sign, verify)");
            }
        }
        if (out.containsKey("username") != out.containsKey("password")) {
            boolean u = out.containsKey("username");
            throw err("soap: security gives a " + (u ? "username" : "password") + " without a " + (u ? "password" : "username"));
        }
        if (out.containsKey("password_type") && !out.containsKey("password")) {
            throw err("soap: security's password_type is given with no password");
        }
        return out;
    }

    private static X509Certificate certificate(Object x, String what) {
        X509Certificate cert;
        try {
            byte[] data = x instanceof byte[] b ? b : str(x).getBytes(StandardCharsets.UTF_8);
            cert = (X509Certificate) CertificateFactory.getInstance("X.509")
                    .generateCertificate(new ByteArrayInputStream(data));
        } catch (GeneralSecurityException | ClassCastException e) {
            throw new GbError("soap: " + what + " is not an X.509 certificate (PEM text or DER): " + e.getMessage(), e);
        }
        if (!(cert.getPublicKey() instanceof RSAPublicKey)) {
            throw err("soap: " + what + "'s certificate has a " + cert.getPublicKey().getAlgorithm().toLowerCase(Locale.ROOT)
                    + " key; WS-Security here signs and checks RSA");
        }
        return cert;
    }

    private static Map<String, Object> signOptions(Object x) {
        if (!isRec(x)) {
            throw err("soap: security's sign is a record: { key, certificate, digest }");
        }
        Object key = UNKNOWN;
        Object certificate = UNKNOWN;
        String digest = "sha256";
        for (String k : keys(x)) {
            Object v = get(x, k);
            switch (k) {
                case "key" -> key = v;
                case "certificate" -> certificate = v;
                case "digest" -> {
                    if ("sha1".equals(v)) {
                        throw err("soap: security's sign digest sha1 is refused: SHA-1 signatures are forgeable (sha256 or sha512)");
                    }
                    if (!"sha256".equals(v) && !"sha512".equals(v)) {
                        throw err("soap: security's sign digest is \"sha256\" or \"sha512\", not " + str(v));
                    }
                    digest = (String) v;
                }
                default -> throw err("soap: security's sign has no field '" + k + "' (its fields are: key, certificate, digest)");
            }
        }
        if (unk(key) || unk(certificate)) {
            throw err("soap: security's sign needs both its key and its certificate");
        }
        if (key instanceof String pem) {
            key = rsaFromPem(pem);
        }
        if (!(key instanceof RSAPrivateKey priv)) {
            throw err("soap: security's sign key is an RSA private key, as rsa_from_pem reads one");
        }
        X509Certificate cert = certificate(certificate, "security's sign certificate");
        RSAPublicKey pub = (RSAPublicKey) cert.getPublicKey();
        boolean exponentDiffers = priv instanceof RSAPrivateCrtKey crt && !crt.getPublicExponent().equals(pub.getPublicExponent());
        if (!pub.getModulus().equals(priv.getModulus()) || exponentDiffers) {
            throw err("soap: security's sign key and certificate do not belong together (the certificate is for another key)");
        }
        return record("key", priv, "certificate", cert, "digest", digest);
    }

    /** rsa_from_pem: an unencrypted RSA private key, PKCS#8 ("PRIVATE KEY") or PKCS#1 ("RSA PRIVATE KEY"). */
    public static RSAPrivateKey rsaFromPem(String pem) {
        Matcher m = Pattern.compile("-----BEGIN (RSA )?PRIVATE KEY-----([A-Za-z0-9+/=\\s]+)-----END (RSA )?PRIVATE KEY-----")
                .matcher(pem);
        if (!m.find()) {
            throw err("rsa_from_pem: the text is not an unencrypted RSA private key in PEM");
        }
        try {
            byte[] der = Base64.getMimeDecoder().decode(m.group(2));
            if (m.group(1) != null) {
                der = pkcs8(der);
            }
            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
        } catch (GeneralSecurityException | IllegalArgumentException | ClassCastException e) {
            throw new GbError("rsa_from_pem: the key cannot be read: " + e.getMessage(), e);
        }
    }

    private static byte[] pkcs8(byte[] pkcs1) {
        byte[] version = {0x02, 0x01, 0x00};
        byte[] algorithm = {0x30, 0x0d, 0x06, 0x09, 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7, 0x0d, 0x01, 0x01,
            0x01, 0x05, 0x00};
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.writeBytes(version);
        body.writeBytes(algorithm);
        body.writeBytes(der(0x04, pkcs1));
        return der(0x30, body.toByteArray());
    }

    private static byte[] der(int tag, byte[] content) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(tag);
        int len = content.length;
        if (len < 0x80) {
            out.write(len);
        } else {
            int bytes = len > 0xffffff ? 4 : len > 0xffff ? 3 : len > 0xff ? 2 : 1;
            out.write(0x80 | bytes);
            for (int i = bytes - 1; i >= 0; i--) {
                out.write((len >>> (8 * i)) & 0xff);
            }
        }
        out.writeBytes(content);
        return out.toByteArray();
    }

    private String securedEnvelope(Map<String, Object> c, String body, List<Object> blocks) {
        Map<String, Object> sec = rec(c.get("security"));
        boolean signing = sec.containsKey("sign");
        GbDateTime when = (GbDateTime) def(get(sec, "fixed_created"), now(clock));
        String created = instantText("dateTime", when, "the time");
        StringBuilder inner = new StringBuilder();
        GbNumber ttl = num(def(get(sec, "timestamp"), n(signing ? 300 : 0)));
        boolean stamped = cmp(ttl, n(0)) == 1;
        if (stamped) {
            GbDateTime expires = when.plus(new GbDuration(0, 0, 0, 0, 0, 0, ttl.exactValue().intValueExact()));
            inner.append("<wsu:Timestamp wsu:Id=\"TS-1\"><wsu:Created>").append(created).append("</wsu:Created><wsu:Expires>")
                    .append(instantText("dateTime", expires, "the time")).append("</wsu:Expires></wsu:Timestamp>");
        }
        Map<String, Object> sign = signing ? rec(sec.get("sign")) : null;
        if (signing) {
            inner.append("<wsse:BinarySecurityToken EncodingType=\"").append(wssProfile("base64")).append("\" ValueType=\"")
                    .append(wssProfile("x509")).append("\" wsu:Id=\"X509-1\">")
                    .append(Base64.getEncoder().encodeToString(der((X509Certificate) sign.get("certificate"))))
                    .append("</wsse:BinarySecurityToken>");
        }
        if (sec.containsKey("username")) {
            inner.append(usernameToken(sec, created));
        }
        String must = "1.2".equals(c.get("version")) ? "true" : "1";
        String head = "<wsse:Security xmlns:wsse=\"" + WSSE + "\" xmlns:wsu=\"" + WSU + "\" soap:mustUnderstand=\"" + must + "\">";
        if (!signing) {
            return putTogether(c, head + inner + "</wsse:Security>", blocks, "<soap:Body>", body);
        }
        String openBody = "<soap:Body xmlns:wsu=\"" + WSU + "\" wsu:Id=\"id-Body\">";
        String doc = putTogether(c, head + inner + "</wsse:Security>", blocks, openBody, body);
        String idattr = "{" + WSU + "}Id";
        List<String> refs = new ArrayList<>(List.of("id-Body"));
        if (stamped) {
            refs.add("TS-1");
        }
        String d = s(sign, "digest");
        String digestUri = "http://www.w3.org/2001/04/xmlenc#" + d;
        StringBuilder si = new StringBuilder("<ds:SignedInfo><ds:CanonicalizationMethod Algorithm=\"" + EXC_C14N + "\"/>"
                + "<ds:SignatureMethod Algorithm=\"http://www.w3.org/2001/04/xmldsig-more#rsa-" + d + "\"/>");
        for (String id : refs) {
            String canon = GbSoapXml.canonicalize(doc, record("id", id, "id_attribute", idattr));
            si.append("<ds:Reference URI=\"#").append(id).append("\"><ds:Transforms><ds:Transform Algorithm=\"").append(EXC_C14N)
                    .append("\"/></ds:Transforms><ds:DigestMethod Algorithm=\"").append(digestUri)
                    .append("\"/><ds:DigestValue>").append(Base64.getEncoder().encodeToString(digest(d, utf8(canon))))
                    .append("</ds:DigestValue></ds:Reference>");
        }
        si.append("</ds:SignedInfo>");
        String sig = "<ds:Signature xmlns:ds=\"" + DS + "\" Id=\"SIG-1\">" + si
                + "<ds:SignatureValue>@@SIGNATURE@@</ds:SignatureValue>"
                + "<ds:KeyInfo><wsse:SecurityTokenReference><wsse:Reference URI=\"#X509-1\" ValueType=\"" + wssProfile("x509")
                + "\"/></wsse:SecurityTokenReference></ds:KeyInfo></ds:Signature>";
        doc = putTogether(c, head + inner + sig + "</wsse:Security>", blocks, openBody, body);
        String signed = GbSoapXml.canonicalize(doc, record("element", "SignedInfo", "namespace", DS));
        return doc.replace("@@SIGNATURE@@", Base64.getEncoder().encodeToString(rsaSign((RSAPrivateKey) sign.get("key"),
                utf8(signed), d)));
    }

    private static byte[] der(X509Certificate cert) {
        try {
            return cert.getEncoded();
        } catch (GeneralSecurityException e) {
            throw new GbError("soap: the certificate cannot be encoded: " + e.getMessage(), e);
        }
    }

    private static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] digest(String d, byte[] data) {
        String alg = switch (d) {
            case "sha512" -> "SHA-512";
            case "sha1" -> "SHA-1";
            default -> "SHA-256";
        };
        try {
            return MessageDigest.getInstance(alg).digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new GbError("soap: no " + alg + " in this JDK", e);
        }
    }

    private static String signatureAlgorithm(String hash) {
        return switch (hash) {
            case "sha512" -> "SHA512withRSA";
            case "sha1" -> "SHA1withRSA";
            default -> "SHA256withRSA";
        };
    }

    private static byte[] rsaSign(RSAPrivateKey key, byte[] data, String hash) {
        try {
            Signature s = Signature.getInstance(signatureAlgorithm(hash));
            s.initSign(key);
            s.update(data);
            return s.sign();
        } catch (GeneralSecurityException e) {
            throw new GbError("rsa_sign: " + e.getMessage(), e);
        }
    }

    private static boolean rsaVerify(RSAPublicKey key, byte[] data, byte[] signature, String hash) {
        try {
            Signature s = Signature.getInstance(signatureAlgorithm(hash));
            s.initVerify(key);
            s.update(data);
            return s.verify(signature);
        } catch (GeneralSecurityException e) {
            return false;
        }
    }

    private static String putTogether(Map<String, Object> c, String security, List<Object> blocks, String openBody,
                                      String body) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><soap:Envelope xmlns:soap=\"" + versionNs(s(c, "version")) + "\">"
                + "<soap:Header>" + security + join(blocks, "") + "</soap:Header>" + openBody + body
                + "</soap:Body></soap:Envelope>";
    }

    private String usernameToken(Map<String, Object> sec, String created) {
        String t = "<wsse:UsernameToken><wsse:Username>" + escape(sec.get("username")) + "</wsse:Username>";
        if (def(get(sec, "password_type"), "text").equals("text")) {
            return t + "<wsse:Password Type=\"" + wssProfile("text") + "\">" + escape(sec.get("password"))
                    + "</wsse:Password></wsse:UsernameToken>";
        }
        byte[] nonce;
        if (!absent(get(sec, "fixed_nonce"))) {
            nonce = bytes(sec.get("fixed_nonce"));
        } else {
            nonce = new byte[16];
            random.nextBytes(nonce);
        }
        ByteArrayOutputStream joined = new ByteArrayOutputStream();
        joined.writeBytes(nonce);
        joined.writeBytes(utf8(created));
        joined.writeBytes(utf8(s(sec, "password")));
        String d = Base64.getEncoder().encodeToString(digest("sha1", joined.toByteArray()));
        return t + "<wsse:Password Type=\"" + wssProfile("digest") + "\">" + d + "</wsse:Password>"
                + "<wsse:Nonce EncodingType=\"" + wssProfile("base64") + "\">" + Base64.getEncoder().encodeToString(nonce)
                + "</wsse:Nonce><wsu:Created>" + created + "</wsu:Created></wsse:UsernameToken>";
    }

    private static void refuseAnswer(Map<String, Object> c, String why) {
        throw err("soap: the answer from " + c.get("endpoint") + " " + why);
    }

    private void verifyAnswer(Map<String, Object> c, String text, Map<String, Object> doc, Map<String, Object> body) {
        X509Certificate pinned = (X509Certificate) rec(c.get("security")).get("verify");
        if (holds(doc, "http://www.w3.org/2001/04/xmlenc#", "EncryptedData")) {
            refuseAnswer(c, "is encrypted (xenc:EncryptedData), which is not read");
        }
        Map<String, Object> header = child(doc, "Header", nsOf(doc));
        Map<String, Object> sec = child(header, "Security", WSSE);
        if (sec == null) {
            refuseAnswer(c, "is not signed (it has no wsse:Security header), and security's verify asks that it be");
        }
        List<Object> sigs = kids(sec, DS, "Signature");
        if (sigs.isEmpty()) {
            refuseAnswer(c, "is not signed (its wsse:Security has no ds:Signature), and security's verify asks that it be");
        }
        if (sigs.size() > 1) {
            refuseAnswer(c, "carries " + sigs.size() + " signatures in its wsse:Security, which is not read");
        }
        for (Object t : kids(sec, WSSE, "BinarySecurityToken")) {
            if (!Arrays.equals(base64Decode(GbText.trim(textOf(t))), der(pinned))) {
                refuseAnswer(c, "is signed with another certificate than the one security's verify pins");
            }
        }
        Map<String, Object> si = child(sigs.get(0), "SignedInfo", DS);
        if (si == null) {
            refuseAnswer(c, "has a ds:Signature with no ds:SignedInfo");
        }
        String cm = alg(child(si, "CanonicalizationMethod", DS));
        if (!cm.equals(EXC_C14N)) {
            refuseAnswer(c, "is signed after the canonicalization " + cm + ", and only Exclusive C14N 1.0 is read");
        }
        String sm = alg(child(si, "SignatureMethod", DS));
        String hash = hashOf(sm, "http://www.w3.org/2000/09/xmldsig#rsa-sha1", "http://www.w3.org/2001/04/xmldsig-more#rsa-");
        if (hash.isEmpty()) {
            refuseAnswer(c, "is signed by " + sm + ", and RSA with SHA-1, -256 or -512 is read");
        }
        List<String> signedIds = new ArrayList<>();
        for (Object r : kids(si, DS, "Reference")) {
            String uri = attr(r, "URI", "");
            if (!uri.startsWith("#")) {
                refuseAnswer(c, "has a signed reference '" + uri + "' that is not to an element of the message");
            }
            for (Object tr : kids(child(r, "Transforms", DS), DS, "Transform")) {
                if (!attr(tr, "Algorithm", "").equals(EXC_C14N)) {
                    refuseAnswer(c, "has a signed reference transformed by " + attr(tr, "Algorithm", "")
                            + ", and only Exclusive C14N 1.0 is read");
                }
            }
            String dm = alg(child(r, "DigestMethod", DS));
            String dh = hashOf(dm, "http://www.w3.org/2000/09/xmldsig#sha1", "http://www.w3.org/2001/04/xmlenc#");
            if (dh.isEmpty()) {
                refuseAnswer(c, "has a reference digested by " + dm + ", and SHA-1, -256 or -512 is read");
            }
            String id = GbText.mid(uri, 1);
            String canon = canonById(c, text, id);
            String value = GbText.trim(textOf(child(r, "DigestValue", DS)));
            if (!Base64.getEncoder().encodeToString(digest(dh, utf8(canon))).equals(value)) {
                refuseAnswer(c, "was changed after it was signed: the element '" + id + "' is not what was signed");
            }
            signedIds.add(id);
        }
        String bodyId = "";
        for (String a : keys(attrs(body))) {
            if (a.equals("Id") || a.endsWith(":Id")) {
                bodyId = (String) attrs(body).get(a);
            }
        }
        if (bodyId.isEmpty() || !signedIds.contains(bodyId)) {
            refuseAnswer(c, "has a signature that does not cover its Body, so the Body is not what was signed");
        }
        String signed = GbSoapXml.canonicalize(text, record("element", "SignedInfo", "namespace", DS));
        byte[] value = base64Decode(GbText.trim(textOf(child(sigs.get(0), "SignatureValue", DS))).replace("\n", "")
                .replace("\r", ""));
        if (!rsaVerify((RSAPublicKey) pinned.getPublicKey(), utf8(signed), value, hash)) {
            refuseAnswer(c, "has a signature that does not verify with the certificate security's verify pins");
        }
        Map<String, Object> ts = child(sec, "Timestamp", WSU);
        if (ts != null) {
            Map<String, Object> ex = child(ts, "Expires", WSU);
            if (ex != null) {
                String expires = GbText.trim(textOf(ex));
                GbDateTime when = (GbDateTime) readInstant("dateTime", expires, "the answer's Timestamp",
                        new LinkedHashMap<>())[0];
                if (when.value().isBefore(now(clock).value())) {
                    refuseAnswer(c, "expired at " + expires + " (its wsu:Timestamp)");
                }
            }
        }
    }

    private static byte[] base64Decode(String s) {
        try {
            return Base64.getDecoder().decode(s);
        } catch (IllegalArgumentException e) {
            throw new GbError("base64_decode: the text is not Base64: " + e.getMessage(), e);
        }
    }

    private static String alg(Map<String, Object> node) {
        return node == null ? "" : attr(node, "Algorithm", "");
    }

    private static String hashOf(String uri, String sha1Uri, String prefix) {
        if (uri.equals(sha1Uri)) {
            return "sha1";
        }
        if (uri.equals(prefix + "sha256")) {
            return "sha256";
        }
        if (uri.equals(prefix + "sha512")) {
            return "sha512";
        }
        return "";
    }

    private static String canonById(Map<String, Object> c, String text, String id) {
        String first;
        try {
            return GbSoapXml.canonicalize(text, record("id", id, "id_attribute", "{" + WSU + "}Id"));
        } catch (GbError e) {
            first = e.getMessage();
        }
        try {
            return GbSoapXml.canonicalize(text, record("id", id, "id_attribute", "Id"));
        } catch (GbError e) {
            refuseAnswer(c, "has a signed reference to '" + id + "' that cannot be read: " + first);
            return "";
        }
    }

    private static boolean holds(Object node, String ns, String name) {
        for (Object k : children(node)) {
            if (isRec(k)) {
                String kns = nsOf(k) == null ? "" : nsOf(k);
                if (name.equals(nameOf(k)) && kns.equals(ns)) {
                    return true;
                }
                if (holds(k, ns, name)) {
                    return true;
                }
            }
        }
        return false;
    }
}
