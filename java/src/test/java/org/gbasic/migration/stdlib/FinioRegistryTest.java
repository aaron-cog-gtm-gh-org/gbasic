package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.stdlib.FinioRegistry.*;
import static org.junit.jupiter.api.Assertions.*;

class FinioRegistryTest {
    @Test
    void r01QueueAndReportMatchNativeStdout() throws IOException {
        var fixture = Path.of(System.getProperty("gbasic.repo.root"), "java/src/test/resources/finio-registry.stdout");
        GoldenTestSupport.assertStdoutAgainst(fixture, args -> {
            var entries = all(List.of());
            assertEquals(queue(), entries);
            GbPrint.print(entries);
            GbPrint.print(byAcquisitionClass(entries));
            GbPrint.print(implementable(entries));
            GbPrint.print(blocked(entries));
            GbPrint.print(designDomains());
            GbPrint.print(coverage(entries));
        });
    }

    @Test
    void r02AppendsUnvalidatedMetadataByRegistryIdAndDoesNotCallAdapters() {
        var sources = new ArrayList<>(List.of(GbValues.record("reference", "original")));
        var first = GbValues.record("id", "z", "specification_sources", sources);
        var second = GbValues.record("id", "a", "unvalidated_extra", true);
        var adapter = new Finio.Adapter("fix", List.of(), ignored -> fail("recognise called"),
                (ignored, rev) -> fail("read called"), null, null, null, first, false);
        var merged = all(List.of(adapter, adapterRecord(second)));
        assertEquals(queue(), merged.subList(0, 5));
        assertEquals(List.of(first, second), merged.subList(5, 7));
        sources.get(0).put("reference", "edited");
        sources.clear();
        first.put("id", "renamed");
        assertEquals(Map.of("id", "z", "specification_sources", List.of(Map.of("reference", "original"))), merged.get(5));
    }

    @Test
    void r02RejectsQueueAndAdapterDuplicatesWithSameNativeError() {
        clashes("fix", () -> all(List.of(adapterRecord(Map.of("id", "fix")))));
        clashes("extra", () -> all(List.of(adapterRecord(Map.of("id", "extra")),
                adapterRecord(Map.of("id", "extra")))));
        clashes("1", () -> all(List.of(adapterRecord(Map.of("id", 1)),
                adapterRecord(Map.of("id", GbNumber.parse("1.0"))))));
        assertError(1003, 295, 14, "unknown record field: registry_entry", () -> all(List.of(Map.of())));
        assertError(1003, 296, 27, "unknown record field: id", () -> all(List.of(adapterRecord(Map.of()))));
        assertError(1003, 296, 9, "field access expects a record", () -> all(List.of(adapterRecord("no"))));
        assertError(1003, 295, 9, "field access expects a record", () -> all(List.of(1)));
    }

    @Test
    void r03GroupsInVocabularyAndEncounterOrderEvenWhenEmpty() {
        var empty = byAcquisitionClass(List.of());
        assertEquals(Finio.acquisitionClasses(), new ArrayList<>(empty.keySet()));
        assertTrue(empty.values().stream().allMatch(List::isEmpty));
        var out = byAcquisitionClass(List.of(entry("z", "OPEN", true), entry("h", "HUMAN_REQUIRED", true),
                entry("d", "DE_FACTO", true), entry("c", "CONTROLLED", true), entry("a", "OPEN", false),
                entry("p", "PUBLIC_VENDOR", true), entry("i", "INSUFFICIENT", true), entry("z", "OPEN", true)));
        assertEquals(Finio.acquisitionClasses(), new ArrayList<>(out.keySet()));
        assertEquals(List.of(List.of("z", "a", "z"), List.of("c"), List.of("p"), List.of("d"), List.of("h"), List.of("i")),
                new ArrayList<>(out.values()));
    }

    @Test
    void r03GroupingErrorsUseNativeReadAndAssignmentOrder() {
        assertError(1003, 311, 9, "unknown record field: OTHER",
                () -> byAcquisitionClass(List.of(entry("a", "OTHER", true))));
        assertError(1003, 311, 9, "assignment index expects array[number] or record[string]",
                () -> byAcquisitionClass(List.of(entry("a", 1, true))));
        assertError(1003, 311, 21, "unknown record field: acquisition_class",
                () -> byAcquisitionClass(List.of(Map.of("id", "a"))));
        assertError(1003, 311, 43, "unknown record field: id",
                () -> byAcquisitionClass(List.of(Map.of("acquisition_class", "OPEN"))));
        assertError(1003, 311, 43, "unknown record field: id",
                () -> byAcquisitionClass(List.of(Map.of("acquisition_class", "OTHER"))));
    }

    @Test
    void r04FiltersByPermissionBeforeClass() {
        assertEquals(List.of(), implementable(List.of()));
        assertEquals(List.of("open", "vendor", "de facto", "decimal one", "inside"), implementable(List.of(
                entry("open", "OPEN", true), entry("no", "OPEN", false), entry("vendor", "PUBLIC_VENDOR", true),
                entry("de facto", "DE_FACTO", true), entry("controlled", "CONTROLLED", true),
                entry("human", "HUMAN_REQUIRED", true), entry("insufficient", "INSUFFICIENT", true),
                entry("other", "open", true), entry("decimal one", "OPEN", GbNumber.parse("1.0")),
                entry("inside", "OPEN", GbNumber.parse("0.999999999999999999")),
                entry("outside", "OPEN", GbNumber.parse("0.999999999999999900")),
                entry("two", "OPEN", 2), entry("text", "OPEN", "true"), entry("nothing", "OPEN", NOTHING),
                Map.of("implementation_allowed", false), Map.of("implementation_allowed", true, "acquisition_class", "CONTROLLED"))));
    }

    @Test
    void r04ImplementabilityErrors() {
        assertError(1003, 324, 13, "unknown record field: implementation_allowed", () -> implementable(List.of(Map.of())));
        assertError(1003, 324, 9, "unknown cannot be used as a condition",
                () -> implementable(List.of(entry("a", "OPEN", UNKNOWN))));
        assertError(1003, 324, 37, "money comparison requires money values",
                () -> implementable(List.of(Map.of("implementation_allowed", Money.of("USD", "1.00")))));
        assertError(1003, 324, 37, "date/time comparison requires date/time values",
                () -> implementable(List.of(Map.of("implementation_allowed",
                        GbDateTime.date(LocalDate.of(2026, 9, 15), GbDateTime.Precision.DAY)))));
        assertError(1003, 325, 67, "unknown record field: acquisition_class",
                () -> implementable(List.of(Map.of("implementation_allowed", true))));
        assertError(1003, 326, 30, "unknown record field: id",
                () -> implementable(List.of(Map.of("implementation_allowed", true, "acquisition_class", "OPEN"))));
    }

    @Test
    void r05BlockedPreservesPresentReasonsAndDefaultsAbsentReasons() {
        assertEquals(List.of(), blocked(List.of()));
        assertEquals(List.of(
                Map.of("id", "c", "acquisition_class", "CONTROLLED", "blocked_by", ""),
                Map.of("id", "h", "acquisition_class", "HUMAN_REQUIRED", "blocked_by", "Call vendor"),
                Map.of("id", "i", "acquisition_class", "INSUFFICIENT", "blocked_by", UNKNOWN)),
                blocked(List.of(
                        Map.of("id", "c", "acquisition_class", "CONTROLLED"),
                        Map.of("acquisition_class", "OPEN"),
                        Map.of("id", "h", "acquisition_class", "HUMAN_REQUIRED", "blocked_by", "Call vendor"),
                        Map.of("id", "i", "acquisition_class", "INSUFFICIENT", "blocked_by", UNKNOWN))));
        assertError(1003, 337, 74, "unknown record field: acquisition_class", () -> blocked(List.of(Map.of())));
        assertError(1003, 342, 32, "unknown record field: id",
                () -> blocked(List.of(Map.of("acquisition_class", "CONTROLLED"))));
    }

    @Test
    void r06CoverageCountsAllEntriesAndKeepsFirstOccurrenceOfEachFamily() {
        assertEquals(Map.of("entries", 0, "families_present", List.of(), "design_domains", 22, "note",
                "§14 names 22 candidate domains. This registry holds 0 formats across 0 families. Formats named in §14 and absent here are absent because nobody has looked, not because they were ruled out."),
                coverage(List.of()));
        assertEquals(Map.of("entries", 3, "families_present", List.of("B", "A"), "design_domains", 22, "note",
                "§14 names 22 candidate domains. This registry holds 3 formats across 2 families. Formats named in §14 and absent here are absent because nobody has looked, not because they were ruled out."),
                coverage(List.of(Map.of("family", "B"), Map.of("family", "A"), Map.of("family", "B"))));
        assertError(1003, 369, 32, "unknown record field: family", () -> coverage(List.of(Map.of())));
    }

    private static Map<String, Object> entry(String id, Object acquisitionClass, Object allowed) {
        return Map.of("id", id, "acquisition_class", acquisitionClass, "implementation_allowed", allowed);
    }

    private static Map<String, Object> adapterRecord(Object entry) {
        return Map.of("registry_entry", entry);
    }

    private static void clashes(String id, Executable action) {
        assertError(2000, 297, 13, "finio_registry: '" + id
                + "' is in the queue AND has an adapter -- an implemented format's entry belongs with its adapter, and two copies drift", action);
    }

    private static void assertError(int code, int line, int column, String message, Executable action) {
        GbError error = assertThrows(GbError.class, action);
        assertEquals(code, error.code());
        assertEquals("stdlib/finio_registry.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
        assertEquals(message, error.getMessage());
        assertEquals(0, error.getStackTrace().length);
    }
}
