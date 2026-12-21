package com.citi.cosmos.gbasic.ui.demos;

import com.citi.cosmos.gbasic.ui.runtime.GbMoney;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.PrintStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/**
 * Java 17 Swing migration of {@code examples/ui/customer.bas}.
 *
 * <p>Spec: {@code docs/specs/customer.md}.
 */
public final class CustomerDemoProgram {

    private static final String NO_DISPLAY_MESSAGE =
            "No display is available, so there is no window to open.\n"
                    + "Set QT_QPA_PLATFORM=offscreen to render without one.\n";

    /**
     * Creates the initial {@code cust} subject record from {@code examples/ui/customer.bas:78-80}.
     */
    public static Map<String, Object> defaultCustomer() {
        Map<String, Object> cust = new LinkedHashMap<>();
        cust.put("id", "A-1041");
        cust.put("name", "Ada Lovelace");
        cust.put("email", "ada@example.com");
        cust.put("limit", GbMoney.of("USD", "2500.00"));
        cust.put("hold", Boolean.FALSE);
        return cust;
    }

    /**
     * Builds the declarative {@code customer} window and wires {@code save.pressed} and
     * {@code cancel.pressed} handlers ({@code examples/ui/customer.bas:18-60}).
     */
    public GbUiWindow buildWindow(Map<String, Object> cust, PrintStream out) {
        Objects.requireNonNull(cust, "cust");
        Objects.requireNonNull(out, "out");

        GbUiWindow customer = new GbUiWindow("customer", "Customer", 420, 0);
        JPanel column = customer.createColumn(12, 10);

        JPanel identityForm = customer.createForm("cust", true, cust)
                .field("id", "Account")
                .field("name", "Name")
                .field("email", "Email")
                .build();
        customer.addToColumn(column, identityForm);

        JPanel creditForm = customer.createForm("cust", true, cust)
                .field("limit", "Limit", "USD")
                .check("hold", "On hold")
                .build();
        customer.addToColumn(column, customer.createGroup("Credit", creditForm));

        JPanel buttonRow = customer.createRow(6);
        customer.addToRow(buttonRow, customer.createStretch());
        customer.addToRow(buttonRow, customer.addButton("save", "Save", true));
        customer.addToRow(buttonRow, customer.addButton("cancel", "Cancel", false));
        customer.addToColumn(column, buttonRow);

        customer.setContent(column);

        // examples/ui/customer.bas:45-54 (CUSTOMER-R07)
        customer.onPressed("save", () -> {
            Map<String, Object> edited = customer.subject("cust");
            Object limit = edited.get("limit");
            Object hold = edited.get("hold");
            out.println("saving:");
            out.println("  account " + GbUiRuntime.formatValue(edited.get("id")));
            out.println("  name    " + GbUiRuntime.formatValue(edited.get("name")));
            out.println("  email   " + GbUiRuntime.formatValue(edited.get("email")));
            out.println("  limit   " + GbUiRuntime.formatValue(limit) + " (" + GbUiRuntime.typeOf(limit) + ")");
            out.println("  on hold " + GbUiRuntime.formatValue(hold) + " (" + GbUiRuntime.typeOf(hold) + ")");
            customer.stop();
        });

        // examples/ui/customer.bas:56-59 (CUSTOMER-R08)
        customer.onPressed("cancel", () -> {
            out.println("cancelled");
            customer.stop();
        });

        return customer;
    }

    /**
     * Executes {@code examples/ui/customer.bas} with {@code args = ["check"]} and returns exact
     * stdout ({@code CUSTOMER-R01} through {@code CUSTOMER-R05}).
     */
    public String executeCheck(boolean canDisplay) {
        if (!canDisplay) {
            return NO_DISPLAY_MESSAGE;
        }
        Map<String, Object> cust = defaultCustomer();
        GbUiWindow customer = buildWindow(cust, System.out);
        customer.open();

        StringBuilder out = new StringBuilder();
        out.append("id shows:      ").append(customer.readText("id")).append('\n');
        out.append("name shows:    ").append(customer.readText("name")).append('\n');
        out.append("limit shows:   ").append(customer.readText("limit")).append('\n');
        out.append("hold shows:    ").append(customer.readText("hold")).append('\n');

        customer.write("name", "Grace Hopper");
        Map<String, Object> back = customer.subject("cust");
        out.append("folded name:   ").append(GbUiRuntime.formatValue(back.get("name"))).append('\n');
        out.append("limit is a:    ").append(GbUiRuntime.typeOf(back.get("limit"))).append('\n');
        out.append("untouched:     ").append(GbUiRuntime.formatValue(cust.get("name"))).append('\n');

        customer.stop();
        return out.toString();
    }

    /**
     * Builds and displays the live interactive Swing window ({@code CUSTOMER-R02}, {@code CUSTOMER-R06}).
     */
    public GbUiWindow openInteractive(PrintStream out) {
        Map<String, Object> cust = defaultCustomer();
        GbUiWindow customer = buildWindow(cust, out);
        customer.showInteractive();
        return customer;
    }

    public static void main(String[] args) {
        CustomerDemoProgram program = new CustomerDemoProgram();
        boolean checkMode = args != null && Arrays.asList(args).contains("check");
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
