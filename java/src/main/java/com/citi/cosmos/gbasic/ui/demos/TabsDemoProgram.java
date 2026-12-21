package com.citi.cosmos.gbasic.ui.demos;

import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

/**
 * Java 17 Swing migration of {@code examples/ui/tabs.bas}.
 *
 * <p>Demonstrates a Preferences dialog ({@code window prefs}) with four tab pages
 * ({@code General}, {@code Appearance} with a {@code cells} grid, {@code Folders}
 * with {@code table places}, and {@code Notes} with {@code memo scratch}), runtime
 * tab properties ({@code count}, {@code index}, {@code movable}), and event handlers
 * ({@code on settings.changed}, {@code on close.pressed}).
 */
public final class TabsDemoProgram {

    static final String NO_DISPLAY_MESSAGE =
            "No display is available, so there is no window to open.\n"
                    + "Set QT_QPA_PLATFORM=offscreen to render without one.\n";

    /**
     * Builds the {@code prefs} window with all four tab pages, the {@code folders}
     * backing data, and both event handlers ({@code on settings.changed} and
     * {@code on close.pressed}), without yet opening the window or setting
     * {@code movable = true} (see {@code examples/ui/tabs.bas:24-79}).
     */
    public GbUiWindow buildWindow(PrintStream out) {
        PrintStream target = out != null ? out : System.out;
        List<Map<String, Object>> folders = defaultFolders();

        GbUiWindow prefs = new GbUiWindow("prefs", "Preferences", 460, 360);
        JPanel rootColumn = prefs.createColumn(10, 8);

        // `on settings.changed` (examples/ui/tabs.bas:68-70)
        JTabbedPane tabs = prefs.addTabs("settings", () ->
                target.print("page is now " + prefs.read("settings", "index") + "\n"));

        // Page 0: tab "General" (examples/ui/tabs.bas:28-31)
        JPanel generalPage = prefs.createColumn(8, 8);
        prefs.addToColumn(generalPage, prefs.createLabelledFieldRow("who", "Your name", ""));
        prefs.addToColumn(generalPage, prefs.addStandaloneCheck("live", "Check for updates", false));
        prefs.addTabPage("settings", "General", generalPage);

        // Page 1: tab "Appearance" with `cells` grid (examples/ui/tabs.bas:33-45)
        JPanel appearancePage = prefs.createColumn(8, 8);
        JPanel cells = prefs.createCells()
                .newRow()
                .text("note", "Sizes apply after a restart", 2)
                .newRow()
                .field("size", "Font size")
                .field("width", "Line width")
                .build();
        prefs.addToColumn(appearancePage, cells);
        prefs.addTabPage("settings", "Appearance", appearancePage);

        // Page 2: tab "Folders" with `table places to show folders` (examples/ui/tabs.bas:47-54)
        JPanel foldersPage = prefs.createColumn(8, 8);
        JScrollPane placesTable = prefs.addTable(
                "places",
                List.of(
                        new GbUiWindow.TableColumnSpec("kind", "Kind"),
                        new GbUiWindow.TableColumnSpec("path", "Where")),
                folders,
                null);
        prefs.addToColumn(foldersPage, placesTable);
        prefs.addTabPage("settings", "Folders", foldersPage);

        // Page 3: tab "Notes" with `memo scratch` (examples/ui/tabs.bas:56-58)
        JPanel notesPage = prefs.createColumn(8, 8);
        prefs.addToColumn(notesPage, prefs.addMemo("scratch", "Anything you like."));
        prefs.addTabPage("settings", "Notes", notesPage);

        prefs.addToColumn(rootColumn, tabs);

        // Bottom action row with stretch and Close button (examples/ui/tabs.bas:61-64)
        JPanel footerRow = prefs.createRow(6);
        prefs.addToRow(footerRow, prefs.createStretch());
        prefs.addToRow(footerRow, prefs.addButton("close", "Close", false));
        prefs.addToColumn(rootColumn, footerRow);

        prefs.setContent(rootColumn);

        // `on close.pressed` (examples/ui/tabs.bas:72-74)
        prefs.onPressed("close", prefs::stop);

        return prefs;
    }

    /**
     * Executes {@code examples/ui/tabs.bas} with {@code args = ["check"]} using real
     * Swing components and returns exact stdout matching the native golden baselines.
     */
    public String executeCheck(boolean canDisplay) {
        if (!canDisplay) {
            return NO_DISPLAY_MESSAGE;
        }
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);

        GbUiWindow prefs = buildWindow(out);
        prefs.open();
        // Runtime container property (examples/ui/tabs.bas:91)
        prefs.set("settings", "movable", true);

        out.print("page count:        " + prefs.read("settings", "count") + "\n");
        out.print("on page:           " + prefs.read("settings", "index") + "\n");
        out.print("movable:           " + prefs.read("settings", "movable") + "\n");
        out.print("a part on page 2:  " + prefs.readText("note") + "\n");
        out.print("a part on page 4:  " + prefs.readText("scratch") + "\n");
        out.print("a cell of page 3:  " + prefs.cell("places", 1, "kind") + "\n");
        prefs.set("settings", "index", 2);
        out.print("after setting:     " + prefs.read("settings", "index") + "\n");
        prefs.stop();

        out.flush();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    /**
     * Builds, configures ({@code movable = true}), and displays the live interactive
     * Swing {@code Preferences} window.
     */
    public GbUiWindow openInteractive(PrintStream out) {
        GbUiWindow prefs = buildWindow(out);
        prefs.showInteractive();
        prefs.set("settings", "movable", true);
        return prefs;
    }

    public static void main(String[] args) {
        boolean checkMode = args != null && Arrays.asList(args).contains("check");
        TabsDemoProgram program = new TabsDemoProgram();
        if (checkMode) {
            System.out.print(program.executeCheck(GbUiRuntime.canDisplay()));
            return;
        }
        if (!GbUiRuntime.canDisplay()) {
            System.out.print(NO_DISPLAY_MESSAGE);
            return;
        }
        SwingUtilities.invokeLater(() -> program.openInteractive(System.out));
    }

    private static List<Map<String, Object>> defaultFolders() {
        Map<String, Object> documents = new LinkedHashMap<>();
        documents.put("kind", "Documents");
        documents.put("path", "~/Documents");

        Map<String, Object> pictures = new LinkedHashMap<>();
        pictures.put("kind", "Pictures");
        pictures.put("path", "~/Pictures");

        return List.of(documents, pictures);
    }
}
