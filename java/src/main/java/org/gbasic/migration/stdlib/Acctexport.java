package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyCurrencies;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.AccessDeniedException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileSystemException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Acctexport {
    private static final String VERSION = "1";
    private static final MoneyCurrencies CURRENCIES = new MoneyCurrencies();
    private static final List<String> PROFILES = List.of(
            "general", "qbo.invoices", "qbo.bank", "xero.invoices", "xero.credit_notes", "xero.bank", "qbd.iif");
    private static final List<String> RECORD_KINDS = List.of(
            "customers", "invoices", "credit_notes", "payments", "refunds", "fees", "payouts");

    private static final List<String> F_BUNDLE = List.of(
            "organization", "customers", "invoices", "credit_notes", "payments", "refunds", "fees", "payouts");
    private static final List<String> F_ORG = List.of("name", "rounding");
    private static final List<String> F_CUSTOMER = List.of("id", "name", "email", "address", "external");
    private static final List<String> F_ADDRESS = List.of("line1", "line2", "city", "region", "postal_code", "country");
    private static final List<String> F_INVOICE = List.of(
            "id", "number", "customer", "issue_date", "due_date", "currency", "lines", "total", "memo", "external");
    private static final List<String> F_CREDIT_NOTE = List.of(
            "id", "number", "customer", "issue_date", "due_date", "currency", "lines", "total", "memo", "external", "applies_to");
    private static final List<String> F_LINE = List.of(
            "id", "description", "quantity", "unit_price", "discount", "amount", "tax", "tax_code", "category", "item", "service_from", "service_to");
    private static final List<String> F_PAYMENT = List.of(
            "id", "customer", "date", "currency", "amount", "method", "reference", "processor", "allocations", "external");
    private static final List<String> F_ALLOCATION = List.of("invoice", "amount");
    private static final List<String> F_REFUND = List.of(
            "id", "customer", "date", "currency", "amount", "payment", "credit_note", "reference", "processor", "external");
    private static final List<String> F_FEE = List.of(
            "id", "date", "currency", "amount", "processor", "payment", "description", "external");
    private static final List<String> F_PAYOUT = List.of(
            "id", "date", "currency", "amount", "processor", "reference", "payments", "refunds", "fees", "external");

    private Acctexport() {}

    public static List<String> profiles() {
        return PROFILES;
    }

    private static IllegalArgumentException refuse(String what, String why) {
        return new IllegalArgumentException("acctexport." + what + ": " + why);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> closed(Object rec, List<String> allowed, String what) {
        if (!(rec instanceof Map<?, ?> m)) {
            throw refuse("bundle", what + " is a " + typeName(rec) + ", not a record");
        }
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : m.entrySet()) {
            String k = String.valueOf(e.getKey());
            if (!allowed.contains(k)) {
                throw refuse("bundle", what + " has a field '" + k + "'; it takes " + String.join(", ", allowed));
            }
            copy.put(k, e.getValue());
        }
        return copy;
    }

    private static String typeName(Object v) {
        if (v == null || v == NOTHING) {
            return "nothing";
        }
        if (v == UNKNOWN) {
            return "unknown";
        }
        if (v instanceof String) {
            return "string";
        }
        if (v instanceof Boolean) {
            return "boolean";
        }
        if (v instanceof Money) {
            return "money";
        }
        if (v instanceof GbDateTime || v instanceof LocalDate) {
            return "datetime";
        }
        if (v instanceof Number || v instanceof GbNumber) {
            return "number";
        }
        if (v instanceof List<?>) {
            return "array";
        }
        if (v instanceof Map<?, ?>) {
            return "record";
        }
        return v.getClass().getSimpleName();
    }

    private static Object get(Map<String, Object> rec, String field, Object fallback) {
        if (rec != null && rec.containsKey(field)) {
            Object v = rec.get(field);
            if (v != null && v != UNKNOWN && v != NOTHING) {
                return v;
            }
        }
        return fallback;
    }

    private static String getStr(Map<String, Object> rec, String field, String fallback) {
        Object v = get(rec, field, null);
        return v == null ? fallback : String.valueOf(v);
    }

    @SuppressWarnings("unchecked")
    private static List<Object> getList(Map<String, Object> rec, String field) {
        Object v = get(rec, field, List.of());
        if (!(v instanceof List<?> list)) {
            throw refuse("bundle", "'" + field + "' must be an array, not " + typeName(v));
        }
        return (List<Object>) list;
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> listOfMaps(Map<String, Object> rec, String field) {
        List<Object> raw = getList(rec, field);
        List<Map<String, Object>> out = new ArrayList<>(raw.size());
        for (Object o : raw) {
            out.add((Map<String, Object>) o);
        }
        return out;
    }

    private static int exponent(String code) {
        try {
            return CURRENCIES.unit(code).minorDigits();
        } catch (RuntimeException e) {
            throw refuse("bundle", "'" + code + "' is not a currency gBASIC knows; register it with money.register");
        }
    }

    private static Money zero(String code) {
        return Money.of(CURRENCIES.unit(code), "0");
    }

    private static Money negate(Money m) {
        return new Money(m.currency(), Math.negateExact(m.units()));
    }

    static String fullText(Money m) {
        String s = m.text();
        int e = exponent(m.currency().code());
        int dot = s.indexOf('.');
        if (dot < 0) {
            return s;
        }
        int keep = dot + 1 + e;
        int n = s.length();
        while (n > keep && s.charAt(n - 1) == '0') {
            n--;
        }
        if (n == dot + 1) {
            n = dot;
        }
        return s.substring(0, n);
    }

    static String amountText(Money m) {
        return m.text(exponent(m.currency().code()));
    }

    static boolean atMinor(Money m) {
        return Money.of(m.currency(), amountText(m)).equals(m);
    }

    static String fullText(BigDecimal amount, Money.Unit currency) {
        int e = exponent(currency.code());
        BigDecimal stripped = amount.stripTrailingZeros();
        int targetScale = Math.max(e, stripped.scale());
        if (targetScale <= 0) {
            return stripped.setScale(0, RoundingMode.UNNECESSARY).toPlainString();
        }
        return stripped.setScale(targetScale, RoundingMode.UNNECESSARY).toPlainString();
    }

    static Money roundAmount(BigDecimal amount, Money.Unit currency, String mode) {
        int e = exponent(currency.code());
        RoundingMode rm = "half_up".equals(mode) ? RoundingMode.HALF_UP : RoundingMode.HALF_EVEN;
        BigDecimal rounded = amount.setScale(e, rm);
        return Money.of(currency, rounded.toPlainString());
    }

    static Money roundMoney(Money m, String mode) {
        return roundAmount(m.amount(), m.currency(), mode);
    }

    private static boolean isDate(Object v) {
        return v instanceof GbDateTime || v instanceof LocalDate;
    }

    private static LocalDate toLocalDate(Object v) {
        if (v instanceof LocalDate ld) {
            return ld;
        }
        if (v instanceof GbDateTime dt) {
            return dt.value().toLocalDate();
        }
        return null;
    }

    private static String two(int n) {
        return n < 10 ? "0" + n : Integer.toString(n);
    }

    private static String isoDate(Object d) {
        LocalDate ld = toLocalDate(d);
        if (ld == null) {
            return "";
        }
        return ld.getYear() + "-" + two(ld.getMonthValue()) + "-" + two(ld.getDayOfMonth());
    }

    private static String dateAs(Object d, String fmt) {
        LocalDate ld = toLocalDate(d);
        if (ld == null) {
            return "";
        }
        return switch (fmt) {
            case "YYYY-MM-DD" -> isoDate(ld);
            case "DD/MM/YYYY" -> two(ld.getDayOfMonth()) + "/" + two(ld.getMonthValue()) + "/" + ld.getYear();
            case "MM/DD/YYYY" -> two(ld.getMonthValue()) + "/" + two(ld.getDayOfMonth()) + "/" + ld.getYear();
            case "M/D/YYYY" -> ld.getMonthValue() + "/" + ld.getDayOfMonth() + "/" + ld.getYear();
            default -> throw refuse("render", "'" + fmt
                    + "' is not a date format this library writes: YYYY-MM-DD, DD/MM/YYYY, MM/DD/YYYY or M/D/YYYY");
        };
    }

    private static BigDecimal toQuantityDecimal(Object q) {
        if (q instanceof BigDecimal bd) {
            return bd;
        }
        if (q instanceof GbNumber g) {
            if (g.kind() != GbNumber.Kind.INEXACT) {
                return g.exactValue();
            }
            try {
                return new BigDecimal(g.toString());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        if (q instanceof BigInteger bi) {
            return new BigDecimal(bi);
        }
        if (q instanceof Integer || q instanceof Long || q instanceof Short || q instanceof Byte) {
            return BigDecimal.valueOf(((Number) q).longValue());
        }
        if (q instanceof Number n) {
            try {
                return new BigDecimal(n.toString());
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return null;
    }

    private static boolean isZeroQuantity(BigDecimal q) {
        return q == null || q.signum() == 0;
    }

    private static String numText(Object q) {
        if (q instanceof BigDecimal bd) {
            return bd.stripTrailingZeros().scale() <= 0
                    ? bd.toBigIntegerExact().toString()
                    : bd.stripTrailingZeros().toPlainString();
        }
        return String.valueOf(q);
    }

    public static Map<String, Object> bundle(Map<String, Object> spec) {
        Map<String, Object> s = closed(spec, F_BUNDLE, "the bundle");
        if (!s.containsKey("organization")) {
            throw refuse("bundle", "the bundle needs an organization { name, rounding }");
        }
        Map<String, Object> org = closed(s.get("organization"), F_ORG, "organization");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("organization", org);

        List<Map<String, Object>> customers = new ArrayList<>();
        List<Object> rawCusts = getList(s, "customers");
        for (int i = 0; i < rawCusts.size(); i++) {
            Map<String, Object> c2 = closed(rawCusts.get(i), F_CUSTOMER, "customer " + (i + 1));
            if (c2.containsKey("address") && c2.get("address") instanceof Map<?, ?>) {
                closed(c2.get("address"), F_ADDRESS, "customer " + (i + 1) + "'s address");
            }
            customers.add(c2);
        }
        out.put("customers", customers);

        for (String kind : List.of("invoices", "credit_notes")) {
            String what = "credit_notes".equals(kind) ? "credit_note" : "invoice";
            List<String> docFields = "credit_notes".equals(kind) ? F_CREDIT_NOTE : F_INVOICE;
            List<Map<String, Object>> got = new ArrayList<>();
            List<Object> rawDocs = getList(s, kind);
            for (int i = 0; i < rawDocs.size(); i++) {
                String label = what.replace("_", " ") + " " + (i + 1);
                Map<String, Object> d2 = closed(rawDocs.get(i), docFields, label);
                List<Object> rawLines = getList(d2, "lines");
                for (int j = 0; j < rawLines.size(); j++) {
                    closed(rawLines.get(j), F_LINE, label + " line " + (j + 1));
                }
                got.add(d2);
            }
            out.put(kind, got);
        }

        List<Map<String, Object>> payments = new ArrayList<>();
        List<Object> rawPays = getList(s, "payments");
        for (int i = 0; i < rawPays.size(); i++) {
            Map<String, Object> p2 = closed(rawPays.get(i), F_PAYMENT, "payment " + (i + 1));
            List<Object> rawAllocs = getList(p2, "allocations");
            for (int j = 0; j < rawAllocs.size(); j++) {
                closed(rawAllocs.get(j), F_ALLOCATION, "payment " + (i + 1) + " allocation " + (j + 1));
            }
            payments.add(p2);
        }
        out.put("payments", payments);

        for (String kind : List.of("refunds", "fees", "payouts")) {
            String what = kind.substring(0, kind.length() - 1);
            List<String> allowed = switch (what) {
                case "refund" -> F_REFUND;
                case "fee" -> F_FEE;
                default -> F_PAYOUT;
            };
            List<Map<String, Object>> got = new ArrayList<>();
            List<Object> rawRecs = getList(s, kind);
            for (int i = 0; i < rawRecs.size(); i++) {
                got.add(closed(rawRecs.get(i), allowed, what + " " + (i + 1)));
            }
            out.put(kind, got);
        }
        return out;
    }

    private static Map<String, Map<String, Object>> byId(List<Map<String, Object>> list) {
        Map<String, Map<String, Object>> out = new LinkedHashMap<>();
        for (Map<String, Object> r : list) {
            if (r.get("id") instanceof String id) {
                out.put(id, r);
            }
        }
        return out;
    }

    private static List<String> idsOf(List<Map<String, Object>> list) {
        List<String> out = new ArrayList<>(list.size());
        for (Map<String, Object> r : list) {
            out.add(getStr(r, "id", ""));
        }
        return out;
    }

    private static void addProblem(List<Map<String, Object>> p, String kind, String id, String field, String why) {
        p.add(mapOf("type", kind, "id", id, "field", field, "why", why));
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> validate(Map<String, Object> b) {
        List<Map<String, Object>> p = new ArrayList<>();
        Map<String, Object> org = (Map<String, Object>) b.get("organization");
        if (!(get(org, "name", UNKNOWN) instanceof String)) {
            addProblem(p, "organization", "", "name", "the organization needs a name");
        }
        String mode = getStr(org, "rounding", "");
        if (!"half_up".equals(mode) && !"half_even".equals(mode)) {
            addProblem(p, "organization", "", "rounding",
                    "rounding must be \"half_up\" or \"half_even\": how the application rounded its line amounts (it is checked, never chosen here)");
            mode = "half_even";
        }
        for (String kind : RECORD_KINDS) {
            Set<String> seen = new LinkedHashSet<>();
            for (Map<String, Object> r : listOfMaps(b, kind)) {
                Object idObj = get(r, "id", UNKNOWN);
                if (!(idObj instanceof String id) || id.isEmpty()) {
                    addProblem(p, kind, "", "id", "every record needs an id as text");
                } else if (!seen.add(id)) {
                    addProblem(p, kind, id, "id", "the id '" + id + "' is used twice");
                }
            }
        }
        List<Map<String, Object>> custList = listOfMaps(b, "customers");
        Map<String, Map<String, Object>> customers = byId(custList);
        for (Map<String, Object> c : custList) {
            Object nameObj = get(c, "name", UNKNOWN);
            if (!(nameObj instanceof String nm) || nm.isEmpty()) {
                addProblem(p, "customers", getStr(c, "id", ""), "name", "a customer needs a name");
            }
        }
        List<Map<String, Object>> invList = listOfMaps(b, "invoices");
        List<Map<String, Object>> cnList = listOfMaps(b, "credit_notes");
        Map<String, Map<String, Object>> invoices = byId(invList);
        for (String kind : List.of("invoices", "credit_notes")) {
            Set<String> numbers = new LinkedHashSet<>();
            for (Map<String, Object> d : listOfMaps(b, kind)) {
                checkDocument(p, d, kind, customers, mode);
                String n = getStr(d, "number", "");
                if (!n.isEmpty()) {
                    if (!numbers.add(n)) {
                        addProblem(p, kind, getStr(d, "id", ""), "number", "the number '" + n + "' is used twice");
                    }
                }
            }
        }

        Map<String, Money> leftOf = new LinkedHashMap<>();
        for (Map<String, Object> inv : invList) {
            if (get(inv, "total", UNKNOWN) instanceof Money tot) {
                leftOf.put(getStr(inv, "id", ""), tot);
            }
        }
        for (Map<String, Object> cn : cnList) {
            String target = getStr(cn, "applies_to", "");
            if (!target.isEmpty()) {
                String cnId = getStr(cn, "id", "");
                if (!invoices.containsKey(target)) {
                    addProblem(p, "credit_notes", cnId, "applies_to",
                            "it applies to invoice '" + target + "', which is not in the bundle");
                } else if (leftOf.containsKey(target) && get(cn, "total", UNKNOWN) instanceof Money cnTot) {
                    Map<String, Object> inv = invoices.get(target);
                    String invCcy = getStr(inv, "currency", "");
                    String cnCcy = getStr(cn, "currency", "");
                    if (!invCcy.equals(cnCcy)) {
                        addProblem(p, "credit_notes", cnId, "applies_to",
                                "it is in " + cnCcy + " and invoice '" + target + "' is in " + invCcy);
                    } else {
                        leftOf.put(target, leftOf.get(target).subtract(cnTot));
                    }
                }
            }
        }

        List<Map<String, Object>> payList = listOfMaps(b, "payments");
        Map<String, Map<String, Object>> payments = byId(payList);
        for (Map<String, Object> pay : payList) {
            checkCash(p, pay, "payments", customers);
            String payId = getStr(pay, "id", "");
            String ccy = getStr(pay, "currency", "");
            Money allocated = null;
            for (Map<String, Object> a : listOfMaps(pay, "allocations")) {
                String invId = getStr(a, "invoice", "");
                Object amtObj = get(a, "amount", UNKNOWN);
                if (!invoices.containsKey(invId)) {
                    addProblem(p, "payments", payId, "allocations",
                            "it is allocated to invoice '" + invId + "', which is not in the bundle");
                } else if (!(amtObj instanceof Money amt) || amt.compareTo(zero(amt.currency().code())) <= 0) {
                    addProblem(p, "payments", payId, "allocations",
                            "an allocation to '" + invId + "' needs a positive money amount");
                } else if (!amt.currency().code().equals(ccy) || !getStr(invoices.get(invId), "currency", "").equals(ccy)) {
                    addProblem(p, "payments", payId, "allocations",
                            "the allocation to '" + invId + "' is not in the payment's and the invoice's currency");
                } else {
                    if (!getStr(invoices.get(invId), "customer", "").equals(getStr(pay, "customer", ""))) {
                        addProblem(p, "payments", payId, "allocations",
                                "invoice '" + invId + "' belongs to another customer");
                    }
                    allocated = allocated == null ? amt : allocated.add(amt);
                    if (leftOf.containsKey(invId)) {
                        leftOf.put(invId, leftOf.get(invId).subtract(amt));
                    }
                }
            }
            if (allocated != null && get(pay, "amount", UNKNOWN) instanceof Money payAmt) {
                if (allocated.compareTo(payAmt) > 0) {
                    addProblem(p, "payments", payId, "allocations",
                            "it allocates " + amountText(allocated) + " of a " + amountText(payAmt) + " payment");
                }
            }
        }
        for (Map.Entry<String, Money> e : leftOf.entrySet()) {
            if (e.getValue().compareTo(zero(e.getValue().currency().code())) < 0) {
                addProblem(p, "invoices", e.getKey(), "total",
                        "payments and credit notes applied to it exceed its total by " + amountText(negate(e.getValue())));
            }
        }

        Map<String, Map<String, Object>> creditNotes = byId(cnList);
        Map<String, Money> refunded = new LinkedHashMap<>();
        for (Map<String, Object> r : listOfMaps(b, "refunds")) {
            checkCash(p, r, "refunds", customers);
            String rId = getStr(r, "id", "");
            String ofPay = getStr(r, "payment", "");
            String ofCn = getStr(r, "credit_note", "");
            if (ofPay.isEmpty() == ofCn.isEmpty()) {
                addProblem(p, "refunds", rId, "payment",
                        "a refund returns one payment or one credit note: give exactly one of `payment` and `credit_note`");
            } else if (!ofPay.isEmpty() && !payments.containsKey(ofPay)) {
                addProblem(p, "refunds", rId, "payment",
                        "it refunds payment '" + ofPay + "', which is not in the bundle");
            } else if (!ofCn.isEmpty() && !creditNotes.containsKey(ofCn)) {
                addProblem(p, "refunds", rId, "credit_note",
                        "it refunds credit note '" + ofCn + "', which is not in the bundle");
            } else if (!ofPay.isEmpty()
                    && get(r, "amount", UNKNOWN) instanceof Money rAmt
                    && get(payments.get(ofPay), "amount", UNKNOWN) instanceof Money payAmt) {
                if (!rAmt.currency().code().equals(payAmt.currency().code())) {
                    addProblem(p, "refunds", rId, "currency",
                            "it is not in the currency of payment '" + ofPay + "'");
                } else {
                    Money prev = refunded.get(ofPay);
                    Money next = prev == null ? rAmt : prev.add(rAmt);
                    refunded.put(ofPay, next);
                    if (next.compareTo(payAmt) > 0) {
                        addProblem(p, "refunds", rId, "amount",
                                "refunds of payment '" + ofPay + "' exceed the payment");
                    }
                }
            }
        }

        for (Map<String, Object> fe : listOfMaps(b, "fees")) {
            checkCash(p, fe, "fees", null);
            String payRef = getStr(fe, "payment", "");
            if (!payRef.isEmpty() && !payments.containsKey(payRef)) {
                addProblem(p, "fees", getStr(fe, "id", ""), "payment",
                        "it is charged on payment '" + payRef + "', which is not in the bundle");
            }
        }

        checkPayouts(p, b, payments);
        return mapOf("ok", p.isEmpty(), "problems", p);
    }

    private static void checkDocument(List<Map<String, Object>> p, Map<String, Object> d, String kind,
                                      Map<String, Map<String, Object>> customers, String mode) {
        String id = getStr(d, "id", "");
        for (String f : List.of("number", "currency")) {
            Object v = get(d, f, UNKNOWN);
            if (!(v instanceof String s) || s.isEmpty()) {
                addProblem(p, kind, id, f, "it needs a " + f + " as text");
            }
        }
        String cust = getStr(d, "customer", "");
        if (!customers.containsKey(cust)) {
            addProblem(p, kind, id, "customer", "its customer '" + cust + "' is not in the bundle");
        }
        Object issueDate = get(d, "issue_date", UNKNOWN);
        if (!isDate(issueDate)) {
            addProblem(p, kind, id, "issue_date", "it needs an issue_date as a date");
        }
        Object dueDate = get(d, "due_date", UNKNOWN);
        if ("invoices".equals(kind) && !isDate(dueDate)) {
            addProblem(p, kind, id, "due_date", "it needs a due_date as a date");
        }
        if (isDate(dueDate) && isDate(issueDate)) {
            if (toLocalDate(dueDate).isBefore(toLocalDate(issueDate))) {
                addProblem(p, kind, id, "due_date", "it is due before it was issued");
            }
        }
        String ccy = getStr(d, "currency", "");
        List<Map<String, Object>> lines = listOfMaps(d, "lines");
        if (lines.isEmpty()) {
            addProblem(p, kind, id, "lines", "it has no lines");
        }
        Money sum = null;
        for (int i = 0; i < lines.size(); i++) {
            Map<String, Object> l = lines.get(i);
            String where = "lines[" + (i + 1) + "]";
            Object descObj = get(l, "description", UNKNOWN);
            if (!(descObj instanceof String desc) || desc.isEmpty()) {
                addProblem(p, kind, id, where + ".description", "a line needs a description");
            }
            Object qObj = get(l, "quantity", UNKNOWN);
            BigDecimal qDec = toQuantityDecimal(qObj);
            if (isZeroQuantity(qDec)) {
                addProblem(p, kind, id, where + ".quantity", "a line needs a quantity, a number other than 0");
            }
            boolean okMoney = true;
            for (String f : List.of("unit_price", "amount", "discount", "tax")) {
                Object v = get(l, f, UNKNOWN);
                boolean needed = "unit_price".equals(f) || "amount".equals(f);
                if (v == UNKNOWN) {
                    if (needed) {
                        addProblem(p, kind, id, where + "." + f, "a line needs " + f + " as money");
                        okMoney = false;
                    }
                } else if (!(v instanceof Money m)) {
                    addProblem(p, kind, id, where + "." + f, f + " must be money, not " + typeName(v));
                    okMoney = false;
                } else if (!m.currency().code().equals(ccy)) {
                    addProblem(p, kind, id, where + "." + f,
                            f + " is in " + m.currency().code() + " and the document is in " + ccy);
                    okMoney = false;
                } else if (!"unit_price".equals(f) && !"amount".equals(f) && m.compareTo(zero(ccy)) < 0) {
                    addProblem(p, kind, id, where + "." + f, f + " cannot be negative");
                    okMoney = false;
                }
            }
            if (okMoney && !isZeroQuantity(qDec)) {
                Money unitPrice = (Money) l.get("unit_price");
                Money lineAmt = (Money) l.get("amount");
                Money disc = (Money) get(l, "discount", zero(ccy));
                Money tax = (Money) get(l, "tax", zero(ccy));
                BigDecimal gross = unitPrice.amount().multiply(qDec)
                        .setScale(unitPrice.currency().minorDigits() + 4, RoundingMode.HALF_EVEN);
                BigDecimal net = gross.subtract(disc.amount());
                Money want = roundAmount(net, unitPrice.currency(), mode);
                if (!atMinor(lineAmt)) {
                    addProblem(p, kind, id, where + ".amount",
                            "the amount " + fullText(lineAmt) + " is finer than the currency's minor unit");
                } else if (!want.equals(lineAmt)) {
                    addProblem(p, kind, id, where + ".amount",
                            "quantity x unit_price - discount is " + fullText(net, unitPrice.currency())
                                    + ", which rounds " + mode + " to " + amountText(want)
                                    + ", and the line says " + amountText(lineAmt));
                }
                if (!atMinor(tax)) {
                    addProblem(p, kind, id, where + ".tax",
                            "the tax " + fullText(tax) + " is finer than the currency's minor unit");
                }
                Money lineTotal = lineAmt.add(tax);
                sum = sum == null ? lineTotal : sum.add(lineTotal);
            }
            Object sf = get(l, "service_from", UNKNOWN);
            Object st = get(l, "service_to", UNKNOWN);
            if ((sf != UNKNOWN && !isDate(sf)) || (st != UNKNOWN && !isDate(st))) {
                addProblem(p, kind, id, where + ".service_from", "a service period is two dates");
            } else if (isDate(sf) && isDate(st)) {
                if (toLocalDate(st).isBefore(toLocalDate(sf))) {
                    addProblem(p, kind, id, where + ".service_to", "the service period ends before it begins");
                }
            }
        }
        Object totalObj = get(d, "total", UNKNOWN);
        if (!(totalObj instanceof Money total)) {
            addProblem(p, kind, id, "total", "it needs a total as money");
        } else if (!total.currency().code().equals(ccy)) {
            addProblem(p, kind, id, "total",
                    "the total is in " + total.currency().code() + " and the document is in " + ccy);
        } else if (sum != null && !sum.equals(total)) {
            addProblem(p, kind, id, "total",
                    "its lines (amounts and tax) come to " + amountText(sum) + " and its total says " + amountText(total));
        } else if (total.compareTo(zero(ccy)) < 0) {
            addProblem(p, kind, id, "total",
                    "the total " + amountText(total) + " is below zero; money owed back is a credit note, with positive amounts");
        }
    }

    private static void checkCash(List<Map<String, Object>> p, Map<String, Object> r, String kind,
                                  Map<String, Map<String, Object>> customers) {
        String id = getStr(r, "id", "");
        if (customers != null) {
            String cust = getStr(r, "customer", "");
            if (!customers.containsKey(cust)) {
                addProblem(p, kind, id, "customer", "its customer '" + cust + "' is not in the bundle");
            }
        }
        if (!isDate(get(r, "date", UNKNOWN))) {
            addProblem(p, kind, id, "date", "it needs a date");
        }
        String ccy = getStr(r, "currency", "");
        Object amtObj = get(r, "amount", UNKNOWN);
        if (ccy.isEmpty()) {
            addProblem(p, kind, id, "currency", "it needs a currency as text");
        } else if (!(amtObj instanceof Money amt)) {
            addProblem(p, kind, id, "amount", "it needs an amount as money");
        } else if (!amt.currency().code().equals(ccy)) {
            addProblem(p, kind, id, "amount",
                    "the amount is in " + amt.currency().code() + " and the record says " + ccy);
        } else if (amt.compareTo(zero(ccy)) <= 0) {
            addProblem(p, kind, id, "amount",
                    "the amount must be positive; which way money moved is the record's type");
        } else if (!atMinor(amt)) {
            addProblem(p, kind, id, "amount",
                    "the amount " + fullText(amt) + " is finer than the currency's minor unit");
        }
    }

    private static void checkPayouts(List<Map<String, Object>> p, Map<String, Object> b,
                                     Map<String, Map<String, Object>> payments) {
        Map<String, Map<String, Object>> refunds = byId(listOfMaps(b, "refunds"));
        Map<String, Map<String, Object>> fees = byId(listOfMaps(b, "fees"));
        Map<String, String> used = new LinkedHashMap<>();
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            String id = getStr(po, "id", "");
            String ccy = getStr(po, "currency", "");
            Object amtObj = get(po, "amount", UNKNOWN);
            if (!isDate(get(po, "date", UNKNOWN))) {
                addProblem(p, "payouts", id, "date", "it needs a date");
            }
            if (!(amtObj instanceof Money amt) || !amt.currency().code().equals(ccy)) {
                addProblem(p, "payouts", id, "amount", "it needs an amount as money in its currency");
                continue;
            }
            if (!atMinor(amt)) {
                addProblem(p, "payouts", id, "amount", "the amount is finer than the currency's minor unit");
            }
            Money net = zero(ccy);
            boolean listed = false;
            Object[][] groups = new Object[][]{
                    {"payments", payments, 1},
                    {"refunds", refunds, -1},
                    {"fees", fees, -1}
            };
            for (Object[] g : groups) {
                String gName = (String) g[0];
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Object>> table = (Map<String, Map<String, Object>>) g[1];
                int sign = (int) g[2];
                for (Object itemObj : getList(po, gName)) {
                    listed = true;
                    String item = String.valueOf(itemObj);
                    String key = gName + ":" + item;
                    if (used.containsKey(key)) {
                        addProblem(p, "payouts", id, gName,
                                "'" + item + "' is already in payout '" + used.get(key) + "'; paying it out twice counts it twice");
                    } else {
                        used.put(key, id);
                    }
                    if (!table.containsKey(item)) {
                        addProblem(p, "payouts", id, gName, "'" + item + "' is not among the bundle's " + gName);
                    } else if (!getStr(table.get(item), "currency", "").equals(ccy)) {
                        addProblem(p, "payouts", id, gName, "'" + item + "' is not in the payout's currency");
                    } else if (get(table.get(item), "amount", UNKNOWN) instanceof Money itemAmt) {
                        net = sign == 1 ? net.add(itemAmt) : net.subtract(itemAmt);
                    }
                }
            }
            if (listed && !net.equals(amt)) {
                addProblem(p, "payouts", id, "amount",
                        "its payments less refunds and fees come to " + amountText(net) + " and it says " + amountText(amt));
            }
        }
    }

    private static List<String> carries(String id) {
        return switch (id) {
            case "general" -> RECORD_KINDS;
            case "qbo.invoices", "xero.invoices" -> List.of("customers", "invoices");
            case "xero.credit_notes" -> List.of("customers", "credit_notes");
            case "qbo.bank", "xero.bank" -> List.of("customers", "payments", "refunds", "fees", "payouts");
            case "qbd.iif" -> List.of("customers", "invoices", "credit_notes", "payments", "fees", "payouts");
            default -> List.of();
        };
    }

    private static List<String> optionsFor(String id) {
        List<String> out = new ArrayList<>(List.of("batch_id", "skip", "allow_lossy"));
        switch (id) {
            case "general" -> out.addAll(List.of("line_end", "bom"));
            case "qbo.invoices" -> out.addAll(List.of("region", "home_currency", "date_format", "mappings"));
            case "qbo.bank", "xero.bank" -> out.addAll(List.of("account", "currency", "processor", "date_format"));
            case "xero.invoices", "xero.credit_notes" -> out.add("mappings");
            case "qbd.iif" -> out.addAll(List.of("home_currency", "mappings", "customers"));
            default -> {}
        }
        return out;
    }

    private static String checkProfile(String id) {
        if (!PROFILES.contains(id)) {
            throw refuse("render", "'" + id + "' is not a profile; the profiles are " + String.join(", ", PROFILES));
        }
        return id;
    }

    private static Map<String, Object> opts(String id, Map<String, Object> options) {
        List<String> allowed = optionsFor(id);
        Map<String, Object> o = new LinkedHashMap<>();
        if (options != null) {
            for (Map.Entry<String, Object> e : options.entrySet()) {
                if (!allowed.contains(e.getKey())) {
                    throw refuse("render", "the profile '" + id + "' does not take the option '" + e.getKey()
                            + "'; it takes " + String.join(", ", allowed));
                }
                o.put(e.getKey(), e.getValue());
            }
        }
        return o;
    }

    public static Map<String, Object> plan(Map<String, Object> b, String profileId) {
        return plan(b, profileId, null);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> plan(Map<String, Object> b, String profileId, Map<String, Object> options) {
        String id = checkProfile(profileId);
        Map<String, Object> o = opts(id, options);
        Map<String, Object> v = validate(b);
        List<Map<String, Object>> impossible = new ArrayList<>();
        List<Map<String, Object>> losses = new ArrayList<>();
        List<Map<String, Object>> missing = new ArrayList<>();
        List<String> carried = carries(id);
        List<Object> skip = getList(o, "skip");
        List<Map<String, Object>> unsupported = new ArrayList<>();

        for (String kind : RECORD_KINDS) {
            List<Map<String, Object>> list = listOfMaps(b, kind);
            if (!list.isEmpty() && !carried.contains(kind)) {
                unsupported.add(mapOf("type", kind, "ids", idsOf(list), "skipped", skip.contains(kind)));
            }
        }

        switch (id) {
            case "qbo.invoices" -> planQboInvoices(b, o, impossible, losses, missing);
            case "xero.invoices" -> planXero(b, o, losses, missing, "invoices");
            case "xero.credit_notes" -> planXero(b, o, losses, missing, "credit_notes");
            case "qbo.bank", "xero.bank" -> planStatement(b, o, impossible, missing);
            case "qbd.iif" -> {
                planIif(b, o, impossible, losses, missing);
                List<String> loose = new ArrayList<>();
                for (Map<String, Object> fe : listOfMaps(b, "fees")) {
                    String fid = getStr(fe, "id", "");
                    if (!inAnyPayout(b, "fees", fid)) {
                        loose.add(fid);
                    }
                }
                if (!loose.isEmpty()) {
                    unsupported.add(mapOf("type", "fees", "ids", loose, "skipped", skip.contains("fees"),
                            "why", "a fee outside a payout has no IIF form; inside one it is a line of the deposit"));
                }
            }
            default -> {}
        }

        String classification = "representable";
        if (!losses.isEmpty()) {
            classification = "lossy";
        }
        if (!impossible.isEmpty() || !missing.isEmpty()) {
            classification = "impossible";
        }
        return mapOf(
                "profile", id,
                "version", VERSION,
                "classification", classification,
                "valid", v.get("ok"),
                "problems", v.get("problems"),
                "carried", carried,
                "unsupported", unsupported,
                "impossible", impossible,
                "losses", losses,
                "missing_mappings", missing);
    }

    private static boolean inAnyPayout(Map<String, Object> b, String field, String id) {
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            for (Object x : getList(po, field)) {
                if (id.equals(String.valueOf(x))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void needOption(List<Map<String, Object>> missing, Map<String, Object> o, String name, String why) {
        if (!o.containsKey(name)) {
            missing.add(mapOf("mapping", "option " + name, "why", why));
        }
    }

    @SuppressWarnings("unchecked")
    private static Object mapped(Map<String, Object> o, String group, String key) {
        Object mObj = get(o, "mappings", null);
        if (!(mObj instanceof Map<?, ?> m)) {
            return UNKNOWN;
        }
        Object gObj = m.get(group);
        if (!(gObj instanceof Map<?, ?> g)) {
            return UNKNOWN;
        }
        return g.containsKey(key) ? g.get(key) : UNKNOWN;
    }

    private static void needMap(List<Map<String, Object>> missing, Map<String, Object> o,
                                String group, String key, String recordType, String id) {
        if (mapped(o, group, key) == UNKNOWN) {
            missing.add(mapOf("mapping", "mappings." + group + "[\"" + key + "\"]", "type", recordType, "id", id));
        }
    }

    private static void planQboInvoices(Map<String, Object> b, Map<String, Object> o,
                                        List<Map<String, Object>> impossible,
                                        List<Map<String, Object>> losses,
                                        List<Map<String, Object>> missing) {
        String region = getStr(o, "region", "");
        if (!List.of("us", "ca", "uk", "au", "other").contains(region)) {
            missing.add(mapOf("mapping", "option region",
                    "why", "QuickBooks Online's invoice import differs by region (US sales tax cannot be imported; elsewhere every line needs a tax code): us, ca, uk, au or other"));
        }
        needOption(missing, o, "home_currency",
                "QuickBooks Online's invoice import carries no currency column, so every invoice must be in the company's home currency");
        String home = getStr(o, "home_currency", "");
        for (Map<String, Object> inv : listOfMaps(b, "invoices")) {
            String invId = getStr(inv, "id", "");
            String ccy = getStr(inv, "currency", "");
            if (!home.isEmpty() && !ccy.equals(home)) {
                impossible.add(mapOf("type", "invoices", "id", invId,
                        "why", "it is in " + ccy + " and the import carries the home currency " + home + " only; nothing here converts currency"));
            }
            List<Map<String, Object>> lines = listOfMaps(inv, "lines");
            if (lines.size() > 1000) {
                impossible.add(mapOf("type", "invoices", "id", invId,
                        "why", "it has " + lines.size() + " lines and one import file holds 1,000 rows"));
            }
            for (int i = 0; i < lines.size(); i++) {
                Map<String, Object> l = lines.get(i);
                Money z = zero(ccy);
                Money tax = (Money) get(l, "tax", z);
                if ("us".equals(region) && tax.compareTo(z) > 0) {
                    impossible.add(mapOf("type", "invoices", "id", invId,
                            "why", "line " + (i + 1) + " carries tax, and QuickBooks Online (US) cannot import invoices with sales tax"));
                }
                if (!"us".equals(region) && !region.isEmpty()) {
                    needMap(missing, o, "tax_codes", getStr(l, "tax_code", "none"), "invoices", invId);
                    if (tax.compareTo(z) > 0) {
                        losses.add(mapOf("kind", "tax_recomputed", "type", "invoices", "id", invId,
                                "why", "line " + (i + 1) + " carries " + amountText(tax)
                                        + " of tax; the import takes a tax code and QuickBooks computes the tax, which may differ"));
                    }
                }
                Money disc = (Money) get(l, "discount", z);
                if (disc.compareTo(z) > 0) {
                    losses.add(mapOf("kind", "discount_folded", "type", "invoices", "id", invId,
                            "why", "line " + (i + 1) + " has a discount, and the import takes no negative charges; the line is written at its discounted amount with no rate, and the discount itself is not carried"));
                }
                Object sf = get(l, "service_from", UNKNOWN);
                Object st = get(l, "service_to", UNKNOWN);
                if (isDate(st) && !isoDate(st).equals(isoDate(sf))) {
                    losses.add(mapOf("kind", "service_period", "type", "invoices", "id", invId,
                            "why", "line " + (i + 1) + " has a service period; the import carries one Service Date, so only its first day is written"));
                }
            }
        }
    }

    private static void planXero(Map<String, Object> b, Map<String, Object> o,
                                 List<Map<String, Object>> losses,
                                 List<Map<String, Object>> missing,
                                 String kind) {
        for (Map<String, Object> d : listOfMaps(b, kind)) {
            String dId = getStr(d, "id", "");
            String ccy = getStr(d, "currency", "");
            List<Map<String, Object>> lines = listOfMaps(d, "lines");
            for (int i = 0; i < lines.size(); i++) {
                Map<String, Object> l = lines.get(i);
                needMap(missing, o, "accounts", getStr(l, "category", "none"), kind, dId);
                needMap(missing, o, "tax_types", getStr(l, "tax_code", "none"), kind, dId);
                Money disc = (Money) get(l, "discount", zero(ccy));
                if (disc.compareTo(zero(ccy)) > 0) {
                    if (xeroPercent(l) == null) {
                        losses.add(mapOf("kind", "discount_percent", "type", kind, "id", dId,
                                "why", "line " + (i + 1) + "'s discount is not a whole percentage to two places of its price, and Xero takes Discount as one; Xero would compute a different line amount"));
                    }
                }
                if (isDate(get(l, "service_from", UNKNOWN))) {
                    losses.add(mapOf("kind", "service_period", "type", kind, "id", dId,
                            "why", "line " + (i + 1) + " has a service period, and the template has no column for one"));
                }
            }
        }
    }

    static String xeroPercent(Map<String, Object> l) {
        Money unitPrice = (Money) l.get("unit_price");
        BigDecimal q = toQuantityDecimal(l.get("quantity"));
        if (q == null) {
            return null;
        }
        int moneyScale = unitPrice.currency().minorDigits() + 4;
        BigDecimal gross = unitPrice.amount().multiply(q).setScale(moneyScale, RoundingMode.HALF_EVEN);
        Money z = zero(unitPrice.currency().code());
        Money disc = (Money) get(l, "discount", z);
        if (gross.signum() <= 0) {
            return null;
        }
        BigDecimal pct = disc.amount().multiply(BigDecimal.valueOf(100))
                .divide(gross, 2, RoundingMode.HALF_UP);
        BigDecimal stripped = pct.stripTrailingZeros();
        String text = stripped.scale() <= 0 ? stripped.toBigIntegerExact().toString() : stripped.toPlainString();
        BigDecimal back = gross.multiply(pct).divide(BigDecimal.valueOf(100), moneyScale, RoundingMode.HALF_EVEN);
        if (back.compareTo(disc.amount()) == 0) {
            return text;
        }
        return null;
    }

    private static void planStatement(Map<String, Object> b, Map<String, Object> o,
                                      List<Map<String, Object>> impossible,
                                      List<Map<String, Object>> missing) {
        String acct = getStr(o, "account", "");
        if (!"bank".equals(acct) && !"clearing".equals(acct)) {
            missing.add(mapOf("mapping", "option account",
                    "why", "a statement is one account's: \"bank\" (the payouts that reached it) or \"clearing\" (a processor balance: payments in; refunds, fees and payouts out)"));
        }
        needOption(missing, o, "currency", "a statement is in one account's currency");
        String ccy = getStr(o, "currency", "");
        Set<String> procs = new LinkedHashSet<>();
        for (String kind : List.of("payments", "refunds", "fees", "payouts")) {
            for (Map<String, Object> r : listOfMaps(b, kind)) {
                if ("bank".equals(acct) && !"payouts".equals(kind)) {
                    continue;
                }
                String rCcy = getStr(r, "currency", "");
                if (!ccy.isEmpty() && !rCcy.equals(ccy)) {
                    impossible.add(mapOf("type", kind, "id", getStr(r, "id", ""),
                            "why", "it is in " + rCcy + " and the statement is the " + ccy + " account's; nothing here converts currency"));
                }
                procs.add(getStr(r, "processor", ""));
            }
        }
        if ("clearing".equals(acct) && procs.size() > 1 && !o.containsKey("processor")) {
            List<String> sorted = new ArrayList<>(procs);
            Collections.sort(sorted);
            missing.add(mapOf("mapping", "option processor",
                    "why", "the records name " + procs.size() + " processors (" + String.join(", ", sorted) + "), and a clearing account is one processor's"));
        }
    }

    private static void planIif(Map<String, Object> b, Map<String, Object> o,
                                List<Map<String, Object>> impossible,
                                List<Map<String, Object>> losses,
                                List<Map<String, Object>> missing) {
        needOption(missing, o, "home_currency",
                "IIF carries amounts with no currency, so every record must be in the company file's home currency");
        String home = getStr(o, "home_currency", "");
        for (String kind : List.of("customers", "invoices", "credit_notes", "payments", "fees", "payouts")) {
            for (Map<String, Object> r : listOfMaps(b, kind)) {
                String rId = getStr(r, "id", "");
                if (!"customers".equals(kind) && !home.isEmpty() && !getStr(r, "currency", home).equals(home)) {
                    impossible.add(mapOf("type", kind, "id", rId,
                            "why", "it is in " + getStr(r, "currency", "") + " and an IIF file carries the home currency " + home + " only"));
                }
                for (String t : iifTexts(r, kind)) {
                    String bad = iifBadText(t);
                    if (!bad.isEmpty()) {
                        impossible.add(mapOf("type", kind, "id", rId, "why", bad));
                    }
                }
            }
        }
        for (String kind : List.of("invoices", "credit_notes")) {
            for (Map<String, Object> d : listOfMaps(b, kind)) {
                String dId = getStr(d, "id", "");
                String ccy = getStr(d, "currency", "");
                needMap(missing, o, "accounts", "receivable", kind, dId);
                List<Map<String, Object>> lines = listOfMaps(d, "lines");
                for (int i = 0; i < lines.size(); i++) {
                    Map<String, Object> l = lines.get(i);
                    needMap(missing, o, "income_accounts", getStr(l, "category", "none"), kind, dId);
                    if (((Money) get(l, "tax", zero(ccy))).compareTo(zero(ccy)) > 0) {
                        impossible.add(mapOf("type", kind, "id", dId,
                                "why", "line " + (i + 1) + " carries tax; a taxed IIF transaction needs sales-tax items and vendors, and Intuit's kit advises entering those in QuickBooks"));
                    }
                    if (((Money) get(l, "discount", zero(ccy))).compareTo(zero(ccy)) > 0) {
                        losses.add(mapOf("kind", "discount_folded", "type", kind, "id", dId,
                                "why", "line " + (i + 1) + " has a discount; the split is written at the discounted amount with no price, and the discount itself is not carried"));
                    }
                }
            }
        }
        for (Map<String, Object> pay : listOfMaps(b, "payments")) {
            String payId = getStr(pay, "id", "");
            needMap(missing, o, "accounts", "receivable", "payments", payId);
            needMap(missing, o, "accounts", "undeposited_funds", "payments", payId);
            if (!getList(pay, "allocations").isEmpty()) {
                losses.add(mapOf("kind", "payment_link", "type", "payments", "id", payId,
                        "why", "IIF cannot link a payment to the invoices it pays (Intuit's IIF manual); the payment imports against Accounts Receivable unapplied"));
            }
        }
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            String poId = getStr(po, "id", "");
            needMap(missing, o, "accounts", "bank", "payouts", poId);
            List<Object> poPays = getList(po, "payments");
            List<Object> poFees = getList(po, "fees");
            List<Object> poRefs = getList(po, "refunds");
            if (!poPays.isEmpty()) {
                needMap(missing, o, "accounts", "undeposited_funds", "payouts", poId);
            }
            if (!poFees.isEmpty()) {
                needMap(missing, o, "accounts", "processor_fees", "payouts", poId);
            }
            if (!poRefs.isEmpty()) {
                impossible.add(mapOf("type", "payouts", "id", poId,
                        "why", "it nets refunds, and refunds have no IIF form here (Intuit's kit has no refund example)"));
            }
            if (poPays.isEmpty() && poFees.isEmpty()) {
                impossible.add(mapOf("type", "payouts", "id", poId,
                        "why", "a deposit is written from the payments it carries, and this payout lists none"));
            }
        }
    }

    private static List<String> iifTexts(Map<String, Object> r, String kind) {
        List<String> out = new ArrayList<>();
        for (String f : List.of("id", "name", "number", "memo", "reference", "description", "email", "processor")) {
            Object v = get(r, f, UNKNOWN);
            if (v instanceof String s) {
                out.add(s);
            }
        }
        if ("invoices".equals(kind) || "credit_notes".equals(kind)) {
            for (Map<String, Object> l : listOfMaps(r, "lines")) {
                out.add(getStr(l, "description", ""));
            }
        }
        return out;
    }

    static String iifBadText(String t) {
        byte[] bytes = t.getBytes(StandardCharsets.UTF_8);
        for (byte b : bytes) {
            int c = b & 0xFF;
            if (c < 32 || c > 126) {
                return "'" + t + "' holds a byte IIF's ASCII text cannot carry (" + c + "): a tab, a line break or a character outside ASCII";
            }
            if (c == 34) {
                return "'" + t + "' holds a double quote, which a spreadsheet reading an IIF file takes as quoting";
            }
        }
        return "";
    }

    private static String csvCell(Object val) {
        String s = val == null ? "" : String.valueOf(val);
        boolean quote = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == ',' || c == '"' || c == '\r' || c == '\n') {
                quote = true;
                break;
            }
        }
        if (!quote) {
            return s;
        }
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    private static String csvLine(List<?> cells, String lineEnd) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(csvCell(cells.get(i)));
        }
        sb.append(lineEnd);
        return sb.toString();
    }

    private static String csv(List<String> header, List<List<String>> rows, String lineEnd, boolean bom) {
        StringBuilder out = new StringBuilder();
        if (bom) {
            out.append('\uFEFF');
        }
        out.append(csvLine(header, lineEnd));
        for (List<String> r : rows) {
            out.append(csvLine(r, lineEnd));
        }
        return out.toString();
    }

    private static Map<String, Object> fileEntry(String name, String text, int rows, String format) {
        return mapOf("name", name, "text", text, "rows", rows, "format", format);
    }

    private static String customerName(Map<String, Object> b, String id) {
        for (Map<String, Object> c : listOfMaps(b, "customers")) {
            if (id.equals(getStr(c, "id", ""))) {
                return getStr(c, "name", "");
            }
        }
        return "";
    }

    private static String payoutOf(Map<String, Object> b, String field, String id) {
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            for (Object x : getList(po, field)) {
                if (id.equals(String.valueOf(x))) {
                    return getStr(po, "id", "");
                }
            }
        }
        return "";
    }

    private static Money sumMoney(List<Money> list, String ccy) {
        Money s = zero(ccy);
        for (Money m : list) {
            s = s.add(m);
        }
        return s;
    }

    private static Map<String, Object> recordEntry(String kind, String id, String number, String file, String key) {
        return mapOf("type", kind, "id", id, "number", number, "file", file, "key", key);
    }

    private static String seqName(String stem, int n) {
        String s = Integer.toString(n);
        while (s.length() < 3) {
            s = "0" + s;
        }
        return stem + "_" + s + ".csv";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> renderGeneral(Map<String, Object> b, Map<String, Object> o) {
        String le = getStr(o, "line_end", "\r\n");
        boolean bom = Boolean.TRUE.equals(get(o, "bom", false));
        List<Map<String, Object>> files = new ArrayList<>();
        List<Map<String, Object>> recs = new ArrayList<>();

        List<List<String>> rows = new ArrayList<>();
        for (Map<String, Object> c : listOfMaps(b, "customers")) {
            Map<String, Object> a = c.get("address") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
            String cid = getStr(c, "id", "");
            rows.add(List.of(cid, getStr(c, "name", ""), getStr(c, "email", ""),
                    getStr(a, "line1", ""), getStr(a, "line2", ""), getStr(a, "city", ""),
                    getStr(a, "region", ""), getStr(a, "postal_code", ""), getStr(a, "country", "")));
            recs.add(recordEntry("customers", cid, "", "customers.csv", cid));
        }
        files.add(fileEntry("customers.csv", csv(List.of("customer_id", "name", "email",
                "address_line1", "address_line2", "city", "region", "postal_code", "country"), rows, le, bom), rows.size(), "csv"));

        for (String kind : List.of("invoices", "credit_notes")) {
            String key = "credit_notes".equals(kind) ? "credit_note_id" : "invoice_id";
            List<List<String>> heads = new ArrayList<>();
            List<List<String>> lines = new ArrayList<>();
            for (Map<String, Object> d : listOfMaps(b, kind)) {
                String did = getStr(d, "id", "");
                String ccy = getStr(d, "currency", "");
                Money sub = zero(ccy);
                Money tax = zero(ccy);
                List<Map<String, Object>> dLines = listOfMaps(d, "lines");
                for (int i = 0; i < dLines.size(); i++) {
                    Map<String, Object> l = dLines.get(i);
                    Money amt = (Money) l.get("amount");
                    Money t = (Money) get(l, "tax", zero(ccy));
                    sub = sub.add(amt);
                    tax = tax.add(t);
                    Object discObj = get(l, "discount", UNKNOWN);
                    String discStr = discObj == UNKNOWN ? "" : amountText((Money) discObj);
                    lines.add(List.of(did, getStr(l, "id", ""), Integer.toString(i + 1), getStr(l, "description", ""),
                            numText(l.get("quantity")), fullText((Money) l.get("unit_price")), discStr,
                            amountText(amt), amountText(t), getStr(l, "tax_code", ""),
                            getStr(l, "category", ""), getStr(l, "item", ""),
                            isoDate(get(l, "service_from", UNKNOWN)), isoDate(get(l, "service_to", UNKNOWN))));
                }
                List<String> row = new ArrayList<>(List.of(did, getStr(d, "number", ""), getStr(d, "customer", ""),
                        isoDate(d.get("issue_date")), isoDate(get(d, "due_date", UNKNOWN)), ccy,
                        amountText(sub), amountText(tax), amountText((Money) d.get("total")), getStr(d, "memo", "")));
                if ("credit_notes".equals(kind)) {
                    row.add(getStr(d, "applies_to", ""));
                }
                heads.add(row);
                recs.add(recordEntry(kind, did, getStr(d, "number", ""), kind + ".csv", did));
            }
            List<String> h = new ArrayList<>(List.of(key, "number", "customer_id", "issue_date", "due_date",
                    "currency", "subtotal", "tax_total", "total", "memo"));
            if ("credit_notes".equals(kind)) {
                h.add("applies_to_invoice_id");
            }
            files.add(fileEntry(kind + ".csv", csv(h, heads, le, bom), heads.size(), "csv"));
            files.add(fileEntry(kind.substring(0, kind.length() - 1) + "_lines.csv",
                    csv(List.of(key, "line_id", "line_no", "description", "quantity", "unit_price", "discount",
                            "amount", "tax", "tax_code", "category", "item", "service_from", "service_to"),
                            lines, le, bom), lines.size(), "csv"));
        }

        List<List<String>> pays = new ArrayList<>();
        List<List<String>> allocs = new ArrayList<>();
        for (Map<String, Object> p : listOfMaps(b, "payments")) {
            String pid = getStr(p, "id", "");
            String ccy = getStr(p, "currency", "");
            Money amt = (Money) p.get("amount");
            Money allocated = zero(ccy);
            for (Map<String, Object> a : listOfMaps(p, "allocations")) {
                Money aAmt = (Money) a.get("amount");
                allocated = allocated.add(aAmt);
                allocs.add(List.of(pid, getStr(a, "invoice", ""), ccy, amountText(aAmt)));
            }
            pays.add(List.of(pid, getStr(p, "customer", ""), isoDate(p.get("date")), ccy,
                    amountText(amt), amountText(allocated), amountText(amt.subtract(allocated)),
                    getStr(p, "method", ""), getStr(p, "reference", ""), getStr(p, "processor", ""),
                    payoutOf(b, "payments", pid)));
            recs.add(recordEntry("payments", pid, "", "payments.csv", pid));
        }
        files.add(fileEntry("payments.csv", csv(List.of("payment_id", "customer_id", "date", "currency",
                "gross_amount", "allocated", "unallocated", "method", "reference", "processor", "payout_id"),
                pays, le, bom), pays.size(), "csv"));
        files.add(fileEntry("payment_allocations.csv", csv(List.of("payment_id", "invoice_id", "currency", "amount"),
                allocs, le, bom), allocs.size(), "csv"));

        rows = new ArrayList<>();
        for (Map<String, Object> r : listOfMaps(b, "refunds")) {
            String rid = getStr(r, "id", "");
            rows.add(List.of(rid, getStr(r, "customer", ""), isoDate(r.get("date")), getStr(r, "currency", ""),
                    amountText((Money) r.get("amount")), getStr(r, "payment", ""), getStr(r, "credit_note", ""),
                    getStr(r, "reference", ""), getStr(r, "processor", ""), payoutOf(b, "refunds", rid)));
            recs.add(recordEntry("refunds", rid, "", "refunds.csv", rid));
        }
        files.add(fileEntry("refunds.csv", csv(List.of("refund_id", "customer_id", "date", "currency", "amount",
                "payment_id", "credit_note_id", "reference", "processor", "payout_id"), rows, le, bom), rows.size(), "csv"));

        rows = new ArrayList<>();
        for (Map<String, Object> f : listOfMaps(b, "fees")) {
            String fid = getStr(f, "id", "");
            rows.add(List.of(fid, isoDate(f.get("date")), getStr(f, "currency", ""),
                    amountText((Money) f.get("amount")), getStr(f, "processor", ""), getStr(f, "payment", ""),
                    payoutOf(b, "fees", fid), getStr(f, "description", "")));
            recs.add(recordEntry("fees", fid, "", "fees.csv", fid));
        }
        files.add(fileEntry("fees.csv", csv(List.of("fee_id", "date", "currency", "amount",
                "processor", "payment_id", "payout_id", "description"), rows, le, bom), rows.size(), "csv"));

        rows = new ArrayList<>();
        List<List<String>> items = new ArrayList<>();
        Map<String, Map<String, Object>> paysBy = byId(listOfMaps(b, "payments"));
        Map<String, Map<String, Object>> refsBy = byId(listOfMaps(b, "refunds"));
        Map<String, Map<String, Object>> feesBy = byId(listOfMaps(b, "fees"));
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            String poid = getStr(po, "id", "");
            String ccy = getStr(po, "currency", "");
            List<Money> g = new ArrayList<>();
            for (Object idObj : getList(po, "payments")) {
                String id = String.valueOf(idObj);
                Money m = (Money) paysBy.get(id).get("amount");
                g.add(m);
                items.add(List.of(poid, "payment", id, ccy, amountText(m)));
            }
            List<Money> rf = new ArrayList<>();
            for (Object idObj : getList(po, "refunds")) {
                String id = String.valueOf(idObj);
                Money m = (Money) refsBy.get(id).get("amount");
                rf.add(m);
                items.add(List.of(poid, "refund", id, ccy, amountText(negate(m))));
            }
            List<Money> fe = new ArrayList<>();
            for (Object idObj : getList(po, "fees")) {
                String id = String.valueOf(idObj);
                Money m = (Money) feesBy.get(id).get("amount");
                fe.add(m);
                items.add(List.of(poid, "fee", id, ccy, amountText(negate(m))));
            }
            rows.add(List.of(poid, isoDate(po.get("date")), ccy,
                    amountText(sumMoney(g, ccy)), amountText(sumMoney(rf, ccy)), amountText(sumMoney(fe, ccy)),
                    amountText((Money) po.get("amount")), getStr(po, "processor", ""), getStr(po, "reference", "")));
            recs.add(recordEntry("payouts", poid, "", "payouts.csv", poid));
        }
        files.add(fileEntry("payouts.csv", csv(List.of("payout_id", "date", "currency", "gross_payments",
                "refunds", "fees", "net_amount", "processor", "reference"), rows, le, bom), rows.size(), "csv"));
        files.add(fileEntry("payout_items.csv", csv(List.of("payout_id", "item_type", "item_id", "currency",
                "effect_on_payout"), items, le, bom), items.size(), "csv"));

        rows = new ArrayList<>();
        for (String kind : RECORD_KINDS) {
            for (Map<String, Object> r : listOfMaps(b, kind)) {
                if (r.get("external") instanceof Map<?, ?> ext) {
                    List<String> keys = new ArrayList<>();
                    for (Object k : ext.keySet()) {
                        keys.add(String.valueOf(k));
                    }
                    Collections.sort(keys);
                    for (String k : keys) {
                        rows.add(List.of(kind, getStr(r, "id", ""), k, String.valueOf(ext.get(k))));
                    }
                }
            }
        }
        files.add(fileEntry("external_references.csv", csv(List.of("record_type", "record_id", "key", "value"),
                rows, le, bom), rows.size(), "csv"));
        files.add(fileEntry("README.txt", generalReadme(le), 0, "text"));
        return mapOf("files", files, "records", recs, "date_format", "YYYY-MM-DD");
    }

    private static String generalReadme(String le) {
        List<String> t = List.of(
                "Accounting export (gBASIC acctexport, profile general/" + VERSION + ")",
                "",
                "Revenue is the invoices (invoices.csv, invoice_lines.csv), less credit notes.",
                "Payments settle invoices; they are not revenue. Their allocations to invoices",
                "are in payment_allocations.csv, and any unallocated part is shown.",
                "Refunds return money; fees are what a payment processor withheld (an expense);",
                "a payout is a transfer of what was left to the bank, not new revenue.",
                "payout_items.csv lists what each payout contains: its net is its payments",
                "less its refunds and fees.",
                "",
                "Amounts are exact decimals in the currency named on each row, at the",
                "currency's minor unit; unit prices keep every digit they hold. Dates are",
                "YYYY-MM-DD. Nothing has been converted between currencies, and no account",
                "codes, tax treatments or journal entries have been assigned.",
                "",
                "manifest.json lists every record, file, count, total and checksum in this batch.");
        return String.join(le, t) + le;
    }

    private static Map<String, Object> renderQboInvoices(Map<String, Object> b, Map<String, Object> o) {
        String region = getStr(o, "region", "");
        String fmt = getStr(o, "date_format", "us".equals(region) ? "MM/DD/YYYY" : "DD/MM/YYYY");
        List<String> head = new ArrayList<>(List.of("InvoiceNo", "Customer", "InvoiceDate", "DueDate", "Terms", "Memo",
                "Item(Product/Service)", "ItemDescription", "ItemQuantity", "ItemRate", "ItemAmount", "Service Date"));
        if (!"us".equals(region)) {
            head.add("ItemTaxCode");
        }
        List<Map<String, Object>> files = new ArrayList<>();
        List<Map<String, Object>> recs = new ArrayList<>();
        List<List<String>> chunk = new ArrayList<>();
        int chunkInvoices = 0;
        int n = 1;
        for (Map<String, Object> inv : listOfMaps(b, "invoices")) {
            String ccy = getStr(inv, "currency", "");
            String num = getStr(inv, "number", "");
            String invId = getStr(inv, "id", "");
            List<List<String>> rows = new ArrayList<>();
            for (Map<String, Object> l : listOfMaps(inv, "lines")) {
                Money disc = (Money) get(l, "discount", zero(ccy));
                String rate = disc.compareTo(zero(ccy)) > 0 ? "" : fullText((Money) l.get("unit_price"));
                String item = getStr(l, "item", "");
                Object mappedItem = mapped(o, "items", item);
                if (mappedItem != UNKNOWN) {
                    item = String.valueOf(mappedItem);
                }
                List<String> r = new ArrayList<>(List.of(num, qboCustomer(b, o, getStr(inv, "customer", "")),
                        dateAs(inv.get("issue_date"), fmt), dateAs(inv.get("due_date"), fmt), "",
                        getStr(inv, "memo", ""), item, getStr(l, "description", ""),
                        numText(l.get("quantity")), rate, amountText((Money) l.get("amount")),
                        dateAs(get(l, "service_from", UNKNOWN), fmt)));
                if (!"us".equals(region)) {
                    r.add(String.valueOf(mapped(o, "tax_codes", getStr(l, "tax_code", "none"))));
                }
                rows.add(r);
            }
            if (chunkInvoices == 100 || chunk.size() + rows.size() > 1000) {
                files.add(fileEntry(seqName("qbo_invoices", n), csv(head, chunk, "\r\n", false), chunk.size(), "csv"));
                n++;
                chunk = new ArrayList<>();
                chunkInvoices = 0;
            }
            chunk.addAll(rows);
            chunkInvoices++;
            recs.add(recordEntry("invoices", invId, num, seqName("qbo_invoices", n), num));
        }
        if (!chunk.isEmpty()) {
            files.add(fileEntry(seqName("qbo_invoices", n), csv(head, chunk, "\r\n", false), chunk.size(), "csv"));
        }
        return mapOf("files", files, "records", recs, "date_format", fmt);
    }

    private static String qboCustomer(Map<String, Object> b, Map<String, Object> o, String id) {
        Object m = mapped(o, "customers", id);
        return m != UNKNOWN ? String.valueOf(m) : customerName(b, id);
    }

    private record Movement(LocalDate date, int order, String id, String kind, Money amount, String payee, String description) {}

    private static List<Movement> movements(Map<String, Object> b, Map<String, Object> o) {
        String acct = getStr(o, "account", "");
        String ccy = getStr(o, "currency", "");
        String proc = getStr(o, "processor", "");
        Map<String, Integer> orderMap = Map.of("payments", 1, "refunds", 2, "fees", 3, "payouts", 4);
        List<Movement> out = new ArrayList<>();
        for (String kind : List.of("payments", "refunds", "fees", "payouts")) {
            if ("bank".equals(acct) && !"payouts".equals(kind)) {
                continue;
            }
            for (Map<String, Object> r : listOfMaps(b, kind)) {
                if (!ccy.equals(getStr(r, "currency", ""))) {
                    continue;
                }
                if (!proc.isEmpty() && !proc.equals(getStr(r, "processor", ""))) {
                    continue;
                }
                String id = getStr(r, "id", "");
                Money amt = (Money) r.get("amount");
                String payee;
                String desc;
                switch (kind) {
                    case "payments" -> {
                        payee = customerName(b, getStr(r, "customer", ""));
                        desc = "Payment received " + getStr(r, "reference", id);
                    }
                    case "refunds" -> {
                        amt = negate(amt);
                        payee = customerName(b, getStr(r, "customer", ""));
                        desc = "Refund " + getStr(r, "reference", id);
                    }
                    case "fees" -> {
                        amt = negate(amt);
                        payee = getStr(r, "processor", "");
                        desc = "Processor fee " + getStr(r, "description", id);
                    }
                    default -> {
                        payee = getStr(r, "processor", "");
                        if ("clearing".equals(acct)) {
                            amt = negate(amt);
                            desc = "Payout to bank " + getStr(r, "reference", id);
                        } else {
                            desc = "Payout from " + getStr(r, "processor", "processor") + " " + getStr(r, "reference", id);
                        }
                    }
                }
                out.add(new Movement(toLocalDate(r.get("date")), orderMap.get(kind), id, kind, amt, payee, desc));
            }
        }
        out.sort(Comparator.comparing(Movement::date).thenComparingInt(Movement::order).thenComparing(Movement::id));
        return out;
    }

    private static Map<String, Object> renderStatement(Map<String, Object> b, Map<String, Object> o, String id) {
        String fmt = getStr(o, "date_format", "DD/MM/YYYY");
        List<Movement> moves = movements(b, o);
        List<List<String>> rows = new ArrayList<>();
        List<Map<String, Object>> recs = new ArrayList<>();
        String name = id.replace(".", "_") + "_" + getStr(o, "account", "") + ".csv";
        for (Movement m : moves) {
            if ("qbo.bank".equals(id)) {
                rows.add(List.of(dateAs(m.date, fmt), m.description, amountText(m.amount)));
            } else {
                rows.add(List.of(dateAs(m.date, fmt), amountText(m.amount), m.payee, m.description, m.id));
            }
            recs.add(recordEntry(m.kind, m.id, "", name, m.id));
        }
        List<String> head = "qbo.bank".equals(id)
                ? List.of("Date", "Description", "Amount")
                : List.of("Date", "Amount", "Payee", "Description", "Reference");
        return mapOf("files", List.of(fileEntry(name, csv(head, rows, "\r\n", false), rows.size(), "csv")),
                "records", recs, "date_format", fmt);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> renderXero(Map<String, Object> b, Map<String, Object> o, String kind) {
        List<String> head = List.of("*ContactName", "EmailAddress", "POAddressLine1", "POAddressLine2",
                "POAddressLine3", "POAddressLine4", "POCity", "PORegion", "POPostalCode", "POCountry",
                "*InvoiceNumber", "Reference", "*InvoiceDate", "*DueDate", "Total", "InventoryItemCode",
                "*Description", "*Quantity", "*UnitAmount", "Discount", "*AccountCode", "*TaxType", "TaxAmount",
                "TrackingName1", "TrackingOption1", "TrackingName2", "TrackingOption2", "Currency", "BrandingTheme");
        String stem = "credit_notes".equals(kind) ? "xero_credit_notes" : "xero_sales_invoices";
        String sign = "credit_notes".equals(kind) ? "-" : "";
        Map<String, Map<String, Object>> customers = byId(listOfMaps(b, "customers"));
        List<Map<String, Object>> files = new ArrayList<>();
        List<Map<String, Object>> recs = new ArrayList<>();
        List<List<String>> chunk = new ArrayList<>();
        int n = 1;
        for (Map<String, Object> d : listOfMaps(b, kind)) {
            String did = getStr(d, "id", "");
            String num = getStr(d, "number", "");
            String ccy = getStr(d, "currency", "");
            Map<String, Object> c = customers.get(getStr(d, "customer", ""));
            Map<String, Object> a = c.get("address") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
            List<List<String>> rows = new ArrayList<>();
            for (Map<String, Object> l : listOfMaps(d, "lines")) {
                String pct = "";
                if (((Money) get(l, "discount", zero(ccy))).compareTo(zero(ccy)) > 0) {
                    String xp = xeroPercent(l);
                    pct = xp == null ? "" : xp;
                }
                String item = getStr(l, "item", "");
                Object mappedItem = mapped(o, "items", item);
                if (mappedItem != UNKNOWN) {
                    item = String.valueOf(mappedItem);
                }
                rows.add(List.of(getStr(c, "name", ""), getStr(c, "email", ""),
                        getStr(a, "line1", ""), getStr(a, "line2", ""), "", "",
                        getStr(a, "city", ""), getStr(a, "region", ""), getStr(a, "postal_code", ""), getStr(a, "country", ""),
                        num, did, dateAs(d.get("issue_date"), "DD/MM/YYYY"),
                        dateAs(get(d, "due_date", d.get("issue_date")), "DD/MM/YYYY"), "", item,
                        getStr(l, "description", ""), numText(l.get("quantity")),
                        sign + fullText((Money) l.get("unit_price")), pct,
                        String.valueOf(mapped(o, "accounts", getStr(l, "category", "none"))),
                        String.valueOf(mapped(o, "tax_types", getStr(l, "tax_code", "none"))),
                        amountText((Money) get(l, "tax", zero(ccy))), "", "", "", "", ccy, ""));
            }
            if (!chunk.isEmpty() && chunk.size() + rows.size() > 500) {
                files.add(fileEntry(seqName(stem, n), csv(head, chunk, "\r\n", false), chunk.size(), "csv"));
                n++;
                chunk = new ArrayList<>();
            }
            chunk.addAll(rows);
            recs.add(recordEntry(kind, did, num, seqName(stem, n), num));
        }
        if (!chunk.isEmpty()) {
            files.add(fileEntry(seqName(stem, n), csv(head, chunk, "\r\n", false), chunk.size(), "csv"));
        }
        return mapOf("files", files, "records", recs, "date_format", "DD/MM/YYYY");
    }

    private static String iifLine(List<String> fields) {
        return String.join("\t", fields) + "\r\n";
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> renderIif(Map<String, Object> b, Map<String, Object> o) {
        Map<String, Object> mappings = o.get("mappings") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        Map<String, Object> acc = mappings.get("accounts") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
        StringBuilder out = new StringBuilder();
        List<Map<String, Object>> recs = new ArrayList<>();
        String name = "qbd.iif";
        int rows = 0;

        List<Map<String, Object>> customers = listOfMaps(b, "customers");
        if (!Boolean.FALSE.equals(get(o, "customers", true)) && !customers.isEmpty()) {
            out.append(iifLine(List.of("!CUST", "NAME", "BADDR1", "BADDR2", "BADDR3", "BADDR4", "EMAIL")));
            for (Map<String, Object> c : customers) {
                Map<String, Object> a = c.get("address") instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
                String addr3 = FinioIso20022.trimAscii(getStr(a, "city", "") + " " + getStr(a, "region", "") + " " + getStr(a, "postal_code", ""));
                String cname = getStr(c, "name", "");
                out.append(iifLine(List.of("CUST", cname, getStr(a, "line1", ""), getStr(a, "line2", ""),
                        addr3, getStr(a, "country", ""), getStr(c, "email", ""))));
                recs.add(recordEntry("customers", getStr(c, "id", ""), "", name, cname));
                rows++;
            }
        }

        String trnsHead = iifLine(List.of("!TRNS", "TRNSID", "TRNSTYPE", "DATE", "ACCNT", "NAME", "AMOUNT", "DOCNUM", "MEMO", "DUEDATE"));
        String splHead = iifLine(List.of("!SPL", "SPLID", "TRNSTYPE", "DATE", "ACCNT", "NAME", "AMOUNT", "DOCNUM", "MEMO", "QNTY", "PRICE", "INVITEM"));
        String endHead = iifLine(List.of("!ENDTRNS"));
        boolean wroteHead = false;

        for (String kind : List.of("invoices", "credit_notes")) {
            String typeName = "credit_notes".equals(kind) ? "CREDIT MEMO" : "INVOICE";
            int s = "credit_notes".equals(kind) ? -1 : 1;
            for (Map<String, Object> d : listOfMaps(b, kind)) {
                if (!wroteHead) {
                    out.append(trnsHead).append(splHead).append(endHead);
                    wroteHead = true;
                }
                String date = dateAs(d.get("issue_date"), "M/D/YYYY");
                String cust = customerName(b, getStr(d, "customer", ""));
                String num = getStr(d, "number", "");
                String ccy = getStr(d, "currency", "");
                Money total = (Money) d.get("total");
                if (s < 0) {
                    total = negate(total);
                }
                out.append(iifLine(List.of("TRNS", "", typeName, date, String.valueOf(acc.get("receivable")), cust,
                        amountText(total), num, getStr(d, "memo", ""), dateAs(get(d, "due_date", UNKNOWN), "M/D/YYYY"))));
                for (Map<String, Object> l : listOfMaps(d, "lines")) {
                    Money lAmt = (Money) l.get("amount");
                    Money amt = s < 0 ? lAmt : negate(lAmt);
                    BigDecimal qDec = toQuantityDecimal(l.get("quantity"));
                    BigDecimal qty = s < 0 ? qDec : qDec.negate();
                    String price = ((Money) get(l, "discount", zero(ccy))).compareTo(zero(ccy)) > 0
                            ? "" : fullText((Money) l.get("unit_price"));
                    String item = getStr(l, "item", "");
                    Object mappedItem = mapped(o, "items", item);
                    if (mappedItem != UNKNOWN) {
                        item = String.valueOf(mappedItem);
                    }
                    out.append(iifLine(List.of("SPL", "", typeName, date,
                            String.valueOf(mapped(o, "income_accounts", getStr(l, "category", "none"))), "",
                            amountText(amt), num, getStr(l, "description", ""), numText(qty), price, item)));
                }
                out.append(iifLine(List.of("ENDTRNS")));
                recs.add(recordEntry(kind, getStr(d, "id", ""), num, name, num));
                rows++;
            }
        }

        for (Map<String, Object> p : listOfMaps(b, "payments")) {
            if (!wroteHead) {
                out.append(trnsHead).append(splHead).append(endHead);
                wroteHead = true;
            }
            String pid = getStr(p, "id", "");
            String date = dateAs(p.get("date"), "M/D/YYYY");
            String cust = customerName(b, getStr(p, "customer", ""));
            String ref = getStr(p, "reference", pid);
            Money amt = (Money) p.get("amount");
            out.append(iifLine(List.of("TRNS", "", "PAYMENT", date, String.valueOf(acc.get("undeposited_funds")),
                    cust, amountText(amt), ref, "Payment " + pid, "")));
            out.append(iifLine(List.of("SPL", "", "PAYMENT", date, String.valueOf(acc.get("receivable")),
                    cust, amountText(negate(amt)), ref, "", "", "", "")));
            out.append(iifLine(List.of("ENDTRNS")));
            recs.add(recordEntry("payments", pid, "", name, ref));
            rows++;
        }

        Map<String, Map<String, Object>> pays = byId(listOfMaps(b, "payments"));
        Map<String, Map<String, Object>> fees = byId(listOfMaps(b, "fees"));
        for (Map<String, Object> po : listOfMaps(b, "payouts")) {
            if (!wroteHead) {
                out.append(trnsHead).append(splHead).append(endHead);
                wroteHead = true;
            }
            String poid = getStr(po, "id", "");
            String date = dateAs(po.get("date"), "M/D/YYYY");
            String ref = getStr(po, "reference", poid);
            Money amt = (Money) po.get("amount");
            out.append(iifLine(List.of("TRNS", "", "DEPOSIT", date, String.valueOf(acc.get("bank")), "",
                    amountText(amt), ref, "Payout " + poid, "")));
            for (Object idObj : getList(po, "payments")) {
                String id = String.valueOf(idObj);
                Map<String, Object> pp = pays.get(id);
                out.append(iifLine(List.of("SPL", "", "DEPOSIT", date, String.valueOf(acc.get("undeposited_funds")),
                        customerName(b, getStr(pp, "customer", "")), amountText(negate((Money) pp.get("amount"))),
                        ref, "Payment " + id, "", "", "")));
            }
            for (Object idObj : getList(po, "fees")) {
                String id = String.valueOf(idObj);
                out.append(iifLine(List.of("SPL", "", "DEPOSIT", date, String.valueOf(acc.get("processor_fees")), "",
                        amountText((Money) fees.get(id).get("amount")), ref, "Processor fee " + id, "", "", "")));
                recs.add(recordEntry("fees", id, "", name, ref));
            }
            out.append(iifLine(List.of("ENDTRNS")));
            recs.add(recordEntry("payouts", poid, "", name, ref));
            rows++;
        }
        return mapOf("files", List.of(fileEntry(name, out.toString(), rows, "iif")),
                "records", recs, "date_format", "M/D/YYYY");
    }

    public static Map<String, Object> render(Map<String, Object> b, String profileId) {
        return render(b, profileId, null);
    }

    @SuppressWarnings("unchecked")
    public static Map<String, Object> render(Map<String, Object> b, String profileId, Map<String, Object> options) {
        String id = checkProfile(profileId);
        Map<String, Object> o = opts(id, options);
        Map<String, Object> pl = plan(b, id, o);
        if (!Boolean.TRUE.equals(pl.get("valid"))) {
            List<String> whys = new ArrayList<>();
            for (Map<String, Object> pr : (List<Map<String, Object>>) pl.get("problems")) {
                whys.add(pr.get("type") + " '" + pr.get("id") + "' " + pr.get("field") + ": " + pr.get("why"));
            }
            throw refuse("render", whys.size() + " problem(s) in the bundle: " + String.join("; ", whys));
        }
        for (Map<String, Object> u : (List<Map<String, Object>>) pl.get("unsupported")) {
            if (!Boolean.TRUE.equals(u.get("skipped"))) {
                String why = getStr(u, "why", "");
                List<String> ids = (List<String>) u.get("ids");
                throw refuse("render", "the profile '" + id + "' does not carry " + u.get("type")
                        + " (" + String.join(", ", ids) + ")" + why
                        + "; list \"" + u.get("type") + "\" in `skip` to leave them out, and the manifest will say so");
            }
        }
        List<Map<String, Object>> missing = (List<Map<String, Object>>) pl.get("missing_mappings");
        if (!missing.isEmpty()) {
            Set<String> whys = new LinkedHashSet<>();
            for (Map<String, Object> m : missing) {
                Object w = get(m, "why", UNKNOWN);
                String tail = w != UNKNOWN ? String.valueOf(w)
                        : " (for " + getStr(m, "type", "") + " '" + getStr(m, "id", "") + "')";
                whys.add(m.get("mapping") + tail);
            }
            throw refuse("render", "the profile '" + id + "' needs what the bundle cannot supply: " + String.join("; ", whys));
        }
        List<Map<String, Object>> impossible = (List<Map<String, Object>>) pl.get("impossible");
        if (!impossible.isEmpty()) {
            List<String> whys = new ArrayList<>();
            for (Map<String, Object> m : impossible) {
                whys.add(m.get("type") + " '" + m.get("id") + "': " + m.get("why"));
            }
            throw refuse("render", "cannot be written as '" + id + "': " + String.join("; ", whys));
        }
        List<Object> allowed = getList(o, "allow_lossy");
        for (Map<String, Object> l : (List<Map<String, Object>>) pl.get("losses")) {
            if (!allowed.contains(l.get("kind"))) {
                throw refuse("render", "writing '" + id + "' would lose something: " + l.get("type")
                        + " '" + l.get("id") + "': " + l.get("why")
                        + ". Name \"" + l.get("kind") + "\" in `allow_lossy` to accept that loss; it is recorded in the manifest");
            }
        }

        List<Object> skip = getList(o, "skip");
        Map<String, Object> view = new LinkedHashMap<>(b);
        for (Object kObj : skip) {
            String k = String.valueOf(kObj);
            if (view.containsKey(k)) {
                view.put(k, List.of());
            }
        }
        if ("qbd.iif".equals(id) && skip.contains("fees")) {
            List<Map<String, Object>> kept = new ArrayList<>();
            for (Map<String, Object> fe : listOfMaps(b, "fees")) {
                if (inAnyPayout(b, "fees", getStr(fe, "id", ""))) {
                    kept.add(fe);
                }
            }
            view.put("fees", kept);
        }

        Map<String, Object> r = switch (id) {
            case "general" -> renderGeneral(view, o);
            case "qbo.invoices" -> renderQboInvoices(view, o);
            case "qbo.bank", "xero.bank" -> renderStatement(view, o, id);
            case "xero.invoices" -> renderXero(view, o, "invoices");
            case "xero.credit_notes" -> renderXero(view, o, "credit_notes");
            default -> renderIif(view, o);
        };
        return finish(b, view, id, o, pl, r);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> finish(Map<String, Object> b, Map<String, Object> view, String id,
                                              Map<String, Object> o, Map<String, Object> pl, Map<String, Object> r) {
        List<Map<String, Object>> rFiles = (List<Map<String, Object>>) r.get("files");
        List<Map<String, Object>> rRecs = (List<Map<String, Object>>) r.get("records");
        List<Map<String, Object>> files = new ArrayList<>();
        List<String> digest = new ArrayList<>();
        digest.add(id + "/" + VERSION);
        for (Map<String, Object> f : rFiles) {
            String text = (String) f.get("text");
            String h = sha256Hex(text);
            files.add(mapOf("name", f.get("name"), "format", f.get("format"), "rows", f.get("rows"),
                    "bytes", text.getBytes(StandardCharsets.UTF_8).length, "sha256", h));
            digest.add(f.get("name") + " " + h);
        }
        String batch = getStr(o, "batch_id", "");
        if (batch.isEmpty()) {
            batch = "ax-" + sha256Hex(String.join("\n", digest)).substring(0, 16);
        }
        Map<String, Object> counts = new LinkedHashMap<>();
        List<Map<String, Object>> totals = new ArrayList<>();
        for (String kind : RECORD_KINDS) {
            int n = 0;
            for (Map<String, Object> rec : rRecs) {
                if (kind.equals(rec.get("type"))) {
                    n++;
                }
            }
            counts.put(kind, n);
            if (!"customers".equals(kind)) {
                Map<String, Map<String, Object>> by = byId(listOfMaps(view, kind));
                Set<String> seen = new LinkedHashSet<>();
                Map<String, Money> sums = new LinkedHashMap<>();
                for (Map<String, Object> rec : rRecs) {
                    String recId = (String) rec.get("id");
                    if (kind.equals(rec.get("type")) && by.containsKey(recId) && seen.add(recId)) {
                        Map<String, Object> src = by.get(recId);
                        Money amt = (Money) get(src, "total", get(src, "amount", UNKNOWN));
                        String c = amt.currency().code();
                        sums.put(c, sums.containsKey(c) ? sums.get(c).add(amt) : amt);
                    }
                }
                List<String> ccys = new ArrayList<>(sums.keySet());
                Collections.sort(ccys);
                for (String c : ccys) {
                    totals.add(mapOf("type", kind, "currency", c, "amount", amountText(sums.get(c))));
                }
            }
        }
        List<Map<String, Object>> skipped = new ArrayList<>();
        for (Map<String, Object> u : (List<Map<String, Object>>) pl.get("unsupported")) {
            skipped.add(mapOf("type", u.get("type"), "ids", u.get("ids"),
                    "why", "the profile does not carry them; the caller listed them in `skip`"));
        }
        List<Map<String, Object>> losses = new ArrayList<>();
        for (Map<String, Object> l : (List<Map<String, Object>>) pl.get("losses")) {
            losses.add(mapOf("kind", l.get("kind"), "type", l.get("type"), "id", l.get("id"), "why", l.get("why")));
        }
        List<Map<String, Object>> records = new ArrayList<>();
        for (Map<String, Object> rec : rRecs) {
            records.add(mapOf("type", rec.get("type"), "id", rec.get("id"), "number", rec.get("number"),
                    "file", rec.get("file"), "target_key", rec.get("key")));
        }
        Map<String, Object> org = (Map<String, Object>) b.get("organization");
        Map<String, Object> m = mapOf(
                "manifest", "gbasic.acctexport/" + VERSION,
                "batch_id", batch,
                "profile", id,
                "profile_version", VERSION,
                "organization", org.get("name"),
                "date_format", r.get("date_format"),
                "files", files,
                "counts", counts,
                "totals", totals,
                "records", records,
                "skipped", skipped,
                "accepted_losses", losses,
                "status", "generated",
                "note", "These files were generated, not imported. Whether the receiving product imported them, and whether it created duplicates, is not known here; record the outcome against this batch_id.");
        return mapOf("batch_id", batch, "profile", id, "files", rFiles,
                "manifest", m, "manifest_text", GbCodec.jsonEncode(m) + "\n", "plan", pl);
    }

    public static List<Path> save(Map<String, Object> result, Path dir) throws IOException {
        return save(result, dir, null);
    }

    public static List<Path> save(Map<String, Object> result, Path dir, Map<String, Object> options) throws IOException {
        return save(result, dir, dir.toString(), options);
    }

    public static List<Path> save(Map<String, Object> result, String dir) {
        return save(result, Path.of(dir), dir, null);
    }

    @SuppressWarnings("unchecked")
    private static List<Path> save(Map<String, Object> result, Path dir, String name, Map<String, Object> options) {
        boolean over = false;
        if (options != null) {
            for (String k : options.keySet()) {
                if (!"overwrite".equals(k)) {
                    throw saveRefusal("it takes the option overwrite, not '" + k + "'");
                }
            }
            over = Boolean.TRUE.equals(get(options, "overwrite", false));
        }
        if (name.isEmpty() || !Files.exists(dir) || name.endsWith("/") && !Files.isDirectory(dir)) {
            throw saveRefusal("the folder '" + name + "' does not exist");
        }
        List<Map<String, Object>> files = (List<Map<String, Object>>) result.get("files");
        List<String> names = new ArrayList<>();
        for (Map<String, Object> f : files) {
            names.add((String) f.get("name"));
        }
        names.add("manifest.json");
        if (!over) {
            for (String nm : names) {
                if (Files.exists(dir.resolve(nm))) {
                    throw saveRefusal("'" + nm + "' already exists in " + name
                            + "; give `overwrite: true` to replace it, or write the batch elsewhere");
                }
            }
        }
        List<Path> paths = new ArrayList<>();
        for (Map<String, Object> f : files) {
            paths.add(putAtomic(dir, name, (String) f.get("name"), (String) f.get("text")));
        }
        paths.add(putAtomic(dir, name, "manifest.json", (String) result.get("manifest_text")));
        return paths;
    }

    private static Path putAtomic(Path dir, String displayDir, String name, String text) {
        if (Files.exists(dir) && !Files.isDirectory(dir)) {
            throw saveError("temp_file: 'in' names " + displayDir + ", which is not a directory. "
                    + "For a temp file beside it, use directory_name(...)", 1725);
        }
        Path tmp;
        try {
            tmp = Files.createTempFile(dir, ".acctexport-", ".tmp");
        } catch (IOException error) {
            throw saveError("temp_file: could not create a temporary file in " + displayDir
                    + " (" + fileReason(error) + ")", 1725);
        }
        try {
            try {
                Files.writeString(tmp, text, StandardCharsets.UTF_8);
            } catch (IOException error) {
                throw saveError("could not write file: " + tmp + " (" + fileReason(error) + ")", 1726);
            }
            Path target = dir.resolve(name);
            try {
                try {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException ignored) {
                    Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException error) {
                throw saveError("could not atomically replace file: " + tmp + " -> " + target
                        + " (" + fileReason(error) + ")", 1728);
            }
            return target;
        } catch (RuntimeException e) {
            try {
                Files.deleteIfExists(tmp);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
    }

    private static String fileReason(IOException error) {
        if (error instanceof AccessDeniedException) return "Permission denied";
        if (error instanceof NoSuchFileException) return "No such file or directory";
        if (error instanceof FileSystemException fs && fs.getReason() != null) return fs.getReason();
        return error.getMessage();
    }

    private static GbRuntimeException saveRefusal(String message) {
        return new GbRuntimeException(2000, "acctexport.save: " + message, "stdlib/acctexport.bas", 52, 5);
    }

    private static GbRuntimeException saveError(String message, int line) {
        return new GbRuntimeException(1004, message, "stdlib/acctexport.bas", line, 5);
    }

    public static Map<String, Object> registryEntry(String profileId) {
        String id = checkProfile(profileId);
        String day = "2026-11-10";
        Map<String, Object> base = mapOf(
                "id", "acctexport." + id,
                "family", "accounting import",
                "domain", "accounts receivable and cash for an outside accountant",
                "transport", "a file the accountant imports",
                "acquisition_class", "PUBLIC_VENDOR",
                "spec_public", true,
                "implementation_allowed", true,
                "spec_redistribution_allowed", false,
                "sample_redistribution_allowed", false,
                "state", "researched",
                "recognition_status", "not applicable: this library writes and never reads",
                "read_status", "not implemented",
                "validation_status", "local layout checks only; no import into the vendor's product was made",
                "last_reviewed", day,
                "next_review_due", "2027-05-10",
                "maintenance_priority", "periodic");
        switch (id) {
            case "general" -> {
                base.put("name", "gBASIC general accountant bundle");
                base.put("authority", "this project");
                base.put("acquisition_class", "OPEN");
                base.put("state", "implemented");
                base.put("description", "One CSV per record type and per link (allocations, payout items), a README and a manifest; nothing is lost.");
                base.put("representation", "CSV (RFC 4180, UTF-8, CRLF)");
                base.put("specification_sources", List.of(mapOf("source_type", "specification",
                        "source_url_or_reference", "docs/accounting_export_design.md", "date_retrieved", day)));
                base.put("write_status", "implemented");
            }
            case "qbo.invoices" -> {
                base.put("name", "QuickBooks Online invoice import (CSV)");
                base.put("authority", "Intuit");
                base.put("description", "Rows of invoice lines grouped by InvoiceNo; the date format is chosen at upload; columns are mapped at upload.");
                base.put("representation", "CSV");
                base.put("specification_sources", List.of(
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Intuit PDF 'Make sure your invoices import correctly': https://digitalasset.intuit.com/DOCUMENT/A5EA0szyV/import-invoices-quickbooks-online-guide.pdf",
                                "date_retrieved", day, "note", "required columns; 1,000 rows; display names; custom transaction numbers"),
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Intuit 'Import multiple invoices at once' (UK): https://quickbooks.intuit.com/learn-support/en-uk/help-article/import-export-files/import-multiple-invoices/L7E9Xrd8l_GB_en_GB",
                                "date_retrieved", day, "note", "100 invoices per import; no negative charges; item tax code outside the US"),
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Intuit 'Common questions about importing data to QuickBooks Online' (global): https://quickbooks.intuit.com/learn-support/en-global/help-article/import-export-files/common-questions-importing-data-quickbooks-online/L4OYJRFdj_ROW_en",
                                "date_retrieved", day, "note", "which data types import; payments are not among them"),
                        mapOf("source_type", "public_sample",
                                "source_url_or_reference", "Intuit community, sample-file headers quoted 2020-08-10: https://quickbooks.intuit.com/learn-support/en-us/other-questions/when-an-invoice-has-multiple-rows-enter-the-same-invoice-number/00/257408",
                                "date_retrieved", day, "note", "column names; the sample file itself is behind a login")));
                base.put("known_variants", List.of(
                        "the US edition refuses invoices with sales tax set up; other regions map tax codes",
                        "the invoice search summary reports 100 invoices per import and 1,000 rows per file"));
                base.put("write_status", "implemented; payments, refunds and payouts are not file imports (the API is out of scope)");
            }
            case "qbo.bank" -> {
                base.put("name", "QuickBooks Online bank transaction upload (CSV, 3-column)");
                base.put("authority", "Intuit");
                base.put("description", "Date, Description, Amount: money in positive, money out negative.");
                base.put("representation", "CSV");
                base.put("specification_sources", List.of(mapOf("source_type", "vendor_documentation",
                        "source_url_or_reference", "Intuit 'Prepare your CSV file for bank upload to QuickBooks' (UK): https://quickbooks.intuit.com/learn-support/en-uk/help-article/bank-transactions/format-csv-files-excel-get-bank-transactions/L4BjLWckq_GB_en_GB",
                        "date_retrieved", day)));
                base.put("known_variants", List.of("Intuit advises keeping numbers out of Description; references are kept in it here, for matching"));
                base.put("write_status", "implemented");
            }
            case "xero.invoices", "xero.credit_notes" -> {
                base.put("name", "Xero sales invoice / credit note import (CSV template)");
                base.put("authority", "Xero");
                base.put("description", "One row per line, grouped by InvoiceNumber; DD/MM/YYYY; imported as drafts; credit notes take a negative UnitAmount.");
                base.put("representation", "CSV");
                base.put("specification_sources", List.of(
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Xero Central 'Import customer invoices': https://central.xero.com/0/article/Import-customer-invoices",
                                "date_retrieved", day),
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Xero Central 'Import customer credit notes' (UK): https://central.xero.com/0/article/Import-a-customer-credit-note-UK",
                                "date_retrieved", day)));
                base.put("known_variants", List.of("the template's column ORDER is in a file behind a login; the order used is the one third-party guides agree on, and every name is in Xero's articles"));
                base.put("write_status", "implemented");
            }
            case "xero.bank" -> {
                base.put("name", "Xero bank statement import (CSV)");
                base.put("authority", "Xero");
                base.put("description", "Date and Amount required; Payee, Description, Reference optional; one Amount column, money out negative.");
                base.put("representation", "CSV");
                base.put("specification_sources", List.of(mapOf("source_type", "vendor_documentation",
                        "source_url_or_reference", "Xero Central 'Import a bank statement in CSV format' (US): https://central.xero.com/0/article/Import-a-CSV-bank-statement-US",
                        "date_retrieved", day)));
                base.put("known_variants", List.of("the template's headings are regional and mapped at import"));
                base.put("write_status", "implemented");
            }
            default -> {
                base.put("name", "QuickBooks Desktop IIF (Intuit Interchange Format)");
                base.put("authority", "Intuit");
                base.put("description", "Tab-separated ASCII, CRLF; TRNS/SPL/ENDTRNS transactions under !TRNS/!SPL/!ENDTRNS headers; lists under !CUST.");
                base.put("representation", "IIF (tab-separated text)");
                base.put("specification_sources", List.of(
                        mapOf("source_type", "vendor_documentation",
                                "source_url_or_reference", "Intuit 'IIF Overview: import kit, sample files, and headers' (updated 8/4/2026): https://quickbooks.intuit.com/learn-support/en-us/help-article/list-management/iif-overview-import-kit-sample-files-headers/L5CZIpJne_US_en_US",
                                "date_retrieved", day),
                        mapOf("source_type", "public_sample",
                                "source_url_or_reference", "Intuit IIF Import Kit: https://support.quickbooks.intuit.com/support/pages/executable/iif/iif_import_kit.zip (manual dated 9/30/2008; examples for QuickBooks 2007 and later)",
                                "date_retrieved", day, "note", "not redistributed: its terms are not stated")));
                base.put("known_variants", List.of(
                        "taxed transactions need sales-tax items and VTYPE vendors; not written here",
                        "no link between a payment and the invoices it pays",
                        "no duplicate prevention on import"));
                base.put("write_status", "implemented for customers, untaxed invoices and credit memos, payments and payouts as deposits; refunds have no example in the kit and are not written");
            }
        }
        Finio.checkRegistryEntry(base);
        return base;
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] dig = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(dig.length * 2);
            for (byte b : dig) {
                sb.append(Character.forDigit((b >>> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<String, Object> mapOf(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i < kv.length; i += 2) {
            m.put((String) kv[i], kv[i + 1]);
        }
        return m;
    }
}
