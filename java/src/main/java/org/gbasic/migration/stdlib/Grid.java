package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbXlsx;
import org.gbasic.migration.runtime.GbXlsx.GridCell;
import org.gbasic.migration.runtime.GbXlsx.MergeRange;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.gbasic.migration.runtime.GbValues.record;

public final class Grid {
    private static final Pattern TOTAL = Pattern.compile(
            "^ *(sub[- ]?total|total|grand total)\\b|\\b(sub[- ]?total|total)\\s*:?\\s*$", Pattern.CASE_INSENSITIVE);

    public record Block(int firstRow, int lastRow) {}
    private record Heading(String name, int column) {}
    private record Built(Frame frame, List<Object> rows, List<Map<String, Object>> dropped,
                         List<Map<String, Object>> header, List<String> notes) {}

    private final Map<Integer, List<GridCell>> rows;
    private final List<MergeRange> merges;
    private final int firstRow;
    private final int lastRow;
    private final int firstCol;
    private final int lastCol;

    private Grid(GbXlsx.GridSheet sheet) {
        rows = sheet.rows();
        merges = sheet.merges();
        firstRow = rows.keySet().stream().mapToInt(Integer::intValue).min().orElse(0);
        lastRow = rows.keySet().stream().mapToInt(Integer::intValue).max().orElse(0);
        firstCol = rows.values().stream().flatMap(List::stream).mapToInt(GridCell::column).min().orElse(0);
        lastCol = rows.values().stream().flatMap(List::stream).mapToInt(GridCell::column).max().orElse(0);
    }

    public static Grid of(GbXlsx workbook, String sheet) {
        return new Grid(workbook.gridSheet(sheet));
    }

    public static Grid ofWithNativeNumbers(GbXlsx workbook, String sheet) {
        var snapshot = workbook.gridSheet(sheet);
        var rows = new LinkedHashMap<Integer, List<GridCell>>();
        snapshot.rows().forEach((row, cells) -> rows.put(row, cells.stream().map(Grid::nativeNumericCell).toList()));
        return new Grid(new GbXlsx.GridSheet(rows, snapshot.merges()));
    }

    private static GridCell nativeNumericCell(GridCell cell) {
        if (!(cell.value() instanceof Number number)) return cell;
        double binary = number.doubleValue();
        GbNumber value = Math.abs(binary) <= 0x1.0p53 && binary == Math.floor(binary)
                ? GbNumber.integer((long) binary) : GbNumber.inexact(binary);
        return new GridCell(cell.column(), value, cell.kind());
    }

    public int firstRow() { return firstRow; }
    public int lastRow() { return lastRow; }
    public int firstCol() { return firstCol; }
    public int lastCol() { return lastCol; }
    public List<MergeRange> merges() { return merges; }
    public boolean any() { return !rows.isEmpty(); }

    public static Map<String, Object> splitRef(String ref) {
        int index = 0;
        long column = 0;
        while (index < ref.length() && ref.charAt(index) >= 'A' && ref.charAt(index) <= 'Z') {
            column = column * 26 + ref.charAt(index++) - 'A' + 1;
        }
        return record("row", number(ref.substring(index)), "col", num(column - 1));
    }

    private GridCell cell(int row, int column) {
        for (GridCell cell : rows.getOrDefault(row, List.of())) {
            if (cell.column() == column) return cell;
        }
        return null;
    }

    public Object at(int row, int column) {
        GridCell cell = cell(row, column);
        return cell == null ? UNKNOWN : cell.value();
    }

    public String kindAt(int row, int column) {
        GridCell cell = cell(row, column);
        return cell == null ? "blank" : cell.kind();
    }

    private static boolean blank(Object value) {
        return value == UNKNOWN || GbPrint.format(value).isEmpty();
    }

    public boolean isBlank(int row, int column) { return blank(at(row, column)); }

    public boolean rowIsBlank(int row) {
        return rows.getOrDefault(row, List.of()).stream().allMatch(cell -> blank(cell.value()));
    }

    public int rowWidth(int row) {
        return (int) rows.getOrDefault(row, List.of()).stream().filter(cell -> !blank(cell.value())).count();
    }

    public List<Block> blocks() {
        var blocks = new ArrayList<Block>();
        int start = -1;
        for (int row = firstRow; row <= lastRow; row++) {
            if (rowIsBlank(row)) {
                if (start >= 0) {
                    blocks.add(new Block(start, row - 1));
                    start = -1;
                }
            } else if (start < 0) {
                start = row;
            }
        }
        if (start >= 0) blocks.add(new Block(start, lastRow));
        return blocks;
    }

    private boolean looksHeader(int row) {
        int width = 0;
        for (GridCell cell : rows.getOrDefault(row, List.of())) {
            if (!blank(cell.value())) {
                if (!"text".equals(cell.kind())) return false;
                width++;
            }
        }
        return width > 1;
    }

    public static Pattern totalPattern() { return TOTAL; }

    private static boolean matches(Object label, Object needle) {
        if (label == UNKNOWN) return false;
        String text = GbPrint.format(label);
        return needle instanceof Pattern regex ? regex.matcher(text).find() : text.contains((String) needle);
    }

    public List<Map<String, Object>> tables() {
        var out = new ArrayList<Map<String, Object>>();
        for (Block block : blocks()) {
            int first = block.firstRow;
            int last = block.lastRow;
            if (first == last && rowWidth(first) <= 1) {
                out.add(candidate(block, UNKNOWN, "none", List.of("single filled cell: a title or note, not a table"), UNKNOWN));
                continue;
            }
            int header = first;
            while (header <= last && !looksHeader(header)) header++;
            if (header > last) {
                out.add(candidate(block, UNKNOWN, "none", List.of("no all-text row found: cannot name the columns"), UNKNOWN));
                continue;
            }
            var notes = new ArrayList<String>();
            String confidence = "high";
            if (header > first) {
                notes.add("rows above the header were skipped (title or stub)");
                confidence = "medium";
            }
            if (looksHeader(header + 1)) {
                notes.add("the row below also looks like a header: two-row header? pass header_rows: 2");
                confidence = "low";
            }
            int totals = 0;
            for (int row = header + 1; row <= last; row++) {
                if (matches(at(row, firstCol), TOTAL)) totals++;
            }
            if (totals != 0) {
                notes.add("contains " + totals + " row(s) that look like totals: pass drop_totals: true");
                confidence = "low";
            }
            Built built = frameFrom(header, 1, header + 1, last, List.of(), firstCol, true);
            notes.addAll(built.notes);
            out.add(candidate(block, num(header), confidence, notes, built.frame));
        }
        return out;
    }

    private static Map<String, Object> candidate(Block block, Object header, String confidence, List<String> notes,
                                                  Object frame) {
        return record("first_row", num(block.firstRow), "last_row", num(block.lastRow), "header_row", header,
                "confidence", confidence, "notes", notes, "frame", frame);
    }

    public Map<String, Object> extract(Map<String, ?> spec) {
        int labelCol = option(spec, "label_col", firstCol);
        int header = firstRow;
        if (spec.containsKey("starts")) {
            while (header <= lastRow && !matches(at(header, labelCol), spec.get("starts"))) header++;
            if (header > lastRow) return record("ok", false, "message", "no row matched `starts`", "frame", UNKNOWN);
        }
        header = option(spec, "header_row", header);
        int headerRows = option(spec, "header_rows", 1);
        int first = option(spec, "first_row", header + headerRows);
        int last = option(spec, "last_row", lastRow);
        if (!spec.containsKey("last_row")) {
            boolean stopOnBlank = !Boolean.FALSE.equals(spec.get("break_on_blank"));
            for (int row = first; row <= lastRow; row++) {
                if (stopOnBlank && rowIsBlank(row) || spec.containsKey("ends") && matches(at(row, labelCol), spec.get("ends"))) {
                    last = row - 1;
                    break;
                }
                last = row;
            }
        }
        var drops = new ArrayList<Object>();
        if (spec.containsKey("drop_matching")) drops.add(spec.get("drop_matching"));
        if (Boolean.TRUE.equals(spec.get("drop_totals"))) drops.add(TOTAL);
        Built built = frameFrom(header, headerRows, first, last, drops, labelCol,
                !Boolean.FALSE.equals(spec.get("carry_parents")));
        Frame frame = built.frame;
        if (spec.get("columns") instanceof List<?> names) frame = renamePositional(frame, names);
        return record("ok", true, "message", "", "header_row", num(header), "first_row", num(first), "last_row", num(last),
                "frame", frame, "rows", built.rows, "dropped", built.dropped, "header", built.header, "notes", built.notes);
    }

    private static int option(Map<String, ?> spec, String name, int fallback) {
        Object value = spec.get(name);
        if (value == null) return fallback;
        return value instanceof Number n ? n.intValue() : Integer.parseInt(GbPrint.format(value));
    }

    private String textAt(int row, int column) {
        Object value = at(row, column);
        return value == UNKNOWN ? "" : GbPrint.format(value);
    }

    private List<Heading> names(int header, int headerRows, boolean carry) {
        var out = new ArrayList<Heading>();
        for (int column = firstCol; column <= lastCol; column++) {
            var parts = new ArrayList<String>();
            for (int row = header; row < header + headerRows - 1; row++) {
                String parent = textAt(row, column);
                if (parent.isEmpty() && !merges.isEmpty()) {
                    for (MergeRange range : merges) {
                        if (row >= range.firstRow() && row <= range.lastRow()
                                && column >= range.firstCol() && column <= range.lastCol()) {
                            parent = textAt(range.firstRow(), range.firstCol());
                            break;
                        }
                    }
                } else if (parent.isEmpty() && carry) {
                    for (int left = column - 1; left >= firstCol && parent.isEmpty(); left--) {
                        parent = textAt(row, left);
                    }
                }
                if (!parent.isEmpty()) parts.add(parent);
            }
            String leaf = textAt(header + headerRows - 1, column);
            if (!leaf.isEmpty()) {
                parts.add(leaf);
                out.add(new Heading(String.join(" ", parts), column));
            }
        }
        return out;
    }

    private Built frameFrom(int headerRow, int headerRows, int first, int last, List<?> drops, int labelCol,
                            boolean carry) {
        var seen = new LinkedHashMap<String, Integer>();
        var header = new ArrayList<Map<String, Object>>();
        var headings = new ArrayList<Heading>();
        var notes = new ArrayList<String>();
        for (Heading heading : names(headerRow, headerRows, carry)) {
            String name = heading.name;
            int count = seen.merge(name, 1, Integer::sum);
            if (count > 1) {
                String newName = name + " (" + count + ")";
                notes.add("the heading \"" + name + "\" is written twice; its column " + heading.column + " is \"" + newName + "\"");
                name = newName;
            }
            headings.add(new Heading(name, heading.column));
            header.add(record("name", name, "col", num(heading.column)));
        }
        var kept = new ArrayList<Object>();
        var dropped = new ArrayList<Map<String, Object>>();
        var data = new ArrayList<Map<String, Object>>();
        for (int row = first; row <= last; row++) {
            Object label = at(row, labelCol);
            String why = rowIsBlank(row) ? "blank" : "";
            if (why.isEmpty()) {
                for (Object drop : drops) {
                    if (matches(label, drop)) {
                        why = drop instanceof Pattern pattern && pattern.pattern().equals(TOTAL.pattern())
                                && pattern.flags() == TOTAL.flags() ? "total" : "drop_matching";
                        break;
                    }
                }
            }
            if (why.isEmpty()) {
                var values = new LinkedHashMap<String, Object>();
                for (Heading heading : headings) values.put(heading.name, at(row, heading.column));
                data.add(values);
                kept.add(num(row));
            } else {
                dropped.add(record("row", num(row), "label", label == UNKNOWN ? UNKNOWN : GbPrint.format(label), "why", why));
            }
        }
        return new Built(Frame.fromRows(data), kept, dropped, header, notes);
    }

    private static Frame renamePositional(Frame frame, List<?> names) {
        var mapping = new LinkedHashMap<String, String>();
        for (int i = 0; i < frame.columns().size() && i < names.size(); i++) {
            mapping.put(frame.columns().get(i), (String) names.get(i));
        }
        return frame.rename(mapping);
    }
}
