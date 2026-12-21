package com.citi.cosmos.gbasic.ui.demos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.ui.runtime.GbUiRuntime;
import com.citi.cosmos.gbasic.ui.runtime.GbUiWindow;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Insets;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JTextField;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Source-derived JUnit 5 tests for {@link ThemeDemoProgram} covering every Rule ID
 * ({@code THEME-R01}..{@code THEME-R12}) and Test Vector ({@code TV-01}..{@code TV-08})
 * in {@code docs/specs/theme.md}, plus byte-exact golden parity against
 * {@code theme.check.out} and {@code theme.nodisplay.out}.
 */
class ThemeDemoProgramTest {

    private ThemeDemoProgram program;

    @BeforeEach
    void setUp() {
        GbUiRuntime.resetTheme();
        program = new ThemeDemoProgram();
    }

    @AfterEach
    void tearDown() {
        GbUiRuntime.resetTheme();
    }

    // TV-01: THEME-R01, R02, R03, R06, R07, R08, R09, R10 (examples/ui/theme.bas:22-86)
    @Test
    void tv01_executeCheckWithDisplayMatchesGoldenByteForByte() throws IOException {
        String expected = readGolden("/goldens/ui/theme.check.out");
        String actual = program.executeCheck(true);

        assertEquals(expected, actual);
        assertEquals(ThemeDemoProgram.UPDATED_SHEET, GbUiRuntime.theme());
    }

    // TV-02: THEME-R01, R02, R03, R05 (examples/ui/theme.bas:50-73)
    @Test
    void tv02_executeCheckNoDisplayMatchesGoldenByteForByte() throws IOException {
        String expected = readGolden("/goldens/ui/theme.nodisplay.out");
        String actual = program.executeCheck(false);

        assertEquals(expected, actual);
        assertEquals(ThemeDemoProgram.INITIAL_SHEET, GbUiRuntime.theme());
    }

    // TV-03: THEME-R02 (examples/ui/theme.bas:55-59)
    @Test
    void tv03_themePersistsWithNoWindowOpen() {
        assertEquals("", GbUiRuntime.theme());

        GbUiRuntime.theme(ThemeDemoProgram.INITIAL_SHEET);

        assertFalse(GbUiRuntime.theme().isEmpty());
        assertEquals(ThemeDemoProgram.INITIAL_SHEET, GbUiRuntime.theme());
    }

    // TV-04: THEME-R01, R06, R08 (examples/ui/theme.bas:22-43, 74, 80-81)
    @Test
    void tv04_emphasisIsolationOnSpecialDoesNotLeakToNeighbours() {
        GbUiRuntime.theme(ThemeDemoProgram.INITIAL_SHEET);
        GbUiWindow styled = program.buildWindow(program.createInitialSubject());
        try {
            styled.open();

            assertEquals("Theme", styled.title());
            assertEquals("Themed by the application", styled.readText("heading"));
            assertEquals("This label takes the application sheet.", styled.readText("ordinary"));
            assertEquals("This one stands out.", styled.readText("special"));
            assertEquals("Close", styled.read("close", "text"));

            assertEquals("none", styled.read("heading", "emphasis"));
            assertEquals("none", styled.read("ordinary", "emphasis"));
            assertEquals("outline", styled.read("special", "emphasis"));
            assertEquals("none", styled.read("one", "emphasis"));
            assertEquals("none", styled.read("two", "emphasis"));
            assertEquals("none", styled.read("close", "emphasis"));
            assertEquals(ThemeDemoProgram.INITIAL_SHEET, GbUiRuntime.theme());

            // Verify Swing theme application respected emphasis isolation:
            // plain labels receive QLabel color (#2e3440), while outlined `special` retains accent.
            List<JLabel> labels = findComponents(styled.rootPanel(), JLabel.class);
            JLabel ordinaryLbl =
                    labels.stream()
                            .filter(l -> "This label takes the application sheet.".equals(l.getText()))
                            .findFirst()
                            .orElseThrow();
            JLabel specialLbl =
                    labels.stream()
                            .filter(l -> "This one stands out.".equals(l.getText()))
                            .findFirst()
                            .orElseThrow();

            assertEquals(Color.decode("#2e3440"), ordinaryLbl.getForeground());
            assertNotEquals(Color.decode("#2e3440"), specialLbl.getForeground());
            assertNotNull(specialLbl.getBorder());

            // Verify QLineEdit background (#eceff4) applied to form fields
            List<JTextField> fields = findComponents(styled.rootPanel(), JTextField.class);
            assertEquals(2, fields.size());
            for (JTextField field : fields) {
                assertEquals(Color.decode("#eceff4"), field.getBackground());
            }
        } finally {
            styled.stop();
        }
    }

    // TV-05: THEME-R09 (examples/ui/theme.bas:83-84)
    @Test
    void tv05_liveThemeUpdateWhileOpenAppliesButtonPaddingAndPreservesEmphasis() {
        GbUiRuntime.theme(ThemeDemoProgram.INITIAL_SHEET);
        GbUiWindow styled = program.buildWindow(program.createInitialSubject());
        try {
            styled.open();

            GbUiRuntime.theme(ThemeDemoProgram.UPDATED_SHEET);

            assertNotEquals(ThemeDemoProgram.INITIAL_SHEET, GbUiRuntime.theme());
            assertEquals(ThemeDemoProgram.UPDATED_SHEET, GbUiRuntime.theme());

            List<JButton> buttons = findComponents(styled.rootPanel(), JButton.class);
            assertEquals(1, buttons.size());
            assertEquals(new Insets(6, 14, 6, 14), buttons.get(0).getMargin());

            // Emphasis isolation remains intact after live theme re-application
            assertEquals("none", styled.read("ordinary", "emphasis"));
            assertEquals("outline", styled.read("special", "emphasis"));
        } finally {
            styled.stop();
        }
    }

    // TV-06: THEME-R11, R12 (examples/ui/theme.bas:41, 45-47, 88)
    @Test
    void tv06_closeButtonHandlerStopsWindow() {
        GbUiRuntime.theme(ThemeDemoProgram.INITIAL_SHEET);
        GbUiWindow styled = program.buildWindow(program.createInitialSubject());
        styled.open();

        assertTrue(styled.isOpen());
        assertFalse(styled.isStopped());

        styled.invokePress("close");

        assertFalse(styled.isOpen());
        assertTrue(styled.isStopped());
    }

    // TV-07: THEME-R04, R05 (examples/ui/theme.bas:61-73 non-check no-display path)
    @Test
    void tv07_nonCheckNoDisplayPrintsOnlyDegradationMessageAndSetsTheme() {
        String output = program.executeNoDisplayInteractive();

        assertEquals(ThemeDemoProgram.NO_DISPLAY_MESSAGE, output);
        assertFalse(output.contains("themed with no window open:"));
        assertEquals(ThemeDemoProgram.INITIAL_SHEET, GbUiRuntime.theme());
    }

    // TV-08: THEME-R01, R06 (examples/ui/theme.bas:32-37, 51 form editing + value semantics)
    @Test
    void tv08_entriesFormFoldsEditedFieldsWithoutMutatingOriginalSubject() {
        Map<String, Object> original = program.createInitialSubject();
        GbUiWindow styled = program.buildWindow(original);
        try {
            styled.open();

            assertEquals("", styled.subject("it").get("one"));
            assertEquals("", styled.subject("it").get("two"));

            styled.write("one", "Alpha");
            styled.write("two", "Beta");

            Map<String, Object> folded = styled.subject("it");
            assertEquals("Alpha", folded.get("one"));
            assertEquals("Beta", folded.get("two"));
            // gBASIC value semantics: original record untouched
            assertEquals("", original.get("one"));
            assertEquals("", original.get("two"));
        } finally {
            styled.stop();
        }
    }

    private static String readGolden(String resourcePath) throws IOException {
        try (InputStream in = ThemeDemoProgramTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(in, "Missing golden resource: " + resourcePath);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static <T extends Component> List<T> findComponents(Container root, Class<T> type) {
        List<T> found = new ArrayList<>();
        collectComponents(root, type, found);
        return found;
    }

    private static <T extends Component> void collectComponents(
            Container container, Class<T> type, List<T> out) {
        for (Component comp : container.getComponents()) {
            if (type.isInstance(comp)) {
                out.add(type.cast(comp));
            }
            if (comp instanceof Container child) {
                collectComponents(child, type, out);
            }
        }
    }
}
