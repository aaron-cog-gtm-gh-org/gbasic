package org.gbasic.migration.runtime;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

public final class GbXlsx {
    public record PartInfo(String name, long bytes, boolean modelled) {}

    public record Dims(boolean cells, long firstRow, long lastRow, long firstCol, long lastCol) {}

    public record CellInfo(String ref, String kind, long style, String format, String formula, Object value) {}

    public record MergeRange(int firstRow, int firstCol, int lastRow, int lastCol) {}

    public record GridCell(int column, Object value, String kind) {}

    public record GridSheet(Map<Integer, List<GridCell>> rows, List<MergeRange> merges) {}

    public record CheckNote(String ref, String verdict, String formula, String computed, String cached, String blockedBy) {}

    public record CheckResult(long agree, long disagree, long volatileSkipped, long unsupported, List<CheckNote> notes) {}

    public record RecalcResult(long evaluated, long changed, long circular, long unsupported) {}

    public record CellStyleOptions(String format, Boolean bold, String fill) {
        public static final CellStyleOptions NONE = new CellStyleOptions(null, null, null);

        public static CellStyleOptions format(String format) {
            return new CellStyleOptions(format, null, null);
        }

        public static CellStyleOptions bold(boolean bold) {
            return new CellStyleOptions(null, bold, null);
        }

        public static CellStyleOptions boldAndFill(boolean bold, String fill) {
            return new CellStyleOptions(null, bold, fill);
        }

        public static CellStyleOptions formatAndBold(String format, boolean bold) {
            return new CellStyleOptions(format, bold, null);
        }
    }

    private static final class Part {
        final String name;
        byte[] data;
        boolean modelled;
        final Set<String> exactDecimals = new HashSet<>();

        Part(String name, byte[] data) {
            this.name = name;
            this.data = data;
            this.modelled = false;
        }
    }

    private static final class SheetEntry {
        final String name;
        final int sheetId;
        final String relId;
        final String partPath; // null for partless macro/module sheets

        SheetEntry(String name, int sheetId, String relId, String partPath) {
            this.name = name;
            this.sheetId = sheetId;
            this.relId = relId;
            this.partPath = partPath;
        }
    }

    private static final class RawCell {
        final String ref;
        final int row;
        final int col;
        String type; // "s", "inlineStr", "str", "b", "e", "n", or ""
        int style;
        String formula;
        String rawValue;
        String inlineText;
        boolean arrayFormula;
        boolean money;
        boolean exactDecimal;
        boolean legacyDecimal;

        RawCell(String ref, int row, int col) {
            this.ref = ref;
            this.row = row;
            this.col = col;
            this.type = "";
        }
    }

    private static final class SheetModel {
        final TreeMap<Integer, TreeMap<Integer, RawCell>> rows = new TreeMap<>();
        final List<MergeRange> merges = new ArrayList<>();
        List<Double> colWidths = new ArrayList<>();
        int freezeRows;
        int freezeCols;
        String autoFilterRef;

        RawCell get(int row, int col) {
            TreeMap<Integer, RawCell> r = rows.get(row);
            return r == null ? null : r.get(col);
        }

        void put(RawCell c) {
            rows.computeIfAbsent(c.row, k -> new TreeMap<>()).put(c.col, c);
        }

        List<RawCell> allCells() {
            List<RawCell> list = new ArrayList<>();
            for (TreeMap<Integer, RawCell> r : rows.values()) {
                list.addAll(r.values());
            }
            return list;
        }

        int lastRow() {
            return rows.isEmpty() ? 0 : rows.lastKey();
        }
    }

    private record XfEntry(int numFmtId, int fontId, int fillId) {}

    private final LinkedHashMap<String, Part> parts = new LinkedHashMap<>();
    private final List<SheetEntry> sheets = new ArrayList<>();
    private final List<String> sharedStrings = new ArrayList<>();
    private boolean date1904;

    private boolean stylesLoaded;
    private final LinkedHashMap<Integer, String> customNumFmts = new LinkedHashMap<>();
    private final List<Boolean> fontsBold = new ArrayList<>();
    private final List<String> fillsRgb = new ArrayList<>();
    private final List<XfEntry> xfs = new ArrayList<>();

    private GbXlsx() {}

    public static Path resolvePath(String rawPath) {
        Path p = Path.of(rawPath);
        if (Files.exists(p) || p.isAbsolute()) {
            return p;
        }
        String repoRoot = System.getProperty("gbasic.repo.root");
        if (repoRoot != null && !repoRoot.isBlank()) {
            Path resolved = Path.of(repoRoot).resolve(rawPath);
            if (Files.exists(resolved)) {
                return resolved;
            }
        }
        return p;
    }

    public static GbXlsx open(String path) {
        return open(resolvePath(path));
    }

    public static GbXlsx open(Path path) {
        try {
            byte[] zipBytes = Files.readAllBytes(path);
            GbXlsx wb = new GbXlsx();
            try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (!entry.isDirectory()) {
                        wb.parts.put(entry.getName(), new Part(entry.getName(), zis.readAllBytes()));
                    }
                    zis.closeEntry();
                }
            }
            wb.loadSheets();
            wb.loadSharedStrings();
            return wb;
        } catch (IOException e) {
            throw new UncheckedIOException("xlsx.open failed: " + path, e);
        }
    }

    public static GbXlsx create() {
        return create("Sheet1");
    }

    public static GbXlsx create(String firstSheet) {
        if (firstSheet == null || firstSheet.isEmpty()) {
            throw new IllegalArgumentException("xlsx.new: sheet name cannot be empty");
        }
        GbXlsx wb = new GbXlsx();
        wb.initDefaultStyles();
        wb.sheets.add(new SheetEntry(firstSheet, 1, "rId1", "xl/worksheets/sheet1.xml"));
        wb.parts.put("[Content_Types].xml", new Part("[Content_Types].xml", wb.buildContentTypesXml()));
        wb.parts.put("_rels/.rels", new Part("_rels/.rels", ROOT_RELS.getBytes(StandardCharsets.UTF_8)));
        wb.parts.put("xl/workbook.xml", new Part("xl/workbook.xml", wb.buildWorkbookXml()));
        wb.parts.get("xl/workbook.xml").modelled = true;
        wb.parts.put("xl/_rels/workbook.xml.rels", new Part("xl/_rels/workbook.xml.rels", wb.buildWorkbookRelsXml()));
        wb.parts.get("xl/_rels/workbook.xml.rels").modelled = true;
        wb.parts.put("xl/styles.xml", new Part("xl/styles.xml", wb.buildStylesXml()));
        wb.parts.get("xl/styles.xml").modelled = true;
        wb.parts.put("xl/worksheets/sheet1.xml", new Part("xl/worksheets/sheet1.xml",
                wb.buildWorksheetXml(new SheetModel())));
        return wb;
    }

    public String typeName() {
        return "workbook";
    }

    public List<String> sheets() {
        List<String> names = new ArrayList<>(sheets.size());
        for (SheetEntry s : sheets) {
            names.add(s.name);
        }
        return Collections.unmodifiableList(names);
    }

    public void addSheet(String name) {
        if (name == null || name.isEmpty()) {
            throw new IllegalArgumentException("xlsx.add_sheet: sheet name cannot be empty");
        }
        if (findSheet(name) != null) {
            throw new IllegalArgumentException("xlsx.add_sheet: sheet already exists: " + name);
        }
        int nextId = sheets.size() + 1;
        String relId = "rId" + nextId;
        String partPath = "xl/worksheets/sheet" + nextId + ".xml";
        sheets.add(new SheetEntry(name, nextId, relId, partPath));
        parts.put(partPath, new Part(partPath, buildWorksheetXml(new SheetModel())));
        parts.put("xl/workbook.xml", modelledPart("xl/workbook.xml", buildWorkbookXml()));
        parts.put("xl/_rels/workbook.xml.rels", modelledPart("xl/_rels/workbook.xml.rels", buildWorkbookRelsXml()));
        parts.put("[Content_Types].xml", new Part("[Content_Types].xml", buildContentTypesXml()));
    }

    public List<PartInfo> parts() {
        List<PartInfo> out = new ArrayList<>(parts.size());
        for (Part p : parts.values()) {
            out.add(new PartInfo(p.name, p.data.length, p.modelled));
        }
        return Collections.unmodifiableList(out);
    }

    public String part(String name) {
        Part p = parts.get(name);
        return p == null ? null : new String(p.data, StandardCharsets.UTF_8);
    }

    public Dims dims(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new Dims(false, 0, 0, 0, 0);
        }
        SheetModel model = loadSheetModel(sheet);
        List<RawCell> cells = model.allCells();
        if (cells.isEmpty()) {
            return new Dims(false, 0, 0, 0, 0);
        }
        int minR = Integer.MAX_VALUE;
        int maxR = Integer.MIN_VALUE;
        int minC = Integer.MAX_VALUE;
        int maxC = Integer.MIN_VALUE;
        for (RawCell c : cells) {
            minR = Math.min(minR, c.row);
            maxR = Math.max(maxR, c.row);
            minC = Math.min(minC, c.col);
            maxC = Math.max(maxC, c.col);
        }
        return new Dims(true, minR, maxR, minC, maxC);
    }

    public List<CellInfo> cells(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return List.of();
        }
        ensureStylesLoaded();
        SheetModel model = loadSheetModel(sheet);
        List<CellInfo> out = new ArrayList<>();
        for (RawCell c : model.allCells()) {
            out.add(toCellInfo(c));
        }
        return Collections.unmodifiableList(out);
    }

    public CellInfo cell(String sheetName, String ref) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return null;
        }
        int[] rc = XlsxFormatUtil.parseCellRef(ref);
        if (rc == null) {
            throw new IllegalArgumentException("xlsx: invalid cell ref: " + ref);
        }
        ensureStylesLoaded();
        SheetModel model = loadSheetModel(sheet);
        RawCell raw = model.get(rc[1], rc[0]);
        return raw == null ? null : toCellInfo(raw);
    }

    public GridSheet gridSheet(String sheetName) {
        return gridSheet(sheetName, false);
    }

    public GridSheet gridSheetWithNativeNumbers(String sheetName) {
        return gridSheet(sheetName, true);
    }

    private GridSheet gridSheet(String sheetName, boolean nativeNumbers) {
        SheetModel model = loadSheetModel(requireSheet(sheetName));
        ensureStylesLoaded();
        var rows = new LinkedHashMap<Integer, List<GridCell>>();
        for (var entry : model.rows.entrySet()) {
            var cells = new ArrayList<GridCell>();
            for (RawCell cell : entry.getValue().values()) {
                cells.add(toGridCell(cell, nativeNumbers));
            }
            rows.put(entry.getKey(), List.copyOf(cells));
        }
        return new GridSheet(Collections.unmodifiableMap(rows), List.copyOf(model.merges));
    }

    private GridCell toGridCell(RawCell cell, boolean nativeNumbers) {
        CellInfo info = toCellInfo(cell, nativeNumbers);
        if (info.value == GbPrint.Missing.UNKNOWN) {
            return new GridCell(cell.col, info.value, "blank");
        }
        if (!"number".equals(info.kind) && !"date".equals(info.kind)) {
            return new GridCell(cell.col, info.value, info.kind);
        }
        BigDecimal serial = XlsxFormatUtil.tryParseDecimal(cell.rawValue);
        if (serial != null && !cell.money) {
            var cls = XlsxFormatUtil.classifyFormat(info.format);
            if (cls == XlsxFormatUtil.FormatClass.DURATION) {
                long seconds = serial.multiply(BigDecimal.valueOf(86400)).setScale(0, RoundingMode.HALF_UP)
                        .longValueExact();
                return new GridCell(cell.col, new GbDuration(0, 0, 0, 0, (int) (seconds / 3600),
                        (int) ((seconds / 60) % 60), (int) (seconds % 60)), "duration");
            }
            if (serial.signum() >= 0 && (cls == XlsxFormatUtil.FormatClass.TIME
                    || cls == XlsxFormatUtil.FormatClass.DATE || cls == XlsxFormatUtil.FormatClass.DATETIME)) {
                BigDecimal day = serial.setScale(0, RoundingMode.FLOOR);
                long seconds = serial.subtract(day).multiply(BigDecimal.valueOf(86400))
                        .setScale(0, RoundingMode.HALF_UP).longValueExact();
                LocalTime clock = LocalTime.ofSecondOfDay(seconds % 86400);
                if (cls == XlsxFormatUtil.FormatClass.TIME) {
                    return new GridCell(cell.col, GbDateTime.time(clock, GbDateTime.Precision.SECOND), "time");
                }
                LocalDate date = XlsxFormatUtil.serialToLocalDate(day.add(BigDecimal.valueOf(seconds / 86400)),
                        date1904);
                if (date != null) {
                    return cls == XlsxFormatUtil.FormatClass.DATE
                            ? new GridCell(cell.col, GbDateTime.date(date, GbDateTime.Precision.DAY), "date")
                            : new GridCell(cell.col, new GbDateTime(date.atTime(clock), GbDateTime.Precision.SECOND,
                                    false), "datetime");
                }
                return new GridCell(cell.col, gridNumber(cell, "", serial, nativeNumbers), "number");
            }
        }
        return new GridCell(cell.col, info.value, info.kind);
    }

    public void set(String sheetName, String ref, Object value) {
        set(sheetName, ref, value, CellStyleOptions.NONE);
    }

    public void set(String sheetName, String ref, Object value, CellStyleOptions options) {
        writeCell(sheetName, ref, value, false, options);
    }

    public void setFormula(String sheetName, String ref, String formula) {
        setFormula(sheetName, ref, formula, CellStyleOptions.NONE);
    }

    public void setFormula(String sheetName, String ref, String formula, CellStyleOptions options) {
        writeCell(sheetName, ref, formula, true, options);
    }

    public void columnWidths(String sheetName, List<Double> widths) {
        SheetEntry sheet = requireWritableSheet(sheetName, "xlsx.column_widths");
        SheetModel model = loadSheetModel(sheet);
        model.colWidths = new ArrayList<>(widths);
        saveSheetModel(sheet, model);
    }

    public void freeze(String sheetName, int rows, int cols) {
        if (rows < 0 || cols < 0) {
            throw new IllegalArgumentException("xlsx.freeze: rows and cols must be non-negative");
        }
        SheetEntry sheet = requireWritableSheet(sheetName, "xlsx.freeze");
        SheetModel model = loadSheetModel(sheet);
        model.freezeRows = rows;
        model.freezeCols = cols;
        saveSheetModel(sheet, model);
    }

    public void filter(String sheetName, String rangeRef) {
        if (rangeRef == null || rangeRef.isBlank()) {
            throw new IllegalArgumentException("xlsx.filter: range cannot be empty");
        }
        SheetEntry sheet = requireWritableSheet(sheetName, "xlsx.filter");
        SheetModel model = loadSheetModel(sheet);
        model.autoFilterRef = rangeRef.trim();
        saveSheetModel(sheet, model);
    }

    public Object evaluate(String sheetName, String ref) {
        return evaluateValue(sheetName, ref).toGbasicValue();
    }

    public String formatEvaluation(String sheetName, String ref) {
        XlsxFormulaEngine.Val result = evaluateValue(sheetName, ref);
        if (result.rounded() && !result.money() && result.kind() == XlsxFormulaEngine.ValKind.NUMBER
                && result.dec().precision() >= MathContext.DECIMAL128.getPrecision()) {
            double display = result.dec().doubleValue();
            if (Double.isFinite(display) && display != 0) return GbPrint.formatDouble(display);
        }
        return GbPrint.format(result.toGbasicValue());
    }

    private XlsxFormulaEngine.Val evaluateValue(String sheetName, String ref) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return XlsxFormulaEngine.Val.EMPTY;
        }
        int[] rc = XlsxFormatUtil.parseCellRef(ref);
        if (rc == null) {
            throw new IllegalArgumentException("xlsx: invalid cell ref: " + ref);
        }
        Map<String, SheetModel> cache = new HashMap<>();
        SheetModel model = loadSheetModel(sheet);
        cache.put(sheet.name, model);
        RawCell cell = model.get(rc[1], rc[0]);
        if (cell == null) {
            return XlsxFormulaEngine.Val.EMPTY;
        }
        if (cell.formula == null) {
            return rawToFormulaVal(cell);
        }
        XlsxFormulaEngine.EvalOutcome outcome = XlsxFormulaEngine.evaluate(
                cell.formula, sheet.name, makeLookup(cache));
        return outcome.value();
    }

    public CheckResult check(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new CheckResult(0, 0, 0, 0, List.of());
        }
        Map<String, SheetModel> cache = new HashMap<>();
        SheetModel model = loadSheetModel(sheet);
        cache.put(sheet.name, model);
        XlsxFormulaEngine.SheetLookup lookup = makeLookup(cache);

        long agree = 0;
        long disagree = 0;
        long volatileSkipped = 0;
        long unsupported = 0;
        List<CheckNote> notes = new ArrayList<>();

        for (RawCell c : model.allCells()) {
            if (c.formula == null) {
                continue;
            }
            boolean isVol = XlsxFormulaEngine.containsVolatile(c.formula);
            XlsxFormulaEngine.Val got;
            boolean isUnsup = false;
            String blockedBy = "";
            if (isVol) {
                got = XlsxFormulaEngine.Val.ofStr("(not evaluated: volatile)");
            } else if (c.arrayFormula) {
                isUnsup = true;
                blockedBy = "array formula";
                got = XlsxFormulaEngine.Val.ofStr("(not evaluated: array formula)");
            } else {
                XlsxFormulaEngine.EvalOutcome outcome = XlsxFormulaEngine.evaluate(c.formula, sheet.name, lookup);
                got = outcome.value();
                isUnsup = outcome.unsupported();
                blockedBy = outcome.blockedBy();
            }

            XlsxFormulaEngine.Val cached = rawToFormulaVal(c);
            String verdict;
            if (isVol) {
                verdict = "volatile";
                volatileSkipped++;
            } else if (isUnsup) {
                verdict = "unsupported";
                unsupported++;
            } else {
                boolean same = false;
                if (got.kind() == XlsxFormulaEngine.ValKind.NUMBER && cached.kind() == XlsxFormulaEngine.ValKind.NUMBER) {
                    same = XlsxFormatUtil.checkNumAgrees(got.dec(), cached.dec());
                } else if (got.kind() == XlsxFormulaEngine.ValKind.BOOLEAN && cached.kind() == XlsxFormulaEngine.ValKind.BOOLEAN) {
                    same = got.bool() == cached.bool();
                } else if ((got.kind() == XlsxFormulaEngine.ValKind.STRING && cached.kind() == XlsxFormulaEngine.ValKind.STRING)
                        || (got.kind() == XlsxFormulaEngine.ValKind.ERROR && cached.kind() == XlsxFormulaEngine.ValKind.ERROR)) {
                    same = Objects.equals(got.str(), cached.str());
                }
                verdict = same ? "agree" : "disagree";
                if (same) {
                    agree++;
                } else {
                    disagree++;
                }
            }

            if (!"agree".equals(verdict)) {
                notes.add(new CheckNote(
                        c.ref,
                        verdict,
                        c.formula,
                        got.toDisplayText(),
                        cached.toDisplayText(),
                        isUnsup ? blockedBy : ""
                ));
            }
        }
        return new CheckResult(agree, disagree, volatileSkipped, unsupported, Collections.unmodifiableList(notes));
    }

    public RecalcResult recalc() {
        long evaluated = 0;
        long changed = 0;
        long circular = 0;
        long unsupported = 0;
        for (SheetEntry s : sheets) {
            RecalcResult r = recalc(s.name);
            evaluated += r.evaluated;
            changed += r.changed;
            circular += r.circular;
            unsupported += r.unsupported;
        }
        return new RecalcResult(evaluated, changed, circular, unsupported);
    }

    public RecalcResult recalc(String sheetName) {
        SheetEntry sheet = requireSheet(sheetName);
        if (sheet.partPath == null) {
            return new RecalcResult(0, 0, 0, 0);
        }
        Map<String, SheetModel> cache = new HashMap<>();
        SheetModel model = loadSheetModel(sheet);
        cache.put(sheet.name, model);

        List<RawCell> formulaCells = new ArrayList<>();
        Map<String, Integer> cellIndex = new HashMap<>();
        for (RawCell c : model.allCells()) {
            if (c.formula != null) {
                cellIndex.put(c.row + ":" + c.col, formulaCells.size());
                formulaCells.add(c);
            }
        }
        int n = formulaCells.size();
        int[] state = new int[n]; // 0=unvisited, 1=visiting, 2=done
        boolean[] circ = new boolean[n];
        List<Integer> order = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            if (state[i] == 0) {
                topoVisit(i, sheet.name, formulaCells, cellIndex, state, circ, order);
            }
        }

        XlsxFormulaEngine.SheetLookup lookup = makeLookup(cache);
        long evaluated = 0;
        long changed = 0;
        long circularCount = 0;
        long unsupportedCount = 0;

        boolean dirty = false;
        for (int idx : order) {
            RawCell c = formulaCells.get(idx);
            if (circ[idx]) {
                circularCount++;
                continue;
            }
            if (c.arrayFormula) {
                unsupportedCount++;
                continue;
            }
            XlsxFormulaEngine.EvalOutcome outcome = XlsxFormulaEngine.evaluate(c.formula, sheet.name, lookup);
            evaluated++;
            if (outcome.unsupported()) {
                unsupportedCount++;
                continue;
            }
            XlsxFormulaEngine.Val v = outcome.value();
            XlsxFormulaEngine.Val old = rawToFormulaVal(c);
            boolean differs = false;
            if (v.kind() != old.kind()) {
                differs = true;
            } else if (v.kind() == XlsxFormulaEngine.ValKind.NUMBER) {
                differs = v.dec().compareTo(old.dec()) != 0;
            } else if (v.kind() == XlsxFormulaEngine.ValKind.BOOLEAN && v.bool() != old.bool()) {
                differs = true;
            } else if ((v.kind() == XlsxFormulaEngine.ValKind.STRING || v.kind() == XlsxFormulaEngine.ValKind.ERROR)
                    && !Objects.equals(v.str(), old.str())) {
                differs = true;
            }
            if (differs || v.money() != c.money || c.legacyDecimal) {
                if (differs) changed++;
                applyValToRawCell(c, v);
                dirty = true;
            }
        }

        if (dirty) {
            saveSheetModel(sheet, model);
        }
        return new RecalcResult(evaluated, changed, circularCount, unsupportedCount);
    }

    public void save(String path) {
        save(Path.of(path));
    }

    public void save(Path path) {
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            try (ZipOutputStream zos = new ZipOutputStream(baos)) {
                for (Part p : parts.values()) {
                    ZipEntry entry = new ZipEntry(p.name);
                    zos.putNextEntry(entry);
                    zos.write(p.data);
                    zos.closeEntry();
                }
            }
            Files.write(path, baos.toByteArray());
        } catch (IOException e) {
            throw new UncheckedIOException("xlsx.save failed: " + path, e);
        }
    }

    private void topoVisit(int idx, String sheetName, List<RawCell> formulaCells,
                           Map<String, Integer> cellIndex, int[] state, boolean[] circ, List<Integer> order) {
        state[idx] = 1;
        RawCell c = formulaCells.get(idx);
        for (int[] dep : XlsxFormulaEngine.directCellDependencies(c.formula, sheetName)) {
            Integer depIdx = cellIndex.get(dep[0] + ":" + dep[1]);
            if (depIdx != null) {
                if (state[depIdx] == 1) {
                    circ[idx] = true;
                    circ[depIdx] = true;
                } else if (state[depIdx] == 0) {
                    topoVisit(depIdx, sheetName, formulaCells, cellIndex, state, circ, order);
                    if (circ[depIdx]) {
                        circ[idx] = true;
                    }
                } else if (circ[depIdx]) {
                    circ[idx] = true;
                }
            }
        }
        state[idx] = 2;
        order.add(idx);
    }

    private void writeCell(String sheetName, String ref, Object value, boolean formulaMode, CellStyleOptions options) {
        CellStyleOptions opts = options == null ? CellStyleOptions.NONE : options;
        String fillHex = validateFill(opts.fill());
        if (value instanceof String s && s.indexOf('\0') >= 0) {
            throw new IllegalArgumentException("a cell cannot hold an interior NUL: xlsx is XML");
        }
        SheetEntry sheet = requireWritableSheet(sheetName, formulaMode ? "xlsx.set_formula" : "xlsx.set");
        int[] rc = XlsxFormatUtil.parseCellRef(ref);
        if (rc == null) {
            throw new IllegalArgumentException("xlsx: invalid cell ref: " + ref);
        }
        ensureStylesLoaded();
        SheetModel model = loadSheetModel(sheet);
        RawCell cell = new RawCell(XlsxFormatUtil.formatCellRef(rc[0], rc[1]), rc[1], rc[0]);

        String effectiveFormat = opts.format();
        cell.exactDecimal = !formulaMode && XlsxMoneyMetadata.isExactDecimal(value);
        if (formulaMode) {
            cell.formula = String.valueOf(value);
            cell.type = "";
            cell.rawValue = null;
        } else if (value instanceof String s) {
            cell.type = "inlineStr";
            cell.inlineText = s;
        } else if (value instanceof Boolean b) {
            cell.type = "b";
            cell.rawValue = b ? "1" : "0";
        } else if (value instanceof LocalDate date) {
            cell.type = "";
            cell.rawValue = Long.toString(XlsxFormatUtil.localDateToSerial(date, date1904));
            if (effectiveFormat == null) {
                effectiveFormat = "yyyy-mm-dd";
            }
        } else if (value instanceof GbDateTime dt) {
            LocalDate date = dt.value().toLocalDate();
            cell.type = "";
            cell.rawValue = Long.toString(XlsxFormatUtil.localDateToSerial(date, date1904));
            if (effectiveFormat == null) {
                effectiveFormat = "yyyy-mm-dd";
            }
        } else if (value instanceof Money m) {
            cell.type = "";
            cell.money = true;
            cell.rawValue = XlsxFormatUtil.formatDecimal(m.amount());
            if (effectiveFormat == null) {
                effectiveFormat = "#,##0.00 \"" + m.currency().code() + "\"";
            }
        } else if (value instanceof BigDecimal bd) {
            cell.type = "";
            cell.rawValue = XlsxFormatUtil.formatDecimal(bd);
        } else if (value instanceof Number num) {
            cell.type = "";
            cell.rawValue = XlsxFormatUtil.formatDecimal(new BigDecimal(num.toString()));
        } else if (value instanceof GbNumber gbn) {
            cell.type = "";
            cell.rawValue = gbn.toString();
        } else {
            throw new IllegalArgumentException("xlsx.set: unsupported value type: " + value);
        }

        if (effectiveFormat != null || opts.bold() != null || fillHex != null) {
            cell.style = resolveOrCreateStyle(effectiveFormat, Boolean.TRUE.equals(opts.bold()), fillHex);
            parts.put("xl/styles.xml", modelledPart("xl/styles.xml", buildStylesXml()));
        }
        model.put(cell);
        saveSheetModel(sheet, model);
    }

    private static String validateFill(String fill) {
        if (fill == null) {
            return null;
        }
        if ("none".equals(fill)) {
            return "none";
        }
        String h = fill.startsWith("#") ? fill.substring(1) : fill;
        if (h.length() != 6) {
            throw new IllegalArgumentException("xlsx.set: fill is a colour as six hex digits, such as \"D9D9D9\", or \"none\"");
        }
        for (int i = 0; i < 6; i++) {
            char c = h.charAt(i);
            boolean hex = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f') || (c >= 'A' && c <= 'F');
            if (!hex) {
                throw new IllegalArgumentException("xlsx.set: fill is a colour as six hex digits, such as \"D9D9D9\", or \"none\"");
            }
        }
        return h.toUpperCase(Locale.ROOT);
    }

    private int resolveOrCreateStyle(String formatCode, boolean bold, String fillHex) {
        int numFmtId = 0;
        if (formatCode != null && !formatCode.equalsIgnoreCase("General")) {
            Integer existing = null;
            for (Map.Entry<Integer, String> e : customNumFmts.entrySet()) {
                if (e.getValue().equals(formatCode)) {
                    existing = e.getKey();
                    break;
                }
            }
            if (existing != null) {
                numFmtId = existing;
            } else {
                int maxId = 163;
                for (int id : customNumFmts.keySet()) {
                    maxId = Math.max(maxId, id);
                }
                numFmtId = maxId + 1;
                customNumFmts.put(numFmtId, formatCode);
            }
        }

        int fontId = 0;
        if (bold) {
            int found = -1;
            for (int i = 0; i < fontsBold.size(); i++) {
                if (Boolean.TRUE.equals(fontsBold.get(i))) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                fontId = found;
            } else {
                fontId = fontsBold.size();
                fontsBold.add(true);
            }
        }

        int fillId = 0;
        if (fillHex != null && !"none".equals(fillHex)) {
            int found = -1;
            for (int i = 0; i < fillsRgb.size(); i++) {
                if (fillHex.equals(fillsRgb.get(i))) {
                    found = i;
                    break;
                }
            }
            if (found >= 0) {
                fillId = found;
            } else {
                fillId = fillsRgb.size();
                fillsRgb.add(fillHex);
            }
        }

        XfEntry target = new XfEntry(numFmtId, fontId, fillId);
        for (int i = 0; i < xfs.size(); i++) {
            if (xfs.get(i).equals(target)) {
                return i;
            }
        }
        int idx = xfs.size();
        xfs.add(target);
        return idx;
    }

    private CellInfo toCellInfo(RawCell c) {
        return toCellInfo(c, false);
    }

    private CellInfo toCellInfo(RawCell c, boolean nativeNumbers) {
        String fmt = styleFormat(c.style);
        XlsxFormatUtil.FormatClass cls = XlsxFormatUtil.classifyFormat(fmt);

        if ("s".equals(c.type)) {
            int idx = c.rawValue == null ? -1 : Integer.parseInt(c.rawValue.trim());
            String text = (idx >= 0 && idx < sharedStrings.size()) ? sharedStrings.get(idx) : "";
            return new CellInfo(c.ref, "text", c.style, fmt, c.formula, text);
        }
        if ("inlineStr".equals(c.type)) {
            return new CellInfo(c.ref, "text", c.style, fmt, c.formula, c.inlineText == null ? "" : c.inlineText);
        }
        if ("str".equals(c.type)) {
            return new CellInfo(c.ref, "text", c.style, fmt, c.formula, c.rawValue == null ? "" : c.rawValue);
        }
        if ("b".equals(c.type)) {
            boolean b = "1".equals(c.rawValue) || "true".equalsIgnoreCase(c.rawValue);
            return new CellInfo(c.ref, "boolean", c.style, fmt, c.formula, b);
        }
        if ("e".equals(c.type)) {
            return new CellInfo(c.ref, "error", c.style, fmt, c.formula, c.rawValue == null ? "#ERROR" : c.rawValue);
        }
        if (c.rawValue == null || c.rawValue.isEmpty()) {
            return new CellInfo(c.ref, "number", c.style, fmt, c.formula, GbPrint.Missing.UNKNOWN);
        }
        BigDecimal bd = XlsxFormatUtil.tryParseDecimal(c.rawValue);
        if (bd != null && !c.money && cls == XlsxFormatUtil.FormatClass.DATE) {
            LocalDate date = XlsxFormatUtil.serialToLocalDate(bd, date1904);
            if (date != null) {
                return new CellInfo(c.ref, "date", c.style, fmt, c.formula, GbDateTime.date(date, GbDateTime.Precision.DAY));
            }
        }
        Object numericVal = bd == null ? GbPrint.Missing.UNKNOWN : gridNumber(c, fmt, bd, nativeNumbers);
        if (cls == XlsxFormatUtil.FormatClass.PERCENT) {
            return new CellInfo(c.ref, "percent", c.style, fmt, c.formula, numericVal);
        }
        return new CellInfo(c.ref, "number", c.style, fmt, c.formula, numericVal);
    }

    private static Object gridNumber(RawCell cell, String format, BigDecimal decimal, boolean nativeNumbers) {
        if (cell.money || (nativeNumbers && cell.exactDecimal)) return decimal;
        if (!nativeNumbers) {
            return XlsxFormatUtil.isCurrencyFormat(format) ? decimal : XlsxFormatUtil.normalizeNumeric(decimal);
        }
        double binary = decimal.doubleValue();
        return Math.abs(binary) <= 0x1.0p53 && binary == Math.floor(binary)
                ? GbNumber.integer((long) binary) : GbNumber.inexact(binary);
    }

    private XlsxFormulaEngine.Val rawToFormulaVal(RawCell c) {
        if (c == null) {
            return XlsxFormulaEngine.Val.EMPTY;
        }
        if ("s".equals(c.type)) {
            int idx = c.rawValue == null ? -1 : Integer.parseInt(c.rawValue.trim());
            String text = (idx >= 0 && idx < sharedStrings.size()) ? sharedStrings.get(idx) : "";
            return XlsxFormulaEngine.Val.ofStr(text).withMoney(c.money);
        }
        if ("inlineStr".equals(c.type)) {
            return XlsxFormulaEngine.Val.ofStr(c.inlineText == null ? "" : c.inlineText).withMoney(c.money);
        }
        if ("str".equals(c.type)) {
            return XlsxFormulaEngine.Val.ofStr(c.rawValue == null ? "" : c.rawValue).withMoney(c.money);
        }
        if ("b".equals(c.type)) {
            return XlsxFormulaEngine.Val.ofBool("1".equals(c.rawValue) || "true".equalsIgnoreCase(c.rawValue)).withMoney(c.money);
        }
        if ("e".equals(c.type)) {
            return XlsxFormulaEngine.Val.ofErr(c.rawValue == null ? "#ERROR" : c.rawValue);
        }
        if (c.rawValue == null || c.rawValue.isEmpty()) {
            return XlsxFormulaEngine.Val.EMPTY;
        }
        BigDecimal bd = XlsxFormatUtil.tryParseDecimal(c.rawValue);
        if (bd != null) {
            boolean isMoney = c.money || XlsxFormatUtil.isCurrencyFormat(styleFormat(c.style));
            return XlsxFormulaEngine.Val.ofDec(bd, isMoney);
        }
        return XlsxFormulaEngine.Val.ofStr(c.rawValue).withMoney(c.money);
    }

    private static void applyValToRawCell(RawCell c, XlsxFormulaEngine.Val v) {
        c.money = v.money();
        c.exactDecimal = false;
        switch (v.kind()) {
            case NUMBER -> {
                c.type = "";
                c.rawValue = XlsxFormatUtil.formatDecimal(v.dec());
            }
            case BOOLEAN -> {
                c.type = "b";
                c.rawValue = v.bool() ? "1" : "0";
            }
            case STRING -> {
                c.type = "str";
                c.rawValue = v.str();
            }
            case ERROR -> {
                c.type = "e";
                c.rawValue = v.str();
            }
            default -> {
                c.type = "";
                c.rawValue = null;
            }
        }
    }

    private XlsxFormulaEngine.SheetLookup makeLookup(Map<String, SheetModel> cache) {
        return new XlsxFormulaEngine.SheetLookup() {
            @Override
            public XlsxFormulaEngine.Val cellValue(String sheetName, int row1, int col0) {
                SheetModel m = getOrLoad(sheetName);
                if (m == null) {
                    return XlsxFormulaEngine.Val.EMPTY;
                }
                return rawToFormulaVal(m.get(row1, col0));
            }

            @Override
            public int lastRow(String sheetName) {
                SheetModel m = getOrLoad(sheetName);
                return m == null ? 0 : m.lastRow();
            }

            @Override
            public boolean hasSheet(String sheetName) {
                return findSheet(sheetName) != null;
            }

            private SheetModel getOrLoad(String sheetName) {
                SheetModel m = cache.get(sheetName);
                if (m != null) {
                    return m;
                }
                SheetEntry entry = findSheet(sheetName);
                if (entry == null || entry.partPath == null) {
                    return null;
                }
                m = loadSheetModel(entry);
                cache.put(sheetName, m);
                return m;
            }
        };
    }

    private void loadSheets() {
        Part wbPart = parts.get("xl/workbook.xml");
        if (wbPart == null) {
            return;
        }
        Map<String, String> relTargets = new HashMap<>();
        Part relsPart = parts.get("xl/_rels/workbook.xml.rels");
        if (relsPart != null) {
            Document relsDoc = parseXml(relsPart);
            NodeList list = relsDoc.getElementsByTagNameNS("*", "Relationship");
            for (int i = 0; i < list.getLength(); i++) {
                Element el = (Element) list.item(i);
                String id = el.getAttribute("Id");
                String target = el.getAttribute("Target");
                if (!id.isEmpty() && !target.isEmpty()) {
                    relTargets.put(id, normalizePartTarget(target));
                }
            }
        }

        Document wbDoc = parseXml(wbPart);
        NodeList props = wbDoc.getElementsByTagNameNS("*", "workbookPr");
        if (props.getLength() > 0) {
            Element pr = (Element) props.item(0);
            String d1904 = pr.getAttribute("date1904");
            date1904 = "1".equals(d1904) || "true".equalsIgnoreCase(d1904);
        }

        NodeList sheetNodes = wbDoc.getElementsByTagNameNS("*", "sheet");
        for (int i = 0; i < sheetNodes.getLength(); i++) {
            Element el = (Element) sheetNodes.item(i);
            String name = el.getAttribute("name");
            int sheetId = i + 1;
            try {
                String sid = el.getAttribute("sheetId");
                if (!sid.isEmpty()) {
                    sheetId = Integer.parseInt(sid);
                }
            } catch (NumberFormatException ignored) {
                // default index
            }
            String relId = el.getAttributeNS(
                    "http://schemas.openxmlformats.org/officeDocument/2006/relationships", "id");
            if (relId == null || relId.isEmpty()) {
                relId = el.getAttribute("r:id");
            }
            String target = (relId == null || relId.isEmpty()) ? null : relTargets.get(relId);
            if (target != null && !parts.containsKey(target)) {
                target = null;
            }
            sheets.add(new SheetEntry(name, sheetId, relId == null ? "" : relId, target));
        }
    }

    private static String normalizePartTarget(String target) {
        String t = target.replace('\\', '/');
        if (t.startsWith("/")) {
            return t.substring(1);
        }
        if (t.startsWith("xl/")) {
            return t;
        }
        return "xl/" + t;
    }

    private void loadSharedStrings() {
        Part ssPart = parts.get("xl/sharedStrings.xml");
        if (ssPart == null) {
            return;
        }
        Document doc = parseXml(ssPart);
        NodeList sis = doc.getElementsByTagNameNS("*", "si");
        for (int i = 0; i < sis.getLength(); i++) {
            Element si = (Element) sis.item(i);
            StringBuilder sb = new StringBuilder();
            collectTextNodes(si, sb);
            sharedStrings.add(sb.toString());
        }
    }

    private static void collectTextNodes(Node node, StringBuilder sb) {
        NodeList children = node.getChildNodes();
        for (int i = 0; i < children.getLength(); i++) {
            Node ch = children.item(i);
            if (ch.getNodeType() == Node.ELEMENT_NODE) {
                String local = ch.getLocalName() != null ? ch.getLocalName() : ch.getNodeName();
                if ("t".equals(local)) {
                    sb.append(ch.getTextContent());
                } else if (!"rPh".equals(local)) {
                    collectTextNodes(ch, sb);
                }
            }
        }
    }

    private void initDefaultStyles() {
        stylesLoaded = true;
        customNumFmts.clear();
        fontsBold.clear();
        fontsBold.add(false);
        fillsRgb.clear();
        fillsRgb.add("none");
        fillsRgb.add("gray125");
        xfs.clear();
        xfs.add(new XfEntry(0, 0, 0));
    }

    private void ensureStylesLoaded() {
        if (stylesLoaded) {
            return;
        }
        initDefaultStyles();
        Part stylesPart = parts.get("xl/styles.xml");
        if (stylesPart == null) {
            return;
        }
        Document doc = parseXml(stylesPart);
        NodeList numFmts = doc.getElementsByTagNameNS("*", "numFmt");
        for (int i = 0; i < numFmts.getLength(); i++) {
            Element el = (Element) numFmts.item(i);
            try {
                int id = Integer.parseInt(el.getAttribute("numFmtId"));
                String code = el.getAttribute("formatCode");
                customNumFmts.put(id, code);
            } catch (NumberFormatException ignored) {
                // skip malformed numFmt
            }
        }

        NodeList cellXfsList = doc.getElementsByTagNameNS("*", "cellXfs");
        if (cellXfsList.getLength() > 0) {
            xfs.clear();
            Element cellXfs = (Element) cellXfsList.item(0);
            NodeList children = cellXfs.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node ch = children.item(i);
                if (ch.getNodeType() == Node.ELEMENT_NODE && "xf".equals(localName(ch))) {
                    Element xf = (Element) ch;
                    int nf = parseIntAttr(xf, "numFmtId", 0);
                    int fi = parseIntAttr(xf, "fontId", 0);
                    int fl = parseIntAttr(xf, "fillId", 0);
                    xfs.add(new XfEntry(nf, fi, fl));
                }
            }
            if (xfs.isEmpty()) {
                xfs.add(new XfEntry(0, 0, 0));
            }
        }
    }

    private String styleFormat(int styleIdx) {
        ensureStylesLoaded();
        int fmtId = (styleIdx >= 0 && styleIdx < xfs.size()) ? xfs.get(styleIdx).numFmtId : 0;
        String custom = customNumFmts.get(fmtId);
        if (custom != null) {
            return custom;
        }
        String builtin = XlsxFormatUtil.builtinFormat(fmtId);
        return builtin != null ? builtin : "General";
    }

    private SheetModel loadSheetModel(SheetEntry sheet) {
        SheetModel model = new SheetModel();
        if (sheet.partPath == null) {
            return model;
        }
        Part sp = parts.get(sheet.partPath);
        if (sp == null) {
            return model;
        }
        Document doc = parseXml(sp);
        NodeList merges = doc.getElementsByTagNameNS("*", "mergeCell");
        for (int i = 0; i < merges.getLength(); i++) {
            String ref = ((Element) merges.item(i)).getAttribute("ref");
            int colon = ref.indexOf(':');
            if (colon >= 0) {
                int[] first = XlsxFormatUtil.parseCellRef(ref.substring(0, colon));
                int[] last = XlsxFormatUtil.parseCellRef(ref.substring(colon + 1));
                if (first != null && last != null) {
                    model.merges.add(new MergeRange(first[1], first[0], last[1], last[0]));
                }
            }
        }
        NodeList cNodes = doc.getElementsByTagNameNS("*", "c");
        for (int i = 0; i < cNodes.getLength(); i++) {
            Element cel = (Element) cNodes.item(i);
            String ref = cel.getAttribute("r");
            int[] rc = XlsxFormatUtil.parseCellRef(ref);
            if (rc == null) {
                continue;
            }
            RawCell raw = new RawCell(ref, rc[1], rc[0]);
            raw.money = XlsxMoneyMetadata.hasMoney(cel);
            raw.exactDecimal = sp.exactDecimals.contains(ref);
            raw.legacyDecimal = XlsxMoneyMetadata.hasLegacyDecimal(cel);
            raw.type = cel.getAttribute("t");
            raw.style = parseIntAttr(cel, "s", 0);
            NodeList kids = cel.getChildNodes();
            for (int k = 0; k < kids.getLength(); k++) {
                Node ch = kids.item(k);
                if (ch.getNodeType() != Node.ELEMENT_NODE) {
                    continue;
                }
                String ln = localName(ch);
                if ("f".equals(ln)) {
                    Element fel = (Element) ch;
                    if ("array".equalsIgnoreCase(fel.getAttribute("t"))) {
                        raw.arrayFormula = true;
                    }
                    raw.formula = fel.getTextContent();
                } else if ("v".equals(ln)) {
                    raw.rawValue = ch.getTextContent();
                } else if ("is".equals(ln)) {
                    StringBuilder sb = new StringBuilder();
                    collectTextNodes(ch, sb);
                    raw.inlineText = sb.toString();
                }
            }
            model.put(raw);
        }

        NodeList cols = doc.getElementsByTagNameNS("*", "col");
        for (int i = 0; i < cols.getLength(); i++) {
            Element colEl = (Element) cols.item(i);
            String w = colEl.getAttribute("width");
            if (w != null && !w.isEmpty()) {
                try {
                    model.colWidths.add(Double.parseDouble(w));
                } catch (NumberFormatException ignored) {
                    // ignore malformed width
                }
            }
        }
        NodeList panes = doc.getElementsByTagNameNS("*", "pane");
        if (panes.getLength() > 0) {
            Element p = (Element) panes.item(0);
            model.freezeRows = parseIntAttr(p, "ySplit", 0);
            model.freezeCols = parseIntAttr(p, "xSplit", 0);
        }
        NodeList filters = doc.getElementsByTagNameNS("*", "autoFilter");
        if (filters.getLength() > 0) {
            Element af = (Element) filters.item(0);
            String r = af.getAttribute("ref");
            if (!r.isEmpty()) {
                model.autoFilterRef = r;
            }
        }
        return model;
    }

    private void saveSheetModel(SheetEntry sheet, SheetModel model) {
        Part part = modelledPart(sheet.partPath, buildWorksheetXml(model));
        model.rows.values().forEach(row -> row.values().forEach(cell -> {
            if (cell.exactDecimal) part.exactDecimals.add(cell.ref);
        }));
        parts.put(sheet.partPath, part);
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
            throw new IllegalArgumentException("xlsx: no such sheet: " + name);
        }
        return s;
    }

    private SheetEntry requireWritableSheet(String name, String verb) {
        SheetEntry s = requireSheet(name);
        if (s.partPath == null) {
            throw new IllegalArgumentException(verb + ": sheet " + name
                    + " has no worksheet part (it is a macro or module sheet); nothing can be written to it");
        }
        return s;
    }

    private static Part modelledPart(String name, byte[] bytes) {
        Part p = new Part(name, bytes);
        p.modelled = true;
        return p;
    }

    private static Document parseXml(Part part) {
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
            Document doc = builder.parse(new ByteArrayInputStream(part.data));
            part.modelled = true;
            return doc;
        } catch (ParserConfigurationException | SAXException | IOException e) {
            throw new IllegalStateException("Failed to parse XML part: " + part.name, e);
        }
    }

    private static String localName(Node n) {
        return n.getLocalName() != null ? n.getLocalName() : n.getNodeName();
    }

    private static int parseIntAttr(Element el, String attr, int fallback) {
        String v = el.getAttribute(attr);
        if (v == null || v.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String escapeXml(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&apos;");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }

    private static final String ROOT_RELS = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
            + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
            + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
            + "</Relationships>";

    private byte[] buildContentTypesXml() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">");
        sb.append("<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>");
        sb.append("<Default Extension=\"xml\" ContentType=\"application/xml\"/>");
        sb.append("<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>");
        sb.append("<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        for (SheetEntry s : sheets) {
            if (s.partPath != null) {
                sb.append("<Override PartName=\"/").append(escapeXml(s.partPath))
                        .append("\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
            }
        }
        sb.append("</Types>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] buildWorkbookXml() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" ")
                .append("xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">");
        sb.append("<sheets>");
        for (SheetEntry s : sheets) {
            sb.append("<sheet name=\"").append(escapeXml(s.name))
                    .append("\" sheetId=\"").append(s.sheetId)
                    .append("\" r:id=\"").append(escapeXml(s.relId)).append("\"/>");
        }
        sb.append("</sheets></workbook>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] buildWorkbookRelsXml() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (SheetEntry s : sheets) {
            if (s.partPath != null) {
                String relTarget = s.partPath.startsWith("xl/") ? s.partPath.substring(3) : s.partPath;
                sb.append("<Relationship Id=\"").append(escapeXml(s.relId))
                        .append("\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"")
                        .append(escapeXml(relTarget)).append("\"/>");
            }
        }
        sb.append("<Relationship Id=\"rIdStyles\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>");
        sb.append("</Relationships>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] buildStylesXml() {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        if (!customNumFmts.isEmpty()) {
            sb.append("<numFmts count=\"").append(customNumFmts.size()).append("\">");
            for (Map.Entry<Integer, String> e : customNumFmts.entrySet()) {
                sb.append("<numFmt numFmtId=\"").append(e.getKey())
                        .append("\" formatCode=\"").append(escapeXml(e.getValue())).append("\"/>");
            }
            sb.append("</numFmts>");
        }
        sb.append("<fonts count=\"").append(fontsBold.size()).append("\">");
        for (boolean bold : fontsBold) {
            sb.append("<font>");
            if (bold) {
                sb.append("<b/>");
            }
            sb.append("<sz val=\"11\"/><name val=\"Calibri\"/></font>");
        }
        sb.append("</fonts>");
        sb.append("<fills count=\"").append(fillsRgb.size()).append("\">");
        for (String fill : fillsRgb) {
            if ("none".equals(fill)) {
                sb.append("<fill><patternFill patternType=\"none\"/></fill>");
            } else if ("gray125".equals(fill)) {
                sb.append("<fill><patternFill patternType=\"gray125\"/></fill>");
            } else {
                sb.append("<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF")
                        .append(fill).append("\"/><bgColor indexed=\"64\"/></patternFill></fill>");
            }
        }
        sb.append("</fills>");
        sb.append("<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>");
        sb.append("<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>");
        sb.append("<cellXfs count=\"").append(xfs.size()).append("\">");
        for (XfEntry xf : xfs) {
            sb.append("<xf numFmtId=\"").append(xf.numFmtId)
                    .append("\" fontId=\"").append(xf.fontId)
                    .append("\" fillId=\"").append(xf.fillId)
                    .append("\" borderId=\"0\" xfId=\"0\"");
            if (xf.numFmtId != 0) {
                sb.append(" applyNumberFormat=\"1\"");
            }
            if (xf.fontId != 0) {
                sb.append(" applyFont=\"1\"");
            }
            if (xf.fillId != 0) {
                sb.append(" applyFill=\"1\"");
            }
            sb.append("/>");
        }
        sb.append("</cellXfs>");
        sb.append("</styleSheet>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private byte[] buildWorksheetXml(SheetModel model) {
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        if (model.freezeRows > 0 || model.freezeCols > 0) {
            String topLeft = XlsxFormatUtil.formatCellRef(model.freezeCols, model.freezeRows + 1);
            String activePane = (model.freezeRows > 0 && model.freezeCols > 0)
                    ? "bottomRight"
                    : (model.freezeRows > 0 ? "bottomLeft" : "topRight");
            sb.append("<sheetViews><sheetView workbookViewId=\"0\"><pane");
            if (model.freezeCols > 0) {
                sb.append(" xSplit=\"").append(model.freezeCols).append("\"");
            }
            if (model.freezeRows > 0) {
                sb.append(" ySplit=\"").append(model.freezeRows).append("\"");
            }
            sb.append(" topLeftCell=\"").append(topLeft)
                    .append("\" activePane=\"").append(activePane)
                    .append("\" state=\"frozen\"/></sheetView></sheetViews>");
        }
        if (!model.colWidths.isEmpty()) {
            sb.append("<cols>");
            for (int i = 0; i < model.colWidths.size(); i++) {
                int colNum = i + 1;
                sb.append("<col min=\"").append(colNum).append("\" max=\"").append(colNum)
                        .append("\" width=\"").append(GbPrint.format(XlsxFormatUtil.normalizeNumeric(model.colWidths.get(i))))
                        .append("\" customWidth=\"1\"/>");
            }
            sb.append("</cols>");
        }
        sb.append("<sheetData>");
        for (Map.Entry<Integer, TreeMap<Integer, RawCell>> rowEntry : model.rows.entrySet()) {
            sb.append("<row r=\"").append(rowEntry.getKey()).append("\">");
            for (RawCell c : rowEntry.getValue().values()) {
                sb.append("<c r=\"").append(c.ref).append("\"");
                if (c.style > 0) {
                    sb.append(" s=\"").append(c.style).append("\"");
                }
                if (c.type != null && !c.type.isEmpty()) {
                    sb.append(" t=\"").append(escapeXml(c.type)).append("\"");
                }
                sb.append(XlsxMoneyMetadata.attributes(c.money));
                sb.append(">");
                if (c.formula != null) {
                    sb.append("<f>").append(escapeXml(c.formula)).append("</f>");
                }
                if ("inlineStr".equals(c.type)) {
                    sb.append("<is><t>").append(escapeXml(c.inlineText == null ? "" : c.inlineText)).append("</t></is>");
                } else if (c.rawValue != null) {
                    sb.append("<v>").append(escapeXml(c.rawValue)).append("</v>");
                }
                sb.append("</c>");
            }
            sb.append("</row>");
        }
        sb.append("</sheetData>");
        if (model.autoFilterRef != null && !model.autoFilterRef.isEmpty()) {
            sb.append("<autoFilter ref=\"").append(escapeXml(model.autoFilterRef)).append("\"/>");
        }
        if (!model.merges.isEmpty()) {
            sb.append("<mergeCells count=\"").append(model.merges.size()).append("\">");
            for (MergeRange range : model.merges) {
                sb.append("<mergeCell ref=\"")
                        .append(XlsxFormatUtil.formatCellRef(range.firstCol, range.firstRow)).append(':')
                        .append(XlsxFormatUtil.formatCellRef(range.lastCol, range.lastRow)).append("\"/>");
            }
            sb.append("</mergeCells>");
        }
        sb.append("</worksheet>");
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }
}
