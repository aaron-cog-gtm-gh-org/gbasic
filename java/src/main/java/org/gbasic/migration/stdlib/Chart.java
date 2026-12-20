package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.Money;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Chart {
    private static final Set<String> KINDS = Set.of("line", "scatter", "area", "bar", "histogram", "pie", "heatmap", "sparkline");
    private static final List<String> PALETTE = List.of("#000000", "#E69F00", "#56B4E9", "#009E73",
            "#F0E442", "#0072B2", "#D55E00", "#CC79A7");
    private static final Set<String> OPTIONAL = Set.of("title", "x_label", "y_label", "legend", "bins", "heat_min",
            "heat_max", "x_min", "x_max", "y_min", "y_max", "x_prefix", "x_suffix", "x_decimals", "x_scale",
            "y_prefix", "y_suffix", "y_decimals", "y_scale", "margin_left", "margin_right", "margin_top", "margin_bottom");
    private static final Map<String, Object> DEFAULTS = Map.ofEntries(
            Map.entry("width", 640), Map.entry("height", 360), Map.entry("palette", PALETTE),
            Map.entry("grid", true), Map.entry("markers", false), Map.entry("stacked", false),
            Map.entry("heat_lo", "#2166ac"), Map.entry("heat_mid", "#f7f7f7"), Map.entry("heat_hi", "#b2182b"),
            Map.entry("cell_values", true), Map.entry("mark_keys", false), Map.entry("font_size", 12),
            Map.entry("char_ratio", 0.6), Map.entry("max_ticks_x", 8), Map.entry("max_ticks_y", 6));

    private Chart() {}

    public record Spec(String kind, Map<String, ? extends List<?>> df, String x, List<String> y, Map<String, ?> opts) {
        public Spec {
            var copy = new LinkedHashMap<String, List<?>>();
            df.forEach((name, values) -> copy.put(name, List.copyOf(values)));
            df = Collections.unmodifiableMap(copy);
            y = List.copyOf(y);
            opts = Map.copyOf(opts);
        }
    }

    public static Spec spec(String kind, Map<String, ? extends List<?>> df) {
        if (!KINDS.contains(kind)) {
            throw fail("unsupported kind '" + kind + "' (line, scatter, area, bar, histogram, pie, heatmap, sparkline)");
        }
        return new Spec(kind, df, null, List.of(), Map.of());
    }

    public static Spec x(Spec s, String name) { return new Spec(s.kind, s.df, name, s.y, s.opts); }
    public static Spec y(Spec s, String name) { return y(s, List.of(name)); }
    public static Spec y(Spec s, List<String> names) { return new Spec(s.kind, s.df, s.x, names, s.opts); }
    public static Spec title(Spec s, String title) { return options(s, Map.of("title", title)); }
    public static Spec size(Spec s, double w, double h) { return options(s, Map.of("width", w, "height", h)); }

    public static Spec options(Spec s, Map<String, ?> extra) {
        checkOptions(extra);
        var merged = new LinkedHashMap<String, Object>(s.opts);
        merged.putAll(extra);
        return new Spec(s.kind, s.df, s.x, s.y, merged);
    }

    private static void checkOptions(Map<String, ?> opts) {
        for (String key : opts.keySet()) {
            if (DEFAULTS.containsKey(key) || OPTIONAL.contains(key)) continue;
            String flat = key.replace("_", "");
            for (Set<String> group : List.of(DEFAULTS.keySet(), OPTIONAL)) {
                for (String candidate : group) {
                    if (candidate.replace("_", "").equals(flat)) {
                        throw fail("no option '" + key + "'; did you mean '" + candidate + "'?");
                    }
                }
            }
            throw fail("no option '" + key + "' (see chart_design.md section 7 for the option table)");
        }
    }

    private static IllegalArgumentException fail(String message) { return new IllegalArgumentException("chart: " + message); }

    private record Opt(Map<String, ?> overrides) {
        Object get(String name) {
            return overrides.containsKey(name) ? overrides.get(name) : DEFAULTS.getOrDefault(name, UNKNOWN);
        }
        boolean has(String name) { return get(name) != UNKNOWN; }
        double number(String name) { return decimal(get(name)); }
        double number(String name, double fallback) { return has(name) ? number(name) : fallback; }
        boolean flag(String name) { return (boolean) get(name); }
        String text(String name) { return display(get(name)); }
        List<?> palette() { return (List<?>) get("palette"); }
        String color(int i) { return display(palette().get(i)); }
        double font() { return number("font_size"); }
        double w() { return number("width"); }
        double h() { return number("height"); }
        double estimate(String value) { return value.codePointCount(0, value.length()) * number("char_ratio") * font(); }
    }

    private static double decimal(Object v) {
        if (v instanceof GbNumber n) return n.doubleValue();
        if (v instanceof Number n) return n.doubleValue();
        return Double.parseDouble(display(v));
    }

    private static String display(Object value) { return GbPrint.format(value); }
    private static double plottable(Object value) {
        double d = value instanceof GbNumber || value instanceof Number ? decimal(value)
                : value instanceof Money m ? Double.parseDouble(m.toString()) : Double.NaN;
        return Double.isFinite(d) ? d : Double.NaN;
    }

    private static double round(double n) { return Math.copySign(Math.floor(Math.abs(n) + 0.5), n); }
    private static String fmt(double n, int digits, boolean separators, boolean keep) {
        double power = Math.pow(10, digits);
        double scaled = round(Math.abs(n) * power);
        double whole = Math.floor(scaled / power);
        double fraction = scaled - whole * power;
        String text = display(whole);
        if (separators && text.length() > 3) {
            var grouped = new StringBuilder(text);
            for (int i = text.length() - 3; i > 0; i -= 3) grouped.insert(i, ',');
            text = grouped.toString();
        }
        if (digits > 0 && (fraction > 0 || keep)) {
            String part = display(fraction);
            part = "0".repeat(Math.max(0, digits - part.length())) + part;
            if (!keep) part = part.replaceFirst("0+$", "");
            if (!part.isEmpty()) text += "." + part;
        }
        return n < 0 && scaled > 0 ? "-" + text : text;
    }

    private static String coord(double n) { return fmt(n, 2, false, false); }
    private static String label(String value, String axis, Opt o) {
        return (o.has(axis + "_prefix") ? o.text(axis + "_prefix") : "") + value
                + (o.has(axis + "_suffix") ? o.text(axis + "_suffix") : "");
    }
    private static String label(double v, int places, String axis, Opt o) {
        return label(fmt(v * o.number(axis + "_scale", 1), (int) o.number(axis + "_decimals", places),
                true, o.has(axis + "_decimals")), axis, o);
    }

    private static String xml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&apos;");
    }
    private static String attr(Object... pairs) {
        var out = new StringBuilder();
        for (int i = 0; i < pairs.length; i += 2) {
            out.append(' ').append(pairs[i]).append("=\"").append(xml(pairs[i + 1].toString())).append('"');
        }
        return out.toString();
    }
    private static String mark(Opt o, String series, String key) {
        if (!o.flag("mark_keys")) return "";
        return (series == null ? "" : attr("data-series", series)) + (key == null ? "" : attr("data-key", key));
    }
    private static void svg(StringBuilder b, Opt o, boolean font) {
        String w = fmt(o.w(), 0, false, false), h = fmt(o.h(), 0, false, false);
        b.append("<svg").append(attr("xmlns", "http://www.w3.org/2000/svg", "width", w, "height", h, "viewBox", "0 0 " + w + " " + h));
        if (font) b.append(attr("font-family", "sans-serif", "font-size", fmt(o.font(), 0, false, false)));
        b.append('>');
    }
    private static void tag(StringBuilder b, String name, String extra, Object... attrs) {
        b.append('<').append(name).append(attr(attrs)).append(extra).append("/>");
    }
    private static void text(StringBuilder b, double x, double y, String value, Object... attrs) {
        b.append("<text").append(attr("x", coord(x), "y", coord(y))).append(attr(attrs))
                .append('>').append(xml(value)).append("</text>");
    }

    private record Ticks(double lo, double hi, List<Double> points, int places) {}

    private static Ticks ticks(double lo, double hi, double maximum, boolean whole) {
        if (lo == hi) { lo--; hi++; }
        if (maximum == 0) throw new ArithmeticException("division by zero");
        double raw = (hi - lo) / maximum;
        double mag = Math.pow(10, Math.floor(Math.log10(raw)));
        double norm = raw / mag;
        double step = (norm <= 1 ? 1 : norm <= 2 ? 2 : norm <= 2.5 ? 2.5 : norm <= 5 ? 5 : 10) * mag;
        if (whole && step < 1) step = 1;
        double low = Math.floor(lo / step) * step;
        double high = Math.ceil(hi / step) * step;
        double count = round((high - low) / step) + 1;
        double keep = count > maximum + 1 ? Math.ceil(count / (maximum + 1)) : 1;
        var points = new ArrayList<Double>();
        for (double i = 0; i < count && keep > 0; i += keep) points.add(low + i * step);
        int digits = step == Math.floor(step) ? 0 : step * 10 == Math.floor(step * 10) ? 1 : 2;
        return new Ticks(low, high, points, digits);
    }

    private static Ticks bands(int count, double max) {
        double step = count > max + 1 ? Math.ceil(count / (max + 1)) : 1;
        var labels = new ArrayList<Double>();
        for (double i = 0; i < count && step > 0; i += step) labels.add(i);
        return new Ticks(-0.5, count - 0.5, labels, 0);
    }

    private record Box(double x0, double x1, double y0, double y1) {
        double x(double v, Ticks tx) { return x0 + (v - tx.lo) * (x1 - x0) / (tx.hi - tx.lo); }
        double y(double v, Ticks ty) { return y1 - (v - ty.lo) * (y1 - y0) / (ty.hi - ty.lo); }
    }
    private static double titleSpace(Opt o) { return o.has("title") ? round(o.font() * 1.5) + 6 : 0; }
    private static Box box(Opt o, List<String> labels, boolean legend) {
        double yw = labels.stream().mapToDouble(o::estimate).max().orElse(0);
        return new Box(o.number("margin_left", yw + 10 + (o.has("y_label") ? o.font() + 8 : 0)),
                o.w() - o.number("margin_right", 14),
                o.number("margin_top", 12 + titleSpace(o) + (legend ? o.font() + 8 : 0)),
                o.h() - o.number("margin_bottom", o.font() + 12 + (o.has("x_label") ? o.font() + 8 : 0)));
    }
    private static void line(StringBuilder b, double x1, double y1, double x2, double y2, String color) {
        tag(b, "line", "", "x1", coord(x1), "y1", coord(y1), "x2", coord(x2), "y2", coord(y2), "stroke", color);
    }
    private static void axes(StringBuilder b, Opt o, Box box, Ticks tx, Ticks ty, List<String> xl, List<String> yl) {
        if (o.flag("grid")) for (double t : ty.points) line(b, box.x0, box.y(t, ty), box.x1, box.y(t, ty), "#dddddd");
        line(b, box.x0, box.y1, box.x1, box.y1, "#333333");
        line(b, box.x0, box.y0, box.x0, box.y1, "#333333");
        for (int i = 0; i < yl.size(); i++) {
            text(b, box.x0 - 6, box.y(ty.points.get(i), ty), yl.get(i),
                    "text-anchor", "end", "dominant-baseline", "middle", "fill", "#333333");
        }
        for (int i = 0; i < xl.size(); i++) {
            text(b, box.x(tx.points.get(i), tx), box.y1 + o.font() + 4, xl.get(i), "text-anchor", "middle", "fill", "#333333");
        }
    }
    private static void title(StringBuilder b, Opt o) {
        if (o.has("title")) text(b, o.w() / 2, o.font() + 6, o.text("title"), "text-anchor", "middle",
                "font-size", fmt(round(o.font() * 1.2), 0, false, false), "fill", "#111111");
    }
    private static void axisTitles(StringBuilder b, Opt o, Box box) {
        title(b, o);
        if (o.has("x_label")) text(b, (box.x0 + box.x1) / 2, o.h() - 6, o.text("x_label"),
                "text-anchor", "middle", "fill", "#333333");
        if (o.has("y_label")) {
            double center = (box.y0 + box.y1) / 2;
            text(b, o.font(), center, o.text("y_label"), "text-anchor", "middle",
                    "transform", "rotate(-90 " + coord(o.font()) + " " + coord(center) + ")", "fill", "#333333");
        }
    }
    private static double legend(StringBuilder b, Opt o, String name, int index, double x, double y) {
        tag(b, "rect", "", "x", coord(x), "y", coord(y - 9), "width", 10, "height", 10, "fill", o.color(index));
        text(b, x + 14, y, name, "fill", "#333333");
        return x + 14 + o.estimate(name) + 16;
    }
    private static void noData(StringBuilder b, Box box) {
        text(b, (box.x0 + box.x1) / 2, (box.y0 + box.y1) / 2, "no data", "text-anchor", "middle", "fill", "#888888");
    }

    public static String render(Spec s) {
        checkOptions(s.opts);
        var o = new Opt(s.opts);
        if (s.kind.equals("heatmap")) return heat(s, o);
        if (s.x == null) throw fail("no x column set");
        return switch (s.kind) {
            case "sparkline" -> spark(s, o);
            case "pie" -> pie(s, o);
            case "bar" -> bars(s, o);
            case "histogram" -> hist(s, o);
            default -> points(s, o);
        };
    }

    private static List<?> column(Spec s, String name) {
        if (!s.df.containsKey(name)) throw fail("no column '" + name + "' in the frame");
        return s.df.get(name);
    }

    private static void demandPalette(int n, String item, Opt o) {
        if (n > o.palette().size()) {
            throw fail(n + " " + item + " but the palette has " + o.palette().size() + " colors; pass a longer palette: option");
        }
    }
    private static void validateYs(Spec s, Opt o) {
        if (s.y.isEmpty()) throw fail("no y column set");
        demandPalette(s.y.size(), "series", o);
    }
    private static boolean numeric(Object v) {
        return v instanceof GbNumber || v instanceof Number || v instanceof Money;
    }
    private static double[] yValues(Spec s, String name, int size, boolean stacked) {
        var values = column(s, name);
        if (values.size() != size) {
            throw fail("column '" + name + "' has " + values.size() + " rows; the x column has " + size);
        }
        double[] out = new double[size];
        for (int i = 0; i < size; i++) {
            Object value = values.get(i);
            if (value != UNKNOWN && !numeric(value)) {
                throw fail("column '" + name + "' holds " + Frame.type(value)
                        + " values; charts plot numbers (categories belong on a bar chart's x axis)");
            }
            out[i] = plottable(value);
            if (stacked && out[i] < 0) throw fail("stacked bars with negative values are refused (a naive stack overlaps); use grouped bars");
        }
        return out;
    }
    private static final class Domain {
        double lo = 0, hi = 1;
        boolean seen;
        void add(double n) {
            if (!seen) { lo = hi = n; seen = true; }
            else { lo = Math.min(lo, n); hi = Math.max(hi, n); }
        }
        void widen() { if (lo == hi) { lo -= 0.5; hi += 0.5; } }
    }
    private static boolean present(double v) { return !Double.isNaN(v); }
    private static boolean legendEnabled(Spec s, Opt o) { return o.has("legend") ? o.flag("legend") : s.y.size() > 1; }
    private static List<String> numericLabels(Ticks t, String axis, Opt o) {
        return t.points.stream().map(n -> label(n, t.places, axis, o)).toList();
    }

    private static String points(Spec s, Opt o) {
        validateYs(s, o);
        var original = column(s, s.x);
        boolean ordinal = false, numeric = false;
        GbDateTime date = null;
        var cats = new LinkedHashMap<String, Integer>();
        for (Object value : original) {
            if (value == UNKNOWN) continue;
            if (value instanceof GbDateTime d) {
                if (date == null || d.value().isBefore(date.value())) date = d;
            } else if (numeric(value)) numeric = true;
            else { ordinal = true; cats.putIfAbsent(display(value), cats.size()); }
        }
        if (date != null && (ordinal || numeric)) throw fail("column '" + s.x + "' mixes dates with other values");
        if (ordinal && numeric) throw fail("column '" + s.x + "' mixes categories and numbers; an axis cannot be both");
        double[] xx = new double[original.size()];
        for (int i = 0; i < xx.length; i++) {
            Object v = original.get(i);
            xx[i] = v == UNKNOWN ? Double.NaN : date != null
                    ? ChronoUnit.SECONDS.between(date.value(), ((GbDateTime) v).value()) / 86400.0
                    : ordinal ? cats.get(display(v)) : plottable(v);
        }
        var ys = new ArrayList<double[]>();
        var dx = new Domain();
        var dy = new Domain();
        for (String name : s.y) {
            double[] yy = yValues(s, name, xx.length, false);
            ys.add(yy);
            for (int i = 0; i < xx.length; i++) if (present(xx[i]) && present(yy[i])) {
                dx.add(xx[i]); dy.add(yy[i]);
            }
        }
        if (s.kind.equals("area")) { dy.lo = Math.min(dy.lo, 0); dy.hi = Math.max(dy.hi, 0); }
        if (ordinal && (o.has("x_min") || o.has("x_max"))) {
            throw fail("x_min/x_max are numeric bounds and column '" + s.x + "' is categorical; drop the rows you do not want");
        }
        Ticks tx = ordinal ? bands(cats.size(), o.number("max_ticks_x"))
                : ticks(o.number("x_min", dx.lo), o.number("x_max", dx.hi), o.number("max_ticks_x"), date != null);
        Ticks ty = ticks(o.number("y_min", dy.lo), o.number("y_max", dy.hi), o.number("max_ticks_y"), false);
        if ((ordinal || date != null) && (o.has("x_decimals") || o.has("x_scale"))) {
            throw fail("x_decimals/x_scale format numbers and this x axis is not numeric");
        }
        List<String> xl = new ArrayList<>();
        var categories = new ArrayList<>(cats.keySet());
        for (double t : tx.points) {
            String v = date != null ? label(new GbDateTime(date.value().plusDays((long) round(t)),
                    date.precision(), date.timeOnly()).toString(), "x", o)
                    : ordinal ? label(categories.get((int) t), "x", o) : label(t, tx.places, "x", o);
            xl.add(v);
        }
        var yl = numericLabels(ty, "y", o);
        boolean legend = legendEnabled(s, o);
        Box box = box(o, yl, legend);
        var b = new StringBuilder();
        svg(b, o, true);
        axes(b, o, box, tx, ty, xl, yl);
        if (!dy.seen) noData(b, box);
        for (int j = 0; dy.seen && j < ys.size(); j++) {
            double[] yy = ys.get(j);
            String name = s.y.get(j), color = o.color(j);
            var run = new ArrayList<String>();
            var path = new StringJoiner(" ");
            String startX = "", endX = "";
            String baseline = coord(box.y(0, ty));
            for (int i = 0; i <= xx.length; i++) {
                if (i == xx.length || !present(xx[i]) || !present(yy[i])) {
                    if (s.kind.equals("area") && run.size() >= 2) {
                        tag(b, "path", mark(o, name, null), "d", "M" + startX + " " + baseline + " L"
                                        + String.join(" L", run) + " L" + endX + " " + baseline + " Z",
                                "fill", color, "fill-opacity", "0.35", "stroke", "none");
                    }
                    run.clear();
                } else {
                    endX = coord(box.x(xx[i], tx));
                    String point = endX + " " + coord(box.y(yy[i], ty));
                    if (run.isEmpty()) startX = endX;
                    path.add((run.isEmpty() ? "M" : "L") + point);
                    run.add(point);
                }
            }
            if ((s.kind.equals("line") || s.kind.equals("area")) && path.length() > 0) {
                tag(b, "path", mark(o, name, null), "d", path, "fill", "none", "stroke", color, "stroke-width", "1.5");
            }
            if (s.kind.equals("scatter") || o.flag("markers")) {
                for (int i = 0; i < xx.length; i++) if (present(xx[i]) && present(yy[i])) {
                    tag(b, "circle", mark(o, name, display(original.get(i))), "cx", coord(box.x(xx[i], tx)),
                            "cy", coord(box.y(yy[i], ty)), "r", 3, "fill", color);
                }
            }
        }
        if (legend && dy.seen) legendSeries(b, o, s.y, box);
        axisTitles(b, o, box);
        return b.append("</svg>").toString();
    }

    private static void legendSeries(StringBuilder b, Opt o, List<String> names, Box box) {
        double at = box.x0;
        for (int i = 0; i < names.size(); i++) at = legend(b, o, names.get(i), i, at, box.y0 - o.font() + 2);
    }

    private static List<String> categories(Spec s, List<?> xs, String kind) {
        var cats = new ArrayList<String>();
        for (Object value : xs) {
            if (value == UNKNOWN) {
                throw fail("column '" + s.x + "' has an unknown category; a " + kind + " needs a name");
            }
            String key = display(value);
            if (cats.contains(key)) throw fail("category '" + key + "' appears twice; aggregate before charting");
            cats.add(key);
        }
        return cats;
    }

    private static String bars(Spec s, Opt o) {
        validateYs(s, o);
        List<String> cats = categories(s, column(s, s.x), "bar");
        int n = cats.size(), count = s.y.size();
        boolean stacked = o.flag("stacked");
        var ys = new ArrayList<double[]>();
        for (String name : s.y) ys.add(yValues(s, name, n, stacked));
        double lo = 0, hi = 0;
        for (int i = 0; i < n; i++) {
            double sum = 0;
            for (double[] series : ys) if (present(series[i])) {
                if (stacked) sum += series[i];
                else { lo = Math.min(lo, series[i]); hi = Math.max(hi, series[i]); }
            }
            if (stacked) hi = Math.max(hi, sum);
        }
        lo = o.number("y_min", lo);
        hi = o.number("y_max", hi);
        if (lo == hi) hi = lo + 1;
        Ticks ty = ticks(lo, hi, o.number("max_ticks_y"), false), tx = bands(n, o.number("max_ticks_x"));
        var yl = numericLabels(ty, "y", o);
        boolean legend = legendEnabled(s, o);
        Box box = box(o, yl, legend);
        var b = new StringBuilder();
        svg(b, o, true);
        axes(b, o, box, tx, ty, tx.points.stream().map(i -> cats.get(i.intValue())).toList(), yl);
        if (n == 0) throw new ArithmeticException("division by zero");
        double band = (box.x1 - box.x0) / n, barWidth = band * 0.8 / (stacked ? 1 : count);
        for (int i = 0; i < n; i++) {
            double cum = 0;
            for (int j = 0; j < count; j++) {
                double v = ys.get(j)[i];
                if (!present(v) || v == 0) continue;
                double x = box.x0 + i * band + band * 0.1 + (stacked ? 0 : j * barWidth);
                double a = roundedCoord(box.y(cum + v, ty)), z = roundedCoord(box.y(cum, ty));
                tag(b, "rect", mark(o, s.y.get(j), cats.get(i)), "x", coord(x), "y", coord(Math.min(a, z)),
                        "width", coord(barWidth), "height", coord(Math.abs(z - a)), "fill", o.color(j));
                if (stacked) cum += v;
            }
        }
        if (legend) legendSeries(b, o, s.y, box);
        axisTitles(b, o, box);
        return b.append("</svg>").toString();
    }

    private static double roundedCoord(double n) { return Double.parseDouble(coord(n)); }

    private static String hist(Spec s, Opt o) {
        var vals = new ArrayList<Double>();
        var domain = new Domain();
        for (Object value : column(s, s.x)) {
            if (value != UNKNOWN && !numeric(value)) {
                throw fail("column '" + s.x + "' holds " + Frame.type(value) + " values; a histogram bins numbers");
            }
            double v = plottable(value);
            if (present(v)) { domain.add(v); vals.add(v); }
        }
        domain.widen();
        double nbins = Math.max(1, o.number("bins", Math.ceil(Math.sqrt(vals.size()))));
        int[] counts = new int[(int) Math.ceil(nbins)];
        double width = (domain.hi - domain.lo) / nbins;
        int max = 1;
        for (double v : vals) {
            double index = Math.floor((v - domain.lo) / width);
            if (index >= nbins) index = nbins - 1;
            if (index != Math.floor(index)) throw new IllegalArgumentException("array index must be a whole number");
            int count = ++counts[(int) Math.max(0, index)];
            max = Math.max(count, max);
        }
        Ticks tx = ticks(domain.lo, domain.hi, o.number("max_ticks_x"), false);
        Ticks ty = ticks(0, max, o.number("max_ticks_y"), true);
        var yl = numericLabels(ty, "y", o);
        Box box = box(o, yl, false);
        var b = new StringBuilder();
        svg(b, o, true);
        axes(b, o, box, tx, ty, numericLabels(tx, "x", o), yl);
        if (vals.isEmpty()) noData(b, box);
        for (int i = 0; i < counts.length; i++) if (counts[i] > 0) {
            double lo = domain.lo + i * width, hi = domain.lo + (i + 1) * width;
            double left = roundedCoord(box.x(lo, tx)), right = roundedCoord(box.x(hi, tx));
            double top = roundedCoord(box.y(counts[i], ty));
            String key = fmt(lo, tx.places, false, false) + ".." + fmt(hi, tx.places, false, false);
            tag(b, "rect", mark(o, s.x, key), "x", coord(left), "y", coord(top), "width", coord(right - left),
                    "height", coord(box.y1 - top), "fill", o.color(0), "stroke", "#ffffff", "stroke-width", 1);
        }
        axisTitles(b, o, box);
        return b.append("</svg>").toString();
    }

    private static String pie(Spec s, Opt o) {
        if (s.y.size() != 1) throw fail("a pie takes exactly one value column");
        var labels = column(s, s.x);
        int n = labels.size();
        String name = s.y.get(0);
        var source = column(s, name);
        if (source.size() != n) {
            throw fail("column '" + name + "' has " + source.size() + " rows; the x column has " + n);
        }
        demandPalette(n, "slices", o);
        var cats = new ArrayList<String>();
        double[] vs = new double[n];
        double total = 0;
        for (int i = 0; i < n; i++) {
            Object label = labels.get(i);
            if (label == UNKNOWN) throw fail("column '" + s.x + "' has an unknown category; a slice needs a name");
            String key = display(label);
            if (cats.contains(key)) throw fail("category '" + key + "' appears twice; aggregate before charting");
            cats.add(key);
            Object value = source.get(i);
            if (value != UNKNOWN && !numeric(value)) throw fail("column '" + name + "' holds " + Frame.type(value)
                    + " values; charts plot numbers (categories belong on a bar chart's x axis)");
            vs[i] = plottable(value);
            if (!present(vs[i])) throw fail("category '" + key + "' has an unknown value; a pie needs every share (a missing share misstates the others)");
            if (vs[i] < 0) throw fail("category '" + key + "' is negative; a pie cannot show a negative share");
            total += vs[i];
        }
        if (total <= 0) throw fail("the shares sum to zero; there is nothing to divide");
        double top = o.number("margin_top", 12 + titleSpace(o) + o.font() + 8);
        double cx = o.w() / 2, cy = top + (o.h() - top - 12) / 2;
        double r = Math.min((o.h() - top - 12) / 2 * 0.85, (o.w() - 24) / 2);
        var b = new StringBuilder();
        svg(b, o, true);
        double acc = 0;
        for (int i = 0; i < n; i++) {
            double frac = vs[i] / total;
            if (frac >= 1) tag(b, "circle", "", "cx", coord(cx), "cy", coord(cy), "r", coord(r), "fill", o.color(i));
            else if (frac > 0) {
                double a0 = -Math.PI / 2 + acc * 2 * Math.PI, a1 = -Math.PI / 2 + (acc + frac) * 2 * Math.PI;
                String path = "M" + coord(cx) + " " + coord(cy) + " L" + coord(cx + r * sin(a0 + Math.PI / 2))
                        + " " + coord(cy + r * sin(a0)) + " A" + coord(r) + " " + coord(r) + " 0 "
                        + (frac > 0.5 ? 1 : 0) + " 1 " + coord(cx + r * sin(a1 + Math.PI / 2)) + " "
                        + coord(cy + r * sin(a1)) + " Z";
                tag(b, "path", mark(o, name, cats.get(i)), "d", path, "fill", o.color(i), "stroke", "#ffffff", "stroke-width", 1);
            }
            acc += frac;
        }
        double x = 12;
        for (int i = 0; i < n; i++) {
            x = legend(b, o, cats.get(i) + " " + fmt(vs[i] / total * 100, 1, false, false) + "%", i, x, top - o.font() + 2);
        }
        title(b, o);
        return b.append("</svg>").toString();
    }

    private static double sin(double v) {
        double turn = Math.PI * 2;
        v -= round(v / turn) * turn;
        double term = v, total = v;
        for (int i = 1; i <= 9; i++) { term = term * -(v * v) / ((2 * i) * (2 * i + 1)); total += term; }
        return total;
    }

    private static String heat(Spec s, Opt o) {
        if (!s.df.keySet().containsAll(List.of("rows", "cols", "matrix"))) throw fail("a heatmap frame needs rows, cols, and matrix");
        var rows = column(s, "rows"); var cols = column(s, "cols"); var matrix = column(s, "matrix");
        int nr = rows.size(), nc = cols.size();
        if (matrix.size() != nr) throw fail("the matrix has " + matrix.size() + " rows; the labels name " + nr);
        for (int i = 0; i < nr; i++) {
            int size = ((List<?>) matrix.get(i)).size();
            if (size != nc) throw fail("matrix row " + i + " has " + size + " cells; the labels name " + nc);
        }
        var d = new Domain();
        boolean scan = !o.has("heat_min") || !o.has("heat_max");
        if (scan) for (int i = 0; i < nr; i++) for (int j = 0; j < nc; j++) {
            Object v = ((List<?>) matrix.get(i)).get(j);
            if (v != UNKNOWN && !numeric(v)) throw fail("matrix cell (" + i + "," + j + ") holds "
                    + Frame.type(v) + " values; a heatmap colors numbers");
            double value = plottable(v);
            if (present(value)) d.add(value);
        }
        d.lo = o.number("heat_min", d.lo); d.hi = o.number("heat_max", d.hi); d.widen();
        double left = o.number("margin_left", rows.stream().map(Chart::display).mapToDouble(o::estimate).max().orElse(0) + 10);
        double top = o.number("margin_top", o.font() + 10 + titleSpace(o));
        if (nc == 0 || nr == 0) throw new ArithmeticException("division by zero");
        double cw = (o.w() - o.number("margin_right", 14) - left) / nc;
        double ch = (o.h() - o.number("margin_bottom", 10) - top) / nr;
        var b = new StringBuilder();
        svg(b, o, true);
        for (int j = 0; j < nc; j++) text(b, left + j * cw + cw / 2, top - 4, display(cols.get(j)),
                "text-anchor", "middle", "fill", "#333333");
        for (int i = 0; i < nr; i++) text(b, left - 6, top + i * ch + ch / 2, display(rows.get(i)),
                "text-anchor", "end", "dominant-baseline", "middle", "fill", "#333333");
        for (int i = 0; i < nr; i++) for (int j = 0; j < nc; j++) {
            double v = plottable(((List<?>) matrix.get(i)).get(j));
            double t = Math.max(0, Math.min(1, (v - d.lo) / (d.hi - d.lo)));
            double x = left + j * cw, y = top + i * ch;
            tag(b, "rect", mark(o, display(cols.get(j)), display(rows.get(i))), "x", coord(x), "y", coord(y),
                    "width", coord(cw), "height", coord(ch), "fill", present(v) ? blend(o, t) : "#eeeeee", "stroke", "#ffffff");
            if (present(v) && o.flag("cell_values")) text(b, x + cw / 2, y + ch / 2, fmt(v, 2, false, false),
                    "text-anchor", "middle", "dominant-baseline", "middle", "fill", t < .22 || t > .78 ? "#ffffff" : "#111111");
        }
        title(b, o);
        return b.append("</svg>").toString();
    }

    private static String blend(Opt o, double t) {
        var hex = HexFormat.of();
        byte[] a = hex.parseHex(o.text(t > 0.5 ? "heat_mid" : "heat_lo").replace("#", ""));
        byte[] b = hex.parseHex(o.text(t > 0.5 ? "heat_hi" : "heat_mid").replace("#", ""));
        byte[] out = new byte[3];
        double frac = t > 0.5 ? (t - 0.5) * 2 : t * 2;
        for (int i = 0; i < 3; i++) out[i] = (byte) round((a[i] & 255) + ((b[i] & 255) - (a[i] & 255)) * frac);
        return "#" + hex.formatHex(out);
    }

    private static String spark(Spec s, Opt o) {
        List<?> values = s.df.get(s.x);
        double[] vals = (values == null ? List.of() : values).stream().mapToDouble(Chart::plottable).toArray();
        var d = new Domain();
        for (double v : vals) if (present(v)) d.add(v);
        d.widen();
        var b = new StringBuilder();
        svg(b, o, false);
        if (d.seen && vals.length > 1) {
            boolean pen = false;
            var path = new StringJoiner(" ");
            for (int i = 0; i < vals.length; i++) {
                if (!present(vals[i])) pen = false;
                else {
                    double x = 2 + i * (o.w() - 4) / (vals.length - 1);
                    double y = o.h() - 2 - (vals[i] - d.lo) * (o.h() - 4) / (d.hi - d.lo);
                    path.add((pen ? "L" : "M") + coord(x) + " " + coord(y));
                    pen = true;
                }
            }
            tag(b, "path", "", "d", path, "fill", "none", "stroke", o.color(0), "stroke-width", "1.5");
        }
        return b.append("</svg>").toString();
    }

    public static String line(Map<String, ? extends List<?>> df, String x, List<String> y) { return render(y(x(spec("line", df), x), y)); }
    public static String scatter(Map<String, ? extends List<?>> df, String x, List<String> y) { return render(y(x(spec("scatter", df), x), y)); }
    public static String bar(Map<String, ? extends List<?>> df, String x, List<String> y) { return render(y(x(spec("bar", df), x), y)); }
    public static String area(Map<String, ? extends List<?>> df, String x, List<String> y) { return render(y(x(spec("area", df), x), y)); }
    public static String line(Map<String, ? extends List<?>> df, String x, String y) { return line(df, x, List.of(y)); }
    public static String scatter(Map<String, ? extends List<?>> df, String x, String y) { return scatter(df, x, List.of(y)); }
    public static String bar(Map<String, ? extends List<?>> df, String x, String y) { return bar(df, x, List.of(y)); }
    public static String area(Map<String, ? extends List<?>> df, String x, String y) { return area(df, x, List.of(y)); }
    public static String lineXy(List<?> x, List<?> y) { return line(Map.of("x", x, "y", y), "x", "y"); }
    public static String scatterXy(List<?> x, List<?> y) { return scatter(Map.of("x", x, "y", y), "x", "y"); }
    public static String areaXy(List<?> x, List<?> y) { return area(Map.of("x", x, "y", y), "x", "y"); }
    public static String barXy(List<?> x, List<?> y) { return bar(Map.of("category", x, "value", y), "category", "value"); }
    public static String histogram(Map<String, ? extends List<?>> df, String x) { return render(x(spec("histogram", df), x)); }
    public static String histogramXy(List<?> values) { return histogram(Map.of("value", values), "value"); }
    public static String pie(Map<String, ? extends List<?>> df, String x, String y) { return render(y(x(spec("pie", df), x), y)); }
    public static String heatmap(List<?> labels, List<? extends List<?>> matrix) { return heatmapGrid(labels, labels, matrix); }
    public static String heatmapGrid(List<?> rows, List<?> cols, List<? extends List<?>> matrix) {
        return render(spec("heatmap", Map.of("rows", rows, "cols", cols, "matrix", matrix)));
    }
    public static String sparkline(List<?> values) { return render(size(x(spec("sparkline", Map.of("v", values)), "v"), 120, 24)); }
    public static String page(Spec s) {
        String svg = render(s);
        var o = new Opt(s.opts);
        return "<!DOCTYPE html><html><head><meta charset=\"utf-8\"><title>" + xml(o.has("title") ? o.text("title") : "chart")
                + "</title></head><body>" + svg + "</body></html>";
    }
}
