package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsInference {
    private StatsInference() {}

    static Object ols(Object v_y, Object v_xs) {
        Object v_a = NOTHING;
        Object v_adj = NOTHING;
        Object v_b = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_c = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_d = NOTHING;
        Object v_dof = NOTHING;
        Object v_e = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_r2 = NOTHING;
        Object v_residuals = NOTHING;
        Object v_row = NOTHING;
        Object v_rss = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_sigma2 = NOTHING;
        Object v_tss = NOTHING;
        Object v_tv = NOTHING;
        Object v_tvals = NOTHING;
        Object v_v = NOTHING;
        Object v_xt = NOTHING;
        Object v_xtxinv = NOTHING;
        Object v_ybar = NOTHING;
        v_n = len(607013, v_y);
        if (truth(608009, equal(608014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = v_xs;
        if (truth(614009, greater(614020, len(614012, v_xs), num(0L)))) {
            if (truth(615013, not(615016, isArray(615020, get(615031, v_xs, num(0L)))))) {
                v_cols = array(v_xs);
            }
        }
        v_k = len(619013, v_cols);
        v_c = num(0L);
        while (truth(623009, less(623017, v_c, v_k))) {
            if (truth(624013, unequal(624029, len(624016, get(624024, v_cols, v_c)), v_n))) {
                return UNKNOWN;
            }
            v_c = plus(627019, v_c, num(1L));
        }
        v_p = plus(631015, v_k, num(1L));
        if (truth(632009, atMost(632014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = array();
        v_i = num(0L);
        while (truth(639009, less(639017, v_i, v_n))) {
            v_row = array();
            v_row = append(641013, v_row, num(1L));
            v_c = num(0L);
            while (truth(643013, less(643021, v_c, v_k))) {
                v_row = append(644017, v_row, get(644036, get(644033, v_cols, v_c), v_i));
                v_c = plus(645023, v_c, num(1L));
            }
            v_bigx = append(647013, v_bigx, v_row);
            v_i = plus(648019, v_i, num(1L));
        }
        v_xt = matrixMatTranspose(652014, v_bigx);
        v_xtxinv = matrixMatInverse(653018, matrixMatMul(653037, v_xt, v_bigx));
        if (truth(654009, isUnknown(654012, v_xtxinv))) {
            return UNKNOWN;
        }
        v_beta = matrixMatVec(657016, v_xtxinv, matrixMatVec(657039, v_xt, v_y));
        v_fitted = matrixMatVec(660018, v_bigx, v_beta);
        v_residuals = array();
        v_rss = num(0L);
        v_i = num(0L);
        while (truth(664009, less(664017, v_i, v_n))) {
            v_e = minus(665022, get(665018, v_y, v_i), get(665030, v_fitted, v_i));
            v_residuals = append(666013, v_residuals, v_e);
            v_rss = plus(667023, v_rss, times(667027, v_e, v_e));
            v_i = plus(668019, v_i, num(1L));
        }
        v_ybar = mean(672016, v_y);
        v_tss = num(0L);
        v_i = num(0L);
        while (truth(675009, less(675017, v_i, v_n))) {
            v_d = minus(676022, get(676018, v_y, v_i), v_ybar);
            v_tss = plus(677023, v_tss, times(677027, v_d, v_d));
            v_i = plus(678019, v_i, num(1L));
        }
        v_r2 = UNKNOWN;
        if (truth(682009, greater(682016, v_tss, num(0L)))) {
            v_r2 = minus(683020, num(1L), divide(683026, v_rss, v_tss));
        }
        v_dof = minus(685017, v_n, v_p);
        v_adj = UNKNOWN;
        if (truth(687009, not(687012, isUnknown(687016, v_r2)))) {
            v_adj = minus(688021, num(1L), divide(688042, times(688032, minus(688026, num(1L), v_r2), minus(688037, v_n, num(1L))), v_dof));
        }
        v_sigma2 = divide(692022, v_rss, v_dof);
        v_ses = array();
        v_tvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(697009, less(697017, v_j, v_p))) {
            v_v = times(698024, v_sigma2, get(698035, get(698032, v_xtxinv, v_j), v_j));
            v_se = UNKNOWN;
            v_tv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(702013, atLeast(702018, v_v, num(0L)))) {
                v_se = sqrt(703022, v_v);
                if (truth(704017, greater(704023, v_se, num(0L)))) {
                    v_tv = divide(705034, get(705030, v_beta, v_j), v_se);
                    v_pv = times(706028, num(2L), minus(706033, num(1L), StatsDistributions.tCdf(abs(706041, v_tv), v_dof)));
                }
            }
            v_ses = append(709013, v_ses, v_se);
            v_tvals = append(710013, v_tvals, v_tv);
            v_pvals = append(711013, v_pvals, v_pv);
            v_j = plus(712019, v_j, num(1L));
        }
        v_cov = array();
        v_a = num(0L);
        while (truth(718009, less(718017, v_a, v_p))) {
            v_row = array();
            v_b = num(0L);
            while (truth(721013, less(721021, v_b, v_p))) {
                v_row = append(722017, v_row, times(722036, v_sigma2, get(722047, get(722044, v_xtxinv, v_a), v_b)));
                v_b = plus(723023, v_b, num(1L));
            }
            v_cov = append(725013, v_cov, v_row);
            v_a = plus(726019, v_a, num(1L));
        }
        return record("coefficients", v_beta, "fitted", v_fitted, "residuals", v_residuals, "r_squared", v_r2, "adj_r_squared", v_adj, "std_errors", v_ses, "t_values", v_tvals, "p_values", v_pvals, "cov", v_cov, "n", v_n, "df", v_dof);
    }

    static Object shuffle(Object v_xs) {
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_result = NOTHING;
        Object v_tmp = NOTHING;
        v_result = v_xs;
        v_n = len(741013, v_result);
        v_i = minus(742015, v_n, num(1L));
        while (truth(743009, greater(743017, v_i, num(0L)))) {
            v_j = randomInt(744017, num(0L), v_i);
            v_tmp = get(745025, v_result, v_i);
            v_result = set(746013, v_result, get(746031, v_result, v_j), v_i);
            v_result = set(747013, v_result, v_tmp, v_j);
            v_i = minus(748019, v_i, num(1L));
        }
        return v_result;
    }

    static Object sample(Object v_xs, Object v_k) {
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_pool = NOTHING;
        Object v_result = NOTHING;
        Object v_tmp = NOTHING;
        v_n = len(756013, v_xs);
        if (truth(757009, less(757014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(760009, greater(760014, v_k, v_n))) {
            return UNKNOWN;
        }
        v_pool = v_xs;
        v_result = array();
        v_i = num(0L);
        while (truth(766009, less(766017, v_i, v_k))) {
            v_j = randomInt(767017, v_i, minus(767033, v_n, num(1L)));
            v_tmp = get(768023, v_pool, v_i);
            v_pool = set(769013, v_pool, get(769027, v_pool, v_j), v_i);
            v_pool = set(770013, v_pool, v_tmp, v_j);
            v_result = append(771013, v_result, get(771032, v_pool, v_i));
            v_i = plus(772019, v_i, num(1L));
        }
        return v_result;
    }

    static Object resample(Object v_xs, Object v_k) {
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_result = NOTHING;
        v_n = len(779013, v_xs);
        if (truth(780009, equal(780014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(783009, less(783014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        v_result = array();
        v_i = num(0L);
        while (truth(788009, less(788017, v_i, v_k))) {
            v_result = append(789013, v_result, get(789030, v_xs, randomInt(789031, num(0L), minus(789047, v_n, num(1L)))));
            v_i = plus(790019, v_i, num(1L));
        }
        return v_result;
    }

    static Object bootstrap(Object v_xs, Object v_statistic, Object v_b) {
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_result = NOTHING;
        v_n = len(802013, v_xs);
        if (truth(803009, equal(803014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(806009, less(806014, v_b, num(0L)))) {
            return UNKNOWN;
        }
        v_result = array();
        v_i = num(0L);
        while (truth(811009, less(811017, v_i, v_b))) {
            v_result = append(812013, v_result, invoke(v_statistic, 812028, StatsInference.resample(v_xs, v_n)));
            v_i = plus(813019, v_i, num(1L));
        }
        return v_result;
    }

    static Object confidenceInterval(Object v_xs, Object v_level) {
        Object v_margin = NOTHING;
        Object v_n = NOTHING;
        Object v_se = NOTHING;
        Object v_tcrit = NOTHING;
        Object v_xbar = NOTHING;
        v_n = len(832013, v_xs);
        if (truth(833009, less(833014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(836009, atMost(836018, v_level, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(839009, atLeast(839018, v_level, num(1L)))) {
            return UNKNOWN;
        }
        v_xbar = mean(842016, v_xs);
        v_se = divide(843024, stdev(843014, v_xs), sqrt(843026, v_n));
        v_tcrit = StatsDistributions.tQuantile(minus(844030, num(1L), divide(844044, minus(844035, num(1L), v_level), num(2L))), minus(844051, v_n, num(1L)));
        v_margin = times(845024, v_tcrit, v_se);
        return record("mean", v_xbar, "lower", minus(846042, v_xbar, v_margin), "upper", plus(846064, v_xbar, v_margin), "se", v_se, "margin", v_margin, "df", minus(846104, v_n, num(1L)), "level", v_level);
    }

    static Object tTest1sample(Object v_xs, Object v_mu0) {
        Object v_dof = NOTHING;
        Object v_n = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_tstat = NOTHING;
        Object v_xbar = NOTHING;
        v_n = len(851013, v_xs);
        if (truth(852009, less(852014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_xbar = mean(855016, v_xs);
        v_se = divide(856024, stdev(856014, v_xs), sqrt(856026, v_n));
        if (truth(857009, atMost(857015, v_se, num(0L)))) {
            return UNKNOWN;
        }
        v_tstat = divide(860030, minus(860023, v_xbar, v_mu0), v_se);
        v_dof = minus(861017, v_n, num(1L));
        v_pv = times(862016, num(2L), minus(862021, num(1L), StatsDistributions.tCdf(abs(862029, v_tstat), v_dof)));
        return record("statistic", v_tstat, "df", v_dof, "p_value", v_pv, "mean", v_xbar, "se", v_se, "n", v_n);
    }

    static Object tTest2sample(Object v_xs, Object v_ys) {
        Object v_dof = NOTHING;
        Object v_m1 = NOTHING;
        Object v_m2 = NOTHING;
        Object v_n1 = NOTHING;
        Object v_n2 = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_sp2 = NOTHING;
        Object v_tstat = NOTHING;
        Object v_v1 = NOTHING;
        Object v_v2 = NOTHING;
        v_n1 = len(868014, v_xs);
        v_n2 = len(869014, v_ys);
        if (truth(870009, less(870015, v_n1, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(873009, less(873015, v_n2, num(2L)))) {
            return UNKNOWN;
        }
        v_m1 = mean(876014, v_xs);
        v_m2 = mean(877014, v_ys);
        v_v1 = variance(878014, v_xs);
        v_v2 = variance(879014, v_ys);
        v_dof = minus(880023, plus(880018, v_n1, v_n2), num(2L));
        v_sp2 = divide(881047, plus(881030, times(881025, minus(881020, v_n1, num(1L)), v_v1), times(881041, minus(881036, v_n2, num(1L)), v_v2)), v_dof);
        v_se = sqrt(882014, times(882023, v_sp2, plus(882033, divide(882028, num(1L), v_n1), divide(882037, num(1L), v_n2))));
        if (truth(883009, atMost(883015, v_se, num(0L)))) {
            return UNKNOWN;
        }
        v_tstat = divide(886027, minus(886021, v_m1, v_m2), v_se);
        v_pv = times(887016, num(2L), minus(887021, num(1L), StatsDistributions.tCdf(abs(887029, v_tstat), v_dof)));
        return record("statistic", v_tstat, "df", v_dof, "p_value", v_pv, "mean1", v_m1, "mean2", v_m2, "se", v_se, "n1", v_n1, "n2", v_n2);
    }

    static Object tTestWelch(Object v_xs, Object v_ys) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_dof = NOTHING;
        Object v_m1 = NOTHING;
        Object v_m2 = NOTHING;
        Object v_n1 = NOTHING;
        Object v_n2 = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_tstat = NOTHING;
        Object v_v1 = NOTHING;
        Object v_v2 = NOTHING;
        v_n1 = len(894014, v_xs);
        v_n2 = len(895014, v_ys);
        if (truth(896009, less(896015, v_n1, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(899009, less(899015, v_n2, num(2L)))) {
            return UNKNOWN;
        }
        v_m1 = mean(902014, v_xs);
        v_m2 = mean(903014, v_ys);
        v_v1 = variance(904014, v_xs);
        v_v2 = variance(905014, v_ys);
        v_a = divide(906016, v_v1, v_n1);
        v_b = divide(907016, v_v2, v_n2);
        v_se = sqrt(908014, plus(908021, v_a, v_b));
        if (truth(909009, atMost(909015, v_se, num(0L)))) {
            return UNKNOWN;
        }
        v_tstat = divide(912027, minus(912021, v_m1, v_m2), v_se);
        v_dof = divide(913033, times(913023, plus(913018, v_a, v_b), plus(913028, v_a, v_b)), plus(913053, divide(913042, times(913038, v_a, v_a), minus(913048, v_n1, num(1L))), divide(913061, times(913057, v_b, v_b), minus(913067, v_n2, num(1L)))));
        v_pv = times(914016, num(2L), minus(914021, num(1L), StatsDistributions.tCdf(abs(914029, v_tstat), v_dof)));
        return record("statistic", v_tstat, "df", v_dof, "p_value", v_pv, "mean1", v_m1, "mean2", v_m2, "se", v_se, "n1", v_n1, "n2", v_n2);
    }

    static Object tTestPaired(Object v_xs, Object v_ys) {
        Object v_diffs = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_res = NOTHING;
        v_n = len(920013, v_xs);
        if (truth(921009, unequal(921014, v_n, len(921017, v_ys)))) {
            return UNKNOWN;
        }
        if (truth(924009, less(924014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_diffs = array();
        v_i = num(0L);
        while (truth(929009, less(929017, v_i, v_n))) {
            v_diffs = append(930013, v_diffs, minus(930033, get(930029, v_xs, v_i), get(930037, v_ys, v_i)));
            v_i = plus(931019, v_i, num(1L));
        }
        v_res = StatsInference.tTest1sample(v_diffs, num(0L));
        if (truth(934009, isUnknown(934012, v_res))) {
            return UNKNOWN;
        }
        return record("statistic", get(937032, v_res, "statistic"), "df", get(937051, v_res, "df"), "p_value", get(937068, v_res, "p_value"), "mean_diff", get(937092, v_res, "mean"), "se", get(937106, v_res, "se"), "n", v_n);
    }

    static Object cohensD(Object v_xs, Object v_ys) {
        Object v_n1 = NOTHING;
        Object v_n2 = NOTHING;
        Object v_sp = NOTHING;
        v_n1 = len(942014, v_xs);
        v_n2 = len(943014, v_ys);
        if (truth(944009, less(944015, v_n1, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(947009, less(947015, v_n2, num(2L)))) {
            return UNKNOWN;
        }
        v_sp = sqrt(950014, divide(950071, plus(950044, times(950029, minus(950024, v_n1, num(1L)), variance(950031, v_xs)), times(950055, minus(950050, v_n2, num(1L)), variance(950057, v_ys))), minus(950082, plus(950077, v_n1, v_n2), num(2L))));
        if (truth(951009, atMost(951015, v_sp, num(0L)))) {
            return UNKNOWN;
        }
        return divide(954038, minus(954026, mean(954017, v_xs), mean(954028, v_ys)), v_sp);
    }

    static Object anovaOneway(Object v_groups) {
        Object v_d = NOTHING;
        Object v_dfb = NOTHING;
        Object v_dfw = NOTHING;
        Object v_fstat = NOTHING;
        Object v_g = NOTHING;
        Object v_gm = NOTHING;
        Object v_grand = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_msb = NOTHING;
        Object v_msw = NOTHING;
        Object v_ng = NOTHING;
        Object v_ntot = NOTHING;
        Object v_pv = NOTHING;
        Object v_ssb = NOTHING;
        Object v_ssw = NOTHING;
        v_k = len(959013, v_groups);
        if (truth(960009, less(960014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_ntot = num(0L);
        v_grand = num(0L);
        v_g = num(0L);
        while (truth(966009, less(966017, v_g, v_k))) {
            v_ng = len(967018, get(967028, v_groups, v_g));
            if (truth(968013, less(968019, v_ng, num(1L)))) {
                return UNKNOWN;
            }
            v_j = num(0L);
            while (truth(972013, less(972021, v_j, v_ng))) {
                v_grand = plus(973031, v_grand, get(973042, get(973039, v_groups, v_g), v_j));
                v_j = plus(974023, v_j, num(1L));
            }
            v_ntot = plus(976025, v_ntot, v_ng);
            v_g = plus(977019, v_g, num(1L));
        }
        if (truth(979009, atMost(979017, v_ntot, v_k))) {
            return UNKNOWN;
        }
        v_grand = divide(982023, v_grand, v_ntot);
        v_ssb = num(0L);
        v_ssw = num(0L);
        v_g = num(0L);
        while (truth(986009, less(986017, v_g, v_k))) {
            v_ng = len(987018, get(987028, v_groups, v_g));
            v_gm = mean(988018, get(988029, v_groups, v_g));
            v_ssb = plus(989023, v_ssb, times(989043, times(989028, v_ng, minus(989034, v_gm, v_grand)), minus(989049, v_gm, v_grand)));
            v_j = num(0L);
            while (truth(991013, less(991021, v_j, v_ng))) {
                v_d = minus(992034, get(992030, get(992027, v_groups, v_g), v_j), v_gm);
                v_ssw = plus(993027, v_ssw, times(993031, v_d, v_d));
                v_j = plus(994023, v_j, num(1L));
            }
            v_g = plus(996019, v_g, num(1L));
        }
        v_dfb = minus(998017, v_k, num(1L));
        v_dfw = minus(999020, v_ntot, v_k);
        v_msb = divide(1000019, v_ssb, v_dfb);
        v_msw = divide(1001019, v_ssw, v_dfw);
        if (truth(1002009, atMost(1002016, v_msw, num(0L)))) {
            return UNKNOWN;
        }
        v_fstat = divide(1005021, v_msb, v_msw);
        v_pv = minus(1006016, num(1L), StatsDistributions.fCdf(v_fstat, v_dfb, v_dfw));
        return record("statistic", v_fstat, "df_between", v_dfb, "df_within", v_dfw, "p_value", v_pv, "ss_between", v_ssb, "ss_within", v_ssw, "ms_between", v_msb, "ms_within", v_msw);
    }

    static Object chiSquareGof(Object v_observed, Object v_expected) {
        Object v_d = NOTHING;
        Object v_dof = NOTHING;
        Object v_e = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_pv = NOTHING;
        Object v_stat = NOTHING;
        v_k = len(1013013, v_observed);
        if (truth(1014009, less(1014014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(1017009, unequal(1017026, len(1017012, v_expected), v_k))) {
            return UNKNOWN;
        }
        v_stat = num(0L);
        v_i = num(0L);
        while (truth(1022009, less(1022017, v_i, v_k))) {
            v_e = get(1023025, v_expected, v_i);
            if (truth(1024013, atMost(1024018, v_e, num(0L)))) {
                return UNKNOWN;
            }
            v_d = minus(1027029, get(1027025, v_observed, v_i), v_e);
            v_stat = plus(1028025, v_stat, divide(1028033, times(1028029, v_d, v_d), v_e));
            v_i = plus(1029019, v_i, num(1L));
        }
        v_dof = minus(1031017, v_k, num(1L));
        v_pv = minus(1032016, num(1L), StatsDistributions.chi2Cdf(v_stat, v_dof));
        return record("statistic", v_stat, "df", v_dof, "p_value", v_pv);
    }

    static Object chiSquareIndependence(Object v_table) {
        Object v_c = NOTHING;
        Object v_colsum = NOTHING;
        Object v_d = NOTHING;
        Object v_dof = NOTHING;
        Object v_e = NOTHING;
        Object v_erow = NOTHING;
        Object v_expected = NOTHING;
        Object v_grand = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_pv = NOTHING;
        Object v_r = NOTHING;
        Object v_rowsum = NOTHING;
        Object v_rs = NOTHING;
        Object v_stat = NOTHING;
        v_r = len(1041013, v_table);
        if (truth(1042009, less(1042014, v_r, num(2L)))) {
            return UNKNOWN;
        }
        v_c = len(1045013, get(1045022, v_table, num(0L)));
        if (truth(1046009, less(1046014, v_c, num(2L)))) {
            return UNKNOWN;
        }
        v_rowsum = array();
        v_colsum = array();
        v_j = num(0L);
        while (truth(1052009, less(1052017, v_j, v_c))) {
            v_colsum = append(1053013, v_colsum, num(0L));
            v_j = plus(1054019, v_j, num(1L));
        }
        v_grand = num(0L);
        v_i = num(0L);
        while (truth(1058009, less(1058017, v_i, v_r))) {
            if (truth(1059013, unequal(1059030, len(1059016, get(1059025, v_table, v_i)), v_c))) {
                return UNKNOWN;
            }
            v_rs = num(0L);
            v_j = num(0L);
            while (truth(1064013, less(1064021, v_j, v_c))) {
                v_rs = plus(1065025, v_rs, get(1065035, get(1065032, v_table, v_i), v_j));
                v_colsum = set(1066017, v_colsum, plus(1066039, get(1066035, v_colsum, v_j), get(1066049, get(1066046, v_table, v_i), v_j)), v_j);
                v_j = plus(1067023, v_j, num(1L));
            }
            v_rowsum = append(1069013, v_rowsum, v_rs);
            v_grand = plus(1070027, v_grand, v_rs);
            v_i = plus(1071019, v_i, num(1L));
        }
        if (truth(1073009, atMost(1073018, v_grand, num(0L)))) {
            return UNKNOWN;
        }
        v_stat = num(0L);
        v_expected = array();
        v_i = num(0L);
        while (truth(1079009, less(1079017, v_i, v_r))) {
            v_erow = array();
            v_j = num(0L);
            while (truth(1082013, less(1082021, v_j, v_c))) {
                v_e = divide(1083043, times(1083031, get(1083027, v_rowsum, v_i), get(1083039, v_colsum, v_j)), v_grand);
                v_erow = append(1084017, v_erow, v_e);
                if (truth(1085017, atMost(1085022, v_e, num(0L)))) {
                    return UNKNOWN;
                }
                v_d = minus(1088033, get(1088029, get(1088026, v_table, v_i), v_j), v_e);
                v_stat = plus(1089029, v_stat, divide(1089037, times(1089033, v_d, v_d), v_e));
                v_j = plus(1090023, v_j, num(1L));
            }
            v_expected = append(1092013, v_expected, v_erow);
            v_i = plus(1093019, v_i, num(1L));
        }
        v_dof = times(1095023, minus(1095018, v_r, num(1L)), minus(1095028, v_c, num(1L)));
        v_pv = minus(1096016, num(1L), StatsDistributions.chi2Cdf(v_stat, v_dof));
        return record("statistic", v_stat, "df", v_dof, "p_value", v_pv, "expected", v_expected);
    }

    static Object helperRank(Object v_xs) {
        Object v_avg = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_j = NOTHING;
        Object v_key = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_ranks = NOTHING;
        v_n = len(1106013, v_xs);
        v_idx = array();
        v_i = num(0L);
        while (truth(1109009, less(1109017, v_i, v_n))) {
            v_idx = append(1110013, v_idx, v_i);
            v_i = plus(1111019, v_i, num(1L));
        }
        v_i = num(1L);
        while (truth(1114009, less(1114017, v_i, v_n))) {
            v_key = get(1115022, v_idx, v_i);
            v_j = minus(1116019, v_i, num(1L));
            while (truth(1117013, (switch (logic(1117026, atLeast(1117021, v_j, num(0L)))) { case 0 -> false; case 1 -> logicalValue(1117026, greater(1117041, get(1117032, v_xs, get(1117036, v_idx, v_j)), get(1117045, v_xs, v_key))); default -> unknownLogical(1117026, greater(1117041, get(1117032, v_xs, get(1117036, v_idx, v_j)), get(1117045, v_xs, v_key)), false); }))) {
                v_idx = set(1118017, v_idx, get(1118033, v_idx, v_j), plus(1118023, v_j, num(1L)));
                v_j = minus(1119023, v_j, num(1L));
            }
            v_idx = set(1121013, v_idx, v_key, plus(1121019, v_j, num(1L)));
            v_i = plus(1122019, v_i, num(1L));
        }
        v_ranks = array();
        v_i = num(0L);
        while (truth(1126009, less(1126017, v_i, v_n))) {
            v_ranks = append(1127013, v_ranks, num(0L));
            v_i = plus(1128019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(1131009, less(1131017, v_i, v_n))) {
            v_j = v_i;
            while (truth(1133013, (switch (logic(1133029, less(1133025, plus(1133021, v_j, num(1L)), v_n))) { case 0 -> false; case 1 -> logicalValue(1133029, equal(1133048, get(1133035, v_xs, get(1133039, v_idx, plus(1133042, v_j, num(1L)))), get(1133052, v_xs, get(1133056, v_idx, v_i)))); default -> unknownLogical(1133029, equal(1133048, get(1133035, v_xs, get(1133039, v_idx, plus(1133042, v_j, num(1L)))), get(1133052, v_xs, get(1133056, v_idx, v_i))), false); }))) {
                v_j = plus(1134023, v_j, num(1L));
            }
            v_avg = divide(1136039, plus(1136028, plus(1136023, v_i, num(1L)), plus(1136033, v_j, num(1L))), num(2L));
            v_p = v_i;
            while (truth(1138013, atMost(1138021, v_p, v_j))) {
                v_ranks = set(1139017, v_ranks, v_avg, get(1139026, v_idx, v_p));
                v_p = plus(1140023, v_p, num(1L));
            }
            v_i = plus(1142019, v_j, num(1L));
        }
        return v_ranks;
    }

    static Object helperTieTerm(Object v_xs) {
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        Object v_t = NOTHING;
        Object v_total = NOTHING;
        v_s = sort(1150013, v_xs);
        v_n = len(1151013, v_s);
        v_total = num(0L);
        v_i = num(0L);
        while (truth(1154009, less(1154017, v_i, v_n))) {
            v_j = v_i;
            while (truth(1156013, (switch (logic(1156029, less(1156025, plus(1156021, v_j, num(1L)), v_n))) { case 0 -> false; case 1 -> logicalValue(1156029, equal(1156042, get(1156034, v_s, plus(1156037, v_j, num(1L))), get(1156045, v_s, v_i))); default -> unknownLogical(1156029, equal(1156042, get(1156034, v_s, plus(1156037, v_j, num(1L))), get(1156045, v_s, v_i)), false); }))) {
                v_j = plus(1157023, v_j, num(1L));
            }
            v_t = plus(1159023, minus(1159019, v_j, v_i), num(1L));
            v_total = plus(1160027, v_total, minus(1160040, times(1160036, times(1160032, v_t, v_t), v_t), v_t));
            v_i = plus(1161019, v_j, num(1L));
        }
        return v_total;
    }

    static Object mannWhitney(Object v_xs, Object v_ys) {
        Object v_combined = NOTHING;
        Object v_i = NOTHING;
        Object v_mu = NOTHING;
        Object v_n1 = NOTHING;
        Object v_n2 = NOTHING;
        Object v_nn = NOTHING;
        Object v_pv = NOTHING;
        Object v_r1 = NOTHING;
        Object v_ranks = NOTHING;
        Object v_sigma = NOTHING;
        Object v_tie = NOTHING;
        Object v_u1 = NOTHING;
        Object v_u2 = NOTHING;
        Object v_zstat = NOTHING;
        v_n1 = len(1171014, v_xs);
        v_n2 = len(1172014, v_ys);
        if (truth(1173009, less(1173015, v_n1, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(1176009, less(1176015, v_n2, num(1L)))) {
            return UNKNOWN;
        }
        v_combined = array();
        v_i = num(0L);
        while (truth(1181009, less(1181017, v_i, v_n1))) {
            v_combined = append(1182013, v_combined, get(1182032, v_xs, v_i));
            v_i = plus(1183019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(1186009, less(1186017, v_i, v_n2))) {
            v_combined = append(1187013, v_combined, get(1187032, v_ys, v_i));
            v_i = plus(1188019, v_i, num(1L));
        }
        v_ranks = StatsInference.helperRank(v_combined);
        v_r1 = num(0L);
        v_i = num(0L);
        while (truth(1193009, less(1193017, v_i, v_n1))) {
            v_r1 = plus(1194021, v_r1, get(1194028, v_ranks, v_i));
            v_i = plus(1195019, v_i, num(1L));
        }
        v_u1 = minus(1197017, v_r1, divide(1197033, times(1197022, v_n1, plus(1197028, v_n1, num(1L))), num(2L)));
        v_u2 = minus(1198022, times(1198017, v_n1, v_n2), v_u1);
        v_nn = plus(1199017, v_n1, v_n2);
        v_mu = divide(1200022, times(1200017, v_n1, v_n2), num(2L));
        v_tie = StatsInference.helperTieTerm(v_combined);
        v_sigma = sqrt(1202017, times(1202037, divide(1202031, times(1202026, v_n1, v_n2), num(12L)), minus(1202049, plus(1202044, v_nn, num(1L)), divide(1202055, v_tie, times(1202061, v_nn, minus(1202067, v_nn, num(1L)))))));
        v_zstat = UNKNOWN;
        v_pv = UNKNOWN;
        if (truth(1205009, greater(1205018, v_sigma, num(0L)))) {
            v_zstat = divide(1206031, minus(1206025, v_u1, v_mu), v_sigma);
            v_pv = times(1207020, num(2L), minus(1207025, num(1L), StatsDistributions.helperNormCdfStd(abs(1207041, v_zstat))));
        }
        return record("u", v_u1, "u1", v_u1, "u2", v_u2, "z", v_zstat, "p_value", v_pv, "n1", v_n1, "n2", v_n2);
    }

    static Object wilcoxon(Object v_xs, Object v_ys) {
        Object v_absd = NOTHING;
        Object v_d = NOTHING;
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_pv = NOTHING;
        Object v_ranks = NOTHING;
        Object v_sgn = NOTHING;
        Object v_sigma = NOTHING;
        Object v_tie = NOTHING;
        Object v_wminus = NOTHING;
        Object v_wplus = NOTHING;
        Object v_wstat = NOTHING;
        Object v_zstat = NOTHING;
        v_n = len(1217013, v_xs);
        if (truth(1218009, unequal(1218014, v_n, len(1218017, v_ys)))) {
            return UNKNOWN;
        }
        v_absd = array();
        v_sgn = array();
        v_i = num(0L);
        while (truth(1224009, less(1224017, v_i, v_n))) {
            v_d = minus(1225023, get(1225019, v_xs, v_i), get(1225027, v_ys, v_i));
            if (truth(1226013, unequal(1226018, v_d, num(0L)))) {
                v_absd = append(1227017, v_absd, abs(1227030, v_d));
                if (truth(1228017, greater(1228022, v_d, num(0L)))) {
                    v_sgn = append(1229021, v_sgn, num(1L));
                } else {
                    v_sgn = append(1231021, v_sgn, num(-1L));
                }
            }
            v_i = plus(1234019, v_i, num(1L));
        }
        v_m = len(1236013, v_absd);
        if (truth(1237009, less(1237014, v_m, num(1L)))) {
            return UNKNOWN;
        }
        v_ranks = StatsInference.helperRank(v_absd);
        v_wplus = num(0L);
        v_wminus = num(0L);
        v_i = num(0L);
        while (truth(1244009, less(1244017, v_i, v_m))) {
            if (truth(1245013, greater(1245023, get(1245019, v_sgn, v_i), num(0L)))) {
                v_wplus = plus(1246031, v_wplus, get(1246038, v_ranks, v_i));
            } else {
                v_wminus = plus(1248033, v_wminus, get(1248040, v_ranks, v_i));
            }
            v_i = plus(1250019, v_i, num(1L));
        }
        v_wstat = v_wplus;
        if (truth(1253009, less(1253019, v_wminus, v_wplus))) {
            v_wstat = v_wminus;
        }
        v_mu = divide(1256026, times(1256016, v_m, plus(1256021, v_m, num(1L))), num(4L));
        v_tie = StatsInference.helperTieTerm(v_absd);
        v_sigma = sqrt(1258017, minus(1258053, divide(1258048, times(1258034, times(1258024, v_m, plus(1258029, v_m, num(1L))), plus(1258043, times(1258039, num(2L), v_m), num(1L))), num(24L)), divide(1258059, v_tie, num(48L))));
        v_zstat = UNKNOWN;
        v_pv = UNKNOWN;
        if (truth(1261009, greater(1261018, v_sigma, num(0L)))) {
            v_zstat = divide(1262034, minus(1262028, v_wplus, v_mu), v_sigma);
            v_pv = times(1263020, num(2L), minus(1263025, num(1L), StatsDistributions.helperNormCdfStd(abs(1263041, v_zstat))));
        }
        return record("statistic", v_wstat, "w_plus", v_wplus, "w_minus", v_wminus, "z", v_zstat, "p_value", v_pv, "n", v_m);
    }

    static Object kruskalWallis(Object v_groups) {
        Object v_combined = NOTHING;
        Object v_correction = NOTHING;
        Object v_dof = NOTHING;
        Object v_g = NOTHING;
        Object v_h = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_ng = NOTHING;
        Object v_nn = NOTHING;
        Object v_pos = NOTHING;
        Object v_pv = NOTHING;
        Object v_ranks = NOTHING;
        Object v_rsum = NOTHING;
        Object v_sizes = NOTHING;
        Object v_ssum = NOTHING;
        Object v_tie = NOTHING;
        v_k = len(1271013, v_groups);
        if (truth(1272009, less(1272014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_combined = array();
        v_sizes = array();
        v_g = num(0L);
        while (truth(1278009, less(1278017, v_g, v_k))) {
            v_ng = len(1279018, get(1279028, v_groups, v_g));
            if (truth(1280013, less(1280019, v_ng, num(1L)))) {
                return UNKNOWN;
            }
            v_sizes = append(1283013, v_sizes, v_ng);
            v_j = num(0L);
            while (truth(1285013, less(1285021, v_j, v_ng))) {
                v_combined = append(1286017, v_combined, get(1286043, get(1286040, v_groups, v_g), v_j));
                v_j = plus(1287023, v_j, num(1L));
            }
            v_g = plus(1289019, v_g, num(1L));
        }
        v_nn = len(1291014, v_combined);
        v_ranks = StatsInference.helperRank(v_combined);
        v_ssum = num(0L);
        v_pos = num(0L);
        v_g = num(0L);
        while (truth(1296009, less(1296017, v_g, v_k))) {
            v_ng = get(1297023, v_sizes, v_g);
            v_rsum = num(0L);
            v_j = num(0L);
            while (truth(1300013, less(1300021, v_j, v_ng))) {
                v_rsum = plus(1301029, v_rsum, get(1301036, v_ranks, v_pos));
                v_pos = plus(1302027, v_pos, num(1L));
                v_j = plus(1303023, v_j, num(1L));
            }
            v_ssum = plus(1305025, v_ssum, divide(1305039, times(1305032, v_rsum, v_rsum), v_ng));
            v_g = plus(1306019, v_g, num(1L));
        }
        v_h = minus(1308041, times(1308034, divide(1308016, num(12L), times(1308022, v_nn, plus(1308028, v_nn, num(1L)))), v_ssum), times(1308045, num(3L), plus(1308051, v_nn, num(1L))));
        v_tie = StatsInference.helperTieTerm(v_combined);
        v_correction = minus(1310024, num(1L), divide(1310030, v_tie, minus(1310046, times(1310041, times(1310036, v_nn, v_nn), v_nn), v_nn)));
        if (truth(1311009, atMost(1311023, v_correction, num(0L)))) {
            return UNKNOWN;
        }
        v_h = divide(1314015, v_h, v_correction);
        v_dof = minus(1315017, v_k, num(1L));
        v_pv = minus(1316016, num(1L), StatsDistributions.chi2Cdf(v_h, v_dof));
        return record("statistic", v_h, "df", v_dof, "p_value", v_pv);
    }

    static Object bonferroni(Object v_pvals) {
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        Object v_out = NOTHING;
        Object v_v = NOTHING;
        v_m = len(1325013, v_pvals);
        v_out = array();
        v_i = num(0L);
        while (truth(1328009, less(1328017, v_i, v_m))) {
            v_v = times(1329026, get(1329022, v_pvals, v_i), v_m);
            if (truth(1330013, greater(1330018, v_v, num(1L)))) {
                v_v = num(1L);
            }
            v_out = append(1333013, v_out, v_v);
            v_i = plus(1334019, v_i, num(1L));
        }
        return v_out;
    }

    static Object benjaminiHochberg(Object v_pvals) {
        Object v_adj = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_j = NOTHING;
        Object v_key = NOTHING;
        Object v_m = NOTHING;
        Object v_out = NOTHING;
        Object v_prev = NOTHING;
        Object v_rank = NOTHING;
        Object v_raw = NOTHING;
        v_m = len(1343013, v_pvals);
        if (truth(1344009, equal(1344014, v_m, num(0L)))) {
            return array();
        }
        v_idx = array();
        v_i = num(0L);
        while (truth(1350009, less(1350017, v_i, v_m))) {
            v_idx = append(1351013, v_idx, v_i);
            v_i = plus(1352019, v_i, num(1L));
        }
        v_i = num(1L);
        while (truth(1355009, less(1355017, v_i, v_m))) {
            v_key = get(1356022, v_idx, v_i);
            v_j = minus(1357019, v_i, num(1L));
            while (truth(1358013, (switch (logic(1358026, atLeast(1358021, v_j, num(0L)))) { case 0 -> false; case 1 -> logicalValue(1358026, greater(1358044, get(1358035, v_pvals, get(1358039, v_idx, v_j)), get(1358051, v_pvals, v_key))); default -> unknownLogical(1358026, greater(1358044, get(1358035, v_pvals, get(1358039, v_idx, v_j)), get(1358051, v_pvals, v_key)), false); }))) {
                v_idx = set(1359017, v_idx, get(1359033, v_idx, v_j), plus(1359023, v_j, num(1L)));
                v_j = minus(1360023, v_j, num(1L));
            }
            v_idx = set(1362013, v_idx, v_key, plus(1362019, v_j, num(1L)));
            v_i = plus(1363019, v_i, num(1L));
        }
        v_adj = array();
        v_i = num(0L);
        while (truth(1369009, less(1369017, v_i, v_m))) {
            v_adj = append(1370013, v_adj, num(0L));
            v_i = plus(1371019, v_i, num(1L));
        }
        v_prev = num(1L);
        v_rank = v_m;
        while (truth(1375009, atLeast(1375020, v_rank, num(1L)))) {
            v_raw = divide(1376044, times(1376040, get(1376024, v_pvals, get(1376028, v_idx, minus(1376034, v_rank, num(1L)))), v_m), v_rank);
            if (truth(1377013, greater(1377020, v_raw, v_prev))) {
                v_raw = v_prev;
            }
            if (truth(1380013, greater(1380020, v_raw, num(1L)))) {
                v_raw = num(1L);
            }
            v_adj = set(1383013, v_adj, v_raw, minus(1383022, v_rank, num(1L)));
            v_prev = v_raw;
            v_rank = minus(1385025, v_rank, num(1L));
        }
        v_out = array();
        v_i = num(0L);
        while (truth(1390009, less(1390017, v_i, v_m))) {
            v_out = append(1391013, v_out, num(0L));
            v_i = plus(1392019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(1395009, less(1395017, v_i, v_m))) {
            v_out = set(1396013, v_out, get(1396030, v_adj, v_i), get(1396020, v_idx, v_i));
            v_i = plus(1397019, v_i, num(1L));
        }
        return v_out;
    }

}
