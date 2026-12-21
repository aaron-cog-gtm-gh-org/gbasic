package com.citi.cosmos.gbasic.ui.runtime;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.Border;
import javax.swing.border.TitledBorder;

/**
 * Application-level UI runtime state mirroring gBASIC's `ui.*` module functions:
 * display detection, global stylesheet (`ui.theme`), and value type naming.
 */
public final class GbUiRuntime {
    private static volatile String currentTheme = "";
    private static final List<GbUiWindow> OPEN_WINDOWS = new CopyOnWriteArrayList<>();

    private GbUiRuntime() {
    }

    public static boolean canDisplay() {
        return !GraphicsEnvironment.isHeadless();
    }

    public static String theme() {
        return currentTheme;
    }

    public static void theme(String sheet) {
        currentTheme = sheet == null ? "" : sheet;
        for (GbUiWindow win : OPEN_WINDOWS) {
            applyThemeToTree(win.rootPanel(), currentTheme);
        }
    }

    public static void resetTheme() {
        currentTheme = "";
    }

    static void registerWindow(GbUiWindow window) {
        OPEN_WINDOWS.add(window);
        if (!currentTheme.isEmpty()) {
            applyThemeToTree(window.rootPanel(), currentTheme);
        }
    }

    static void unregisterWindow(GbUiWindow window) {
        OPEN_WINDOWS.remove(window);
    }

    public static String typeOf(Object value) {
        if (value == null) return "unknown";
        if (value instanceof GbMoney) return "money";
        if (value instanceof Boolean) return "boolean";
        if (value instanceof String) return "string";
        if (value instanceof Number) return "number";
        return value.getClass().getSimpleName().toLowerCase();
    }

    public static String formatValue(Object value) {
        if (value == null) return "";
        if (value instanceof GbMoney m) return m.format();
        if (value instanceof Boolean b) return b ? "true" : "false";
        return String.valueOf(value);
    }

    /**
     * Parses basic Qt QSS rules (font-size, font-weight, color, background, padding)
     * and applies them to matching Swing components in the container tree.
     */
    public static void applyThemeToTree(Container root, String sheet) {
        if (root == null || sheet == null || sheet.isEmpty()) {
            return;
        }
        Float widgetFontPt = extractPt(sheet, "QWidget\\s*\\{[^}]*font-size\\s*:\\s*(\\d+(?:\\.\\d+)?)pt");
        boolean groupBold = Pattern.compile("QGroupBox\\s*\\{[^}]*font-weight\\s*:\\s*bold", Pattern.CASE_INSENSITIVE)
                .matcher(sheet).find();
        Color labelColor = extractColor(sheet, "QLabel\\s*\\{[^}]*color\\s*:\\s*(#[0-9a-fA-F]{6})");
        Color fieldBg = extractColor(sheet, "QLineEdit\\s*\\{[^}]*background\\s*:\\s*(#[0-9a-fA-F]{6})");
        Integer fieldPad = extractPx(sheet, "QLineEdit\\s*\\{[^}]*padding\\s*:\\s*(\\d+)px");
        int[] buttonPad = extractTwoPx(sheet, "QPushButton\\s*\\{[^}]*padding\\s*:\\s*(\\d+)px\\s+(\\d+)px");

        applyRecursive(root, widgetFontPt, groupBold, labelColor, fieldBg, fieldPad, buttonPad);
        root.revalidate();
        root.repaint();
    }

    private static void applyRecursive(
            Component comp,
            Float widgetFontPt,
            boolean groupBold,
            Color labelColor,
            Color fieldBg,
            Integer fieldPad,
            int[] buttonPad) {
        if (widgetFontPt != null && comp.getFont() != null) {
            comp.setFont(comp.getFont().deriveFont(widgetFontPt * 1.25f));
        }
        if (comp instanceof JPanel panel && groupBold) {
            TitledBorder tb = extractTitledBorder(panel.getBorder());
            if (tb != null) {
                Font base = tb.getTitleFont() != null ? tb.getTitleFont() : panel.getFont();
                if (base != null) {
                    tb.setTitleFont(base.deriveFont(Font.BOLD));
                }
            }
        }
        if (comp instanceof JLabel lbl && labelColor != null) {
            Object emphasis = lbl.getClientProperty("gb_emphasis");
            if (!"outline".equals(emphasis) && !"strong".equals(emphasis)) {
                lbl.setForeground(labelColor);
            }
        }
        if (comp instanceof JTextField tf) {
            if (fieldBg != null) {
                tf.setBackground(fieldBg);
            }
            if (fieldPad != null) {
                Border outer = BorderFactory.createLineBorder(new Color(0xD8DEE9), 1);
                Border inner = BorderFactory.createEmptyBorder(fieldPad, fieldPad + 2, fieldPad, fieldPad + 2);
                tf.setBorder(BorderFactory.createCompoundBorder(outer, inner));
            }
        }
        if (comp instanceof JButton btn && buttonPad != null) {
            btn.setMargin(new java.awt.Insets(buttonPad[0], buttonPad[1], buttonPad[0], buttonPad[1]));
        }
        if (comp instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyRecursive(child, widgetFontPt, groupBold, labelColor, fieldBg, fieldPad, buttonPad);
            }
        }
    }

    private static TitledBorder extractTitledBorder(Border border) {
        if (border instanceof TitledBorder tb) {
            return tb;
        }
        if (border instanceof javax.swing.border.CompoundBorder cb) {
            TitledBorder outer = extractTitledBorder(cb.getOutsideBorder());
            return outer != null ? outer : extractTitledBorder(cb.getInsideBorder());
        }
        return null;
    }

    private static Float extractPt(String sheet, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(sheet);
        return m.find() ? Float.parseFloat(m.group(1)) : null;
    }

    private static Integer extractPx(String sheet, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(sheet);
        return m.find() ? Integer.parseInt(m.group(1)) : null;
    }

    private static int[] extractTwoPx(String sheet, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(sheet);
        return m.find() ? new int[] { Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)) } : null;
    }

    private static Color extractColor(String sheet, String regex) {
        Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(sheet);
        return m.find() ? Color.decode(m.group(1)) : null;
    }
}
