package com.citi.cosmos.gbasic.ui.demos;

import com.citi.cosmos.gbasic.ui.runtime.GbMoney;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Java 17 Swing migration of {@code examples/ui/orders.bas}.
 *
 * <p>Master-detail order list: a read-only {@code table lines_view} feeding a
 * read-only {@code form to show chosen} inside a {@code "The order"} group box,
 * with exact {@link GbMoney} ({USD}) formatting and a {@code Close} button.
 */
public final class OrdersDemoProgram {

    static final String NO_DISPLAY_MESSAGE =
            "No display is available, so there is no window to open.\n"
                    + "Set QT_QPA_PLATFORM=offscreen to render without one.\n";

    static List<Map<String, Object>> seedLines() {
        return List.of(
                orderRow("2026-01-04", "Ada Lovelace", "120.50"),
                orderRow("2026-01-09", "Grace Hopper", "88.00"),
                orderRow("2026-02-02", "Alan Turing", "1500.00"));
    }

    private static Map<String, Object> orderRow(String placed, String who, String usdAmount) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("placed", placed);
        row.put("who", who);
        row.put("total", GbMoney.of("USD", usdAmount));
        return Collections.unmodifiableMap(row);
    }

    GbUiWindow buildWindow(List<Map<String, Object>> lines) {
        GbUiWindow orders = new GbUiWindow("orders", "Orders", 560, 380);
        JPanel column = orders.createColumn(10, 10);

        List<GbUiWindow.TableColumnSpec> columns = List.of(
                new GbUiWindow.TableColumnSpec("placed", "Date"),
                new GbUiWindow.TableColumnSpec("who", "Customer"),
                new GbUiWindow.TableColumnSpec("total", "Total", "USD"));

        orders.addToColumn(
                column,
                orders.addTable("lines_view", columns, lines, () -> onLineChosen(orders, lines)));

        Map<String, Object> chosen = Collections.emptyMap();
        JPanel detailForm = orders.createForm("chosen", false, chosen)
                .field("who", "Customer")
                .field("total", "Total", "USD")
                .build();
        orders.addToColumn(column, orders.createGroup("The order", detailForm));

        JPanel buttonRow = orders.createRow(6);
        orders.addToRow(buttonRow, orders.createStretch());
        orders.addToRow(buttonRow, orders.addButton("done", "Close", false));
        orders.addToColumn(column, buttonRow);

        orders.onPressed("done", orders::stop);
        orders.setContent(column);
        return orders;
    }

    static void onLineChosen(GbUiWindow orders, List<Map<String, Object>> lines) {
        Integer at = orders.selected("lines_view");
        if (at != null) {
            Map<String, Object> row = lines.get(at);
            orders.write("who", row.get("who"));
            orders.write("total", row.get("total"));
        }
    }

    GbUiWindow openHeadlessWindow() {
        List<Map<String, Object>> lines = seedLines();
        GbUiWindow orders = buildWindow(lines);
        orders.open();
        orders.select("lines_view", 0);
        return orders;
    }

    public String executeCheck(boolean canDisplay) {
        if (!canDisplay) {
            return NO_DISPLAY_MESSAGE;
        }
        List<Map<String, Object>> lines = seedLines();
        GbUiWindow orders = buildWindow(lines);
        orders.open();
        orders.select("lines_view", 0);

        StringBuilder out = new StringBuilder();
        out.append("rows:          ").append(lines.size()).append('\n');
        out.append("chosen row:    ").append(orders.selected("lines_view")).append('\n');
        out.append("its customer:  ").append(orders.cell("lines_view", 0, "who")).append('\n');
        out.append("its heading:   ").append(orders.heading("lines_view", "who")).append('\n');
        out.append("by position:   ").append(orders.heading("lines_view", 1)).append('\n');
        orders.select("lines_view", 2);
        out.append("after select:  ").append(orders.selected("lines_view")).append('\n');
        out.append("that customer: ").append(orders.cell("lines_view", 2, "who")).append('\n');
        orders.stop();
        return out.toString();
    }

    public GbUiWindow openInteractive(PrintStream out) {
        List<Map<String, Object>> lines = seedLines();
        GbUiWindow orders = buildWindow(lines);
        orders.showInteractive();
        orders.select("lines_view", 0);
        return orders;
    }

    public static void main(String[] args) {
        OrdersDemoProgram program = new OrdersDemoProgram();
        boolean checkMode = Arrays.asList(args).contains("check");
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
}
