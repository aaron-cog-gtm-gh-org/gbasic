package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class FinioRegistry {
    private static final String SOURCE = "stdlib/finio_registry.bas";
    private static final String REVIEWED = "2026-09-15";
    private static final List<String> IMPLEMENTABLE = List.of("OPEN", "PUBLIC_VENDOR", "DE_FACTO");
    private static final List<String> BLOCKED = List.of("CONTROLLED", "HUMAN_REQUIRED", "INSUFFICIENT");
    private static final BigDecimal TRUE_MIN = BigDecimal.ONE.subtract(BigDecimal.ONE.divide(BigDecimal.valueOf(2).pow(54)));
    private static final BigDecimal TRUE_MAX = BigDecimal.ONE.add(BigDecimal.ONE.divide(BigDecimal.valueOf(2).pow(53)));

    private FinioRegistry() {}

    public static List<Map<String, Object>> queue() {
        return List.of(
                discovery("swift.mt940",
                        "SWIFT MT940 customer statement message",
                        "cash management",
                        "bank account statements, the pre-ISO 20022 incumbent camt.053 replaces",
                        "Swift",
                        "Tag-and-value text message: a statement header, an opening balance, one :61:/:86: pair per movement, and a closing balance.",
                        "tag/value text, ISO 15022",
                        "Swift network or file",
                        List.of(),
                        List.of(source("implementation_guide", "Bank and vendor field references, e.g. Huntington developer portal (https://developer.huntington.com/enterprisepayments/docs/swift-mt-940) and published MT940 format overviews", "the AUTHORITATIVE definition is Swift's Category 9 Message Reference Guide, which is not freely published. What is public is a large body of consistent implementation documentation.")),
                        "DE_FACTO",
                        false,
                        "The authoritative Category 9 Message Reference Guide comes from Swift and is not a free download. Public bank and vendor field references are abundant and consistent.",
                        List.of(":86: narrative is structured differently by country and by bank, and that is where most real parsing effort goes"),
                        null,
                        "periodic",
                        List.of(watch("document", "https://developer.huntington.com/enterprisepayments/docs/swift-mt-940", "a change to the :61:/:86: field definitions, which is where MT940 parsing effort lives"))),
                discovery("x12.820",
                        "ASC X12 820 payment order / remittance advice",
                        "payments",
                        "US EDI remittance detail accompanying a payment",
                        "Accredited Standards Committee X12",
                        "EDI transaction set carrying payment and remittance detail, commonly paired with an ACH CTX entry that carries it as addenda.",
                        "EDI segments and elements",
                        "EDI interchange, or embedded in an ACH CTX addenda record",
                        List.of(),
                        List.of(source("standards_body", "X12 licensing programme: https://x12.org/products/licensing-program", "X12 operates a multi-tier licensing programme (Commercial, Internal, Developer). The transaction-set specifications are LICENSED, not freely published; X12 does publish example documents.")),
                        "CONTROLLED",
                        false,
                        "Licence from X12 under one of its tiers. Pricing is not published and requires a quote.",
                        List.of(),
                        "the transaction-set specification is licensed rather than published; a licence must be acquired by a person before an adapter can be written from the specification rather than from guesswork",
                        "periodic",
                        List.of(watch("registry_page", "https://x12.org/products/licensing-program", "the licensing terms changing, which is the only thing that would unblock this format"))),
                discovery("iso8583",
                        "ISO 8583 financial transaction card-originated messages",
                        "cards",
                        "card authorisation, settlement, ATM and POS interchange",
                        "ISO",
                        "Binary or text message with a bitmap indicating which of a numbered set of data elements are present.",
                        "bitmap-indexed message, binary or text encodings",
                        "network interchange between acquirer, switch and issuer",
                        List.of("1987", "1993", "2003"),
                        List.of(),
                        "CONTROLLED",
                        false,
                        "Purchase from ISO or a national standards body.",
                        List.of("the standard defines the frame and every scheme defines its own data elements, so an ISO 8583 adapter is really one adapter per scheme"),
                        "the standard must be purchased, and beyond it each card scheme's own element definitions are issued under agreement to participants -- so even a purchased copy does not make a usable adapter",
                        "dormant",
                        List.of()),
                discovery("fix",
                        "FIX (Financial Information eXchange) protocol",
                        "securities",
                        "order routing, execution reporting and market data between trading counterparties",
                        "FIX Trading Community",
                        "Tag=value messages over a session protocol, with a large and extensible field dictionary.",
                        "tag/value stream, with later XML and binary encodings",
                        "session over TCP, or file for drop copies",
                        List.of("4.2", "4.4", "5.0 SP2"),
                        List.of(source("standards_body", "FIX Trading Community: https://fixtrading.org/standards/fix-protocol/", "FIX is a free and open standard maintained by an independent non-profit; the specifications are downloadable without charge. The SITE was retrieved; no specification document was downloaded.")),
                        "OPEN",
                        true,
                        "Free download from fixtrading.org.",
                        List.of("counterparties negotiate which fields are used, so a FIX adapter is a session and a dictionary rather than a fixed layout"),
                        null,
                        "periodic",
                        List.of(watch("changelog", "https://fixtrading.org/standards/fix-protocol/", "a new FIX version or extension pack"))),
                discovery("x12.835",
                        "ASC X12 835 health care claim payment / advice",
                        "healthcare remittance",
                        "US electronic remittance advice from payers to providers",
                        "Accredited Standards Committee X12",
                        "EDI transaction set carrying the adjudication detail behind a healthcare payment.",
                        "EDI segments and elements",
                        "EDI interchange",
                        List.of("005010X221"),
                        List.of(source("standards_body", "X12 licensing programme (https://x12.org/products/licensing-program) and X12's published examples (https://x12.org/examples/005010x221)", "X12 publishes EXAMPLE documents freely while licensing the specifications. Examples are enough to recognise a file and nowhere near enough to interpret one.")),
                        "CONTROLLED",
                        false,
                        "Licence from X12. HIPAA mandates the transaction, which does not make its specification free.",
                        List.of(),
                        "the implementation guide is licensed; free examples permit recognition but not interpretation",
                        "periodic",
                        List.of(watch("registry_page", "https://x12.org/products/licensing-program", "the licensing terms changing, which is the only thing that would unblock this format")))
        );
    }

    public static List<Map<String, Object>> all(List<?> adapters) {
        return all((Object) adapters).stream().map(row -> copyRecord((Map<?, ?>) row)).toList();
    }

    public static List<Object> all(Object adapters) {
        var out = new ArrayList<>();
        var ids = new ArrayList<>();
        for (var entry : queue()) {
            Finio.checkRegistryEntry(entry);
            Object id = entry.get("id");
            if (contains(ids, id)) {
                throw error(2000, 289, 13, "finio_registry: '" + GbPrint.format(id) + "' appears twice in the queue");
            }
            ids.add(id);
            out.add(entry);
        }
        for (Object adapter : GbOps.iterable(adapters, site(294, 5))) {
            Object entry = adapter instanceof Finio.Adapter a ? a.registryEntry()
                    : field(adapter, "registry_entry", 295, 14, 295, 9);
            Object id = field(entry, "id", 296, 27, 296, 9);
            if (contains(ids, id)) {
                throw error(2000, 297, 13, "finio_registry: '" + GbPrint.format(id)
                        + "' is in the queue AND has an adapter -- an implemented format's entry belongs with its adapter, and two copies drift");
            }
            ids.add(id);
            out.add(copyValue(entry));
        }
        return List.copyOf(out);
    }

    public static Map<String, List<Object>> byAcquisitionClass(List<? extends Map<String, ?>> entries) {
        return byAcquisitionClass((Object) entries);
    }

    public static Map<String, List<Object>> byAcquisitionClass(Object entries) {
        var out = new LinkedHashMap<String, List<Object>>();
        for (String acquisitionClass : Finio.acquisitionClasses()) {
            out.put(acquisitionClass, new ArrayList<>());
        }
        for (Object entry : GbOps.iterable(entries, site(310, 5))) {
            Object id = field(entry, "id", 311, 43, 311, 9);
            Object acquisitionClass = field(entry, "acquisition_class", 311, 21, 311, 9);
            if (!(acquisitionClass instanceof String key)) {
                throw error(1003, 311, 9, "assignment index expects array[number] or record[string]");
            }
            if (!out.containsKey(key)) {
                throw error(1003, 311, 9, "unknown record field: " + key);
            }
            out.get(key).add(id);
        }
        out.replaceAll((key, ids) -> List.copyOf(ids));
        return Collections.unmodifiableMap(out);
    }

    public static List<Object> implementable(List<? extends Map<String, ?>> entries) {
        return implementable((Object) entries);
    }

    public static List<Object> implementable(Object entries) {
        var out = new ArrayList<>();
        for (Object entry : GbOps.iterable(entries, site(323, 5))) {
            Object permission = field(entry, "implementation_allowed", 324, 13, 324, 37);
            if (permission == UNKNOWN) {
                throw error(1003, 324, 9, "unknown cannot be used as a condition");
            }
            if (permission instanceof Money) {
                throw error(1003, 324, 37, "money comparison requires money values");
            }
            if (permission instanceof GbDateTime) {
                throw error(1003, 324, 37, "date/time comparison requires date/time values");
            }
            if (sameValue(permission, true) && IMPLEMENTABLE.contains(field(entry, "acquisition_class", 325, 67, 325, 13))) {
                out.add(field(entry, "id", 326, 30, 326, 17));
            }
        }
        return List.copyOf(out);
    }

    public static List<Map<String, Object>> blocked(List<? extends Map<String, ?>> entries) {
        return blocked((Object) entries);
    }

    public static List<Map<String, Object>> blocked(Object entries) {
        var out = new ArrayList<Map<String, Object>>();
        for (Object entry : GbOps.iterable(entries, site(336, 5))) {
            Object acquisitionClass = field(entry, "acquisition_class", 337, 74, 337, 9);
            if (BLOCKED.contains(acquisitionClass)) {
                Object why = entry instanceof Map<?, ?> row && row.containsKey("blocked_by")
                        ? GbOps.field(entry, "blocked_by", site(340, 24)) : "";
                out.add(record("id", field(entry, "id", 342, 32, 342, 13),
                        "acquisition_class", acquisitionClass, "blocked_by", why));
            }
        }
        return List.copyOf(out);
    }

    public static List<String> designDomains() {
        return List.of("ACH and clearing", "wires", "ISO 20022 message families", "SWIFT",
                "checks and image exchange", "cards", "account statements and cash management",
                "corporate treasury", "lending and loan servicing", "mortgage",
                "securities and trading", "market data", "regulatory reporting",
                "tax reporting", "credit reporting", "identity KYC and fraud",
                "insurance", "accounting interchange", "open banking",
                "legacy and archival banking", "vendor interchange", "account aggregation");
    }

    public static Map<String, Object> coverage(List<? extends Map<String, ?>> entries) {
        return coverage((Object) entries);
    }

    public static Map<String, Object> coverage(Object entries) {
        var families = new ArrayList<>();
        var rows = GbOps.iterable(entries, site(368, 5));
        for (Object entry : rows) {
            Object family = field(entry, "family", 369, 32, 369, 9);
            if (!contains(families, family)) {
                families.add(family);
            }
        }
        int domains = designDomains().size();
        return record("entries", rows.size(), "families_present", List.copyOf(families), "design_domains", domains,
                "note", "§14 names " + domains + " candidate domains. This registry holds " + rows.size() + " formats across "
                        + families.size() + " families. Formats named in §14 and absent here are absent because nobody has looked, not because they were ruled out.");
    }

    private static Map<String, Object> discovery(String id, String name, String family, String domain, String authority,
                                                  String description, String representation, String transport,
                                                  List<String> revisions, List<Map<String, Object>> sources, String acquisitionClass,
                                                  boolean publicSpec, String acquisitionMethod, List<String> variants, String blockedBy,
                                                  String priority, List<Map<String, Object>> watches) {
        var out = GbValues.record("id", id, "name", name, "family", family, "domain", domain, "authority", authority,
                "description", description, "representation", representation, "transport", transport,
                "known_revisions", revisions, "specification_sources", sources, "acquisition_class", acquisitionClass,
                "spec_public", publicSpec, "spec_acquisition_method", acquisitionMethod, "implementation_allowed", true,
                "spec_redistribution_allowed", false, "sample_redistribution_allowed", false, "state", "discovered",
                "recognition_status", "not_started", "read_status", "not_started", "write_status", "not_started",
                "validation_status", "not_started", "test_vectors", List.of(), "known_variants", variants,
                "known_extensions", List.of());
        if (blockedBy != null) {
            out.put("blocked_by", blockedBy);
        }
        out.put("maintenance_priority", priority);
        out.put("watch_sources", watches);
        out.put("last_reviewed", REVIEWED);
        out.put("next_review_due", "2027-09-15");
        return Collections.unmodifiableMap(out);
    }

    private static Map<String, Object> source(String type, String reference, String note) {
        return record("source_type", type, "source_url_or_reference", reference, "date_retrieved", REVIEWED, "note", note);
    }

    private static Map<String, Object> watch(String kind, String reference, String watching) {
        return record("kind", kind, "reference", reference, "watching", watching);
    }

    private static Map<String, Object> record(Object... fields) {
        return Collections.unmodifiableMap(GbValues.record(fields));
    }

    private static Map<String, Object> copyRecord(Map<?, ?> entry) {
        var copy = new LinkedHashMap<String, Object>();
        entry.forEach((key, value) -> copy.put((String) key, copyValue(value)));
        return Collections.unmodifiableMap(copy);
    }

    private static Object copyValue(Object value) {
        if (value instanceof Map<?, ?> record) return copyRecord(record);
        if (value instanceof List<?> array) return array.stream().map(FinioRegistry::copyValue).toList();
        return value;
    }

    private static Object field(Object record, String key, int line, int column, int statementLine, int statementColumn) {
        try {
            return GbOps.field(record, key, site(line, column), site(statementLine, statementColumn));
        } catch (GbRuntimeException error) {
            throw error(error.code(), error.line(), error.column(), error.getMessage());
        }
    }

    private static GbOps.Site site(int line, int column) {
        return new GbOps.Site(SOURCE, line, column);
    }

    private static boolean contains(List<?> values, Object value) {
        return values.stream().anyMatch(item -> sameValue(item, value));
    }

    private static boolean sameValue(Object left, Object right) {
        if (left instanceof Boolean bool && !(right instanceof Boolean)) {
            return sameBoolean(bool, right);
        }
        if (right instanceof Boolean bool && !(left instanceof Boolean)) {
            return sameBoolean(bool, left);
        }
        if (left instanceof GbNumber a && right instanceof GbNumber b) {
            return GbValues.numEquals(a, b);
        }
        BigDecimal a = exactScalar(left);
        BigDecimal b = exactScalar(right);
        if (a != null && b != null) {
            return a.compareTo(b) == 0;
        }
        if (a != null && right instanceof GbNumber number) {
            return GbValues.numEquals(GbNumber.parse(a.toPlainString()), number);
        }
        if (b != null && left instanceof GbNumber number) {
            return GbValues.numEquals(number, GbNumber.parse(b.toPlainString()));
        }
        return Objects.equals(left, right);
    }

    private static boolean sameBoolean(boolean bool, Object operand) {
        if (operand instanceof GbNumber number && number.kind() == GbNumber.Kind.INEXACT) {
            return GbValues.numEquals(GbNumber.integer(bool ? 1 : 0), number);
        }
        BigDecimal value = exactScalar(operand);
        if (value == null) return false;
        if (!bool) return value.signum() == 0;
        // Native mixed boolean/number equality compares the number's binary64 value (src/eval.c).
        return value.compareTo(TRUE_MIN) >= 0 && value.compareTo(TRUE_MAX) <= 0;
    }

    private static BigDecimal exactScalar(Object value) {
        if (value instanceof Integer integer) return BigDecimal.valueOf(integer);
        if (value instanceof Long integer) return BigDecimal.valueOf(integer);
        if (value instanceof BigDecimal decimal) return decimal;
        if (value instanceof GbNumber number && number.kind() != GbNumber.Kind.INEXACT) return number.exactValue();
        return null;
    }

    private static GbError error(int code, int line, int column, String message) {
        return new GbError(message, code, SOURCE, line, column);
    }
}
