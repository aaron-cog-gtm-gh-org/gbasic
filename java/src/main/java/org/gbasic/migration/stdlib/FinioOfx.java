package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbOps;

import org.gbasic.migration.runtime.Money;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.gbasic.migration.stdlib.Finio.Raw;

public final class FinioOfx {
    private static final Pattern DECIMAL = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)");
    private static final Map<String, String> KINDS = Map.of(
            "SONRS", "signon", "STMTRS", "statement", "CCSTMTRS", "statement",
            "STMTTRN", "transaction", "LEDGERBAL", "balance", "AVAILBAL", "balance",
            "BANKACCTFROM", "account", "CCACCTFROM", "account", "STATUS", "status",
            "BANKTRANLIST", "transaction_list");

    private FinioOfx() {}

    public static List<String> dialects() { return List.of("sgml", "xml"); }

    public static List<String> revisions() { return List.of("102", "200", "203", "211"); }

    public static Map<String, Object> recognise(Raw source) {
        byte[] bytes = source.bytes();
        if (bytes.length == 0) return record("classification", "unknown", "reasons", List.of("the source is empty"));
        int pi = find(bytes, "<?OFX", 0);
        boolean root = find(bytes, "<OFX>", 0) >= 0;
        if (pi >= 0) {
            String version = attribute(bytes, pi, "VERSION=");
            String reason = "an <?OFX?> processing instruction declares version " + version;
            return root ? record("classification", "exact", "revision", version, "dialect", "xml", "reasons", List.of(reason))
                    : record("classification", "possible", "dialect", "xml",
                            "reasons", List.of(reason, "but there is no <OFX> element"));
        }
        if (find(bytes, "OFXHEADER:", 0) < 0) {
            return record("classification", "unknown",
                    "reasons", List.of("no <?OFX?> processing instruction and no OFXHEADER: line"));
        }
        String version = header(bytes, "VERSION:");
        String data = header(bytes, "DATA:");
        String reason = "an OFXHEADER: block declares version " + version + " and data " + data;
        if (!root) return record("classification", "possible", "dialect", "sgml",
                "reasons", List.of(reason, "but there is no <OFX> element"));
        if (!data.equals("OFXSGML")) return record("classification", "strong", "revision", version, "dialect", "sgml",
                "reasons", List.of(reason, "and DATA is not OFXSGML, which 1.x declares"));
        return record("classification", "exact", "revision", version, "dialect", "sgml", "reasons", List.of(reason));
    }

    private static String header(byte[] bytes, String key) {
        int at = find(bytes, key, 0);
        if (at < 0) return "";
        int start = at + key.length(), end = start;
        while (end < bytes.length && bytes[end] != '\n' && bytes[end] != '\r') end++;
        return trim(bytes, start, end);
    }

    private static String attribute(byte[] bytes, int from, String key) {
        int at = find(bytes, key, from);
        if (at < 0) return "";
        int start = at + key.length();
        if (start < bytes.length && bytes[start] == '"') start++;
        int end = start;
        while (end < bytes.length && bytes[end] != '"' && bytes[end] != ' ' && bytes[end] != '?') end++;
        return text(bytes, start, end);
    }

    public static List<Map<String, Object>> scan(Raw source) {
        byte[] bytes = source.bytes();
        var events = new ArrayList<Map<String, Object>>();
        var stack = new ArrayList<String>();
        var seen = new HashMap<String, Integer>();
        for (int at = 0; at < bytes.length;) {
            int lt = find(bytes, (byte) '<', at);
            if (lt < 0) break;
            int gt = find(bytes, (byte) '>', lt);
            if (gt < 0) break;
            at = gt + 1;
            byte head = bytes[lt + 1];
            if (head == '?' || head == '!') continue;
            if (head == '/') {
                String name = trim(bytes, lt + 2, gt);
                if (!stack.isEmpty() && stack.get(stack.size() - 1).equals(name)) {
                    events.add(record("kind", "close", "name", name, "path", String.join("/", stack), "at", lt));
                    stack.remove(stack.size() - 1);
                }
                continue;
            }
            String name = trim(bytes, lt + 1, gt);
            int next = find(bytes, (byte) '<', at);
            int end = next < 0 ? bytes.length : next;
            String value = trim(bytes, at, end);
            String path = String.join("/", stack) + "/" + name;
            int occurrence = seen.merge(path, 1, Integer::sum) - 1;
            int close = value.isEmpty() ? find(bytes, "</" + name + ">", end) : -1;
            if (!value.isEmpty() || close < 0 || close == next) {
                events.add(record("kind", "leaf", "name", name, "path", path, "occurrence", occurrence,
                        "value", value, "raw", new Raw(Arrays.copyOfRange(bytes, at, end)), "at", lt));
            } else {
                events.add(record("kind", "open", "name", name, "path", path, "occurrence", occurrence, "at", lt));
                stack.add(name);
            }
        }
        return events;
    }

    private record Collector(String name, Object path, Object occurrence, Map<String, Object> fields, int firstChild) {}

    public static Map<String, Object> readSource(Finio.Source source, Object revision) {
        var records = new ArrayList<Map<String, Object>>();
        var collectors = new ArrayList<Collector>();
        String currency = "";
        for (var event : scan(source.text())) {
            String name = (String) event.get("name");
            switch ((String) event.get("kind")) {
                case "open" -> {
                    if (KINDS.containsKey(name)) collectors.add(new Collector(name, event.get("path"),
                            event.get("occurrence"), new LinkedHashMap<>(), records.size()));
                }
                case "leaf" -> {
                    if (name.equals("CURDEF")) currency = (String) event.get("value");
                    if (!collectors.isEmpty()) collectors.get(collectors.size() - 1).fields().put(name, leaf(event, currency));
                }
                case "close" -> {
                    if (collectors.isEmpty()) continue;
                    int last = collectors.size() - 1;
                    var c = collectors.get(last);
                    if (c.name().equals(name)) {
                        collectors.remove(last);
                        records.add(record("index", records.size(), "kind", KINDS.get(name), "element", name,
                                "path", c.path(), "occurrence", c.occurrence(), "fields", c.fields(), "first_child", c.firstChild()));
                    }
                }
            }
        }
        return record("records", records, "entities", entities(records), "loss", List.of());
    }

    private static Map<String, Object> leaf(Map<String, Object> event, String currency) {
        var loc = Finio.location("xml", record("path", event.get("path"), "occurrence", event.get("occurrence")));
        String value = (String) event.get("value");
        Object raw = event.get("raw");
        if (!event.get("name").equals("TRNAMT") && !event.get("name").equals("BALAMT")) {
            return record("status", "ok", "value", value, "raw", raw, "location", loc);
        }
        if (value.isEmpty()) return record("status", "unknown", "value", UNKNOWN, "raw", raw, "location", loc, "currency", UNKNOWN);
        if (!DECIMAL.matcher(value).matches()) {
            return invalid(raw, loc, UNKNOWN, "'" + value + "' is not a signed decimal amount");
        }
        if (currency.isEmpty()) return invalid(raw, loc, UNKNOWN, "the statement declares no CURDEF, so this is a number in no currency");
        Money amount;
        try {
            amount = Money.of(currency, value);
        } catch (IllegalArgumentException | ArithmeticException refused) {
            return invalid(raw, loc, currency, "'" + currency + "' is not a currency this build knows");
        }
        return record("status", "ok", "value", amount, "raw", raw, "location", loc, "currency", currency);
    }

    private static Map<String, Object> invalid(Object raw, Map<String, Object> loc, Object currency, String why) {
        return record("status", "invalid", "value", UNKNOWN, "raw", raw, "location", loc, "currency", currency, "why", why);
    }

    private static Map<String, Object> entities(List<Map<String, Object>> records) {
        Object signon = UNKNOWN;
        var statements = new ArrayList<Map<String, Object>>();
        for (int i = 0; i < records.size(); i++) {
            var row = records.get(i);
            if (row.get("kind").equals("signon")) signon = i;
            if (!row.get("kind").equals("statement")) continue;
            var transactions = new ArrayList<Integer>();
            var balances = new ArrayList<Integer>();
            Object account = UNKNOWN, status = UNKNOWN, period = UNKNOWN;
            for (int j = (int) row.get("first_child"); j < i; j++) {
                switch ((String) records.get(j).get("kind")) {
                    case "transaction" -> transactions.add(j);
                    case "balance" -> balances.add(j);
                    case "account" -> account = j;
                    case "transaction_list" -> period = j;
                    case "status" -> { if (status == UNKNOWN) status = j; }
                }
            }
            statements.add(record("statement", i, "transactions", transactions, "balances", balances,
                    "account", account, "status", status, "period", period));
        }
        return record("signon", signon, "statements", statements);
    }

    public static List<Map<String, Object>> validateDoc(Finio.Document doc) {
        return validateDoc((Object) doc);
    }

    public static List<Map<String, Object>> validateDoc(Object doc) {
        var issues = new ArrayList<Map<String, Object>>();
        Object recs = Finio.documentField(doc, "records", ofxSite(519, 15), ofxSite(519, 5));
        var records = GbOps.iterable(recs, ofxSite(520, 5));
        for (Object record : records) {
            Object kind = GbOps.field(record, "kind", ofxSite(521, 14), ofxSite(521, 19));
            if (!GbOps.condition(GbOps.compare(GbOps.Comparison.EQ, kind, "status", ofxSite(521, 19)), ofxSite(521, 9))) continue;
            var row = map(record);
            Object fieldsValue = GbOps.field(record, "fields", ofxSite(522, 18), ofxSite(522, 13));
            if (!(fieldsValue instanceof Map<?, ?>)) throw ofxSite(523, 13).error(1003, "has: first argument must be a record");
            var fields = map(fieldsValue);
            if (!fields.containsKey("CODE")) {
                issues.add(issue("status_missing_code", row.get("index"), "a STATUS aggregate carries no CODE"));
                continue;
            }
            var code = map(fields.get("CODE"));
            String value = (String) code.get("value");
            if (!value.equals("0")) {
                String suffix = fields.containsKey("MESSAGE") ? " -- " + map(fields.get("MESSAGE")).get("value") : "";
                issues.add(record("code", "status_not_ok", "severity", "error", "record", row.get("index"), "concept", "CODE",
                        "message", "the response at " + Finio.describeLocation(map(code.get("location"))) + " carries status code "
                                + value + ", not 0" + suffix, "found", value, "expected", "0"));
            }
        }

        Object ent = Finio.documentField(doc, "entities", ofxSite(553, 24), ofxSite(553, 5));
        Object stmts = GbOps.field(ent, "statements", ofxSite(553, 32), ofxSite(553, 5));
        var statements = GbOps.iterable(stmts, ofxSite(553, 5));
        var attached = new HashSet<>();
        for (Object statement : statements) {
            Object txs = GbOps.field(statement, "transactions", ofxSite(554, 27), ofxSite(554, 9));
            attached.addAll(GbOps.iterable(txs, ofxSite(554, 9)));
        }
        int orphans = 0;
        Object first = UNKNOWN;
        for (var value : records) {
            var row = map(value);
            if (row.get("kind").equals("transaction") && !attached.contains(row.get("index"))) {
                if (orphans++ == 0) first = row.get("index");
            }
        }
        if (orphans > 0) {
            issues.add(record("code", "unmodelled_statement", "severity", "error", "record", first,
                    "message", orphans + " transaction(s) sit inside a statement kind this adapter does not interpret"
                            + " -- their amounts are in no statement, and a reader taking this file as a bank statement"
                            + " sees an account with no activity", "found", Integer.toString(orphans)));
        }
        for (var value : statements) {
            var statement = map(value);
            var seen = new HashSet<String>();
            for (Object index : (List<?>) statement.get("transactions")) {
                Object rec = GbOps.index(recs, index, ofxSite(581, 21));
                Object fieldsValue = GbOps.field(rec, "fields", ofxSite(581, 26), ofxSite(581, 13));
                if (!(fieldsValue instanceof Map<?, ?>)) throw ofxSite(582, 13).error(1003, "has: first argument must be a record");
                var fields = map(fieldsValue);
                int i = (int) GbOps.number(index).doubleValue();
                if (fields.containsKey("FITID")) {
                    var fitid = map(fields.get("FITID"));
                    String id = (String) fitid.get("value");
                    if (!seen.add(id)) issues.add(record("code", "duplicate_fitid", "severity", "error", "record", i,
                            "concept", "FITID", "message", "FITID '" + id + "' appears more than once in this statement ("
                                    + Finio.describeLocation(map(fitid.get("location")))
                                    + "). A consumer deduplicating on it will drop one of them.", "found", id));
                } else {
                    issues.add(issue("missing_fitid", i, "the transaction at " + i
                            + " carries no FITID, so a consumer cannot tell it from one it has already imported"));
                }
                if (!fields.containsKey("TRNAMT")) {
                    issues.add(issue("missing_amount", i, "a transaction carries no TRNAMT"));
                } else {
                    var amount = map(fields.get("TRNAMT"));
                    if (!amount.get("status").equals("ok")) {
                        String raw = amount.get("raw").toString();
                        issues.add(record("code", "amount_not_decimal", "severity", "error", "record", i, "concept", "TRNAMT",
                                "message", "'" + raw + "' is not a usable amount: " + amount.getOrDefault("why", "the field is absent or empty"),
                                "found", raw));
                    }
                }
                if (statement.get("period") != UNKNOWN && fields.containsKey("DTPOSTED")) {
                    var period = map(map(records.get((int) statement.get("period"))).get("fields"));
                    if (period.containsKey("DTSTART") && period.containsKey("DTEND")) {
                        byte[] posted = date8(fields.get("DTPOSTED")), start = date8(period.get("DTSTART")), end = date8(period.get("DTEND"));
                        if (posted.length == 8 && start.length == 8 && end.length == 8
                                && (Arrays.compareUnsigned(posted, start) < 0 || Arrays.compareUnsigned(posted, end) > 0)) {
                            String date = text(posted, 0, 8);
                            issues.add(record("code", "posted_outside_period", "severity", "warning", "record", i, "concept", "DTPOSTED",
                                    "message", "a transaction posted " + date + " sits outside the list's declared period "
                                            + text(start, 0, 8) + ".." + text(end, 0, 8), "found", date));
                        }
                    }
                }
            }
        }
        return issues;
    }

    private static Map<String, Object> issue(String code, Object index, String message) {
        return record("code", code, "severity", "error", "record", index, "message", message);
    }

    private static byte[] date8(Object field) {
        byte[] bytes = ((Raw) map(field).get("raw")).bytes();
        int start = 0, end = bytes.length;
        while (start < end && whitespace(bytes[start])) start++;
        while (end > start && whitespace(bytes[end - 1])) end--;
        return Arrays.copyOfRange(bytes, start, Math.min(end, start + 8));
    }

    public static Map<String, Object> writeDoc(Finio.Document doc) {
        return writeDoc((Object) doc);
    }

    public static Map<String, Object> writeDoc(Object doc) {
        return record("text", Finio.documentSourceText(doc, ofxSite(691, 23), ofxSite(691, 30), ofxSite(691, 5)),
                "loss", List.of());
    }

    public static Map<String, Object> registryEntry() {
        return record(
            "id", "ofx",
            "name", "OFX (Open Financial Exchange)",
            "family", "account aggregation",
            "domain", "consumer and small-business statement download and bank aggregation",
            "authority", "Financial Data Exchange (FDX), which took over the OFX consortium's specification in 2019",
            "description", "A tagged document carrying a signon response and one or more statement responses, each with an account, a transaction list bounded by a declared period, and ledger and available balances. SGML-like in 1.x and XML in 2.x.",
            "representation", "tagged document; SGML-like in 1.x with no closing tag on a leaf, XML in 2.x",
            "transport", "HTTP request/response, or a downloaded file",
            "known_revisions", List.of("102", "103", "151", "160", "200", "202", "203", "211"),
            "specification_sources", List.of(
                record(
                    "source_type", "specification",
                    "source_url_or_reference", "OFX 2.2 specification (https://financialdataexchange.org/wp-content/uploads/2025/12/OFX-2.2.pdf) and the OFX downloads page (https://ofxorg.ocg-prod.a.intuit.com/downloads.html)",
                    "date_retrieved", "2026-09-15",
                    "note", "A ROYALTY-FREE, WORLDWIDE, PERPETUAL LICENCE is granted to any party to use the specification to make, use and sell products -- Axiom 12 answered in writing rather than inferred, and the only format in this registry that does so. The download PAGES were seen; the PDF was not retrieved."),
                record(
                    "source_type", "public_sample",
                    "source_url_or_reference", "https://github.com/jseutter/ofxparse tests/fixtures -- files published by real financial institutions",
                    "date_retrieved", "2026-09-15",
                    "note", "MIT-licensed corpus carrying BOTH DIALECTS and real bank output (ANZ, Suncorp, Fidelity and others). Read BEFORE this adapter was written, which is why one reader serves both dialects rather than one being retrofitted.")),
            "acquisition_class", "OPEN",
            "spec_public", true,
            "spec_acquisition_method", "Free download; the specification carries an explicit royalty-free implementation licence.",
            "implementation_allowed", true,
            "spec_redistribution_allowed", false,
            "sample_redistribution_allowed", false,
            "state", "researched",
            "recognition_status", "implemented",
            "read_status", "implemented",
            "write_status", "the retained source is re-emitted; this adapter does not originate a statement",
            "validation_status", "implemented",
            "test_vectors", List.of(
                record(
                    "name", "tests/finio/foreign_ofx/*.ofx",
                    "source_url_or_reference", "https://github.com/jseutter/ofxparse tests/fixtures",
                    "date_retrieved", "2026-09-15",
                    "licence", "MIT, Copyright Jerry Seutter and contributors",
                    "usage", "permitted",
                    "redistribution", "permitted",
                    "note", "redistributed with the licence alongside. TEN FILES covering both dialects, real bank output, an empty document, two ERROR RESPONSES, and one opening with twelve blank lines before its header.")),
            "known_variants", List.of("1.x is SGML-like and not well-formed XML, so an XML parser cannot read it at all -- §20's schema drift occurring inside one format", "vendor extension tags with a dot in the name, e.g. INTU.BID and INTU.USERID from Intuit", "leading blank lines before the header: one real fixture opens with twelve", "an entirely empty document: <OFX></OFX> with no signon and no status"),
            "known_extensions", List.of("investment statements (INVSTMTRS) and 401k positions are present in the corpus and are NOT interpreted by this adapter; their records are read as unknown aggregates"),
            "maintenance_priority", "periodic",
            "watch_sources", List.of(
                record(
                    "kind", "document",
                    "reference", "https://financialdataexchange.org/wp-content/uploads/2025/12/OFX-2.2.pdf",
                    "watching", "a version beyond 2.2, or a change to the royalty-free implementation licence")),
            "last_reviewed", "2026-09-15",
            "next_review_due", "2027-09-15");
    }

    public static Finio.Adapter adapter() {
        return Finio.adapter(new Finio.Adapter("ofx", revisions(), FinioOfx::recognise, FinioOfx::readSource,
                FinioOfx::validateDoc, FinioOfx::writeDoc, null, registryEntry(), true, true)
                .withDocuments(FinioOfx::validateDoc, FinioOfx::writeDoc, null));
    }

    private static GbOps.Site ofxSite(int line, int column) {
        return new GbOps.Site("stdlib/finio_ofx.bas", line, column);
    }

    private static int find(byte[] bytes, byte needle, int from) {
        for (int i = from; i < bytes.length; i++) if (bytes[i] == needle) return i;
        return -1;
    }

    private static int find(byte[] bytes, String needle, int from) {
        byte[] token = needle.getBytes(UTF_8);
        for (int i = from; i <= bytes.length - token.length; i++) {
            if (Arrays.equals(bytes, i, i + token.length, token, 0, token.length)) return i;
        }
        return -1;
    }

    private static String trim(byte[] bytes, int start, int end) {
        while (start < end && whitespace(bytes[start])) start++;
        while (end > start && whitespace(bytes[end - 1])) end--;
        return text(bytes, start, end);
    }

    private static boolean whitespace(byte b) { return b == ' ' || b >= '\t' && b <= '\r'; }

    private static String text(byte[] bytes, int start, int end) { return new String(bytes, start, end - start, UTF_8); }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> map(Object value) { return (Map<String, Object>) value; }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Object value) { return (List<Map<String, Object>>) value; }
}
