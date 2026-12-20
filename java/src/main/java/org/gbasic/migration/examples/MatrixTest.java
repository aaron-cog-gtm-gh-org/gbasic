package org.gbasic.migration.examples;

import java.util.List;
import java.util.function.IntConsumer;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Matrix;

public final class MatrixTest {
    private MatrixTest() {}

    public static void main(String[] args) {
        var a = List.of(row(4, 7), row(2, 6));
        line("rows", Matrix.matRows(a));
        line("cols", Matrix.matCols(a));

        var transposed = Matrix.matTranspose(List.of(row(1, 2, 3), row(4, 5, 6)));
        line("t00", transposed.get(0).get(0));
        line("t21", transposed.get(2).get(1));

        var left = List.of(row(1, 2), row(3, 4));
        var right = List.of(row(5, 6), row(7, 8));
        var product = asMatrix(Matrix.matMul(left, right, warningsAt(17, 12)));
        line("p00", product.get(0).get(0));
        line("p01", product.get(0).get(1));
        line("p10", product.get(1).get(0));
        line("p11", product.get(1).get(1));

        var vector = (List<?>) Matrix.matVec(left, row(5, 6), warningsAt(24, 10));
        line("mv0", vector.get(0));
        line("mv1", vector.get(1));

        var identity = Matrix.matIdentity(GbNumber.integer(3));
        line("id11", identity.get(1).get(1));
        line("id12", identity.get(1).get(2));

        var inverse = asMatrix(Matrix.matInverse(a, warningsAt(34, 11)));
        line("inv00", inverse.get(0).get(0).round(6));
        line("inv01", inverse.get(0).get(1).round(6));
        line("inv10", inverse.get(1).get(0).round(6));
        line("inv11", inverse.get(1).get(1).round(6));
        var checked = asMatrix(Matrix.matMul(a, inverse, warningsAt(39, 13)));
        line("chk00", checked.get(0).get(0).round(6));
        line("chk01", checked.get(0).get(1).round(6));
        line("chk11", checked.get(1).get(1).round(6));

        line("dot", Matrix.vecDot(row(1, 2, 3), row(4, 5, 6), warningsAt(45, 26)));
        line("sing", Matrix.matInverse(List.of(row(1, 2), row(2, 4)), warningsAt(48, 27)));
    }

    private static List<GbNumber> row(long... values) {
        return java.util.Arrays.stream(values).mapToObj(GbNumber::integer).toList();
    }

    @SuppressWarnings("unchecked")
    private static List<List<GbNumber>> asMatrix(Object result) {
        return (List<List<GbNumber>>) result;
    }

    private static void line(String label, Object value) {
        GbPrint.print(System.out, label + " " + GbPrint.format(value));
    }

    private static IntConsumer warningsAt(int line, int column) {
        return code -> GbPrint.print(System.err, "Warning at examples/matrix_test.bas:" + line + ":" + column
                + ": [" + code + "] exact arithmetic overflowed; result is inexact");
    }
}
