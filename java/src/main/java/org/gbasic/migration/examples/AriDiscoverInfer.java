package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.AriDiscover;

/**
 * Port of {@code examples/ari_discover_infer.bas}.
 */
public final class AriDiscoverInfer {
    private AriDiscoverInfer() {}

    @SuppressWarnings("unchecked")
    public static void main(String[] args) {
        String dir = "examples/fixtures/ari_discover/";
        GbNumber want = GbNumber.integer(8);
        if (args != null && args.length > 0) {
            want = GbNumber.parse(args[0]);
        }

        Map<String, Object> truth = (Map<String, Object>) GbCodec.decode(readText(dir + "truth.json"));
        List<Map<String, Object>> truthSources = (List<Map<String, Object>>) truth.get("sources");
        List<Map<String, Object>> sources = new ArrayList<>();
        int i = 0;
        while (GbNumber.integer(i).compare(want) == GbNumber.Order.LESS) {
            if (i < truthSources.size()) {
                Map<String, Object> src = truthSources.get(i);
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", src.get("id"));
                item.put("text", readText(dir + src.get("file")));
                sources.add(item);
            }
            i++;
        }

        for (boolean allow : new boolean[] {false, true}) {
            Map<String, Object> opts = new LinkedHashMap<>();
            opts.put("allow_fixed_columns", allow);
            Map<String, Object> p = AriDiscover.infer(sources, opts);
            GbPrint.print("=== allow_fixed_columns: " + GbPrint.format(allow) + " ===");
            if (!Boolean.TRUE.equals(p.get("ok"))) {
                GbPrint.print("  refused: " + p.get("message"));
                GbPrint.print("");
                continue;
            }
            GbPrint.print(p.get("spec"));
            GbPrint.print("");
            Map<String, Object> sc = (Map<String, Object>) p.get("scorecard");
            GbPrint.print("  sources parsed        " + GbPrint.format(sc.get("parsed"))
                    + "/" + GbPrint.format(sc.get("sources")));
            GbPrint.print("  rows extracted        " + GbPrint.format(sc.get("rows")));
            GbPrint.print("  unknown rate          " + GbPrint.format(sc.get("unknown_rate")));
            GbPrint.print("  positional dependence " + GbPrint.format(sc.get("positional_dependence")));
            GbPrint.print("  anchor stability      " + GbPrint.format(sc.get("anchor_stability"))
                    + "   (" + GbPrint.format(sc.get("layouts")) + " distinct column layouts)");
            GbPrint.print("  not computable        " + GbText.join((List<?>) sc.get("not_computable"), ", "));
            for (Map<String, Object> q : (List<Map<String, Object>>) p.get("questions")) {
                GbPrint.print("  QUESTION [" + q.get("field") + "] " + q.get("why"));
                for (Object opt : (List<?>) q.get("options")) {
                    GbPrint.print("      - " + opt);
                }
            }
            GbPrint.print("");
        }
    }

    private static String readText(String path) {
        try {
            Path p = Path.of(path);
            if (!Files.exists(p)) {
                String root = System.getProperty("gbasic.repo.root");
                if (root != null && !root.isEmpty()) {
                    p = Path.of(root).resolve(path);
                }
            }
            return Files.readString(p, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
