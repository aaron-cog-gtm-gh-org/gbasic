package com.citi.cosmos.gbasic.ui.demos;

import com.citi.cosmos.gbasic.ui.runtime.GbCellPosition;
import com.citi.cosmos.gbasic.ui.runtime.GbUiException;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Migrated Java 17 Swing program for {@code examples/ui/layout.bas}.
 * Demonstrates the four gBASIC layout containers ({@code column}, {@code row} with
 * {@code stretch()}, {@code form to show}, and {@code cells} grid with {@code across:})
 * and the {@code ui.at} refusal on non-grid widgets.
 */
public final class LayoutDemoProgram {

    static final String NO_DISPLAY_OUTPUT =
            "No display is available, so there is no window to open.\n"
                    + "Set QT_QPA_PLATFORM=offscreen to render without one.\n";

    /**
     * Constructs the {@code shapes} window with all four containers and the {@code Close} handler
     * ({@code examples/ui/layout.bas:24-79}).
     */
    public GbUiWindow buildWindow() {
        Map<String, Object> nothingInParticular = Map.of();

        GbUiWindow shapes = new GbUiWindow("shapes", "Layout", 520, 460);
        JPanel root = shapes.createColumn(10, 10);

        shapes.addToColumn(root, shapes.addText("heading", "Four containers, and what each is for"));

        // Horizontal box row with stretches (examples/ui/layout.bas:32-40)
        JPanel boxRow = shapes.createRow(6);
        shapes.addToRow(boxRow, shapes.addButton("left", "Left", false));
        shapes.addToRow(boxRow, shapes.createStretch());
        shapes.addToRow(boxRow, shapes.addButton("middle", "Middle", false));
        shapes.addToRow(boxRow, shapes.createStretch());
        shapes.addToRow(boxRow, shapes.addButton("right", "Right", false));
        shapes.addToColumn(root, shapes.createGroup("row: packed left to right", boxRow));

        // Read-only form bound to empty subject (examples/ui/layout.bas:44-50, 82)
        JPanel form = shapes.createForm("nothing_in_particular", false, nothingInParticular)
                .field("one", "First")
                .field("two", "Second and longer")
                .check("three", "A box")
                .build();
        shapes.addToColumn(root, shapes.createGroup("form: a label beside each part", form));

        // Aligned cells grid with 2-column span and 2-cell labelled fields (examples/ui/layout.bas:54-68)
        JPanel cells = shapes.createCells()
                .newRow()
                .text("title", "Spanning two columns", 2)
                .newRow()
                .field("a", "A")
                .field("b", "B")
                .newRow()
                .field("c", "C")
                .field("d", "D")
                .build();
        shapes.addToColumn(root, shapes.createGroup("cells: columns that line up, and spans", cells));

        // Bottom action row with leading stretch (examples/ui/layout.bas:70-73)
        JPanel bottomRow = shapes.createRow(6);
        shapes.addToRow(bottomRow, shapes.createStretch());
        shapes.addToRow(bottomRow, shapes.addButton("close", "Close", false));
        shapes.addToColumn(root, bottomRow);

        shapes.setContent(root);

        // Close button handler (examples/ui/layout.bas:76-78)
        shapes.onPressed("close", shapes::stop);

        return shapes;
    }

    /**
     * Executes the automated {@code check} path ({@code examples/ui/layout.bas:81-120}),
     * returning stdout matching {@code layout.check.out} or {@code layout.nodisplay.out}.
     */
    public String executeCheck(boolean canDisplay) {
        if (!canDisplay) {
            return NO_DISPLAY_OUTPUT;
        }

        GbUiWindow shapes = buildWindow();
        shapes.open();

        StringBuilder out = new StringBuilder();
        out.append("heading:           ").append(shapes.readText("heading")).append('\n');
        out.append("title spans:       ").append(shapes.at("title").across()).append('\n');

        GbCellPosition posA = shapes.at("a");
        out.append("a is at:           ")
                .append(posA.row())
                .append(',')
                .append(posA.column())
                .append('\n');

        GbCellPosition posD = shapes.at("d");
        out.append("d is at:           ")
                .append(posD.row())
                .append(',')
                .append(posD.column())
                .append('\n');

        // Preserves examples/ui/layout.bas:105 literal "0," prefix quirk for golden parity
        out.append("a's label is at:   0,").append(posA.column() - 1).append('\n');

        boolean shareColumn = shapes.at("b").column() == posD.column();
        out.append("b and d share a column: ")
                .append(GbUiRuntime.formatValue(shareColumn))
                .append('\n');

        // on error goto no_coords (examples/ui/layout.bas:110-119)
        try {
            GbCellPosition at = shapes.at("left");
            out.append("a button in a row answered ").append(at).append('\n');
            shapes.stop();
            return out.toString();
        } catch (GbUiException ex) {
            out.append("a part in a `row` has no grid position: ")
                    .append(ex.getMessage())
                    .append('\n');
            shapes.stop();
            return out.toString();
        }
    }

    /**
     * Opens the live interactive Swing window ({@code examples/ui/layout.bas:88,121}).
     */
    public GbUiWindow openInteractive(PrintStream out) {
        GbUiWindow shapes = buildWindow();
        shapes.showInteractive();
        return shapes;
    }

    public static void main(String[] args) {
        LayoutDemoProgram program = new LayoutDemoProgram();
        boolean isCheck = args != null && Arrays.asList(args).contains("check");
        if (isCheck) {
            System.out.print(program.executeCheck(GbUiRuntime.canDisplay()));
            return;
        }
        if (!GbUiRuntime.canDisplay()) {
            System.out.print(NO_DISPLAY_OUTPUT);
            return;
        }
        SwingUtilities.invokeLater(() -> program.openInteractive(System.out));
    }
}
