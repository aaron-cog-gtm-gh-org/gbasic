package org.gbasic.migration.runtime;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class XlsxWorkbook {
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final String INVALID_ZIP = "xlsx: not a ZIP container (no end-of-central-directory record)";
    private static final int MAX_PART_BYTES = 32 * 1024 * 1024;
    private static final int MAX_TOTAL_BYTES = 128 * 1024 * 1024;
    private static final int MAX_PARTS = 10_000;
    private static final BigDecimal CHECK_TOLERANCE = new BigDecimal("1e-9");
    private static final MathContext CACHE_PRECISION = new MathContext(15, RoundingMode.HALF_UP);

    public record TryOpen(boolean ok, XlsxWorkbook workbook, String message) {}
    public record Cell(String ref, Object value, String formula) {}
    public record Recalc(int evaluated, int changed, int circular, int unsupported) {}
    public record Note(String verdict, String ref, String formula, String computed, String cached, String blockedBy) {}
    public record Check(int agree, int disagree, int unsupported, List<Note> notes) {}

    private record CachedError(String message) {}
    private record Entry(Element xml, String formula) {}
    private record Anchor(XlsxFormula.Ref ref, String formula) {}
    private static final class Sheet {
        final String name;
        final String part;
        Document document;
        Map<String, Entry> entries;

        Sheet(String name, String part) {
            this.name = name;
            this.part = part;
        }
    }
    private record Key(Sheet sheet, String ref) {}

    private final Map<String, byte[]> parts;
    private final List<String> strings;
    private final Map<String, Sheet> sheets = new LinkedHashMap<>();
    private final Set<Sheet> dirty = new LinkedHashSet<>();
    private final Set<String> currencyStyles = new LinkedHashSet<>();

    private XlsxWorkbook(Map<String, byte[]> parts) {
        this.parts = parts;
        strings = loadStrings(parts.get("xl/sharedStrings.xml"));
        Document styles = metadata(parts.get("xl/styles.xml"));
        if (styles != null) {
            var formats = new HashMap<String, String>();
            for (Element format : descendants(styles, "numFmt")) {
                formats.put(format.getAttribute("numFmtId"), format.getAttribute("formatCode"));
            }
            Element cellXfs = child(styles.getDocumentElement(), "cellXfs");
            if (cellXfs != null) {
                int index = 0;
                for (Element xf : descendants(cellXfs, "xf")) {
                    String id = xf.getAttribute("numFmtId");
                    if (XlsxFormatUtil.isCurrencyFormat(formats.get(id)) || XlsxFormatUtil.isBuiltinCurrency(id)) {
                        currencyStyles.add(Integer.toString(index));
                    }
                    index++;
                }
            }
        }
        Document workbook = metadata(parts.get("xl/workbook.xml"));
        if (workbook == null) return;
        Document relationships = metadata(parts.get("xl/_rels/workbook.xml.rels"));
        var locations = new HashMap<String, String>();
        if (relationships != null) {
            for (Element relation : descendants(relationships, "Relationship")) {
                String target = relation.getAttribute("Target");
                if (target.isEmpty() || "External".equalsIgnoreCase(relation.getAttribute("TargetMode"))) continue;
                Path normalized = Path.of(target.startsWith("/") ? target.substring(1) : "xl/" + target).normalize();
                if (!normalized.startsWith("..")) locations.put(relation.getAttribute("Id"), normalized.toString());
            }
        }
        for (Element tab : descendants(workbook, "sheet")) {
            String name = tab.getAttribute("name");
            sheets.put(name, new Sheet(name, locations.get(tab.getAttributeNS(REL_NS, "id"))));
        }
    }

    public static XlsxWorkbook open(Path path) throws IOException {
        return read(path, "xlsx.open");
    }

    public static TryOpen tryOpen(Path path) {
        try {
            return new TryOpen(true, read(path, "xlsx.try_open"), "");
        } catch (IOException error) {
            return new TryOpen(false, null, error.getMessage());
        }
    }

    private static XlsxWorkbook read(Path path, String verb) throws IOException {
        Objects.requireNonNull(path);
        if (!Files.isRegularFile(path)) throw new IOException(verb + ": cannot read " + path);
        Map<String, byte[]> parts = new LinkedHashMap<>();
        try (var zip = new ZipFile(path.toFile())) {
            if (zip.size() > MAX_PARTS) throw new IOException("xlsx: too many ZIP parts");
            int total = 0;
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                int limit = Math.min(MAX_PART_BYTES, MAX_TOTAL_BYTES - total);
                if (entry.getSize() > limit) throw new IOException("xlsx: ZIP part size exceeds limit");
                try (var in = zip.getInputStream(entry)) {
                    byte[] contents = in.readNBytes(limit + 1);
                    if (contents.length > limit) throw new IOException("xlsx: ZIP part size exceeds limit");
                    total += contents.length;
                    if (parts.putIfAbsent(entry.getName(), contents) != null) {
                        throw new IOException("xlsx: duplicate ZIP part");
                    }
                }
            }
        } catch (ZipException invalidZip) {
            String message = "zip END header not found".equals(invalidZip.getMessage())
                    || "zip file is empty".equals(invalidZip.getMessage()) ? INVALID_ZIP : "xlsx: invalid ZIP container";
            throw new IOException(message, invalidZip);
        } catch (java.nio.file.AccessDeniedException inaccessible) {
            throw new IOException(verb + ": cannot read " + path, inaccessible);
        }
        try {
            return new XlsxWorkbook(parts);
        } catch (IllegalArgumentException | XlsxFormula.Failure malformed) {
            throw new IOException("xlsx: invalid workbook part", malformed);
        }
    }

    private static Document xml(byte[] content) throws IOException {
        try {
            var factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
            factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_SCHEMA, "");
            factory.setXIncludeAware(false);
            var builder = factory.newDocumentBuilder();
            builder.setErrorHandler(new DefaultHandler());
            return builder.parse(new ByteArrayInputStream(content));
        } catch (ParserConfigurationException | SAXException invalid) {
            throw new IOException("xlsx: invalid XML part", invalid);
        }
    }

    private static Document metadata(byte[] content) {
        if (content == null) return null;
        try {
            return xml(content);
        } catch (IOException malformed) {
            return null;
        }
    }

    private static List<Element> descendants(Node parent, String name) {
        var list = parent instanceof Document doc ? doc.getElementsByTagNameNS("*", name)
                : ((Element) parent).getElementsByTagNameNS("*", name);
        var result = new ArrayList<Element>(list.getLength());
        for (int i = 0; i < list.getLength(); i++) result.add((Element) list.item(i));
        return result;
    }

    private static Element child(Element parent, String local) {
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && local.equals(element.getLocalName())) return element;
        }
        return null;
    }

    private static String richText(Element parent) {
        if (parent == null) return "";
        var result = new StringBuilder();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element) {
                if ("t".equals(element.getLocalName())) result.append(element.getTextContent());
                if ("r".equals(element.getLocalName())) {
                    Element text = child(element, "t");
                    if (text != null) result.append(text.getTextContent());
                }
            }
        }
        return result.toString();
    }

    private static List<String> loadStrings(byte[] bytes) {
        Document doc = metadata(bytes);
        return doc == null ? List.of() : descendants(doc, "si").stream().map(XlsxWorkbook::richText).toList();
    }

    private void loadSheet(Sheet sheet) {
        if (sheet.entries != null) return;
        if (sheet.part == null) {
            sheet.entries = new LinkedHashMap<>();
            return;
        }
        byte[] bytes = parts.get(sheet.part);
        if (bytes == null) throw new IllegalArgumentException("xlsx: sheet part missing from the container");
        Document doc;
        try {
            doc = xml(bytes);
        } catch (IOException malformed) {
            throw new IllegalArgumentException("xlsx: sheet part is not well-formed XML", malformed);
        }
        var entries = new LinkedHashMap<String, Entry>();
        var anchors = new HashMap<String, Anchor>();
        List<Element> cells = descendants(doc, "c");
        for (Element cell : cells) {
            Element formula = child(cell, "f");
            if (formula != null && "shared".equals(formula.getAttribute("t")) && !formula.getTextContent().isEmpty()) {
                anchors.put(formula.getAttribute("si"),
                        new Anchor(XlsxFormula.Ref.parse(cell.getAttribute("r")), formula.getTextContent()));
            }
        }
        for (Element cell : cells) {
            String ref = XlsxFormula.Ref.parse(cell.getAttribute("r")).name();
            Element node = child(cell, "f");
            String formula = node == null ? null : node.getTextContent();
            if (node != null && formula.isEmpty() && "shared".equals(node.getAttribute("t"))) {
                Anchor anchor = anchors.get(node.getAttribute("si"));
                if (anchor != null) formula = XlsxFormula.translate(anchor.formula, anchor.ref, XlsxFormula.Ref.parse(ref));
            }
            entries.put(ref, new Entry(cell, formula));
        }
        sheet.document = doc;
        sheet.entries = entries;
    }

    public List<String> sheets() {
        return List.copyOf(sheets.keySet());
    }

    private Sheet findSheet(String name) {
        Sheet exact = sheets.get(name);
        if (exact != null) return exact;
        return sheets.values().stream().filter(sheet -> sheet.name.equalsIgnoreCase(name)).findFirst().orElse(null);
    }

    private Sheet sheet(String name) {
        Sheet result = findSheet(name);
        if (result == null) throw new IllegalArgumentException("xlsx: no such sheet: " + name);
        loadSheet(result);
        return result;
    }

    public List<String> parts() {
        return List.copyOf(parts.keySet());
    }

    public byte[] part(String name) throws IOException {
        flush();
        byte[] bytes = parts.get(name);
        return bytes == null ? null : bytes.clone();
    }

    public Cell cell(String sheet, String ref) {
        String name = XlsxFormula.Ref.parse(ref).name();
        return cell(name, sheet(sheet).entries.get(name));
    }

    public List<Cell> cells(String sheet) {
        return sheet(sheet).entries.entrySet().stream().map(e -> cell(e.getKey(), e.getValue())).toList();
    }

    private Cell cell(String name, Entry entry) {
        Object value = cached(entry);
        return new Cell(name, value instanceof CachedError error ? error.message : value,
                entry == null ? null : entry.formula);
    }

    private Object cached(Entry entry) {
        if (entry == null) return null;
        Element cell = entry.xml;
        Element node = child(cell, "v");
        String value = node == null ? "" : node.getTextContent();
        return switch (cell.getAttribute("t")) {
            case "inlineStr" -> richText(child(cell, "is"));
            case "str" -> value;
            case "s" -> value.isEmpty() ? "" : strings.get(Integer.parseInt(value));
            case "b" -> "1".equals(value);
            case "e" -> new CachedError(value);
            default -> value.isEmpty() ? null : XlsxFormula.parseDecimal(value);
        };
    }

    public void set(String sheet, String ref, Object value) {
        Sheet tab = sheet(sheet);
        if (tab.document == null) throw new IllegalArgumentException("xlsx: sheet has no worksheet part");
        XlsxFormula.Ref address = XlsxFormula.Ref.parse(ref);
        Entry entry = tab.entries.get(address.name());
        if (entry != null && entry.formula != null) {
            throw new IllegalArgumentException("xlsx.set: refusing to overwrite a formula cell; "
                    + "the formula would recalculate and revert the value");
        }
        if (value != null && !(value instanceof Number || value instanceof Money
                || value instanceof Boolean || value instanceof String)) {
            throw new IllegalArgumentException("xlsx.set: unsupported cell value");
        }
        if (entry == null) {
            entry = new Entry(createCell(tab, address), null);
            tab.entries.put(address.name(), entry);
        }
        Element node = entry.xml;
        for (Node child; (child = node.getFirstChild()) != null;) node.removeChild(child);
        writeValue(node, value instanceof Money money ? money.amount() : value, false);
        XlsxMoneyMetadata.write(node, value instanceof Money && !currencyStyles.contains(node.getAttribute("s")));
        dirty.add(tab);
    }

    public void setFormula(String sheet, String ref, String expression) {
        Sheet tab = sheet(sheet);
        if (tab.document == null) throw new IllegalArgumentException("xlsx: sheet has no worksheet part");
        XlsxFormula.Ref address = XlsxFormula.Ref.parse(ref);
        String formula = expression.strip();
        if (formula.startsWith("=")) formula = formula.substring(1).stripLeading();
        if (formula.isEmpty()) throw new IllegalArgumentException("xlsx.setFormula: empty formula");
        Entry entry = tab.entries.get(address.name());
        Element cell = entry == null ? createCell(tab, address) : entry.xml;
        Element previous = child(cell, "f");
        if (previous != null && !previous.getAttribute("t").isEmpty() && !"normal".equals(previous.getAttribute("t"))) {
            throw new IllegalArgumentException("xlsx.setFormula: refusing to overwrite a non-standard formula");
        }
        for (Node old; (old = cell.getFirstChild()) != null;) cell.removeChild(old);
        cell.removeAttribute("t");
        XlsxMoneyMetadata.write(cell, false);
        Element node = element(cell, "f");
        node.setTextContent(formula);
        cell.appendChild(node);
        tab.entries.put(address.name(), new Entry(cell, formula));
        dirty.add(tab);
    }

    private static Element createCell(Sheet tab, XlsxFormula.Ref address) {
        Element root = tab.document.getDocumentElement();
        Element data = child(root, "sheetData");
        if (data == null) {
            data = element(root, "sheetData");
            root.appendChild(data);
        }
        Element row = null;
        for (Element candidate : descendants(data, "row")) {
            int index = Integer.parseInt(candidate.getAttribute("r"));
            if (index == address.row()) {
                row = candidate;
                break;
            }
            if (index > address.row()) {
                row = element(data, "row");
                data.insertBefore(row, candidate);
                break;
            }
        }
        if (row == null) {
            row = element(data, "row");
            data.appendChild(row);
        }
        row.setAttribute("r", Integer.toString(address.row()));
        Element cell = element(row, "c");
        cell.setAttribute("r", address.name());
        for (Element existing : descendants(row, "c")) {
            if (XlsxFormula.Ref.parse(existing.getAttribute("r")).column() > address.column()) {
                row.insertBefore(cell, existing);
                return cell;
            }
        }
        row.appendChild(cell);
        return cell;
    }

    private static Element element(Element parent, String local) {
        String prefix = parent.getPrefix();
        return parent.getOwnerDocument().createElementNS(parent.getNamespaceURI(),
                prefix == null ? local : prefix + ":" + local);
    }

    private static void writeValue(Element cell, Object value, boolean formula) {
        Element old = child(cell, "v");
        if (old != null) cell.removeChild(old);
        cell.removeAttribute("t");
        if (value == null) return;
        if (value instanceof String text && !formula) {
            cell.setAttribute("t", "inlineStr");
            Element inline = element(cell, "is");
            Element data = element(cell, "t");
            data.setAttributeNS(XMLConstants.XML_NS_URI, "xml:space", "preserve");
            data.setTextContent(text);
            inline.appendChild(data);
            cell.appendChild(inline);
            return;
        }
        Element cached = element(cell, "v");
        if (value instanceof Boolean b) {
            cell.setAttribute("t", "b");
            cached.setTextContent(b ? "1" : "0");
        } else if (value instanceof CachedError error) {
            cell.setAttribute("t", "e");
            cached.setTextContent(error.message);
        } else {
            if (value instanceof String) cell.setAttribute("t", "str");
            cached.setTextContent(value.toString());
        }
        cell.appendChild(cached);
    }

    private void flush() throws IOException {
        for (Sheet tab : dirty) {
            try {
                var factory = TransformerFactory.newInstance();
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_DTD, "");
                factory.setAttribute(XMLConstants.ACCESS_EXTERNAL_STYLESHEET, "");
                var out = new ByteArrayOutputStream();
                factory.newTransformer().transform(new DOMSource(tab.document), new StreamResult(out));
                parts.put(tab.part, out.toByteArray());
            } catch (TransformerException error) {
                throw new IOException("xlsx: cannot serialize worksheet", error);
            }
        }
        dirty.clear();
    }

    public long save(Path target) throws IOException {
        flush();
        try (var zip = new ZipOutputStream(Files.newOutputStream(target))) {
            for (var part : parts.entrySet()) {
                zip.putNextEntry(new ZipEntry(part.getKey()));
                zip.write(part.getValue());
                zip.closeEntry();
            }
        }
        return Files.size(target);
    }

    private Object readCached(String owner, XlsxFormula.Ref ref) {
        Sheet tab = findSheet(owner);
        if (tab == null) throw XlsxFormula.failure("#REF!");
        loadSheet(tab);
        return formulaValue(tab.entries.get(ref.name()));
    }

    private Object formulaValue(Entry entry) {
        Object cached = cached(entry);
        if (cached instanceof CachedError error) return XlsxFormulaEngine.Val.ofErr(error.message);
        boolean money = entry != null && (XlsxMoneyMetadata.hasMoney(entry.xml)
                || (cached instanceof BigDecimal && currencyStyles.contains(entry.xml.getAttribute("s"))));
        return XlsxFormulaEngine.Val.fromObject(cached).withMoney(money);
    }

    private static Object plain(Object result) {
        if (!(result instanceof XlsxFormulaEngine.Val value)) return result;
        if (value.kind() == XlsxFormulaEngine.ValKind.NUMBER) return value.dec().stripTrailingZeros();
        Object exact = value.toExactValue();
        return exact == GbPrint.Missing.UNKNOWN ? null : exact;
    }

    public Object evaluate(String sheet, String ref) {
        Cell cell = cell(sheet, ref);
        if (cell.formula == null) return cell.value;
        try {
            return plain(XlsxFormula.evaluate(cell.formula, sheet, this::readCached));
        } catch (XlsxFormula.Failure failure) {
            return failure.getMessage();
        }
    }

    public Check check(String sheet) {
        int agree = 0, disagree = 0, unsupported = 0;
        var notes = new ArrayList<Note>();
        for (var item : sheet(sheet).entries.entrySet()) {
            Entry entry = item.getValue();
            if (entry.formula == null) continue;
            Object old = cached(entry);
            Object computed;
            String blocked = "";
            try {
                computed = plain(XlsxFormula.evaluate(entry.formula, sheet, this::readCached));
            } catch (XlsxFormula.Failure error) {
                computed = new CachedError(error.getMessage());
                blocked = error.blockedBy;
            }
            String verdict;
            if (!blocked.isEmpty()) {
                verdict = "unsupported";
                unsupported++;
            } else if (same(old, computed)) {
                agree++;
                continue;
            } else {
                verdict = "disagree";
                disagree++;
            }
            notes.add(new Note(verdict, item.getKey(), entry.formula, diagnostic(computed), diagnostic(old), blocked));
        }
        return new Check(agree, disagree, unsupported, List.copyOf(notes));
    }

    private static boolean same(Object first, Object second) {
        if (first instanceof Number a && second instanceof Number b) {
            BigDecimal x = XlsxFormula.number(a), y = XlsxFormula.number(b);
            return x.subtract(y).abs().compareTo(x.abs().max(y.abs()).max(BigDecimal.ONE)
                    .multiply(CHECK_TOLERANCE)) <= 0;
        }
        return Objects.equals(first, second);
    }

    private static String diagnostic(Object value) {
        if (value instanceof CachedError error) return error.message;
        if (value instanceof Number n) {
            var rendered = String.format(Locale.ROOT, "%.15g", XlsxFormula.number(n)).split("e", 2);
            var coefficient = rendered[0].contains(".") ? rendered[0].replaceFirst("\\.?0+$", "") : rendered[0];
            return coefficient + (rendered.length == 1 ? "" : "e" + rendered[1]);
        }
        return XlsxFormula.text(value);
    }

    public Recalc recalc(String sheet) {
        return new Calculation(List.of(sheet(sheet))).run();
    }

    public Recalc recalc() {
        return new Calculation(List.copyOf(sheets.values())).run();
    }

    private final class Calculation {
        private final List<Sheet> selected;
        private final Map<Key, Object> results = new LinkedHashMap<>();
        private final Set<Key> active = new LinkedHashSet<>();
        private final Set<Key> circular = new LinkedHashSet<>();
        private final Set<Key> unsupported = new LinkedHashSet<>();
        private int refusedArrays;

        Calculation(List<Sheet> selected) {
            this.selected = selected;
        }

        Recalc run() {
            for (Sheet tab : selected) {
                loadSheet(tab);
                for (var item : tab.entries.entrySet()) {
                    if (item.getValue().formula != null) calculate(new Key(tab, item.getKey()));
                }
            }
            int changed = 0;
            for (var item : results.entrySet()) {
                Key key = item.getKey();
                Entry entry = key.sheet.entries.get(key.ref);
                Object stored = plain(item.getValue());
                boolean money = item.getValue() instanceof XlsxFormulaEngine.Val value && value.money();
                boolean changedValue = recalcDiffers(cached(entry), stored);
                boolean marker = money && (!(stored instanceof BigDecimal)
                        || !currencyStyles.contains(entry.xml.getAttribute("s")));
                if (changedValue || marker != XlsxMoneyMetadata.hasMoney(entry.xml)) {
                    writeValue(entry.xml, stored, true);
                    XlsxMoneyMetadata.write(entry.xml, marker);
                    dirty.add(key.sheet);
                    if (changedValue) changed++;
                }
            }
            return new Recalc(results.size() + unsupported.size() - refusedArrays, changed, circular.size(),
                    unsupported.size());
        }

        private Object calculate(Key key) {
            Entry entry = key.sheet.entries.get(key.ref);
            if (results.containsKey(key)) return results.get(key);
            if (circular.contains(key) || unsupported.contains(key)) return formulaValue(entry);
            if ("array".equals(child(entry.xml, "f").getAttribute("t"))) {
                unsupported.add(key);
                refusedArrays++;
                return formulaValue(entry);
            }
            if (!active.add(key)) {
                circular.addAll(active);
                return formulaValue(entry);
            }
            Object result;
            try {
                if (active.size() >= 256) throw new XlsxFormula.Failure("#VALUE!", "dependency depth");
                result = XlsxFormula.evaluate(entry.formula, key.sheet.name, this::read);
            } catch (XlsxFormula.Failure issue) {
                if (!issue.blockedBy.isEmpty()) unsupported.add(key);
                result = new CachedError(issue.getMessage());
            } finally {
                active.remove(key);
            }
            if (circular.contains(key) || unsupported.contains(key)) return formulaValue(entry);
            results.put(key, result);
            return result;
        }

        private Object read(String sheet, XlsxFormula.Ref ref) {
            Sheet tab = findSheet(sheet);
            if (tab == null) throw XlsxFormula.failure("#REF!");
            loadSheet(tab);
            String name = ref.name();
            Entry entry = tab.entries.get(name);
            if (entry != null && entry.formula != null && selected.contains(tab)) {
                Key key = new Key(tab, name);
                Object value = calculate(key);
                if (circular.contains(key)) circular.addAll(active);
                if (value instanceof CachedError error) throw XlsxFormula.failure(error.message);
                return value;
            }
            return formulaValue(entry);
        }
    }

    private static boolean recalcDiffers(Object old, Object next) {
        if (old instanceof Number a && next instanceof Number b) {
            BigDecimal prior = XlsxFormula.number(a), computed = XlsxFormula.number(b);
            return next instanceof BigDecimal ? prior.compareTo(computed) != 0
                    : prior.round(CACHE_PRECISION).compareTo(computed.round(CACHE_PRECISION)) != 0;
        }
        return !Objects.equals(old, next);
    }
}
