package org.gbasic.migration.runtime;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.zone.ZoneRules;
import java.util.List;

public final class GbZones {
    private GbZones() {}

    public record Resolution(String kind, GbDateTime utc, GbDateTime earlier, GbDateTime later) {}

    public static GbDateTime toZone(GbDateTime utc, String name) {
        ZoneId zone = zoneFor(utc, name, "to_zone");
        return new GbDateTime(LocalDateTime.ofInstant(utc.value().toInstant(ZoneOffset.UTC), zone),
                utc.precision(), false);
    }

    public static GbDateTime fromZone(GbDateTime civil, String name) {
        return resolve(civil, zoneFor(civil, name, "from_zone")).utc();
    }

    public static GbDuration zoneOffset(GbDateTime civil, String name) {
        GbDateTime chosen = resolve(civil, zoneFor(civil, name, "zone_offset")).utc();
        return civil.subtract(chosen);
    }

    public static Resolution resolve(GbDateTime civil, String name) {
        return resolve(civil, zoneFor(civil, name, "zone_resolve"));
    }

    private static ZoneId zoneFor(GbDateTime value, String name, String operation) {
        if (value.timeOnly() || value.precision().ordinal() < GbDateTime.Precision.HOUR.ordinal()) {
            throw new IllegalArgumentException(operation + " requires a time of day (hour precision or finer); "
                    + "an all-day value has no instant");
        }
        if ("local".equals(name)) {
            return ZoneId.systemDefault();
        }
        if (!"UTC".equals(name) && !ZoneId.getAvailableZoneIds().contains(name)) {
            throw new IllegalArgumentException("unknown timezone '" + name
                    + "' (expected an IANA name like America/New_York, or UTC)");
        }
        return ZoneId.of(name);
    }

    private static Resolution resolve(GbDateTime civil, ZoneId zone) {
        LocalDateTime local = civil.value();
        ZoneRules rules = zone.getRules();
        List<ZoneOffset> offsets = rules.getValidOffsets(local);
        if (offsets.size() == 1) {
            GbDateTime utc = utc(local.toInstant(offsets.get(0)), civil.precision());
            return new Resolution("unique", utc, utc, utc);
        }
        boolean gap = offsets.isEmpty();
        ZoneOffset first = gap ? rules.getTransition(local).getOffsetBefore() : offsets.get(0);
        ZoneOffset second = gap ? rules.getTransition(local).getOffsetAfter() : offsets.get(1);
        Instant a = local.toInstant(first);
        Instant b = local.toInstant(second);
        GbDateTime earlier = utc(a.isBefore(b) ? a : b, civil.precision());
        GbDateTime later = utc(a.isBefore(b) ? b : a, civil.precision());
        // src/eval.c:4294-4309 chooses the earlier overlap or shifts a gap forward.
        return new Resolution(gap ? "nonexistent" : "ambiguous", gap ? later : earlier, earlier, later);
    }

    private static GbDateTime utc(Instant value, GbDateTime.Precision precision) {
        return new GbDateTime(LocalDateTime.ofInstant(value, ZoneOffset.UTC), precision, false);
    }
}
