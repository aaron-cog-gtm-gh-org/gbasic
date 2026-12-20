package org.gbasic.migration.stdlib;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;

/**
 * Tests for {@code stdlib/finio_all.bas} ({@link FinioAll}).
 */
class FinioAllTest {

    private static final List<String> EXPECTED_IDS = List.of(
            "aba.nacha", "iso20022.camt053", "bai2", "ofx", "iso20022.pain001");

    @Test
    void adaptersAndIdsPreserveCanonicalOrderAndReturnFreshLists() {
        List<Finio.Adapter> first = FinioAll.adapters();
        List<Finio.Adapter> second = FinioAll.adapters();
        assertEquals(5, first.size());
        assertNotSame(first, second);
        assertEquals(EXPECTED_IDS, FinioAll.ids());
        assertEquals(EXPECTED_IDS, first.stream().map(Finio.Adapter::id).toList());
        first.clear();
        assertEquals(5, FinioAll.adapters().size());
    }

    @Test
    void registryResolvesEveryAdapterAndIntegratesWithFinioRegistry() {
        Finio.Registry reg = FinioAll.registry();
        for (String id : EXPECTED_IDS) {
            Finio.Adapter found = Finio.findAdapter(reg, id);
            assertNotNull(found);
            assertEquals(id, found.id());
        }
        List<Map<String, Object>> all = FinioRegistry.all(FinioAll.adapters());
        assertEquals(10, all.size());
        Map<String, List<Object>> byClass = FinioRegistry.byAcquisitionClass(all);
        assertEquals(5, byClass.get("OPEN").size());
        assertEquals(3, byClass.get("CONTROLLED").size());
        assertEquals(2, byClass.get("DE_FACTO").size());
    }
}
