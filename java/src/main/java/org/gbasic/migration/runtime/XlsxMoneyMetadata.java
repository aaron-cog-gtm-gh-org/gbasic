package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import org.w3c.dom.Element;

final class XlsxMoneyMetadata {
    private static final String namespace = "urn:gbasic:xlsx:formula-value:1";
    private static final String compatibility = "http://schemas.openxmlformats.org/markup-compatibility/2006";
    private static final String xmlns = "http://www.w3.org/2000/xmlns/";

    private XlsxMoneyMetadata() {}

    static String attributes(boolean money, boolean exactDecimal) {
        if (!money && !exactDecimal) return "";
        return " xmlns:gbm=\"" + namespace + "\" xmlns:mc=\"" + compatibility + "\" mc:Ignorable=\"gbm\""
                + (money ? " gbm:money=\"1\"" : "") + (exactDecimal ? " gbm:decimal=\"1\"" : "");
    }

    static boolean isExactDecimal(Object value) {
        return value instanceof BigDecimal || value instanceof GbNumber number && number.kind() == GbNumber.Kind.DECIMAL;
    }

    static boolean hasMoney(Element cell) {
        return "1".equals(cell.getAttributeNS(namespace, "money"));
    }

    static boolean hasExactDecimal(Element cell) {
        return "1".equals(cell.getAttributeNS(namespace, "decimal"));
    }

    static void write(Element cell, boolean money, boolean exactDecimal) {
        if (money || exactDecimal) {
            cell.setAttributeNS(xmlns, "xmlns:gbm", namespace);
            cell.setAttributeNS(xmlns, "xmlns:mc", compatibility);
            String ignorable = cell.getAttributeNS(compatibility, "Ignorable");
            if (!java.util.Arrays.asList(ignorable.split("\\s+")).contains("gbm")) {
                cell.setAttributeNS(compatibility, "mc:Ignorable", (ignorable + " gbm").strip());
            }
        }
        if (money) cell.setAttributeNS(namespace, "gbm:money", "1");
        else cell.removeAttributeNS(namespace, "money");
        if (exactDecimal) cell.setAttributeNS(namespace, "gbm:decimal", "1");
        else cell.removeAttributeNS(namespace, "decimal");
    }
}
