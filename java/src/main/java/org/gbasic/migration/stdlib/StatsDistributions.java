package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsDistributions {
    private StatsDistributions() {}

    static Object helperSqrt2() {
        return number("1.4142135623730951");
    }

    static Object helperSqrt2pi() {
        return number("2.5066282746310002");
    }

    static Object helperNormCdfStd(Object v_z) {
        return times(31020, number("0.5"), erfc(31022, divide(31035, minus(31030, num(0L), v_z), StatsDistributions.helperSqrt2())));
    }

    static Object helperInvNormStd(Object v_p) {
        Object v_a1 = NOTHING;
        Object v_a2 = NOTHING;
        Object v_a3 = NOTHING;
        Object v_a4 = NOTHING;
        Object v_a5 = NOTHING;
        Object v_a6 = NOTHING;
        Object v_b1 = NOTHING;
        Object v_b2 = NOTHING;
        Object v_b3 = NOTHING;
        Object v_b4 = NOTHING;
        Object v_b5 = NOTHING;
        Object v_c1 = NOTHING;
        Object v_c2 = NOTHING;
        Object v_c3 = NOTHING;
        Object v_c4 = NOTHING;
        Object v_c5 = NOTHING;
        Object v_c6 = NOTHING;
        Object v_d1 = NOTHING;
        Object v_d2 = NOTHING;
        Object v_d3 = NOTHING;
        Object v_d4 = NOTHING;
        Object v_e = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        Object v_u = NOTHING;
        Object v_z = NOTHING;
        label_refine: {
            if (truth(38009, atMost(38014, v_p, num(0L)))) {
                return UNKNOWN;
            }
            if (truth(41009, atLeast(41014, v_p, num(1L)))) {
                return UNKNOWN;
            }
            v_a1 = number("-39.69683028665376");
            v_a2 = number("220.9460984245205");
            v_a3 = number("-275.9285104469687");
            v_a4 = number("138.3577518672690");
            v_a5 = number("-30.66479806614716");
            v_a6 = number("2.506628277459239");
            v_b1 = number("-54.47609879822406");
            v_b2 = number("161.5858368580409");
            v_b3 = number("-155.6989798598866");
            v_b4 = number("66.80131188771972");
            v_b5 = number("-13.28068155288572");
            v_c1 = number("-0.007784894002430293");
            v_c2 = number("-0.3223964580411365");
            v_c3 = number("-2.400758277161838");
            v_c4 = number("-2.549732539343734");
            v_c5 = number("4.374664141464968");
            v_c6 = number("2.938163982698783");
            v_d1 = number("0.007784695709041462");
            v_d2 = number("0.3224671290700398");
            v_d3 = number("2.445134137142996");
            v_d4 = number("3.754408661907416");
            if (truth(70009, less(70014, v_p, number("0.02425")))) {
                v_q = sqrt(71017, minus(71024, num(0L), times(71028, num(2L), log(71030, v_p))));
                v_z = divide(72075, plus(72069, times(72065, plus(72059, times(72055, plus(72049, times(72045, plus(72039, times(72035, plus(72029, times(72025, v_c1, v_q), v_c2), v_q), v_c3), v_q), v_c4), v_q), v_c5), v_q), v_c6), plus(72118, times(72114, plus(72108, times(72104, plus(72098, times(72094, plus(72088, times(72084, v_d1, v_q), v_d2), v_q), v_d3), v_q), v_d4), v_q), num(1L)));
                break label_refine;
            }
            if (truth(75009, greater(75014, v_p, number("0.97575")))) {
                v_q = sqrt(76017, minus(76024, num(0L), times(76028, num(2L), log(76030, minus(76036, num(1L), v_p)))));
                v_z = minus(77019, num(0L), divide(77079, plus(77073, times(77069, plus(77063, times(77059, plus(77053, times(77049, plus(77043, times(77039, plus(77033, times(77029, v_c1, v_q), v_c2), v_q), v_c3), v_q), v_c4), v_q), v_c5), v_q), v_c6), plus(77122, times(77118, plus(77112, times(77108, plus(77102, times(77098, plus(77092, times(77088, v_d1, v_q), v_d2), v_q), v_d3), v_q), v_d4), v_q), num(1L))));
                break label_refine;
            }
            v_q = minus(81015, v_p, number("0.5"));
            v_r = times(82015, v_q, v_q);
            v_z = divide(83075, times(83071, plus(83065, times(83061, plus(83055, times(83051, plus(83045, times(83041, plus(83035, times(83031, plus(83025, times(83021, v_a1, v_r), v_a2), v_r), v_a3), v_r), v_a4), v_r), v_a5), v_r), v_a6), v_q), plus(83129, times(83125, plus(83119, times(83115, plus(83109, times(83105, plus(83099, times(83095, plus(83089, times(83085, v_b1, v_r), v_b2), v_r), v_b3), v_r), v_b4), v_r), v_b5), v_r), num(1L)));
        }
        v_e = minus(86030, StatsDistributions.helperNormCdfStd(v_z), v_p);
        v_u = times(87028, times(87015, v_e, StatsDistributions.helperSqrt2pi()), exp(87030, divide(87040, times(87036, v_z, v_z), num(2L))));
        v_z = minus(88015, v_z, divide(88019, v_u, plus(88024, num(1L), divide(88032, times(88028, v_z, v_u), num(2L)))));
        return v_z;
    }

    static Object normalPdf(Object v_x, Object v_mu, Object v_sigma) {
        Object v_z = NOTHING;
        if (truth(94009, atMost(94018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        v_z = divide(97022, minus(97016, v_x, v_mu), v_sigma);
        return divide(98035, exp(98016, minus(98022, num(0L), divide(98030, times(98026, v_z, v_z), num(2L)))), times(98044, v_sigma, StatsDistributions.helperSqrt2pi()));
    }

    static Object normalCdf(Object v_x, Object v_mu, Object v_sigma) {
        if (truth(103009, atMost(103018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        return StatsDistributions.helperNormCdfStd(divide(106039, minus(106033, v_x, v_mu), v_sigma));
    }

    static Object normalQuantile(Object v_p, Object v_mu, Object v_sigma) {
        Object v_z = NOTHING;
        if (truth(111009, atMost(111018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        v_z = StatsDistributions.helperInvNormStd(v_p);
        if (truth(115009, isUnknown(115012, v_z))) {
            return UNKNOWN;
        }
        return plus(118019, v_mu, times(118027, v_sigma, v_z));
    }

    static Object zscore(Object v_x, Object v_mu, Object v_sigma) {
        if (truth(123009, atMost(123018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        return divide(126025, minus(126019, v_x, v_mu), v_sigma);
    }

    static Object helperPi() {
        return number("3.141592653589793");
    }

    static Object helperGser(Object v_a, Object v_x) {
        Object v_ap = NOTHING;
        Object v_del = NOTHING;
        Object v_eps = NOTHING;
        Object v_n = NOTHING;
        Object v_sum = NOTHING;
        if (truth(140009, atMost(140014, v_x, num(0L)))) {
            return num(0L);
        }
        v_eps = pow(143015, num(10L), num(-14L));
        v_ap = v_a;
        v_sum = divide(145017, num(1L), v_a);
        v_del = v_sum;
        v_n = num(1L);
        while (truth(148009, atMost(148017, v_n, num(300L)))) {
            v_ap = plus(149021, v_ap, num(1L));
            v_del = divide(150027, times(150023, v_del, v_x), v_ap);
            v_sum = plus(151023, v_sum, v_del);
            if (truth(152013, less(152025, abs(152016, v_del), times(152036, abs(152027, v_sum), v_eps)))) {
                break;
            }
            v_n = plus(155019, v_n, num(1L));
        }
        return times(157020, v_sum, exp(157022, minus(157042, plus(157029, negate(157026, v_x), times(157033, v_a, log(157035, v_x))), lgamma(157044, v_a))));
    }

    static Object helperGcf(Object v_a, Object v_x) {
        Object v_an = NOTHING;
        Object v_b = NOTHING;
        Object v_c = NOTHING;
        Object v_d = NOTHING;
        Object v_del = NOTHING;
        Object v_eps = NOTHING;
        Object v_h = NOTHING;
        Object v_i = NOTHING;
        Object v_tiny = NOTHING;
        v_eps = pow(163015, num(10L), num(-14L));
        v_tiny = pow(164016, num(10L), num(-30L));
        v_b = minus(165019, plus(165015, v_x, num(1L)), v_a);
        v_c = divide(166015, num(1L), v_tiny);
        v_d = divide(167015, num(1L), v_b);
        v_h = v_d;
        v_i = num(1L);
        while (truth(170009, atMost(170017, v_i, num(300L)))) {
            v_an = times(171021, negate(171018, v_i), minus(171026, v_i, v_a));
            v_b = plus(172019, v_b, num(2L));
            v_d = plus(173024, times(173020, v_an, v_d), v_b);
            if (truth(174013, less(174023, abs(174016, v_d), v_tiny))) {
                v_d = v_tiny;
            }
            v_c = plus(177019, v_b, divide(177024, v_an, v_c));
            if (truth(178013, less(178023, abs(178016, v_c), v_tiny))) {
                v_c = v_tiny;
            }
            v_d = divide(181019, num(1L), v_d);
            v_del = times(182021, v_d, v_c);
            v_h = times(183019, v_h, v_del);
            if (truth(184013, less(184029, abs(184016, minus(184024, v_del, num(1L))), v_eps))) {
                break;
            }
            v_i = plus(187019, v_i, num(1L));
        }
        return times(189049, exp(189016, minus(189036, plus(189023, negate(189020, v_x), times(189027, v_a, log(189029, v_x))), lgamma(189038, v_a))), v_h);
    }

    static Object helperGammp(Object v_a, Object v_x) {
        if (truth(195009, atMost(195014, v_a, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(198009, less(198014, v_x, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(201009, less(201014, v_x, plus(201018, v_a, num(1L))))) {
            return StatsDistributions.helperGser(v_a, v_x);
        }
        return minus(204018, num(1L), StatsDistributions.helperGcf(v_a, v_x));
    }

    static Object helperBetacf(Object v_a, Object v_b, Object v_x) {
        Object v_aa = NOTHING;
        Object v_c = NOTHING;
        Object v_d = NOTHING;
        Object v_del = NOTHING;
        Object v_eps = NOTHING;
        Object v_h = NOTHING;
        Object v_m = NOTHING;
        Object v_m2 = NOTHING;
        Object v_qab = NOTHING;
        Object v_qam = NOTHING;
        Object v_qap = NOTHING;
        Object v_tiny = NOTHING;
        v_eps = pow(210015, num(10L), num(-14L));
        v_tiny = pow(211016, num(10L), num(-30L));
        v_qab = plus(212017, v_a, v_b);
        v_qap = plus(213017, v_a, num(1L));
        v_qam = minus(214017, v_a, num(1L));
        v_c = num(1L);
        v_d = minus(216015, num(1L), divide(216025, times(216021, v_qab, v_x), v_qap));
        if (truth(217009, less(217019, abs(217012, v_d), v_tiny))) {
            v_d = v_tiny;
        }
        v_d = divide(220015, num(1L), v_d);
        v_h = v_d;
        v_m = num(1L);
        while (truth(223009, atMost(223017, v_m, num(300L)))) {
            v_m2 = times(224020, num(2L), v_m);
            v_aa = divide(225034, times(225030, times(225020, v_m, minus(225025, v_b, v_m)), v_x), times(225048, plus(225042, v_qam, v_m2), plus(225053, v_a, v_m2)));
            v_d = plus(226019, num(1L), times(226024, v_aa, v_d));
            if (truth(227013, less(227023, abs(227016, v_d), v_tiny))) {
                v_d = v_tiny;
            }
            v_c = plus(230019, num(1L), divide(230024, v_aa, v_c));
            if (truth(231013, less(231023, abs(231016, v_c), v_tiny))) {
                v_c = v_tiny;
            }
            v_d = divide(234019, num(1L), v_d);
            v_h = times(235023, times(235019, v_h, v_d), v_c);
            v_aa = divide(236043, times(236039, times(236027, negate(236018, plus(236022, v_a, v_m)), plus(236034, v_qab, v_m)), v_x), times(236055, plus(236049, v_a, v_m2), plus(236062, v_qap, v_m2)));
            v_d = plus(237019, num(1L), times(237024, v_aa, v_d));
            if (truth(238013, less(238023, abs(238016, v_d), v_tiny))) {
                v_d = v_tiny;
            }
            v_c = plus(241019, num(1L), divide(241024, v_aa, v_c));
            if (truth(242013, less(242023, abs(242016, v_c), v_tiny))) {
                v_c = v_tiny;
            }
            v_d = divide(245019, num(1L), v_d);
            v_del = times(246021, v_d, v_c);
            v_h = times(247019, v_h, v_del);
            if (truth(248013, less(248029, abs(248016, minus(248024, v_del, num(1L))), v_eps))) {
                break;
            }
            v_m = plus(251019, v_m, num(1L));
        }
        return v_h;
    }

    static Object helperBetai(Object v_a, Object v_b, Object v_x) {
        Object v_bt = NOTHING;
        if (truth(258009, less(258014, v_x, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(261009, greater(261014, v_x, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(264009, equal(264014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(267009, equal(267014, v_x, num(1L)))) {
            return num(1L);
        }
        v_bt = exp(270014, plus(270069, plus(270056, minus(270044, minus(270032, lgamma(270018, plus(270027, v_a, v_b)), lgamma(270034, v_a)), lgamma(270046, v_b)), times(270060, v_a, log(270062, v_x))), times(270073, v_b, log(270075, minus(270081, num(1L), v_x)))));
        if (truth(271009, less(271014, v_x, divide(271024, plus(271019, v_a, num(1L)), plus(271033, plus(271029, v_a, v_b), num(2L)))))) {
            return divide(272042, times(272023, v_bt, StatsDistributions.helperBetacf(v_a, v_b, v_x)), v_a);
        }
        return minus(274018, num(1L), divide(274046, times(274023, v_bt, StatsDistributions.helperBetacf(v_b, v_a, minus(274041, num(1L), v_x))), v_b));
    }

    static Object tPdf(Object v_x, Object v_df) {
        Object v_lc = NOTHING;
        if (truth(280009, atMost(280015, v_df, num(0L)))) {
            return UNKNOWN;
        }
        v_lc = minus(283035, lgamma(283014, divide(283030, plus(283025, v_df, num(1L)), num(2L))), lgamma(283037, divide(283047, v_df, num(2L))));
        return times(284043, divide(284024, exp(284016, v_lc), sqrt(284026, times(284034, v_df, StatsDistributions.helperPi()))), pow(284045, plus(284051, num(1L), divide(284059, times(284055, v_x, v_x), v_df)), divide(284075, negate(284065, plus(284070, v_df, num(1L))), num(2L))));
    }

    static Object tCdf(Object v_x, Object v_df) {
        Object v_ib = NOTHING;
        if (truth(288009, atMost(288015, v_df, num(0L)))) {
            return UNKNOWN;
        }
        v_ib = times(291018, number("0.5"), StatsDistributions.helperBetai(divide(291030, v_df, num(2L)), number("0.5"), divide(291043, v_df, plus(291049, v_df, times(291053, v_x, v_x)))));
        if (truth(292009, greater(292014, v_x, num(0L)))) {
            return minus(293022, num(1L), v_ib);
        }
        return v_ib;
    }

    static Object tQuantile(Object v_p, Object v_df) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        Object v_tol = NOTHING;
        if (truth(299009, atMost(299015, v_df, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(302009, atMost(302014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(305009, atLeast(305014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_tol = pow(308015, num(10L), num(-10L));
        v_lo = num(-1000000L);
        v_hi = num(1000000L);
        v_i = num(0L);
        while (truth(312009, less(312017, v_i, num(200L)))) {
            v_mid = divide(313029, plus(313023, v_lo, v_hi), num(2L));
            if (truth(314013, less(314031, StatsDistributions.tCdf(v_mid, v_df), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(319013, less(319024, minus(319019, v_hi, v_lo), v_tol))) {
                break;
            }
            v_i = plus(322019, v_i, num(1L));
        }
        return divide(324026, plus(324020, v_lo, v_hi), num(2L));
    }

    static Object chi2Pdf(Object v_x, Object v_k) {
        if (truth(330009, atMost(330014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(333009, less(333014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(336009, equal(336014, v_x, num(0L)))) {
            if (truth(337013, equal(337018, v_k, num(2L)))) {
                return number("0.5");
            }
            if (truth(340013, greater(340018, v_k, num(2L)))) {
                return num(0L);
            }
            return UNKNOWN;
        }
        return exp(345016, minus(345068, minus(345049, minus(345041, times(345032, minus(345027, divide(345023, v_k, num(2L)), num(1L)), log(345034, v_x)), divide(345045, v_x, num(2L))), times(345059, divide(345054, v_k, num(2L)), log(345061, num(2L)))), lgamma(345070, divide(345079, v_k, num(2L)))));
    }

    static Object chi2Cdf(Object v_x, Object v_k) {
        if (truth(349009, atMost(349014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(352009, atMost(352014, v_x, num(0L)))) {
            return num(0L);
        }
        return StatsDistributions.helperGammp(divide(355025, v_k, num(2L)), divide(355032, v_x, num(2L)));
    }

    static Object chi2Quantile(Object v_p, Object v_k) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        Object v_tol = NOTHING;
        if (truth(359009, atMost(359014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(362009, atMost(362014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(365009, atLeast(365014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_tol = pow(368015, num(10L), num(-10L));
        v_lo = num(0L);
        v_hi = num(1000000L);
        v_i = num(0L);
        while (truth(372009, less(372017, v_i, num(300L)))) {
            v_mid = divide(373029, plus(373023, v_lo, v_hi), num(2L));
            if (truth(374013, less(374033, StatsDistributions.chi2Cdf(v_mid, v_k), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(379013, less(379024, minus(379019, v_hi, v_lo), v_tol))) {
                break;
            }
            v_i = plus(382019, v_i, num(1L));
        }
        return divide(384026, plus(384020, v_lo, v_hi), num(2L));
    }

    static Object fPdf(Object v_x, Object v_d1, Object v_d2) {
        Object v_lb = NOTHING;
        if (truth(390009, atMost(390015, v_d1, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(393009, atMost(393015, v_d2, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(396009, less(396014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(399009, equal(399014, v_x, num(0L)))) {
            if (truth(400013, equal(400019, v_d1, num(2L)))) {
                return num(1L);
            }
            if (truth(403013, greater(403019, v_d1, num(2L)))) {
                return num(0L);
            }
            return UNKNOWN;
        }
        v_lb = minus(408053, minus(408036, lgamma(408014, divide(408031, plus(408025, v_d1, v_d2), num(2L))), lgamma(408038, divide(408048, v_d1, num(2L)))), lgamma(408055, divide(408065, v_d2, num(2L))));
        return exp(409016, minus(409073, plus(409049, plus(409023, v_lb, times(409034, divide(409029, v_d1, num(2L)), log(409036, divide(409043, v_d1, v_d2)))), times(409064, minus(409059, divide(409055, v_d1, num(2L)), num(1L)), log(409066, v_x))), times(409091, divide(409086, plus(409080, v_d1, v_d2), num(2L)), log(409093, plus(409099, num(1L), divide(409108, times(409104, v_d1, v_x), v_d2))))));
    }

    static Object fCdf(Object v_x, Object v_d1, Object v_d2) {
        if (truth(413009, atMost(413015, v_d1, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(416009, atMost(416015, v_d2, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(419009, atMost(419014, v_x, num(0L)))) {
            return num(0L);
        }
        return StatsDistributions.helperBetai(divide(422026, v_d1, num(2L)), divide(422034, v_d2, num(2L)), divide(422046, times(422042, v_d1, v_x), plus(422056, times(422052, v_d1, v_x), v_d2)));
    }

    static Object fQuantile(Object v_p, Object v_d1, Object v_d2) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        Object v_tol = NOTHING;
        if (truth(426009, atMost(426015, v_d1, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(429009, atMost(429015, v_d2, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(432009, atMost(432014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(435009, atLeast(435014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_tol = pow(438015, num(10L), num(-10L));
        v_lo = num(0L);
        v_hi = num(1000000L);
        v_i = num(0L);
        while (truth(442009, less(442017, v_i, num(300L)))) {
            v_mid = divide(443029, plus(443023, v_lo, v_hi), num(2L));
            if (truth(444013, less(444035, StatsDistributions.fCdf(v_mid, v_d1, v_d2), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(449013, less(449024, minus(449019, v_hi, v_lo), v_tol))) {
                break;
            }
            v_i = plus(452019, v_i, num(1L));
        }
        return divide(454026, plus(454020, v_lo, v_hi), num(2L));
    }

    static Object binomPmf(Object v_k, Object v_n, Object v_p) {
        Object v_lc = NOTHING;
        if (truth(460009, less(460014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(463009, greater(463014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(466009, less(466014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(469009, less(469014, v_k, num(0L)))) {
            return num(0L);
        }
        if (truth(472009, greater(472014, v_k, v_n))) {
            return num(0L);
        }
        if (truth(475009, equal(475014, v_p, num(0L)))) {
            if (truth(476013, equal(476018, v_k, num(0L)))) {
                return num(1L);
            }
            return num(0L);
        }
        if (truth(481009, equal(481014, v_p, num(1L)))) {
            if (truth(482013, equal(482018, v_k, v_n))) {
                return num(1L);
            }
            return num(0L);
        }
        v_lc = minus(487044, minus(487028, lgamma(487014, plus(487023, v_n, num(1L))), lgamma(487030, plus(487039, v_k, num(1L)))), lgamma(487046, plus(487059, minus(487055, v_n, v_k), num(1L))));
        return exp(488016, plus(488036, plus(488023, v_lc, times(488027, v_k, log(488029, v_p))), times(488046, minus(488041, v_n, v_k), log(488048, minus(488054, num(1L), v_p)))));
    }

    static Object binomCdf(Object v_k, Object v_n, Object v_p) {
        Object v_kk = NOTHING;
        if (truth(494009, less(494014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(497009, greater(497014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(500009, less(500014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_kk = floor(503014, v_k);
        if (truth(504009, less(504015, v_kk, num(0L)))) {
            return num(0L);
        }
        if (truth(507009, atLeast(507015, v_kk, v_n))) {
            return num(1L);
        }
        return StatsDistributions.helperBetai(minus(510025, v_n, v_kk), plus(510034, v_kk, num(1L)), minus(510041, num(1L), v_p));
    }

    static Object binomQuantile(Object v_p, Object v_n, Object v_prob) {
        Object v_k = NOTHING;
        if (truth(514009, less(514017, v_prob, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(517009, greater(517017, v_prob, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(520009, less(520014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(523009, atMost(523014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(526009, atLeast(526014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_k = num(0L);
        while (truth(530009, atMost(530017, v_k, v_n))) {
            if (truth(531013, atLeast(531038, StatsDistributions.binomCdf(v_k, v_n, v_prob), v_p))) {
                return v_k;
            }
            v_k = plus(534019, v_k, num(1L));
        }
        return v_n;
    }

    static Object poisPmf(Object v_k, Object v_lambda) {
        Object v_kk = NOTHING;
        if (truth(542009, less(542019, v_lambda, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(545009, less(545014, v_k, num(0L)))) {
            return num(0L);
        }
        v_kk = floor(548014, v_k);
        if (truth(549009, equal(549019, v_lambda, num(0L)))) {
            if (truth(550013, equal(550019, v_kk, num(0L)))) {
                return num(1L);
            }
            return num(0L);
        }
        return exp(555016, minus(555046, minus(555037, times(555023, v_kk, log(555025, v_lambda)), v_lambda), lgamma(555048, plus(555058, v_kk, num(1L)))));
    }

    static Object poisCdf(Object v_k, Object v_lambda) {
        Object v_kk = NOTHING;
        if (truth(561009, less(561019, v_lambda, num(0L)))) {
            return UNKNOWN;
        }
        v_kk = floor(564014, v_k);
        if (truth(565009, less(565015, v_kk, num(0L)))) {
            return num(0L);
        }
        if (truth(568009, equal(568019, v_lambda, num(0L)))) {
            return num(1L);
        }
        return minus(571018, num(1L), StatsDistributions.helperGammp(plus(571030, v_kk, num(1L)), v_lambda));
    }

    static Object poisQuantile(Object v_p, Object v_lambda) {
        Object v_k = NOTHING;
        if (truth(575009, less(575019, v_lambda, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(578009, atMost(578014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(581009, atLeast(581014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_k = num(0L);
        while (truth(585009, less(585017, v_k, num(10000000L)))) {
            if (truth(586013, atLeast(586036, StatsDistributions.poisCdf(v_k, v_lambda), v_p))) {
                return v_k;
            }
            v_k = plus(589019, v_k, num(1L));
        }
        return UNKNOWN;
    }

    static Object uniformPdf(Object v_x, Object v_a, Object v_b) {
        if (truth(4118009, atMost(4118014, v_b, v_a))) {
            return UNKNOWN;
        }
        if (truth(4121009, less(4121014, v_x, v_a))) {
            return num(0L);
        }
        if (truth(4124009, greater(4124014, v_x, v_b))) {
            return num(0L);
        }
        return divide(4127018, num(1L), minus(4127023, v_b, v_a));
    }

    static Object uniformCdf(Object v_x, Object v_a, Object v_b) {
        if (truth(4131009, atMost(4131014, v_b, v_a))) {
            return UNKNOWN;
        }
        if (truth(4134009, less(4134014, v_x, v_a))) {
            return num(0L);
        }
        if (truth(4137009, greater(4137014, v_x, v_b))) {
            return num(1L);
        }
        return divide(4140024, minus(4140019, v_x, v_a), minus(4140029, v_b, v_a));
    }

    static Object uniformQuantile(Object v_p, Object v_a, Object v_b) {
        if (truth(4144009, atMost(4144014, v_b, v_a))) {
            return UNKNOWN;
        }
        if (truth(4147009, less(4147014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4150009, greater(4150014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        return plus(4153018, v_a, times(4153022, v_p, minus(4153027, v_b, v_a)));
    }

    static Object exponPdf(Object v_x, Object v_rate) {
        if (truth(4159009, atMost(4159017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4162009, less(4162014, v_x, num(0L)))) {
            return num(0L);
        }
        return times(4165021, v_rate, exp(4165023, minus(4165029, num(0L), times(4165036, v_rate, v_x))));
    }

    static Object exponCdf(Object v_x, Object v_rate) {
        if (truth(4169009, atMost(4169017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4172009, less(4172014, v_x, num(0L)))) {
            return num(0L);
        }
        return minus(4175018, num(1L), exp(4175020, minus(4175026, num(0L), times(4175033, v_rate, v_x))));
    }

    static Object exponQuantile(Object v_p, Object v_rate) {
        if (truth(4179009, atMost(4179017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4182009, less(4182014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4185009, atLeast(4185014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        return divide(4188033, minus(4188019, num(0L), log(4188021, minus(4188027, num(1L), v_p))), v_rate);
    }

    static Object gammaPdf(Object v_x, Object v_shape, Object v_rate) {
        if (truth(4194009, atMost(4194018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4197009, atMost(4197017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4200009, less(4200014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(4203009, equal(4203014, v_x, num(0L)))) {
            if (truth(4204013, less(4204022, v_shape, num(1L)))) {
                return UNKNOWN;
            }
            if (truth(4207013, equal(4207022, v_shape, num(1L)))) {
                return v_rate;
            }
            return num(0L);
        }
        return exp(4212016, minus(4212072, minus(4212061, plus(4212038, times(4212026, v_shape, log(4212028, v_rate)), times(4212052, minus(4212047, v_shape, num(1L)), log(4212054, v_x))), times(4212068, v_rate, v_x)), lgamma(4212074, v_shape)));
    }

    static Object gammaCdf(Object v_x, Object v_shape, Object v_rate) {
        if (truth(4216009, atMost(4216018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4219009, atMost(4219017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4222009, atMost(4222014, v_x, num(0L)))) {
            return num(0L);
        }
        return StatsDistributions.helperGammp(v_shape, times(4225035, v_rate, v_x));
    }

    static Object gammaQuantile(Object v_p, Object v_shape, Object v_rate) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        Object v_tol = NOTHING;
        if (truth(4229009, atMost(4229018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4232009, atMost(4232017, v_rate, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4235009, atMost(4235014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4238009, atLeast(4238014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_tol = pow(4241015, num(10L), num(-10L));
        v_hi = divide(4242016, num(1L), v_rate);
        while (truth(4243009, less(4243042, StatsDistributions.gammaCdf(v_hi, v_shape, v_rate), v_p))) {
            v_hi = times(4244021, v_hi, num(2L));
        }
        v_lo = num(0L);
        v_i = num(0L);
        while (truth(4248009, less(4248017, v_i, num(300L)))) {
            v_mid = divide(4249029, plus(4249023, v_lo, v_hi), num(2L));
            if (truth(4250013, less(4250044, StatsDistributions.gammaCdf(v_mid, v_shape, v_rate), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(4255013, less(4255024, minus(4255019, v_hi, v_lo), v_tol))) {
                break;
            }
            v_i = plus(4258019, v_i, num(1L));
        }
        return divide(4260026, plus(4260020, v_lo, v_hi), num(2L));
    }

    static Object betaPdf(Object v_x, Object v_a, Object v_b) {
        if (truth(4266009, atMost(4266014, v_a, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4269009, atMost(4269014, v_b, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4272009, less(4272014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(4275009, greater(4275014, v_x, num(1L)))) {
            return num(0L);
        }
        if (truth(4278009, equal(4278014, v_x, num(0L)))) {
            if (truth(4279013, less(4279018, v_a, num(1L)))) {
                return UNKNOWN;
            }
            if (truth(4282013, equal(4282018, v_a, num(1L)))) {
                return exp(4283024, plus(4283066, minus(4283054, minus(4283042, lgamma(4283028, plus(4283037, v_a, v_b)), lgamma(4283044, v_a)), lgamma(4283056, v_b)), times(4283076, minus(4283071, v_b, num(1L)), log(4283078, num(1L)))));
            }
            return num(0L);
        }
        if (truth(4287009, equal(4287014, v_x, num(1L)))) {
            if (truth(4288013, less(4288018, v_b, num(1L)))) {
                return UNKNOWN;
            }
            if (truth(4291013, equal(4291018, v_b, num(1L)))) {
                return exp(4292024, minus(4292054, minus(4292042, lgamma(4292028, plus(4292037, v_a, v_b)), lgamma(4292044, v_a)), lgamma(4292056, v_b)));
            }
            return num(0L);
        }
        return exp(4296016, plus(4296077, plus(4296058, minus(4296046, minus(4296034, lgamma(4296020, plus(4296029, v_a, v_b)), lgamma(4296036, v_a)), lgamma(4296048, v_b)), times(4296068, minus(4296063, v_a, num(1L)), log(4296070, v_x))), times(4296087, minus(4296082, v_b, num(1L)), log(4296089, minus(4296095, num(1L), v_x)))));
    }

    static Object betaCdf(Object v_x, Object v_a, Object v_b) {
        if (truth(4300009, atMost(4300014, v_a, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4303009, atMost(4303014, v_b, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4306009, atMost(4306014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(4309009, atLeast(4309014, v_x, num(1L)))) {
            return num(1L);
        }
        return StatsDistributions.helperBetai(v_a, v_b, v_x);
    }

    static Object betaQuantile(Object v_p, Object v_a, Object v_b) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        Object v_tol = NOTHING;
        if (truth(4316009, atMost(4316014, v_a, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4319009, atMost(4319014, v_b, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4322009, atMost(4322014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4325009, atLeast(4325014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_tol = pow(4328015, num(10L), num(-12L));
        v_lo = num(0L);
        v_hi = num(1L);
        v_i = num(0L);
        while (truth(4332009, less(4332017, v_i, num(300L)))) {
            v_mid = divide(4333029, plus(4333023, v_lo, v_hi), num(2L));
            if (truth(4334013, less(4334036, StatsDistributions.betaCdf(v_mid, v_a, v_b), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(4339013, less(4339024, minus(4339019, v_hi, v_lo), v_tol))) {
                break;
            }
            v_i = plus(4342019, v_i, num(1L));
        }
        return divide(4344026, plus(4344020, v_lo, v_hi), num(2L));
    }

    static Object lognormalPdf(Object v_x, Object v_mu, Object v_sigma) {
        Object v_z = NOTHING;
        if (truth(4350009, atMost(4350018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4353009, atMost(4353014, v_x, num(0L)))) {
            return num(0L);
        }
        v_z = divide(4356027, minus(4356021, log(4356014, v_x), v_mu), v_sigma);
        return divide(4357035, exp(4357016, minus(4357022, num(0L), divide(4357030, times(4357026, v_z, v_z), num(2L)))), times(4357048, times(4357040, v_x, v_sigma), StatsDistributions.helperSqrt2pi()));
    }

    static Object lognormalCdf(Object v_x, Object v_mu, Object v_sigma) {
        if (truth(4361009, atMost(4361018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4364009, atMost(4364014, v_x, num(0L)))) {
            return num(0L);
        }
        return StatsDistributions.helperNormCdfStd(divide(4367044, minus(4367038, log(4367031, v_x), v_mu), v_sigma));
    }

    static Object lognormalQuantile(Object v_p, Object v_mu, Object v_sigma) {
        Object v_z = NOTHING;
        if (truth(4371009, atMost(4371018, v_sigma, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4374009, atMost(4374014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4377009, atLeast(4377014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_z = StatsDistributions.helperInvNormStd(v_p);
        if (truth(4381009, isUnknown(4381012, v_z))) {
            return UNKNOWN;
        }
        return exp(4384016, plus(4384023, v_mu, times(4384031, v_sigma, v_z)));
    }

    static Object weibullPdf(Object v_x, Object v_shape, Object v_scale) {
        Object v_z = NOTHING;
        if (truth(4390009, atMost(4390018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4393009, atMost(4393018, v_scale, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4396009, less(4396014, v_x, num(0L)))) {
            return num(0L);
        }
        if (truth(4399009, equal(4399014, v_x, num(0L)))) {
            if (truth(4400013, less(4400022, v_shape, num(1L)))) {
                return UNKNOWN;
            }
            if (truth(4403013, equal(4403022, v_shape, num(1L)))) {
                return divide(4404026, num(1L), v_scale);
            }
            return num(0L);
        }
        v_z = divide(4408015, v_x, v_scale);
        return times(4409052, times(4409032, divide(4409023, v_shape, v_scale), pow(4409034, v_z, minus(4409047, v_shape, num(1L)))), exp(4409054, minus(4409060, num(0L), pow(4409062, v_z, v_shape))));
    }

    static Object weibullCdf(Object v_x, Object v_shape, Object v_scale) {
        if (truth(4413009, atMost(4413018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4416009, atMost(4416018, v_scale, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4419009, less(4419014, v_x, num(0L)))) {
            return num(0L);
        }
        return minus(4422018, num(1L), exp(4422020, minus(4422026, num(0L), pow(4422028, divide(4422034, v_x, v_scale), v_shape))));
    }

    static Object weibullQuantile(Object v_p, Object v_shape, Object v_scale) {
        if (truth(4426009, atMost(4426018, v_shape, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4429009, atMost(4429018, v_scale, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4432009, less(4432014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4435009, atLeast(4435014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        return times(4438022, v_scale, pow(4438024, minus(4438030, num(0L), log(4438032, minus(4438038, num(1L), v_p))), divide(4438046, num(1L), v_shape)));
    }

    static Object negbinomPmf(Object v_k, Object v_r, Object v_p) {
        Object v_kk = NOTHING;
        if (truth(4444009, atMost(4444014, v_r, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4447009, atMost(4447014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4450009, greater(4450014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(4453009, less(4453014, v_k, num(0L)))) {
            return num(0L);
        }
        v_kk = floor(4456014, v_k);
        return exp(4457016, plus(4457077, plus(4457064, minus(4457047, minus(4457035, lgamma(4457020, plus(4457030, v_kk, v_r)), lgamma(4457037, v_r)), lgamma(4457049, plus(4457059, v_kk, num(1L)))), times(4457068, v_r, log(4457070, v_p))), times(4457082, v_kk, log(4457082, minus(4457090, num(1L), v_p)))));
    }

    static Object negbinomCdf(Object v_k, Object v_r, Object v_p) {
        Object v_kk = NOTHING;
        if (truth(4463009, atMost(4463014, v_r, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4466009, atMost(4466014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4469009, greater(4469014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_kk = floor(4472014, v_k);
        if (truth(4473009, less(4473015, v_kk, num(0L)))) {
            return num(0L);
        }
        return StatsDistributions.helperBetai(v_r, plus(4476029, v_kk, num(1L)), v_p);
    }

    static Object negbinomQuantile(Object v_prob, Object v_r, Object v_p) {
        Object v_k = NOTHING;
        if (truth(4480009, atMost(4480014, v_r, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4483009, atMost(4483014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4486009, greater(4486014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(4489009, atMost(4489017, v_prob, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4492009, atLeast(4492017, v_prob, num(1L)))) {
            return UNKNOWN;
        }
        v_k = num(0L);
        while (truth(4496009, less(4496017, v_k, num(1000000L)))) {
            if (truth(4497013, atLeast(4497038, StatsDistributions.negbinomCdf(v_k, v_r, v_p), v_prob))) {
                return v_k;
            }
            v_k = plus(4500019, v_k, num(1L));
        }
        return v_k;
    }

}
