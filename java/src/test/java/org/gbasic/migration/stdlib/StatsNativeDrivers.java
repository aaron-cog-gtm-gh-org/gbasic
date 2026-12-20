package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;

import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated native fixture callers; their expected results come only from native.
final class StatsNativeDrivers {
    private StatsNativeDrivers() {}

    private static Object count(int at, Object x) { return len(at, x); }
    private static Object mod(int at, Object x, Object y) {
        return num(Math.floorMod(((GbNumber) x).exactValue().longValueExact(),
                ((GbNumber) y).exactValue().longValueExact()));
    }
    private static Object round(int at, Object x, Object digits) {
        return ((GbNumber) x).round((int) ((GbNumber) digits).doubleValue());
    }

    static void stats_arima_mle_test() {
        Object v_afc = NOTHING;
        Object v_ai = NOTHING;
        Object v_fc = NOTHING;
        Object v_m = NOTHING;
        Object v_y = NOTHING;
        v_y = array(number("2.6809"), number("2.9289"), number("5.1612"), number("5.9279"), number("4.6276"), number("3.6541"), number("4.5325"), number("4.8091"), number("4.0524"), number("3.8939"), number("4.9894"), number("7.2678"), number("5.907"), number("4.4201"), number("3.5977"), number("1.4181"), number("0.9594"), number("1.1823"), number("3.4238"), number("4.3719"), number("2.9471"), number("3.7656"), number("4.1618"), number("2.6114"), number("2.2729"), number("2.5365"), number("2.4126"), number("3.1277"), number("1.6403"), number("1.8171"), number("3.9963"), number("5.6559"), number("6.8428"), number("7.6684"), number("8.5363"), number("6.5985"), number("6.3576"), number("4.292"), number("3.228"), number("1.7812"), number("3.3511"), number("5.7636"), number("5.7943"), number("7.1722"), number("6.3385"), number("5.6838"), number("5.6235"), number("4.3711"), number("4.6349"), number("6.8951"), number("5.8877"), number("6.022"), number("5.8184"), number("7.1989"), number("7.511"), number("7.3763"), number("7.3394"), number("6.91"), number("4.8499"), number("5.7433"), number("4.632"), number("4.4695"), number("5.3912"), number("4.6424"), number("4.5954"), number("5.9831"), number("6.0329"), number("4.7215"), number("1.5617"), number("0.7989"), number("1.4995"), number("2.1469"), number("2.1215"), number("3.2662"), number("3.5359"), number("3.7822"), number("4.9046"), number("4.359"), number("3.973"), number("6.4219"), number("7.5907"), number("5.6106"), number("4.7692"), number("5.3941"), number("6.6957"), number("6.6598"), number("5.5249"), number("4.3722"), number("4.9762"), number("5.5568"), number("4.9426"), number("4.5699"), number("4.2501"), number("5.1082"), number("4.6648"), number("5.0093"), number("6.0517"), number("6.4579"), number("5.235"), number("6.1523"));
        v_m = Stats.armaFit(v_y, num(1L), num(1L));
        GbPrint.print(plus(17106, plus(17094, plus(17065, plus(17055, plus(17027, "arma11 const ", string(17029, round(17036, get(17043, v_m, "const"), num(3L)))), " phi "), string(17067, round(17074, get(17085, get(17081, v_m, "phi"), num(0L)), num(3L)))), " theta "), string(17108, round(17115, get(17128, get(17122, v_m, "theta"), num(0L)), num(3L)))));
        GbPrint.print(plus(18067, plus(18057, plus(18028, "arma11 sigma2 ", string(18030, round(18037, get(18044, v_m, "sigma2"), num(4L)))), " llf "), string(18069, round(18076, get(18083, v_m, "llf"), num(3L)))));
        GbPrint.print(plus(19061, plus(19051, plus(19025, "arma11 aic ", string(19027, round(19034, get(19041, v_m, "aic"), num(3L)))), " bic "), string(19063, round(19070, get(19077, v_m, "bic"), num(3L)))));
        v_fc = Stats.armaForecast(v_m, v_y, num(3L));
        GbPrint.print(plus(24088, plus(24082, plus(24056, plus(24050, plus(24024, "arma11 fc ", string(24026, round(24033, get(24041, v_fc, num(0L)), num(4L)))), " "), string(24058, round(24065, get(24073, v_fc, num(1L)), num(4L)))), " "), string(24090, round(24097, get(24105, v_fc, num(2L)), num(4L)))));
        v_ai = Stats.arimaFit(v_y, num(1L), num(0L), num(1L));
        GbPrint.print(plus(28110, plus(28098, plus(28068, plus(28058, plus(28029, "arima101 const ", string(28031, round(28038, get(28046, v_ai, "const"), num(3L)))), " phi "), string(28070, round(28077, get(28089, get(28085, v_ai, "phi"), num(0L)), num(3L)))), " theta "), string(28112, round(28119, get(28133, get(28127, v_ai, "theta"), num(0L)), num(3L)))));
        v_afc = Stats.arimaForecast(v_ai, v_y, num(3L));
        GbPrint.print(plus(30092, plus(30086, plus(30059, plus(30053, plus(30026, "arima101 fc ", string(30028, round(30035, get(30044, v_afc, num(0L)), num(4L)))), " "), string(30061, round(30068, get(30077, v_afc, num(1L)), num(4L)))), " "), string(30094, round(30101, get(30110, v_afc, num(2L)), num(4L)))));
        GbPrint.print(plus(33020, "guard ", string(33022, Stats.armaFit(array(num(1L), num(2L), num(3L)), num(1L), num(1L)))));
    }

    static void stats_arima_test() {
        Object v_a1 = NOTHING;
        Object v_a2 = NOTHING;
        Object v_ai = NOTHING;
        Object v_aifc = NOTHING;
        Object v_cs = NOTHING;
        Object v_fc = NOTHING;
        Object v_y = NOTHING;
        v_y = array(number("10.0"), number("9.4207"), number("9.1071"), number("8.6507"), number("7.9906"), number("7.5848"), number("7.813"), number("8.4994"), number("9.0317"), number("8.9252"), number("8.2768"), number("7.681"), number("7.685"), number("8.2849"), number("8.9292"), number("9.0257"), number("8.4856"), number("7.8055"), number("7.6107"), number("8.0803"), number("8.7825"), number("9.0718"), number("8.6821"), number("7.9718"), number("7.5939"), number("7.8958"), number("8.6"), number("9.059"), number("8.8509"), number("8.1669"), number("7.636"), number("7.7462"), number("8.3962"), number("8.9885"), number("8.9784"), number("8.3752"), number("7.7336"), number("7.6433"), number("8.1875"), number("8.8657"));
        v_a1 = Stats.arFit(v_y, num(1L));
        GbPrint.print(plus(13144, plus(13136, plus(13106, plus(13093, plus(13063, plus(13053, plus(13024, "ar1 const ", string(13026, round(13033, get(13041, v_a1, "const"), num(6L)))), " phi "), string(13065, round(13072, get(13084, get(13080, v_a1, "phi"), num(0L)), num(6L)))), " sigma2 "), string(13108, round(13115, get(13123, v_a1, "sigma2"), num(6L)))), " n "), string(13146, get(13155, v_a1, "n"))));
        GbPrint.print(plus(14059, plus(14049, plus(14022, "ar1 aic ", string(14024, round(14031, get(14039, v_a1, "aic"), num(6L)))), " bic "), string(14061, round(14068, get(14076, v_a1, "bic"), num(6L)))));
        v_a2 = Stats.arFit(v_y, num(2L));
        GbPrint.print(plus(18099, plus(18093, plus(18063, plus(18053, plus(18024, "ar2 const ", string(18026, round(18033, get(18041, v_a2, "const"), num(6L)))), " phi "), string(18065, round(18072, get(18084, get(18080, v_a2, "phi"), num(0L)), num(6L)))), " "), string(18101, round(18108, get(18120, get(18116, v_a2, "phi"), num(1L)), num(6L)))));
        GbPrint.print(plus(19059, plus(19049, plus(19022, "ar2 aic ", string(19024, round(19031, get(19039, v_a2, "aic"), num(6L)))), " bic "), string(19061, round(19068, get(19076, v_a2, "bic"), num(6L)))));
        v_fc = Stats.arForecast(v_a2, v_y, num(4L));
        GbPrint.print(plus(23117, plus(23111, plus(23085, plus(23079, plus(23053, plus(23047, plus(23021, "ar2 fc ", string(23023, round(23030, get(23038, v_fc, num(0L)), num(6L)))), " "), string(23055, round(23062, get(23070, v_fc, num(1L)), num(6L)))), " "), string(23087, round(23094, get(23102, v_fc, num(2L)), num(6L)))), " "), string(23119, round(23126, get(23134, v_fc, num(3L)), num(6L)))));
        v_ai = Stats.arimaFit(v_y, num(1L), num(1L), num(0L));
        GbPrint.print(plus(27068, plus(27058, plus(27029, "arima110 const ", string(27031, round(27038, get(27046, v_ai, "const"), num(6L)))), " phi "), string(27070, round(27077, get(27089, get(27085, v_ai, "phi"), num(0L)), num(6L)))));
        v_aifc = Stats.arimaForecast(v_ai, v_y, num(3L));
        GbPrint.print(plus(29094, plus(29088, plus(29060, plus(29054, plus(29026, "arima110 fc ", string(29028, round(29035, get(29045, v_aifc, num(0L)), num(6L)))), " "), string(29062, round(29069, get(29079, v_aifc, num(1L)), num(6L)))), " "), string(29096, round(29103, get(29113, v_aifc, num(2L)), num(6L)))));
        v_cs = Stats.armaCssFit(v_y, num(1L), num(1L));
        GbPrint.print(plus(36147, plus(36137, plus(36105, plus(36093, plus(36063, plus(36053, plus(36024, "css const ", string(36026, round(36033, get(36041, v_cs, "const"), num(6L)))), " phi "), string(36065, round(36072, get(36084, get(36080, v_cs, "phi"), num(0L)), num(6L)))), " theta "), string(36107, round(36114, get(36128, get(36122, v_cs, "theta"), num(0L)), num(6L)))), " sse "), string(36149, round(36156, get(36164, v_cs, "sse"), num(6L)))));
        GbPrint.print(plus(39023, "guard_ar ", string(39025, Stats.arFit(array(num(1L), num(2L)), num(3L)))));
        GbPrint.print(plus(40024, "guard_fit ", string(40026, Stats.arimaFit(array(num(1L), num(2L), num(3L)), num(5L), num(0L), num(0L)))));
    }

    static void stats_cluster_test() {
        Object v_c = NOTHING;
        Object v_cl = NOTHING;
        Object v_cut = NOTHING;
        Object v_dh = NOTHING;
        Object v_dk = NOTHING;
        Object v_dp = NOTHING;
        Object v_hm = NOTHING;
        Object v_io = NOTHING;
        Object v_km = NOTHING;
        Object v_line = NOTHING;
        Object v_meth = NOTHING;
        Object v_methods = NOTHING;
        Object v_mi = NOTHING;
        Object v_obs = NOTHING;
        Object v_pc = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_s0 = NOTHING;
        Object v_s1 = NOTHING;
        Object v_s2 = NOTHING;
        Object v_zo = NOTHING;
        Stats.seedRandom((GbNumber) num(12345L));
        v_obs = array(num(10L), num(12L), num(11L), num(13L), num(12L), num(11L), num(100L), num(12L), num(10L), num(11L));
        v_zo = Stats.zscoreOutliers(v_obs, number("2.5"));
        GbPrint.print(plus(13094, plus(13082, plus(13059, plus(13049, plus(13025, "zscore idx ", string(13027, get(13044, get(13036, v_zo, "indices"), num(0L)))), " val "), string(13061, get(13077, get(13070, v_zo, "values"), num(0L)))), " score "), string(13096, round(13103, get(13118, get(13111, v_zo, "scores"), num(6L)), num(6L)))));
        GbPrint.print(plus(14107, plus(14095, plus(14066, plus(14054, plus(14026, "zscore mean ", string(14028, round(14035, get(14043, v_zo, "mean"), num(6L)))), " stdev "), string(14068, round(14075, get(14083, v_zo, "stdev"), num(6L)))), " count "), string(14109, len(14116, get(14122, v_zo, "indices")))));
        v_io = Stats.iqrOutliers(v_obs, number("1.5"));
        GbPrint.print(plus(16126, plus(16117, plus(16088, plus(16079, plus(16056, plus(16046, plus(16022, "iqr idx ", string(16024, get(16041, get(16033, v_io, "indices"), num(0L)))), " val "), string(16058, get(16074, get(16067, v_io, "values"), num(0L)))), " lo "), string(16090, round(16097, get(16105, v_io, "lower"), num(6L)))), " hi "), string(16128, round(16135, get(16143, v_io, "upper"), num(6L)))));
        v_dk = array(array(num(1L), num(1L)), array(number("1.5"), num(2L)), array(num(1L), number("0.5")), array(num(8L), num(8L)), array(num(9L), num(9L)), array(number("8.5"), number("7.5")), array(num(1L), num(8L)), array(number("1.5"), num(9L)), array(number("0.5"), number("8.5")));
        v_km = Stats.kmeans(v_dk, num(3L), num(100L));
        GbPrint.print(plus(21103, plus(21092, plus(21068, plus(21056, plus(21025, "km inertia ", string(21027, round(21034, get(21042, v_km, "inertia"), num(6L)))), " iters "), string(21070, get(21079, v_km, "iterations"))), " conv "), string(21105, get(21114, v_km, "converged"))));
        v_s0 = plus(23062, plus(23056, plus(23018, "grpA ", string(23020, equal(23040, get(23036, get(23029, v_km, "labels"), num(0L)), get(23051, get(23044, v_km, "labels"), num(1L))))), " "), string(23064, equal(23084, get(23080, get(23073, v_km, "labels"), num(1L)), get(23095, get(23088, v_km, "labels"), num(2L)))));
        v_s1 = plus(24062, plus(24056, plus(24018, "grpB ", string(24020, equal(24040, get(24036, get(24029, v_km, "labels"), num(3L)), get(24051, get(24044, v_km, "labels"), num(4L))))), " "), string(24064, equal(24084, get(24080, get(24073, v_km, "labels"), num(4L)), get(24095, get(24088, v_km, "labels"), num(5L)))));
        v_s2 = plus(25062, plus(25056, plus(25018, "grpC ", string(25020, equal(25040, get(25036, get(25029, v_km, "labels"), num(6L)), get(25051, get(25044, v_km, "labels"), num(7L))))), " "), string(25064, equal(25084, get(25080, get(25073, v_km, "labels"), num(7L)), get(25095, get(25088, v_km, "labels"), num(8L)))));
        GbPrint.print(plus(26031, plus(26025, plus(26020, plus(26014, v_s0, " "), v_s1), " "), v_s2));
        v_dh = array(array(num(0L), num(0L)), array(number("0.7"), number("1.3")), array(number("1.4"), number("0.5")), array(number("8.1"), number("8.7")), array(number("9.4"), number("7.2")), array(number("7.3"), number("9.5")), array(number("0.3"), number("8.2")), array(number("1.6"), number("9.6")), array(number("0.9"), number("7.1")));
        v_methods = array("single", "complete", "average");
        v_mi = num(0L);
        while (truth(32005, less(32014, v_mi, num(3L)))) {
            v_meth = get(33023, v_methods, v_mi);
            v_hm = Stats.hierarchical(v_dh, v_meth);
            v_line = v_meth;
            v_r = num(0L);
            while (truth(37009, less(37017, v_r, len(37019, get(37025, v_hm, "merges"))))) {
                v_row = get(38028, get(38021, v_hm, "merges"), v_r);
                v_line = plus(39105, plus(39078, plus(39072, plus(39055, plus(39049, plus(39032, plus(39025, v_line, " ["), string(39034, get(39044, v_row, num(0L)))), ","), string(39057, get(39067, v_row, num(1L)))), ","), string(39080, round(39087, get(39096, v_row, num(2L)), num(6L)))), "]");
                v_r = plus(40019, v_r, num(1L));
            }
            GbPrint.print(v_line);
            v_cut = Stats.cutTree(v_hm, num(3L));
            v_cl = "  cut3";
            v_c = num(0L);
            while (truth(46009, less(46017, v_c, len(46019, v_cut)))) {
                v_cl = plus(47027, plus(47021, v_cl, " "), string(47029, get(47039, v_cut, v_c)));
                v_c = plus(48019, v_c, num(1L));
            }
            GbPrint.print(v_cl);
            v_mi = plus(51017, v_mi, num(1L));
        }
        v_dp = array(array(number("2.5"), number("2.4")), array(number("0.5"), number("0.7")), array(number("2.2"), number("2.9")), array(number("1.9"), number("2.2")), array(number("3.1"), number("3.0")), array(number("2.3"), number("2.7")), array(number("2.0"), number("1.6")), array(number("1.0"), number("1.1")), array(number("1.5"), number("1.6")), array(number("1.1"), number("0.9")));
        v_pc = Stats.pca(v_dp, num(2L));
        GbPrint.print(plus(57060, plus(57054, plus(57023, "pca mean ", string(57025, round(57032, get(57045, get(57040, v_pc, "mean"), num(0L)), num(6L)))), " "), string(57062, round(57069, get(57082, get(57077, v_pc, "mean"), num(1L)), num(6L)))));
        GbPrint.print(plus(58073, plus(58067, plus(58022, "pca var ", string(58024, round(58031, get(58058, get(58039, v_pc, "explained_variance"), num(0L)), num(6L)))), " "), string(58075, round(58082, get(58109, get(58090, v_pc, "explained_variance"), num(1L)), num(6L)))));
        GbPrint.print(plus(59081, plus(59075, plus(59024, "pca ratio ", string(59026, round(59033, get(59066, get(59041, v_pc, "explained_variance_ratio"), num(0L)), num(6L)))), " "), string(59083, round(59090, get(59123, get(59098, v_pc, "explained_variance_ratio"), num(1L)), num(6L)))));
        GbPrint.print(plus(60070, plus(60064, plus(60024, "pca comp0 ", string(60026, round(60033, get(60055, get(60052, get(60041, v_pc, "components"), num(0L)), num(0L)), num(6L)))), " "), string(60072, round(60079, get(60101, get(60098, get(60087, v_pc, "components"), num(0L)), num(1L)), num(6L)))));
        GbPrint.print(plus(61070, plus(61064, plus(61024, "pca comp1 ", string(61026, round(61033, get(61055, get(61052, get(61041, v_pc, "components"), num(1L)), num(0L)), num(6L)))), " "), string(61072, round(61079, get(61101, get(61098, get(61087, v_pc, "components"), num(1L)), num(1L)), num(6L)))));
        GbPrint.print(plus(62067, plus(62061, plus(62025, "pca score0 ", string(62027, round(62034, get(62052, get(62049, get(62042, v_pc, "scores"), num(0L)), num(0L)), num(6L)))), " "), string(62069, round(62076, get(62094, get(62091, get(62084, v_pc, "scores"), num(0L)), num(1L)), num(6L)))));
        GbPrint.print(plus(63067, plus(63061, plus(63025, "pca score1 ", string(63027, round(63034, get(63052, get(63049, get(63042, v_pc, "scores"), num(1L)), num(0L)), num(6L)))), " "), string(63069, round(63076, get(63094, get(63091, get(63084, v_pc, "scores"), num(1L)), num(1L)), num(6L)))));
        GbPrint.print(plus(64067, plus(64061, plus(64025, "pca score2 ", string(64027, round(64034, get(64052, get(64049, get(64042, v_pc, "scores"), num(2L)), num(0L)), num(6L)))), " "), string(64069, round(64076, get(64094, get(64091, get(64084, v_pc, "scores"), num(2L)), num(1L)), num(6L)))));
        GbPrint.print(plus(67023, "guard_km ", string(67025, Stats.kmeans(v_dk, num(0L), num(10L)))));
        GbPrint.print(plus(68024, "guard_pca ", string(68026, Stats.pca(v_dp, num(5L)))));
        GbPrint.print(plus(69025, "guard_hier ", string(69027, Stats.hierarchical(v_dh, "ward"))));
    }

    static void stats_correlation_test() {
        Object v_b = NOTHING;
        Object v_cv = NOTHING;
        Object v_es = NOTHING;
        Object v_hg = NOTHING;
        Object v_kt = NOTHING;
        Object v_orr = NOTHING;
        Object v_pb = NOTHING;
        Object v_pc = NOTHING;
        Object v_sp = NOTHING;
        Object v_x = NOTHING;
        Object v_y = NOTHING;
        Object v_z = NOTHING;
        v_x = array(num(10L), num(8L), num(13L), num(9L), num(11L), num(14L), num(6L), num(4L), num(12L), num(7L), num(5L));
        v_y = array(number("8.04"), number("6.95"), number("7.58"), number("8.81"), number("8.33"), number("9.96"), number("7.24"), number("4.26"), number("10.84"), number("4.82"), number("5.68"));
        v_z = array(num(2L), num(1L), num(4L), num(3L), num(6L), num(5L), num(8L), num(7L), num(10L), num(9L), num(11L));
        v_sp = Stats.spearman(v_x, v_y);
        GbPrint.print(plus(12062, plus(12054, plus(12027, "spearman rho ", string(12029, round(12036, get(12044, v_sp, "rho"), num(6L)))), " p "), string(12064, round(12071, get(12079, v_sp, "p_value"), num(6L)))));
        v_kt = Stats.kendallTau(v_x, v_y);
        GbPrint.print(plus(15061, plus(15053, plus(15026, "kendall tau ", string(15028, round(15035, get(15043, v_kt, "tau"), num(6L)))), " p "), string(15063, round(15070, get(15078, v_kt, "p_value"), num(6L)))));
        v_pc = Stats.partialCorrelation(v_x, v_y, v_z);
        GbPrint.print(plus(18057, plus(18049, plus(18024, "partial r ", string(18026, round(18033, get(18041, v_pc, "r"), num(6L)))), " p "), string(18059, round(18066, get(18074, v_pc, "p_value"), num(6L)))));
        v_b = array(num(0L), num(1L), num(0L), num(1L), num(1L), num(0L), num(1L), num(0L), num(1L), num(0L), num(1L));
        v_pb = Stats.pointBiserial(v_b, v_y);
        GbPrint.print(plus(22054, plus(22046, plus(22021, "pbis r ", string(22023, round(22030, get(22038, v_pb, "r"), num(6L)))), " p "), string(22056, round(22063, get(22071, v_pb, "p_value"), num(6L)))));
        v_cv = Stats.cramersV(array(array(num(10L), num(20L), num(30L)), array(num(6L), num(9L), num(17L))));
        GbPrint.print(plus(25098, plus(25088, plus(25060, plus(25049, plus(25024, "cramers v ", string(25026, round(25033, get(25041, v_cv, "v"), num(6L)))), " chi2 "), string(25062, round(25069, get(25077, v_cv, "chi2"), num(6L)))), " dof "), string(25100, get(25109, v_cv, "dof"))));
        v_hg = Stats.hedgesG(array(num(20L), num(22L), num(19L), num(24L), num(25L)), array(num(18L), num(17L), num(15L), num(16L), num(19L)));
        GbPrint.print(plus(28056, plus(28048, plus(28023, "hedges d ", string(28025, round(28032, get(28040, v_hg, "d"), num(6L)))), " g "), string(28058, round(28065, get(28073, v_hg, "g"), num(6L)))));
        v_orr = Stats.oddsRatio(array(array(num(20L), num(30L)), array(num(15L), num(35L))));
        GbPrint.print(plus(31103, plus(31097, plus(31066, plus(31057, plus(31022, "odds or ", string(31024, round(31031, get(31040, v_orr, "odds_ratio"), num(6L)))), " ci "), string(31068, round(31075, get(31084, v_orr, "ci_low"), num(6L)))), " "), string(31105, round(31112, get(31121, v_orr, "ci_high"), num(6L)))));
        v_es = Stats.etaSquared(array(array(num(1L), num(2L), num(3L), num(4L)), array(num(3L), num(4L), num(5L), num(6L)), array(num(5L), num(6L), num(7L), num(9L))));
        GbPrint.print(plus(34065, plus(34053, plus(34018, "eta ", string(34020, round(34027, get(34035, v_es, "eta_squared"), num(6L)))), " omega "), string(34067, round(34074, get(34082, v_es, "omega_squared"), num(6L)))));
        GbPrint.print(plus(37024, "guard_len ", string(37026, Stats.spearman(array(num(1L), num(2L), num(3L)), array(num(1L), num(2L))))));
        GbPrint.print(plus(38026, "guard_small ", string(38028, Stats.partialCorrelation(array(num(1L), num(2L), num(3L)), array(num(1L), num(2L), num(3L)), array(num(1L), num(2L), num(3L))))));
        GbPrint.print(plus(39023, "guard_or ", string(39025, Stats.oddsRatio(array(array(num(1L), num(0L)), array(num(3L), num(4L)))))));
    }

    static void stats_econ_test() {
        Object v_ad = NOTHING;
        Object v_adct = NOTHING;
        Object v_al = NOTHING;
        Object v_asset = NOTHING;
        Object v_bp = NOTHING;
        Object v_cp = NOTHING;
        Object v_e = NOTHING;
        Object v_lb = NOTHING;
        Object v_md = NOTHING;
        Object v_mkt = NOTHING;
        Object v_nw = NOTHING;
        Object v_prices = NOTHING;
        Object v_reg = NOTHING;
        Object v_sr = NOTHING;
        Object v_x = NOTHING;
        Object v_xx = NOTHING;
        Object v_yy = NOTHING;
        v_x = array(number("10.0"), number("10.5"), number("10.2"), number("10.8"), number("11.0"), number("10.6"), number("11.3"), number("11.1"), number("11.6"), number("11.4"), number("12.0"), number("11.8"), number("12.3"), number("12.1"), number("12.6"), number("12.4"), number("13.0"), number("12.7"), number("13.2"), number("13.5"), number("13.1"), number("13.8"), number("13.6"), number("14.1"), number("14.4"));
        v_ad = Stats.adfTest(v_x, num(1L), "c");
        GbPrint.print(plus(10109, plus(10097, plus(10066, plus(10058, plus(10025, "adf_c stat ", string(10027, round(10034, get(10042, v_ad, "statistic"), num(4L)))), " p "), string(10068, round(10075, get(10083, v_ad, "p_value"), num(4L)))), " crit5 "), string(10111, round(10118, get(10126, v_ad, "crit_5"), num(3L)))));
        v_adct = Stats.adfTest(v_x, num(1L), "ct");
        GbPrint.print(plus(12069, plus(12061, plus(12026, "adf_ct stat ", string(12028, round(12035, get(12045, v_adct, "statistic"), num(4L)))), " p "), string(12071, round(12078, get(12088, v_adct, "p_value"), num(5L)))));
        v_e = array(number("0.5"), number("-0.3"), number("0.2"), number("-0.6"), number("0.4"), number("-0.1"), number("0.3"), number("-0.5"), number("0.6"), number("-0.2"), number("0.1"), number("-0.4"), number("0.5"), number("-0.3"), number("0.25"), number("-0.15"), number("0.35"), number("-0.45"), number("0.55"), number("-0.25"));
        v_lb = Stats.ljungBox(v_e, num(4L));
        GbPrint.print(plus(17067, plus(17059, plus(17026, "ljung_box Q ", string(17028, round(17035, get(17043, v_lb, "statistic"), num(3L)))), " p "), string(17069, round(17076, get(17084, v_lb, "p_value"), num(6L)))));
        GbPrint.print(plus(18028, "durbin_watson ", string(18030, round(18037, Stats.durbinWatson(v_e), num(4L)))));
        v_al = Stats.archLm(v_e, num(2L));
        GbPrint.print(plus(20068, plus(20060, plus(20027, "arch_lm stat ", string(20029, round(20036, get(20044, v_al, "statistic"), num(4L)))), " p "), string(20070, round(20077, get(20085, v_al, "p_value"), num(4L)))));
        v_yy = array(number("2.1"), number("3.4"), number("2.8"), number("4.1"), number("3.0"), number("5.2"), number("3.3"), number("4.8"), number("2.5"), number("3.9"), number("4.4"), number("5.5"), number("4.0"), number("5.8"), number("4.6"), number("6.1"));
        v_xx = array(number("1.0"), number("2.0"), number("1.5"), number("3.0"), number("2.2"), number("3.5"), number("1.8"), number("3.1"), number("1.2"), number("2.7"), number("2.9"), number("3.8"), number("2.4"), number("4.0"), number("3.2"), number("4.3"));
        v_reg = Stats.ols(v_yy, array(v_xx));
        v_bp = Stats.breuschPagan(get(26033, v_reg, "residuals"), array(v_xx));
        GbPrint.print(plus(27074, plus(27066, plus(27033, "breusch_pagan stat ", string(27035, round(27042, get(27050, v_bp, "statistic"), num(4L)))), " p "), string(27076, round(27083, get(27091, v_bp, "p_value"), num(4L)))));
        v_nw = Stats.neweyWest(v_yy, array(v_xx), num(2L));
        GbPrint.print(plus(29077, plus(29067, plus(29028, "newey_west b1 ", string(29030, round(29037, get(29058, get(29045, v_nw, "coefficients"), num(1L)), num(4L)))), " se1 "), string(29079, round(29086, get(29105, get(29094, v_nw, "std_errors"), num(1L)), num(4L)))));
        v_prices = array(number("100.0"), number("102.0"), number("101.0"), number("105.0"), number("103.0"), number("108.0"), number("107.0"), number("110.0"), number("106.0"), number("112.0"), number("111.0"), number("115.0"));
        v_sr = Stats.simpleReturns(v_prices);
        GbPrint.print(plus(34021, "cumret ", string(34023, round(34030, Stats.cumulativeReturn(v_sr), num(4L)))));
        GbPrint.print(plus(35021, "sharpe ", string(35023, round(35030, Stats.sharpeRatio(v_sr, number("0.0"), num(252L)), num(3L)))));
        GbPrint.print(plus(36022, "sortino ", string(36024, round(36031, Stats.sortinoRatio(v_sr, number("0.0"), num(252L)), num(3L)))));
        v_md = Stats.maxDrawdown(v_prices);
        GbPrint.print(plus(38069, plus(38056, plus(38020, "maxdd ", string(38022, round(38029, get(38037, v_md, "max_drawdown"), num(4L)))), " trough "), string(38071, get(38080, v_md, "trough"))));
        GbPrint.print(plus(39023, "var_hist ", string(39025, round(39032, Stats.valueAtRisk(v_sr, number("0.05"), "historical"), num(4L)))));
        GbPrint.print(plus(40023, "var_norm ", string(40025, round(40032, Stats.valueAtRisk(v_sr, number("0.05"), "normal"), num(4L)))));
        GbPrint.print(plus(41019, "cvar ", string(41021, round(41028, Stats.cvar(v_sr, number("0.25")), num(4L)))));
        v_asset = array(number("0.02"), number("-0.01"), number("0.03"), number("0.01"), number("-0.02"), number("0.04"), number("0.00"), number("0.02"), number("-0.03"), number("0.05"), number("0.01"), number("0.02"));
        v_mkt = array(number("0.01"), number("-0.005"), number("0.02"), number("0.008"), number("-0.01"), number("0.025"), number("0.002"), number("0.012"), number("-0.02"), number("0.03"), number("0.005"), number("0.015"));
        v_cp = Stats.capm(v_asset, v_mkt, number("0.001"));
        GbPrint.print(plus(47102, plus(47093, plus(47065, plus(47054, plus(47025, "capm alpha ", string(47027, round(47034, get(47042, v_cp, "alpha"), num(5L)))), " beta "), string(47067, round(47074, get(47082, v_cp, "beta"), num(4L)))), " r2 "), string(47104, round(47111, get(47119, v_cp, "r_squared"), num(4L)))));
    }

    static void stats_expdesign_test() {
        Object v_aw = NOTHING;
        Object v_cells = NOTHING;
        Object v_fr = NOTHING;
        Object v_groups = NOTHING;
        Object v_i = NOTHING;
        Object v_ra = NOTHING;
        Object v_rm = NOTHING;
        Object v_row = NOTHING;
        Object v_tk = NOTHING;
        v_cells = array(array(array(num(12L), num(14L), num(11L)), array(num(20L), num(19L), num(22L)), array(num(15L), num(16L), num(14L))), array(array(num(18L), num(17L), num(19L)), array(num(25L), num(24L), num(26L)), array(num(21L), num(20L), num(23L))));
        v_aw = Stats.anovaTwoway(v_cells);
        GbPrint.print(plus(11068, plus(11060, plus(11025, "twoway A f ", string(11027, round(11034, get(11044, get(11042, v_aw, "a"), "statistic"), num(6L)))), " p "), string(11070, round(11077, get(11087, get(11085, v_aw, "a"), "p_value"), num(6L)))));
        GbPrint.print(plus(12068, plus(12060, plus(12025, "twoway B f ", string(12027, round(12034, get(12044, get(12042, v_aw, "b"), "statistic"), num(6L)))), " p "), string(12070, round(12077, get(12087, get(12085, v_aw, "b"), "p_value"), num(6L)))));
        GbPrint.print(plus(13079, plus(13071, plus(13026, "twoway AB f ", string(13028, round(13035, get(13055, get(13043, v_aw, "interaction"), "statistic"), num(6L)))), " p "), string(13081, round(13088, get(13108, get(13096, v_aw, "interaction"), "p_value"), num(6L)))));
        v_rm = array(array(num(10L), num(12L), num(13L)), array(num(9L), num(11L), num(11L)), array(num(11L), num(12L), num(15L)), array(num(8L), num(10L), num(11L)), array(num(12L), num(13L), num(14L)));
        v_ra = Stats.anovaRepeated(v_rm);
        GbPrint.print(plus(18156, plus(18145, plus(18114, plus(18106, plus(18089, plus(18079, plus(18062, plus(18052, plus(18019, "rm f ", string(18021, round(18028, get(18036, v_ra, "statistic"), num(6L)))), " df1 "), string(18064, get(18073, v_ra, "df1"))), " df2 "), string(18091, get(18100, v_ra, "df2"))), " p "), string(18116, round(18123, get(18131, v_ra, "p_value"), num(6L)))), " peta "), string(18158, round(18165, get(18173, v_ra, "partial_eta2"), num(6L)))));
        v_fr = Stats.friedman(v_rm);
        GbPrint.print(plus(22094, plus(22086, plus(22070, plus(22061, plus(22028, "friedman stat ", string(22030, round(22037, get(22045, v_fr, "statistic"), num(6L)))), " df "), string(22072, get(22081, v_fr, "df"))), " p "), string(22096, round(22103, get(22111, v_fr, "p_value"), num(6L)))));
        v_groups = array(array(num(24L), num(26L), num(25L), num(23L), num(27L)), array(num(30L), num(31L), num(29L), num(32L), num(28L)), array(num(20L), num(22L), num(19L), num(21L), num(23L)));
        v_tk = Stats.tukeyHsd(v_groups);
        v_i = num(0L);
        while (truth(28005, less(28013, v_i, len(28015, v_tk)))) {
            v_row = get(29017, v_tk, v_i);
            GbPrint.print(plus(30247, plus(30234, plus(30202, plus(30196, plus(30165, plus(30156, plus(30126, plus(30115, plus(30081, plus(30072, plus(30051, plus(30045, plus(30024, "tukey ", string(30026, get(30036, v_row, "group1"))), "-"), string(30053, get(30063, v_row, "group2"))), " md "), string(30083, round(30090, get(30099, v_row, "mean_diff"), num(6L)))), " padj "), string(30128, round(30135, get(30144, v_row, "p_adj"), num(6L)))), " ci "), string(30167, round(30174, get(30183, v_row, "ci_low"), num(6L)))), " "), string(30204, round(30211, get(30220, v_row, "ci_high"), num(6L)))), " reject "), string(30249, get(30259, v_row, "reject"))));
            v_i = plus(31015, v_i, num(1L));
        }
        GbPrint.print(plus(35027, "guard_twoway ", string(35029, Stats.anovaTwoway(array(array(array(num(1L), num(2L)), array(num(3L), num(4L))))))));
        GbPrint.print(plus(36023, "guard_rm ", string(36025, Stats.anovaRepeated(array(array(num(1L), num(2L), num(3L)))))));
        GbPrint.print(plus(37026, "guard_tukey ", string(37028, Stats.tukeyHsd(array(array(num(1L), num(2L), num(3L)))))));
    }

    static void stats_garch_test() {
        Object v_g = NOTHING;
        Object v_r = NOTHING;
        v_r = array(number("1.5643"), number("0.587"), number("-1.4063"), number("-0.3222"), number("1.5144"), number("0.5452"), number("0.4427"), number("2.5246"), number("3.2812"), number("0.4447"), number("3.2305"), number("-2.6783"), number("-3.2057"), number("2.2882"), number("-0.0262"), number("1.592"), number("1.4302"), number("0.3466"), number("1.6008"), number("0.7352"), number("-1.7596"), number("0.8432"), number("0.7755"), number("3.0786"), number("-1.2661"), number("0.5268"), number("-0.1322"), number("0.3108"), number("2.7417"), number("1.0557"), number("-0.1507"), number("0.707"), number("1.482"), number("-0.7545"), number("0.1645"), number("2.3767"), number("1.6198"), number("0.4419"), number("-0.0902"), number("0.3155"), number("-1.2834"), number("1.6709"), number("0.9244"), number("0.6656"), number("-0.9913"), number("-0.3596"), number("1.1093"), number("0.7971"), number("-0.0528"), number("1.0494"), number("1.5006"), number("-0.2288"), number("-0.0678"), number("-0.4143"), number("-0.724"), number("1.3742"), number("1.0587"), number("0.8634"), number("-0.7246"), number("-0.6352"), number("0.425"), number("0.0576"), number("0.6256"), number("-0.2098"), number("1.1628"), number("2.3146"), number("2.259"), number("2.4776"), number("0.5946"), number("1.6688"), number("0.0228"), number("1.6215"), number("0.0382"), number("-0.0759"), number("-0.2381"), number("1.2878"), number("0.8068"), number("0.7011"), number("-0.6921"), number("0.6535"), number("-1.01"), number("2.1585"), number("0.3417"), number("0.7245"), number("0.383"), number("-1.2013"), number("-1.1057"), number("0.4651"), number("2.2622"), number("-0.9087"), number("-0.4074"), number("0.4405"), number("-1.5324"), number("-1.743"), number("-0.0945"), number("0.4374"), number("-0.0136"), number("2.4355"), number("0.278"), number("0.964"), number("2.4773"), number("2.7809"), number("-1.8273"), number("-0.0921"), number("2.2357"), number("-1.5894"), number("-0.9575"), number("-1.5216"), number("-1.6842"), number("-1.3854"), number("0.7961"), number("2.5033"), number("2.9732"), number("0.5204"), number("-2.6761"), number("0.3969"), number("-0.0797"), number("1.0698"), number("0.3029"), number("-2.1069"), number("1.1626"), number("-2.6554"), number("-0.7101"), number("1.0272"), number("1.0605"), number("2.8864"), number("-3.3312"), number("1.163"), number("1.7668"), number("-0.079"), number("1.5666"), number("-1.2732"), number("1.5625"), number("1.34"), number("-0.9695"), number("-0.4935"), number("0.2258"), number("-0.3998"), number("1.8933"), number("0.7355"), number("2.1844"), number("2.0675"), number("0.5829"), number("0.2497"), number("-0.6725"), number("-0.499"), number("-0.4845"), number("0.9232"), number("-0.5367"), number("0.5923"), number("0.7172"), number("-0.0403"), number("0.3014"), number("1.9953"), number("2.2902"), number("-0.4485"), number("0.2666"), number("0.0711"), number("0.192"), number("2.1603"), number("1.3035"), number("1.9525"), number("2.6327"), number("-0.0873"), number("0.2597"), number("0.5496"), number("1.7054"), number("0.3916"), number("1.2382"), number("1.8142"), number("1.8506"), number("1.0338"), number("-0.4139"), number("-1.2887"), number("1.8946"), number("1.0791"), number("-0.6485"), number("-0.1202"), number("-0.0348"), number("-1.4357"), number("0.8192"), number("-0.457"), number("0.1457"), number("1.3574"), number("0.3903"), number("1.0997"), number("0.9574"), number("0.5335"), number("0.55"), number("2.3549"), number("0.3063"), number("2.2819"), number("-0.5954"), number("1.3755"), number("0.7023"), number("-0.3299"), number("-2.4833"), number("2.7944"), number("-1.2842"), number("-1.0062"), number("0.7011"), number("0.5838"), number("0.8871"), number("0.1636"), number("-1.3978"), number("1.6702"), number("-0.7088"), number("0.7965"), number("1.2284"), number("1.9574"), number("0.224"), number("0.1295"), number("0.2275"), number("-1.5808"), number("-0.4577"), number("-0.7545"), number("-0.947"), number("0.7158"), number("0.117"), number("2.3885"), number("2.4105"), number("-2.0703"), number("0.6877"), number("-0.9498"), number("1.3046"), number("0.7204"), number("1.7334"), number("0.9107"), number("1.463"), number("0.1279"), number("-2.5035"), number("-1.2661"), number("-0.7965"), number("-0.2308"), number("-0.9467"), number("2.8359"), number("0.2403"), number("2.3931"), number("-0.0099"), number("2.8727"), number("-1.3639"), number("1.4476"), number("-1.5224"), number("1.1954"), number("2.881"), number("-2.125"), number("-1.006"), number("0.9149"), number("0.2031"), number("-1.5656"), number("2.3148"), number("0.5831"), number("2.4378"), number("0.9919"), number("-1.1911"), number("-0.216"), number("2.4704"), number("-1.563"), number("-0.223"), number("1.3909"), number("1.9531"), number("1.6855"), number("-1.5774"), number("3.6082"), number("0.2171"), number("0.5198"), number("0.4954"), number("0.1658"), number("-0.8246"), number("0.0529"), number("2.229"), number("-1.3538"), number("-2.9551"), number("1.428"), number("1.0593"), number("1.6424"), number("3.1333"), number("-0.707"), number("0.7856"), number("1.2651"), number("2.2969"), number("2.0328"), number("-0.7595"), number("-1.5227"), number("0.0827"), number("-1.8417"), number("2.2332"), number("-0.121"), number("-0.0332"), number("-0.7693"), number("2.6493"), number("0.9321"), number("-0.0881"), number("1.3347"), number("0.3868"), number("1.2488"), number("2.1202"), number("0.1602"), number("1.1293"), number("1.0701"));
        v_g = Stats.garchFit(v_r);
        GbPrint.print(plus(14139, plus(14128, plus(14100, plus(14088, plus(14060, plus(14048, plus(14023, "garch mu ", string(14025, round(14032, get(14039, v_g, "mu"), num(3L)))), " omega "), string(14062, round(14069, get(14076, v_g, "omega"), num(3L)))), " alpha "), string(14102, round(14109, get(14116, v_g, "alpha"), num(3L)))), " beta "), string(14141, round(14148, get(14155, v_g, "beta"), num(3L)))));
        GbPrint.print(plus(15072, plus(15062, plus(15028, "garch persist ", string(15030, round(15037, get(15044, v_g, "persistence"), num(3L)))), " llf "), string(15074, round(15081, get(15088, v_g, "llf"), num(2L)))));
        GbPrint.print(plus(18020, "guard ", string(18022, Stats.garchFit(array(num(1L), num(2L), num(3L))))));
    }

    static void stats_glm_factors_test() {
        Object v_d = NOTHING;
        Object v_g = NOTHING;
        Object v_m = NOTHING;
        Object v_mi = NOTHING;
        Object v_x1 = NOTHING;
        Object v_xB = NOTHING;
        Object v_xC = NOTHING;
        Object v_y = NOTHING;
        v_x1 = array(number("0.001"), number("-0.29"), number("-1.116"), number("-0.013"), number("-0.378"), number("-0.481"), number("-1.517"), number("-0.491"), number("-0.241"), number("-0.648"), number("0.636"), number("1.74"), number("0.297"), number("0.708"), number("1.823"), number("0.431"), number("1.543"), number("-0.901"), number("-0.137"), number("1.298"), number("0.675"), number("0.032"), number("0.918"), number("0.381"), number("0.516"), number("-0.355"), number("0.209"), number("0.328"), number("-0.498"), number("-2.092"), number("-0.083"), number("2.455"), number("-2.672"), number("-0.913"), number("-0.227"), number("0.269"), number("1.13"), number("1.042"), number("1.304"), number("1.389"), number("-0.656"), number("-0.056"), number("-0.5"), number("0.436"), number("-0.376"), number("-0.923"), number("1.917"), number("-0.15"), number("-0.639"), number("0.825"), number("-1.211"), number("-0.503"), number("-0.702"), number("-1.974"), number("-2.656"), number("-0.058"), number("-0.656"), number("-0.662"), number("0.769"), number("-0.899"));
        v_g = array("A", "C", "C", "B", "C", "C", "A", "B", "A", "B", "A", "B", "C", "B", "C", "C", "B", "C", "B", "C", "B", "A", "A", "C", "A", "B", "C", "A", "B", "B", "C", "C", "C", "A", "B", "A", "C", "A", "A", "B", "C", "A", "C", "A", "B", "C", "A", "B", "B", "B", "B", "A", "C", "B", "B", "A", "C", "C", "B", "A");
        v_y = array(number("1.716"), number("0.393"), number("-0.786"), number("3.275"), number("0.252"), number("-0.056"), number("0.083"), number("2.451"), number("1.938"), number("2.229"), number("2.665"), number("6.746"), number("0.822"), number("3.599"), number("3.091"), number("0.918"), number("5.026"), number("-0.728"), number("2.084"), number("2.926"), number("3.126"), number("1.036"), number("2.826"), number("1.068"), number("3.505"), number("2.158"), number("1.402"), number("3.246"), number("2.781"), number("-0.319"), number("0.605"), number("4.481"), number("-3.399"), number("0.606"), number("2.88"), number("2.42"), number("1.477"), number("3.937"), number("3.98"), number("5.179"), number("-0.489"), number("1.601"), number("-0.521"), number("2.672"), number("2.131"), number("-0.358"), number("4.594"), number("3.077"), number("2.267"), number("3.981"), number("1.223"), number("1.526"), number("0.396"), number("-0.785"), number("-1.361"), number("1.892"), number("-0.822"), number("-0.701"), number("4.158"), number("0.703"));
        v_d = Stats.dummyCode(v_g);
        GbPrint.print(plus(14085, plus(14075, plus(14061, plus(14055, plus(14041, plus(14035, plus(14021, "levels ", get(14031, get(14024, v_d, "levels"), num(0L))), " "), get(14051, get(14044, v_d, "levels"), num(1L))), " "), get(14071, get(14064, v_d, "levels"), num(2L))), " ref "), get(14088, v_d, "reference")));
        v_m = Stats.ols(v_y, array(v_x1, get(18036, get(18028, v_d, "columns"), num(0L)), get(18050, get(18042, v_d, "columns"), num(1L))));
        GbPrint.print(plus(19160, plus(19152, plus(19114, plus(19106, plus(19068, plus(19059, plus(19021, "main b ", string(19023, round(19030, get(19050, get(19037, v_m, "coefficients"), num(0L)), num(4L)))), " x1 "), string(19070, round(19077, get(19097, get(19084, v_m, "coefficients"), num(1L)), num(4L)))), " B "), string(19116, round(19123, get(19143, get(19130, v_m, "coefficients"), num(2L)), num(4L)))), " C "), string(19162, round(19169, get(19189, get(19176, v_m, "coefficients"), num(3L)), num(4L)))));
        GbPrint.print(plus(20022, "main r2 ", string(20024, round(20031, get(20038, v_m, "r_squared"), num(4L)))));
        v_xB = Stats.interaction(v_x1, get(25041, get(25033, v_d, "columns"), num(0L)));
        v_xC = Stats.interaction(v_x1, get(26041, get(26033, v_d, "columns"), num(1L)));
        v_mi = Stats.ols(v_y, array(v_x1, get(27037, get(27029, v_d, "columns"), num(0L)), get(27051, get(27043, v_d, "columns"), num(1L)), v_xB, v_xC));
        GbPrint.print(plus(28163, plus(28155, plus(28116, plus(28108, plus(28069, plus(28060, plus(28021, "intr b ", string(28023, round(28030, get(28051, get(28038, v_mi, "coefficients"), num(0L)), num(4L)))), " x1 "), string(28071, round(28078, get(28099, get(28086, v_mi, "coefficients"), num(1L)), num(4L)))), " B "), string(28118, round(28125, get(28146, get(28133, v_mi, "coefficients"), num(2L)), num(4L)))), " C "), string(28165, round(28172, get(28193, get(28180, v_mi, "coefficients"), num(3L)), num(4L)))));
        GbPrint.print(plus(29120, plus(29111, plus(29072, plus(29062, plus(29023, "intr x1B ", string(29025, round(29032, get(29053, get(29040, v_mi, "coefficients"), num(4L)), num(4L)))), " x1C "), string(29074, round(29081, get(29102, get(29089, v_mi, "coefficients"), num(5L)), num(4L)))), " r2 "), string(29122, round(29129, get(29137, v_mi, "r_squared"), num(4L)))));
        GbPrint.print(plus(32026, "guard_dummy ", string(32028, Stats.dummyCode(array("A", "A")))));
        GbPrint.print(plus(33025, "guard_intr ", string(33027, Stats.interaction(array(num(1L), num(2L)), array(num(1L))))));
    }

    static void stats_glm_test() {
        Object v_ci = NOTHING;
        Object v_lg = NOTHING;
        Object v_me = NOTHING;
        Object v_mn = NOTHING;
        Object v_nb = NOTHING;
        Object v_orl = NOTHING;
        Object v_orr = NOTHING;
        Object v_pb = NOTHING;
        Object v_pme = NOTHING;
        Object v_x1 = NOTHING;
        Object v_x2 = NOTHING;
        Object v_yb = NOTHING;
        Object v_yc = NOTHING;
        Object v_ym = NOTHING;
        Object v_yo = NOTHING;
        v_x1 = array(number("0.4412"), number("-0.3309"), number("2.4308"), number("-0.2521"), number("0.1096"), number("1.5825"), number("-0.9092"), number("-0.5916"), number("0.1876"), number("-0.3299"), number("-1.1928"), number("-0.2049"), number("-0.3588"), number("0.6035"), number("-1.6648"), number("-0.7002"), number("1.1514"), number("1.8573"), number("-1.5112"), number("0.6448"), number("-0.9806"), number("-0.8569"), number("-0.8719"), number("-0.4225"), number("0.9964"), number("0.7124"), number("0.0591"), number("-0.3633"), number("0.0033"), number("-0.1059"), number("0.7931"), number("-0.6316"), number("-0.0062"), number("-0.1011"), number("-0.0523"), number("0.2492"), number("0.1977"), number("1.3348"), number("-0.0869"), number("1.5615"), number("-0.3059"), number("-0.4777"), number("0.1007"), number("0.3554"), number("0.2696"), number("1.292"), number("1.1393"), number("0.4944"), number("-0.3363"), number("-0.1006"), number("1.4134"), number("0.2213"), number("-1.3108"), number("-0.6896"), number("-0.5775"), number("1.1522"), number("-0.1072"), number("2.2601"), number("0.6566"), number("0.1248"), number("-0.4357"), number("0.9722"), number("-0.2407"), number("-0.8241"), number("0.5681"), number("0.0128"), number("1.1891"), number("-0.0736"), number("-2.8597"), number("0.7894"), number("-1.8777"), number("1.5388"), number("1.8214"), number("-0.427"), number("-1.1647"), number("-1.3971"), number("0.8727"), number("-0.2021"), number("-0.5984"), number("-0.2434"));
        v_x2 = array(number("1.0534"), number("1.3217"), number("1.786"), number("1.9303"), number("1.5399"), number("1.5182"), number("1.4201"), number("1.4031"), number("1.5347"), number("1.9487"), number("0.7474"), number("0.1661"), number("0.4793"), number("0.443"), number("0.7272"), number("1.6206"), number("0.1202"), number("0.8995"), number("1.6263"), number("0.5285"), number("0.1268"), number("0.4842"), number("0.1701"), number("1.6156"), number("0.3405"), number("0.3907"), number("1.6293"), number("1.6206"), number("1.1787"), number("1.8295"), number("0.1196"), number("1.93"), number("1.142"), number("0.605"), number("1.6514"), number("1.3188"), number("1.973"), number("0.215"), number("1.1618"), number("0.9457"), number("1.3045"), number("0.4837"), number("0.0623"), number("1.0885"), number("0.7294"), number("1.7847"), number("0.9187"), number("0.8373"), number("1.2658"), number("1.0544"), number("1.9224"), number("1.578"), number("0.9934"), number("0.4223"), number("1.208"), number("1.4972"), number("1.5117"), number("1.987"), number("0.437"), number("0.8513"), number("0.8477"), number("0.6373"), number("0.7307"), number("0.9559"), number("1.0842"), number("0.5305"), number("0.2687"), number("0.6038"), number("0.273"), number("0.6354"), number("1.3584"), number("1.2027"), number("1.9945"), number("1.1218"), number("1.0975"), number("1.2847"), number("1.4536"), number("1.2316"), number("1.177"), number("1.21"));
        v_yb = array(num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(0L), num(1L), num(1L), num(1L), num(0L), num(1L), num(0L), num(1L), num(0L), num(0L), num(1L), num(1L), num(1L), num(0L), num(0L), num(0L), num(1L), num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(0L), num(0L), num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L), num(0L), num(1L), num(1L), num(0L), num(1L), num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(1L), num(0L), num(0L), num(1L), num(0L), num(1L), num(1L), num(1L), num(0L), num(0L), num(1L), num(0L), num(0L), num(1L));
        v_yc = array(num(0L), num(0L), num(2L), num(0L), num(1L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(2L), num(0L), num(2L), num(0L), num(0L), num(1L), num(1L), num(0L), num(2L), num(0L), num(0L), num(0L), num(1L), num(6L), num(3L), num(4L), num(0L), num(0L), num(1L), num(2L), num(0L), num(1L), num(1L), num(2L), num(0L), num(0L), num(3L), num(0L), num(2L), num(0L), num(0L), num(2L), num(2L), num(0L), num(0L), num(2L), num(2L), num(0L), num(2L), num(4L), num(0L), num(0L), num(0L), num(0L), num(2L), num(2L), num(4L), num(3L), num(1L), num(0L), num(0L), num(1L), num(0L), num(1L), num(4L), num(4L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(1L));
        v_yo = array(num(1L), num(0L), num(2L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(2L), num(0L), num(2L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(2L), num(0L), num(0L), num(2L), num(0L), num(0L), num(0L), num(2L), num(0L), num(0L), num(1L), num(0L), num(2L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(1L), num(0L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L));
        v_ym = array(num(2L), num(2L), num(1L), num(2L), num(2L), num(0L), num(2L), num(0L), num(2L), num(2L), num(0L), num(1L), num(0L), num(1L), num(2L), num(2L), num(0L), num(1L), num(2L), num(1L), num(2L), num(2L), num(1L), num(2L), num(1L), num(2L), num(2L), num(0L), num(1L), num(0L), num(1L), num(2L), num(2L), num(2L), num(2L), num(0L), num(0L), num(1L), num(1L), num(1L), num(2L), num(0L), num(0L), num(0L), num(2L), num(0L), num(2L), num(0L), num(2L), num(0L), num(2L), num(0L), num(2L), num(1L), num(2L), num(1L), num(2L), num(2L), num(2L), num(2L), num(2L), num(1L), num(1L), num(1L), num(0L), num(0L), num(1L), num(0L), num(2L), num(1L), num(1L), num(1L), num(0L), num(0L), num(0L), num(2L), num(0L), num(1L), num(2L), num(1L));
        v_lg = Stats.logisticRegression(v_yb, array(v_x1, v_x2));
        GbPrint.print(plus(18025, "logit prsq ", string(18027, round(18034, get(18042, v_lg, "pseudo_r2"), num(5L)))));
        v_orr = Stats.oddsRatios(v_lg, number("0.95"));
        GbPrint.print(plus(20111, plus(20105, plus(20071, plus(20062, plus(20024, "logit or1 ", string(20026, round(20033, get(20045, get(20042, v_orr, num(1L)), "odds_ratio"), num(4L)))), " ci "), string(20073, round(20080, get(20092, get(20089, v_orr, num(1L)), "ci_low"), num(4L)))), " "), string(20113, round(20120, get(20132, get(20129, v_orr, num(1L)), "ci_high"), num(4L)))));
        v_ci = Stats.confInt(v_lg, number("0.95"));
        GbPrint.print(plus(22060, plus(22054, plus(22024, "logit ci1 ", string(22026, round(22033, get(22044, get(22041, v_ci, num(1L)), "low"), num(4L)))), " "), string(22062, round(22069, get(22080, get(22077, v_ci, num(1L)), "high"), num(4L)))));
        v_me = Stats.marginalEffects(v_lg, array(v_x1, v_x2));
        GbPrint.print(plus(26150, plus(26144, plus(26107, plus(26098, plus(26064, plus(26058, plus(26024, "logit ame ", string(26026, round(26033, get(26049, get(26041, v_me, "effects"), num(0L)), num(5L)))), " "), string(26066, round(26073, get(26089, get(26081, v_me, "effects"), num(1L)), num(5L)))), " se "), string(26109, round(26116, get(26135, get(26124, v_me, "std_errors"), num(0L)), num(5L)))), " "), string(26152, round(26159, get(26178, get(26167, v_me, "std_errors"), num(1L)), num(5L)))));
        v_pb = Stats.probitRegression(v_yb, array(v_x1, v_x2));
        GbPrint.print(plus(31113, plus(31107, plus(31068, plus(31062, plus(31023, "probit b ", string(31025, round(31032, get(31053, get(31040, v_pb, "coefficients"), num(0L)), num(4L)))), " "), string(31070, round(31077, get(31098, get(31085, v_pb, "coefficients"), num(1L)), num(4L)))), " "), string(31115, round(31122, get(31143, get(31130, v_pb, "coefficients"), num(2L)), num(4L)))));
        GbPrint.print(plus(32110, plus(32104, plus(32067, plus(32061, plus(32024, "probit se ", string(32026, round(32033, get(32052, get(32041, v_pb, "std_errors"), num(0L)), num(4L)))), " "), string(32069, round(32076, get(32095, get(32084, v_pb, "std_errors"), num(1L)), num(4L)))), " "), string(32112, round(32119, get(32138, get(32127, v_pb, "std_errors"), num(2L)), num(4L)))));
        GbPrint.print(plus(33072, plus(33062, plus(33024, "probit ll ", string(33026, round(33033, get(33041, v_pb, "log_likelihood"), num(4L)))), " aic "), string(33074, round(33081, get(33089, v_pb, "aic"), num(4L)))));
        v_pme = Stats.marginalEffects(v_pb, array(v_x1, v_x2));
        GbPrint.print(plus(38154, plus(38148, plus(38110, plus(38101, plus(38066, plus(38060, plus(38025, "probit ame ", string(38027, round(38034, get(38051, get(38043, v_pme, "effects"), num(0L)), num(5L)))), " "), string(38068, round(38075, get(38092, get(38084, v_pme, "effects"), num(1L)), num(5L)))), " se "), string(38112, round(38119, get(38139, get(38128, v_pme, "std_errors"), num(0L)), num(5L)))), " "), string(38156, round(38163, get(38183, get(38172, v_pme, "std_errors"), num(1L)), num(5L)))));
        v_nb = Stats.negbinomRegression(v_yc, array(v_x1, v_x2));
        GbPrint.print(plus(43113, plus(43107, plus(43068, plus(43062, plus(43023, "negbin b ", string(43025, round(43032, get(43053, get(43040, v_nb, "coefficients"), num(0L)), num(4L)))), " "), string(43070, round(43077, get(43098, get(43085, v_nb, "coefficients"), num(1L)), num(4L)))), " "), string(43115, round(43122, get(43143, get(43130, v_nb, "coefficients"), num(2L)), num(4L)))));
        GbPrint.print(plus(44110, plus(44104, plus(44067, plus(44061, plus(44024, "negbin se ", string(44026, round(44033, get(44052, get(44041, v_nb, "std_errors"), num(0L)), num(4L)))), " "), string(44069, round(44076, get(44095, get(44084, v_nb, "std_errors"), num(1L)), num(4L)))), " "), string(44112, round(44119, get(44138, get(44127, v_nb, "std_errors"), num(2L)), num(4L)))));
        GbPrint.print(plus(45113, plus(45103, plus(45065, plus(45056, plus(45027, "negbin alpha ", string(45029, round(45036, get(45044, v_nb, "alpha"), num(4L)))), " ll "), string(45067, round(45074, get(45082, v_nb, "log_likelihood"), num(4L)))), " aic "), string(45115, round(45122, get(45130, v_nb, "aic"), num(4L)))));
        v_orl = Stats.ordinalRegression(v_yo, array(v_x1, v_x2));
        GbPrint.print(plus(51070, plus(51064, plus(51024, "ordinal b ", string(51026, round(51033, get(51055, get(51042, v_orl, "coefficients"), num(0L)), num(4L)))), " "), string(51072, round(51079, get(51101, get(51088, v_orl, "coefficients"), num(1L)), num(4L)))));
        GbPrint.print(plus(52069, plus(52063, plus(52025, "ordinal se ", string(52027, round(52034, get(52054, get(52043, v_orl, "std_errors"), num(0L)), num(4L)))), " "), string(52071, round(52078, get(52098, get(52087, v_orl, "std_errors"), num(1L)), num(4L)))));
        GbPrint.print(plus(53116, plus(53107, plus(53070, plus(53064, plus(53027, "ordinal cuts ", string(53029, round(53036, get(53055, get(53045, v_orl, "cutpoints"), num(0L)), num(4L)))), " "), string(53072, round(53079, get(53098, get(53088, v_orl, "cutpoints"), num(1L)), num(4L)))), " ll "), string(53118, round(53125, get(53134, v_orl, "log_likelihood"), num(4L)))));
        GbPrint.print(plus(54027, "ordinal prsq ", string(54029, round(54036, get(54045, v_orl, "pseudo_r2"), num(5L)))));
        v_mn = Stats.multinomialRegression(v_ym, array(v_x1, v_x2));
        GbPrint.print(plus(60119, plus(60113, plus(60071, plus(60065, plus(60023, "mnl cat1 ", string(60025, round(60032, get(60056, get(60053, get(60040, v_mn, "coefficients"), num(0L)), num(0L)), num(4L)))), " "), string(60073, round(60080, get(60104, get(60101, get(60088, v_mn, "coefficients"), num(0L)), num(1L)), num(4L)))), " "), string(60121, round(60128, get(60152, get(60149, get(60136, v_mn, "coefficients"), num(0L)), num(2L)), num(4L)))));
        GbPrint.print(plus(61119, plus(61113, plus(61071, plus(61065, plus(61023, "mnl cat2 ", string(61025, round(61032, get(61056, get(61053, get(61040, v_mn, "coefficients"), num(1L)), num(0L)), num(4L)))), " "), string(61073, round(61080, get(61104, get(61101, get(61088, v_mn, "coefficients"), num(1L)), num(1L)), num(4L)))), " "), string(61121, round(61128, get(61152, get(61149, get(61136, v_mn, "coefficients"), num(1L)), num(2L)), num(4L)))));
        GbPrint.print(plus(62114, plus(62108, plus(62068, plus(62062, plus(62022, "mnl se1 ", string(62024, round(62031, get(62053, get(62050, get(62039, v_mn, "std_errors"), num(0L)), num(0L)), num(4L)))), " "), string(62070, round(62077, get(62099, get(62096, get(62085, v_mn, "std_errors"), num(0L)), num(1L)), num(4L)))), " "), string(62116, round(62123, get(62145, get(62142, get(62131, v_mn, "std_errors"), num(0L)), num(2L)), num(4L)))));
        GbPrint.print(plus(63069, plus(63059, plus(63021, "mnl ll ", string(63023, round(63030, get(63038, v_mn, "log_likelihood"), num(4L)))), " aic "), string(63071, round(63078, get(63086, v_mn, "aic"), num(4L)))));
        GbPrint.print(plus(64023, "mnl prsq ", string(64025, round(64032, get(64040, v_mn, "pseudo_r2"), num(5L)))));
        GbPrint.print(plus(67024, "guard_ord ", string(67026, Stats.ordinalRegression(array(num(0L), num(1L)), array()))));
        GbPrint.print(plus(68024, "guard_mnl ", string(68026, Stats.multinomialRegression(array(num(0L), num(1L)), array(array(num(1L), num(2L)))))));
    }

    static void stats_inference_test() {
        Object v_a = NOTHING;
        Object v_av = NOTHING;
        Object v_b = NOTHING;
        Object v_bf = NOTHING;
        Object v_bh = NOTHING;
        Object v_ci = NOTHING;
        Object v_g1 = NOTHING;
        Object v_g2 = NOTHING;
        Object v_g3 = NOTHING;
        Object v_gof = NOTHING;
        Object v_ind = NOTHING;
        Object v_kw = NOTHING;
        Object v_lr = NOTHING;
        Object v_mw = NOTHING;
        Object v_post = NOTHING;
        Object v_pr = NOTHING;
        Object v_pre = NOTHING;
        Object v_pvals = NOTHING;
        Object v_r1 = NOTHING;
        Object v_r2 = NOTHING;
        Object v_r3 = NOTHING;
        Object v_r4 = NOTHING;
        Object v_wil = NOTHING;
        Object v_x1 = NOTHING;
        Object v_xp = NOTHING;
        Object v_xs = NOTHING;
        Object v_yl = NOTHING;
        Object v_yp = NOTHING;
        v_xs = array(number("5.1"), number("4.9"), number("6.2"), number("5.7"), number("5.5"), number("6.1"), number("4.8"), number("5.9"));
        v_a = array(num(23L), num(25L), num(21L), num(30L), num(28L), num(26L));
        v_b = array(num(19L), num(22L), num(20L), num(18L), num(24L), num(21L));
        v_pre = array(num(120L), num(118L), num(130L), num(125L), num(122L));
        v_post = array(num(115L), num(116L), num(128L), num(119L), num(121L));
        v_g1 = array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L));
        v_g2 = array(num(2L), num(4L), num(6L), num(8L), num(10L), num(12L));
        v_g3 = array(num(1L), num(3L), num(5L), num(7L), num(9L), num(11L));
        v_r1 = Stats.tTest1sample(v_xs, number("5.0"));
        GbPrint.print(plus(20088, plus(20080, plus(20064, plus(20055, plus(20022, "t1 stat ", string(20024, round(20031, get(20039, v_r1, "statistic"), num(6L)))), " df "), string(20066, get(20075, v_r1, "df"))), " p "), string(20090, round(20097, get(20105, v_r1, "p_value"), num(6L)))));
        v_r2 = Stats.tTest2sample(v_a, v_b);
        GbPrint.print(plus(22088, plus(22080, plus(22064, plus(22055, plus(22022, "t2 stat ", string(22024, round(22031, get(22039, v_r2, "statistic"), num(6L)))), " df "), string(22066, get(22075, v_r2, "df"))), " p "), string(22090, round(22097, get(22105, v_r2, "p_value"), num(6L)))));
        v_r3 = Stats.tTestWelch(v_a, v_b);
        GbPrint.print(plus(24101, plus(24093, plus(24067, plus(24058, plus(24025, "welch stat ", string(24027, round(24034, get(24042, v_r3, "statistic"), num(6L)))), " df "), string(24069, round(24076, get(24084, v_r3, "df"), num(6L)))), " p "), string(24103, round(24110, get(24118, v_r3, "p_value"), num(6L)))));
        v_r4 = Stats.tTestPaired(v_pre, v_post);
        GbPrint.print(plus(26092, plus(26084, plus(26068, plus(26059, plus(26026, "paired stat ", string(26028, round(26035, get(26043, v_r4, "statistic"), num(6L)))), " df "), string(26070, get(26079, v_r4, "df"))), " p "), string(26094, round(26101, get(26109, v_r4, "p_value"), num(6L)))));
        GbPrint.print(plus(29021, "cohend ", string(29023, round(29030, Stats.cohensD(v_a, v_b), num(6L)))));
        v_ci = Stats.confidenceInterval(v_xs, number("0.95"));
        GbPrint.print(plus(31097, plus(31088, plus(31059, plus(31050, plus(31022, "ci mean ", string(31024, round(31031, get(31039, v_ci, "mean"), num(6L)))), " lo "), string(31061, round(31068, get(31076, v_ci, "lower"), num(6L)))), " hi "), string(31099, round(31106, get(31114, v_ci, "upper"), num(6L)))));
        v_av = Stats.anovaOneway(array(v_g1, v_g2, v_g3));
        GbPrint.print(plus(35130, plus(35122, plus(35099, plus(35089, plus(35065, plus(35055, plus(35022, "anova F ", string(35024, round(35031, get(35039, v_av, "statistic"), num(6L)))), " dfb "), string(35067, get(35076, v_av, "df_between"))), " dfw "), string(35101, get(35110, v_av, "df_within"))), " p "), string(35132, round(35139, get(35147, v_av, "p_value"), num(6L)))));
        v_gof = Stats.chiSquareGof(array(num(18L), num(22L), num(20L), num(25L), num(15L)), array(num(20L), num(20L), num(20L), num(20L), num(20L)));
        GbPrint.print(plus(39091, plus(39083, plus(39066, plus(39057, plus(39023, "gof stat ", string(39025, round(39032, get(39041, v_gof, "statistic"), num(6L)))), " df "), string(39068, get(39078, v_gof, "df"))), " p "), string(39093, round(39100, get(39109, v_gof, "p_value"), num(6L)))));
        v_ind = Stats.chiSquareIndependence(array(array(num(10L), num(20L), num(30L)), array(num(6L), num(9L), num(17L))));
        GbPrint.print(plus(41135, plus(41125, plus(41093, plus(41085, plus(41068, plus(41059, plus(41025, "indep stat ", string(41027, round(41034, get(41043, v_ind, "statistic"), num(6L)))), " df "), string(41070, get(41080, v_ind, "df"))), " p "), string(41095, round(41102, get(41111, v_ind, "p_value"), num(6L)))), " e00 "), string(41137, round(41144, get(41165, get(41162, get(41153, v_ind, "expected"), num(0L)), num(0L)), num(6L)))));
        v_mw = Stats.mannWhitney(v_a, v_b);
        GbPrint.print(plus(45052, plus(45044, plus(45019, "mw U ", string(45021, round(45028, get(45036, v_mw, "u"), num(6L)))), " p "), string(45054, round(45061, get(45069, v_mw, "p_value"), num(6L)))));
        v_wil = Stats.wilcoxon(v_pre, v_post);
        GbPrint.print(plus(47065, plus(47057, plus(47023, "wil stat ", string(47025, round(47032, get(47041, v_wil, "statistic"), num(6L)))), " p "), string(47067, round(47074, get(47083, v_wil, "p_value"), num(6L)))));
        v_kw = Stats.kruskalWallis(array(v_g1, v_g2, v_g3));
        GbPrint.print(plus(49085, plus(49077, plus(49061, plus(49052, plus(49019, "kw H ", string(49021, round(49028, get(49036, v_kw, "statistic"), num(6L)))), " df "), string(49063, get(49072, v_kw, "df"))), " p "), string(49087, round(49094, get(49102, v_kw, "p_value"), num(6L)))));
        v_pvals = array(number("0.01"), number("0.04"), number("0.03"), number("0.005"), number("0.2"));
        v_bf = Stats.bonferroni(v_pvals);
        GbPrint.print(plus(54147, plus(54141, plus(54115, plus(54109, plus(54083, plus(54077, plus(54051, plus(54045, plus(54019, "bonf ", string(54021, round(54028, get(54036, v_bf, num(0L)), num(6L)))), " "), string(54053, round(54060, get(54068, v_bf, num(1L)), num(6L)))), " "), string(54085, round(54092, get(54100, v_bf, num(2L)), num(6L)))), " "), string(54117, round(54124, get(54132, v_bf, num(3L)), num(6L)))), " "), string(54149, round(54156, get(54164, v_bf, num(4L)), num(6L)))));
        v_bh = Stats.benjaminiHochberg(v_pvals);
        GbPrint.print(plus(56145, plus(56139, plus(56113, plus(56107, plus(56081, plus(56075, plus(56049, plus(56043, plus(56017, "bh ", string(56019, round(56026, get(56034, v_bh, num(0L)), num(6L)))), " "), string(56051, round(56058, get(56066, v_bh, num(1L)), num(6L)))), " "), string(56083, round(56090, get(56098, v_bh, num(2L)), num(6L)))), " "), string(56115, round(56122, get(56130, v_bh, num(3L)), num(6L)))), " "), string(56147, round(56154, get(56162, v_bh, num(4L)), num(6L)))));
        v_yl = array(num(0L), num(0L), num(0L), num(1L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L));
        v_x1 = array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L), num(7L), num(8L), num(9L), num(10L));
        v_lr = Stats.logisticRegression(v_yl, v_x1);
        GbPrint.print(plus(62070, plus(62064, plus(62025, "logit coef ", string(62027, round(62034, get(62055, get(62042, v_lr, "coefficients"), num(0L)), num(6L)))), " "), string(62072, round(62079, get(62100, get(62087, v_lr, "coefficients"), num(1L)), num(6L)))));
        GbPrint.print(plus(63066, plus(63060, plus(63023, "logit se ", string(63025, round(63032, get(63051, get(63040, v_lr, "std_errors"), num(0L)), num(6L)))), " "), string(63068, round(63075, get(63094, get(63083, v_lr, "std_errors"), num(1L)), num(6L)))));
        GbPrint.print(plus(64063, plus(64057, plus(64022, "logit z ", string(64024, round(64031, get(64048, get(64039, v_lr, "z_values"), num(0L)), num(6L)))), " "), string(64065, round(64072, get(64089, get(64080, v_lr, "z_values"), num(1L)), num(6L)))));
        GbPrint.print(plus(65063, plus(65057, plus(65022, "logit p ", string(65024, round(65031, get(65048, get(65039, v_lr, "p_values"), num(0L)), num(6L)))), " "), string(65065, round(65072, get(65089, get(65080, v_lr, "p_values"), num(1L)), num(6L)))));
        GbPrint.print(plus(66072, plus(66061, plus(66023, "logit ll ", string(66025, round(66032, get(66040, v_lr, "log_likelihood"), num(6L)))), " conv "), string(66074, get(66083, v_lr, "converged"))));
        v_yp = array(num(1L), num(2L), num(1L), num(3L), num(4L), num(5L), num(4L), num(6L), num(7L), num(8L));
        v_xp = array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L), num(7L), num(8L), num(9L), num(10L));
        v_pr = Stats.poissonRegression(v_yp, v_xp);
        GbPrint.print(plus(72069, plus(72063, plus(72024, "pois coef ", string(72026, round(72033, get(72054, get(72041, v_pr, "coefficients"), num(0L)), num(6L)))), " "), string(72071, round(72078, get(72099, get(72086, v_pr, "coefficients"), num(1L)), num(6L)))));
        GbPrint.print(plus(73065, plus(73059, plus(73022, "pois se ", string(73024, round(73031, get(73050, get(73039, v_pr, "std_errors"), num(0L)), num(6L)))), " "), string(73067, round(73074, get(73093, get(73082, v_pr, "std_errors"), num(1L)), num(6L)))));
        GbPrint.print(plus(74062, plus(74056, plus(74021, "pois z ", string(74023, round(74030, get(74047, get(74038, v_pr, "z_values"), num(0L)), num(6L)))), " "), string(74064, round(74071, get(74088, get(74079, v_pr, "z_values"), num(1L)), num(6L)))));
        GbPrint.print(plus(75062, plus(75056, plus(75021, "pois p ", string(75023, round(75030, get(75047, get(75038, v_pr, "p_values"), num(0L)), num(6L)))), " "), string(75064, round(75071, get(75088, get(75079, v_pr, "p_values"), num(1L)), num(6L)))));
        GbPrint.print(plus(76071, plus(76060, plus(76022, "pois ll ", string(76024, round(76031, get(76039, v_pr, "log_likelihood"), num(6L)))), " conv "), string(76073, get(76082, v_pr, "converged"))));
        GbPrint.print(plus(79026, "guard_anova ", string(79028, Stats.anovaOneway(array(array(num(1L), num(2L), num(3L)))))));
        GbPrint.print(plus(80022, "guard_t ", string(80024, Stats.tTest1sample(array(num(5L)), num(0L)))));
    }

    static void stats_mediation_test() {
        Object v_m = NOTHING;
        Object v_med = NOTHING;
        Object v_mw = NOTHING;
        Object v_ss = NOTHING;
        Object v_sw = NOTHING;
        Object v_w = NOTHING;
        Object v_x = NOTHING;
        Object v_y = NOTHING;
        Object v_yw = NOTHING;
        v_x = array(number("-0.319"), number("-1.603"), number("-1.535"), number("-0.57"), number("-0.217"), number("0.255"), number("-0.149"), number("2.011"), number("-0.097"), number("0.422"), number("-0.225"), number("-0.638"), number("-0.016"), number("1.044"), number("-1.085"), number("-2.206"), number("-0.951"), number("0.833"), number("-1.0"), number("0.343"), number("1.546"), number("0.69"), number("-2.046"), number("0.334"), number("-0.641"), number("-0.222"), number("-1.23"), number("0.206"), number("0.821"), number("-0.494"), number("-1.409"), number("-1.216"), number("1.734"), number("-0.207"), number("-0.733"), number("0.774"), number("-0.777"), number("-0.415"), number("-1.146"), number("0.325"), number("0.001"), number("1.419"), number("-0.149"), number("-0.606"), number("-1.186"), number("0.456"), number("-0.838"), number("-0.147"), number("-0.682"), number("1.488"), number("-1.095"), number("-1.655"), number("-0.024"), number("-0.364"), number("-0.483"), number("0.74"), number("0.611"), number("0.492"), number("1.793"), number("-0.684"), number("1.054"), number("-0.616"), number("0.437"), number("-2.809"), number("-0.654"), number("0.528"), number("0.933"), number("-0.111"), number("-1.121"), number("0.991"), number("1.631"), number("-1.9"), number("0.062"), number("0.48"), number("0.38"), number("-1.512"), number("0.289"), number("0.096"), number("-0.293"), number("0.857"));
        v_m = array(number("0.555"), number("-1.299"), number("0.351"), number("-1.193"), number("1.554"), number("-0.719"), number("1.098"), number("0.335"), number("0.425"), number("1.007"), number("-0.631"), number("0.269"), number("-0.73"), number("0.242"), number("-0.467"), number("-1.167"), number("-0.142"), number("1.047"), number("1.657"), number("0.939"), number("1.048"), number("0.428"), number("-1.222"), number("0.464"), number("-0.855"), number("1.268"), number("-0.491"), number("-0.592"), number("-0.123"), number("0.399"), number("-0.548"), number("-1.232"), number("0.302"), number("-0.847"), number("-0.115"), number("0.193"), number("-1.791"), number("0.111"), number("-2.763"), number("-0.4"), number("1.216"), number("1.451"), number("-1.905"), number("-0.972"), number("-1.476"), number("1.013"), number("-0.251"), number("0.985"), number("0.134"), number("1.368"), number("-1.552"), number("-1.43"), number("-0.447"), number("-1.392"), number("0.769"), number("0.72"), number("-1.181"), number("1.02"), number("0.323"), number("0.155"), number("0.096"), number("-1.306"), number("-0.729"), number("-3.045"), number("-1.047"), number("-1.164"), number("0.878"), number("-0.824"), number("-0.955"), number("0.814"), number("-0.13"), number("-2.56"), number("1.384"), number("-1.259"), number("-0.555"), number("-0.598"), number("0.45"), number("-0.302"), number("-1.26"), number("1.468"));
        v_y = array(number("0.555"), number("-1.363"), number("-0.551"), number("-0.198"), number("1.594"), number("-0.182"), number("0.527"), number("1.47"), number("-1.552"), number("1.858"), number("-1.278"), number("-0.256"), number("0.045"), number("0.422"), number("0.223"), number("-0.013"), number("-0.415"), number("1.375"), number("0.853"), number("1.46"), number("1.143"), number("0.388"), number("-1.613"), number("0.442"), number("0.029"), number("-0.256"), number("-0.19"), number("-0.335"), number("0.028"), number("-1.314"), number("-1.533"), number("-0.387"), number("0.398"), number("0.549"), number("-1.063"), number("-0.606"), number("-1.055"), number("-0.9"), number("-1.532"), number("0.629"), number("0.915"), number("1.274"), number("-1.737"), number("-0.388"), number("-0.881"), number("0.479"), number("-0.594"), number("-0.008"), number("-0.068"), number("1.308"), number("-1.371"), number("-1.074"), number("0.193"), number("-0.591"), number("0.231"), number("0.49"), number("0.268"), number("0.747"), number("1.671"), number("0.217"), number("1.697"), number("-0.892"), number("-0.209"), number("-2.292"), number("-0.489"), number("-0.343"), number("0.927"), number("0.066"), number("-0.851"), number("-0.107"), number("0.014"), number("-0.92"), number("0.295"), number("-0.505"), number("-0.305"), number("-1.089"), number("0.356"), number("0.671"), number("-0.686"), number("0.8"));
        v_w = array(number("1.89"), number("1.177"), number("1.189"), number("0.823"), number("1.167"), number("0.358"), number("1.251"), number("1.39"), number("1.301"), number("1.517"), number("1.287"), number("0.963"), number("1.006"), number("1.025"), number("0.001"), number("1.367"), number("1.552"), number("1.719"), number("1.929"), number("1.649"), number("1.48"), number("1.829"), number("0.827"), number("1.598"), number("1.803"), number("1.704"), number("0.863"), number("1.388"), number("0.843"), number("0.343"), number("0.362"), number("1.733"), number("0.334"), number("1.674"), number("0.6"), number("0.178"), number("0.105"), number("1.68"), number("1.559"), number("0.158"), number("0.021"), number("0.459"), number("0.624"), number("0.418"), number("0.595"), number("0.921"), number("1.203"), number("0.021"), number("0.86"), number("1.113"), number("1.814"), number("0.538"), number("1.72"), number("1.057"), number("0.246"), number("1.537"), number("1.927"), number("1.404"), number("1.71"), number("1.271"), number("0.976"), number("1.539"), number("1.152"), number("1.795"), number("0.781"), number("0.875"), number("0.465"), number("0.638"), number("0.613"), number("0.017"), number("1.012"), number("0.76"), number("1.458"), number("1.694"), number("0.734"), number("0.576"), number("0.886"), number("0.476"), number("0.129"), number("1.845"));
        v_yw = array(number("0.209"), number("-0.806"), number("-0.922"), number("0.704"), number("0.382"), number("0.238"), number("0.447"), number("3.208"), number("0.41"), number("1.465"), number("-0.059"), number("0.697"), number("0.593"), number("0.201"), number("0.485"), number("-1.828"), number("-0.676"), number("1.928"), number("0.39"), number("1.157"), number("1.988"), number("1.379"), number("-0.742"), number("0.816"), number("-0.189"), number("1.394"), number("-0.339"), number("1.714"), number("1.987"), number("0.618"), number("0.044"), number("-0.874"), number("0.544"), number("0.144"), number("-0.373"), number("0.901"), number("-0.853"), number("0.836"), number("0.474"), number("0.642"), number("0.741"), number("-0.599"), number("0.324"), number("0.284"), number("-0.106"), number("0.92"), number("-0.043"), number("-0.058"), number("0.024"), number("2.221"), number("-0.81"), number("-0.67"), number("1.306"), number("0.174"), number("-0.004"), number("0.674"), number("0.961"), number("1.207"), number("1.027"), number("-0.498"), number("1.32"), number("0.308"), number("0.998"), number("-1.448"), number("-1.022"), number("-0.292"), number("0.48"), number("-0.524"), number("-1.362"), number("0.245"), number("1.76"), number("-0.374"), number("0.702"), number("0.893"), number("1.551"), number("-0.706"), number("0.299"), number("0.012"), number("-0.066"), number("1.499"));
        Stats.seedRandom((GbNumber) num(42L));
        v_med = Stats.mediation(v_y, v_x, v_m, num(2000L));
        GbPrint.print(plus(18054, plus(18046, plus(18020, "med a ", string(18022, round(18029, get(18038, v_med, "a"), num(5L)))), " b "), string(18056, round(18063, get(18072, v_med, "b"), num(5L)))));
        GbPrint.print(plus(19067, plus(19056, plus(19023, "med cdir ", string(19025, round(19032, get(19041, v_med, "c_direct"), num(5L)))), " ctot "), string(19069, round(19076, get(19085, v_med, "c_total"), num(5L)))));
        GbPrint.print(plus(20071, plus(20060, plus(20027, "med indirect ", string(20029, round(20036, get(20045, v_med, "indirect"), num(5L)))), " prop "), string(20073, round(20080, get(20089, v_med, "prop_mediated"), num(5L)))));
        GbPrint.print(plus(21060, plus(21054, plus(21021, "med ci ", string(21023, round(21030, get(21039, v_med, "boot_low"), num(4L)))), " "), string(21062, round(21069, get(21078, v_med, "boot_high"), num(4L)))));
        v_mw = mean(25010, v_w);
        v_sw = stdev(26010, v_w);
        v_ss = Stats.simpleSlopes(v_yw, v_x, v_w, array(minus(27044, v_mw, v_sw), v_mw, plus(27057, v_mw, v_sw)));
        GbPrint.print(plus(28071, plus(28063, plus(28023, "mod intr ", string(28025, round(28032, get(28040, v_ss, "interaction_coef"), num(5L)))), " p "), string(28073, round(28080, get(28088, v_ss, "interaction_p"), num(5L)))));
        GbPrint.print(plus(29118, plus(29109, plus(29070, plus(29058, plus(29023, "mod lo w ", string(29025, round(29032, get(29050, get(29047, get(29040, v_ss, "slopes"), num(0L)), "w"), num(4L)))), " slope "), string(29072, round(29079, get(29097, get(29094, get(29087, v_ss, "slopes"), num(0L)), "slope"), num(5L)))), " se "), string(29120, round(29127, get(29145, get(29142, get(29135, v_ss, "slopes"), num(0L)), "se"), num(5L)))));
        GbPrint.print(plus(30076, plus(30067, plus(30028, "mod mid slope ", string(30030, round(30037, get(30055, get(30052, get(30045, v_ss, "slopes"), num(1L)), "slope"), num(5L)))), " se "), string(30078, round(30085, get(30103, get(30100, get(30093, v_ss, "slopes"), num(1L)), "se"), num(5L)))));
        GbPrint.print(plus(31075, plus(31066, plus(31027, "mod hi slope ", string(31029, round(31036, get(31054, get(31051, get(31044, v_ss, "slopes"), num(2L)), "slope"), num(5L)))), " se "), string(31077, round(31084, get(31102, get(31099, get(31092, v_ss, "slopes"), num(2L)), "se"), num(5L)))));
        GbPrint.print(plus(34024, "guard_med ", string(34026, Stats.mediation(array(num(1L), num(2L)), array(num(1L), num(2L)), array(num(1L), num(2L)), num(10L)))));
    }

    static void stats_ols_test() {
        Object v_m = NOTHING;
        Object v_r = NOTHING;
        Object v_x = NOTHING;
        Object v_x1 = NOTHING;
        Object v_x2 = NOTHING;
        Object v_y = NOTHING;
        Object v_y2 = NOTHING;
        v_x = array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L), num(7L), num(8L));
        v_y = array(number("5.1"), number("7.9"), number("11.2"), number("13.8"), number("17.1"), number("19.9"), number("23.2"), number("25.8"));
        v_r = Stats.ols(v_y, v_x);
        GbPrint.print(plus(10017, "b0 ", string(10019, round(10026, get(10046, get(10033, v_r, "coefficients"), num(0L)), num(6L)))));
        GbPrint.print(plus(11017, "b1 ", string(11019, round(11026, get(11046, get(11033, v_r, "coefficients"), num(1L)), num(6L)))));
        GbPrint.print(plus(12017, "r2 ", string(12019, round(12026, get(12033, v_r, "r_squared"), num(6L)))));
        GbPrint.print(plus(13018, "adj ", string(13020, round(13027, get(13034, v_r, "adj_r_squared"), num(6L)))));
        GbPrint.print(plus(14018, "se0 ", string(14020, round(14027, get(14045, get(14034, v_r, "std_errors"), num(0L)), num(6L)))));
        GbPrint.print(plus(15018, "se1 ", string(15020, round(15027, get(15045, get(15034, v_r, "std_errors"), num(1L)), num(6L)))));
        GbPrint.print(plus(16017, "t1 ", string(16019, round(16026, get(16042, get(16033, v_r, "t_values"), num(1L)), num(4L)))));
        GbPrint.print(plus(17017, "p1 ", string(17019, round(17026, get(17042, get(17033, v_r, "p_values"), num(1L)), num(8L)))));
        GbPrint.print(plus(18016, "n ", string(18018, get(18026, v_r, "n"))));
        GbPrint.print(plus(19017, "df ", string(19019, get(19027, v_r, "df"))));
        GbPrint.print(plus(20021, "resid0 ", string(20023, round(20030, get(20047, get(20037, v_r, "residuals"), num(0L)), num(6L)))));
        GbPrint.print(plus(21019, "fit0 ", string(21021, round(21028, get(21042, get(21035, v_r, "fitted"), num(0L)), num(6L)))));
        v_x1 = array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L));
        v_x2 = array(num(2L), num(1L), num(4L), num(3L), num(6L), num(5L));
        v_y2 = array(number("4.0"), number("5.1"), number("9.9"), number("11.2"), number("16.8"), number("17.9"));
        v_m = Stats.ols(v_y2, array(v_x1, v_x2));
        GbPrint.print(plus(28019, "m_b0 ", string(28021, round(28028, get(28048, get(28035, v_m, "coefficients"), num(0L)), num(6L)))));
        GbPrint.print(plus(29019, "m_b1 ", string(29021, round(29028, get(29048, get(29035, v_m, "coefficients"), num(1L)), num(6L)))));
        GbPrint.print(plus(30019, "m_b2 ", string(30021, round(30028, get(30048, get(30035, v_m, "coefficients"), num(2L)), num(6L)))));
        GbPrint.print(plus(31019, "m_r2 ", string(31021, round(31028, get(31035, v_m, "r_squared"), num(6L)))));
        GbPrint.print(plus(32019, "m_df ", string(32021, get(32029, v_m, "df"))));
        GbPrint.print(plus(35020, "empty ", string(35022, Stats.ols(array(), array()))));
        GbPrint.print(plus(36020, "under ", string(36022, Stats.ols(array(num(1L), num(2L)), array(array(num(1L), num(2L)))))));
        GbPrint.print(plus(37023, "mismatch ", string(37025, Stats.ols(array(num(1L), num(2L), num(3L)), array(array(num(1L), num(2L)))))));
    }

    private static final GbFunction FN_stats_optimize_test_rosenbrock = new GbFunction(new GbFunction.Name("rosenbrock", null),
            2, invocation -> stats_optimize_test_rosenbrock(invocation.argument(0), invocation.argument(1)));

    static Object stats_optimize_test_rosenbrock(Object v_p, Object v_ctx) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        v_a = minus(10011, num(1L), get(10014, v_p, num(0L)));
        v_b = minus(11014, get(11010, v_p, num(1L)), times(11021, get(11017, v_p, num(0L)), get(11024, v_p, num(0L))));
        return plus(12018, times(12014, v_a, v_a), times(12028, times(12024, num(100L), v_b), v_b));
    }

    private static final GbFunction FN_stats_optimize_test_expmodel = new GbFunction(new GbFunction.Name("expmodel", null),
            2, invocation -> stats_optimize_test_expmodel(invocation.argument(0), invocation.argument(1)));

    static Object stats_optimize_test_expmodel(Object v_x, Object v_p) {
        return plus(17037, times(17017, get(17013, v_p, num(0L)), exp(17019, minus(17025, num(0L), times(17032, get(17028, v_p, num(1L)), v_x)))), get(17040, v_p, num(2L)));
    }

    private static final GbFunction FN_stats_optimize_test_logmodel = new GbFunction(new GbFunction.Name("logmodel", null),
            2, invocation -> stats_optimize_test_logmodel(invocation.argument(0), invocation.argument(1)));

    static Object stats_optimize_test_logmodel(Object v_x, Object v_p) {
        return divide(22017, get(22013, v_p, num(0L)), plus(22022, num(1L), exp(22024, minus(22030, num(0L), times(22037, get(22033, v_p, num(1L)), minus(22042, v_x, get(22045, v_p, num(2L))))))));
    }

    static void stats_optimize_test() {
        Object v_ef = NOTHING;
        Object v_i = NOTHING;
        Object v_lf = NOTHING;
        Object v_r = NOTHING;
        Object v_xs = NOTHING;
        Object v_xs2 = NOTHING;
        Object v_ys = NOTHING;
        Object v_ys2 = NOTHING;
        v_r = Stats.optimize(FN_stats_optimize_test_rosenbrock, array(number("-1.2"), number("1.0")), record("max_iter", num(2000L)), UNKNOWN);
        GbPrint.print(plus(23103, plus(23092, plus(23060, plus(23054, plus(23022, "rosen p ", string(23024, round(23031, get(23045, get(23038, v_r, "params"), num(0L)), num(4L)))), " "), string(23062, round(23069, get(23083, get(23076, v_r, "params"), num(1L)), num(4L)))), " conv "), string(23105, get(23113, v_r, "converged"))));
        v_xs = array(num(0L), num(1L), num(2L), num(3L), num(4L), num(5L), num(6L), num(7L), num(8L), num(9L));
        v_ys = array();
        v_i = num(0L);
        while (truth(29005, less(29013, v_i, len(29015, v_xs)))) {
            v_ys = append(30009, v_ys, plus(30047, times(30024, number("2.5"), exp(30026, minus(30032, num(0L), times(30038, number("0.4"), get(30042, v_xs, v_i))))), number("0.5")));
            v_i = plus(31015, v_i, num(1L));
        }
        v_ef = Stats.curveFit(FN_stats_optimize_test_expmodel, v_xs, v_ys, array(number("1.0"), number("1.0"), number("1.0")));
        GbPrint.print(plus(34143, plus(34134, plus(34101, plus(34095, plus(34062, plus(34056, plus(34023, "expfit p ", string(34025, round(34032, get(34047, get(34040, v_ef, "params"), num(0L)), num(4L)))), " "), string(34064, round(34071, get(34086, get(34079, v_ef, "params"), num(1L)), num(4L)))), " "), string(34103, round(34110, get(34125, get(34118, v_ef, "params"), num(2L)), num(4L)))), " r2 "), string(34145, round(34152, get(34160, v_ef, "r_squared"), num(6L)))));
        v_xs2 = array(num(0L), num(1L), num(2L), num(3L), num(4L), num(5L), num(6L), num(7L), num(8L), num(9L), num(10L));
        v_ys2 = array();
        v_i = num(0L);
        while (truth(40005, less(40013, v_i, len(40015, v_xs2)))) {
            v_ys2 = append(41009, v_ys2, divide(41024, num(10L), plus(41029, num(1L), exp(41031, minus(41037, num(0L), times(41041, num(1L), minus(41051, get(41047, v_xs2, v_i), num(5L))))))));
            v_i = plus(42015, v_i, num(1L));
        }
        v_lf = Stats.curveFit(FN_stats_optimize_test_logmodel, v_xs2, v_ys2, array(number("8.0"), number("0.5"), number("4.0")));
        GbPrint.print(plus(45143, plus(45134, plus(45101, plus(45095, plus(45062, plus(45056, plus(45023, "logfit p ", string(45025, round(45032, get(45047, get(45040, v_lf, "params"), num(0L)), num(4L)))), " "), string(45064, round(45071, get(45086, get(45079, v_lf, "params"), num(1L)), num(4L)))), " "), string(45103, round(45110, get(45125, get(45118, v_lf, "params"), num(2L)), num(4L)))), " r2 "), string(45145, round(45152, get(45160, v_lf, "r_squared"), num(6L)))));
        GbPrint.print(plus(48024, "guard_opt ", string(48026, Stats.optimize(FN_stats_optimize_test_rosenbrock, array(), UNKNOWN, UNKNOWN))));
        GbPrint.print(plus(49024, "guard_fit ", string(49026, Stats.curveFit(FN_stats_optimize_test_expmodel, array(num(1L), num(2L)), array(num(1L)), array(num(1L), num(1L), num(1L))))));
    }

    static void stats_power_test() {
        GbPrint.print(plus(9027, "nct 2,10,1.5 ", string(9029, round(9036, Stats.nctCdf(num(2L), num(10L), number("1.5")), num(6L)))));
        GbPrint.print(plus(10027, "nct 0.5,20,2 ", string(10029, round(10036, Stats.nctCdf(number("0.5"), num(20L), num(2L)), num(6L)))));
        GbPrint.print(plus(11028, "nct -1,15,0.5 ", string(11030, round(11037, Stats.nctCdf(num(-1L), num(15L), number("0.5")), num(6L)))));
        GbPrint.print(plus(14027, "ncf 2,3,20,5 ", string(14029, round(14036, Stats.ncfCdf(num(2L), num(3L), num(20L), num(5L)), num(6L)))));
        GbPrint.print(plus(15028, "ncf 4,4,12,10 ", string(15030, round(15037, Stats.ncfCdf(num(4L), num(4L), num(12L), num(10L)), num(6L)))));
        GbPrint.print(plus(18031, "pow_ind 0.5,30,2 ", string(18033, round(18040, Stats.powerTtest(number("0.5"), num(30L), number("0.05"), num(2L)), num(6L)))));
        GbPrint.print(plus(19031, "pow_ind 0.8,20,2 ", string(19033, round(19040, Stats.powerTtest(number("0.8"), num(20L), number("0.05"), num(2L)), num(6L)))));
        GbPrint.print(plus(20031, "pow_ind 0.5,30,1 ", string(20033, round(20040, Stats.powerTtest(number("0.5"), num(30L), number("0.05"), num(1L)), num(6L)))));
        GbPrint.print(plus(23034, "pow_paired 0.5,30,2 ", string(23036, round(23043, Stats.powerTtestPaired(number("0.5"), num(30L), number("0.05"), num(2L)), num(6L)))));
        GbPrint.print(plus(24034, "pow_paired 0.8,15,2 ", string(24036, round(24043, Stats.powerTtestPaired(number("0.8"), num(15L), number("0.05"), num(2L)), num(6L)))));
        GbPrint.print(plus(27034, "pow_anova 3,20,0.25 ", string(27036, round(27043, Stats.powerAnova(num(3L), num(20L), number("0.25"), number("0.05")), num(6L)))));
        GbPrint.print(plus(28033, "pow_anova 4,15,0.4 ", string(28035, round(28042, Stats.powerAnova(num(4L), num(15L), number("0.4"), number("0.05")), num(6L)))));
        GbPrint.print(plus(31026, "n 0.5,0.8,2 ", string(31028, Stats.sampleSizeTtest(number("0.5"), number("0.8"), number("0.05"), num(2L)))));
        GbPrint.print(plus(32026, "n 0.8,0.9,2 ", string(32028, Stats.sampleSizeTtest(number("0.8"), number("0.9"), number("0.05"), num(2L)))));
        GbPrint.print(plus(33026, "n 0.3,0.8,1 ", string(33028, Stats.sampleSizeTtest(number("0.3"), number("0.8"), number("0.05"), num(1L)))));
        GbPrint.print(plus(36024, "guard_nct ", string(36026, Stats.nctCdf(num(1L), num(0L), num(1L)))));
        GbPrint.print(plus(37026, "guard_anova ", string(37028, Stats.powerAnova(num(1L), num(20L), number("0.25"), number("0.05")))));
        GbPrint.print(plus(38022, "guard_n ", string(38024, Stats.sampleSizeTtest(num(0L), number("0.8"), number("0.05"), num(2L)))));
    }

    static void stats_proportions_test() {
        Object v_ab = NOTHING;
        Object v_ch = NOTHING;
        Object v_ev = NOTHING;
        Object v_fn = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_line = NOTHING;
        Object v_p1 = NOTHING;
        Object v_p2 = NOTHING;
        Object v_rf = NOTHING;
        Object v_row = NOTHING;
        Object v_tx = NOTHING;
        v_p1 = Stats.propTest1(num(30L), num(200L), number("0.1"));
        GbPrint.print(plus(10131, plus(10125, plus(10095, plus(10086, plus(10055, plus(10047, plus(10022, "prop1 z ", string(10024, round(10031, get(10039, v_p1, "z"), num(6L)))), " p "), string(10057, round(10064, get(10072, v_p1, "p_value"), num(6L)))), " ci "), string(10097, round(10104, get(10112, v_p1, "ci_low"), num(6L)))), " "), string(10133, round(10140, get(10148, v_p1, "ci_high"), num(6L)))));
        v_p2 = Stats.propTest2(num(45L), num(100L), num(30L), num(100L));
        GbPrint.print(plus(14170, plus(14164, plus(14134, plus(14125, plus(14097, plus(14086, plus(14055, plus(14047, plus(14022, "prop2 z ", string(14024, round(14031, get(14039, v_p2, "z"), num(6L)))), " p "), string(14057, round(14064, get(14072, v_p2, "p_value"), num(6L)))), " diff "), string(14099, round(14106, get(14114, v_p2, "diff"), num(6L)))), " ci "), string(14136, round(14143, get(14151, v_p2, "ci_low"), num(6L)))), " "), string(14172, round(14179, get(14187, v_p2, "ci_high"), num(6L)))));
        v_ab = Stats.abTest(record("successes", num(120L), "n", num(1000L)), record("successes", num(150L), "n", num(1000L)));
        GbPrint.print(plus(18138, plus(18128, plus(18097, plus(18089, plus(18061, plus(18050, plus(18022, "ab lift ", string(18024, round(18031, get(18039, v_ab, "lift"), num(6L)))), " diff "), string(18063, round(18070, get(18078, v_ab, "diff"), num(6L)))), " p "), string(18099, round(18106, get(18114, v_ab, "p_value"), num(6L)))), " sig "), string(18140, get(18149, v_ab, "significant"))));
        v_fn = Stats.funnel(array(num(1000L), num(600L), num(350L), num(200L)));
        v_i = num(0L);
        while (truth(23005, less(23013, v_i, len(23015, v_fn)))) {
            v_row = get(24017, v_fn, v_i);
            GbPrint.print(plus(25179, plus(25168, plus(25133, plus(25123, plus(25088, plus(25077, plus(25057, plus(25045, plus(25025, "funnel ", string(25027, get(25037, v_row, "stage"))), " count "), string(25059, get(25069, v_row, "count"))), " conv "), string(25090, round(25097, get(25106, v_row, "conversion"), num(6L)))), " cum "), string(25135, round(25142, get(25151, v_row, "cumulative"), num(6L)))), " drop "), string(25181, round(25188, get(25197, v_row, "dropoff"), num(6L)))));
            v_i = plus(26015, v_i, num(1L));
        }
        v_tx = array(record("customer", num(1L), "day", num(1L), "amount", num(50L)), record("customer", num(1L), "day", num(5L), "amount", num(30L)), record("customer", num(1L), "day", num(9L), "amount", num(20L)), record("customer", num(2L), "day", num(2L), "amount", num(200L)), record("customer", num(3L), "day", num(8L), "amount", num(40L)), record("customer", num(3L), "day", num(10L), "amount", num(60L)), record("customer", num(4L), "day", num(3L), "amount", num(500L)), record("customer", num(4L), "day", num(7L), "amount", num(100L)), record("customer", num(4L), "day", num(10L), "amount", num(100L)));
        v_rf = Stats.rfm(v_tx);
        v_i = num(0L);
        while (truth(33005, less(33013, v_i, len(33015, v_rf)))) {
            v_row = get(34017, v_rf, v_i);
            GbPrint.print(plus(35151, plus(35139, plus(35116, plus(35108, plus(35084, plus(35076, plus(35054, plus(35046, plus(35023, "rfm c", string(35025, get(35035, v_row, "customer"))), " r "), string(35056, get(35066, v_row, "recency"))), " f "), string(35086, get(35096, v_row, "frequency"))), " m "), string(35118, get(35128, v_row, "monetary"))), " score "), string(35153, get(35163, v_row, "rfm"))));
            v_i = plus(36015, v_i, num(1L));
        }
        v_ev = array(record("customer", num(1L), "cohort", num(0L), "period", num(0L)), record("customer", num(2L), "cohort", num(0L), "period", num(0L)), record("customer", num(3L), "cohort", num(0L), "period", num(0L)), record("customer", num(1L), "cohort", num(0L), "period", num(1L)), record("customer", num(2L), "cohort", num(0L), "period", num(1L)), record("customer", num(1L), "cohort", num(0L), "period", num(2L)), record("customer", num(4L), "cohort", num(1L), "period", num(0L)), record("customer", num(5L), "cohort", num(1L), "period", num(0L)), record("customer", num(4L), "cohort", num(1L), "period", num(1L)));
        v_ch = Stats.cohortRetention(v_ev);
        v_i = num(0L);
        while (truth(43005, less(43013, v_i, len(43015, v_ch)))) {
            v_row = get(44017, v_ch, v_i);
            v_line = plus(45077, plus(45058, plus(45047, plus(45026, "cohort ", string(45028, get(45038, v_row, "cohort"))), " size "), string(45060, get(45070, v_row, "size"))), " ret");
            v_j = num(0L);
            while (truth(47009, less(47017, v_j, len(47019, get(47026, v_row, "retention"))))) {
                v_line = plus(48031, plus(48025, v_line, " "), string(48033, round(48040, get(48059, get(48049, v_row, "retention"), v_j), num(6L))));
                v_j = plus(49019, v_j, num(1L));
            }
            GbPrint.print(v_line);
            v_i = plus(52015, v_i, num(1L));
        }
        GbPrint.print(plus(56026, "guard_prop1 ", string(56028, Stats.propTest1(num(5L), num(0L), number("0.5")))));
        GbPrint.print(plus(57027, "guard_funnel ", string(57029, Stats.funnel(array()))));
        GbPrint.print(plus(58024, "guard_rfm ", string(58026, Stats.rfm(array()))));
    }

    static void stats_reliability_test() {
        Object v_ca = NOTHING;
        Object v_ck = NOTHING;
        Object v_data = NOTHING;
        Object v_ic = NOTHING;
        Object v_items = NOTHING;
        Object v_r1 = NOTHING;
        Object v_r2 = NOTHING;
        Object v_sf = NOTHING;
        v_items = array(array(num(4L), num(3L), num(4L), num(3L)), array(num(5L), num(4L), num(5L), num(5L)), array(num(3L), num(2L), num(3L), num(2L)), array(num(4L), num(4L), num(3L), num(4L)), array(num(2L), num(1L), num(2L), num(1L)), array(num(5L), num(5L), num(4L), num(5L)), array(num(3L), num(3L), num(3L), num(2L)), array(num(1L), num(2L), num(1L), num(1L)));
        v_ca = Stats.cronbachAlpha(v_items);
        GbPrint.print(plus(12102, plus(12091, plus(12070, plus(12058, plus(12029, "cronbach alpha ", string(12031, round(12038, get(12046, v_ca, "alpha"), num(6L)))), " items "), string(12072, get(12081, v_ca, "n_items"))), " subj "), string(12104, get(12113, v_ca, "n_subjects"))));
        v_r1 = array(num(1L), num(2L), num(3L), num(1L), num(2L), num(3L), num(3L), num(2L), num(1L), num(1L), num(2L), num(3L), num(1L), num(1L), num(2L));
        v_r2 = array(num(1L), num(2L), num(3L), num(1L), num(2L), num(2L), num(3L), num(2L), num(1L), num(2L), num(2L), num(3L), num(1L), num(1L), num(3L));
        v_ck = Stats.cohensKappa(v_r1, v_r2);
        GbPrint.print(plus(18093, plus(18084, plus(18058, plus(18049, plus(18020, "kappa ", string(18022, round(18029, get(18037, v_ck, "kappa"), num(6L)))), " po "), string(18060, round(18067, get(18075, v_ck, "po"), num(6L)))), " pe "), string(18095, round(18102, get(18110, v_ck, "pe"), num(6L)))));
        v_sf = array(array(num(9L), num(2L), num(5L), num(8L)), array(num(6L), num(1L), num(3L), num(2L)), array(num(8L), num(4L), num(6L), num(8L)), array(num(7L), num(1L), num(2L), num(6L)), array(num(10L), num(5L), num(6L), num(9L)), array(num(6L), num(2L), num(4L), num(7L)));
        v_ic = Stats.icc(v_sf);
        GbPrint.print(plus(23097, plus(23086, plus(23058, plus(23047, plus(23019, "icc1 ", string(23021, round(23028, get(23036, v_ic, "icc1"), num(6L)))), " icc2 "), string(23060, round(23067, get(23075, v_ic, "icc2"), num(6L)))), " icc3 "), string(23099, round(23106, get(23114, v_ic, "icc3"), num(6L)))));
        GbPrint.print(plus(24102, plus(24090, plus(24061, plus(24049, plus(24020, "icc1k ", string(24022, round(24029, get(24037, v_ic, "icc1k"), num(6L)))), " icc2k "), string(24063, round(24070, get(24078, v_ic, "icc2k"), num(6L)))), " icc3k "), string(24104, round(24111, get(24119, v_ic, "icc3k"), num(6L)))));
        v_data = array(array(num(1L), num(2L), num(3L), num(3L), num(2L), num(1L), num(4L), num(1L), num(2L), UNKNOWN, UNKNOWN, UNKNOWN), array(num(1L), num(2L), num(3L), num(3L), num(2L), num(2L), num(4L), num(1L), num(2L), num(5L), UNKNOWN, num(3L)), array(UNKNOWN, num(3L), num(3L), num(3L), num(2L), num(3L), num(4L), num(2L), num(2L), num(5L), num(1L), UNKNOWN), array(num(1L), num(2L), num(3L), num(3L), num(2L), num(4L), num(4L), num(1L), num(2L), num(5L), num(1L), UNKNOWN));
        GbPrint.print(plus(28028, "kripp nominal ", string(28030, round(28037, get(28084, Stats.krippendorffAlpha(v_data, "nominal"), "alpha"), num(6L)))));
        GbPrint.print(plus(29029, "kripp interval ", string(29031, round(29038, get(29086, Stats.krippendorffAlpha(v_data, "interval"), "alpha"), num(6L)))));
        GbPrint.print(plus(30028, "kripp ordinal ", string(30030, round(30037, get(30084, Stats.krippendorffAlpha(v_data, "ordinal"), "alpha"), num(6L)))));
        GbPrint.print(plus(33029, "guard_cronbach ", string(33031, Stats.cronbachAlpha(array(array(num(1L), num(2L)))))));
        GbPrint.print(plus(34026, "guard_kappa ", string(34028, Stats.cohensKappa(array(num(1L), num(2L)), array(num(1L))))));
        GbPrint.print(plus(35024, "guard_icc ", string(35026, Stats.icc(array(array(num(1L), num(2L)))))));
    }

    private static final GbFunction FN_stats_resample_test_avg = new GbFunction(new GbFunction.Name("avg", null),
            1, invocation -> stats_resample_test_avg(invocation.argument(0)));

    static Object stats_resample_test_avg(Object v_xs) {
        return mean(6012, v_xs);
    }

    static void stats_resample_test() {
        Object v_bs = NOTHING;
        Object v_data = NOTHING;
        Object v_rs = NOTHING;
        Object v_s3 = NOTHING;
        Object v_sh = NOTHING;
        Stats.seedRandom((GbNumber) num(42L));
        GbPrint.print(plus(11017, "r1 ", string(11019, round(11026, random(11032), num(6L)))));
        GbPrint.print(plus(12017, "r2 ", string(12019, round(12026, random(12032), num(6L)))));
        GbPrint.print(plus(13017, "i1 ", string(13019, randomInt(13026, num(1L), num(6L)))));
        GbPrint.print(plus(14017, "i2 ", string(14019, randomInt(14026, num(1L), num(6L)))));
        GbPrint.print(plus(15017, "i3 ", string(15019, randomInt(15026, num(1L), num(6L)))));
        Stats.seedRandom((GbNumber) num(42L));
        GbPrint.print(plus(19022, "r1again ", string(19024, round(19031, random(19037), num(6L)))));
        Stats.seedRandom((GbNumber) num(2024L));
        v_data = array(num(10L), num(20L), num(30L), num(40L), num(50L));
        v_sh = Stats.shuffle(v_data);
        GbPrint.print(plus(26022, "shuffle ", string(26024, v_sh)));
        GbPrint.print(plus(27026, "orig_intact ", string(27028, v_data)));
        GbPrint.print(plus(28026, "shuffle_sum ", string(28028, sum(28035, v_sh))));
        v_s3 = Stats.sample(v_data, num(3L));
        GbPrint.print(plus(31022, "sample3 ", string(31024, v_s3)));
        GbPrint.print(plus(32022, "sample0 ", string(32024, Stats.sample(v_data, num(0L)))));
        GbPrint.print(plus(33026, "sample_over ", string(33028, Stats.sample(v_data, num(9L)))));
        v_rs = Stats.resample(v_data, num(8L));
        GbPrint.print(plus(36024, "resample8 ", string(36026, v_rs)));
        GbPrint.print(plus(37027, "resample_len ", string(37029, len(37036, v_rs))));
        Stats.seedRandom((GbNumber) num(99L));
        v_bs = Stats.bootstrap(v_data, FN_stats_resample_test_avg, num(3000L));
        GbPrint.print(plus(42021, "boot_n ", string(42023, len(42030, v_bs))));
        GbPrint.print(plus(43024, "boot_mean ", string(43026, round(43033, mean(43039, v_bs), num(3L)))));
        GbPrint.print(plus(44022, "boot_se ", string(44024, round(44031, stdev(44037, v_bs), num(3L)))));
        GbPrint.print(plus(45025, "boot_empty ", string(45027, Stats.bootstrap(array(), FN_stats_resample_test_avg, num(10L)))));
    }

    static void stats_robust_se_test() {
        Object v_h0 = NOTHING;
        Object v_h1 = NOTHING;
        Object v_h2 = NOTHING;
        Object v_h3 = NOTHING;
        Object v_x1 = NOTHING;
        Object v_x2 = NOTHING;
        Object v_y = NOTHING;
        v_x1 = array(number("-0.052"), number("-0.111"), number("1.042"), number("-1.257"), number("0.745"), number("-1.711"), number("-0.206"), number("-0.235"), number("1.128"), number("-0.013"), number("-0.613"), number("1.374"), number("1.611"), number("-0.689"), number("0.692"), number("-0.448"), number("0.162"), number("0.257"), number("-1.275"), number("0.064"), number("-1.062"), number("-0.989"), number("-0.458"), number("-1.984"), number("-1.476"), number("0.232"), number("0.644"), number("0.852"), number("-0.464"), number("0.697"), number("1.568"), number("1.179"), number("-1.384"), number("-1.747"), number("0.403"), number("1.244"), number("-0.024"), number("0.953"), number("0.245"), number("0.224"), number("0.297"), number("0.221"), number("-0.423"), number("1.846"), number("0.92"), number("-0.558"), number("-0.285"), number("-1.041"), number("0.48"), number("-1.427"));
        v_x2 = array(number("2.659"), number("0.983"), number("2.414"), number("2.392"), number("1.997"), number("0.732"), number("2.458"), number("1.403"), number("2.217"), number("1.382"), number("2.592"), number("2.106"), number("0.504"), number("0.538"), number("2.55"), number("1.095"), number("1.143"), number("0.124"), number("1.902"), number("2.413"), number("2.692"), number("0.584"), number("2.572"), number("0.53"), number("1.121"), number("1.147"), number("1.712"), number("1.533"), number("1.587"), number("1.57"), number("2.796"), number("0.74"), number("0.625"), number("2.448"), number("0.912"), number("2.026"), number("2.771"), number("0.21"), number("2.345"), number("0.105"), number("1.527"), number("1.316"), number("2.072"), number("2.338"), number("0.142"), number("0.224"), number("1.815"), number("2.137"), number("0.452"), number("1.844"));
        v_y = array(number("-0.44"), number("-0.25"), number("0.212"), number("1.185"), number("0.797"), number("-0.16"), number("-0.827"), number("1.779"), number("-1.54"), number("-0.172"), number("0.034"), number("0.052"), number("0.872"), number("0.644"), number("0.964"), number("0.619"), number("0.047"), number("1.636"), number("-2.501"), number("-0.649"), number("-2.329"), number("0.275"), number("-0.925"), number("-2.461"), number("-0.698"), number("-0.042"), number("0.212"), number("0.6"), number("-0.607"), number("-0.151"), number("-0.942"), number("2.9"), number("-3.17"), number("-1.16"), number("0.269"), number("0.1"), number("-1.322"), number("1.625"), number("-0.335"), number("1.799"), number("0.09"), number("-0.171"), number("-1.28"), number("2.846"), number("2.262"), number("0.15"), number("0.978"), number("-0.602"), number("0.926"), number("-0.361"));
        v_h0 = Stats.olsRobust(v_y, array(v_x1, v_x2), "HC0");
        GbPrint.print(plus(17107, plus(17101, plus(17064, plus(17058, plus(17021, "HC0 se ", string(17023, round(17030, get(17049, get(17038, v_h0, "std_errors"), num(0L)), num(5L)))), " "), string(17066, round(17073, get(17092, get(17081, v_h0, "std_errors"), num(1L)), num(5L)))), " "), string(17109, round(17116, get(17135, get(17124, v_h0, "std_errors"), num(2L)), num(5L)))));
        v_h1 = Stats.olsRobust(v_y, array(v_x1, v_x2), "HC1");
        GbPrint.print(plus(19107, plus(19101, plus(19064, plus(19058, plus(19021, "HC1 se ", string(19023, round(19030, get(19049, get(19038, v_h1, "std_errors"), num(0L)), num(5L)))), " "), string(19066, round(19073, get(19092, get(19081, v_h1, "std_errors"), num(1L)), num(5L)))), " "), string(19109, round(19116, get(19135, get(19124, v_h1, "std_errors"), num(2L)), num(5L)))));
        v_h2 = Stats.olsRobust(v_y, array(v_x1, v_x2), "HC2");
        GbPrint.print(plus(21107, plus(21101, plus(21064, plus(21058, plus(21021, "HC2 se ", string(21023, round(21030, get(21049, get(21038, v_h2, "std_errors"), num(0L)), num(5L)))), " "), string(21066, round(21073, get(21092, get(21081, v_h2, "std_errors"), num(1L)), num(5L)))), " "), string(21109, round(21116, get(21135, get(21124, v_h2, "std_errors"), num(2L)), num(5L)))));
        v_h3 = Stats.olsRobust(v_y, array(v_x1, v_x2), "HC3");
        GbPrint.print(plus(23107, plus(23101, plus(23064, plus(23058, plus(23021, "HC3 se ", string(23023, round(23030, get(23049, get(23038, v_h3, "std_errors"), num(0L)), num(5L)))), " "), string(23066, round(23073, get(23092, get(23081, v_h3, "std_errors"), num(1L)), num(5L)))), " "), string(23109, round(23116, get(23135, get(23124, v_h3, "std_errors"), num(2L)), num(5L)))));
        GbPrint.print(plus(24109, plus(24103, plus(24064, plus(24058, plus(24019, "coef ", string(24021, round(24028, get(24049, get(24036, v_h0, "coefficients"), num(0L)), num(5L)))), " "), string(24066, round(24073, get(24094, get(24081, v_h0, "coefficients"), num(1L)), num(5L)))), " "), string(24111, round(24118, get(24139, get(24126, v_h0, "coefficients"), num(2L)), num(5L)))));
        GbPrint.print(plus(25061, plus(25055, plus(25020, "HC3 p ", string(25022, round(25029, get(25046, get(25037, v_h3, "p_values"), num(1L)), num(5L)))), " "), string(25063, round(25070, get(25087, get(25078, v_h3, "p_values"), num(2L)), num(5L)))));
        GbPrint.print(plus(28020, "guard ", string(28022, Stats.olsRobust(array(num(1L), num(2L)), array(array(num(1L), num(2L))), "HC1"))));
    }

    static void stats_timeseries_test() {
        Object v_a = NOTHING;
        Object v_ac = NOTHING;
        Object v_d1 = NOTHING;
        Object v_ew = NOTHING;
        Object v_ho = NOTHING;
        Object v_hs = NOTHING;
        Object v_hw = NOTHING;
        Object v_pc = NOTHING;
        Object v_se = NOTHING;
        Object v_sm = NOTHING;
        Object v_ws = NOTHING;
        v_a = array(num(3L), num(1L), num(4L), num(1L), num(5L), num(9L), num(2L), num(6L), num(5L), num(3L), num(5L), num(8L), num(9L), num(7L), num(9L));
        v_sm = Stats.sma(v_a, num(3L));
        GbPrint.print(plus(13105, plus(13099, plus(13073, plus(13067, plus(13041, plus(13035, plus(13019, "sma3 ", string(13021, get(13030, v_sm, num(1L)))), " "), string(13043, round(13050, get(13058, v_sm, num(2L)), num(6L)))), " "), string(13075, round(13082, get(13090, v_sm, num(4L)), num(6L)))), " "), string(13107, round(13114, get(13122, v_sm, num(14L)), num(6L)))));
        v_ew = Stats.ewma(v_a, number("0.3"));
        GbPrint.print(plus(17115, plus(17109, plus(17083, plus(17077, plus(17051, plus(17045, plus(17019, "ewma ", string(17021, round(17028, get(17036, v_ew, num(0L)), num(6L)))), " "), string(17053, round(17060, get(17068, v_ew, num(1L)), num(6L)))), " "), string(17085, round(17092, get(17100, v_ew, num(4L)), num(6L)))), " "), string(17117, round(17124, get(17132, v_ew, num(14L)), num(6L)))));
        v_d1 = Stats.diff(v_a, num(1L));
        GbPrint.print(plus(21112, plus(21106, plus(21080, plus(21074, plus(21048, plus(21042, plus(21024, "diff1 len ", string(21026, len(21033, v_d1))), " "), string(21050, round(21057, get(21065, v_d1, num(0L)), num(6L)))), " "), string(21082, round(21089, get(21097, v_d1, num(1L)), num(6L)))), " "), string(21114, round(21121, get(21129, v_d1, num(13L)), num(6L)))));
        v_ac = Stats.acf(v_a, num(5L));
        GbPrint.print(plus(25114, plus(25108, plus(25082, plus(25076, plus(25050, plus(25044, plus(25018, "acf ", string(25020, round(25027, get(25035, v_ac, num(0L)), num(6L)))), " "), string(25052, round(25059, get(25067, v_ac, num(1L)), num(6L)))), " "), string(25084, round(25091, get(25099, v_ac, num(3L)), num(6L)))), " "), string(25116, round(25123, get(25131, v_ac, num(4L)), num(6L)))));
        v_pc = Stats.pacf(v_a, num(5L));
        GbPrint.print(plus(27115, plus(27109, plus(27083, plus(27077, plus(27051, plus(27045, plus(27019, "pacf ", string(27021, round(27028, get(27036, v_pc, num(0L)), num(6L)))), " "), string(27053, round(27060, get(27068, v_pc, num(1L)), num(6L)))), " "), string(27085, round(27092, get(27100, v_pc, num(4L)), num(6L)))), " "), string(27117, round(27124, get(27132, v_pc, num(5L)), num(6L)))));
        v_se = Stats.ses(v_a, number("0.3"), num(2L));
        GbPrint.print(plus(31108, plus(31102, plus(31069, plus(31057, plus(31024, "ses level ", string(31026, round(31033, get(31047, get(31041, v_se, "level"), num(14L)), num(6L)))), " fit12 "), string(31071, round(31078, get(31093, get(31086, v_se, "fitted"), num(1L)), num(6L)))), " "), string(31110, round(31117, get(31132, get(31125, v_se, "fitted"), num(2L)), num(6L)))));
        GbPrint.print(plus(32099, plus(32093, plus(32058, plus(32049, plus(32022, "ses sse ", string(32024, round(32031, get(32039, v_se, "sse"), num(6L)))), " fc "), string(32060, round(32067, get(32084, get(32075, v_se, "forecast"), num(0L)), num(6L)))), " "), string(32101, round(32108, get(32125, get(32116, v_se, "forecast"), num(1L)), num(6L)))));
        v_hs = array(num(10L), num(12L), num(14L), num(16L), num(18L), num(20L));
        v_ho = Stats.holt(v_hs, number("0.5"), number("0.3"), num(3L));
        GbPrint.print(plus(37069, plus(37057, plus(37025, "holt level ", string(37027, round(37034, get(37048, get(37042, v_ho, "level"), num(5L)), num(6L)))), " trend "), string(37071, round(37078, get(37092, get(37086, v_ho, "trend"), num(5L)), num(6L)))));
        GbPrint.print(plus(38104, plus(38098, plus(38063, plus(38057, plus(38022, "holt fc ", string(38024, round(38031, get(38048, get(38039, v_ho, "forecast"), num(0L)), num(6L)))), " "), string(38065, round(38072, get(38089, get(38080, v_ho, "forecast"), num(1L)), num(6L)))), " "), string(38106, round(38113, get(38130, get(38121, v_ho, "forecast"), num(2L)), num(6L)))));
        v_ws = array(num(10L), num(20L), num(30L), num(40L), num(12L), num(22L), num(32L), num(42L), num(14L), num(24L), num(34L), num(44L), num(16L), num(26L), num(36L), num(46L));
        v_hw = Stats.holtWinters(v_ws, number("0.5"), number("0.3"), number("0.2"), num(4L), num(4L));
        GbPrint.print(plus(43064, plus(43052, plus(43023, "hw level ", string(43025, round(43032, get(43040, v_hw, "level"), num(6L)))), " trend "), string(43066, round(43073, get(43081, v_hw, "trend"), num(6L)))));
        GbPrint.print(plus(44143, plus(44137, plus(44102, plus(44096, plus(44061, plus(44055, plus(44020, "hw fc ", string(44022, round(44029, get(44046, get(44037, v_hw, "forecast"), num(0L)), num(6L)))), " "), string(44063, round(44070, get(44087, get(44078, v_hw, "forecast"), num(1L)), num(6L)))), " "), string(44104, round(44111, get(44128, get(44119, v_hw, "forecast"), num(2L)), num(6L)))), " "), string(44145, round(44152, get(44169, get(44160, v_hw, "forecast"), num(3L)), num(6L)))));
        GbPrint.print(plus(45060, plus(45054, plus(45021, "hw fit ", string(45023, round(45030, get(45045, get(45038, v_hw, "fitted"), num(4L)), num(6L)))), " "), string(45062, round(45069, get(45084, get(45077, v_hw, "fitted"), num(5L)), num(6L)))));
        GbPrint.print(plus(48024, "guard_sma ", string(48026, Stats.sma(v_a, num(0L)))));
        GbPrint.print(plus(49025, "guard_ewma ", string(49027, Stats.ewma(v_a, number("1.5")))));
        GbPrint.print(plus(50024, "guard_acf ", string(50026, Stats.acf(v_a, num(20L)))));
        GbPrint.print(plus(51023, "guard_hw ", string(51025, Stats.holtWinters(v_ws, number("0.5"), number("0.3"), number("0.2"), num(10L), num(4L)))));
    }

    private static final GbFunction FN_survival_test_check = new GbFunction(new GbFunction.Name("check", null),
            3, invocation -> survival_test_check(invocation.argument(0), invocation.argument(1), invocation.argument(2)));

    static Object survival_test_check(Object v_label, Object v_expected, Object v_actual) {
        if (truth(21005, equal(21017, v_expected, v_actual))) {
            GbPrint.print(plus(22023, "ok   ", v_label));
            return true;
        }
        GbPrint.print(plus(25097, plus(25080, plus(25067, plus(25048, plus(25031, plus(25023, "MISMATCH ", v_label), ": expected '"), string(25050, v_expected)), "', got '"), string(25082, v_actual)), "'"));
        return false;
    }

    static void survival_test() {
        Object v_alle = NOTHING;
        Object v_bad_count = NOTHING;
        Object v_big = NOTHING;
        Object v_ce = NOTHING;
        Object v_cg = NOTHING;
        Object v_ct = NOTHING;
        Object v_de = NOTHING;
        Object v_dt = NOTHING;
        Object v_few_e = NOTHING;
        Object v_few_t = NOTHING;
        Object v_fit = NOTHING;
        Object v_half = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_lr = NOTHING;
        Object v_mfit = NOTHING;
        Object v_mono = NOTHING;
        Object v_mp_e = NOTHING;
        Object v_mp_t = NOTHING;
        Object v_nm = NOTHING;
        Object v_noise = NOTHING;
        Object v_p = NOTHING;
        Object v_pl_e = NOTHING;
        Object v_pl_t = NOTHING;
        Object v_results = NOTHING;
        Object v_self_lr = NOTHING;
        Object v_tiny = NOTHING;
        Object v_v = NOTHING;
        Object v_verdict = NOTHING;
        v_results = array();
        v_mp_t = array(num(6L), num(6L), num(6L), num(6L), num(7L), num(9L), num(10L), num(10L), num(11L), num(13L), num(16L), num(17L), num(19L), num(20L), num(22L), num(23L), num(25L), num(32L), num(32L), num(34L), num(35L));
        v_mp_e = array(num(1L), num(1L), num(1L), num(0L), num(1L), num(0L), num(1L), num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L));
        v_pl_t = array(num(1L), num(1L), num(2L), num(2L), num(3L), num(4L), num(4L), num(5L), num(5L), num(8L), num(8L), num(8L), num(8L), num(11L), num(11L), num(12L), num(12L), num(15L), num(17L), num(22L), num(23L));
        v_pl_e = array(num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L));
        GbPrint.print("-- Kaplan-Meier against the published trial");
        v_k = Stats.kaplanMeier(v_mp_t, v_mp_e);
        v_results = append(35001, v_results, survival_test_check("it estimates", true, get(35046, v_k, "ok")));
        v_results = append(36001, v_results, survival_test_check("21 subjects", num(21L), get(36043, v_k, "n")));
        v_results = append(37001, v_results, survival_test_check("9 relapses, the rest censored", num(9L), get(37060, v_k, "n_events")));
        v_results = append(38001, v_results, survival_test_check("median remission is 23 weeks", num(23L), get(38060, v_k, "median")));
        v_results = append(39001, v_results, survival_test_check("and it was reached", true, get(39052, v_k, "median_reached")));
        v_results = append(40001, v_results, survival_test_check("S(10) matches the textbook", number("0.7529"), round(40061, Stats.survivalAt(v_k, num(10L)), num(4L))));
        v_results = append(41001, v_results, survival_test_check("S(23) matches the textbook", number("0.4482"), round(41061, Stats.survivalAt(v_k, num(23L)), num(4L))));
        GbPrint.print("");
        GbPrint.print("-- the curve's own structure");
        v_results = append(45001, v_results, survival_test_check("the first event time is week 6", num(6L), get(45067, get(45061, v_k, "times"), num(0L))));
        v_results = append(46001, v_results, survival_test_check("all 21 are at risk then", num(21L), get(46063, get(46055, v_k, "at_risk"), num(0L))));
        v_results = append(47001, v_results, survival_test_check("3 relapse at week 6", num(3L), get(47057, get(47050, v_k, "events"), num(0L))));
        v_results = append(48001, v_results, survival_test_check("1 is censored at week 6", num(1L), get(48063, get(48054, v_k, "censored"), num(0L))));
        v_results = append(51001, v_results, survival_test_check("so S(6) is 1 - 3/21", number("0.857142857"), round(51059, get(51075, get(51066, v_k, "survival"), num(0L)), num(9L))));
        v_mono = true;
        v_i = num(1L);
        while (truth(55001, less(55009, v_i, len(55011, get(55016, v_k, "survival"))))) {
            if (truth(56005, greater(56022, get(56018, get(56009, v_k, "survival"), v_i), get(56034, get(56025, v_k, "survival"), minus(56036, v_i, num(1L)))))) {
                v_mono = false;
            }
            v_i = plus(59007, v_i, num(1L));
        }
        v_results = append(61001, v_results, survival_test_check("survival never increases", true, v_mono));
        v_results = append(62001, v_results, survival_test_check("before the first event survival is 1", num(1L), Stats.survivalAt(v_k, num(0L))));
        GbPrint.print("");
        GbPrint.print("-- the placebo arm");
        v_p = Stats.kaplanMeier(v_pl_t, v_pl_e);
        v_results = append(67001, v_results, survival_test_check("every placebo subject relapsed", num(21L), get(67062, v_p, "n_events")));
        v_results = append(68001, v_results, survival_test_check("median 8 weeks, as published", num(8L), get(68059, v_p, "median")));
        GbPrint.print("");
        GbPrint.print("-- log-rank against the published chi-square");
        v_lr = Stats.logrank(v_mp_t, v_mp_e, v_pl_t, v_pl_e);
        v_results = append(73001, v_results, survival_test_check("it runs", true, get(73042, v_lr, "ok")));
        v_results = append(74001, v_results, survival_test_check("chi-square 16.79 as published", number("16.793"), round(74064, get(74072, v_lr, "chi_squared"), num(3L))));
        v_results = append(75001, v_results, survival_test_check("on 1 degree of freedom", num(1L), get(75054, v_lr, "df")));
        v_results = append(76001, v_results, survival_test_check("p is far below 0.0001", true, less(76059, get(76056, v_lr, "p"), number("0.0001"))));
        v_results = append(77001, v_results, survival_test_check("9 relapses observed on 6-MP", num(9L), get(77059, v_lr, "observed_a")));
        v_results = append(79001, v_results, survival_test_check("many more expected under the null", true, greater(79080, get(79068, v_lr, "expected_a"), num(19L))));
        v_results = append(81001, v_results, survival_test_check("observed and expected totals agree", true, equal(81107, round(81067, plus(81087, get(81075, v_lr, "observed_a"), get(81091, v_lr, "observed_b")), num(6L)), round(81109, plus(81129, get(81117, v_lr, "expected_a"), get(81133, v_lr, "expected_b")), num(6L)))));
        v_self_lr = Stats.logrank(v_mp_t, v_mp_e, v_mp_t, v_mp_e);
        v_results = append(84001, v_results, survival_test_check("a group against itself gives chi-square 0", num(0L), round(84071, get(84084, v_self_lr, "chi_squared"), num(10L))));
        GbPrint.print("");
        GbPrint.print("-- CENSORING, done wrong on purpose");
        v_dt = array();
        v_de = array();
        v_i = num(0L);
        while (truth(92001, less(92009, v_i, len(92011, v_mp_t)))) {
            if (truth(93005, equal(93016, get(93012, v_mp_e, v_i), num(1L)))) {
                v_dt = append(94009, v_dt, get(94024, v_mp_t, v_i));
                v_de = append(95009, v_de, num(1L));
            }
            v_i = plus(97007, v_i, num(1L));
        }
        v_results = append(99001, v_results, survival_test_check("dropping censored subjects understates survival", num(10L), get(99104, Stats.kaplanMeier(v_dt, v_de), "median")));
        v_alle = array();
        v_i = num(0L);
        while (truth(103001, less(103009, v_i, len(103011, v_mp_t)))) {
            v_alle = append(104005, v_alle, num(1L));
            v_i = plus(105007, v_i, num(1L));
        }
        v_results = append(107001, v_results, survival_test_check("counting them as events also understates it", num(16L), get(107104, Stats.kaplanMeier(v_mp_t, v_alle), "median")));
        v_results = append(108001, v_results, survival_test_check("only the correct handling gives 23", num(23L), get(108066, v_k, "median")));
        GbPrint.print("");
        GbPrint.print("-- a median that does not exist");
        v_few_t = array(num(5L), num(8L), num(12L), num(20L), num(30L));
        v_few_e = array(num(1L), num(0L), num(0L), num(0L), num(0L));
        v_nm = Stats.kaplanMeier(v_few_t, v_few_e);
        v_results = append(117001, v_results, survival_test_check("the median is unknown, not the last time", true, isUnknown(117073, get(117086, v_nm, "median"))));
        v_results = append(118001, v_results, survival_test_check("and it says it was never reached", false, get(118068, v_nm, "median_reached")));
        v_results = append(119001, v_results, survival_test_check("the curve is still returned", number("0.8"), round(119059, get(119076, get(119067, v_nm, "survival"), num(0L)), num(6L))));
        GbPrint.print("");
        GbPrint.print("-- Greenwood standard errors");
        v_results = append(123001, v_results, survival_test_check("an error accompanies every point", len(123059, get(123064, v_k, "times")), len(123073, get(123078, v_k, "se"))));
        v_results = append(124001, v_results, survival_test_check("intervals are clamped into [0,1]", true, (switch (logic(124081, atLeast(124076, get(124072, get(124066, v_k, "lower"), num(0L)), num(0L)))) { case 0 -> false; case 1 -> logicalValue(124081, atMost(124096, get(124092, get(124086, v_k, "upper"), num(0L)), num(1L))); default -> unknownLogical(124081, atMost(124096, get(124092, get(124086, v_k, "upper"), num(0L)), num(1L)), false); })));
        v_results = append(129001, v_results, survival_test_check("Greenwood SE at week 6", number("0.076360355"), round(129062, get(129072, get(129069, v_k, "se"), num(0L)), num(9L))));
        v_results = append(130001, v_results, survival_test_check("Greenwood SE at week 7", number("0.086935285"), round(130062, get(130072, get(130069, v_k, "se"), num(1L)), num(9L))));
        v_results = append(131001, v_results, survival_test_check("Greenwood SE at week 10", number("0.096349653"), round(131063, get(131073, get(131070, v_k, "se"), num(2L)), num(9L))));
        v_results = append(132001, v_results, survival_test_check("it accumulates, never shrinking", true, greater(132072, get(132068, get(132065, v_k, "se"), num(3L)), get(132078, get(132075, v_k, "se"), num(2L)))));
        GbPrint.print("");
        GbPrint.print("-- the median when survival lands EXACTLY on 0.5");
        v_half = Stats.kaplanMeier(array(num(10L), num(10L), num(20L), num(20L)), array(num(1L), num(1L), num(1L), num(1L)));
        v_results = append(141001, v_results, survival_test_check("S is exactly one half at week 10", number("0.5"), get(141077, get(141068, v_half, "survival"), num(0L))));
        v_results = append(142001, v_results, survival_test_check("so the median is 10, not 20", num(10L), get(142062, v_half, "median")));
        GbPrint.print("");
        GbPrint.print("-- refusals");
        v_results = append(146001, v_results, survival_test_check("mismatched lengths", false, get(146086, Stats.kaplanMeier(array(num(1L), num(2L), num(3L)), array(num(1L), num(0L))), "ok")));
        v_results = append(147001, v_results, survival_test_check("a negative time", false, get(147082, Stats.kaplanMeier(array(num(1L), num(-2L)), array(num(1L), num(0L))), "ok")));
        v_results = append(148001, v_results, survival_test_check("no observations", false, get(148075, Stats.kaplanMeier(array(), array()), "ok")));
        v_results = append(149001, v_results, survival_test_check("log-rank checks both groups", false, get(149097, Stats.logrank(array(num(1L), num(2L)), array(num(1L), num(1L)), array(num(3L)), array(num(1L), num(1L))), "ok")));
        v_results = append(150001, v_results, survival_test_check("no events at all", false, get(150088, Stats.logrank(array(num(1L), num(2L)), array(num(0L), num(0L)), array(num(3L), num(4L)), array(num(0L), num(0L))), "ok")));
        GbPrint.print("");
        GbPrint.print("-- Cox proportional hazards, against the PUBLISHED fit of this trial");
        v_ct = array(num(6L), num(6L), num(6L), num(6L), num(7L), num(9L), num(10L), num(10L), num(11L), num(13L), num(16L), num(17L), num(19L), num(20L), num(22L), num(23L), num(25L), num(32L), num(32L), num(34L), num(35L), num(1L), num(1L), num(2L), num(2L), num(3L), num(4L), num(4L), num(5L), num(5L), num(8L), num(8L), num(8L), num(8L), num(11L), num(11L), num(12L), num(12L), num(15L), num(17L), num(22L), num(23L));
        v_ce = array(num(1L), num(1L), num(1L), num(0L), num(1L), num(0L), num(1L), num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L));
        v_cg = array(num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L));
        v_fit = Stats.coxPh(v_ct, v_ce, v_cg);
        v_results = append(166001, v_results, survival_test_check("it fits", true, get(166043, v_fit, "ok")));
        v_results = append(167001, v_results, survival_test_check("and converges", true, get(167049, v_fit, "converged")));
        v_results = append(168001, v_results, survival_test_check("beta as published", number("1.5092"), round(168052, get(168074, get(168061, v_fit, "coefficients"), num(0L)), num(4L))));
        v_results = append(169001, v_results, survival_test_check("hazard ratio as published", number("4.523"), round(169059, get(169082, get(169068, v_fit, "hazard_ratios"), num(0L)), num(3L))));
        v_results = append(170001, v_results, survival_test_check("standard error as published", number("0.4096"), round(170062, get(170082, get(170071, v_fit, "std_errors"), num(0L)), num(4L))));
        v_results = append(171001, v_results, survival_test_check("z as published", number("3.685"), round(171048, get(171066, get(171057, v_fit, "z_values"), num(0L)), num(3L))));
        v_results = append(172001, v_results, survival_test_check("p as published", number("0.00023"), round(172050, get(172068, get(172059, v_fit, "p_values"), num(0L)), num(5L))));
        v_results = append(173001, v_results, survival_test_check("42 subjects, 30 events", true, (switch (logic(173066, equal(173061, get(173058, v_fit, "n"), num(42L)))) { case 0 -> false; case 1 -> logicalValue(173066, equal(173083, get(173073, v_fit, "n_events"), num(30L))); default -> unknownLogical(173066, equal(173083, get(173073, v_fit, "n_events"), num(30L)), false); })));
        v_results = append(174001, v_results, survival_test_check("the tie handling is stated", "breslow", get(174067, v_fit, "ties")));
        v_results = append(176001, v_results, survival_test_check("the hazard ratio is exp(beta)", round(176056, exp(176062, get(176082, get(176069, v_fit, "coefficients"), num(0L))), num(9L)), round(176092, get(176115, get(176101, v_fit, "hazard_ratios"), num(0L)), num(9L))));
        v_results = append(178001, v_results, survival_test_check("the interval brackets the estimate", true, (switch (logic(178104, less(178081, get(178077, get(178070, v_fit, "ci_low"), num(0L)), get(178100, get(178086, v_fit, "hazard_ratios"), num(0L))))) { case 0 -> false; case 1 -> logicalValue(178104, less(178129, get(178125, get(178111, v_fit, "hazard_ratios"), num(0L)), get(178142, get(178134, v_fit, "ci_high"), num(0L)))); default -> unknownLogical(178104, less(178129, get(178125, get(178111, v_fit, "hazard_ratios"), num(0L)), get(178142, get(178134, v_fit, "ci_high"), num(0L))), false); })));
        v_results = append(179001, v_results, survival_test_check("and excludes 1", true, greater(179061, get(179057, get(179050, v_fit, "ci_low"), num(0L)), num(1L))));
        GbPrint.print("");
        GbPrint.print("-- the SCALING trap: a hazard ratio is PER UNIT");
        v_tiny = array();
        for (Object item_187001 : iterable(187001, v_cg)) {
            v_v = item_187001;
            v_tiny = append(188005, v_tiny, times(188020, v_v, num(10000L)));
        }
        v_big = Stats.coxPh(v_ct, v_ce, v_tiny);
        v_results = append(191001, v_results, survival_test_check("per unit it reads as no effect", number("1.000151"), round(191067, get(191090, get(191076, v_big, "hazard_ratios"), num(0L)), num(6L))));
        v_results = append(192001, v_results, survival_test_check("over a stated interval it is the same effect", number("4.523"), round(192078, Stats.hrPer(v_big, num(0L), num(10000L)), num(3L))));
        v_results = append(193001, v_results, survival_test_check("hr_per refuses a covariate that is not there", true, isUnknown(193077, Stats.hrPer(v_big, num(5L), num(1L)))));
        GbPrint.print("");
        GbPrint.print("-- two covariates");
        v_noise = array();
        v_i = num(0L);
        while (truth(199001, less(199009, v_i, len(199011, v_ct)))) {
            v_noise = append(200005, v_noise, mod(200019, v_i, num(3L)));
            v_i = plus(201007, v_i, num(1L));
        }
        v_mfit = Stats.coxPh(v_ct, v_ce, array(v_cg, v_noise));
        v_results = append(204001, v_results, survival_test_check("both coefficients come back", num(2L), len(204057, get(204065, v_mfit, "coefficients"))));
        v_results = append(205001, v_results, survival_test_check("the treatment effect survives", true, less(205079, get(205075, get(205066, v_mfit, "p_values"), num(0L)), number("0.001"))));
        v_results = append(206001, v_results, survival_test_check("an uninformative covariate does not", true, greater(206085, get(206081, get(206072, v_mfit, "p_values"), num(1L)), number("0.05"))));
        GbPrint.print("");
        GbPrint.print("-- Cox refusals");
        v_results = append(210001, v_results, survival_test_check("mismatched event flags", false, get(210088, Stats.coxPh(array(num(1L), num(2L), num(3L)), array(num(1L), num(1L)), v_cg), "ok")));
        v_results = append(211001, v_results, survival_test_check("a covariate of the wrong length", false, get(211098, Stats.coxPh(array(num(1L), num(2L)), array(num(1L), num(1L)), array(array(num(1L)))), "ok")));
        v_results = append(212001, v_results, survival_test_check("no events at all", false, get(212083, Stats.coxPh(array(num(1L), num(2L)), array(num(0L), num(0L)), array(num(1L), num(2L))), "ok")));
        v_results = append(213001, v_results, survival_test_check("no covariates", false, get(213077, Stats.coxPh(array(num(1L), num(2L)), array(num(1L), num(1L)), array()), "ok")));
        v_bad_count = num(0L);
        for (Object item_216001 : iterable(216001, v_results)) {
            v_verdict = item_216001;
            if (truth(217005, not(217008, v_verdict))) {
                v_bad_count = plus(218019, v_bad_count, num(1L));
            }
        }
        GbPrint.print("");
        GbPrint.print(plus(223018, "checks: ", string(223020, count(223027, v_results))));
        GbPrint.print(plus(224022, "mismatches: ", string(224024, v_bad_count)));
    }

    private static final GbFunction FN_factor_analysis_test_check = new GbFunction(new GbFunction.Name("check", null),
            3, invocation -> factor_analysis_test_check(invocation.argument(0), invocation.argument(1), invocation.argument(2)));

    static Object factor_analysis_test_check(Object v_label, Object v_expected, Object v_actual) {
        if (truth(23005, equal(23017, v_expected, v_actual))) {
            GbPrint.print(plus(24023, "ok   ", v_label));
            return true;
        }
        GbPrint.print(plus(27097, plus(27080, plus(27067, plus(27048, plus(27031, plus(27023, "MISMATCH ", v_label), ": expected '"), string(27050, v_expected)), "', got '"), string(27082, v_actual)), "'"));
        return false;
    }

    private static final GbFunction FN_factor_analysis_test_dominant = new GbFunction(new GbFunction.Name("dominant", null),
            1, invocation -> factor_analysis_test_dominant(invocation.argument(0)));

    static Object factor_analysis_test_dominant(Object v_row) {
        if (truth(85005, atLeast(85020, abs(85008, get(85015, v_row, num(0L))), abs(85023, get(85030, v_row, num(1L)))))) {
            return num(0L);
        }
        return num(1L);
    }

    static void factor_analysis_test() {
        Object v_bad_count = NOTHING;
        Object v_c = NOTHING;
        Object v_clean = NOTHING;
        Object v_cols = NOTHING;
        Object v_f = NOTHING;
        Object v_fa = NOTHING;
        Object v_fb = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_in_band = NOTHING;
        Object v_j = NOTHING;
        Object v_lo = NOTHING;
        Object v_na = NOTHING;
        Object v_nb = NOTHING;
        Object v_nf = NOTHING;
        Object v_ok_sum = NOTHING;
        Object v_results = NOTHING;
        Object v_same = NOTHING;
        Object v_u = NOTHING;
        Object v_v0 = NOTHING;
        Object v_v1 = NOTHING;
        Object v_v2 = NOTHING;
        Object v_v3 = NOTHING;
        Object v_v4 = NOTHING;
        Object v_v5 = NOTHING;
        Object v_verdict = NOTHING;
        v_results = array();
        Stats.seedRandom((GbNumber) num(42L));
        v_v0 = array();
        v_v1 = array();
        v_v2 = array();
        v_v3 = array();
        v_v4 = array();
        v_v5 = array();
        v_i = num(0L);
        while (truth(37001, less(37009, v_i, num(300L)))) {
            v_fa = minus(38041, plus(38030, plus(38019, random(38010), random(38021)), random(38032)), number("1.5"));
            v_fb = minus(39041, plus(39030, plus(39019, random(39010), random(39021)), random(39032)), number("1.5"));
            v_v0 = append(40005, v_v0, plus(40025, times(40020, number("0.9"), v_fa), times(40031, number("0.2"), minus(40043, random(40034), number("0.5")))));
            v_v1 = append(41005, v_v1, plus(41026, times(41021, number("0.85"), v_fa), times(41032, number("0.2"), minus(41044, random(41035), number("0.5")))));
            v_v2 = append(42005, v_v2, plus(42025, times(42020, number("0.8"), v_fa), times(42031, number("0.2"), minus(42043, random(42034), number("0.5")))));
            v_v3 = append(43005, v_v3, plus(43025, times(43020, number("0.9"), v_fb), times(43031, number("0.2"), minus(43043, random(43034), number("0.5")))));
            v_v4 = append(44005, v_v4, plus(44026, times(44021, number("0.85"), v_fb), times(44032, number("0.2"), minus(44044, random(44035), number("0.5")))));
            v_v5 = append(45005, v_v5, plus(45025, times(45020, number("0.8"), v_fb), times(45031, number("0.2"), minus(45043, random(45034), number("0.5")))));
            v_i = plus(46007, v_i, num(1L));
        }
        v_cols = array(v_v0, v_v1, v_v2, v_v3, v_v4, v_v5);
        GbPrint.print("-- it fits the constructed structure");
        v_f = Stats.factorAnalysis(v_cols, record("factors", num(2L)));
        v_results = append(52001, v_results, factor_analysis_test_check("it fits", true, get(52041, v_f, "ok")));
        v_results = append(53001, v_results, factor_analysis_test_check("and converges", true, get(53047, v_f, "converged")));
        v_results = append(54001, v_results, factor_analysis_test_check("with no Heywood case", num(0L), get(54051, v_f, "heywood")));
        v_results = append(55001, v_results, factor_analysis_test_check("two factors", num(2L), get(55042, v_f, "n_factors")));
        v_results = append(56001, v_results, factor_analysis_test_check("six variables' loadings", num(6L), len(56053, get(56058, v_f, "loadings"))));
        v_results = append(57001, v_results, factor_analysis_test_check("and it rotated", true, get(57048, v_f, "rotated")));
        GbPrint.print("");
        GbPrint.print("-- THE BLOCK STRUCTURE IS RECOVERED");
        v_clean = true;
        v_i = num(0L);
        while (truth(66001, less(66009, v_i, num(6L)))) {
            v_hi = abs(67010, get(67027, get(67024, get(67015, v_f, "loadings"), v_i), num(0L)));
            v_lo = abs(68010, get(68027, get(68024, get(68015, v_f, "loadings"), v_i), num(1L)));
            if (truth(69005, greater(69011, v_lo, v_hi))) {
                v_hi = abs(70014, get(70031, get(70028, get(70019, v_f, "loadings"), v_i), num(1L)));
                v_lo = abs(71014, get(71031, get(71028, get(71019, v_f, "loadings"), v_i), num(0L)));
            }
            if (truth(73005, (switch (logic(73017, less(73011, v_hi, number("0.9")))) { case 1 -> true; case 0 -> logicalValue(73017, greater(73023, v_lo, number("0.15"))); default -> unknownLogical(73017, greater(73023, v_lo, number("0.15")), true); }))) {
                v_clean = false;
            }
            v_i = plus(76007, v_i, num(1L));
        }
        v_results = append(78001, v_results, factor_analysis_test_check("every variable loads >0.9 on one factor and <0.15 on the other", true, v_clean));
        v_results = append(86001, v_results, factor_analysis_test_check("v0, v1, v2 share a factor", true, (switch (logic(86108, equal(86082, factor_analysis_test_dominant(get(86077, get(86068, v_f, "loadings"), num(0L))), factor_analysis_test_dominant(get(86103, get(86094, v_f, "loadings"), num(1L)))))) { case 0 -> false; case 1 -> logicalValue(86108, equal(86136, factor_analysis_test_dominant(get(86131, get(86122, v_f, "loadings"), num(1L))), factor_analysis_test_dominant(get(86157, get(86148, v_f, "loadings"), num(2L))))); default -> unknownLogical(86108, equal(86136, factor_analysis_test_dominant(get(86131, get(86122, v_f, "loadings"), num(1L))), factor_analysis_test_dominant(get(86157, get(86148, v_f, "loadings"), num(2L)))), false); })));
        v_results = append(87001, v_results, factor_analysis_test_check("v3, v4, v5 share the other", true, (switch (logic(87109, equal(87083, factor_analysis_test_dominant(get(87078, get(87069, v_f, "loadings"), num(3L))), factor_analysis_test_dominant(get(87104, get(87095, v_f, "loadings"), num(4L)))))) { case 0 -> false; case 1 -> logicalValue(87109, equal(87137, factor_analysis_test_dominant(get(87132, get(87123, v_f, "loadings"), num(4L))), factor_analysis_test_dominant(get(87158, get(87149, v_f, "loadings"), num(5L))))); default -> unknownLogical(87109, equal(87137, factor_analysis_test_dominant(get(87132, get(87123, v_f, "loadings"), num(4L))), factor_analysis_test_dominant(get(87158, get(87149, v_f, "loadings"), num(5L)))), false); })));
        v_results = append(88001, v_results, factor_analysis_test_check("and the two blocks differ", true, unequal(88082, factor_analysis_test_dominant(get(88077, get(88068, v_f, "loadings"), num(0L))), factor_analysis_test_dominant(get(88104, get(88095, v_f, "loadings"), num(3L))))));
        GbPrint.print("");
        GbPrint.print("-- ROTATION CANNOT CHANGE FIT");
        v_u = Stats.factorAnalysis(v_cols, record("factors", num(2L), "rotate", false));
        v_results = append(96001, v_results, factor_analysis_test_check("the unrotated fit succeeds", true, get(96060, v_u, "ok")));
        v_results = append(97001, v_results, factor_analysis_test_check("it is marked unrotated", false, get(97057, v_u, "rotated")));
        v_same = true;
        v_i = num(0L);
        while (truth(100001, less(100009, v_i, num(6L)))) {
            if (truth(101005, unequal(101037, round(101008, get(101029, get(101015, v_u, "communalities"), v_i), num(9L)), round(101040, get(101061, get(101047, v_f, "communalities"), v_i), num(9L))))) {
                v_same = false;
            }
            v_i = plus(104007, v_i, num(1L));
        }
        v_results = append(106001, v_results, factor_analysis_test_check("communalities are identical to 9 places", true, v_same));
        v_results = append(108001, v_results, factor_analysis_test_check("unrotated, v0 loads on both factors", true, (switch (logic(108096, greater(108090, abs(108068, get(108085, get(108082, get(108073, v_u, "loadings"), num(0L)), num(0L))), number("0.5")))) { case 0 -> false; case 1 -> logicalValue(108096, greater(108122, abs(108100, get(108117, get(108114, get(108105, v_u, "loadings"), num(0L)), num(1L))), number("0.5"))); default -> unknownLogical(108096, greater(108122, abs(108100, get(108117, get(108114, get(108105, v_u, "loadings"), num(0L)), num(1L))), number("0.5")), false); })));
        GbPrint.print("");
        GbPrint.print("-- communality and uniqueness");
        v_ok_sum = true;
        v_i = num(0L);
        while (truth(116001, less(116009, v_i, num(6L)))) {
            if (truth(117005, unequal(117057, round(117008, plus(117033, get(117029, get(117015, v_f, "communalities"), v_i), get(117049, get(117036, v_f, "uniquenesses"), v_i)), num(9L)), num(1L)))) {
                v_ok_sum = false;
            }
            if (truth(120005, (switch (logic(120032, atLeast(120027, get(120023, get(120009, v_f, "communalities"), v_i), num(1L)))) { case 1 -> true; case 0 -> logicalValue(120032, atMost(120054, get(120050, get(120036, v_f, "communalities"), v_i), num(0L))); default -> unknownLogical(120032, atMost(120054, get(120050, get(120036, v_f, "communalities"), v_i), num(0L)), true); }))) {
                v_ok_sum = false;
            }
            v_i = plus(123007, v_i, num(1L));
        }
        v_results = append(125001, v_results, factor_analysis_test_check("communality plus uniqueness is 1, and h2 is in (0,1)", true, v_ok_sum));
        v_results = append(127001, v_results, factor_analysis_test_check("communalities are high, as constructed", true, greater(127090, get(127086, get(127072, v_f, "communalities"), num(0L)), number("0.9"))));
        GbPrint.print("");
        GbPrint.print("-- FA IS NOT PCA, and this is the tier that can tell");
        Stats.seedRandom((GbNumber) num(7L));
        v_c = array();
        v_i = num(0L);
        while (truth(143001, less(143009, v_i, num(6L)))) {
            v_c = append(144005, v_c, array());
            v_i = plus(145007, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(148001, less(148009, v_i, num(300L)))) {
            v_na = minus(149030, plus(149019, random(149010), random(149021)), num(1L));
            v_nb = minus(150030, plus(150019, random(150010), random(150021)), num(1L));
            v_j = num(0L);
            while (truth(152005, less(152013, v_j, num(3L)))) {
                v_c = set(153009, v_c, get(153017, v_c, v_j), v_j);
                v_c = appendAt(154009, v_c, plus(154031, times(154026, number("0.6"), v_na), times(154037, number("1.0"), minus(154049, random(154040), number("0.5")))), v_j);
                v_j = plus(155011, v_j, num(1L));
            }
            while (truth(157005, less(157013, v_j, num(6L)))) {
                v_c = set(158009, v_c, get(158017, v_c, v_j), v_j);
                v_c = appendAt(159009, v_c, plus(159031, times(159026, number("0.6"), v_nb), times(159037, number("1.0"), minus(159049, random(159040), number("0.5")))), v_j);
                v_j = plus(160011, v_j, num(1L));
            }
            v_i = plus(162007, v_i, num(1L));
        }
        v_nf = Stats.factorAnalysis(v_c, record("factors", num(2L)));
        v_results = append(165001, v_results, factor_analysis_test_check("it fits noisy data", true, get(165053, v_nf, "ok")));
        v_in_band = true;
        v_i = num(0L);
        while (truth(170001, less(170009, v_i, num(6L)))) {
            if (truth(171005, (switch (logic(171035, greater(171028, get(171024, get(171010, v_nf, "communalities"), v_i), number("0.55")))) { case 1 -> true; case 0 -> logicalValue(171035, less(171058, get(171054, get(171040, v_nf, "communalities"), v_i), number("0.25"))); default -> unknownLogical(171035, less(171058, get(171054, get(171040, v_nf, "communalities"), v_i), number("0.25")), true); }))) {
                v_in_band = false;
            }
            v_i = plus(174007, v_i, num(1L));
        }
        v_results = append(176001, v_results, factor_analysis_test_check("common variance only: communalities near 0.40, not 0.60", true, v_in_band));
        v_results = append(179001, v_results, factor_analysis_test_check("the block structure survives the noise", true, (switch (logic(179123, equal(179096, factor_analysis_test_dominant(get(179091, get(179082, v_nf, "loadings"), num(0L))), factor_analysis_test_dominant(get(179118, get(179109, v_nf, "loadings"), num(1L)))))) { case 0 -> false; case 1 -> logicalValue(179123, unequal(179152, factor_analysis_test_dominant(get(179147, get(179138, v_nf, "loadings"), num(0L))), factor_analysis_test_dominant(get(179175, get(179166, v_nf, "loadings"), num(4L))))); default -> unknownLogical(179123, unequal(179152, factor_analysis_test_dominant(get(179147, get(179138, v_nf, "loadings"), num(0L))), factor_analysis_test_dominant(get(179175, get(179166, v_nf, "loadings"), num(4L)))), false); })));
        GbPrint.print("");
        GbPrint.print("-- refusals");
        v_results = append(183001, v_results, factor_analysis_test_check("fewer than three variables", false, get(183107, Stats.factorAnalysis(array(v_v0, v_v1), record("factors", num(1L))), "ok")));
        v_results = append(184001, v_results, factor_analysis_test_check("more factors than variables", false, get(184104, Stats.factorAnalysis(v_cols, record("factors", num(6L))), "ok")));
        v_results = append(185001, v_results, factor_analysis_test_check("zero factors", false, get(185089, Stats.factorAnalysis(v_cols, record("factors", num(0L))), "ok")));
        v_results = append(186001, v_results, factor_analysis_test_check("columns of different lengths", false, get(186118, Stats.factorAnalysis(array(v_v0, v_v1, array(num(1L), num(2L), num(3L))), record("factors", num(1L))), "ok")));
        v_results = append(187001, v_results, factor_analysis_test_check("not an array of columns", false, get(187103, Stats.factorAnalysis(array(num(1L), num(2L), num(3L)), record("factors", num(1L))), "ok")));
        v_results = append(188001, v_results, factor_analysis_test_check("no variables at all", false, get(188094, Stats.factorAnalysis(array(), record("factors", num(1L))), "ok")));
        v_results = append(190001, v_results, factor_analysis_test_check("too few observations", false, get(190112, Stats.factorAnalysis(array(array(num(1L), num(2L)), array(num(2L), num(1L)), array(num(1L), num(1L))), record("factors", num(1L))), "ok")));
        v_bad_count = num(0L);
        for (Object item_193001 : iterable(193001, v_results)) {
            v_verdict = item_193001;
            if (truth(194005, not(194008, v_verdict))) {
                v_bad_count = plus(195019, v_bad_count, num(1L));
            }
        }
        GbPrint.print("");
        GbPrint.print(plus(200018, "checks: ", string(200020, count(200027, v_results))));
        GbPrint.print(plus(201022, "mismatches: ", string(201024, v_bad_count)));
    }

    private static final GbFunction FN_causal_test_check = new GbFunction(new GbFunction.Name("check", null),
            3, invocation -> causal_test_check(invocation.argument(0), invocation.argument(1), invocation.argument(2)));

    static Object causal_test_check(Object v_label, Object v_expected, Object v_actual) {
        if (truth(38005, equal(38017, v_expected, v_actual))) {
            GbPrint.print(plus(39023, "ok   ", v_label));
            return true;
        }
        GbPrint.print(plus(42097, plus(42080, plus(42067, plus(42048, plus(42031, plus(42023, "MISMATCH ", v_label), ": expected '"), string(42050, v_expected)), "', got '"), string(42082, v_actual)), "'"));
        return false;
    }

    private static final GbFunction FN_causal_test_within = new GbFunction(new GbFunction.Name("within", null),
            4, invocation -> causal_test_within(invocation.argument(0), invocation.argument(1), invocation.argument(2), invocation.argument(3)));

    static Object causal_test_within(Object v_label, Object v_lo, Object v_hi, Object v_actual) {
        if (truth(51005, isNumber(51008, v_actual))) {
            if (truth(52009, atLeast(52019, v_actual, v_lo))) {
                if (truth(53013, atMost(53023, v_actual, v_hi))) {
                    GbPrint.print(plus(54031, "ok   ", v_label));
                    return true;
                }
            }
        }
        GbPrint.print(plus(59109, plus(59092, plus(59080, plus(59067, plus(59060, plus(59047, plus(59031, plus(59023, "MISMATCH ", v_label), ": expected "), string(59049, v_lo)), ".."), string(59069, v_hi)), ", got '"), string(59094, v_actual)), "'"));
        return false;
    }

    private static final GbFunction FN_causal_test_sum_sq_dev = new GbFunction(new GbFunction.Name("sum_sq_dev", null),
            1, invocation -> causal_test_sum_sq_dev(invocation.argument(0)));

    static Object causal_test_sum_sq_dev(Object v_xs) {
        Object v_m = NOTHING;
        Object v_s = NOTHING;
        Object v_v = NOTHING;
        v_m = mean(64009, v_xs);
        v_s = num(0L);
        for (Object item_66005 : iterable(66005, v_xs)) {
            v_v = item_66005;
            v_s = plus(67015, v_s, times(67025, minus(67020, v_v, v_m), minus(67030, v_v, v_m)));
        }
        return v_s;
    }

    private static final GbFunction FN_causal_test_make_panel = new GbFunction(new GbFunction.Name("make_panel", null),
            1, invocation -> causal_test_make_panel(invocation.argument(0)));

    static Object causal_test_make_panel(Object v_drift) {
        Object v_p = NOTHING;
        Object v_ps = NOTHING;
        Object v_t = NOTHING;
        Object v_ts = NOTHING;
        Object v_u = NOTHING;
        Object v_ys = NOTHING;
        v_ys = array();
        v_ts = array();
        v_ps = array();
        v_u = num(0L);
        while (truth(477005, less(477013, v_u, num(24L)))) {
            v_t = num(0L);
            if (truth(479009, atLeast(479014, v_u, num(12L)))) {
                v_t = num(1L);
            }
            v_p = num(1L);
            while (truth(483009, atMost(483017, v_p, num(6L)))) {
                v_ys = append(484013, v_ys, plus(484063, plus(484047, plus(484037, plus(484027, num(10L), times(484033, number("0.5"), v_p)), times(484043, number("0.3"), v_t)), times(484059, times(484055, v_drift, v_t), v_p)), times(484069, number("0.2"), minus(484086, mod(484072, plus(484078, v_u, v_p), num(5L)), num(2L)))));
                v_ts = append(485013, v_ts, v_t);
                v_ps = append(486013, v_ps, v_p);
                v_p = plus(487015, v_p, num(1L));
            }
            v_u = plus(489011, v_u, num(1L));
        }
        return record("y", v_ys, "t", v_ts, "p", v_ps);
    }

    static void causal_test() {
        Object v_a = NOTHING;
        Object v_a1 = NOTHING;
        Object v_a2 = NOTHING;
        Object v_a3 = NOTHING;
        Object v_aug = NOTHING;
        Object v_b = NOTHING;
        Object v_bad_count = NOTHING;
        Object v_biv = NOTHING;
        Object v_bp = NOTHING;
        Object v_bt = NOTHING;
        Object v_ci = NOTHING;
        Object v_civ = NOTHING;
        Object v_cls = NOTHING;
        Object v_clu = NOTHING;
        Object v_cov1 = NOTHING;
        Object v_cx = NOTHING;
        Object v_cy = NOTHING;
        Object v_cz = NOTHING;
        Object v_d = NOTHING;
        Object v_d1 = NOTHING;
        Object v_d2 = NOTHING;
        Object v_d3 = NOTHING;
        Object v_db = NOTHING;
        Object v_dc = NOTHING;
        Object v_dgap = NOTHING;
        Object v_dp = NOTHING;
        Object v_dt = NOTHING;
        Object v_dy = NOTHING;
        Object v_e = NOTHING;
        Object v_eaug = NOTHING;
        Object v_ec = NOTHING;
        Object v_efs = NOTHING;
        Object v_ehf = NOTHING;
        Object v_eiv = NOTHING;
        Object v_enc = NOTHING;
        Object v_eols = NOTHING;
        Object v_epln = NOTHING;
        Object v_err2 = NOTHING;
        Object v_eru = NOTHING;
        Object v_ev = NOTHING;
        Object v_ex = NOTHING;
        Object v_ey = NOTHING;
        Object v_ez = NOTHING;
        Object v_flat = NOTHING;
        Object v_fr = NOTHING;
        Object v_fs = NOTHING;
        Object v_fu = NOTHING;
        Object v_h3 = NOTHING;
        Object v_hand = NOTHING;
        Object v_hand_f = NOTHING;
        Object v_hand_se = NOTHING;
        Object v_hc1 = NOTHING;
        Object v_hf = NOTHING;
        Object v_i = NOTHING;
        Object v_idio = NOTHING;
        Object v_iva = NOTHING;
        Object v_ivb = NOTHING;
        Object v_ivh = NOTHING;
        Object v_ix = NOTHING;
        Object v_iya = NOTHING;
        Object v_iyb = NOTHING;
        Object v_iz = NOTHING;
        Object v_j = NOTHING;
        Object v_l1 = NOTHING;
        Object v_l2 = NOTHING;
        Object v_l3 = NOTHING;
        Object v_n0 = NOTHING;
        Object v_n1 = NOTHING;
        Object v_naive_a = NOTHING;
        Object v_naive_b = NOTHING;
        Object v_oiv = NOTHING;
        Object v_olsa = NOTHING;
        Object v_ow = NOTHING;
        Object v_ox = NOTHING;
        Object v_oy = NOTHING;
        Object v_oz1 = NOTHING;
        Object v_oz2 = NOTHING;
        Object v_p = NOTHING;
        Object v_pc = NOTHING;
        Object v_pf = NOTHING;
        Object v_plain = NOTHING;
        Object v_pp = NOTHING;
        Object v_pt = NOTHING;
        Object v_pt2 = NOTHING;
        Object v_pv = NOTHING;
        Object v_py = NOTHING;
        Object v_r = NOTHING;
        Object v_results = NOTHING;
        Object v_rr = NOTHING;
        Object v_rss = NOTHING;
        Object v_rss_r = NOTHING;
        Object v_rss_u = NOTHING;
        Object v_ru = NOTHING;
        Object v_sg = NOTHING;
        Object v_shift = NOTHING;
        Object v_sing = NOTHING;
        Object v_sx0 = NOTHING;
        Object v_sx1 = NOTHING;
        Object v_sy0 = NOTHING;
        Object v_sy1 = NOTHING;
        Object v_t = NOTHING;
        Object v_t1 = NOTHING;
        Object v_t2 = NOTHING;
        Object v_tg = NOTHING;
        Object v_tilt = NOTHING;
        Object v_tinter = NOTHING;
        Object v_tt = NOTHING;
        Object v_ty = NOTHING;
        Object v_u = NOTHING;
        Object v_v = NOTHING;
        Object v_verdict = NOTHING;
        Object v_vhat = NOTHING;
        Object v_vi = NOTHING;
        Object v_w = NOTHING;
        Object v_wald = NOTHING;
        Object v_wiv = NOTHING;
        Object v_worst = NOTHING;
        Object v_wx = NOTHING;
        Object v_wy = NOTHING;
        Object v_wz = NOTHING;
        Object v_xi = NOTHING;
        Object v_yy2 = NOTHING;
        Object v_zi = NOTHING;
        v_results = array();
        GbPrint.print("== DiD: the estimate IS a difference of differences ==");
        v_dy = array(num(10L), num(11L), num(12L), num(13L), num(20L), num(21L), num(26L), num(27L));
        v_dt = array(num(0L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(1L));
        v_dp = array(num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(1L), num(1L));
        v_d = Stats.did(v_dy, v_dt, v_dp, record());
        v_results = append(74001, v_results, causal_test_check("it fits", true, get(74041, v_d, "ok")));
        v_results = append(75001, v_results, causal_test_check("control_pre", number("10.5"), get(75051, get(75045, v_d, "means"), "control_pre")));
        v_results = append(76001, v_results, causal_test_check("control_post", number("12.5"), get(76052, get(76046, v_d, "means"), "control_post")));
        v_results = append(77001, v_results, causal_test_check("treated_pre", number("20.5"), get(77051, get(77045, v_d, "means"), "treated_pre")));
        v_results = append(78001, v_results, causal_test_check("treated_post", number("26.5"), get(78052, get(78046, v_d, "means"), "treated_post")));
        v_hand = minus(79053, minus(79030, get(79016, get(79010, v_d, "means"), "treated_post"), get(79039, get(79033, v_d, "means"), "treated_pre")), minus(79077, get(79063, get(79057, v_d, "means"), "control_post"), get(79086, get(79080, v_d, "means"), "control_pre")));
        v_results = append(80001, v_results, causal_test_check("the regression coefficient equals the hand arithmetic", round(80080, v_hand, num(10L)), round(80097, get(80104, v_d, "att"), num(10L))));
        v_results = append(81001, v_results, causal_test_check("and so does diff_in_means", round(81052, v_hand, num(10L)), round(81069, get(81076, v_d, "diff_in_means"), num(10L))));
        v_results = append(82001, v_results, causal_test_check("which is 4", num(4L), round(82040, get(82047, v_d, "att"), num(10L))));
        v_results = append(83001, v_results, causal_test_check("the fit is saturated", true, get(83054, v_d, "saturated")));
        v_results = append(84001, v_results, causal_test_check("each cell is counted", num(2L), get(84058, get(84051, v_d, "counts"), "treated_post")));
        v_results = append(85001, v_results, causal_test_check("classic covariance by default", "classic", get(85068, v_d, "cov_type")));
        v_results = append(86001, v_results, causal_test_check("df is n - 4", num(4L), get(86042, v_d, "df")));
        v_results = append(87001, v_results, causal_test_check("the interval brackets the estimate", true, (switch (logic(87086, less(87078, get(87068, v_d, "conf_low"), get(87081, v_d, "att")))) { case 0 -> false; case 1 -> logicalValue(87086, less(87096, get(87091, v_d, "att"), get(87099, v_d, "conf_high"))); default -> unknownLogical(87086, less(87096, get(87091, v_d, "att"), get(87099, v_d, "conf_high")), false); })));
        GbPrint.print("");
        GbPrint.print("-- booleans are accepted as indicators, and nothing else is");
        v_bt = array(false, false, false, false, true, true, true, true);
        v_bp = array(false, false, true, true, false, false, true, true);
        v_db = Stats.did(v_dy, v_bt, v_bp, record());
        v_results = append(94001, v_results, causal_test_check("true/false give the same estimate", round(94060, get(94067, v_d, "att"), num(10L)), round(94078, get(94086, v_db, "att"), num(10L))));
        v_results = append(95001, v_results, causal_test_check("a string indicator is refused", false, get(95119, Stats.did(v_dy, array("a", "a", "a", "a", "b", "b", "b", "b"), v_dp, record()), "ok")));
        v_results = append(96001, v_results, causal_test_check("and 2 is not an indicator", false, get(96099, Stats.did(v_dy, array(num(0L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(2L)), v_dp, record()), "ok")));
        GbPrint.print("");
        GbPrint.print("-- a covariate breaks the identity, and `saturated` says so");
        v_cov1 = array(num(0L), num(1L), num(0L), num(1L), num(0L), num(1L), num(4L), num(5L));
        v_dc = Stats.did(v_dy, v_dt, v_dp, record("covariates", v_cov1));
        v_results = append(104001, v_results, causal_test_check("it still fits", true, get(104048, v_dc, "ok")));
        v_results = append(105001, v_results, causal_test_check("but is not saturated", false, get(105056, v_dc, "saturated")));
        v_results = append(106001, v_results, causal_test_check("and the coefficient has moved off the cell arithmetic", false, equal(106104, round(106087, get(106095, v_dc, "att"), num(6L)), round(106106, get(106114, v_dc, "diff_in_means"), num(6L)))));
        v_results = append(107001, v_results, causal_test_check("while diff_in_means still reports the cells", num(4L), round(107073, get(107081, v_dc, "diff_in_means"), num(10L))));
        GbPrint.print("");
        GbPrint.print("== CLUSTERING: the standard error a panel actually earns ==");
        v_py = array();
        v_pt = array();
        v_pp = array();
        v_pc = array();
        v_u = num(0L);
        while (truth(122001, less(122009, v_u, num(30L)))) {
            v_shift = times(123017, number("2.0"), minus(123034, mod(123020, times(123026, v_u, num(3L)), num(5L)), num(2L)));
            v_t = num(0L);
            if (truth(125005, atLeast(125010, v_u, num(15L)))) {
                v_t = num(1L);
            }
            v_p = num(0L);
            while (truth(129005, less(129013, v_p, num(20L)))) {
                v_pv = num(0L);
                if (truth(131009, atLeast(131014, v_p, num(10L)))) {
                    v_pv = num(1L);
                }
                v_idio = times(134021, number("0.05"), minus(134047, mod(134024, plus(134034, times(134030, v_u, num(3L)), times(134038, v_p, num(7L))), num(11L)), num(5L)));
                v_py = append(135009, v_py, plus(135071, plus(135058, plus(135043, plus(135033, plus(135022, num(5L), times(135028, number("0.7"), v_pv)), times(135039, number("0.2"), v_t)), times(135053, times(135049, number("1.5"), v_t), v_pv)), times(135066, v_shift, v_pv)), v_idio));
                v_pt = append(136009, v_pt, v_t);
                v_pp = append(137009, v_pp, v_pv);
                v_pc = append(138009, v_pc, v_u);
                v_p = plus(139011, v_p, num(1L));
            }
            v_u = plus(141007, v_u, num(1L));
        }
        v_cls = Stats.did(v_py, v_pt, v_pp, record());
        v_clu = Stats.did(v_py, v_pt, v_pp, record("cluster", v_pc));
        v_results = append(145001, v_results, causal_test_check("both fits succeed", true, (switch (logic(145057, get(145053, v_cls, "ok"))) { case 0 -> false; case 1 -> logicalValue(145057, get(145064, v_clu, "ok")); default -> unknownLogical(145057, get(145064, v_clu, "ok"), false); })));
        v_results = append(146001, v_results, causal_test_check("the ESTIMATE is identical -- clustering changes uncertainty, not the answer", round(146102, get(146111, v_cls, "att"), num(12L)), round(146122, get(146131, v_clu, "att"), num(12L))));
        v_results = append(147001, v_results, causal_test_check("thirty clusters", num(30L), get(147049, v_clu, "clusters")));
        v_results = append(148001, v_results, causal_test_check("and df is G - 1, not n - p", num(29L), get(148060, v_clu, "df")));
        v_results = append(149001, v_results, causal_test_check("the estimate", number("1.49633333"), round(149051, get(149060, v_cls, "att"), num(8L))));
        v_results = append(150001, v_results, causal_test_check("the conventional standard error", number("0.328689"), round(150068, get(150077, v_cls, "std_error"), num(6L))));
        v_results = append(151001, v_results, causal_test_check("the clustered one", number("1.052655"), round(151054, get(151063, v_clu, "std_error"), num(6L))));
        v_results = append(152001, v_results, causal_test_within("understated by a factor of about three", number("3.15"), number("3.25"), divide(152092, get(152081, v_clu, "std_error"), get(152097, v_cls, "std_error"))));
        v_results = append(153001, v_results, causal_test_check("conventionally this is a discovery", true, less(153079, get(153070, v_cls, "p_value"), number("0.001"))));
        v_results = append(154001, v_results, causal_test_check("clustered, the data cannot tell it from zero", true, greater(154089, get(154080, v_clu, "p_value"), number("0.10"))));
        v_results = append(155001, v_results, causal_test_check("the covariance is labelled", "cluster", get(155067, v_clu, "cov_type")));
        v_results = append(156001, v_results, causal_test_check("one cluster is refused", false, get(156109, Stats.did(v_dy, v_dt, v_dp, record("cluster", array(num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L), num(1L)))), "ok")));
        GbPrint.print("");
        GbPrint.print("-- CR1 with one observation per cluster IS HC1");
        v_ty = array();
        v_t1 = array();
        v_t2 = array();
        v_tg = array();
        v_i = num(0L);
        while (truth(168001, less(168009, v_i, num(40L)))) {
            v_t1 = append(169005, v_t1, mod(169016, v_i, num(2L)));
            v_t2 = append(170005, v_t2, mod(170016, floor(170020, divide(170028, v_i, num(2L))), num(2L)));
            v_ty = append(171005, v_ty, plus(171106, plus(171065, minus(171036, plus(171018, num(3L), times(171024, number("1.4"), mod(171026, v_i, num(2L)))), times(171042, number("0.9"), mod(171044, floor(171048, divide(171056, v_i, num(2L))), num(2L)))), times(171083, times(171071, number("2.1"), mod(171073, v_i, num(2L))), mod(171085, floor(171089, divide(171097, v_i, num(2L))), num(2L)))), times(171113, number("0.35"), minus(171126, mod(171116, v_i, num(7L)), num(3L)))));
            v_tg = append(172005, v_tg, v_i);
            v_i = plus(173007, v_i, num(1L));
        }
        v_tinter = array();
        v_i = num(0L);
        while (truth(177001, less(177009, v_i, num(40L)))) {
            v_tinter = append(178005, v_tinter, times(178026, get(178022, v_t1, v_i), get(178030, v_t2, v_i)));
            v_i = plus(179007, v_i, num(1L));
        }
        v_sing = Stats.did(v_ty, v_t1, v_t2, record("cluster", v_tg));
        v_hc1 = Stats.olsRobust(v_ty, array(v_t1, v_t2, v_tinter), "HC1");
        v_results = append(183001, v_results, causal_test_check("both paths fit", true, get(183051, v_sing, "ok")));
        v_worst = num(0L);
        v_j = num(0L);
        while (truth(186001, less(186009, v_j, num(4L)))) {
            v_dgap = abs(187012, minus(187035, get(187031, get(187020, v_sing, "std_errors"), v_j), get(187051, get(187040, v_hc1, "std_errors"), v_j)));
            if (truth(188005, greater(188013, v_dgap, v_worst))) {
                v_worst = v_dgap;
            }
            v_j = plus(191007, v_j, num(1L));
        }
        v_results = append(193001, v_results, causal_test_check("every standard error agrees to 1e-12", true, less(193075, v_worst, number("0.000000000001"))));
        v_results = append(194001, v_results, causal_test_check("and they are not all zero", true, greater(194077, get(194073, get(194062, v_sing, "std_errors"), num(3L)), number("0.001"))));
        GbPrint.print("");
        GbPrint.print("== IV/2SLS: the estimate equals the Wald ratio ==");
        v_iz = array();
        v_ix = array();
        v_iya = array();
        v_iyb = array();
        v_i = num(0L);
        while (truth(207001, less(207009, v_i, num(60L)))) {
            v_zi = num(0L);
            if (truth(209005, equal(209018, mod(209008, v_i, num(2L)), num(1L)))) {
                v_zi = num(1L);
            }
            v_w = times(212013, number("0.1"), minus(212026, mod(212016, v_i, num(7L)), num(3L)));
            v_e = times(213014, number("0.05"), minus(213027, mod(213017, v_i, num(5L)), num(2L)));
            v_xi = plus(214025, plus(214021, plus(214012, num(1L), times(214016, num(2L), v_zi)), v_w), v_e);
            v_iz = append(215005, v_iz, v_zi);
            v_ix = append(216005, v_ix, v_xi);
            v_iya = append(217005, v_iya, plus(217030, plus(217019, num(3L), times(217025, number("1.5"), v_xi)), times(217034, num(2L), v_w)));
            v_iyb = append(218005, v_iyb, minus(218030, plus(218019, num(3L), times(218025, number("1.5"), v_xi)), times(218034, num(2L), v_w)));
            v_i = plus(219007, v_i, num(1L));
        }
        v_sy1 = num(0L);
        v_sy0 = num(0L);
        v_sx1 = num(0L);
        v_sx0 = num(0L);
        v_n1 = num(0L);
        v_n0 = num(0L);
        v_i = num(0L);
        while (truth(228001, less(228009, v_i, num(60L)))) {
            if (truth(229005, equal(229014, get(229010, v_iz, v_i), num(1L)))) {
                v_sy1 = plus(230019, v_sy1, get(230024, v_iya, v_i));
                v_sx1 = plus(231019, v_sx1, get(231023, v_ix, v_i));
                v_n1 = plus(232017, v_n1, num(1L));
            } else {
                v_sy0 = plus(234019, v_sy0, get(234024, v_iya, v_i));
                v_sx0 = plus(235019, v_sx0, get(235023, v_ix, v_i));
                v_n0 = plus(236017, v_n0, num(1L));
            }
            v_i = plus(238007, v_i, num(1L));
        }
        v_wald = divide(240030, minus(240018, divide(240013, v_sy1, v_n1), divide(240024, v_sy0, v_n0)), minus(240042, divide(240037, v_sx1, v_n1), divide(240048, v_sx0, v_n0)));
        v_iva = Stats.iv2sls(v_iya, v_ix, v_iz, record());
        v_results = append(242001, v_results, causal_test_check("it fits", true, get(242043, v_iva, "ok")));
        v_results = append(243001, v_results, causal_test_check("the 2SLS estimate IS the Wald ratio", round(243062, v_wald, num(10L)), round(243079, get(243088, v_iva, "estimate"), num(10L))));
        v_results = append(244001, v_results, causal_test_check("which is 1.5066445183", number("1.5066445183"), round(244062, get(244071, v_iva, "estimate"), num(10L))));
        v_results = append(245001, v_results, causal_test_check("exactly identified", num(0L), get(245051, v_iva, "overidentified")));
        v_results = append(246001, v_results, causal_test_check("one endogenous regressor, one instrument", true, (switch (logic(246092, equal(246088, get(246076, v_iva, "endogenous"), num(1L)))) { case 0 -> false; case 1 -> logicalValue(246092, equal(246112, get(246099, v_iva, "instruments"), num(1L))); default -> unknownLogical(246092, equal(246112, get(246099, v_iva, "instruments"), num(1L)), false); })));
        v_results = append(247001, v_results, causal_test_check("df is n - p", num(58L), get(247045, v_iva, "df")));
        v_olsa = Stats.ols(v_iya, v_ix);
        v_results = append(251001, v_results, causal_test_check("OLS is biased away from it", true, greater(251091, abs(251059, minus(251084, get(251080, get(251067, v_olsa, "coefficients"), num(1L)), number("1.5"))), abs(251093, minus(251110, get(251100, v_iva, "estimate"), number("1.5"))))));
        v_results = append(252001, v_results, causal_test_check("and the two do not agree", false, equal(252089, round(252058, get(252081, get(252068, v_olsa, "coefficients"), num(1L)), num(4L)), round(252091, get(252100, v_iva, "estimate"), num(4L)))));
        GbPrint.print("");
        GbPrint.print("-- the standard error, derived here from the structural residuals");
        v_fs = Stats.ols(v_ix, v_iz);
        v_rss = num(0L);
        v_i = num(0L);
        while (truth(261001, less(261009, v_i, num(60L)))) {
            v_r = minus(262038, minus(262016, get(262012, v_iya, v_i), get(262034, get(262021, v_iva, "coefficients"), num(0L))), times(262060, get(262056, get(262043, v_iva, "coefficients"), num(1L)), get(262064, v_ix, v_i)));
            v_rss = plus(263015, v_rss, times(263019, v_r, v_r));
            v_i = plus(264007, v_i, num(1L));
        }
        v_hand_se = sqrt(266011, divide(266027, divide(266021, v_rss, num(58L)), causal_test_sum_sq_dev(get(266042, v_fs, "fitted"))));
        v_results = append(267001, v_results, causal_test_check("the reported standard error matches it", round(267065, v_hand_se, num(12L)), round(267085, get(267094, v_iva, "std_error"), num(12L))));
        v_results = append(268001, v_results, causal_test_check("which is 0.051883171606", number("0.051883171606"), round(268066, get(268075, v_iva, "std_error"), num(12L))));
        GbPrint.print("");
        GbPrint.print("-- TRAP: two ordinary regressions give the same estimate and the wrong error");
        v_naive_a = Stats.ols(v_iya, get(277028, v_fs, "fitted"));
        v_results = append(278001, v_results, causal_test_check("naive and correct COEFFICIENTS agree to ten digits", round(278077, get(278086, v_iva, "estimate"), num(10L)), round(278102, get(278128, get(278115, v_naive_a, "coefficients"), num(1L)), num(10L))));
        v_results = append(279001, v_results, causal_test_check("the standard errors do not", false, equal(279092, round(279060, get(279084, get(279073, v_naive_a, "std_errors"), num(1L)), num(8L)), round(279094, get(279103, v_iva, "std_error"), num(8L)))));
        v_results = append(280001, v_results, causal_test_within("here the naive one is 1.78x too LARGE", number("1.75"), number("1.81"), divide(280099, get(280095, get(280084, v_naive_a, "std_errors"), num(1L)), get(280104, v_iva, "std_error"))));
        v_ivb = Stats.iv2sls(v_iyb, v_ix, v_iz, record());
        v_naive_b = Stats.ols(v_iyb, get(283028, v_fs, "fitted"));
        v_results = append(284001, v_results, causal_test_check("with the confounding reversed the estimate still agrees", round(284082, get(284091, v_ivb, "estimate"), num(10L)), round(284107, get(284133, get(284120, v_naive_b, "coefficients"), num(1L)), num(10L))));
        v_results = append(285001, v_results, causal_test_within("but now the naive error is 2.7x too SMALL", number("0.36"), number("0.37"), divide(285103, get(285099, get(285088, v_naive_b, "std_errors"), num(1L)), get(285108, v_ivb, "std_error"))));
        v_results = append(286001, v_results, causal_test_check("which is the direction that manufactures significance", true, less(286108, get(286104, get(286093, v_naive_b, "std_errors"), num(1L)), get(286113, v_ivb, "std_error"))));
        v_results = append(287001, v_results, causal_test_check("the two datasets have the SAME correct standard error", round(287080, get(287089, v_iva, "std_error"), num(12L)), round(287106, get(287115, v_ivb, "std_error"), num(12L))));
        v_results = append(288001, v_results, causal_test_check("so the naive answer is not merely conservative", true, (switch (logic(288117, greater(288101, get(288097, get(288086, v_naive_a, "std_errors"), num(1L)), get(288106, v_iva, "std_error")))) { case 0 -> false; case 1 -> logicalValue(288117, less(288143, get(288139, get(288128, v_naive_b, "std_errors"), num(1L)), get(288148, v_ivb, "std_error"))); default -> unknownLogical(288117, less(288143, get(288139, get(288128, v_naive_b, "std_errors"), num(1L)), get(288148, v_ivb, "std_error")), false); })));
        GbPrint.print("");
        GbPrint.print("== diagnostics ==");
        v_results = append(294001, v_results, causal_test_check("the first-stage F is the instrument's t squared", round(294074, times(294095, get(294091, get(294082, v_fs, "t_values"), num(1L)), get(294108, get(294099, v_fs, "t_values"), num(1L))), num(8L)), round(294117, get(294141, get(294138, get(294126, v_iva, "first_stage"), num(0L)), "f_stat"), num(8L))));
        v_results = append(295001, v_results, causal_test_check("this instrument is strong", true, greater(295080, get(295061, v_iva, "min_first_stage_f"), num(1000L))));
        v_results = append(296001, v_results, causal_test_check("so nothing is flagged", false, get(296058, v_iva, "weak")));
        v_results = append(297001, v_results, causal_test_check("and there is no note", "", get(297054, v_iva, "note")));
        v_wz = array();
        v_wx = array();
        v_wy = array();
        v_i = num(0L);
        while (truth(304001, less(304009, v_i, num(60L)))) {
            v_zi = minus(305020, mod(305010, v_i, num(3L)), num(1L));
            v_w = times(306013, number("1.0"), minus(306031, mod(306016, times(306022, v_i, num(7L)), num(13L)), num(6L)));
            v_wz = append(307005, v_wz, v_zi);
            v_wx = append(308005, v_wx, plus(308030, plus(308018, num(1L), times(308025, number("0.15"), v_zi)), v_w));
            v_wy = append(309005, v_wy, minus(309046, plus(309018, num(3L), times(309024, number("1.5"), plus(309041, plus(309029, num(1L), times(309036, number("0.15"), v_zi)), v_w))), times(309052, number("1.5"), v_w)));
            v_i = plus(310007, v_i, num(1L));
        }
        v_wiv = Stats.iv2sls(v_wy, v_wx, v_wz, record());
        v_results = append(313001, v_results, causal_test_check("a weak instrument still produces an estimate", true, get(313080, v_wiv, "ok")));
        v_results = append(314001, v_results, causal_test_check("its first-stage F is below ten", true, less(314089, get(314081, get(314078, get(314066, v_wiv, "first_stage"), num(0L)), "f_stat"), num(10L))));
        v_results = append(315001, v_results, causal_test_check("it is flagged weak", true, get(315054, v_wiv, "weak")));
        v_results = append(316001, v_results, causal_test_check("and says why", true, contains(316045, get(316057, v_wiv, "note"), "weak instrument")));
        GbPrint.print("");
        GbPrint.print("-- Wu-Hausman: was the regressor endogenous at all?");
        v_vhat = get(321010, v_fs, "residuals");
        v_aug = Stats.ols(v_iya, array(v_ix, v_vhat));
        v_plain = Stats.ols(v_iya, v_ix);
        v_rss_u = num(0L);
        for (Object item_325001 : iterable(325001, get(325018, v_aug, "residuals"))) {
            v_r = item_325001;
            v_rss_u = plus(326019, v_rss_u, times(326023, v_r, v_r));
        }
        v_rss_r = num(0L);
        for (Object item_329001 : iterable(329001, get(329020, v_plain, "residuals"))) {
            v_r = item_329001;
            v_rss_r = plus(330019, v_rss_r, times(330023, v_r, v_r));
        }
        v_hand_f = divide(332032, divide(332027, minus(332018, v_rss_r, v_rss_u), num(1L)), divide(332041, v_rss_u, minus(332047, num(60L), num(3L))));
        v_results = append(333001, v_results, causal_test_check("the reported F matches the augmented regression", round(333074, v_hand_f, num(8L)), round(333092, get(333112, get(333101, v_iva, "wu_hausman"), "f_stat"), num(8L))));
        v_results = append(334001, v_results, causal_test_check("and it rejects exogeneity", true, less(334081, get(334072, get(334061, v_iva, "wu_hausman"), "p_value"), number("0.001"))));
        v_cy = array();
        v_cx = array();
        v_cz = array();
        v_i = num(0L);
        while (truth(341001, less(341009, v_i, num(60L)))) {
            v_zi = minus(342020, mod(342010, v_i, num(3L)), num(1L));
            v_v = times(343013, number("0.7"), minus(343031, mod(343016, times(343022, v_i, num(5L)), num(11L)), num(5L)));
            v_xi = plus(344023, plus(344012, num(1L), times(344018, number("1.8"), v_zi)), v_v);
            v_cz = append(345005, v_cz, v_zi);
            v_cx = append(346005, v_cx, v_xi);
            v_cy = append(347005, v_cy, plus(347029, plus(347018, num(3L), times(347024, number("1.5"), v_xi)), times(347035, number("0.4"), minus(347052, mod(347038, times(347044, v_i, num(3L)), num(7L)), num(3L)))));
            v_i = plus(348007, v_i, num(1L));
        }
        v_civ = Stats.iv2sls(v_cy, v_cx, v_cz, record());
        v_results = append(351001, v_results, causal_test_check("an exogenous regressor is not flagged endogenous", true, greater(351104, get(351095, get(351084, v_civ, "wu_hausman"), "p_value"), number("0.10"))));
        v_results = append(352001, v_results, causal_test_check("and OLS and IV then agree closely", true, less(352120, abs(352066, minus(352104, get(352100, get(352087, Stats.ols(v_cy, v_cx), "coefficients"), num(1L)), get(352109, v_civ, "estimate"))), number("0.05"))));
        GbPrint.print("");
        GbPrint.print("-- Sargan: only where there is something to test");
        v_results = append(358001, v_results, causal_test_check("exactly identified reports no Sargan statistic", true, isUnknown(358079, get(358093, v_iva, "sargan"))));
        v_oz1 = array();
        v_oz2 = array();
        v_ow = array();
        v_ox = array();
        v_oy = array();
        v_i = num(0L);
        while (truth(366001, less(366009, v_i, num(80L)))) {
            v_a = minus(367019, mod(367009, v_i, num(3L)), num(1L));
            v_b = minus(368023, mod(368009, times(368015, v_i, num(7L)), num(5L)), num(2L));
            v_w = times(369013, number("0.4"), minus(369027, mod(369016, v_i, num(11L)), num(5L)));
            v_xi = plus(370032, plus(370022, plus(370012, num(1L), times(370018, number("1.5"), v_a)), times(370028, number("0.8"), v_b)), v_w);
            v_oz1 = append(371005, v_oz1, v_a);
            v_oz2 = append(372005, v_oz2, v_b);
            v_ow = append(373005, v_ow, v_w);
            v_ox = append(374005, v_ox, v_xi);
            v_oy = append(375005, v_oy, minus(375029, plus(375018, num(3L), times(375024, number("1.5"), v_xi)), times(375035, number("1.5"), v_w)));
            v_i = plus(376007, v_i, num(1L));
        }
        v_oiv = Stats.iv2sls(v_oy, v_ox, array(v_oz1, v_oz2), record());
        v_results = append(379001, v_results, causal_test_check("two instruments for one regressor is overidentified by one", num(1L), get(379091, v_oiv, "overidentified")));
        v_results = append(380001, v_results, causal_test_check("so a Sargan statistic exists", num(1L), get(380068, get(380061, v_oiv, "sargan"), "df")));
        v_sg = Stats.ols(get(382019, v_oiv, "residuals"), array(v_oz1, v_oz2));
        v_results = append(383001, v_results, causal_test_check("J is n times that regression's R-squared", round(383067, times(383076, num(80L), get(383080, v_sg, "r_squared")), num(8L)), round(383096, get(383112, get(383105, v_oiv, "sargan"), "statistic"), num(8L))));
        v_results = append(384001, v_results, causal_test_check("valid instruments are not rejected", true, greater(384086, get(384077, get(384070, v_oiv, "sargan"), "p_value"), number("0.10"))));
        v_biv = Stats.iv2sls(v_oy, v_ox, array(v_oz1, v_ow), record());
        v_results = append(388001, v_results, causal_test_check("an invalid instrument IS rejected", true, less(388085, get(388076, get(388069, v_biv, "sargan"), "p_value"), number("0.01"))));
        v_results = append(389001, v_results, causal_test_check("and its estimate is badly wrong", true, greater(389088, abs(389064, minus(389081, get(389071, v_biv, "estimate"), number("1.5"))), number("0.5"))));
        v_results = append(390001, v_results, causal_test_check("while the valid pair is close", true, less(390086, abs(390062, minus(390079, get(390069, v_oiv, "estimate"), number("1.5"))), number("0.1"))));
        GbPrint.print("");
        GbPrint.print("-- an included exogenous control instruments itself");
        v_ey = array();
        v_ex = array();
        v_ec = array();
        v_ez = array();
        v_ev = array();
        v_i = num(0L);
        while (truth(405001, less(405009, v_i, num(60L)))) {
            v_zi = minus(406020, mod(406010, v_i, num(4L)), number("1.5"));
            v_ci = minus(407031, mod(407010, floor(407014, divide(407022, v_i, num(4L))), num(5L)), num(2L));
            v_vi = minus(408032, mod(408010, floor(408014, divide(408022, v_i, num(20L))), num(3L)), num(1L));
            v_xi = plus(409034, plus(409023, plus(409012, num(1L), times(409018, number("1.6"), v_zi)), times(409029, number("0.7"), v_ci)), v_vi);
            v_ez = append(410005, v_ez, v_zi);
            v_ec = append(411005, v_ec, v_ci);
            v_ev = append(412005, v_ev, v_vi);
            v_ex = append(413005, v_ex, v_xi);
            v_ey = append(414005, v_ey, minus(414040, plus(414029, plus(414018, num(2L), times(414024, number("1.5"), v_xi)), times(414035, number("0.8"), v_ci)), times(414046, number("1.2"), v_vi)));
            v_i = plus(415007, v_i, num(1L));
        }
        v_eiv = Stats.iv2sls(v_ey, v_ex, v_ez, record("exog", v_ec));
        v_results = append(418001, v_results, causal_test_check("it fits with a control", true, get(418058, v_eiv, "ok")));
        v_results = append(419001, v_results, causal_test_check("one exogenous column", num(1L), get(419053, v_eiv, "exogenous")));
        v_results = append(420001, v_results, causal_test_check("the endogenous coefficient is recovered", number("1.5"), round(420071, get(420080, v_eiv, "estimate"), num(6L))));
        v_results = append(421001, v_results, causal_test_check("and so is the control's", number("0.8"), round(421055, get(421077, get(421064, v_eiv, "coefficients"), num(2L)), num(6L))));
        v_results = append(422001, v_results, causal_test_check("df counts all three parameters", num(57L), get(422064, v_eiv, "df")));
        v_efs = Stats.ols(v_ex, array(v_ec, v_ez));
        v_results = append(428001, v_results, causal_test_check("the first-stage F excludes the control", round(428065, times(428087, get(428083, get(428074, v_efs, "t_values"), num(2L)), get(428101, get(428092, v_efs, "t_values"), num(2L))), num(8L)), round(428110, get(428134, get(428131, get(428119, v_eiv, "first_stage"), num(0L)), "f_stat"), num(8L))));
        v_results = append(429001, v_results, causal_test_check("which is not the joint F over both columns", false, equal(429112, round(429076, get(429100, get(429097, get(429085, v_eiv, "first_stage"), num(0L)), "f_stat"), num(4L)), round(429114, times(429136, get(429132, get(429123, v_efs, "t_values"), num(1L)), get(429150, get(429141, v_efs, "t_values"), num(1L))), num(4L)))));
        v_results = append(430001, v_results, causal_test_check("and it tests one restriction", num(1L), get(430076, get(430073, get(430061, v_eiv, "first_stage"), num(0L)), "df1")));
        v_eaug = Stats.ols(v_ey, array(v_ex, v_ec, get(435034, v_efs, "residuals")));
        v_epln = Stats.ols(v_ey, array(v_ex, v_ec));
        v_eru = num(0L);
        for (Object item_438001 : iterable(438001, get(438019, v_eaug, "residuals"))) {
            v_r = item_438001;
            v_eru = plus(439015, v_eru, times(439019, v_r, v_r));
        }
        v_err2 = num(0L);
        for (Object item_442001 : iterable(442001, get(442019, v_epln, "residuals"))) {
            v_r = item_442001;
            v_err2 = plus(443017, v_err2, times(443021, v_r, v_r));
        }
        v_ehf = divide(445026, divide(445021, minus(445014, v_err2, v_eru), num(1L)), divide(445033, v_eru, minus(445039, num(60L), num(4L))));
        v_results = append(446001, v_results, causal_test_check("Wu-Hausman restricts only the first-stage residuals", round(446078, v_ehf, num(8L)), round(446093, get(446113, get(446102, v_eiv, "wu_hausman"), "f_stat"), num(8L))));
        v_results = append(447001, v_results, causal_test_check("on one and 56 degrees of freedom", true, (switch (logic(447088, equal(447084, get(447079, get(447068, v_eiv, "wu_hausman"), "df1"), num(1L)))) { case 0 -> false; case 1 -> logicalValue(447088, equal(447111, get(447106, get(447095, v_eiv, "wu_hausman"), "df2"), num(56L))); default -> unknownLogical(447088, equal(447111, get(447106, get(447095, v_eiv, "wu_hausman"), "df2"), num(56L)), false); })));
        v_results = append(448001, v_results, causal_test_check("and this regressor really is endogenous", true, less(448095, get(448086, get(448075, v_eiv, "wu_hausman"), "p_value"), number("0.001"))));
        v_eols = Stats.ols(v_ey, array(v_ex, v_ec));
        v_results = append(451001, v_results, causal_test_check("OLS does not recover it", false, equal(451088, round(451057, get(451080, get(451067, v_eols, "coefficients"), num(1L)), num(6L)), number("1.5"))));
        v_enc = Stats.iv2sls(v_ey, v_ex, v_ez, record());
        v_results = append(458001, v_results, causal_test_check("dropping an orthogonal control leaves the estimate alone", number("1.5"), round(458088, get(458097, v_enc, "estimate"), num(6L))));
        v_results = append(459001, v_results, causal_test_check("but the standard error grows", true, greater(459075, get(459064, v_enc, "std_error"), get(459080, v_eiv, "std_error"))));
        GbPrint.print("");
        GbPrint.print("== pre-trends: the testable half of parallel trends ==");
        v_flat = causal_test_make_panel(num(0L));
        v_pf = Stats.preTrends(get(487027, v_flat, "y"), get(487035, v_flat, "t"), get(487043, v_flat, "p"), num(5L));
        v_results = append(488001, v_results, causal_test_check("it fits", true, get(488042, v_pf, "ok")));
        v_results = append(489001, v_results, causal_test_check("four pre-periods", num(4L), get(489048, v_pf, "periods")));
        v_results = append(490001, v_results, causal_test_check("the last is the omitted reference", num(4L), get(490065, v_pf, "reference")));
        v_results = append(491001, v_results, causal_test_check("so three leads are tested", num(3L), get(491057, v_pf, "df1")));
        v_results = append(492001, v_results, causal_test_check("and three are reported", num(3L), count(492052, get(492060, v_pf, "leads"))));
        v_results = append(493001, v_results, causal_test_check("the first lead is period 1", num(1L), get(493067, get(493064, get(493058, v_pf, "leads"), num(0L)), "period")));
        v_results = append(494001, v_results, causal_test_check("parallel trends are not rejected", true, greater(494076, get(494067, v_pf, "p_value"), number("0.10"))));
        v_results = append(495001, v_results, causal_test_check("only the pre-period rows are used", num(96L), get(495066, v_pf, "n")));
        v_results = append(496001, v_results, causal_test_check("and the result refuses to be read as proof", true, contains(496075, get(496086, v_pf, "note"), "not evidence for it")));
        v_tilt = causal_test_make_panel(number("0.35"));
        v_pt2 = Stats.preTrends(get(499028, v_tilt, "y"), get(499036, v_tilt, "t"), get(499044, v_tilt, "p"), num(5L));
        v_results = append(500001, v_results, causal_test_check("a diverging treated group is caught", true, less(500080, get(500071, v_pt2, "p_value"), number("0.001"))));
        v_results = append(501001, v_results, causal_test_check("and the leads carry the drift", true, less(501087, get(501074, get(501071, get(501065, v_pt2, "leads"), num(0L)), "coefficient"), number("-0.5"))));
        v_results = append(502001, v_results, causal_test_check("the ESTIMATE is untouched by any of this", true, get(502076, v_pt2, "ok")));
        v_d1 = array();
        v_d2 = array();
        v_d3 = array();
        v_l1 = array();
        v_l2 = array();
        v_l3 = array();
        v_tt = array();
        v_yy2 = array();
        v_i = num(0L);
        while (truth(514001, less(514009, v_i, len(514011, get(514019, v_flat, "y"))))) {
            if (truth(515005, less(515018, get(515014, get(515012, v_flat, "p"), v_i), num(5L)))) {
                v_yy2 = append(516009, v_yy2, get(516027, get(516025, v_flat, "y"), v_i));
                v_tt = append(517009, v_tt, get(517026, get(517024, v_flat, "t"), v_i));
                v_a1 = num(0L);
                v_a2 = num(0L);
                v_a3 = num(0L);
                if (truth(521009, equal(521022, get(521018, get(521016, v_flat, "p"), v_i), num(1L)))) {
                    v_a1 = num(1L);
                }
                if (truth(524009, equal(524022, get(524018, get(524016, v_flat, "p"), v_i), num(2L)))) {
                    v_a2 = num(1L);
                }
                if (truth(527009, equal(527022, get(527018, get(527016, v_flat, "p"), v_i), num(3L)))) {
                    v_a3 = num(1L);
                }
                v_d1 = append(530009, v_d1, v_a1);
                v_d2 = append(531009, v_d2, v_a2);
                v_d3 = append(532009, v_d3, v_a3);
                v_l1 = append(533009, v_l1, times(533023, v_a1, get(533031, get(533029, v_flat, "t"), v_i)));
                v_l2 = append(534009, v_l2, times(534023, v_a2, get(534031, get(534029, v_flat, "t"), v_i)));
                v_l3 = append(535009, v_l3, times(535023, v_a3, get(535031, get(535029, v_flat, "t"), v_i)));
            }
            v_i = plus(537007, v_i, num(1L));
        }
        v_fu = Stats.ols(v_yy2, array(v_tt, v_d1, v_d2, v_d3, v_l1, v_l2, v_l3));
        v_fr = Stats.ols(v_yy2, array(v_tt, v_d1, v_d2, v_d3));
        v_ru = num(0L);
        for (Object item_542001 : iterable(542001, get(542017, v_fu, "residuals"))) {
            v_r = item_542001;
            v_ru = plus(543013, v_ru, times(543017, v_r, v_r));
        }
        v_rr = num(0L);
        for (Object item_546001 : iterable(546001, get(546017, v_fr, "residuals"))) {
            v_r = item_546001;
            v_rr = plus(547013, v_rr, times(547017, v_r, v_r));
        }
        v_hf = divide(549022, divide(549017, minus(549011, v_rr, v_ru), num(3L)), divide(549028, v_ru, minus(549034, num(96L), num(8L))));
        v_results = append(550001, v_results, causal_test_check("the reported F is that F", round(550051, v_hf, num(8L)), round(550065, get(550073, v_pf, "f_stat"), num(8L))));
        v_results = append(551001, v_results, causal_test_check("on 3 and 88 degrees of freedom", true, (switch (logic(551074, equal(551070, get(551065, v_pf, "df1"), num(3L)))) { case 0 -> false; case 1 -> logicalValue(551074, equal(551085, get(551080, v_pf, "df2"), num(88L))); default -> unknownLogical(551074, equal(551085, get(551080, v_pf, "df2"), num(88L)), false); })));
        GbPrint.print("");
        GbPrint.print("== refusals: each one names what is wrong ==");
        v_results = append(555001, v_results, causal_test_check("under-identification is named by count", "under-identified: 1 excluded instrument(s) for 2 endogenous regressor(s)", get(555177, Stats.iv2sls(v_iya, array(v_ix, v_iz), v_iz, record()), "message")));
        v_results = append(556001, v_results, causal_test_check("an empty cell is refused", false, get(556104, Stats.did(array(num(1L), num(2L), num(3L), num(4L)), array(num(0L), num(0L), num(1L), num(1L)), array(num(0L), num(1L), num(0L), num(0L)), record()), "ok")));
        v_results = append(557001, v_results, causal_test_check("and named", "no observations in the treated_post cell", get(557126, Stats.did(array(num(1L), num(2L), num(3L), num(4L)), array(num(0L), num(0L), num(1L), num(1L)), array(num(0L), num(1L), num(0L), num(0L)), record()), "message")));
        v_results = append(558001, v_results, causal_test_check("a length mismatch is named", true, contains(558059, get(558096, Stats.did(v_dy, array(num(0L), num(1L)), v_dp, record()), "message"), "treated has 2 rows")));
        v_results = append(559001, v_results, causal_test_check("a bad covariance option is named", true, contains(559065, get(559110, Stats.did(v_dy, v_dt, v_dp, record("hc", "HC9")), "message"), "HC0, HC1, HC2 or HC3")));
        v_results = append(560001, v_results, causal_test_check("an empty y is refused", false, get(560080, Stats.did(array(), array(), array(), record()), "ok")));
        v_results = append(561001, v_results, causal_test_check("too few observations is refused", false, get(561103, Stats.iv2sls(array(num(1L), num(2L)), array(num(1L), num(2L)), array(num(1L), num(2L)), record()), "ok")));
        v_results = append(562001, v_results, causal_test_check("a single pre-period cannot be tested", true, contains(562069, get(562121, Stats.preTrends(get(562099, v_flat, "y"), get(562107, v_flat, "t"), get(562115, v_flat, "p"), num(2L)), "message"), "at least two pre-treatment periods")));
        v_results = append(563001, v_results, causal_test_check("no pre-periods at all is refused", false, get(563109, Stats.preTrends(get(563087, v_flat, "y"), get(563095, v_flat, "t"), get(563103, v_flat, "p"), num(1L)), "ok")));
        v_results = append(564001, v_results, causal_test_check("a cluster column of the wrong length is refused", true, contains(564080, get(564130, Stats.did(v_dy, v_dt, v_dp, record("cluster", array(num(1L), num(2L)))), "message"), "cluster has 2 rows")));
        v_results = append(565001, v_results, causal_test_check("an instrument column of the wrong length is refused", true, contains(565084, get(565128, Stats.iv2sls(v_iya, v_ix, array(num(1L), num(2L), num(3L)), record()), "message"), "instrument column")));
        v_results = append(566001, v_results, causal_test_check("a duplicated instrument is refused", true, contains(566067, get(566113, Stats.iv2sls(v_oy, v_ox, array(v_oz1, v_oz1), record()), "message"), "singular")));
        GbPrint.print("");
        GbPrint.print("== robust covariance options still work here ==");
        v_h3 = Stats.did(v_py, v_pt, v_pp, record("hc", "HC3"));
        v_results = append(571001, v_results, causal_test_check("HC3 fits", true, get(571043, v_h3, "ok")));
        v_results = append(572001, v_results, causal_test_check("labelled", "HC3", get(572044, v_h3, "cov_type")));
        v_results = append(573001, v_results, causal_test_check("same estimate", round(573040, get(573049, v_cls, "att"), num(12L)), round(573060, get(573068, v_h3, "att"), num(12L))));
        v_results = append(574001, v_results, causal_test_check("different standard error", false, equal(574081, round(574058, get(574066, v_h3, "std_error"), num(8L)), round(574083, get(574092, v_cls, "std_error"), num(8L)))));
        v_ivh = Stats.iv2sls(v_iya, v_ix, v_iz, record("hc", "HC1"));
        v_results = append(576001, v_results, causal_test_check("2SLS takes them too", "HC1", get(576056, v_ivh, "cov_type")));
        v_results = append(577001, v_results, causal_test_check("with the same estimate", round(577049, get(577058, v_iva, "estimate"), num(12L)), round(577074, get(577083, v_ivh, "estimate"), num(12L))));
        v_bad_count = num(0L);
        for (Object item_580001 : iterable(580001, v_results)) {
            v_verdict = item_580001;
            if (truth(581005, not(581008, v_verdict))) {
                v_bad_count = plus(582019, v_bad_count, num(1L));
            }
        }
        GbPrint.print("");
        GbPrint.print(plus(587018, "checks: ", string(587020, count(587027, v_results))));
        GbPrint.print(plus(588022, "mismatches: ", string(588024, v_bad_count)));
    }

    private static final GbFunction FN_meta_analysis_test_check = new GbFunction(new GbFunction.Name("check", null),
            3, invocation -> meta_analysis_test_check(invocation.argument(0), invocation.argument(1), invocation.argument(2)));

    static Object meta_analysis_test_check(Object v_label, Object v_expected, Object v_actual) {
        if (truth(19005, equal(19017, v_expected, v_actual))) {
            GbPrint.print(plus(20023, "ok   ", v_label));
            return true;
        }
        GbPrint.print(plus(23097, plus(23080, plus(23067, plus(23048, plus(23031, plus(23023, "MISMATCH ", v_label), ": expected '"), string(23050, v_expected)), "', got '"), string(23082, v_actual)), "'"));
        return false;
    }

    static void meta_analysis_test() {
        Object v_b = NOTHING;
        Object v_bad_count = NOTHING;
        Object v_e = NOTHING;
        Object v_f = NOTHING;
        Object v_hf = NOTHING;
        Object v_hr = NOTHING;
        Object v_lg = NOTHING;
        Object v_opposite = NOTHING;
        Object v_r = NOTHING;
        Object v_raw = NOTHING;
        Object v_results = NOTHING;
        Object v_same = NOTHING;
        Object v_studies = NOTHING;
        Object v_verdict = NOTHING;
        v_results = array();
        v_studies = array(record("effect", number("0.5"), "variance", number("0.04")), record("effect", number("0.3"), "variance", number("0.02")), record("effect", number("0.7"), "variance", number("0.05")));
        GbPrint.print("-- fixed effect, against an independent computation");
        v_f = Stats.metaAnalysis(v_studies, record("model", "fixed"));
        v_results = append(33001, v_results, meta_analysis_test_check("it pools", true, get(33042, v_f, "ok")));
        v_results = append(34001, v_results, meta_analysis_test_check("estimate", number("0.4368421053"), round(34049, get(34056, v_f, "estimate"), num(10L))));
        v_results = append(35001, v_results, meta_analysis_test_check("standard error", number("0.1025978352"), round(35055, get(35062, v_f, "se"), num(10L))));
        v_results = append(36001, v_results, meta_analysis_test_check("weights are inverse-variance, in percent", number("26.3157895"), round(36079, get(36094, get(36086, v_f, "weights"), num(0L)), num(7L))));
        v_results = append(37001, v_results, meta_analysis_test_check("weights sum to 100", num(100L), round(37050, plus(37084, plus(37069, get(37065, get(37057, v_f, "weights"), num(0L)), get(37080, get(37072, v_f, "weights"), num(1L))), get(37095, get(37087, v_f, "weights"), num(2L))), num(6L))));
        GbPrint.print("");
        GbPrint.print("-- heterogeneity is reported whichever model is asked for");
        v_results = append(41001, v_results, meta_analysis_test_check("Cochran's Q", number("2.4210526316"), round(41052, get(41059, v_f, "q"), num(10L))));
        v_results = append(42001, v_results, meta_analysis_test_check("its df", num(2L), get(42037, v_f, "df")));
        v_results = append(43001, v_results, meta_analysis_test_check("I squared", number("17.391304"), round(43047, get(43054, v_f, "i_squared"), num(6L))));
        v_results = append(44001, v_results, meta_analysis_test_check("tau squared", number("0.0072727273"), round(44052, get(44059, v_f, "tau_squared"), num(10L))));
        GbPrint.print("");
        GbPrint.print("-- random effects (DerSimonian-Laird)");
        v_r = Stats.metaAnalysis(v_studies, record("model", "random"));
        v_results = append(49001, v_results, meta_analysis_test_check("estimate", number("0.4489741302"), round(49049, get(49056, v_r, "estimate"), num(10L))));
        v_results = append(50001, v_results, meta_analysis_test_check("standard error", number("0.1152544758"), round(50055, get(50062, v_r, "se"), num(10L))));
        v_results = append(53001, v_results, meta_analysis_test_check("it is never narrower than fixed", true, atLeast(53069, get(53065, v_r, "se"), get(53073, v_f, "se"))));
        v_results = append(54001, v_results, meta_analysis_test_check("the same heterogeneity is reported", number("2.4210526316"), round(54075, get(54082, v_r, "q"), num(10L))));
        GbPrint.print("");
        GbPrint.print("-- identical studies: an invariant, not a recorded number");
        v_same = array(record("effect", number("0.4"), "variance", number("0.02")), record("effect", number("0.4"), "variance", number("0.02")), record("effect", number("0.4"), "variance", number("0.02")));
        v_hf = Stats.metaAnalysis(v_same, record("model", "fixed"));
        v_hr = Stats.metaAnalysis(v_same, record("model", "random"));
        v_results = append(61001, v_results, meta_analysis_test_check("no heterogeneity", num(0L), get(61048, v_hr, "tau_squared")));
        v_results = append(62001, v_results, meta_analysis_test_check("I squared is zero", num(0L), get(62049, v_hr, "i_squared")));
        v_results = append(65001, v_results, meta_analysis_test_check("random and fixed coincide", true, equal(65070, get(65060, v_hr, "estimate"), get(65074, v_hf, "estimate"))));
        v_results = append(66001, v_results, meta_analysis_test_check("and so do their errors", true, equal(66061, get(66057, v_hr, "se"), get(66065, v_hf, "se"))));
        v_results = append(67001, v_results, meta_analysis_test_check("the estimate is the common effect", number("0.4"), round(67065, get(67073, v_hf, "estimate"), num(10L))));
        GbPrint.print("");
        GbPrint.print("-- RATIO MEASURES POOL ON THE LOG SCALE");
        v_opposite = array(record("effect", number("0.5"), "variance", number("0.04")), record("effect", number("2.0"), "variance", number("0.04")));
        v_raw = Stats.metaAnalysis(v_opposite, record("model", "fixed"));
        v_lg = Stats.metaAnalysis(v_opposite, record("model", "fixed", "scale", "ratio"));
        v_results = append(78001, v_results, meta_analysis_test_check("pooled as plain numbers it reads as an effect", number("1.25"), round(78078, get(78087, v_raw, "estimate"), num(10L))));
        v_results = append(79001, v_results, meta_analysis_test_check("pooled on the log scale it is exactly none", num(1L), round(79072, get(79080, v_lg, "estimate"), num(10L))));
        v_results = append(80001, v_results, meta_analysis_test_check("the interval is back-transformed too", true, (switch (logic(80083, less(80079, get(80071, v_lg, "ci_low"), num(1L)))) { case 0 -> false; case 1 -> logicalValue(80083, greater(80098, get(80089, v_lg, "ci_high"), num(1L))); default -> unknownLogical(80083, greater(80098, get(80089, v_lg, "ci_high"), num(1L)), false); })));
        v_results = append(81001, v_results, meta_analysis_test_check("and the log-scale estimate is kept", num(0L), round(81064, get(81072, v_lg, "log_estimate"), num(10L))));
        GbPrint.print("");
        GbPrint.print("-- refusals");
        v_results = append(85001, v_results, meta_analysis_test_check("a non-positive variance is infinite weight", false, get(85154, Stats.metaAnalysis(array(record("effect", num(1L), "variance", num(0L)), record("effect", num(2L), "variance", number("0.1"))), record()), "ok")));
        v_results = append(86001, v_results, meta_analysis_test_check("a study with neither variance nor se", false, get(86135, Stats.metaAnalysis(array(record("effect", num(1L)), record("effect", num(2L), "variance", number("0.1"))), record()), "ok")));
        v_results = append(87001, v_results, meta_analysis_test_check("fewer than two studies", false, get(87109, Stats.metaAnalysis(array(record("effect", num(1L), "variance", number("0.1"))), record()), "ok")));
        v_results = append(88001, v_results, meta_analysis_test_check("an unknown model is named", false, get(88107, Stats.metaAnalysis(v_studies, record("model", "bayes")), "ok")));
        v_results = append(89001, v_results, meta_analysis_test_check("an unknown scale is named", false, get(89107, Stats.metaAnalysis(v_studies, record("scale", "logit")), "ok")));
        v_results = append(90001, v_results, meta_analysis_test_check("a non-positive ratio cannot be logged", false, get(90168, Stats.metaAnalysis(array(record("effect", num(-1L), "variance", number("0.1")), record("effect", num(2L), "variance", number("0.1"))), record("scale", "ratio")), "ok")));
        v_results = append(91001, v_results, meta_analysis_test_check("a non-record study", false, get(91108, Stats.metaAnalysis(array(num(5L), record("effect", num(2L), "variance", number("0.1"))), record()), "ok")));
        GbPrint.print("");
        GbPrint.print("-- se is accepted in place of variance");
        v_b = Stats.metaAnalysis(array(record("effect", number("0.5"), "se", number("0.2")), record("effect", number("0.3"), "se", number("0.1414213562373095"))), record("model", "fixed"));
        v_results = append(96001, v_results, meta_analysis_test_check("same answer as the equivalent variances", true, get(96073, v_b, "ok")));
        v_results = append(97001, v_results, meta_analysis_test_check("and it agrees to 8 places", round(97052, get(97157, Stats.metaAnalysis(array(record("effect", number("0.5"), "variance", number("0.04")), record("effect", number("0.3"), "variance", number("0.02"))), record("model", "fixed")), "estimate"), num(8L)), round(97172, get(97179, v_b, "estimate"), num(8L))));
        GbPrint.print("");
        GbPrint.print("-- smd_variance, the bridge from a reported d");
        v_results = append(103001, v_results, meta_analysis_test_check("variance of a standardized mean difference", number("0.04125"), round(103078, Stats.smdVariance(number("0.5"), num(50L), num(50L)), num(10L))));
        v_results = append(104001, v_results, meta_analysis_test_check("a zero group size is refused", true, isUnknown(104061, Stats.smdVariance(number("0.5"), num(0L), num(50L)))));
        GbPrint.print("");
        GbPrint.print("-- Egger's test says when it cannot say much");
        v_e = Stats.eggersTest(v_studies);
        v_results = append(109001, v_results, meta_analysis_test_check("it runs", true, get(109041, v_e, "ok")));
        v_results = append(110001, v_results, meta_analysis_test_check("and warns that 3 studies is too few", true, contains(110068, get(110078, v_e, "note"), "not informative")));
        v_results = append(111001, v_results, meta_analysis_test_check("fewer than three is refused", false, get(111136, Stats.eggersTest(array(record("effect", num(1L), "variance", number("0.1")), record("effect", num(2L), "variance", number("0.1")))), "ok")));
        v_bad_count = num(0L);
        for (Object item_114001 : iterable(114001, v_results)) {
            v_verdict = item_114001;
            if (truth(115005, not(115008, v_verdict))) {
                v_bad_count = plus(116019, v_bad_count, num(1L));
            }
        }
        GbPrint.print("");
        GbPrint.print(plus(121018, "checks: ", string(121020, count(121027, v_results))));
        GbPrint.print(plus(122022, "mismatches: ", string(122024, v_bad_count)));
    }

    private static final GbFunction FN_event_study_test_check = new GbFunction(new GbFunction.Name("check", null),
            3, invocation -> event_study_test_check(invocation.argument(0), invocation.argument(1), invocation.argument(2)));

    static Object event_study_test_check(Object v_label, Object v_expected, Object v_actual) {
        if (truth(23005, equal(23017, v_expected, v_actual))) {
            GbPrint.print(plus(24023, "ok   ", v_label));
            return true;
        }
        GbPrint.print(plus(27097, plus(27080, plus(27067, plus(27048, plus(27031, plus(27023, "MISMATCH ", v_label), ": expected '"), string(27050, v_expected)), "', got '"), string(27082, v_actual)), "'"));
        return false;
    }

    static void event_study_test() {
        Object v_agg = NOTHING;
        Object v_asset_r = NOTHING;
        Object v_b = NOTHING;
        Object v_bad_count = NOTHING;
        Object v_c = NOTHING;
        Object v_d = NOTHING;
        Object v_dates = NOTHING;
        Object v_dirty = NOTHING;
        Object v_ds = NOTHING;
        Object v_e1 = NOTHING;
        Object v_e2 = NOTHING;
        Object v_early = NOTHING;
        Object v_ew = NOTHING;
        Object v_i = NOTHING;
        Object v_late = NOTHING;
        Object v_m = NOTHING;
        Object v_ma = NOTHING;
        Object v_market_r = NOTHING;
        Object v_mm = NOTHING;
        Object v_mon = NOTHING;
        Object v_near = NOTHING;
        Object v_r = NOTHING;
        Object v_results = NOTHING;
        Object v_sat = NOTHING;
        Object v_sw = NOTHING;
        Object v_verdict = NOTHING;
        Object v_w = NOTHING;
        Object v_wide = NOTHING;
        v_results = array();
        v_market_r = array();
        v_asset_r = array();
        v_i = num(0L);
        while (truth(35001, less(35009, v_i, num(200L)))) {
            v_m = times(36015, number("0.001"), minus(36028, mod(36018, v_i, num(7L)), num(3L)));
            v_market_r = append(37005, v_market_r, v_m);
            v_asset_r = append(38005, v_asset_r, times(38025, number("1.5"), v_m));
            v_i = plus(39007, v_i, num(1L));
        }
        v_asset_r = set(41001, v_asset_r, plus(41029, get(41023, v_asset_r, num(150L)), number("0.04")), num(150L));
        GbPrint.print("-- the market model recovers what was put in");
        v_r = Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "estimation", num(120L)));
        v_results = append(45001, v_results, event_study_test_check("it fits", true, get(45041, v_r, "ok")));
        v_results = append(46001, v_results, event_study_test_check("alpha is 0", num(0L), round(46040, get(46047, v_r, "alpha"), num(8L))));
        v_results = append(47001, v_results, event_study_test_check("beta is 1.5", number("1.5"), round(47043, get(47050, v_r, "beta"), num(8L))));
        v_results = append(48001, v_results, event_study_test_check("the abnormal return IS the injected shock", number("0.04"), round(48074, get(48084, get(48081, v_r, "ar"), num(0L)), num(8L))));
        v_results = append(49001, v_results, event_study_test_check("CAR over a one-day window equals it", number("0.04"), round(49068, get(49075, v_r, "car"), num(8L))));
        v_results = append(50001, v_results, event_study_test_check("the window is one observation", num(1L), get(50060, v_r, "window")));
        v_results = append(51001, v_results, event_study_test_check("and the estimation window is the size asked for", num(120L), get(51080, v_r, "estimation")));
        v_results = append(54001, v_results, event_study_test_check("estimation ends before the event window starts", true, less(54088, get(54080, v_r, "est_to"), get(54091, v_r, "evt_from"))));
        GbPrint.print("");
        GbPrint.print("-- a wider window sums the days it covers");
        v_w = Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "pre", num(2L), "post", num(2L), "estimation", num(120L)));
        v_results = append(59001, v_results, event_study_test_check("five observations", num(5L), get(59048, v_w, "window")));
        v_results = append(61001, v_results, event_study_test_check("CAR still equals the single shock", number("0.04"), round(61066, get(61073, v_w, "car"), num(8L))));
        v_results = append(62001, v_results, event_study_test_check("a non-event day has no abnormal return", num(0L), round(62068, get(62078, get(62075, v_w, "ar"), num(0L)), num(8L))));
        GbPrint.print("");
        GbPrint.print("-- the other two normal-return models");
        v_ma = Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "estimation", num(120L), "model", "market_adjusted"));
        v_results = append(67001, v_results, event_study_test_check("market_adjusted subtracts the market itself", true, get(67078, v_ma, "ok")));
        v_results = append(68001, v_results, event_study_test_check("its beta is fixed at 1", num(1L), get(68054, v_ma, "beta")));
        v_mm = Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "estimation", num(120L), "model", "mean"));
        v_results = append(70001, v_results, event_study_test_check("the mean model ignores the market", num(0L), get(70065, v_mm, "beta")));
        GbPrint.print("");
        GbPrint.print("-- TRAP 1: trading days, not calendar days");
        v_dates = array();
        for (Object item_78001 : iterable(78001, array("2024-01-02", "2024-01-03", "2024-01-04", "2024-01-05", "2024-01-08", "2024-01-09", "2024-01-10"))) {
            v_ds = item_78001;
            v_d = GbDateTime.parseCivil((String) v_ds);
            v_dates = append(80005, v_dates, v_d);
        }
        v_mon = GbDateTime.parseCivil((String) "2024-01-08");
        v_ew = Stats.eventWindow(v_dates, v_mon, num(2L), num(0L));
        v_results = append(84001, v_results, event_study_test_check("the window starts two TRADING days back", "2024-01-04", string(84080, get(84092, v_dates, get(84095, v_ew, "start")))));
        v_results = append(85001, v_results, event_study_test_check("the event index is the day itself", "2024-01-08", string(85074, get(85086, v_dates, get(85089, v_ew, "index")))));
        GbPrint.print("");
        GbPrint.print("-- TRAP 2: an event on a day the market was closed");
        v_sat = GbDateTime.parseCivil((String) "2024-01-06");
        v_sw = Stats.eventWindow(v_dates, v_sat, num(1L), num(1L));
        v_results = append(91001, v_results, event_study_test_check("it resolves rather than failing", true, get(91066, v_sw, "ok")));
        v_results = append(92001, v_results, event_study_test_check("to the NEXT trading day", "2024-01-08", string(92064, get(92073, v_sw, "actual"))));
        v_results = append(93001, v_results, event_study_test_check("and says it moved", true, get(93052, v_sw, "shifted")));
        v_results = append(95001, v_results, event_study_test_check("a real trading day is not marked shifted", false, get(95110, Stats.eventWindow(v_dates, v_mon, num(1L), num(1L)), "shifted")));
        v_early = GbDateTime.parseCivil((String) "2023-12-01");
        v_results = append(98001, v_results, event_study_test_check("a window before the series is refused", false, get(98109, Stats.eventWindow(v_dates, v_early, num(2L), num(0L)), "ok")));
        v_late = GbDateTime.parseCivil((String) "2030-01-01");
        v_results = append(100001, v_results, event_study_test_check("an event after the series is refused", false, get(100107, Stats.eventWindow(v_dates, v_late, num(0L), num(0L)), "ok")));
        GbPrint.print("");
        GbPrint.print("-- TRAP 3: too little history, and a model fitted on noise");
        v_results = append(104001, v_results, event_study_test_check("not enough observations before the event", false, get(104147, Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(10L), "estimation", num(120L))), "ok")));
        v_results = append(105001, v_results, event_study_test_check("an estimation window too short for a market model", false, get(105156, Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "estimation", num(10L))), "ok")));
        v_results = append(106001, v_results, event_study_test_check("an event window running past the data", false, get(106154, Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(199L), "post", num(5L), "estimation", num(120L))), "ok")));
        v_results = append(107001, v_results, event_study_test_check("an unknown model is named, not defaulted", false, get(107163, Stats.abnormalReturns(v_asset_r, v_market_r, record("event", num(150L), "estimation", num(120L), "model", "capm")), "ok")));
        GbPrint.print("");
        GbPrint.print("-- TRAP 4: a CAAR over unequal windows has no meaning");
        v_b = array();
        v_c = array();
        v_i = num(0L);
        while (truth(114001, less(114009, v_i, num(400L)))) {
            v_m = times(115015, number("0.001"), minus(115028, mod(115018, v_i, num(7L)), num(3L)));
            v_b = append(116005, v_b, v_m);
            v_c = append(117005, v_c, times(117019, number("1.5"), v_m));
            v_i = plus(118007, v_i, num(1L));
        }
        v_c = set(120001, v_c, plus(120017, get(120011, v_c, num(150L)), number("0.03")), num(150L));
        v_c = set(121001, v_c, plus(121017, get(121011, v_c, num(350L)), number("0.02")), num(350L));
        v_e1 = Stats.abnormalReturns(v_c, v_b, record("event", num(150L), "pre", num(1L), "post", num(1L), "estimation", num(100L)));
        v_e2 = Stats.abnormalReturns(v_c, v_b, record("event", num(350L), "pre", num(1L), "post", num(1L), "estimation", num(100L)));
        v_wide = Stats.abnormalReturns(v_c, v_b, record("event", num(350L), "pre", num(4L), "post", num(4L), "estimation", num(100L)));
        v_results = append(125001, v_results, event_study_test_check("mixing widths is refused", false, get(125087, Stats.eventStudy(array(v_e1, v_wide)), "ok")));
        v_agg = Stats.eventStudy(array(v_e1, v_e2));
        v_results = append(128001, v_results, event_study_test_check("two events aggregate", true, get(128056, v_agg, "ok")));
        v_results = append(129001, v_results, event_study_test_check("CAAR is the mean of the two CARs", number("0.025"), round(129066, get(129075, v_agg, "caar"), num(8L))));
        v_results = append(130001, v_results, event_study_test_check("with the right count", num(2L), get(130053, v_agg, "n")));
        v_results = append(131001, v_results, event_study_test_check("and the shared window width", num(3L), get(131060, v_agg, "window")));
        v_results = append(132001, v_results, event_study_test_check("one event is not a study", false, get(132081, Stats.eventStudy(array(v_e1)), "ok")));
        GbPrint.print("");
        GbPrint.print("-- CONTAMINATION is reported, not hidden");
        v_near = Stats.abnormalReturns(v_c, v_b, record("event", num(170L), "pre", num(1L), "post", num(1L), "estimation", num(100L)));
        v_dirty = Stats.eventStudy(array(v_e1, v_near));
        v_results = append(142001, v_results, event_study_test_check("clean events report no contamination", num(0L), get(142069, v_agg, "contaminated")));
        v_results = append(143001, v_results, event_study_test_check("clustered events do", num(1L), get(143054, v_dirty, "contaminated")));
        v_results = append(144001, v_results, event_study_test_check("and say so in words", true, contains(144052, get(144066, v_dirty, "note"), "contaminated")));
        v_results = append(145001, v_results, event_study_test_check("but the study still runs", true, get(145062, v_dirty, "ok")));
        v_bad_count = num(0L);
        for (Object item_148001 : iterable(148001, v_results)) {
            v_verdict = item_148001;
            if (truth(149005, not(149008, v_verdict))) {
                v_bad_count = plus(150019, v_bad_count, num(1L));
            }
        }
        GbPrint.print("");
        GbPrint.print(plus(155018, "checks: ", string(155020, count(155027, v_results))));
        GbPrint.print(plus(156022, "mismatches: ", string(156024, v_bad_count)));
    }

    private static final GbFunction FN_stats_native_branches_squared_error = new GbFunction(new GbFunction.Name("squared_error", null),
            2, invocation -> stats_native_branches_squared_error(invocation.argument(0), invocation.argument(1)));

    static Object stats_native_branches_squared_error(Object v_p, Object v_target) {
        Object v_d = NOTHING;
        v_d = minus(4014, get(4010, v_p, num(0L)), v_target);
        return times(5014, v_d, v_d);
    }

    static void stats_native_branches() {
        Object v_fit = NOTHING;
        Object v_km = NOTHING;
        Object v_optimum = NOTHING;
        Stats.seedRandom((GbNumber) num(2024L));
        GbPrint.print(plus(7019, "resample ", string(7021, Stats.sample(array(num(10L), num(20L), num(30L), num(40L)), num(3L)))));
        GbPrint.print(plus(8025, "sample refusal ", string(8027, Stats.sample(array(num(10L)), num(2L)))));
        GbPrint.print(plus(9023, "inference df ", string(9025, get(9066, Stats.tTest1sample(array(num(1L), num(2L), num(3L)), num(2L)), "df"))));
        GbPrint.print(plus(10028, "inference refusal ", string(10030, Stats.tTest1sample(array(num(2L), num(2L), num(2L)), num(2L)))));
        GbPrint.print(plus(11021, "regression ", string(11023, get(11067, Stats.ols(array(num(1L), num(3L), num(5L), num(7L)), array(num(0L), num(1L), num(2L), num(3L))), "n"))));
        GbPrint.print(plus(12030, "regression singular ", string(12032, Stats.ols(array(num(1L), num(3L), num(5L), num(7L)), array(num(2L), num(2L), num(2L), num(2L))))));
        GbPrint.print(plus(13022, "glm refusal ", string(13024, Stats.logisticRegression(array(num(0L), num(1L)), array(num(1L))))));
        GbPrint.print(plus(14028, "exact interaction ", string(14030, Stats.interaction(array(number("0.100000000000000001"), num(9007199254740993L)), array(num(2L), num(1L))))));
        GbPrint.print(plus(15027, "exact difference ", string(15029, Stats.diff(array(number("0.100000000000000001"), number("0.100000000000000003")), num(1L)))));
        GbPrint.print(plus(17019, "outliers ", string(17021, get(17067, Stats.zscoreOutliers(array(num(2L), num(2L), num(2L), num(10L)), num(1L)), "indices"))));
        GbPrint.print(plus(18026, "cluster refusal ", string(18028, Stats.kmeans(array(array(num(1L), num(2L))), num(2L), num(10L)))));
        GbPrint.print(plus(19018, "rolling ", string(19020, Stats.sma(array(num(1L), num(2L), num(3L)), num(2L)))));
        GbPrint.print(plus(20027, "rank correlation ", string(20029, round(20036, get(20078, Stats.spearman(array(num(1L), num(2L), num(3L)), array(num(3L), num(2L), num(1L))), "rho"), num(6L)))));
        GbPrint.print(plus(21025, "series refusal ", string(21027, Stats.sma(array(num(1L), num(2L), num(3L)), num(0L)))));
        GbPrint.print(plus(22024, "anova refusal ", string(22026, Stats.anovaOneway(array(array(num(1L), num(2L)))))));
        GbPrint.print(plus(23016, "power ", string(23018, round(23025, Stats.powerTtest(number("0.5"), num(20L), number("0.05"), num(2L)), num(6L)))));
        GbPrint.print(plus(24024, "power refusal ", string(24026, Stats.powerTtest(number("0.5"), num(1L), number("0.05"), num(2L)))));
        GbPrint.print(plus(25020, "agreement ", string(25022, get(25069, Stats.cohensKappa(array(num(1L), num(2L), num(1L)), array(num(1L), num(2L), num(1L))), "kappa"))));
        GbPrint.print(plus(26028, "agreement refusal ", string(26030, Stats.cohensKappa(array(num(1L)), array(num(1L), num(2L))))));
        GbPrint.print(plus(27022, "proportions ", string(27024, round(27031, get(27066, Stats.propTest1(num(6L), num(10L), number("0.5")), "phat"), num(6L)))));
        GbPrint.print(plus(28030, "proportions refusal ", string(28032, Stats.propTest1(num(6L), num(0L), number("0.5")))));
        GbPrint.print(plus(30017, "funnel ", string(30019, get(30055, get(30052, Stats.funnel(array(num(8L), num(4L), num(0L), num(1L))), num(3L)), "conversion"))));
        GbPrint.print(plus(31025, "funnel refusal ", string(31027, Stats.funnel(array()))));
        v_optimum = Stats.optimize(FN_stats_native_branches_squared_error, array(num(0L)), record("max_iter", num(100L)), num(2L));
        GbPrint.print(plus(33067, plus(33061, plus(33023, "optimization ", string(33025, round(33032, get(33052, get(33045, v_optimum, "params"), num(0L)), num(4L)))), " "), string(33069, get(33083, v_optimum, "converged"))));
        GbPrint.print(plus(34031, "optimization refusal ", string(34033, Stats.optimize(FN_stats_native_branches_squared_error, array(), record(), num(2L)))));
        GbPrint.print(plus(35022, "ar forecast ", string(35024, Stats.arForecast(record("const", num(1L), "phi", array(number("0.5"))), array(num(2L), num(4L)), num(2L)))));
        GbPrint.print(plus(36021, "ar refusal ", string(36023, Stats.arFit(array(num(1L), num(2L)), num(0L)))));
        GbPrint.print(plus(37023, "econometrics ", string(37025, round(37032, Stats.durbinWatson(array(num(1L), num(-1L), num(1L), num(-1L))), num(6L)))));
        GbPrint.print(plus(38031, "econometrics refusal ", string(38033, Stats.durbinWatson(array(num(1L))))));
        GbPrint.print(plus(40018, "returns ", string(40020, Stats.simpleReturns(array(num(8L), num(10L), num(5L))))));
        GbPrint.print(plus(41026, "returns refusal ", string(41028, Stats.logReturns(array(num(1L), num(0L))))));
        GbPrint.print(plus(42023, "event window ", string(42025, get(42076, Stats.eventWindow(array(num(1L), num(2L), num(3L), num(4L), num(5L)), num(3L), num(1L), num(1L)), "ok"))));
        GbPrint.print(plus(43024, "event refusal ", string(43026, get(43071, Stats.eventWindow(array(num(1L), num(2L), num(3L)), num(1L), num(1L), num(1L)), "message"))));
        GbPrint.print(plus(44022, "meta pooled ", string(44024, round(44031, get(44128, Stats.metaAnalysis(array(record("effect", num(1L), "variance", num(1L)), record("effect", num(2L), "variance", num(1L))), record("model", "fixed")), "estimate"), num(6L)))));
        GbPrint.print(plus(45023, "meta refusal ", string(45025, get(45059, Stats.metaAnalysis(array(), record()), "message"))));
        v_km = Stats.kaplanMeier(array(num(1L), num(1L), num(2L), num(3L)), array(num(1L), num(0L), num(1L), num(0L)));
        GbPrint.print(plus(48024, "survival risk ", string(48026, get(48035, v_km, "at_risk"))));
        GbPrint.print(plus(49024, "survival step ", string(49026, Stats.survivalAt(v_km, num(2L)))));
        GbPrint.print(plus(50027, "survival refusal ", string(50029, get(50067, Stats.kaplanMeier(array(num(1L), num(2L)), array(num(1L))), "message"))));
        GbPrint.print(plus(51026, "factor analysis ", string(51028, get(51126, Stats.factorAnalysis(array(array(num(1L), num(2L), num(4L), num(6L), num(7L)), array(num(2L), num(1L), num(4L), num(5L), num(9L)), array(num(1L), num(4L), num(5L), num(3L), num(6L))), record("rotate", false)), "n_factors"))));
        GbPrint.print(plus(52025, "factor refusal ", string(52027, get(52077, Stats.factorAnalysis(array(array(num(1L), num(2L)), array(num(2L), num(3L))), record()), "message"))));
        v_fit = Stats.did(array(num(2L), num(3L), num(3L), num(4L), num(4L), num(5L), num(8L), num(10L)), array(num(0L), num(0L), num(0L), num(0L), num(1L), num(1L), num(1L), num(1L)), array(num(0L), num(0L), num(1L), num(1L), num(0L), num(0L), num(1L), num(1L)), record());
        GbPrint.print(plus(54036, "difference in differences ", string(54038, round(54045, get(54054, v_fit, "att"), num(6L)))));
        GbPrint.print(plus(55025, "causal refusal ", string(55027, get(55062, Stats.did(array(num(1L)), array(num(2L)), array(num(0L)), record()), "message"))));
    }

    static void stats_native_error() {
        GbPrint.print(Stats.diff(array(num(1L), "not numeric"), num(1L)));
    }

    private static final GbFunction FN_stats_native_exact_boundaries_squared_error = new GbFunction(new GbFunction.Name("squared_error", null),
            2, invocation -> stats_native_exact_boundaries_squared_error(invocation.argument(0), invocation.argument(1)));

    static Object stats_native_exact_boundaries_squared_error(Object v_p, Object v_target) {
        Object v_d = NOTHING;
        v_d = minus(4014, get(4010, v_p, num(0L)), v_target);
        return times(5014, v_d, v_d);
    }

    static void stats_native_exact_boundaries() {
        Object v_above = NOTHING;
        Object v_almost_zero = NOTHING;
        Object v_below = NOTHING;
        Object v_ix = NOTHING;
        v_below = number("0.99999999999999999");
        v_above = number("1.00000000000000001");
        v_almost_zero = number("0.000000000000000001");
        GbPrint.print(plus(10033, "binomial pmf above one ", string(10035, Stats.binomPmf(num(1L), num(1L), v_above))));
        GbPrint.print(plus(11040, "binomial cdf fractional floor ", string(11042, Stats.binomCdf(v_below, num(1L), number("0.5")))));
        GbPrint.print(plus(12041, "holt-winters fractional period ", string(12043, get(12111, Stats.holtWinters(array(num(1L), num(2L), num(3L), num(4L), num(5L), num(6L)), number("0.5"), number("0.5"), number("0.5"), number("1.5"), num(1L)), "forecast"))));
        GbPrint.print(plus(14037, "normal quantile upper tail ", string(14039, round(14046, Stats.normalQuantile(v_below, num(0L), num(1L)), num(6L)))));
        GbPrint.print(plus(15034, "normal quantile outside ", string(15036, Stats.normalQuantile(v_above, num(0L), num(1L)))));
        GbPrint.print(plus(16035, "normal close subtraction ", string(16037, Stats.zscore(v_above, num(1L), v_almost_zero))));
        GbPrint.print(plus(17035, "student quantile outside ", string(17037, Stats.tQuantile(v_above, number("3.5")))));
        GbPrint.print(plus(18037, "student fractional degrees ", string(18039, round(18046, Stats.tCdf(num(1L), number("1.5")), num(6L)))));
        GbPrint.print(plus(19039, "chi-square degrees below two ", string(19041, Stats.chi2Pdf(num(0L), number("1.99999999999999999")))));
        GbPrint.print(plus(20039, "chi-square degrees above two ", string(20041, Stats.chi2Pdf(num(0L), number("2.00000000000000001")))));
        GbPrint.print(plus(21040, "f numerator degrees above two ", string(21042, Stats.fPdf(num(0L), number("2.00000000000000001"), num(5L)))));
        GbPrint.print(plus(22048, "binomial fractional trials at support ", string(22050, Stats.binomPmf(num(1L), v_below, num(1L)))));
        GbPrint.print(plus(23045, "binomial fractional trial quantile ", string(23047, Stats.binomQuantile(number("0.8"), number("1.5"), number("0.2")))));
        GbPrint.print(plus(24024, "poisson floor ", string(24026, round(24033, Stats.poisPmf(v_below, num(1L)), num(6L)))));
        GbPrint.print(plus(25028, "poisson cdf floor ", string(25030, round(25037, Stats.poisCdf(v_below, num(1L)), num(6L)))));
        GbPrint.print(plus(26039, "uniform just outside support ", string(26041, Stats.uniformPdf(v_above, num(0L), num(1L)))));
        GbPrint.print(plus(27033, "uniform exact quantile ", string(27035, Stats.uniformQuantile(v_almost_zero, num(1L), num(2L)))));
        GbPrint.print(plus(28032, "exponential tiny tail ", string(28034, greater(28072, Stats.exponQuantile(v_below, num(1L)), num(30L)))));
        GbPrint.print(plus(29032, "gamma below shape one ", string(29034, Stats.gammaPdf(num(0L), v_below, num(2L)))));
        GbPrint.print(plus(30032, "gamma above shape one ", string(30034, Stats.gammaPdf(num(0L), v_above, num(2L)))));
        GbPrint.print(plus(31031, "beta outside support ", string(31033, Stats.betaPdf(v_above, num(2L), num(2L)))));
        GbPrint.print(plus(32033, "beta close to endpoint ", string(32035, greater(32070, Stats.betaPdf(v_below, num(1L), num(2L)), num(0L)))));
        GbPrint.print(plus(33037, "lognormal quantile outside ", string(33039, Stats.lognormalQuantile(v_above, num(0L), num(1L)))));
        GbPrint.print(plus(34034, "weibull below shape one ", string(34036, Stats.weibullPdf(num(0L), v_below, num(2L)))));
        GbPrint.print(plus(35028, "weibull tiny tail ", string(35030, greater(35073, Stats.weibullQuantile(v_below, num(1L), num(1L)), num(30L)))));
        GbPrint.print(plus(36036, "negative-binomial outside ", string(36038, Stats.negbinomCdf(num(1L), num(1L), v_above))));
        GbPrint.print(plus(37038, "negative-binomial cdf floor ", string(37040, Stats.negbinomCdf(v_below, num(1L), number("0.5")))));
        Stats.seedRandom((GbNumber) num(2024L));
        GbPrint.print(plus(40044, "inference sample fractional count ", string(40046, Stats.sample(array(num(10L), num(20L), num(30L)), v_above))));
        GbPrint.print(plus(41035, "inference sample outside ", string(41037, Stats.sample(array(num(10L)), v_above))));
        GbPrint.print(plus(42039, "regression exact interaction ", string(42041, Stats.interaction(array(v_above, v_below), array(num(1L), num(1L))))));
        GbPrint.print(plus(43038, "regression exact categories ", string(43040, get(43082, Stats.dummyCode(array(v_below, num(1L), v_above)), "levels"))));
        GbPrint.print(plus(44040, "multivariate clusters outside ", string(44042, Stats.kmeans(array(array(num(1L), num(2L))), v_above, number("1.5")))));
        GbPrint.print(plus(45035, "series fractional window ", string(45037, Stats.sma(array(num(1L), num(2L), num(3L)), number("1.5")))));
        GbPrint.print(plus(46040, "series fractional differences ", string(46042, Stats.diff(array(num(1L), num(3L), num(7L)), v_above))));
        GbPrint.print(plus(47035, "series smoothing outside ", string(47037, Stats.ewma(array(num(1L), num(2L)), v_above))));
        GbPrint.print(plus(48045, "design fractional sample below two ", string(48047, Stats.powerTtest(number("0.5"), number("1.99999999999999999"), number("0.05"), num(2L)))));
        GbPrint.print(plus(49040, "design fractional proportions ", string(49042, round(49049, get(49087, Stats.propTest1(number("1.5"), number("3.5"), number("0.5")), "phat"), num(6L)))));
        GbPrint.print(plus(50041, "design null proportion outside ", string(50043, Stats.propTest1(num(1L), num(2L), v_above))));
        GbPrint.print(plus(51048, "optimization fractional iteration cap ", string(51050, get(51113, Stats.optimize(FN_stats_native_exact_boundaries_squared_error, array(num(0L)), record("max_iter", v_above), num(2L)), "iterations"))));
        GbPrint.print(plus(52042, "econometrics fractional horizon ", string(52044, Stats.arForecast(record("const", num(1L), "phi", array(number("0.5"))), array(num(2L), num(4L)), v_above))));
        GbPrint.print(plus(53035, "finance exact event date ", string(53037, get(53101, Stats.eventWindow(array(v_below, num(1L), v_above, num(2L)), v_above, number("0.5"), number("0.5")), "index"))));
        GbPrint.print(plus(54048, "survival fractional coefficient index ", string(54050, round(54057, Stats.hrPer(record("ok", true, "coefficients", array(number("0.5"), num(1L))), number("0.5"), num(1L)), num(6L)))));
        GbPrint.print(plus(55034, "survival exact timeline ", string(55036, get(55091, Stats.kaplanMeier(array(v_below, num(1L), v_above), array(num(1L), num(0L), num(1L))), "times"))));
        GbPrint.print(plus(56040, "latent factor count below one ", string(56042, get(56123, Stats.factorAnalysis(array(array(num(1L), num(2L), num(4L)), array(num(2L), num(1L), num(4L)), array(num(1L), num(4L), num(5L))), record("factors", v_below)), "ok"))));
        GbPrint.print(plus(57043, "causal exact treatment indicator ", string(57045, get(57084, Stats.did(array(num(1L)), array(v_above), array(num(0L)), record()), "message"))));
        v_ix = array(array(num(10L)), array(num(20L)));
        v_ix = set(60001, v_ix, num(30L), number("1.5"), number("0.5"));
        v_ix = appendAt(61001, v_ix, num(40L), number("-0.5"));
        GbPrint.print(plus(62070, plus(62064, plus(62045, "fractional indexed read and writes ", string(62047, get(62056, v_ix, number("-0.5")))), " "), string(62072, get(62081, v_ix, number("1.5")))));
    }

    static void stats_native_matrix_error() {
        GbPrint.print(Stats.ols(array(num(1L), "bad", num(5L), num(7L)), array(num(0L), num(1L), num(2L), num(3L))));
    }

    static void stats_native_warning() {
        GbPrint.print(Stats.interaction(array(num(9223372036854775807L)), array(num(2L))));
        GbPrint.print(get(4053, Stats.ols(array(num(1L), num(3L), num(5L), num(7L)), array(num(0L), num(1L), num(2L), num(4000000000L))), "n"));
    }

}
