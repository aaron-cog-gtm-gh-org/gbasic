package org.gbasic.migration.examples.libs;

import org.gbasic.migration.runtime.GbStrings;

public final class Text {
    private Text() {}

    public static String shout(Object value) {
        return GbStrings.upper(value);
    }

    public static byte[] shoutUtf8(byte[] value) {
        return GbStrings.upperUtf8(value);
    }
}
