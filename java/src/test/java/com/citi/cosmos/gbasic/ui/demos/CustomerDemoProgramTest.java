package com.citi.cosmos.gbasic.ui.demos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.ui.runtime.GbMoney;
import com.citi.cosmos.gbasic.ui.runtime.GbUiException;
import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Source-derived branch and golden-file parity tests for {@link CustomerDemoProgram}.
 *
 * <p>Covers every Rule ID ({@code CUSTOMER-R01}..{@code CUSTOMER-R08}) and Test Vector
 * ({@code TV-01}..{@code TV-07}) in {@code docs/specs/customer.md}.
 */
class CustomerDemoProgramTest {

    private final CustomerDemoProgram program = new CustomerDemoProgram();

    private static String readGolden(String resourcePath) throws IOException {
        try (InputStream in = CustomerDemoProgramTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing golden resource: " + resourcePath);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * TV-01 / CUSTOMER-R01 ({@code examples/ui/customer.bas:66-68}):
     * No-display degradation prints exact 2-line golden baseline.
     */
    @Test
    void tv01_noDisplayMatchesNativeGolden() throws IOException {
        String expected = readGolden("/goldens/ui/customer.nodisplay.out");
        assertEquals(expected, program.executeCheck(false));
    }

    /**
     * TV-02 / CUSTOMER-R02, R03, R04, R05 ({@code examples/ui/customer.bas:69-101}):
     * Display-available {@code check} mode matches native golden byte-for-byte.
     */
    @Test
    void tv02_checkModeMatchesNativeGolden() throws IOException {
        String expected = readGolden("/goldens/ui/customer.check.out");
        assertEquals(expected, program.executeCheck(true));
    }

    /**
     * TV-03 / CUSTOMER-R02, R07 ({@code examples/ui/customer.bas:45-54}):
     * Pressing Save without edits prints default subject with exact money/boolean types and stops.
     */
    @Test
    void tv03_saveHandlerDefaultRecordPrintsAndStops() {
        Map<String, Object> cust = CustomerDemoProgram.defaultCustomer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        GbUiWindow window = program.buildWindow(cust, new PrintStream(baos, true, StandardCharsets.UTF_8));
        window.open();
        assertTrue(window.isOpen());

        window.invokePress("save");

        String expected = ""
                + "saving:\n"
                + "  account A-1041\n"
                + "  name    Ada Lovelace\n"
                + "  email   ada@example.com\n"
                + "  limit   2500.00 (money)\n"
                + "  on hold false (boolean)\n";
        assertEquals(expected, baos.toString(StandardCharsets.UTF_8));
        assertTrue(window.isStopped());
        assertFalse(window.isOpen());
    }

    /**
     * TV-04 / CUSTOMER-R02, R04, R07 ({@code examples/ui/customer.bas:21-32,45-54,92-99}):
     * Editing all 5 fields across both form blocks folds into a fresh record with {@link GbMoney}
     * and {@link Boolean} types while leaving caller's original {@code cust} untouched.
     */
    @Test
    void tv04_saveHandlerFoldsEditsPreservesTypesAndImmutability() {
        Map<String, Object> cust = CustomerDemoProgram.defaultCustomer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        GbUiWindow window = program.buildWindow(cust, new PrintStream(baos, true, StandardCharsets.UTF_8));
        window.open();

        window.write("id", "B-2099");
        window.write("name", "Grace Hopper");
        window.write("email", "grace@example.com");
        window.write("limit", GbMoney.of("USD", "4125.50"));
        window.write("hold", Boolean.TRUE);

        Map<String, Object> folded = window.subject("cust");
        assertEquals("B-2099", folded.get("id"));
        assertEquals("Grace Hopper", folded.get("name"));
        assertEquals("grace@example.com", folded.get("email"));
        GbMoney foldedLimit = assertInstanceOf(GbMoney.class, folded.get("limit"));
        assertEquals("USD", foldedLimit.currency());
        assertEquals(new BigDecimal("4125.50"), foldedLimit.amount());
        assertEquals("money", GbUiRuntime.typeOf(foldedLimit));
        assertEquals(Boolean.TRUE, folded.get("hold"));
        assertEquals("boolean", GbUiRuntime.typeOf(folded.get("hold")));

        // Caller's original cust map must remain completely untouched (gBASIC value semantics)
        assertEquals("A-1041", cust.get("id"));
        assertEquals("Ada Lovelace", cust.get("name"));
        assertEquals("ada@example.com", cust.get("email"));
        assertEquals(GbMoney.of("USD", "2500.00"), cust.get("limit"));
        assertEquals(Boolean.FALSE, cust.get("hold"));

        window.invokePress("save");

        String expected = ""
                + "saving:\n"
                + "  account B-2099\n"
                + "  name    Grace Hopper\n"
                + "  email   grace@example.com\n"
                + "  limit   4125.50 (money)\n"
                + "  on hold true (boolean)\n";
        assertEquals(expected, baos.toString(StandardCharsets.UTF_8));
        assertTrue(window.isStopped());
    }

    /**
     * TV-05 / CUSTOMER-R02, R07 ({@code examples/ui/customer.bas:29,51}):
     * Money field uses exact {@link BigDecimal} {@code HALF_EVEN} scale-2 rounding.
     */
    @Test
    void tv05_moneyFieldUsesExactHalfEvenRounding() {
        Map<String, Object> cust = CustomerDemoProgram.defaultCustomer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        GbUiWindow window = program.buildWindow(cust, new PrintStream(baos, true, StandardCharsets.UTF_8));
        window.open();

        window.write("limit", "1000.005");
        Map<String, Object> folded = window.subject("cust");
        GbMoney limit = assertInstanceOf(GbMoney.class, folded.get("limit"));
        assertEquals(new BigDecimal("1000.00"), limit.amount());

        window.invokePress("save");
        assertTrue(baos.toString(StandardCharsets.UTF_8).contains("  limit   1000.00 (money)\n"));
        assertTrue(window.isStopped());
    }

    /**
     * TV-06 / CUSTOMER-R02, R08 ({@code examples/ui/customer.bas:56-59}):
     * Pressing Cancel prints {@code cancelled}, stops the window, and leaves {@code cust} untouched.
     */
    @Test
    void tv06_cancelHandlerPrintsCancelledAndStops() {
        Map<String, Object> cust = CustomerDemoProgram.defaultCustomer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        GbUiWindow window = program.buildWindow(cust, new PrintStream(baos, true, StandardCharsets.UTF_8));
        window.open();

        window.write("name", "Ignored Edit");
        window.invokePress("cancel");

        assertEquals("cancelled\n", baos.toString(StandardCharsets.UTF_8));
        assertTrue(window.isStopped());
        assertFalse(window.isOpen());
        assertEquals("Ada Lovelace", cust.get("name"));
    }

    /**
     * TV-07 / CUSTOMER-R02, R06 ({@code examples/ui/customer.bas:18-40,103}):
     * Verifies window metadata, widget registration, button labels, and non-grid refusal.
     */
    @Test
    void tv07_windowStructureAndInitialState() {
        Map<String, Object> cust = CustomerDemoProgram.defaultCustomer();
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        GbUiWindow window = program.buildWindow(cust, new PrintStream(baos, true, StandardCharsets.UTF_8));
        window.open();

        assertEquals("customer", window.name());
        assertEquals("Customer", window.title());
        assertTrue(window.isOpen());
        assertEquals("A-1041", window.readText("id"));
        assertEquals("Ada Lovelace", window.readText("name"));
        assertEquals("ada@example.com", window.readText("email"));
        assertEquals("2500.00", window.readText("limit"));
        assertEquals("false", window.readText("hold"));
        assertEquals("Save", window.read("save", "text"));
        assertEquals("Cancel", window.read("cancel", "text"));

        GbUiException ex = assertThrows(GbUiException.class, () -> window.at("id"));
        assertEquals("ui.at: `id` is not in a `cells` in window `customer`", ex.getMessage());

        window.stop();
        assertTrue(window.isStopped());
    }
}
