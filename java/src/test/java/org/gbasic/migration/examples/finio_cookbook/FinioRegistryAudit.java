package org.gbasic.migration.examples.finio_cookbook;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioRegistry;

final class FinioRegistryAudit {
    private final StringBuilder output = new StringBuilder();
    private int checks;
    private int mismatches;

    static String run() {
        return new FinioRegistryAudit().audit();
    }

    private String audit() {
        var adapters = new ArrayList<>(FinioAll.adapters());
        adapters.add(adapter(Map.of("id", "sample.format", "family", "sample", "state", "researched",
                "acquisition_class", "OPEN", "implementation_allowed", true, "specification_sources", List.of(
                        Map.of("source_type", "standards_body", "source_url_or_reference", "https://example.invalid/spec",
                                "date_retrieved", "2026-09-15")))));
        var entries = FinioRegistry.all(adapters);
        print("-- every entry is a valid registry entry");
        check("all entries validate", entries.stream().filter(e -> !Finio.checkRegistryEntry(e)).count() == 0);
        check("and there are enough of them to be a registry", entries.size() >= 10);
        section("-- CLASSIFICATION IS A DISTINCTION, NOT A CONSTANT");
        var groups = FinioRegistry.byAcquisitionClass(entries);
        var impl = FinioRegistry.implementable(entries);
        var blocked = FinioRegistry.blocked(entries);
        check("at least three acquisition classes are represented", groups.values().stream().filter(g -> !g.isEmpty()).count() >= 3);
        check("some formats can be implemented without asking anyone", !impl.isEmpty());
        check("and some cannot", !blocked.isEmpty());
        check("and those two sets do not overlap", impl.size() + blocked.size() <= entries.size());
        check("BAI2, OFX, FIX and the ISO 20022 family are all implementable",
                impl.containsAll(List.of("bai2", "ofx", "fix", "iso20022.pain001")));
        check("and the X12 transaction sets and ISO 8583 are not",
                List.of("x12.835", "x12.820", "iso8583").stream().noneMatch(impl::contains));
        section("-- §10's STOPPING POINT HAS CONTENT");
        check("every blocked format names what is in the way",
                blocked.stream().allMatch(e -> GbText.byteCount((String) e.get("blocked_by")) >= 20));
        section("-- EVERY CLAIM CARRIES ITS EVIDENCE AND A DATE");
        var sources = entries.stream().flatMap(e -> sources(e).stream()).map(Map.class::cast).toList();
        check("no source is undated", sources.stream().allMatch(s -> s.containsKey("date_retrieved")));
        check("and most entries cite at least one", entries.stream().filter(e -> !sources(e).isEmpty()).count() >= entries.size() - 2);
        section("-- ONE COPY OF EACH FORMAT, STRUCTURALLY");
        var ids = entries.stream().map(e -> e.get("id")).toList();
        var shipped = List.of("aba.nacha", "iso20022.camt053", "bai2", "ofx");
        check("no id appears twice", ids.stream().distinct().count() == ids.size());
        check("the implemented formats are present", ids.containsAll(shipped));
        var queue = FinioRegistry.queue().stream().map(e -> e.get("id")).toList();
        check("the queue is not empty, so the next check is not vacuous", !queue.isEmpty());
        check("and an implemented format is NOT in it", !queue.contains(shipped.get(0)));
        check("nor the second", !queue.contains(shipped.get(1)));
        check("nor the third, which was in the queue until its adapter was built", !queue.contains(shipped.get(2)));
        check("nor the fourth, for the same reason", !queue.contains(shipped.get(3)));
        adapters.add(adapter(Map.of("id", "fix", "state", "discovered", "acquisition_class", "OPEN")));
        boolean refused = false;
        try {
            FinioRegistry.all(adapters);
        } catch (GbError error) {
            refused = error.getMessage().contains("two copies drift");
        }
        check("a format in the queue AND with an adapter is refused", refused);
        section("-- THE REGISTRY KNOWS WHAT IT DOES NOT KNOW");
        var coverage = FinioRegistry.coverage(entries);
        check("coverage reports the design's domain count", coverage.get("design_domains").equals(22));
        check("and reports fewer families than there are domains",
                ((List<?>) coverage.get("families_present")).size() < (int) coverage.get("design_domains"));
        check("and says so in words a reader gets for free", ((String) coverage.get("note")).contains("absent because nobody has looked"));
        section("-- THE TWO IMPLEMENTED ENTRIES DO NOT OVERCLAIM");
        for (var entry : entries) {
            if ("aba.nacha".equals(entry.get("id"))) {
                check("NACHA is `researched`, which a retrieved field-level guide now evidences", "researched".equals(entry.get("state")));
                check("and it is DE_FACTO, not OPEN, because the authority's own guide was not retrieved",
                        "DE_FACTO".equals(entry.get("acquisition_class")));
                check("and its source names the check the layouts were put through",
                        ((String) ((Map<?, ?>) sources(entry).get(0)).get("note")).contains("CHECKED AGAINST IT"));
            }
            if ("iso20022.camt053".equals(entry.get("id"))) {
                check("camt is `discovered`, DOWNGRADED from spec_obtained: no schema was ever downloaded",
                        "discovered".equals(entry.get("state")));
                check("while the specification really is public, which is a different claim", Boolean.TRUE.equals(entry.get("spec_public")));
                check("and the registry records the versions that EXIST, not the one we read",
                        ((List<?>) entry.get("known_revisions")).size() > 1);
            }
        }
        section("checks: " + checks);
        print("mismatches: " + mismatches);
        long urls = sources.stream().filter(s -> ((String) s.get("source_url_or_reference")).contains("https://")).count();
        long dated = sources.stream().filter(s -> GbText.byteCount((String) s.get("date_retrieved")) == 10).count();
        print("sources " + sources.size() + " urls " + urls + " dated " + dated);
        for (String kind : Finio.acquisitionClasses()) {
            var group = groups.get(kind);
            if (!group.isEmpty()) print(kind + " " + group.size() + ": " + join(group));
        }
        print("IMPLEMENTABLE " + join(impl));
        for (var entry : blocked) print("BLOCKED " + entry.get("id") + " -- " + entry.get("blocked_by"));
        print((String) coverage.get("note"));
        return output.toString();
    }

    private static List<?> sources(Map<String, Object> entry) {
        return (List<?>) entry.getOrDefault("specification_sources", List.of());
    }

    private static String join(List<?> values) {
        return String.join(", ", values.stream().map(GbPrint::format).toList());
    }

    private static Finio.Adapter adapter(Map<String, Object> entry) {
        return Finio.adapter(new Finio.Adapter((String) entry.get("id"), List.of("1"),
                text -> Map.of("classification", "unknown", "reasons", List.of("a stub")),
                (src, revision) -> Map.of("records", List.of(), "entities", Map.of(), "loss", List.of()),
                null, null, null, entry, false));
    }

    private void print(String line) {
        output.append(line).append('\n');
    }

    private void section(String line) {
        print("");
        print(line);
    }

    private void check(String label, boolean ok) {
        checks++;
        if (!ok) mismatches++;
        print((ok ? "ok   " : "MISMATCH ") + label);
    }
}
