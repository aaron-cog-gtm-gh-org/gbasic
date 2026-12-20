package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRecord;
import org.gbasic.migration.runtime.GbRecord.Field;

public final class PbiPolicyParseTest {
    private PbiPolicyParseTest() {}

    static GbRecord account() {
        // examples/pbi_policy_parse_test.bas:4-11: no derivation; use each colon value.
        return GbRecord.of(new Field("owner", "Ada"), new Field("bank", "First Bank"),
                new Field("balance", 100L), new Field("score", 99L), new Field("scratch", "temp"),
                new Field("plain", 42L));
    }

    public static void main(String[] args) {
        GbRecord account = account();
        GbPrint.print(account.get("owner"));
        GbPrint.print(account.get("bank"));
        GbPrint.print(account.get("balance"));
        GbPrint.print(account.get("score"));
        GbPrint.print(account.get("scratch"));
        GbPrint.print(account.get("plain"));
        GbPrint.print(account.keys().size());
    }
}
