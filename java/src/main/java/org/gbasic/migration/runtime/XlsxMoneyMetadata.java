package org.gbasic.migration.runtime;

import org.w3c.dom.Element;

final class XlsxMoneyMetadata {
    private static final String namespace = "urn:gbasic:xlsx:formula-value:1";
    private static final String compatibility = "http://schemas.openxmlformats.org/markup-compatibility/2006";
    private static final String xmlns = "http://www.w3.org/2000/xmlns/";

    static final String attributes = " xmlns:gbm=\"" + namespace + "\" xmlns:mc=\"" + compatibility
            + "\" mc:Ignorable=\"gbm\" gbm:money=\"1\"";

    private XlsxMoneyMetadata() {}

    static boolean hasMoney(Element cell) {
        return "1".equals(cell.getAttributeNS(namespace, "money"));
    }

    static void write(Element cell, boolean money) {
        if (money) {
            cell.setAttributeNS(xmlns, "xmlns:gbm", namespace);
            cell.setAttributeNS(xmlns, "xmlns:mc", compatibility);
            String ignorable = cell.getAttributeNS(compatibility, "Ignorable");
            if (!java.util.Arrays.asList(ignorable.split("\\s+")).contains("gbm")) {
                cell.setAttributeNS(compatibility, "mc:Ignorable", (ignorable + " gbm").strip());
            }
            cell.setAttributeNS(namespace, "gbm:money", "1");
        } else {
            cell.removeAttributeNS(namespace, "money");
        }
    }
}
