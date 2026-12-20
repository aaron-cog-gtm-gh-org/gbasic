package org.gbasic.migration.runtime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class GbErrorStateTest {
    @Test
    void emptyStateReadsBlankDetails() {
        GbErrorState state = new GbErrorState();
        assertFalse(state.check());
        assertEquals("", state.message());
        assertEquals("", state.source());
        assertEquals(0, state.code());
        assertEquals(0, state.line());
        assertEquals(0, state.column());
    }

    @Test
    void caughtErrorIsUnacknowledgedUntilChecked() {
        GbErrorState state = new GbErrorState();
        state.caught(new GbError("boom", 2000, "explicit error", 4, 2));
        assertEquals("boom", state.message());
        assertEquals(2000, state.code());
        assertEquals("explicit error", state.source());
        assertEquals(4, state.line());
        assertEquals(2, state.column());
        assertTrue(state.check());
        assertFalse(state.check());
        assertEquals("boom", state.message());
        state.caught(new GbError("again", 2000, "explicit error", 5, 1));
        assertEquals("again", state.message());
    }

    @Test
    void secondErrorWhileUnacknowledgedIsRethrown() {
        // Observed with the source interpreter: two refused statements under `on error goto next`
        // with no `if error` between them stop the program at the second.
        GbErrorState state = new GbErrorState();
        state.caught(new GbError("first", 1002, "division", 1, 1));
        GbError second = new GbError("second", 1002, "division", 2, 1);
        assertSame(second, assertThrows(GbError.class, () -> state.caught(second)));
        assertEquals("first", state.message());
    }

    @Test
    void jumpAcknowledgesAndClearForgets() {
        GbErrorState state = new GbErrorState();
        state.jumped(new GbError("taken", 2000, "explicit error", 3, 1));
        assertFalse(state.check());
        assertEquals("taken", state.message());
        state.clear();
        assertEquals("", state.message());
    }
}
