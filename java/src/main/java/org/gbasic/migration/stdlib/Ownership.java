package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;

public final class Ownership {
    private static final GbNumber ZERO = GbNumber.integer(0);
    private static final List<String> EVENT_COLUMNS = List.of(
            "filer", "form", "percent", "filed", "amended", "issuer_cik", "issuer_name", "cusip", "event_date");

    private Ownership() {}

    public static Map<String, List<Object>> report13f(Path path, String filed) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            return report13f(input, filed, Ownership::warn);
        }
    }

    public static Map<String, List<Object>> report13f(InputStream input, String filed, IntConsumer warnings)
            throws IOException {
        Map<String, List<Object>> result = frame("issuer", "cusip", "value", "shares");
        try {
            XMLStreamReader reader = reader(input);
            try {
                int depth = 0;
                while (reader.hasNext()) {
                    int event = advance(reader);
                    if (event == XMLStreamConstants.START_ELEMENT) {
                        checkedDepth(depth);
                        if (reader.getLocalName().equals("infoTable")) {
                            Node row = subtree(reader, depth);
                            String issuer = required(row, "nameOfIssuer");
                            String cusip = required(row, "cusip");
                            GbNumber value = parseNumber(required(row, "value"));
                            if (filed.compareTo("2023-01-03") < 0) {
                                value = value.calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(1000), warnings);
                            }
                            append(result, issuer, cusip, value, parseNumber(required(row, "shrsOrPrnAmt/sshPrnamt")));
                        } else {
                            depth++;
                        }
                    } else if (event == XMLStreamConstants.END_ELEMENT) {
                        depth--;
                    }
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException e) {
            throw new IOException("xml.skip_to: parse error", e);
        }
        return freeze(result);
    }

    public static Map<String, List<Object>> delta(Map<String, ? extends List<?>> prior,
                                                  Map<String, ? extends List<?>> current) {
        return delta(prior, current, Ownership::warn);
    }

    public static Map<String, List<Object>> delta(Map<String, ? extends List<?>> prior,
                                                  Map<String, ? extends List<?>> current, IntConsumer warnings) {
        List<?> pc = prior.get("cusip");
        List<?> cc = current.get("cusip");
        Map<String, List<Object>> result = frame("cusip", "issuer", "status", "prior_shares", "shares",
                "delta_shares", "prior_value", "value", "delta_value");
        for (int i = 0; i < cc.size(); i++) {
            Object cu = cc.get(i);
            int pidx = pc.indexOf(cu);
            Object issuer = current.get("issuer").get(i);
            GbNumber shares = number(current, "shares", i);
            GbNumber value = number(current, "value", i);
            if (pidx < 0) {
                append(result, cu, issuer, "new", ZERO, shares, shares, ZERO, value, value);
            } else {
                GbNumber pastShares = number(prior, "shares", pidx);
                GbNumber pastValue = number(prior, "value", pidx);
                String status = shares.compare(pastShares) == GbNumber.Order.EQUAL ? "unchanged" : "changed";
                append(result, cu, issuer, status, pastShares, shares, difference(shares, pastShares, warnings),
                        pastValue, value, difference(value, pastValue, warnings));
            }
        }
        for (int i = 0; i < pc.size(); i++) {
            Object cu = pc.get(i);
            if (!cc.contains(cu)) {
                GbNumber shares = number(prior, "shares", i);
                GbNumber value = number(prior, "value", i);
                append(result, cu, prior.get("issuer").get(i), "exited", shares, ZERO, difference(ZERO, shares, warnings),
                        value, ZERO, difference(ZERO, value, warnings));
            }
        }
        return freeze(result);
    }

    private static GbNumber number(Map<String, ? extends List<?>> columns, String column, int i) {
        Object value = columns.get(column).get(i);
        return value instanceof GbNumber n ? n : GbNumber.parse(value.toString());
    }

    private static GbNumber difference(GbNumber left, GbNumber right, IntConsumer warnings) {
        return left.calculate(GbNumber.Operator.SUBTRACT, right, warnings);
    }

    private static GbNumber parseNumber(String text) {
        try {
            return GbNumber.parse(text);
        } catch (NumberFormatException e) {
            throw new NumberFormatException("number conversion failed: invalid numeric string");
        }
    }

    public static Map<String, Object> stake(Path path, String filed) throws IOException {
        try (InputStream input = Files.newInputStream(path)) {
            return stake(input, filed);
        }
    }

    public static Map<String, Object> stake(InputStream input, String filed) throws IOException {
        Node root;
        try {
            XMLStreamReader reader = reader(input);
            try {
                while (advance(reader) != XMLStreamConstants.START_ELEMENT) {
                    if (!reader.hasNext()) {
                        throw new XMLStreamException("no root element");
                    }
                }
                root = subtree(reader, 0);
                while (reader.hasNext()) {
                    advance(reader);
                }
            } finally {
                reader.close();
            }
        } catch (XMLStreamException e) {
            throw new IOException("xml: parse error", e);
        }
        String submission = textAny(root, "headerData/submissionType");
        if (submission.isEmpty()) {
            throw new IllegalArgumentException("ownership.stake: not a structured 13D/13G filing "
                    + "(no headerData/submissionType; pre-2025 text filings are out of scope)");
        }
        boolean is13d = submission.contains("13D");
        if (!is13d && !submission.contains("13G")) {
            throw new IllegalArgumentException("ownership.stake: submissionType '" + submission
                    + "' is not a Schedule 13D or 13G");
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("form", is13d ? "13D" : "13G");
        row.put("amended", submission.contains("/A"));
        row.put("filer", textAny(root, "formData/coverPageHeaderReportingPersonDetails/reportingPersonName",
                "formData/reportingPersons/reportingPersonInfo/reportingPersonName"));
        String percent = textAny(root, "formData/coverPageHeaderReportingPersonDetails/classPercent",
                "formData/reportingPersons/reportingPersonInfo/percentOfClass");
        row.put("percent", percent.isEmpty() ? "unknown" : parseNumber(percent));
        String issuer = "formData/coverPageHeader/issuerInfo/";
        row.put("issuer_name", textAny(root, issuer + "issuerName"));
        row.put("issuer_cik", textAny(root, issuer + "issuerCik", issuer + "issuerCIK"));
        row.put("cusip", textAny(root, issuer + "issuerCusip", issuer + "issuerCusips/issuerCusipNumber"));
        row.put("event_date", textAny(root, "formData/coverPageHeader/eventDateRequiresFilingThisStatement",
                "formData/coverPageHeader/dateOfEvent"));
        row.put("filed", filed);
        return Collections.unmodifiableMap(row);
    }

    public static Map<String, List<Object>> stakes(List<? extends Map<String, ?>> rows) {
        Map<String, List<Object>> result = frame(EVENT_COLUMNS.toArray(String[]::new));
        for (Map<String, ?> row : rows) {
            for (String column : EVENT_COLUMNS) {
                result.get(column).add(row.containsKey(column) ? row.get(column) : GbPrint.Missing.UNKNOWN);
            }
        }
        return freeze(result);
    }

    private static String textAny(Node root, String... paths) {
        for (String path : paths) {
            Node found = find(root, path.split("/"), 0);
            if (found != null && !found.text().isEmpty()) {
                return found.text();
            }
        }
        return "";
    }

    private static String required(Node root, String path) {
        Node found = find(root, path.split("/"), 0);
        if (found == null) {
            throw new IllegalArgumentException("xml.text was given unknown, which is what xml.find answers when nothing "
                    + "matched (a path is a chain of child names from the element it starts at); "
                    + "check the find with is_unknown first if a miss is expected");
        }
        return found.text();
    }

    private static Node find(Node node, String[] path, int step) {
        for (Object part : node.children) {
            if (part instanceof Node child && child.name.equals(path[step])) {
                Node match = step + 1 == path.length ? child : find(child, path, step + 1);
                if (match != null) {
                    return match;
                }
            }
        }
        return null;
    }

    private static XMLStreamReader reader(InputStream input) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.IS_COALESCING, true);
        factory.setXMLResolver((publicId, systemId, base, namespace) -> {
            throw new XMLStreamException("external XML resolution is disabled");
        });
        return factory.createXMLStreamReader(input);
    }

    private static int advance(XMLStreamReader reader) throws XMLStreamException {
        int event = reader.next();
        if (event == XMLStreamConstants.DTD || event == XMLStreamConstants.ENTITY_REFERENCE) {
            throw new XMLStreamException("XML DTDs and entity declarations are disabled");
        }
        return event;
    }

    private static Node subtree(XMLStreamReader reader, int depth) throws XMLStreamException {
        checkedDepth(depth);
        String name = reader.getLocalName();
        List<Object> children = new ArrayList<>();
        while (reader.hasNext()) {
            switch (advance(reader)) {
                case XMLStreamConstants.START_ELEMENT -> children.add(subtree(reader, depth + 1));
                case XMLStreamConstants.CHARACTERS, XMLStreamConstants.CDATA -> {
                    if (!reader.isWhiteSpace()) {
                        children.add(reader.getText());
                    }
                }
                case XMLStreamConstants.END_ELEMENT -> {
                    return new Node(name, children);
                }
                default -> {}
            }
        }
        throw new XMLStreamException("unclosed element");
    }

    private static void checkedDepth(int depth) throws XMLStreamException {
        if (depth > 256) {
            throw new XMLStreamException("maximum nesting depth (256) exceeded");
        }
    }

    private record Node(String name, List<Object> children) {
        String text() {
            StringBuilder text = new StringBuilder();
            gather(text);
            return text.toString().trim();
        }

        void gather(StringBuilder text) {
            for (Object child : children) {
                if (child instanceof Node node) {
                    node.gather(text);
                } else {
                    text.append(child);
                }
            }
        }
    }

    private static Map<String, List<Object>> frame(String... columns) {
        Map<String, List<Object>> result = new LinkedHashMap<>();
        for (String column : columns) {
            result.put(column, new ArrayList<>());
        }
        return result;
    }

    private static void append(Map<String, List<Object>> frame, Object... values) {
        int i = 0;
        for (List<Object> column : frame.values()) {
            column.add(values[i++]);
        }
    }

    private static Map<String, List<Object>> freeze(Map<String, List<Object>> frame) {
        frame.replaceAll((key, values) -> List.copyOf(values));
        return Collections.unmodifiableMap(frame);
    }

    private static void warn(int code) {
        System.err.println("warning [" + code + "]: exact arithmetic became inexact");
    }
}
