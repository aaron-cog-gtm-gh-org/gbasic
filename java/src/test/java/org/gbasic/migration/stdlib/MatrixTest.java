package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MatrixTest {
    @Test
    void zeroSizeIdentityHasNoRows() {
        assertEquals(List.of(), Matrix.matIdentity(GbNumber.integer(0)));
    }

    private static final IntConsumer UNEXPECTED_WARNING = code -> {
        throw new AssertionError("Unexpected warning " + code);
    };

    private static List<GbNumber> row(String... values) {
        return Arrays.stream(values).map(GbNumber::parse).toList();
    }

    @Test
    void dimensionsAndTransposeUseFirstRow() {
        var input = List.of(row("1", "2"), row("3", "4"));
        assertEquals(2, Matrix.matRows(input));
        assertEquals(2, Matrix.matCols(input));
        assertEquals(0, Matrix.matCols(List.of()));
        assertEquals(List.of(), Matrix.matTranspose(List.of()));
        assertEquals("[[1,3],[2,4]]", GbPrint.format(Matrix.matTranspose(input)));
    }

    @Test
    void matrixMatrixAndMatrixVectorProductsRejectDimensionMismatch() {
        var a = List.of(row("1", "2"), row("3", "4"));
        assertEquals("[[17],[39]]", GbPrint.format(Matrix.matMul(a, List.of(row("5"), row("6")), UNEXPECTED_WARNING)));
        assertEquals("[17,39]", GbPrint.format(Matrix.matVec(a, row("5", "6"), UNEXPECTED_WARNING)));
        assertEquals(UNKNOWN, Matrix.matMul(a, List.of(row("5")), UNEXPECTED_WARNING));
        assertEquals(UNKNOWN, Matrix.matVec(a, row("5"), UNEXPECTED_WARNING));
        assertEquals(List.of(), Matrix.matMul(List.of(), a, UNEXPECTED_WARNING));
        assertThrows(IndexOutOfBoundsException.class, () -> Matrix.matMul(List.of(row()), List.of(), UNEXPECTED_WARNING));
    }

    @Test
    void zeroWidthRowsAndFractionalIdentity() {
        assertEquals("[0,0]", GbPrint.format(Matrix.matVec(List.of(row(), row()), row(), UNEXPECTED_WARNING)));
        assertEquals(List.of(), Matrix.matVec(List.of(), row("1"), UNEXPECTED_WARNING));
        assertEquals(List.of(), Matrix.matIdentity(GbNumber.integer(-1)));
        assertEquals("[[1,0],[0,1]]", GbPrint.format(Matrix.matIdentity(GbNumber.parse("1.1"))));
    }

    @Test
    void inversePivotsWithoutChangingInputAndRefusesSingular() {
        var a = List.of(row("0", "2"), row("1", "0"));
        assertEquals("[[0,1],[0.5,0]]", GbPrint.format(Matrix.matInverse(a, UNEXPECTED_WARNING)));
        assertEquals("[[0,2],[1,0]]", GbPrint.format(a));
        assertEquals(UNKNOWN, Matrix.matInverse(List.of(row("1", "2"), row("2", "4")), UNEXPECTED_WARNING));
        assertEquals(UNKNOWN, Matrix.matInverse(List.of(row("1", "2")), UNEXPECTED_WARNING));
        assertEquals(UNKNOWN, Matrix.matInverse(List.of(), UNEXPECTED_WARNING));
    }

    @Test
    void dotProductKeepsExactTagsOrForwardsOverflowWarning() {
        assertEquals("0", GbPrint.format(Matrix.vecDot(row(), row(), UNEXPECTED_WARNING)));
        assertEquals("9007199254740994",
                GbPrint.format(Matrix.vecDot(row("0.1", "9007199254740993"), row("10", "1"), UNEXPECTED_WARNING)));
        assertEquals(UNKNOWN, Matrix.vecDot(row("1"), row(), UNEXPECTED_WARNING));
        var warnings = new ArrayList<Integer>();
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber)
                Matrix.vecDot(row("9223372036854775807"), row("2"), warnings::add)).kind());
        assertEquals(List.of(2112), warnings);
    }
}
