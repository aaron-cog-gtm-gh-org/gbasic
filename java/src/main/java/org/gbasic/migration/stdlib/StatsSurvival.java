package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbFunction;

import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsSurvival {
    private StatsSurvival() {}

    static final GbFunction FN__cox_negll = new GbFunction(new GbFunction.Name("_cox_negll", "stats"),
            2, invocation -> helperCoxNegll(invocation.argument(0), invocation.argument(1)));
    static Object helperSurvCheck(Object v_times, Object v_events) {
        Object v_i = NOTHING;
        if (truth(7740009, (switch (logic(7740032, not(7740012, isArray(7740016, v_times)))) { case 1 -> true; case 0 -> logicalValue(7740032, not(7740035, isArray(7740039, v_events))); default -> unknownLogical(7740032, not(7740035, isArray(7740039, v_events)), true); }))) {
            return "survival: times and events must be arrays";
        }
        if (truth(7743009, unequal(7743023, len(7743012, v_times), len(7743026, v_events)))) {
            return plus(7744092, plus(7744070, plus(7744054, plus(7744033, "survival: ", string(7744035, len(7744042, v_times))), " times but "), string(7744072, len(7744079, v_events))), " event flags");
        }
        if (truth(7746009, equal(7746023, len(7746012, v_times), num(0L)))) {
            return "survival: no observations";
        }
        v_i = num(0L);
        while (truth(7750009, less(7750017, v_i, len(7750019, v_times)))) {
            if (truth(7751013, less(7751025, get(7751021, v_times, v_i), num(0L)))) {
                return plus(7752061, plus(7752049, "survival: observation ", string(7752051, v_i)), " has a negative time");
            }
            v_i = plus(7754019, v_i, num(1L));
        }
        return "";
    }

    static Object helperIsEvent(Object v_v) {
        if (truth(7760009, isBoolean(7760012, v_v))) {
            return v_v;
        }
        return unequal(7763018, v_v, num(0L));
    }

    static Object helperEventTimes(Object v_times, Object v_events) {
        Object v_i = NOTHING;
        Object v_seen = NOTHING;
        v_seen = array();
        v_i = num(0L);
        while (truth(7770009, less(7770017, v_i, len(7770019, v_times)))) {
            if (truth(7771013, StatsSurvival.helperIsEvent(get(7771032, v_events, v_i)))) {
                if (truth(7772017, not(7772020, contains(7772024, v_seen, get(7772044, v_times, v_i))))) {
                    v_seen = append(7773021, v_seen, get(7773039, v_times, v_i));
                }
            }
            v_i = plus(7776019, v_i, num(1L));
        }
        return sort(7778016, v_seen);
    }

    static Object kaplanMeier(Object v_times, Object v_events) {
        Object v_at_risk = NOTHING;
        Object v_cens = NOTHING;
        Object v_d = NOTHING;
        Object v_ets = NOTHING;
        Object v_gw = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_med = NOTHING;
        Object v_n = NOTHING;
        Object v_out_c = NOTHING;
        Object v_out_d = NOTHING;
        Object v_out_hi = NOTHING;
        Object v_out_lo = NOTHING;
        Object v_out_risk = NOTHING;
        Object v_out_s = NOTHING;
        Object v_out_se = NOTHING;
        Object v_out_t = NOTHING;
        Object v_reached = NOTHING;
        Object v_se = NOTHING;
        Object v_surv = NOTHING;
        Object v_t = NOTHING;
        Object v_total_events = NOTHING;
        Object v_why = NOTHING;
        Object v_z = NOTHING;
        v_why = StatsSurvival.helperSurvCheck(v_times, v_events);
        if (truth(7793009, unequal(7793016, v_why, ""))) {
            return record("ok", false, "message", v_why);
        }
        v_n = len(7797013, v_times);
        v_ets = StatsSurvival.helperEventTimes(v_times, v_events);
        v_surv = num(1L);
        v_out_t = array();
        v_out_s = array();
        v_out_risk = array();
        v_out_d = array();
        v_out_c = array();
        v_out_se = array();
        v_out_lo = array();
        v_out_hi = array();
        v_gw = num(0L);
        v_total_events = num(0L);
        for (Object item_7811009 : iterable(7811009, v_ets)) {
            v_t = item_7811009;
            v_at_risk = num(0L);
            v_d = num(0L);
            v_cens = num(0L);
            v_i = num(0L);
            while (truth(7818013, less(7818021, v_i, v_n))) {
                if (truth(7819017, atLeast(7819029, get(7819025, v_times, v_i), v_t))) {
                    v_at_risk = plus(7820039, v_at_risk, num(1L));
                }
                if (truth(7822017, equal(7822029, get(7822025, v_times, v_i), v_t))) {
                    if (truth(7823021, StatsSurvival.helperIsEvent(get(7823040, v_events, v_i)))) {
                        v_d = plus(7824031, v_d, num(1L));
                    } else {
                        v_cens = plus(7826037, v_cens, num(1L));
                    }
                }
                v_i = plus(7829023, v_i, num(1L));
            }
            v_surv = times(7832025, v_surv, minus(7832030, num(1L), divide(7832034, v_d, v_at_risk)));
            v_total_events = plus(7833041, v_total_events, v_d);
            if (truth(7836013, greater(7836024, v_at_risk, v_d))) {
                v_gw = plus(7837025, v_gw, divide(7837029, v_d, times(7837040, v_at_risk, minus(7837051, v_at_risk, v_d))));
            }
            v_se = times(7839023, v_surv, sqrt(7839025, v_gw));
            v_z = number("1.959963984540054");
            v_lo = minus(7842023, v_surv, times(7842027, v_z, v_se));
            v_hi = plus(7843023, v_surv, times(7843027, v_z, v_se));
            if (truth(7844013, less(7844019, v_lo, num(0L)))) {
                v_lo = num(0L);
            }
            if (truth(7847013, greater(7847019, v_hi, num(1L)))) {
                v_hi = num(1L);
            }
            v_out_t = append(7851013, v_out_t, v_t);
            v_out_s = append(7852013, v_out_s, v_surv);
            v_out_risk = append(7853013, v_out_risk, v_at_risk);
            v_out_d = append(7854013, v_out_d, v_d);
            v_out_c = append(7855013, v_out_c, v_cens);
            v_out_se = append(7856013, v_out_se, v_se);
            v_out_lo = append(7857013, v_out_lo, v_lo);
            v_out_hi = append(7858013, v_out_hi, v_hi);
        }
        v_med = UNKNOWN;
        v_reached = false;
        v_i = num(0L);
        while (truth(7867009, less(7867017, v_i, len(7867019, v_out_s)))) {
            if (truth(7868013, (switch (logic(7868032, atMost(7868025, get(7868021, v_out_s, v_i), number("0.5")))) { case 0 -> false; case 1 -> logicalValue(7868032, not(7868036, v_reached)); default -> unknownLogical(7868032, not(7868036, v_reached), false); }))) {
                v_med = get(7869028, v_out_t, v_i);
                v_reached = true;
            }
            v_i = plus(7872019, v_i, num(1L));
        }
        return record("ok", true, "times", v_out_t, "survival", v_out_s, "at_risk", v_out_risk, "events", v_out_d, "censored", v_out_c, "se", v_out_se, "lower", v_out_lo, "upper", v_out_hi, "median", v_med, "median_reached", v_reached, "n", v_n, "n_events", v_total_events, "message", "");
    }

    static Object survivalAt(Object v_km, Object v_t) {
        Object v_i = NOTHING;
        Object v_s = NOTHING;
        if (truth(7885009, not(7885012, get(7885018, v_km, "ok")))) {
            return UNKNOWN;
        }
        v_s = num(1L);
        v_i = num(0L);
        while (truth(7890009, less(7890017, v_i, len(7890019, get(7890025, v_km, "times"))))) {
            if (truth(7891013, atMost(7891028, get(7891024, get(7891018, v_km, "times"), v_i), v_t))) {
                v_s = get(7892032, get(7892023, v_km, "survival"), v_i);
            }
            v_i = plus(7894019, v_i, num(1L));
        }
        return v_s;
    }

    static Object logrank(Object v_times_a, Object v_events_a, Object v_times_b, Object v_events_b) {
        Object v_all_t = NOTHING;
        Object v_chi = NOTHING;
        Object v_da = NOTHING;
        Object v_db = NOTHING;
        Object v_dt = NOTHING;
        Object v_exp_a = NOTHING;
        Object v_i = NOTHING;
        Object v_na = NOTHING;
        Object v_nb = NOTHING;
        Object v_nt = NOTHING;
        Object v_obs_a = NOTHING;
        Object v_obs_b = NOTHING;
        Object v_pv = NOTHING;
        Object v_t = NOTHING;
        Object v_var_sum = NOTHING;
        Object v_why = NOTHING;
        v_why = StatsSurvival.helperSurvCheck(v_times_a, v_events_a);
        if (truth(7913009, unequal(7913016, v_why, ""))) {
            return record("ok", false, "message", plus(7914062, "logrank group A: ", v_why));
        }
        v_why = StatsSurvival.helperSurvCheck(v_times_b, v_events_b);
        if (truth(7917009, unequal(7917016, v_why, ""))) {
            return record("ok", false, "message", plus(7918062, "logrank group B: ", v_why));
        }
        v_all_t = sort(7924017, unique(7924022, concat(7924029, StatsSurvival.helperEventTimes(v_times_a, v_events_a), StatsSurvival.helperEventTimes(v_times_b, v_events_b))));
        v_obs_a = num(0L);
        v_exp_a = num(0L);
        v_var_sum = num(0L);
        v_obs_b = num(0L);
        for (Object item_7932009 : iterable(7932009, v_all_t)) {
            v_t = item_7932009;
            v_na = num(0L);
            v_da = num(0L);
            v_i = num(0L);
            while (truth(7936013, less(7936021, v_i, len(7936023, v_times_a)))) {
                if (truth(7937017, atLeast(7937031, get(7937027, v_times_a, v_i), v_t))) {
                    v_na = plus(7938029, v_na, num(1L));
                }
                if (truth(7940017, (switch (logic(7940035, equal(7940031, get(7940027, v_times_a, v_i), v_t))) { case 0 -> false; case 1 -> logicalValue(7940035, StatsSurvival.helperIsEvent(get(7940057, v_events_a, v_i))); default -> unknownLogical(7940035, StatsSurvival.helperIsEvent(get(7940057, v_events_a, v_i)), false); }))) {
                    v_da = plus(7941029, v_da, num(1L));
                }
                v_i = plus(7943023, v_i, num(1L));
            }
            v_nb = num(0L);
            v_db = num(0L);
            v_i = num(0L);
            while (truth(7948013, less(7948021, v_i, len(7948023, v_times_b)))) {
                if (truth(7949017, atLeast(7949031, get(7949027, v_times_b, v_i), v_t))) {
                    v_nb = plus(7950029, v_nb, num(1L));
                }
                if (truth(7952017, (switch (logic(7952035, equal(7952031, get(7952027, v_times_b, v_i), v_t))) { case 0 -> false; case 1 -> logicalValue(7952035, StatsSurvival.helperIsEvent(get(7952057, v_events_b, v_i))); default -> unknownLogical(7952035, StatsSurvival.helperIsEvent(get(7952057, v_events_b, v_i)), false); }))) {
                    v_db = plus(7953029, v_db, num(1L));
                }
                v_i = plus(7955023, v_i, num(1L));
            }
            v_nt = plus(7958021, v_na, v_nb);
            v_dt = plus(7959021, v_da, v_db);
            if (truth(7960013, (switch (logic(7960023, greater(7960019, v_nt, num(1L)))) { case 0 -> false; case 1 -> logicalValue(7960023, greater(7960030, v_dt, num(0L))); default -> unknownLogical(7960023, greater(7960030, v_dt, num(0L)), false); }))) {
                v_obs_a = plus(7961031, v_obs_a, v_da);
                v_obs_b = plus(7962031, v_obs_b, v_db);
                v_exp_a = plus(7963031, v_exp_a, divide(7963041, times(7963036, v_na, v_dt), v_nt));
                v_var_sum = plus(7964035, v_var_sum, divide(7964064, times(7964051, times(7964046, times(7964041, v_na, v_nb), v_dt), minus(7964057, v_nt, v_dt)), times(7964075, times(7964070, v_nt, v_nt), minus(7964081, v_nt, num(1L)))));
            }
        }
        if (truth(7968009, atMost(7968020, v_var_sum, num(0L)))) {
            return record("ok", false, "message", "logrank: no comparable event times in the two groups");
        }
        v_chi = divide(7972049, times(7972031, minus(7972022, v_obs_a, v_exp_a), minus(7972040, v_obs_a, v_exp_a)), v_var_sum);
        v_pv = minus(7973016, num(1L), StatsSemantics.distChi2Cdf(v_chi, num(1L)));
        return record("ok", true, "chi_squared", v_chi, "df", num(1L), "p", v_pv, "observed_a", v_obs_a, "expected_a", v_exp_a, "observed_b", v_obs_b, "expected_b", minus(7976063, plus(7976055, v_obs_a, v_obs_b), v_exp_a), "variance", v_var_sum, "message", "");
    }

    static Object helperCoxNegll(Object v_params, Object v_ctx) {
        Object v_d = NOTHING;
        Object v_dsum = NOTHING;
        Object v_ei = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_lp = NOTHING;
        Object v_rsum = NOTHING;
        Object v_t = NOTHING;
        Object v_total = NOTHING;
        v_total = num(0L);
        v_ei = num(0L);
        while (truth(8012009, less(8012018, v_ei, len(8012020, get(8012027, v_ctx, "etimes"))))) {
            v_t = get(8013027, get(8013020, v_ctx, "etimes"), v_ei);
            v_dsum = num(0L);
            v_d = num(0L);
            v_rsum = num(0L);
            v_i = num(0L);
            while (truth(8020013, less(8020021, v_i, len(8020023, get(8020030, v_ctx, "times"))))) {
                v_lp = num(0L);
                v_k = num(0L);
                while (truth(8023017, less(8023025, v_k, len(8023027, v_params)))) {
                    v_lp = plus(8024029, v_lp, times(8024041, get(8024037, v_params, v_k), get(8024056, get(8024053, get(8024046, v_ctx, "covars"), v_k), v_i)));
                    v_k = plus(8025027, v_k, num(1L));
                }
                if (truth(8027017, atLeast(8027033, get(8027029, get(8027023, v_ctx, "times"), v_i), v_t))) {
                    v_rsum = plus(8028033, v_rsum, exp(8028035, v_lp));
                }
                if (truth(8030017, (switch (logic(8030037, equal(8030033, get(8030029, get(8030023, v_ctx, "times"), v_i), v_t))) { case 0 -> false; case 1 -> logicalValue(8030037, get(8030051, get(8030044, v_ctx, "events"), v_i)); default -> unknownLogical(8030037, get(8030051, get(8030044, v_ctx, "events"), v_i), false); }))) {
                    v_dsum = plus(8031033, v_dsum, v_lp);
                    v_d = plus(8032027, v_d, num(1L));
                }
                v_i = plus(8034023, v_i, num(1L));
            }
            if (truth(8036013, greater(8036021, v_rsum, num(0L)))) {
                v_total = minus(8037038, plus(8037031, v_total, v_dsum), times(8037042, v_d, log(8037044, v_rsum)));
            }
            v_ei = plus(8039021, v_ei, num(1L));
        }
        return minus(8041018, num(0L), v_total);
    }

    static Object coxPh(Object v_times, Object v_events, Object v_covars) {
        Object v_beta = NOTHING;
        Object v_c = NOTHING;
        Object v_cols = NOTHING;
        Object v_ctx = NOTHING;
        Object v_dn = NOTHING;
        Object v_e = NOTHING;
        Object v_ets = NOTHING;
        Object v_f = NOTHING;
        Object v_f0 = NOTHING;
        Object v_fd = NOTHING;
        Object v_flags = NOTHING;
        Object v_fu = NOTHING;
        Object v_h = NOTHING;
        Object v_hi = NOTHING;
        Object v_his = NOTHING;
        Object v_hrs = NOTHING;
        Object v_i = NOTHING;
        Object v_info = NOTHING;
        Object v_init = NOTHING;
        Object v_lo = NOTHING;
        Object v_los = NOTHING;
        Object v_n_ev = NOTHING;
        Object v_ps = NOTHING;
        Object v_pv = NOTHING;
        Object v_res = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_up = NOTHING;
        Object v_why = NOTHING;
        Object v_z = NOTHING;
        Object v_zs = NOTHING;
        v_why = StatsSurvival.helperSurvCheck(v_times, v_events);
        if (truth(8048009, unequal(8048016, v_why, ""))) {
            return record("ok", false, "message", plus(8049053, "cox_ph: ", v_why));
        }
        v_cols = v_covars;
        if (truth(8053009, greater(8053024, len(8053012, v_covars), num(0L)))) {
            if (truth(8054013, not(8054016, isArray(8054020, get(8054035, v_covars, num(0L)))))) {
                v_cols = array(v_covars);
            }
        }
        if (truth(8058009, equal(8058022, len(8058012, v_cols), num(0L)))) {
            return record("ok", false, "message", "cox_ph: no covariates");
        }
        for (Object item_8061009 : iterable(8061009, v_cols)) {
            v_c = item_8061009;
            if (truth(8062013, unequal(8062023, len(8062016, v_c), len(8062026, v_times)))) {
                return record("ok", false, "message", plus(8063138, plus(8063117, plus(8063090, plus(8063073, "cox_ph: a covariate has ", string(8063075, len(8063082, v_c))), " values but there are "), string(8063119, len(8063126, v_times))), " subjects"));
            }
        }
        v_flags = array();
        for (Object item_8068009 : iterable(8068009, v_events)) {
            v_e = item_8068009;
            v_flags = append(8069013, v_flags, StatsSurvival.helperIsEvent(v_e));
        }
        v_ets = StatsSurvival.helperEventTimes(v_times, v_events);
        if (truth(8072009, equal(8072021, len(8072012, v_ets), num(0L)))) {
            return record("ok", false, "message", "cox_ph: no events; a partial likelihood needs at least one failure");
        }
        v_ctx = record("times", v_times, "events", v_flags, "etimes", v_ets, "covars", v_cols);
        v_init = array();
        v_i = num(0L);
        while (truth(8079009, less(8079017, v_i, len(8079019, v_cols)))) {
            v_init = append(8080013, v_init, num(0L));
            v_i = plus(8081019, v_i, num(1L));
        }
        v_res = StatsOptimization.optimize(FN__cox_negll, v_init, record("max_iter", num(20000L), "tol", pow(8084066, num(10L), num(-12L))), v_ctx);
        if (truth(8085009, isUnknown(8085012, v_res))) {
            return record("ok", false, "message", "cox_ph: the optimiser failed");
        }
        v_beta = get(8088019, v_res, "params");
        v_ses = array();
        v_hrs = array();
        v_zs = array();
        v_ps = array();
        v_los = array();
        v_his = array();
        v_i = num(0L);
        while (truth(8101009, less(8101017, v_i, len(8101019, v_beta)))) {
            v_h = number("0.0001");
            v_up = v_beta;
            v_dn = v_beta;
            v_up = set(8105013, v_up, plus(8105029, get(8105025, v_beta, v_i), v_h), v_i);
            v_dn = set(8106013, v_dn, minus(8106029, get(8106025, v_beta, v_i), v_h), v_i);
            v_f0 = StatsSurvival.helperCoxNegll(v_beta, v_ctx);
            v_fu = StatsSurvival.helperCoxNegll(v_up, v_ctx);
            v_fd = StatsSurvival.helperCoxNegll(v_dn, v_ctx);
            v_info = divide(8112039, plus(8112033, minus(8112024, v_fu, times(8112028, num(2L), v_f0)), v_fd), times(8112044, v_h, v_h));
            v_se = UNKNOWN;
            v_z = UNKNOWN;
            v_pv = UNKNOWN;
            v_lo = UNKNOWN;
            v_hi = UNKNOWN;
            if (truth(8118013, greater(8118021, v_info, num(0L)))) {
                v_se = sqrt(8119022, divide(8119029, num(1L), v_info));
                v_z = divide(8120029, get(8120025, v_beta, v_i), v_se);
                v_pv = times(8121024, num(2L), minus(8121029, num(1L), StatsSemantics.distNormalCdf(abs(8121042, v_z), num(0L), num(1L))));
                v_lo = exp(8122022, minus(8122034, get(8122030, v_beta, v_i), times(8122054, number("1.959963984540054"), v_se)));
                v_hi = exp(8123022, plus(8123034, get(8123030, v_beta, v_i), times(8123054, number("1.959963984540054"), v_se)));
            }
            v_ses = append(8125013, v_ses, v_se);
            v_zs = append(8126013, v_zs, v_z);
            v_ps = append(8127013, v_ps, v_pv);
            v_los = append(8128013, v_los, v_lo);
            v_his = append(8129013, v_his, v_hi);
            v_hrs = append(8130013, v_hrs, exp(8130025, get(8130033, v_beta, v_i)));
            v_i = plus(8131019, v_i, num(1L));
        }
        v_n_ev = num(0L);
        for (Object item_8135009 : iterable(8135009, v_flags)) {
            v_f = item_8135009;
            if (truth(8136013, v_f)) {
                v_n_ev = plus(8137029, v_n_ev, num(1L));
            }
        }
        return record("ok", true, "coefficients", v_beta, "hazard_ratios", v_hrs, "std_errors", v_ses, "z_values", v_zs, "p_values", v_ps, "ci_low", v_los, "ci_high", v_his, "log_likelihood", minus(8144036, num(0L), get(8144041, v_res, "value")), "n", len(8144052, v_times), "n_events", v_n_ev, "converged", get(8145032, v_res, "converged"), "iterations", get(8145059, v_res, "iterations"), "ties", "breslow", "message", "");
    }

    static Object hrPer(Object v_fit, Object v_index, Object v_delta) {
        if (truth(8154009, not(8154012, get(8154019, v_fit, "ok")))) {
            return UNKNOWN;
        }
        if (truth(8157009, (switch (logic(8157022, less(8157018, v_index, num(0L)))) { case 1 -> true; case 0 -> logicalValue(8157022, atLeast(8157031, v_index, len(8157034, get(8157041, v_fit, "coefficients")))); default -> unknownLogical(8157022, atLeast(8157031, v_index, len(8157034, get(8157041, v_fit, "coefficients"))), true); }))) {
            return UNKNOWN;
        }
        return exp(8160016, times(8160044, get(8160036, get(8160023, v_fit, "coefficients"), v_index), v_delta));
    }

    static Object helperCorrMatrix(Object v_cols) {
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_m = NOTHING;
        Object v_row = NOTHING;
        v_k = len(8194013, v_cols);
        v_m = array();
        v_i = num(0L);
        while (truth(8197009, less(8197017, v_i, v_k))) {
            v_row = array();
            v_j = num(0L);
            while (truth(8200013, less(8200021, v_j, v_k))) {
                if (truth(8201017, equal(8201022, v_i, v_j))) {
                    v_row = append(8202021, v_row, num(1L));
                } else {
                    v_row = append(8204021, v_row, correlation(8204033, get(8204049, v_cols, v_i), get(8204058, v_cols, v_j)));
                }
                v_j = plus(8206023, v_j, num(1L));
            }
            v_m = append(8208013, v_m, v_row);
            v_i = plus(8209019, v_i, num(1L));
        }
        return v_m;
    }

}
