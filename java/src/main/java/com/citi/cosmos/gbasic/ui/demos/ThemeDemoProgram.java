package com.citi.cosmos.gbasic.ui.demos;

import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.PrintStream;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Migrated Java 17 Swing desktop application for {@code examples/ui/theme.bas}
 * (spec: {@code docs/specs/theme.md}).
 *
 * <p>Demonstrates application-level theming via {@link GbUiRuntime#theme(String)} before
 * display detection or window creation, per-widget {@code emphasis: "outline"} isolation,
 * live stylesheet updates while open, and graceful no-display degradation.
 */
public final class ThemeDemoProgram {

    /** Initial stylesheet from {@code examples/ui/theme.bas:55-58}. */
    public static final String INITIAL_SHEET =
            "QWidget { font-size: 11pt; }"
                    + "QGroupBox { font-weight: bold; }"
                    + "QLabel { color: #2e3440; }"
                    + "QLineEdit { background: #eceff4; padding: 3px; }";

    /** Rule appended live while the window is open ({@code examples/ui/theme.bas:83}). */
    public static final String BUTTON_PADDING_RULE = "QPushButton { padding: 6px 14px; }";

    /** Live-updated stylesheet ({@code examples/ui/theme.bas:83}). */
    public static final String UPDATED_SHEET = INITIAL_SHEET + BUTTON_PADDING_RULE;

    /** Exact two-line degradation message ({@code examples/ui/theme.bas:70-71}). */
    public static final String NO_DISPLAY_MESSAGE =
            "No display, so nothing is opened -- but the theme was set and\n"
                    + "read back above, which is the half that needs no display.\n";

    /**
     * Creates a fresh initial subject record {@code it = { one: "", two: "" }}
     * ({@code examples/ui/theme.bas:51}).
     */
    public Map<String, Object> createInitialSubject() {
        Map<String, Object> it = new LinkedHashMap<>();
        it.put("one", "");
        it.put("two", "");
        return it;
    }

    /**
     * Builds the {@code styled} window with all widgets, form bindings, emphasis attributes,
     * and the {@code close.pressed} handler ({@code examples/ui/theme.bas:22-48}).
     */
    public GbUiWindow buildWindow(Map<String, Object> subject) {
        GbUiWindow styled = new GbUiWindow("styled", "Theme", 440, 320);

        JPanel column = styled.createColumn(12, 10);
        styled.addToColumn(column, styled.addText("heading", "Themed by the application"));
        styled.addToColumn(
                column, styled.addText("ordinary", "This label takes the application sheet."));
        styled.addToColumn(
                column, styled.addText("special", "This one stands out.", "outline"));

        JPanel form =
                styled.createForm("it", true, subject)
                        .field("one", "First")
                        .field("two", "Second")
                        .build();
        styled.addToColumn(column, styled.createGroup("Entries", form));

        JPanel row = styled.createRow(6);
        styled.addToRow(row, styled.createStretch());
        styled.addToRow(row, styled.addButton("close", "Close", false));
        styled.addToColumn(column, row);

        styled.setContent(column);
        styled.onPressed("close", styled::stop);
        return styled;
    }

    /**
     * Executes {@code examples/ui/theme.bas} in {@code check} mode and returns exact stdout.
     *
     * @param canDisplay simulates {@code ui.can_display()}
     * @return stdout matching {@code theme.check.out} ({@code true}) or
     *     {@code theme.nodisplay.out} ({@code false})
     */
    public String executeCheck(boolean canDisplay) {
        StringBuilder out = new StringBuilder();
        Map<String, Object> it = createInitialSubject();

        // examples/ui/theme.bas:55-59 — set theme before can_display() or opening any window
        GbUiRuntime.theme(INITIAL_SHEET);

        // examples/ui/theme.bas:61-67 — pre-display check half
        out.append("themed with no window open: ")
                .append(!GbUiRuntime.theme().isEmpty())
                .append('\n');
        out.append("it is the sheet we set:     ")
                .append(INITIAL_SHEET.equals(GbUiRuntime.theme()))
                .append('\n');

        // examples/ui/theme.bas:69-73 — no-display degradation
        if (!canDisplay) {
            out.append(NO_DISPLAY_MESSAGE);
            return out.toString();
        }

        // examples/ui/theme.bas:74 — open window with remembered theme
        GbUiWindow styled = buildWindow(it);
        styled.open();

        // examples/ui/theme.bas:76-86 — post-open checks, emphasis isolation, live update
        out.append("still the same after open:  ")
                .append(INITIAL_SHEET.equals(GbUiRuntime.theme()))
                .append('\n');
        out.append("a plain label's emphasis:   ")
                .append(styled.read("ordinary", "emphasis"))
                .append('\n');
        out.append("the special one's:          ")
                .append(styled.read("special", "emphasis"))
                .append('\n');

        GbUiRuntime.theme(UPDATED_SHEET);
        out.append("changed while open:         ")
                .append(!INITIAL_SHEET.equals(GbUiRuntime.theme()))
                .append('\n');

        styled.stop();
        return out.toString();
    }

    /**
     * Executes non-check mode when no display is available ({@code examples/ui/theme.bas:50-73}
     * with {@code contains(args, "check") == false} and {@code can_display() == false}).
     */
    public String executeNoDisplayInteractive() {
        GbUiRuntime.theme(INITIAL_SHEET);
        return NO_DISPLAY_MESSAGE;
    }

    /**
     * Applies the initial theme and opens the live interactive Swing {@code JFrame}
     * ({@code examples/ui/theme.bas:50-89} interactive path).
     */
    public GbUiWindow openInteractive(PrintStream out) {
        Map<String, Object> it = createInitialSubject();
        GbUiRuntime.theme(INITIAL_SHEET);
        GbUiWindow styled = buildWindow(it);
        styled.showInteractive();
        return styled;
    }

    public static void main(String[] args) {
        ThemeDemoProgram program = new ThemeDemoProgram();
        boolean check = false;
        if (args != null) {
            for (String arg : args) {
                if ("check".equals(arg)) {
                    check = true;
                    break;
                }
            }
        }
        if (check) {
            System.out.print(program.executeCheck(GbUiRuntime.canDisplay()));
            return;
        }
        if (!GbUiRuntime.canDisplay()) {
            System.out.print(program.executeNoDisplayInteractive());
            return;
        }
        SwingUtilities.invokeLater(() -> program.openInteractive(System.out));
    }
}
