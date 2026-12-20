package org.gbasic.migration.runtime;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NamedNodeMap;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Pure-Java standalone XLSX workbook runtime matching gBASIC's {@code xlsx} module semantics.
 *
 * <p>Retains all ZIP parts verbatim (including unmodelled parts), tracks lazy {@code modelled}
 * parsing flags, performs hardened XML parsing, supports sparse cell reads, deterministic ZIP
 * saving, formula evaluation, oracle checking, and dependency-ordered recalculation.
 */
public final class XlsxCookbookWorkbook {
    private static final String MAIN_NS = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
    private static final String REL_NS = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
    private static final BigDecimal SECONDS_PER_DAY = BigDecimal.valueOf(86400);
    private static final BigDecimal CHECK_TOLERANCE = new BigDecimal("1e-9");

    public record Dims(int firstRow, int lastRow, int firstCol, int lastCol) {}

    public record PartInfo(String name, int bytes, boolean modelled) {}

    public record Cell(String ref, String kind, Object value, String formula, BigDecimal serial, String format) {}

    public record CheckNote(String ref, String verdict, String formula, String computed, String cached, String blockedBy) {}

    public record CheckResult(long agree, long disagree, long volatileSkipped, long unsupported, List<CheckNote> notes) {}

    public record RecalcResult(long evaluated, long changed, long circular, long unsupported) {}

    private static final class Part {
        final String name;
        byte[] data;
        boolean modelled;

        Part(String name, byte[] data) {
            this.name = name;
            this.data = data;
            this.modelled = false;
        }
    }

    private static final class SheetEntry {
        final String name;
        final String partPath; // null for macro/module sheets without a worksheet part

        SheetEntry(String name, String partPath) {
            this.name = name;
            this.partPath = partPath;
        }
    }

    private final List<Part> parts = new ArrayList<>();
    private final Map<String, Part> partByName = new LinkedHashMap<>();
    private final List<SheetEntry> sheets = new ArrayList<>();
    private final List<String> sharedStrings = new ArrayList<>();
    private boolean stylesLoaded = false;
    private boolean date1904 = false;
    private final Map<Integer, String> customNumFmts = new HashMap<>();
    private final List<Integer> cellXfNumFmtIds = new ArrayList<>();
    private final Set<String> moneyCells = new HashSet<>();
    private final Set<String> nonMoneyCells = new HashSet<>();
    private final Set<String> explicitNumericCells = new HashSet<>();

    private XlsxCookbookWorkbook() {}

    public static Path resolvePath(String path) {
        Path p = Path.of(path);
        if (p.isAbsolute() || Files.exists(p)) {
            return p;
        }
        String repoRoot = System.getProperty("gbasic.repo.root");
        if (repoRoot != null && !repoRoot.isBlank()) {
            return Path.of(repoRoot).resolve(path);
        }
        return p;
    }

    public static XlsxCookbookWorkbook open(String path) {
        return open(resolvePath(path));
    }

    public static XlsxCookbookWorkbook open(Path path) {
        byte[] zipBytes;
        try {
            zipBytes = Files.readAllBytes(path);
        } catch (IOException e) {
            throw new XlsxException("xlsx.open: cannot read " + path + ": " + e.getMessage(), e);
        }
        XlsxCookbookWorkbook wb = new XlsxCookbookWorkbook();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (!entry.isDirectory()) {
                    byte[] content = zis.readAllBytes();
                    Part part = new Part(entry.getName(), content);
                    wb.parts.add(part);
                    wb.partByName.put(entry.getName(), part);
                }
                zis.closeEntry();
            }
        } catch (IOException e) {
            throw new XlsxException("xlsx.open: invalid zip container: " + e.getMessage(), e);
        }
        wb.loadWorkbookMetadata();
        wb.loadSharedStrings();
        return wb;
    }

    private void loadWorkbookMetadata() {
        Part wbPart = partByName.get("xl/workbook.xml");
        if (wbPart == null) {
            throw new XlsxException("xlsx.open: missing xl/workbook.xml");
        }
        Document wbDoc = parsePart(wbPart);

        Map<String, String> relTargets = new HashMap<>();
        Part relPart = partByName.get("xl/_rels/workbook.xml.rels");
        if (relPart != null) {
            Document relDoc = parsePart(relPart);
            NodeList rels = relDoc.getElementsByTagName("*");
            for (int i = 0; i < rels.getLength(); i++) {
                Element el = (Element) rels.item(i);
                if ("Relationship".equals(localName(el))) {
                    String id = el.getAttribute("Id");
                    String target = el.getAttribute("Target");
                    String type = el.getAttribute("Type");
                    if (!id.isEmpty() && !target.isEmpty() && type.endsWith("/worksheet")) {
                        relTargets.put(id, normalizeXlTarget(target));
                    }
                }
            }
        }

        NodeList all = wbDoc.getElementsByTagName("*");
        for (int i = 0; i < all.getLength(); i++) {
            Element el = (Element) all.item(i);
            String ln = localName(el);
            if ("workbookPr".equals(ln)) {
                String d1904 = el.getAttribute("date1904");
                if ("1".equals(d1904) || "true".equalsIgnoreCase(d1904)) {
                    date1904 = true;
                }
            } else if ("sheet".equals(ln)) {
                String name = el.getAttribute("name");
                String rid = el.getAttributeNS(REL_NS, "id");
                if (rid.isEmpty()) {
                    rid = el.getAttribute("r:id");
                }
                String targetPart = relTargets.get(rid);
                sheets.add(new SheetEntry(name, targetPart));
            }
        }
    }

    private void loadSharedStrings() {
        Part ssPart = partByName.get("xl/sharedStrings.xml");
        if (ssPart == null) {
            return;
        }
        Document doc = parsePart(ssPart);
        Element root = doc.getDocumentElement();
        for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && "si".equals(localName(el))) {
                sharedStrings.add(collectText(el));
            }
        }
    }

    private void ensureStylesLoaded() {
        if (stylesLoaded) {
            return;
        }
        stylesLoaded = true;
        Part stylePart = partByName.get("xl/styles.xml");
        if (stylePart == null) {
            return;
        }
        Document doc = parsePart(stylePart);
        Element root = doc.getDocumentElement();
        for (Node n = root.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (!(n instanceof Element el)) continue;
            String ln = localName(el);
            if ("numFmts".equals(ln)) {
                for (Node c = el.getFirstChild(); c != null; c = c.getNextSibling()) {
                    if (c instanceof Element nf && "numFmt".equals(localName(nf))) {
                        String idStr = nf.getAttribute("numFmtId");
                        String code = nf.getAttribute("formatCode");
                        if (!idStr.isEmpty()) {
                            customNumFmts.put(Integer.parseInt(idStr), code);
                        }
                    }
                }
            } else if ("cellXfs".equals(ln)) {
                for (Node c = el.getFirstChild(); c != null; c = c.getNextSibling()) {
                    if (c instanceof Element xf && "xf".equals(localName(xf))) {
                        String idStr = xf.getAttribute("numFmtId");
                        cellXfNumFmtIds.add(idStr.isEmpty() ? 0 : Integer.parseInt(idStr));
                    }
                }
            }
        }
    }

    public List<String> sheets() {
        List<String> names = new ArrayList<>(sheets.size());
        for (SheetEntry s : sheets) {
            names.add(s.name);
        }
        return names;
    }

    public List<PartInfo> parts() {
        List<PartInfo> out = new ArrayList<>(parts.size());
        for (Part p : parts) {
            out.add(new PartInfo(p.name, p.data.length, p.modelled));
        }
        return out;
    }

    public byte[] part(String name) {
        Part p = partByName.get(name);
        return p == null ? null : Arrays.copyOf(p.data, p.data.length);
    }

    public Dims dims(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new Dims(0, 0, 0, 0);
        }
        Part sp = requirePart(sheet.partPath);
        Document doc = parsePart(sp);
        Element sheetData = findChild(doc.getDocumentElement(), "sheetData");
        if (sheetData == null) {
            return new Dims(0, 0, 0, 0);
        }
        int minR = Integer.MAX_VALUE, maxR = 0;
        int minC = Integer.MAX_VALUE, maxC = -1;
        boolean seen = false;
        for (Node r = sheetData.getFirstChild(); r != null; r = r.getNextSibling()) {
            if (!(r instanceof Element rowEl) || !"row".equals(localName(rowEl))) continue;
            for (Node c = rowEl.getFirstChild(); c != null; c = c.getNextSibling()) {
                if (!(c instanceof Element cellEl) || !"c".equals(localName(cellEl))) continue;
                int[] cr = XlsxCookbookFormula.parseCellRef(cellEl.getAttribute("r"));
                if (cr == null) continue;
                seen = true;
                minC = Math.min(minC, cr[0]);
                maxC = Math.max(maxC, cr[0]);
                minR = Math.min(minR, cr[1]);
                maxR = Math.max(maxR, cr[1]);
            }
        }
        return seen ? new Dims(minR, maxR, minC, maxC) : new Dims(0, 0, 0, 0);
    }

    public List<Cell> cells(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return List.of();
        }
        Part sp = requirePart(sheet.partPath);
        Document doc = parsePart(sp);
        ensureStylesLoaded();
        Element sheetData = findChild(doc.getDocumentElement(), "sheetData");
        if (sheetData == null) {
            return List.of();
        }
        List<Cell> result = new ArrayList<>();
        for (Node r = sheetData.getFirstChild(); r != null; r = r.getNextSibling()) {
            if (!(r instanceof Element rowEl) || !"row".equals(localName(rowEl))) continue;
            for (Node c = rowEl.getFirstChild(); c != null; c = c.getNextSibling()) {
                if (!(c instanceof Element cellEl) || !"c".equals(localName(cellEl))) continue;
                Cell cell = decodeCell(sheetName, cellEl);
                if (cell != null) {
                    result.add(cell);
                }
            }
        }
        return result;
    }

    public Cell cell(String sheetName, String ref) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return null;
        }
        Part sp = requirePart(sheet.partPath);
        Document doc = parsePart(sp);
        ensureStylesLoaded();
        Element sheetData = findChild(doc.getDocumentElement(), "sheetData");
        if (sheetData == null) {
            return null;
        }
        String upperRef = ref.toUpperCase(Locale.ROOT);
        for (Node r = sheetData.getFirstChild(); r != null; r = r.getNextSibling()) {
            if (!(r instanceof Element rowEl) || !"row".equals(localName(rowEl))) continue;
            for (Node c = rowEl.getFirstChild(); c != null; c = c.getNextSibling()) {
                if (!(c instanceof Element cellEl) || !"c".equals(localName(cellEl))) continue;
                if (upperRef.equalsIgnoreCase(cellEl.getAttribute("r"))) {
                    return decodeCell(sheetName, cellEl);
                }
            }
        }
        return null;
    }

    public Object evaluate(String sheetName, String ref) {
        requireSheet(sheetName);
        Cell target = cell(sheetName, ref);
        if (target == null) {
            return GbPrint.Missing.UNKNOWN;
        }
        if (target.formula() == null) {
            return target.value();
        }
        Map<String, Map<String, XlsxFormulaEngine.Val>> cache = new HashMap<>();
        XlsxFormulaEngine.EvalOutcome out = XlsxCookbookFormula.evaluate(
                target.formula(), sheetName, (sh, r) -> lookupVal(cache, sh, r));
        if (out.unsupported()) {
            throw new XlsxException("xlsx.evaluate: unsupported function " + out.blockedBy());
        }
        return out.value().toExactValue();
    }

    XlsxFormulaEngine.EvalOutcome evaluateFormula(String sheetName, String formula) {
        requireSheet(sheetName);
        Map<String, Map<String, XlsxFormulaEngine.Val>> cache = new HashMap<>();
        return XlsxCookbookFormula.evaluate(formula, sheetName, (sh, r) -> lookupVal(cache, sh, r));
    }

    public boolean set(String sheetName, String ref, Object value) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            throw new XlsxException("xlsx: sheet part missing from the container");
        }
        Part sp = requirePart(sheet.partPath);
        Document doc = parsePart(sp);

        int[] parsedRef = XlsxCookbookFormula.parseCellRef(ref);
        if (parsedRef == null) {
            throw new XlsxException("xlsx.set: " + ref + " is not a cell reference such as B7");
        }
        int targetCol = parsedRef[0];
        int targetRow = parsedRef[1];

        // Validate value before mutating DOM so refusals leave no partial edits
        BigDecimal serial = null;
        if (value instanceof GbDuration dur) {
            if (dur.years() != 0 || dur.months() != 0) {
                throw new XlsxException("xlsx.set: a duration of months or years has no length in days, so no cell can hold it");
            }
            serial = BigDecimal.valueOf(dur.totalSeconds()).divide(SECONDS_PER_DAY, MathContext.DECIMAL128);
        } else if (value instanceof GbDateTime dt) {
            ensureStylesLoaded();
            if (dt.timeOnly()) {
                var lt = dt.value().toLocalTime();
                long secs = lt.getHour() * 3600L + lt.getMinute() * 60L + lt.getSecond();
                serial = BigDecimal.valueOf(secs).divide(SECONDS_PER_DAY, MathContext.DECIMAL128);
            } else {
                long days = dt.value().toLocalDate().toEpochDay();
                long s;
                if (date1904) {
                    s = days + 24107;
                    if (s < 0) {
                        throw new XlsxException("xlsx.set: a 1904-system workbook holds no date before 1904-01-01");
                    }
                } else {
                    s = days + 25569;
                    if (s <= 60) s = days + 25568;
                    if (s < 1) {
                        throw new XlsxException("xlsx.set: a spreadsheet holds no date before 1900-01-01");
                    }
                }
                serial = BigDecimal.valueOf(s);
            }
        } else if (!(value instanceof BigDecimal || value instanceof Money || value instanceof GbNumber
                || value instanceof Number || value instanceof Boolean || value instanceof String)) {
            throw new XlsxException("xlsx.set: value must be a number, boolean, text, date, datetime, time, duration or money");
        }

        Element root = doc.getDocumentElement();
        Element sheetData = findChild(root, "sheetData");
        if (sheetData == null) {
            throw new XlsxException("xlsx.set: the sheet has no sheetData to hold the cell");
        }

        Element cellEl = findOrCreateCell(doc, root, sheetData, ref, targetCol, targetRow);
        if (findChild(cellEl, "f") != null) {
            throw new XlsxException("xlsx.set: refusing to overwrite a formula cell; the formula would recalculate and revert the value");
        }

        clearChildren(cellEl);
        if (serial != null) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(GbPrint.formatBigDecimal(serial));
            cellEl.appendChild(v);
        } else if (value instanceof BigDecimal bd) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(GbPrint.formatBigDecimal(bd));
            cellEl.appendChild(v);
        } else if (value instanceof Money money) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(GbPrint.formatBigDecimal(money.amount()));
            cellEl.appendChild(v);
        } else if (value instanceof GbNumber num) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(num.kind() == GbNumber.Kind.INEXACT
                    ? GbPrint.formatDouble(num.doubleValue())
                    : GbPrint.formatBigDecimal(num.exactValue()));
            cellEl.appendChild(v);
        } else if (value instanceof Integer || value instanceof Long) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(Long.toString(((Number) value).longValue()));
            cellEl.appendChild(v);
        } else if (value instanceof Number num) {
            cellEl.removeAttribute("t");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(GbPrint.formatBigDecimal(new BigDecimal(num.toString())));
            cellEl.appendChild(v);
        } else if (value instanceof Boolean b) {
            cellEl.setAttribute("t", "b");
            Element v = doc.createElementNS(MAIN_NS, "v");
            v.setTextContent(b ? "1" : "0");
            cellEl.appendChild(v);
        } else if (value instanceof String s) {
            cellEl.setAttribute("t", "inlineStr");
            Element is = doc.createElementNS(MAIN_NS, "is");
            Element t = doc.createElementNS(MAIN_NS, "t");
            t.setTextContent(s);
            is.appendChild(t);
            cellEl.appendChild(is);
        }

        String cellKey = cellKey(sheetName, ref);
        XlsxMoneyMetadata.write(cellEl, value instanceof Money, XlsxMoneyMetadata.isExactDecimal(value));
        if (value instanceof Money) {
            moneyCells.add(cellKey);
            nonMoneyCells.remove(cellKey);
            explicitNumericCells.add(cellKey);
        } else {
            moneyCells.remove(cellKey);
            nonMoneyCells.add(cellKey);
            if (serial == null && (value instanceof BigDecimal || value instanceof GbNumber || value instanceof Number)) {
                explicitNumericCells.add(cellKey);
            } else {
                explicitNumericCells.remove(cellKey);
            }
        }

        sp.data = serializeXml(doc);
        return true;
    }

    public int save(String path) {
        return save(resolvePath(path));
    }

    public int save(Path path) {
        byte[] zipBytes = writeDeterministicZip();
        try {
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            Files.write(path, zipBytes);
        } catch (IOException e) {
            throw new XlsxException("xlsx.save: cannot write " + path + ": " + e.getMessage(), e);
        }
        return zipBytes.length;
    }

    public static CheckResult check(XlsxCookbookWorkbook wb, String sheetName) {
        return wb.check(sheetName);
    }

    public CheckResult check(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new CheckResult(0, 0, 0, 0, List.of());
        }
        List<Cell> sheetCells = cells(sheetName);
        Map<String, Map<String, XlsxFormulaEngine.Val>> cache = new HashMap<>();

        long agree = 0, disagree = 0, volatileSkipped = 0, unsupported = 0;
        List<CheckNote> notes = new ArrayList<>();

        for (Cell c : sheetCells) {
            if (c.formula() == null) {
                continue;
            }
            XlsxFormulaEngine.Val cachedVal = cellToVal(sheetName, c);
            if (XlsxCookbookFormula.isVolatileFormula(c.formula())) {
                volatileSkipped++;
                notes.add(new CheckNote(c.ref(), "volatile", c.formula(),
                        "(not evaluated: volatile)", cachedVal.toDisplayText(), ""));
                continue;
            }
            XlsxFormulaEngine.EvalOutcome out = XlsxCookbookFormula.evaluate(
                    c.formula(), sheetName, (sh, r) -> lookupVal(cache, sh, r));
            if (out.unsupported()) {
                unsupported++;
                notes.add(new CheckNote(c.ref(), "unsupported", c.formula(),
                        out.value().toDisplayText(), cachedVal.toDisplayText(), out.blockedBy()));
                continue;
            }
            if (valuesAgree(out.value(), cachedVal)) {
                agree++;
            } else {
                disagree++;
                notes.add(new CheckNote(c.ref(), "disagree", c.formula(),
                        out.value().toDisplayText(), cachedVal.toDisplayText(), ""));
            }
        }
        return new CheckResult(agree, disagree, volatileSkipped, unsupported, notes);
    }

    public RecalcResult recalc() {
        long evaluated = 0, changed = 0, circular = 0, unsupported = 0;
        for (SheetEntry s : sheets) {
            if (s.partPath == null) continue;
            RecalcResult r = recalc(s.name);
            evaluated += r.evaluated();
            changed += r.changed();
            circular += r.circular();
            unsupported += r.unsupported();
        }
        return new RecalcResult(evaluated, changed, circular, unsupported);
    }

    public RecalcResult recalc(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new RecalcResult(0, 0, 0, 0);
        }
        Part sp = requirePart(sheet.partPath);
        Document doc = parsePart(sp);
        ensureStylesLoaded();

        List<Cell> sheetCells = cells(sheetName);
        Map<String, XlsxFormulaEngine.Val> sheetVals = new LinkedHashMap<>();
        List<Cell> formulaCells = new ArrayList<>();
        Map<String, Integer> formulaIndex = new HashMap<>();

        for (Cell c : sheetCells) {
            String key = c.ref().toUpperCase(Locale.ROOT);
            sheetVals.put(key, cellToVal(sheetName, c));
            if (c.formula() != null) {
                formulaIndex.put(key, formulaCells.size());
                formulaCells.add(c);
            }
        }

        int n = formulaCells.size();
        int[] state = new int[n]; // 0 = unvisited, 1 = visiting, 2 = visited
        boolean[] circ = new boolean[n];
        List<Integer> order = new ArrayList<>(n);

        for (int i = 0; i < n; i++) {
            if (state[i] == 0) {
                topoVisit(i, sheetName, formulaCells, formulaIndex, state, circ, order);
            }
        }

        Map<String, Map<String, XlsxFormulaEngine.Val>> cache = new HashMap<>();
        cache.put(sheetName, sheetVals);

        long evaluated = 0, changed = 0, circularCount = 0, unsupportedCount = 0;
        Map<String, XlsxFormulaEngine.Val> evaluatedCells = new HashMap<>();
        Set<String> changedCells = new HashSet<>();

        for (int idx : order) {
            if (circ[idx]) {
                circularCount++;
                continue;
            }
            Cell c = formulaCells.get(idx);
            String key = c.ref().toUpperCase(Locale.ROOT);
            XlsxFormulaEngine.Val prev = sheetVals.getOrDefault(key, XlsxFormulaEngine.Val.EMPTY);
            XlsxFormulaEngine.EvalOutcome out = XlsxCookbookFormula.evaluate(
                    c.formula(), sheetName, (sh, r) -> lookupVal(cache, sh, r));
            if (out.unsupported()) {
                unsupportedCount++;
                continue;
            }
            evaluated++;
            XlsxFormulaEngine.Val nextVal = out.value();
            sheetVals.put(key, nextVal);
            String fullKey = cellKey(sheetName, key);
            if (nextVal.money()) {
                moneyCells.add(fullKey);
                nonMoneyCells.remove(fullKey);
            } else {
                moneyCells.remove(fullKey);
                nonMoneyCells.add(fullKey);
            }
            if (!valuesAgree(nextVal, prev)) {
                changed++;
                changedCells.add(key);
            }
            evaluatedCells.put(key, nextVal);
        }

        boolean dirty = false;
        if (!evaluatedCells.isEmpty()) {
            Element sheetData = findChild(doc.getDocumentElement(), "sheetData");
            if (sheetData != null) {
                for (Node r = sheetData.getFirstChild(); r != null; r = r.getNextSibling()) {
                    if (!(r instanceof Element rowEl) || !"row".equals(localName(rowEl))) continue;
                    for (Node c = rowEl.getFirstChild(); c != null; c = c.getNextSibling()) {
                        if (!(c instanceof Element cellEl) || !"c".equals(localName(cellEl))) continue;
                        String ref = cellEl.getAttribute("r").toUpperCase(Locale.ROOT);
                        XlsxFormulaEngine.Val nv = evaluatedCells.get(ref);
                        if (nv != null && (changedCells.contains(ref)
                                || nv.money() != XlsxMoneyMetadata.hasMoney(cellEl)
                                || XlsxMoneyMetadata.hasExactDecimal(cellEl))) {
                            writeCachedFormulaVal(doc, cellEl, nv);
                            dirty = true;
                        }
                    }
                }
            }
        }
        if (dirty) sp.data = serializeXml(doc);

        return new RecalcResult(evaluated, changed, circularCount, unsupportedCount);
    }

    private void topoVisit(int i, String sheetName, List<Cell> formulaCells, Map<String, Integer> formulaIndex,
                           int[] state, boolean[] circ, List<Integer> order) {
        if (state[i] == 1) {
            circ[i] = true;
            return;
        }
        if (state[i] == 2) {
            return;
        }
        state[i] = 1;
        Set<XlsxCookbookFormula.CellCoord> deps = XlsxCookbookFormula.extractDependencies(formulaCells.get(i).formula(), sheetName);
        for (XlsxCookbookFormula.CellCoord dep : deps) {
            if (!dep.sheet().equals(sheetName)) continue;
            String depRef = XlsxCookbookFormula.formatCellRef(dep.col(), dep.row());
            Integer j = formulaIndex.get(depRef);
            if (j != null) {
                if (state[j] == 1) {
                    circ[i] = true;
                    circ[j] = true;
                } else {
                    topoVisit(j, sheetName, formulaCells, formulaIndex, state, circ, order);
                    if (circ[j]) {
                        circ[i] = true;
                    }
                }
            }
        }
        state[i] = 2;
        order.add(i);
    }

    private void writeCachedFormulaVal(Document doc, Element cellEl, XlsxFormulaEngine.Val val) {
        XlsxMoneyMetadata.write(cellEl, val.money(), false);
        Element existingV = findChild(cellEl, "v");
        if (existingV != null) {
            cellEl.removeChild(existingV);
        }
        Element v = doc.createElementNS(MAIN_NS, "v");
        switch (val.kind()) {
            case NUMBER -> {
                cellEl.removeAttribute("t");
                v.setTextContent(GbPrint.formatBigDecimal(val.decimalValue()));
            }
            case BOOLEAN -> {
                cellEl.setAttribute("t", "b");
                v.setTextContent(val.bool() ? "1" : "0");
            }
            case STRING -> {
                cellEl.setAttribute("t", "str");
                v.setTextContent(val.str());
            }
            case ERROR -> {
                cellEl.setAttribute("t", "e");
                v.setTextContent(val.str());
            }
            case EMPTY, RANGE -> {
                cellEl.removeAttribute("t");
                v.setTextContent("");
            }
        }
        cellEl.appendChild(v);
    }

    private XlsxFormulaEngine.Val lookupVal(Map<String, Map<String, XlsxFormulaEngine.Val>> cache,
                                            String sheetName, String ref) {
        Map<String, XlsxFormulaEngine.Val> sheetMap = cache.computeIfAbsent(sheetName, sh -> {
            Map<String, XlsxFormulaEngine.Val> m = new HashMap<>();
            if (findSheet(sh) != null) {
                for (Cell c : cells(sh)) {
                    m.put(c.ref().toUpperCase(Locale.ROOT), cellToVal(sh, c));
                }
            }
            return m;
        });
        return sheetMap.getOrDefault(ref.toUpperCase(Locale.ROOT), XlsxFormulaEngine.Val.EMPTY);
    }

    private XlsxFormulaEngine.Val cellToVal(String sheetName, Cell c) {
        XlsxFormulaEngine.Val value = switch (c.kind()) {
            case "number" -> XlsxFormulaEngine.Val.ofDec((BigDecimal) c.value(), isMoneyCell(sheetName, c));
            case "date", "datetime", "time", "duration" ->
                    XlsxFormulaEngine.Val.ofDec(c.serial() != null ? c.serial() : BigDecimal.ZERO);
            case "boolean" -> XlsxFormulaEngine.Val.ofBool((Boolean) c.value());
            case "text" -> XlsxFormulaEngine.Val.ofStr((String) c.value());
            case "error" -> XlsxFormulaEngine.Val.ofErr((String) c.value());
            default -> XlsxFormulaEngine.Val.EMPTY;
        };
        return value.withMoney(moneyCells.contains(cellKey(sheetName, c.ref())));
    }

    private boolean isMoneyCell(String sheetName, Cell c) {
        String key = cellKey(sheetName, c.ref());
        if (moneyCells.contains(key)) {
            return true;
        }
        if (nonMoneyCells.contains(key)) {
            return false;
        }
        return isCurrencyFormat(c.format());
    }

    private static String cellKey(String sheetName, String ref) {
        return sheetName + "\0" + ref.toUpperCase(Locale.ROOT);
    }

    private static boolean isCurrencyFormat(String formatCode) {
        if (formatCode == null || formatCode.isEmpty()) {
            return false;
        }
        return formatCode.indexOf('$') >= 0
                || formatCode.indexOf('€') >= 0
                || formatCode.indexOf('£') >= 0
                || formatCode.indexOf('¥') >= 0
                || formatCode.indexOf('¤') >= 0;
    }

    private static boolean valuesAgree(XlsxFormulaEngine.Val a, XlsxFormulaEngine.Val b) {
        if (a.kind() != b.kind()) {
            return false;
        }
        return switch (a.kind()) {
            case NUMBER -> {
                BigDecimal diff = a.decimalValue().subtract(b.decimalValue()).abs();
                BigDecimal scale = a.decimalValue().abs().max(b.decimalValue().abs());
                yield diff.compareTo(scale.multiply(CHECK_TOLERANCE)) <= 0
                        || diff.compareTo(CHECK_TOLERANCE) <= 0;
            }
            case BOOLEAN -> a.bool() == b.bool();
            case STRING, ERROR -> a.str().equals(b.str());
            case EMPTY -> true;
            case RANGE -> false;
        };
    }

    private Cell decodeCell(String sheetName, Element cellEl) {
        String ref = cellEl.getAttribute("r");
        if (ref.isEmpty()) {
            return null;
        }
        if (XlsxMoneyMetadata.hasMoney(cellEl)) {
            moneyCells.add(cellKey(sheetName, ref));
        }
        String t = cellEl.getAttribute("t");
        String sAttr = cellEl.getAttribute("s");
        Element fEl = findChild(cellEl, "f");
        String formula = fEl != null ? fEl.getTextContent() : null;
        Element vEl = findChild(cellEl, "v");
        String vText = vEl != null ? vEl.getTextContent() : null;

        if ("s".equals(t)) {
            int idx = vText != null && !vText.isEmpty() ? Integer.parseInt(vText.trim()) : -1;
            String text = (idx >= 0 && idx < sharedStrings.size()) ? sharedStrings.get(idx) : "";
            return new Cell(ref, "text", text, formula, null, null);
        }
        if ("inlineStr".equals(t)) {
            Element isEl = findChild(cellEl, "is");
            String text = isEl != null ? collectText(isEl) : "";
            return new Cell(ref, "text", text, formula, null, null);
        }
        if ("str".equals(t)) {
            return new Cell(ref, "text", vText != null ? vText : "", formula, null, null);
        }
        if ("b".equals(t)) {
            boolean val = "1".equals(vText) || "true".equalsIgnoreCase(vText);
            return new Cell(ref, "boolean", val, formula, null, null);
        }
        if ("e".equals(t)) {
            return new Cell(ref, "error", vText != null ? vText : "#ERROR", formula, null, null);
        }
        if (vText == null || vText.isEmpty()) {
            return new Cell(ref, "empty", GbPrint.Missing.UNKNOWN, formula, null, null);
        }
        BigDecimal num = XlsxCookbookFormula.normalize(new BigDecimal(vText.trim()));
        String fmtCode = resolveFormatCode(sAttr);
        int numFmtId = resolveNumFmtId(sAttr);
        if (!moneyCells.contains(cellKey(sheetName, ref)) && !explicitNumericCells.contains(cellKey(sheetName, ref))
                && isDateFormat(numFmtId, fmtCode)) {
            LocalDate date = serialToLocalDate(num, date1904);
            return new Cell(ref, "date", GbDateTime.date(date, GbDateTime.Precision.DAY), formula, num, fmtCode);
        }
        return new Cell(ref, "number", num, formula, null, fmtCode);
    }

    private int resolveNumFmtId(String sAttr) {
        if (sAttr == null || sAttr.isEmpty()) {
            return 0;
        }
        int idx = Integer.parseInt(sAttr.trim());
        if (idx >= 0 && idx < cellXfNumFmtIds.size()) {
            return cellXfNumFmtIds.get(idx);
        }
        return 0;
    }

    private String resolveFormatCode(String sAttr) {
        int id = resolveNumFmtId(sAttr);
        if (customNumFmts.containsKey(id)) {
            return customNumFmts.get(id);
        }
        return switch (id) {
            case 14 -> "mm-dd-yy";
            case 15 -> "d-mmm-yy";
            case 16 -> "d-mmm";
            case 17 -> "mmm-yy";
            case 22 -> "m/d/yy h:mm";
            default -> null;
        };
    }

    private static boolean isDateFormat(int numFmtId, String code) {
        if (numFmtId >= 14 && numFmtId <= 17) {
            return true;
        }
        if (code == null || code.isEmpty()) {
            return false;
        }
        String lower = stripQuoted(code).toLowerCase(Locale.ROOT);
        return (lower.contains("yy") || lower.contains("dd")) && !lower.contains("h");
    }

    private static String stripQuoted(String code) {
        StringBuilder sb = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < code.length(); i++) {
            char ch = code.charAt(i);
            if (ch == '"') {
                inQuote = !inQuote;
            } else if (!inQuote) {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private static LocalDate serialToLocalDate(BigDecimal serial, boolean is1904) {
        long wholeDays = serial.setScale(0, RoundingMode.FLOOR).longValueExact();
        if (is1904) {
            return LocalDate.of(1904, 1, 1).plusDays(wholeDays);
        }
        if (wholeDays <= 59) {
            return LocalDate.of(1899, 12, 31).plusDays(wholeDays);
        }
        return LocalDate.of(1899, 12, 30).plusDays(wholeDays);
    }

    private Element findOrCreateCell(Document doc, Element root, Element sheetData,
                                     String ref, int targetCol, int targetRow) {
        Element rowEl = null;
        Element insertRowBefore = null;
        for (Node r = sheetData.getFirstChild(); r != null; r = r.getNextSibling()) {
            if (!(r instanceof Element el) || !"row".equals(localName(el))) continue;
            String rAttr = el.getAttribute("r");
            int rn = rAttr.isEmpty() ? 0 : Integer.parseInt(rAttr);
            if (rn == targetRow) {
                rowEl = el;
                break;
            }
            if (rn > targetRow) {
                insertRowBefore = el;
                break;
            }
        }
        if (rowEl == null) {
            rowEl = doc.createElementNS(MAIN_NS, "row");
            rowEl.setAttribute("r", Integer.toString(targetRow));
            if (insertRowBefore != null) {
                sheetData.insertBefore(rowEl, insertRowBefore);
            } else {
                sheetData.appendChild(rowEl);
            }
        }
        Element insertCellBefore = null;
        for (Node c = rowEl.getFirstChild(); c != null; c = c.getNextSibling()) {
            if (!(c instanceof Element el) || !"c".equals(localName(el))) continue;
            int[] cr = XlsxCookbookFormula.parseCellRef(el.getAttribute("r"));
            if (cr == null) continue;
            if (cr[0] == targetCol) {
                return el;
            }
            if (cr[0] > targetCol) {
                insertCellBefore = el;
                break;
            }
        }
        Element cellEl = doc.createElementNS(MAIN_NS, "c");
        cellEl.setAttribute("r", ref.toUpperCase(Locale.ROOT));
        if (insertCellBefore != null) {
            rowEl.insertBefore(cellEl, insertCellBefore);
        } else {
            rowEl.appendChild(cellEl);
        }
        widenDimension(root, targetCol, targetRow);
        return cellEl;
    }

    private static void widenDimension(Element root, int col, int row) {
        Element dim = findChild(root, "dimension");
        if (dim == null) return;
        String dv = dim.getAttribute("ref");
        int c0 = col, r0 = row, c1 = col, r1 = row;
        if (!dv.isEmpty()) {
            String[] parts = dv.split(":", 2);
            int[] a = XlsxCookbookFormula.parseCellRef(parts[0]);
            if (a != null) {
                c0 = Math.min(c0, a[0]); r0 = Math.min(r0, a[1]);
                c1 = Math.max(c1, a[0]); r1 = Math.max(r1, a[1]);
            }
            if (parts.length == 2) {
                int[] b = XlsxCookbookFormula.parseCellRef(parts[1]);
                if (b != null) {
                    c0 = Math.min(c0, b[0]); r0 = Math.min(r0, b[1]);
                    c1 = Math.max(c1, b[0]); r1 = Math.max(r1, b[1]);
                }
            }
        }
        dim.setAttribute("ref", XlsxCookbookFormula.formatCellRef(c0, r0) + ":" + XlsxCookbookFormula.formatCellRef(c1, r1));
    }

    private byte[] writeDeterministicZip() {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        ByteArrayOutputStream dir = new ByteArrayOutputStream();

        for (Part p : parts) {
            byte[] raw = p.data;
            byte[] compressed = rawDeflate(raw);
            boolean stored = compressed.length >= raw.length;
            byte[] payload = stored ? raw : compressed;
            int method = stored ? 0 : 8;

            CRC32 crc32 = new CRC32();
            crc32.update(raw);
            long crc = crc32.getValue();

            byte[] nameBytes = p.name.getBytes(StandardCharsets.UTF_8);
            int localOffset = body.size();

            // Local file header (exact match to src/modules/xlsx.c:1227-1239)
            put32(body, 0x04034b50L);
            put16(body, 20);
            put16(body, 0);
            put16(body, method);
            put16(body, 0);      // fixed mod time
            put16(body, 0x21);   // fixed mod date (1980-01-01)
            put32(body, crc);
            put32(body, payload.length);
            put32(body, raw.length);
            put16(body, nameBytes.length);
            put16(body, 0);
            body.write(nameBytes, 0, nameBytes.length);
            body.write(payload, 0, payload.length);

            // Central directory entry (exact match to src/modules/xlsx.c:1243-1260)
            put32(dir, 0x02014b50L);
            put16(dir, 20);
            put16(dir, 20);
            put16(dir, 0);
            put16(dir, method);
            put16(dir, 0);
            put16(dir, 0x21);
            put32(dir, crc);
            put32(dir, payload.length);
            put32(dir, raw.length);
            put16(dir, nameBytes.length);
            put16(dir, 0);
            put16(dir, 0);
            put16(dir, 0);
            put16(dir, 0);
            put32(dir, 0);
            put32(dir, localOffset);
            dir.write(nameBytes, 0, nameBytes.length);
        }

        int cdOffset = body.size();
        byte[] dirBytes = dir.toByteArray();
        body.write(dirBytes, 0, dirBytes.length);

        // End of central directory record
        put32(body, 0x06054b50L);
        put16(body, 0);
        put16(body, 0);
        put16(body, parts.size());
        put16(body, parts.size());
        put32(body, dirBytes.length);
        put32(body, cdOffset);
        put16(body, 0);
        return body.toByteArray();
    }

    private static byte[] rawDeflate(byte[] raw) {
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true);
        try {
            deflater.setInput(raw);
            deflater.finish();
            ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length);
            byte[] buf = new byte[4096];
            while (!deflater.finished()) {
                int n = deflater.deflate(buf);
                if (n > 0) {
                    out.write(buf, 0, n);
                } else if (deflater.needsInput()) {
                    break;
                }
            }
            return out.toByteArray();
        } finally {
            deflater.end();
        }
    }

    private static void put16(ByteArrayOutputStream out, int v) {
        out.write(v & 0xFF);
        out.write((v >>> 8) & 0xFF);
    }

    private static void put32(ByteArrayOutputStream out, long v) {
        out.write((int) (v & 0xFF));
        out.write((int) ((v >>> 8) & 0xFF));
        out.write((int) ((v >>> 16) & 0xFF));
        out.write((int) ((v >>> 24) & 0xFF));
    }

    private Document parsePart(Part part) {
        part.modelled = true;
        try {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setNamespaceAware(true);
            factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            return builder.parse(new ByteArrayInputStream(part.data));
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new XlsxException("xlsx: part is not well-formed XML: " + part.name, e);
        }
    }

    private static byte[] serializeXml(Document doc) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>\n");
        writeElement(sb, doc.getDocumentElement());
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static void writeElement(StringBuilder sb, Element el) {
        String tag = el.getTagName();
        sb.append('<').append(tag);
        NamedNodeMap attrs = el.getAttributes();
        for (int i = 0; i < attrs.getLength(); i++) {
            Node a = attrs.item(i);
            sb.append(' ').append(a.getNodeName()).append("=\"");
            appendEscapedAttr(sb, a.getNodeValue());
            sb.append('"');
        }
        NodeList children = el.getChildNodes();
        if (children.getLength() == 0) {
            sb.append("/>");
            return;
        }
        sb.append('>');
        for (int i = 0; i < children.getLength(); i++) {
            Node child = children.item(i);
            if (child instanceof Element childEl) {
                writeElement(sb, childEl);
            } else if (child.getNodeType() == Node.TEXT_NODE || child.getNodeType() == Node.CDATA_SECTION_NODE) {
                appendEscapedText(sb, child.getNodeValue());
            }
        }
        sb.append("</").append(tag).append('>');
    }

    private static void appendEscapedText(StringBuilder sb, String text) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                default -> sb.append(ch);
            }
        }
    }

    private static void appendEscapedAttr(StringBuilder sb, String text) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            switch (ch) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                default -> sb.append(ch);
            }
        }
    }

    private SheetEntry findSheet(String name) {
        for (SheetEntry s : sheets) {
            if (s.name.equals(name)) {
                return s;
            }
        }
        return null;
    }

    private SheetEntry requireSheet(String name) {
        SheetEntry s = findSheet(name);
        if (s == null) {
            throw new XlsxException("xlsx: no such sheet: " + name);
        }
        return s;
    }

    private Part requirePart(String path) {
        Part p = partByName.get(path);
        if (p == null) {
            throw new XlsxException("xlsx: sheet part missing from the container");
        }
        return p;
    }

    private static String normalizeXlTarget(String target) {
        if (target.startsWith("/")) {
            return target.substring(1);
        }
        if (target.startsWith("xl/")) {
            return target;
        }
        return "xl/" + target;
    }

    private static String localName(Element el) {
        String ln = el.getLocalName();
        return ln != null ? ln : el.getTagName();
    }

    private static Element findChild(Element parent, String localName) {
        for (Node n = parent.getFirstChild(); n != null; n = n.getNextSibling()) {
            if (n instanceof Element el && localName.equals(localName(el))) {
                return el;
            }
        }
        return null;
    }

    private static void clearChildren(Element el) {
        while (el.getFirstChild() != null) {
            el.removeChild(el.getFirstChild());
        }
    }

    private static String collectText(Element el) {
        StringBuilder sb = new StringBuilder();
        NodeList nodes = el.getElementsByTagName("*");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element child = (Element) nodes.item(i);
            if ("t".equals(localName(child))) {
                sb.append(child.getTextContent());
            }
        }
        return sb.toString();
    }
}
