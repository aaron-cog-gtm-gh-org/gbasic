package org.gbasic.migration.examples;

import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.stdlib.Stats;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbPrint.print;
import static org.gbasic.migration.runtime.GbValues.num;

public final class StatsArimaMleTest {
    private StatsArimaMleTest() {}

    public static void main(String[] args) {
        var y = List.of(
                parse("2.6809"), parse("2.9289"), parse("5.1612"), parse("5.9279"), parse("4.6276"), parse("3.6541"), parse("4.5325"),
                parse("4.8091"), parse("4.0524"), parse("3.8939"), parse("4.9894"), parse("7.2678"), parse("5.907"), parse("4.4201"),
                parse("3.5977"), parse("1.4181"), parse("0.9594"), parse("1.1823"), parse("3.4238"), parse("4.3719"), parse("2.9471"),
                parse("3.7656"), parse("4.1618"), parse("2.6114"), parse("2.2729"), parse("2.5365"), parse("2.4126"), parse("3.1277"),
                parse("1.6403"), parse("1.8171"), parse("3.9963"), parse("5.6559"), parse("6.8428"), parse("7.6684"), parse("8.5363"),
                parse("6.5985"), parse("6.3576"), parse("4.292"), parse("3.228"), parse("1.7812"), parse("3.3511"), parse("5.7636"),
                parse("5.7943"), parse("7.1722"), parse("6.3385"), parse("5.6838"), parse("5.6235"), parse("4.3711"), parse("4.6349"),
                parse("6.8951"), parse("5.8877"), parse("6.022"), parse("5.8184"), parse("7.1989"), parse("7.511"), parse("7.3763"),
                parse("7.3394"), parse("6.91"), parse("4.8499"), parse("5.7433"), parse("4.632"), parse("4.4695"), parse("5.3912"),
                parse("4.6424"), parse("4.5954"), parse("5.9831"), parse("6.0329"), parse("4.7215"), parse("1.5617"), parse("0.7989"),
                parse("1.4995"), parse("2.1469"), parse("2.1215"), parse("3.2662"), parse("3.5359"), parse("3.7822"), parse("4.9046"),
                parse("4.359"), parse("3.973"), parse("6.4219"), parse("7.5907"), parse("5.6106"), parse("4.7692"), parse("5.3941"),
                parse("6.6957"), parse("6.6598"), parse("5.5249"), parse("4.3722"), parse("4.9762"), parse("5.5568"), parse("4.9426"),
                parse("4.5699"), parse("4.2501"), parse("5.1082"), parse("4.6648"), parse("5.0093"), parse("6.0517"), parse("6.4579"),
                parse("5.235"), parse("6.1523"));
        var m = Stats.armaFit(y, num(1), num(1));
        print("arma11 const " + rounded(field(m, "const"), 3) + " phi " + rounded(item(field(m, "phi"), 0), 3)
                + " theta " + rounded(item(field(m, "theta"), 0), 3));
        print("arma11 sigma2 " + rounded(field(m, "sigma2"), 4) + " llf " + rounded(field(m, "llf"), 3));
        print("arma11 aic " + rounded(field(m, "aic"), 3) + " bic " + rounded(field(m, "bic"), 3));
        var fc = Stats.armaForecast(m, y, num(3));
        print("arma11 fc " + rounded(item(fc, 0), 4) + " " + rounded(item(fc, 1), 4) + " "
                + rounded(item(fc, 2), 4));
        var ai = Stats.arimaFit(y, num(1), num(0), num(1));
        print("arima101 const " + rounded(field(ai, "const"), 3) + " phi " + rounded(item(field(ai, "phi"), 0), 3)
                + " theta " + rounded(item(field(ai, "theta"), 0), 3));
        var afc = Stats.arimaForecast(ai, y, num(3));
        print("arima101 fc " + rounded(item(afc, 0), 4) + " " + rounded(item(afc, 1), 4) + " "
                + rounded(item(afc, 2), 4));
        print("guard " + format(Stats.armaFit(List.of(num(1), num(2), num(3)), num(1), num(1))));
    }

    private static String rounded(Object value, int places) {
        return GbPrint.format(((GbNumber) value).round(places));
    }

    private static Object field(Object record, String name) {
        return ((Map<?, ?>) record).get(name);
    }

    private static Object item(Object array, int index) {
        return ((List<?>) array).get(index);
    }
}
