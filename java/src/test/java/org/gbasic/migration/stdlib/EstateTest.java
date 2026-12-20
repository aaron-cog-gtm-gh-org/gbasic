package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class EstateTest {
    @Test
    void postgresDdlStartsWithIdempotentSchemaCreation() {
        assertEquals("create schema if not exists trading", Estate.ddl(Estate.spec(), "postgres").get(0));
    }

    @Test
    void v01_declarationTruthAndCatalog() {
        // stdlib/estate.bas:39–307,390–399
        var spec = Estate.spec();
        assertEquals(List.of("trading", "finance", "warehouse", "staging"), spec.get("schemas"));
        var truth = Estate.truth(spec);
        assertEquals(List.of("relationships", "decoys", "null_region", "undiscoverable", "flows",
                "column_lineage", "lineage_origins", "divergences"), List.copyOf(truth.keySet()));
        assertEquals(7, ((List<?>) truth.get("relationships")).size());
        assertEquals(4, ((List<?>) truth.get("decoys")).size());
        assertEquals("staging", truth.get("null_region"));
        assertEquals(spec.get("modules"), truth.get("flows"));
        var lineage = (List<?>) truth.get("column_lineage");
        assertEquals(9, lineage.size());
        assertEquals(Map.of("column", "finance.gl_entry.acct_no", "via", "warehouse.p_post_gl", "from", List.of()),
                lineage.get(8));

        var catalog = Estate.catalog(spec, "test");
        var tables = (Map<?, ?>) catalog.get("tables");
        assertEquals(13, tables.size());
        assertEquals(Map.of("source", "test", "catalog", "", "schema", "warehouse",
                "table", "rpt_volume_net", "column", "", "type", "VIEW"), tables.get("test.warehouse.rpt_volume_net"));
        var columns = (Map<?, ?>) catalog.get("columns");
        assertEquals(Map.of("source", "test", "catalog", "", "schema", "staging",
                "table", "tmp_rebate_2019", "column", "manual_entery", "type_name", "",
                "position", 4, "nullable", true), columns.get("test.staging.tmp_rebate_2019.manual_entery"));
        assertEquals(List.of("test.trading.counterparty.id", "test.trading.contract.id", "test.trading.deal.id",
                "test.trading.ctp.code", "test.finance.gl_account.acct_no", "test.finance.gl_entry.entry_id",
                "test.finance.ar_invoice.inv_no", "test.warehouse.audit_log.id"), catalog.get("primary_keys"));
        assertEquals(List.of(), catalog.get("edges"));
        assertEquals(List.of("trading.counterparty", "trading.contract", "trading.deal", "trading.ctp",
                "finance.gl_account", "finance.gl_entry", "finance.ar_invoice", "warehouse.stg_deal",
                "warehouse.fact_volume", "warehouse.audit_log", "staging.tmp_rebate_2019",
                "warehouse.p_load_stg_deal", "warehouse.p_build_fact", "warehouse.p_post_gl",
                "warehouse.rpt_volume_gross", "warehouse.rpt_volume_net", "warehouse.p_restate_fact",
                "staging.p_dynamic_rebate"), Estate.objects(spec));
    }

    @Test
    void v02_distinctDialectBranches() {
        // stdlib/estate.bas:321–387
        var spec = Estate.spec();
        var pg = Estate.ddl(spec, "postgres");
        var tSql = Estate.ddl(spec, "sqlserver");
        assertEquals(21, pg.size());
        assertEquals(22, tSql.size());
        assertEquals("create schema if not exists trading", pg.get(0));
        assertEquals("if schema_id('trading') is null exec('create schema trading')", tSql.get(0));
        assertEquals(1, pg.stream().filter(s -> s.contains("foreign key")).count());
        assertEquals(1, tSql.stream().filter(s -> s.contains("foreign key")).count());
        assertTrue(pg.get(17).startsWith("create function warehouse.p_post_gl() returns void as $x$ "));
        assertTrue(pg.get(17).contains("f.deal_id + 100000, '4000', 'DEAL-' || cast(f.deal_id as varchar(20))"));
        assertTrue(tSql.get(17).startsWith("create procedure warehouse.p_post_gl as "));
        assertTrue(tSql.get(17).contains("f.deal_id + 100000, '4000', 'DEAL-' + cast(f.deal_id as varchar(20))"));
        assertTrue(pg.stream().noneMatch(s -> s.contains("p_dynamic_rebate")));
        assertTrue(tSql.get(21).contains("select * from ' + @src"));
        var failure = assertThrows(IllegalArgumentException.class, () -> Estate.ddl(spec, "sqlite"));
        assertEquals("estate: ddl supports \"postgres\" and \"sqlserver\"; "
                + "SQLite has no stored procedures and MariaDB has no schemas, so neither can carry this estate",
                failure.getMessage());
    }

    @Test
    void v03_sourceDerivedCustomDeclarationGolden() throws IOException {
        // stdlib/estate.bas:278–307,321–399
        Map<String, Object> fixture = Map.of(
                "schemas", List.of("demo"),
                "tables", List.of(Map.of("schema", "demo", "name", "parent", "columns", List.of("  id integer PRIMARY KEY")),
                        Map.of("schema", "demo", "name", "child", "columns", List.of("parent_id integer"))),
                "relationships", List.of(Map.of("from", "demo.child.parent_id", "to", "demo.parent.id", "enforced", true),
                        Map.of("from", "demo.parent.id", "to", "demo.child.parent_id", "enforced", false)),
                "modules", List.of(Map.of("schema", "demo", "name", "display", "kind", "view",
                                "columns", List.of("value varchar(10)"), "body", "select 'a' || 'b' as value"),
                        Map.of("schema", "demo", "name", "off", "kind", "procedure",
                                "dialects", List.of(), "body", "select 1")));
        Path golden = Path.of(System.getProperty("gbasic.repo.root"), "java/src/test/resources/estate-custom.out");
        GoldenTestSupport.assertStdoutAgainst(golden, args -> {
            Estate.ddl(fixture, "sqlserver").forEach(GbPrint::print);
            GbPrint.print(Estate.objects(fixture));
            GbPrint.print(Estate.catalog(fixture, "s").get("primary_keys"));
        });
    }
}
