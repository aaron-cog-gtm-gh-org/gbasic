package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbNumber;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BinaryOperator;
import java.util.function.IntConsumer;

import static org.gbasic.migration.runtime.GbNumber.Operator.ADD;
import static org.gbasic.migration.runtime.GbNumber.Operator.MULTIPLY;
import static org.gbasic.migration.runtime.GbNumber.Operator.SUBTRACT;
import static org.gbasic.migration.runtime.GbNumber.Order.EQUAL;
import static org.gbasic.migration.runtime.GbNumber.Order.GREATER;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;

public final class Matrix {
    private static final GbNumber ZERO = GbNumber.integer(0);
    private static final GbNumber ONE = GbNumber.integer(1);

    private Matrix() {}

    public static int matRows(List<? extends List<?>> a) {
        return a.size();
    }

    public static int matCols(List<? extends List<?>> a) {
        return a.isEmpty() ? 0 : a.get(0).size();
    }

    public static <T> List<List<T>> matTranspose(List<? extends List<T>> a) {
        var out = new ArrayList<List<T>>();
        for (int j = 0; j < matCols(a); j++) {
            var row = new ArrayList<T>();
            for (List<T> source : a) {
                row.add(source.get(j));
            }
            out.add(List.copyOf(row));
        }
        return List.copyOf(out);
    }

    public static Object matMul(List<? extends List<GbNumber>> a, List<? extends List<GbNumber>> b,
                                IntConsumer warnings) {
        return matMul(a, b, ZERO, (x, y) -> x.calculate(ADD, y, warnings),
                (x, y) -> x.calculate(MULTIPLY, y, warnings));
    }

    static <T> Object matMul(List<? extends List<? extends T>> a, List<? extends List<? extends T>> b, T zero,
                             BinaryOperator<T> add, BinaryOperator<T> multiply) {
        if (a.isEmpty()) {
            return List.of();
        }
        int inner = matCols(a);
        if (b.size() != inner) {
            return UNKNOWN;
        }
        int columns = b.get(0).size();
        var out = new ArrayList<List<T>>();
        for (List<? extends T> left : a) {
            var row = new ArrayList<T>();
            for (int j = 0; j < columns; j++) {
                T sum = zero;
                for (int k = 0; k < inner; k++) {
                    sum = add.apply(sum, multiply.apply(left.get(k), b.get(k).get(j)));
                }
                row.add(sum);
            }
            out.add(List.copyOf(row));
        }
        return List.copyOf(out);
    }

    public static Object matVec(List<? extends List<GbNumber>> a, List<GbNumber> v, IntConsumer warnings) {
        return matVec(a, v, ZERO, (x, y) -> x.calculate(ADD, y, warnings),
                (x, y) -> x.calculate(MULTIPLY, y, warnings));
    }

    static <T> Object matVec(List<? extends List<? extends T>> a, List<? extends T> v, T zero,
                             BinaryOperator<T> add, BinaryOperator<T> multiply) {
        if (a.isEmpty()) {
            return List.of();
        }
        if (v.size() != matCols(a)) {
            return UNKNOWN;
        }
        var out = new ArrayList<T>();
        for (List<? extends T> row : a) {
            T sum = zero;
            for (int i = 0; i < v.size(); i++) {
                sum = add.apply(sum, multiply.apply(row.get(i), v.get(i)));
            }
            out.add(sum);
        }
        return List.copyOf(out);
    }

    public static List<List<GbNumber>> matIdentity(GbNumber n) {
        var out = new ArrayList<List<GbNumber>>();
        for (int i = 0; n.compare(GbNumber.integer(i)) == GREATER; i++) {
            var row = new ArrayList<GbNumber>();
            for (int j = 0; n.compare(GbNumber.integer(j)) == GREATER; j++) {
                row.add(i == j ? ONE : ZERO);
            }
            out.add(List.copyOf(row));
        }
        return List.copyOf(out);
    }

    public static Object matInverse(List<? extends List<GbNumber>> a, IntConsumer warnings) {
        int n = a.size();
        if (n == 0 || matCols(a) != n) {
            return UNKNOWN;
        }
        var aug = new GbNumber[n][2 * n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                aug[i][j] = a.get(i).get(j);
                aug[i][n + j] = i == j ? ONE : ZERO;
            }
        }
        for (int col = 0; col < n; col++) {
            int pivot = col;
            GbNumber best = magnitude(aug[col][col], warnings);
            for (int i = col + 1; i < n; i++) {
                GbNumber candidate = magnitude(aug[i][col], warnings);
                if (candidate.compare(best) == GREATER) {
                    best = candidate;
                    pivot = i;
                }
            }
            if (best.compare(ZERO) == EQUAL) {
                return UNKNOWN;
            }
            if (pivot != col) {
                var saved = aug[col];
                aug[col] = aug[pivot];
                aug[pivot] = saved;
            }
            GbNumber divisor = aug[col][col];
            for (int j = 0; j < 2 * n; j++) {
                aug[col][j] = aug[col][j].divide(divisor);
            }
            for (int r = 0; r < n; r++) {
                if (r != col) {
                    GbNumber factor = aug[r][col];
                    for (int j = 0; j < 2 * n; j++) {
                        aug[r][j] = aug[r][j].calculate(SUBTRACT,
                                factor.calculate(MULTIPLY, aug[col][j], warnings), warnings);
                    }
                }
            }
        }
        var inverse = new ArrayList<List<GbNumber>>();
        for (GbNumber[] row : aug) {
            inverse.add(List.of(row).subList(n, 2 * n));
        }
        return List.copyOf(inverse);
    }

    private static GbNumber magnitude(GbNumber value, IntConsumer warnings) {
        return value.kind() == GbNumber.Kind.INEXACT ? GbNumber.inexact(Math.abs(value.doubleValue()))
                : value.exactValue().signum() < 0 ? ZERO.calculate(SUBTRACT, value, warnings) : value;
    }

    public static Object vecDot(List<GbNumber> u, List<GbNumber> v, IntConsumer warnings) {
        return u.size() != v.size() ? UNKNOWN : dot(u, v, u.size(), warnings);
    }

    private static GbNumber dot(List<GbNumber> u, List<GbNumber> v, int count, IntConsumer warnings) {
        GbNumber sum = ZERO;
        for (int i = 0; i < count; i++) {
            sum = sum.calculate(ADD, u.get(i).calculate(MULTIPLY, v.get(i), warnings), warnings);
        }
        return sum;
    }
}
