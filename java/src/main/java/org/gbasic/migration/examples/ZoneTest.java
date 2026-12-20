package org.gbasic.migration.examples;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbZones;

public final class ZoneTest {
    private static final String NEW_YORK = "America/New_York";
    private static final String CHICAGO = "America/Chicago";

    private ZoneTest() {}

    static int check(String label, Object got, Object want) {
        String actual = GbPrint.format(got);
        String expected = GbPrint.format(want);
        if (actual.equals(expected)) {
            GbPrint.print("ok " + label);
        } else {
            GbPrint.print("MISMATCH " + label + ": got " + actual + " want " + expected);
        }
        return 0;
    }

    public static void main(String[] args) {
        GbDateTime summer = GbDateTime.parseCivil("2026-08-17 12:00:00");
        GbDateTime winter = GbDateTime.parseCivil("2026-01-15 12:00:00");
        check("NY in summer (EDT -4) ", GbZones.toZone(summer, NEW_YORK), "2026-08-17 08:00:00");
        check("NY in winter (EST -5) ", GbZones.toZone(winter, NEW_YORK), "2026-01-15 07:00:00");
        check("Berlin summer (+2)    ", GbZones.toZone(summer, "Europe/Berlin"), "2026-08-17 14:00:00");
        check("Kolkata (+5:30)       ", GbZones.toZone(summer, "Asia/Kolkata"), "2026-08-17 17:30:00");
        check("UTC is identity       ", GbZones.toZone(summer, "UTC"), "2026-08-17 12:00:00");

        GbDateTime ny = GbDateTime.parseCivil("2026-08-17 08:00:00");
        check("NY local -> UTC       ", GbZones.fromZone(ny, NEW_YORK), "2026-08-17 12:00:00");
        check("round trip            ", GbZones.toZone(GbZones.fromZone(ny, NEW_YORK), NEW_YORK), ny);

        check("NY offset in August   ", GbZones.zoneOffset(summer, NEW_YORK), "-4 hours");
        check("NY offset in January  ", GbZones.zoneOffset(winter, NEW_YORK), "-5 hours");
        check("Kolkata half-hour zone", GbZones.zoneOffset(summer, "Asia/Kolkata"), "5 hours 30 minutes");

        GbDateTime october = GbDateTime.parseCivil("2026-10-15 14:00:00");
        GbDateTime november = GbDateTime.parseCivil("2026-11-19 14:00:00");
        check("Oct meeting (CDT -5)  ", GbZones.fromZone(october, CHICAGO), "2026-10-15 19:00:00");
        check("Nov meeting (CST -6)  ", GbZones.fromZone(november, CHICAGO), "2026-11-19 20:00:00");

        GbDateTime gap = GbDateTime.parseCivil("2026-03-08 02:30:00");
        GbZones.Resolution r = GbZones.resolve(gap, NEW_YORK);
        check("gap is nonexistent    ", r.kind(), "nonexistent");
        check("gap shifts FORWARD    ", GbZones.toZone(GbZones.fromZone(gap, NEW_YORK), NEW_YORK),
                "2026-03-08 03:30:00");

        GbDateTime twice = GbDateTime.parseCivil("2026-11-01 01:30:00");
        GbZones.Resolution r2 = GbZones.resolve(twice, NEW_YORK);
        check("repeat is ambiguous   ", r2.kind(), "ambiguous");
        check("earlier instant       ", r2.earlier(), "2026-11-01 05:30:00");
        check("later instant         ", r2.later(), "2026-11-01 06:30:00");
        check("default = earlier     ", GbZones.fromZone(twice, NEW_YORK), "2026-11-01 05:30:00");

        GbZones.Resolution r3 = GbZones.resolve(ny, NEW_YORK);
        check("normal time is unique ", r3.kind(), "unique");
        check("resolve = from_zone   ", r3.utc(), GbZones.fromZone(ny, NEW_YORK));

        GbDateTime minute = GbDateTime.parseCivil("2026-08-17 08:00");
        check("minute in, minute out ", GbZones.fromZone(minute, NEW_YORK), "2026-08-17 12:00");
    }
}
