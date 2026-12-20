package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbText;

public final class UnicodeCharsTest {
    private UnicodeCharsTest() {}

    public static void main(String[] args) {
        GbPrint.print(GbText.length("café"));
        GbPrint.print(GbText.byteCount("café"));
        GbPrint.print(GbText.left("café", 3));
        GbPrint.print(GbText.right("café", 2));
        GbPrint.print(GbText.mid("café", 3, 1));
        GbPrint.print(GbText.mid("héllo", 1, 3));
        GbPrint.print(GbText.reverse("café"));
        GbPrint.print(GbText.reverse("a😀b"));
        var found = GbText.find("héllo", "llo");
        GbPrint.print(found.isPresent() ? found.getAsInt() : GbPrint.Missing.NOTHING);
        GbPrint.print(GbText.find("héllo", "z").isEmpty());
        GbPrint.print(GbText.mid("café", 0, 2, "XX"));
        GbPrint.print(GbText.mid("héllo", 1));
        GbPrint.print(GbText.mid("café", 4).isEmpty());
        GbPrint.print(GbText.mid("café", 9).isEmpty());
        String escapedEmoji = "\ud83d\ude00";
        GbPrint.print(escapedEmoji);
        GbPrint.print(GbText.length(escapedEmoji));
        GbPrint.print("caf\u00e9".equals("café"));
        GbPrint.print(GbText.length("a" + escapedEmoji + "b"));
    }
}
