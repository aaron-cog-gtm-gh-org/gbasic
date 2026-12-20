package org.gbasic.migration.stdlib;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class Estate {
    private Estate() {}

    public static Map<String, Object> spec() {
        return record(
            "schemas", List.of("trading", "finance", "warehouse", "staging"),
            "tables", List.of(
                record(
                    "schema", "trading",
                    "name", "counterparty",
                    "columns", List.of(
                        "id integer primary key",
                        "counterparty_name varchar(60)",
                        "enron_entity varchar(40)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "trading",
                    "name", "contract",
                    "columns", List.of(
                        "id integer primary key",
                        "counterparty_id integer",
                        "contract_date date",
                        "contract_price decimal(19,4)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "trading",
                    "name", "deal",
                    "columns", List.of(
                        "id integer primary key",
                        "contract_id integer",
                        "effective_date date",
                        "gross_vol_mmbtu decimal(19,4)",
                        "pvr_pct decimal(9,4)",
                        "ctp_code varchar(10)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "trading",
                    "name", "ctp",
                    "columns", List.of("code varchar(10) primary key", "ctp_name varchar(60)", "is_active integer")
                ),
                record(
                    "schema", "finance",
                    "name", "gl_account",
                    "columns", List.of("acct_no varchar(12) primary key", "description varchar(60)")
                ),
                record(
                    "schema", "finance",
                    "name", "gl_entry",
                    "columns", List.of(
                        "entry_id integer primary key",
                        "acct_no varchar(12)",
                        "reference varchar(40)",
                        "amount decimal(19,4)",
                        "posted integer"
                    )
                ),
                record(
                    "schema", "finance",
                    "name", "ar_invoice",
                    "columns", List.of(
                        "inv_no integer primary key",
                        "cust_id integer",
                        "inv_date date",
                        "amount decimal(19,4)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "warehouse",
                    "name", "stg_deal",
                    "columns", List.of(
                        "id integer",
                        "contract_id integer",
                        "effective_date date",
                        "gross_vol_mmbtu decimal(19,4)",
                        "pvr_pct decimal(9,4)",
                        "ctp_code varchar(10)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "warehouse",
                    "name", "fact_volume",
                    "columns", List.of(
                        "deal_id integer",
                        "effective_date date",
                        "gross_vol_mmbtu decimal(19,4)",
                        "avail_after_pvr decimal(19,4)",
                        "status varchar(10)"
                    )
                ),
                record(
                    "schema", "warehouse",
                    "name", "audit_log",
                    "columns", List.of("id integer primary key", "table_name varchar(60)", "row_id integer", "changed_at date")
                ),
                record(
                    "schema", "staging",
                    "name", "tmp_rebate_2019",
                    "columns", List.of(
                        "col_a varchar(40)",
                        "col_b varchar(40)",
                        "col_c decimal(19,4)",
                        "manual_entery varchar(40)"
                    )
                )
            ),
            "relationships", List.of(
                record(
                    "from", "trading.contract.counterparty_id",
                    "to", "trading.counterparty.id",
                    "enforced", true,
                    "kind", "enforced"
                ),
                record(
                    "from", "trading.deal.contract_id",
                    "to", "trading.contract.id",
                    "enforced", false,
                    "kind", "real_undeclared"
                ),
                record(
                    "from", "trading.deal.ctp_code",
                    "to", "trading.ctp.code",
                    "enforced", false,
                    "kind", "real_undeclared"
                ),
                record(
                    "from", "warehouse.fact_volume.deal_id",
                    "to", "trading.deal.id",
                    "enforced", false,
                    "kind", "real_indirect"
                ),
                record(
                    "from", "finance.ar_invoice.cust_id",
                    "to", "trading.counterparty.id",
                    "enforced", false,
                    "kind", "real_undeclared"
                ),
                record(
                    "from", "finance.gl_entry.reference",
                    "to", "trading.deal.id",
                    "enforced", false,
                    "kind", "real_non_equality",
                    "note", "reference = 'DEAL-' || deal.id"
                ),
                record(
                    "from", "finance.gl_entry.acct_no",
                    "to", "finance.gl_account.acct_no",
                    "enforced", false,
                    "kind", "real_undeclared"
                )
            ),
            "decoys", List.of(
                record(
                    "from", "warehouse.audit_log.row_id",
                    "to", "trading.deal.id",
                    "why", "R7: row_id overlaps every table's ids and references none"
                ),
                record(
                    "from", "warehouse.audit_log.row_id",
                    "to", "trading.counterparty.id",
                    "why", "R7: the same, against a different table"
                ),
                record(
                    "from", "trading.deal.status",
                    "to", "finance.ar_invoice.status",
                    "why", "R8: four unrelated status columns share a name and a vocabulary"
                ),
                record(
                    "from", "trading.contract.status",
                    "to", "warehouse.fact_volume.status",
                    "why", "R8: the same"
                )
            ),
            "null_region", "staging",
            "undiscoverable", List.of(
                record(
                    "fact", "staging.tmp_rebate_2019 is load-bearing: a nightly job reads it and month-end breaks without it",
                    "why", "R21: it lives in a job schedule, not in the schema"
                )
            ),
            "modules", List.of(
                record(
                    "schema", "warehouse",
                    "name", "p_load_stg_deal",
                    "kind", "procedure",
                    "body", "truncate table warehouse.stg_deal; insert into warehouse.stg_deal (id, contract_id, effective_date, gross_vol_mmbtu, pvr_pct, ctp_code, status) select d.id, d.contract_id, d.effective_date, d.gross_vol_mmbtu, d.pvr_pct, d.ctp_code, d.status from trading.deal d join trading.contract c on c.id = d.contract_id",
                    "reads", List.of("trading.deal", "trading.contract"),
                    "writes", List.of("warehouse.stg_deal")
                ),
                record(
                    "schema", "warehouse",
                    "name", "p_build_fact",
                    "kind", "procedure",
                    "body", "insert into warehouse.fact_volume (deal_id, effective_date, gross_vol_mmbtu, avail_after_pvr, status) select s.id, s.effective_date, s.gross_vol_mmbtu, s.gross_vol_mmbtu * (1 - s.pvr_pct), s.status from warehouse.stg_deal s join trading.ctp k on k.code = s.ctp_code where k.is_active = 1",
                    "reads", List.of("warehouse.stg_deal", "trading.ctp"),
                    "writes", List.of("warehouse.fact_volume")
                ),
                record(
                    "schema", "warehouse",
                    "name", "p_post_gl",
                    "kind", "procedure",
                    "body", "insert into finance.gl_entry (entry_id, acct_no, reference, amount, posted) select f.deal_id + 100000, '4000', 'DEAL-' || cast(f.deal_id as varchar(20)), f.avail_after_pvr, 0 from warehouse.fact_volume f",
                    "reads", List.of("warehouse.fact_volume"),
                    "writes", List.of("finance.gl_entry")
                ),
                record(
                    "schema", "warehouse",
                    "name", "rpt_volume_gross",
                    "kind", "view",
                    "body", "select effective_date, sum(gross_vol_mmbtu) as total_volume from warehouse.fact_volume group by effective_date",
                    "columns", List.of("effective_date date", "total_volume decimal(19,4)"),
                    "reads", List.of("warehouse.fact_volume"),
                    "writes", List.of()
                ),
                record(
                    "schema", "warehouse",
                    "name", "rpt_volume_net",
                    "kind", "view",
                    "body", "select effective_date, sum(avail_after_pvr) as total_volume from warehouse.fact_volume where status = 'ACTIVE' group by effective_date",
                    "columns", List.of("effective_date date", "total_volume decimal(19,4)"),
                    "reads", List.of("warehouse.fact_volume"),
                    "writes", List.of()
                ),
                record(
                    "schema", "warehouse",
                    "name", "p_restate_fact",
                    "kind", "procedure",
                    "body", "update warehouse.fact_volume set avail_after_pvr = gross_vol_mmbtu * 0.97 where status = 'ACTIVE'",
                    "reads", List.of("warehouse.fact_volume"),
                    "writes", List.of("warehouse.fact_volume")
                ),
                record(
                    "schema", "staging",
                    "name", "p_dynamic_rebate",
                    "kind", "procedure",
                    "body", "declare @src varchar(60); set @src = 'trading.deal'; exec ('insert into staging.tmp_rebate_2019 select * from ' || @src)",
                    "reads", List.of(),
                    "writes", List.of(),
                    "gap", true,
                    "dialects", List.of("sqlserver")
                )
            ),
            "column_lineage", List.of(
                record(
                    "column", "warehouse.rpt_volume_net.total_volume",
                    "via", "warehouse.rpt_volume_net",
                    "from", List.of("warehouse.fact_volume.avail_after_pvr")
                ),
                record(
                    "column", "warehouse.rpt_volume_gross.total_volume",
                    "via", "warehouse.rpt_volume_gross",
                    "from", List.of("warehouse.fact_volume.gross_vol_mmbtu")
                ),
                record(
                    "column", "warehouse.fact_volume.avail_after_pvr",
                    "via", "warehouse.p_build_fact",
                    "from", List.of("warehouse.stg_deal.gross_vol_mmbtu", "warehouse.stg_deal.pvr_pct")
                ),
                record(
                    "column", "warehouse.fact_volume.avail_after_pvr",
                    "via", "warehouse.p_restate_fact",
                    "from", List.of("warehouse.fact_volume.gross_vol_mmbtu")
                ),
                record(
                    "column", "warehouse.fact_volume.gross_vol_mmbtu",
                    "via", "warehouse.p_build_fact",
                    "from", List.of("warehouse.stg_deal.gross_vol_mmbtu")
                ),
                record(
                    "column", "warehouse.stg_deal.gross_vol_mmbtu",
                    "via", "warehouse.p_load_stg_deal",
                    "from", List.of("trading.deal.gross_vol_mmbtu")
                ),
                record(
                    "column", "warehouse.stg_deal.pvr_pct",
                    "via", "warehouse.p_load_stg_deal",
                    "from", List.of("trading.deal.pvr_pct")
                ),
                record(
                    "column", "finance.gl_entry.amount",
                    "via", "warehouse.p_post_gl",
                    "from", List.of("warehouse.fact_volume.avail_after_pvr")
                ),
                record("column", "finance.gl_entry.acct_no", "via", "warehouse.p_post_gl", "from", List.of())
            ),
            "lineage_origins", List.of("trading.deal.gross_vol_mmbtu", "trading.deal.pvr_pct"),
            "divergences", List.of(
                record(
                    "a", "warehouse.rpt_volume_gross.total_volume",
                    "b", "warehouse.rpt_volume_net.total_volume",
                    "share", "warehouse.fact_volume",
                    "because", "rpt_volume_net filters status = 'ACTIVE' and sums avail_after_pvr; rpt_volume_gross sums gross_vol_mmbtu over every row"
                )
            )
        );
    }

    public static Map<String, Object> truth(Map<String, Object> sp) {
        return record("relationships", sp.get("relationships"), "decoys", sp.get("decoys"),
                "null_region", sp.get("null_region"), "undiscoverable", sp.get("undiscoverable"),
                "flows", sp.get("modules"), "column_lineage", sp.get("column_lineage"),
                "lineage_origins", sp.get("lineage_origins"), "divergences", sp.get("divergences"));
    }

    public static Map<String, Object> catalog(Map<String, Object> sp, String source) {
        Map<String, Object> tables = new LinkedHashMap<>();
        Map<String, Object> columns = new LinkedHashMap<>();
        List<String> keys = new ArrayList<>();
        for (Map<String, Object> t : rows(sp, "tables")) {
            catalogObject(source, t, "TABLE", tables, columns, keys);
        }
        for (Map<String, Object> m : rows(sp, "modules")) {
            if (m.containsKey("columns")) {
                catalogObject(source, m, "VIEW", tables, columns, keys);
            }
        }
        return record("source", source, "tables", Collections.unmodifiableMap(tables),
                "columns", Collections.unmodifiableMap(columns), "primary_keys", List.copyOf(keys), "edges", List.of());
    }

    private static void catalogObject(String source, Map<String, Object> row, String type,
                                      Map<String, Object> tables, Map<String, Object> columns, List<String> keys) {
        String id = source + "." + qualified(row);
        tables.put(id, record("source", source, "catalog", "", "schema", row.get("schema"),
                "table", row.get("name"), "column", "", "type", type));
        int pos = 1;
        for (String cdef : strings(row, "columns")) {
            String name = cdef.strip().split(" ", -1)[0];
            String columnId = id + "." + name;
            columns.put(columnId, record("source", source, "catalog", "", "schema", row.get("schema"),
                    "table", row.get("name"), "column", name, "type_name", "", "position", pos++, "nullable", true));
            if (cdef.toLowerCase(Locale.ROOT).contains("primary key")) {
                keys.add(columnId);
            }
        }
    }

    public static List<String> ddl(Map<String, Object> sp, String dialect) {
        boolean sqlServer = "sqlserver".equals(dialect);
        if (!sqlServer && !"postgres".equals(dialect)) {
            throw new IllegalArgumentException("estate: ddl supports \"postgres\" and \"sqlserver\"; "
                    + "SQLite has no stored procedures and MariaDB has no schemas, so neither can carry this estate");
        }
        List<String> out = new ArrayList<>();
        for (String schema : strings(sp, "schemas")) {
            out.add(sqlServer ? "if schema_id('" + schema + "') is null exec('create schema " + schema + "')"
                    : "create schema if not exists " + schema);
        }
        for (Map<String, Object> table : rows(sp, "tables")) {
            List<String> cols = new ArrayList<>(strings(table, "columns"));
            for (Map<String, Object> rel : rows(sp, "relationships")) {
                if (Boolean.TRUE.equals(rel.get("enforced"))) {
                    String[] from = ((String) rel.get("from")).split("\\.", -1);
                    if (from[0].equals(table.get("schema")) && from[1].equals(table.get("name"))) {
                        String[] to = ((String) rel.get("to")).split("\\.", -1);
                        cols.add("foreign key (" + from[2] + ") references " + to[0] + "." + to[1] + "(" + to[2] + ")");
                    }
                }
            }
            out.add("create table " + qualified(table) + " (" + String.join(", ", cols) + ")");
        }
        for (Map<String, Object> m : rows(sp, "modules")) {
            if (m.containsKey("dialects") && !strings(m, "dialects").contains(dialect)) {
                continue;
            }
            String body = (String) m.get("body");
            if (sqlServer) {
                body = body.replace(" || ", " + ");
            }
            String name = qualified(m);
            if ("view".equals(m.get("kind"))) {
                out.add("create view " + name + " as " + body);
            } else if (sqlServer) {
                out.add("create procedure " + name + " as " + body);
            } else {
                out.add("create function " + name + "() returns void as $x$ " + body + "; $x$ language sql");
            }
        }
        return List.copyOf(out);
    }

    public static List<String> objects(Map<String, Object> sp) {
        List<String> out = new ArrayList<>();
        for (Map<String, Object> table : rows(sp, "tables")) {
            out.add(qualified(table));
        }
        for (Map<String, Object> module : rows(sp, "modules")) {
            out.add(qualified(module));
        }
        return List.copyOf(out);
    }

    private static String qualified(Map<String, Object> row) {
        return row.get("schema") + "." + row.get("name");
    }

    @SuppressWarnings("unchecked")
    private static List<String> strings(Map<String, Object> row, String key) {
        return (List<String>) row.get(key);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> rows(Map<String, Object> row, String key) {
        return (List<Map<String, Object>>) row.get(key);
    }

    private static Map<String, Object> record(Object... fields) {
        Map<String, Object> row = new LinkedHashMap<>();
        for (int i = 0; i < fields.length; i += 2) {
            row.put((String) fields[i], fields[i + 1]);
        }
        return Collections.unmodifiableMap(row);
    }
}
