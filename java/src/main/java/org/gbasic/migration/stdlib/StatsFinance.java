package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsFinance {
    private StatsFinance() {}

    static Object simpleReturns(Object v_prices) {
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        v_n = len(6971013, v_prices);
        if (truth(6972009, less(6972014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_out = array();
        v_i = num(1L);
        while (truth(6977009, less(6977017, v_i, v_n))) {
            if (truth(6978013, equal(6978030, get(6978022, v_prices, minus(6978025, v_i, num(1L))), num(0L)))) {
                return UNKNOWN;
            }
            v_out = append(6981013, v_out, minus(6981051, divide(6981035, get(6981031, v_prices, v_i), get(6981043, v_prices, minus(6981046, v_i, num(1L)))), num(1L)));
            v_i = plus(6982019, v_i, num(1L));
        }
        return v_out;
    }

    static Object logReturns(Object v_prices) {
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        v_n = len(6989013, v_prices);
        if (truth(6990009, less(6990014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_out = array();
        v_i = num(1L);
        while (truth(6995009, less(6995017, v_i, v_n))) {
            if (truth(6996013, atMost(6996030, get(6996022, v_prices, minus(6996025, v_i, num(1L))), num(0L)))) {
                return UNKNOWN;
            }
            if (truth(6999013, atMost(6999026, get(6999022, v_prices, v_i), num(0L)))) {
                return UNKNOWN;
            }
            v_out = append(7002013, v_out, log(7002025, divide(7002039, get(7002035, v_prices, v_i), get(7002047, v_prices, minus(7002050, v_i, num(1L))))));
            v_i = plus(7003019, v_i, num(1L));
        }
        return v_out;
    }

    static Object cumulativeReturn(Object v_rets) {
        Object v_acc = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        v_n = len(7011013, v_rets);
        if (truth(7012009, less(7012014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        v_acc = num(1L);
        v_i = num(0L);
        while (truth(7017009, less(7017017, v_i, v_n))) {
            v_acc = times(7018023, v_acc, plus(7018028, num(1L), get(7018034, v_rets, v_i)));
            v_i = plus(7019019, v_i, num(1L));
        }
        return minus(7021020, v_acc, num(1L));
    }

    static Object sharpeRatio(Object v_rets, Object v_rf, Object v_periods) {
        Object v_ex = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_sd = NOTHING;
        v_n = len(7028013, v_rets);
        if (truth(7029009, less(7029014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_ex = array();
        v_i = num(0L);
        while (truth(7034009, less(7034017, v_i, v_n))) {
            v_ex = append(7035013, v_ex, minus(7035032, get(7035028, v_rets, v_i), v_rf));
            v_i = plus(7036019, v_i, num(1L));
        }
        v_sd = stdev(7038014, v_ex);
        if (truth(7039009, atMost(7039015, v_sd, num(0L)))) {
            return UNKNOWN;
        }
        return times(7042030, divide(7042025, mean(7042016, v_ex), v_sd), sqrt(7042032, v_periods));
    }

    static Object sortinoRatio(Object v_rets, Object v_rf, Object v_periods) {
        Object v_dd = NOTHING;
        Object v_dsum = NOTHING;
        Object v_ex = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_tot = NOTHING;
        v_n = len(7049013, v_rets);
        if (truth(7050009, less(7050014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_tot = num(0L);
        v_dsum = num(0L);
        v_i = num(0L);
        while (truth(7056009, less(7056017, v_i, v_n))) {
            v_ex = minus(7057026, get(7057022, v_rets, v_i), v_rf);
            v_tot = plus(7058023, v_tot, v_ex);
            if (truth(7059013, less(7059019, v_ex, num(0L)))) {
                v_dsum = plus(7060029, v_dsum, times(7060034, v_ex, v_ex));
            }
            v_i = plus(7062019, v_i, num(1L));
        }
        v_dd = sqrt(7064014, divide(7064024, v_dsum, v_n));
        if (truth(7065009, atMost(7065015, v_dd, num(0L)))) {
            return UNKNOWN;
        }
        return times(7068031, divide(7068026, divide(7068021, v_tot, v_n), v_dd), sqrt(7068033, v_periods));
    }

    static Object maxDrawdown(Object v_prices) {
        Object v_dd = NOTHING;
        Object v_ddpeak = NOTHING;
        Object v_ddtrough = NOTHING;
        Object v_i = NOTHING;
        Object v_maxdd = NOTHING;
        Object v_n = NOTHING;
        Object v_peak = NOTHING;
        Object v_peaki = NOTHING;
        v_n = len(7075013, v_prices);
        if (truth(7076009, less(7076014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        v_peak = get(7079022, v_prices, num(0L));
        v_peaki = num(0L);
        v_maxdd = num(0L);
        v_ddpeak = num(0L);
        v_ddtrough = num(0L);
        v_i = num(0L);
        while (truth(7085009, less(7085017, v_i, v_n))) {
            if (truth(7086013, greater(7086026, get(7086022, v_prices, v_i), v_peak))) {
                v_peak = get(7087030, v_prices, v_i);
                v_peaki = v_i;
            }
            if (truth(7090013, unequal(7090021, v_peak, num(0L)))) {
                v_dd = divide(7091041, minus(7091033, get(7091029, v_prices, v_i), v_peak), v_peak);
                if (truth(7092017, less(7092023, v_dd, v_maxdd))) {
                    v_maxdd = v_dd;
                    v_ddpeak = v_peaki;
                    v_ddtrough = v_i;
                }
            }
            v_i = plus(7098019, v_i, num(1L));
        }
        return record("max_drawdown", v_maxdd, "peak", v_ddpeak, "trough", v_ddtrough);
    }

    static Object valueAtRisk(Object v_rets, Object v_alpha, Object v_method) {
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        Object v_z = NOTHING;
        v_n = len(7107013, v_rets);
        if (truth(7108009, less(7108014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(7111009, atMost(7111018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(7114009, atLeast(7114018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(7117009, equal(7117019, v_method, "normal"))) {
            v_z = StatsDistributions.helperInvNormStd(v_alpha);
            return minus(7119022, num(0L), plus(7119036, mean(7119025, v_rets), times(7119040, v_z, stdev(7119042, v_rets))));
        }
        v_s = v_rets;
        v_s = sort(7122013, v_s);
        return minus(7123018, num(0L), quantile(7123020, v_s, v_alpha));
    }

    static Object cvar(Object v_rets, Object v_alpha) {
        Object v_cnt = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        Object v_thr = NOTHING;
        Object v_tot = NOTHING;
        v_n = len(7130013, v_rets);
        if (truth(7131009, less(7131014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(7134009, atMost(7134018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(7137009, atLeast(7137018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        v_s = v_rets;
        v_s = sort(7141013, v_s);
        v_thr = quantile(7142015, v_s, v_alpha);
        v_tot = num(0L);
        v_cnt = num(0L);
        v_i = num(0L);
        while (truth(7146009, less(7146017, v_i, v_n))) {
            if (truth(7147013, atMost(7147021, get(7147017, v_s, v_i), v_thr))) {
                v_tot = plus(7148027, v_tot, get(7148030, v_s, v_i));
                v_cnt = plus(7149027, v_cnt, num(1L));
            }
            v_i = plus(7151019, v_i, num(1L));
        }
        if (truth(7153009, equal(7153016, v_cnt, num(0L)))) {
            return UNKNOWN;
        }
        return minus(7156018, num(0L), divide(7156024, v_tot, v_cnt));
    }

    static Object capm(Object v_asset, Object v_market, Object v_rf) {
        Object v_ea = NOTHING;
        Object v_em = NOTHING;
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        v_n = len(7163013, v_asset);
        if (truth(7164009, unequal(7164014, v_n, len(7164017, v_market)))) {
            return UNKNOWN;
        }
        if (truth(7167009, less(7167014, v_n, num(3L)))) {
            return UNKNOWN;
        }
        v_ea = array();
        v_em = array();
        v_i = num(0L);
        while (truth(7173009, less(7173017, v_i, v_n))) {
            v_ea = append(7174013, v_ea, minus(7174033, get(7174029, v_asset, v_i), v_rf));
            v_em = append(7175013, v_em, minus(7175034, get(7175030, v_market, v_i), v_rf));
            v_i = plus(7176019, v_i, num(1L));
        }
        v_fit = StatsInference.ols(v_ea, array(v_em));
        if (truth(7179009, isUnknown(7179012, v_fit))) {
            return UNKNOWN;
        }
        return record("alpha", get(7182041, get(7182028, v_fit, "coefficients"), num(0L)), "beta", get(7182068, get(7182055, v_fit, "coefficients"), num(1L)), "alpha_se", get(7182097, get(7182086, v_fit, "std_errors"), num(0L)), "beta_se", get(7182125, get(7182114, v_fit, "std_errors"), num(1L)), "alpha_t", get(7182151, get(7182142, v_fit, "t_values"), num(0L)), "beta_t", get(7182176, get(7182167, v_fit, "t_values"), num(1L)), "alpha_p", get(7182202, get(7182193, v_fit, "p_values"), num(0L)), "beta_p", get(7182227, get(7182218, v_fit, "p_values"), num(1L)), "r_squared", get(7182246, v_fit, "r_squared"), "n", v_n);
    }

    static Object eventWindow(Object v_dates, Object v_event_date, Object v_pre, Object v_post) {
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_last_ix = NOTHING;
        Object v_n = NOTHING;
        Object v_shifted = NOTHING;
        Object v_start = NOTHING;
        v_n = len(7235013, v_dates);
        if (truth(7236009, equal(7236014, v_n, num(0L)))) {
            return record("ok", false, "message", "event_window: no dates");
        }
        if (truth(7239009, (switch (logic(7239020, less(7239016, v_pre, num(0L)))) { case 1 -> true; case 0 -> logicalValue(7239020, less(7239028, v_post, num(0L))); default -> unknownLogical(7239020, less(7239028, v_post, num(0L)), true); }))) {
            return record("ok", false, "message", "event_window: pre and post must be >= 0");
        }
        v_idx = UNKNOWN;
        v_i = num(0L);
        while (truth(7248009, less(7248017, v_i, v_n))) {
            if (truth(7249013, atLeast(7249025, get(7249021, v_dates, v_i), v_event_date))) {
                v_idx = v_i;
                v_i = v_n;
            }
            v_i = plus(7253019, v_i, num(1L));
        }
        if (truth(7255009, isUnknown(7255012, v_idx))) {
            return record("ok", false, "message", "event_window: the event is after the last date in the series");
        }
        v_shifted = unequal(7259030, get(7259024, v_dates, v_idx), v_event_date);
        v_start = minus(7260021, v_idx, v_pre);
        v_last_ix = plus(7261023, v_idx, v_post);
        if (truth(7262009, less(7262018, v_start, num(0L)))) {
            return record("ok", false, "message", plus(7263106, plus(7263092, "event_window: the series starts too late for a ", string(7263094, v_pre)), "-day pre-window"));
        }
        if (truth(7265009, greater(7265020, v_last_ix, minus(7265024, v_n, num(1L))))) {
            return record("ok", false, "message", plus(7266106, plus(7266091, "event_window: the series ends too early for a ", string(7266093, v_post)), "-day post-window"));
        }
        return record("ok", true, "index", v_idx, "actual", get(7268053, v_dates, v_idx), "shifted", v_shifted, "start", v_start, "last_ix", v_last_ix, "message", "");
    }

    static Object abnormalReturns(Object v_asset_r, Object v_market_r, Object v_spec) {
        Object v_a = NOTHING;
        Object v_alpha = NOTHING;
        Object v_ar = NOTHING;
        Object v_beta = NOTHING;
        Object v_car = NOTHING;
        Object v_est = NOTHING;
        Object v_est_start = NOTHING;
        Object v_est_stop = NOTHING;
        Object v_evt = NOTHING;
        Object v_evt_start = NOTHING;
        Object v_evt_stop = NOTHING;
        Object v_ex = NOTHING;
        Object v_ey = NOTHING;
        Object v_fit = NOTHING;
        Object v_gap = NOTHING;
        Object v_i = NOTHING;
        Object v_model = NOTHING;
        Object v_n = NOTHING;
        Object v_post = NOTHING;
        Object v_pre = NOTHING;
        Object v_resid = NOTHING;
        Object v_sigma = NOTHING;
        Object v_t = NOTHING;
        v_n = len(7278013, v_asset_r);
        if (truth(7279009, unequal(7279014, v_n, len(7279017, v_market_r)))) {
            return record("ok", false, "message", "abnormal_returns: asset and market series differ in length");
        }
        v_evt = get(7283019, v_spec, "event");
        v_pre = num(0L);
        if (truth(7285009, has(7285012, v_spec, "pre"))) {
            v_pre = get(7286023, v_spec, "pre");
        }
        v_post = num(0L);
        if (truth(7289009, has(7289012, v_spec, "post"))) {
            v_post = get(7290024, v_spec, "post");
        }
        v_gap = num(0L);
        if (truth(7293009, has(7293012, v_spec, "gap"))) {
            v_gap = get(7294023, v_spec, "gap");
        }
        v_est = num(120L);
        if (truth(7297009, has(7297012, v_spec, "estimation"))) {
            v_est = get(7298023, v_spec, "estimation");
        }
        v_model = "market";
        if (truth(7301009, has(7301012, v_spec, "model"))) {
            v_model = get(7302025, v_spec, "model");
        }
        v_evt_start = minus(7305025, v_evt, v_pre);
        v_evt_stop = plus(7306024, v_evt, v_post);
        if (truth(7307009, (switch (logic(7307026, less(7307022, v_evt_start, num(0L)))) { case 1 -> true; case 0 -> logicalValue(7307026, greater(7307038, v_evt_stop, minus(7307042, v_n, num(1L)))); default -> unknownLogical(7307026, greater(7307038, v_evt_stop, minus(7307042, v_n, num(1L))), true); }))) {
            return record("ok", false, "message", "abnormal_returns: the event window falls outside the series");
        }
        v_est_stop = minus(7311036, minus(7311030, v_evt_start, v_gap), num(1L));
        v_est_start = plus(7312036, minus(7312030, v_est_stop, v_est), num(1L));
        if (truth(7313009, less(7313022, v_est_start, num(0L)))) {
            return record("ok", false, "message", plus(7314154, plus(7314140, plus(7314091, plus(7314068, "abnormal_returns: only ", string(7314070, plus(7314086, v_est_stop, num(1L)))), " observations before the event window, need "), string(7314142, v_est)), " for estimation"));
        }
        if (truth(7320009, (switch (logic(7320029, equal(7320018, v_model, "market"))) { case 0 -> false; case 1 -> logicalValue(7320029, less(7320037, v_est, num(30L))); default -> unknownLogical(7320029, less(7320037, v_est, num(30L)), false); }))) {
            return record("ok", false, "message", plus(7321101, plus(7321087, "abnormal_returns: an estimation window of ", string(7321089, v_est)), " is too short to fit a market model (30 minimum)"));
        }
        v_ey = array();
        v_ex = array();
        v_i = v_est_start;
        while (truth(7328009, atMost(7328017, v_i, v_est_stop))) {
            v_ey = append(7329013, v_ey, get(7329031, v_asset_r, v_i));
            v_ex = append(7330013, v_ex, get(7330032, v_market_r, v_i));
            v_i = plus(7331019, v_i, num(1L));
        }
        v_alpha = num(0L);
        v_beta = num(1L);
        if (truth(7336009, equal(7336018, v_model, "market"))) {
            v_fit = StatsInference.ols(v_ey, v_ex);
            if (truth(7338013, isUnknown(7338016, v_fit))) {
                return record("ok", false, "message", "abnormal_returns: the market model did not fit");
            }
            v_alpha = get(7341037, get(7341024, v_fit, "coefficients"), num(0L));
            v_beta = get(7342036, get(7342023, v_fit, "coefficients"), num(1L));
        } else {
            if (truth(7344013, equal(7344022, v_model, "mean"))) {
                v_alpha = mean(7345025, v_ey);
                v_beta = num(0L);
            } else {
                if (truth(7348017, equal(7348026, v_model, "market_adjusted"))) {
                    v_alpha = num(0L);
                    v_beta = num(1L);
                } else {
                    return record("ok", false, "message", plus(7352102, plus(7352086, "abnormal_returns: unknown model '", string(7352088, v_model)), "' (market, market_adjusted, mean)"));
                }
            }
        }
        v_resid = array();
        v_i = num(0L);
        while (truth(7362009, less(7362017, v_i, len(7362019, v_ey)))) {
            v_resid = append(7363013, v_resid, minus(7363033, get(7363029, v_ey, v_i), plus(7363042, v_alpha, times(7363049, v_beta, get(7363053, v_ex, v_i)))));
            v_i = plus(7364019, v_i, num(1L));
        }
        v_sigma = stdev(7366017, v_resid);
        v_ar = array();
        v_i = v_evt_start;
        while (truth(7370009, atMost(7370017, v_i, v_evt_stop))) {
            v_ar = append(7371013, v_ar, minus(7371035, get(7371031, v_asset_r, v_i), plus(7371044, v_alpha, times(7371051, v_beta, get(7371061, v_market_r, v_i)))));
            v_i = plus(7372019, v_i, num(1L));
        }
        v_car = num(0L);
        for (Object item_7376009 : iterable(7376009, v_ar)) {
            v_a = item_7376009;
            v_car = plus(7377023, v_car, v_a);
        }
        v_t = UNKNOWN;
        if (truth(7381009, greater(7381018, v_sigma, num(0L)))) {
            v_t = divide(7382021, v_car, times(7382030, v_sigma, sqrt(7382032, len(7382037, v_ar))));
        }
        return record("ok", true, "ar", v_ar, "car", v_car, "alpha", v_alpha, "beta", v_beta, "sigma", v_sigma, "t", v_t, "window", len(7386046, v_ar), "model", v_model, "estimation", len(7387030, v_ey), "est_from", v_est_start, "est_to", v_est_stop, "evt_from", v_evt_start, "evt_to", v_evt_stop, "event", v_evt, "message", "");
    }

    static Object eventStudy(Object v_studies) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_caar = NOTHING;
        Object v_cars = NOTHING;
        Object v_contaminated = NOTHING;
        Object v_k = NOTHING;
        Object v_note = NOTHING;
        Object v_oi = NOTHING;
        Object v_oj = NOTHING;
        Object v_p = NOTHING;
        Object v_sd = NOTHING;
        Object v_st = NOTHING;
        Object v_t = NOTHING;
        Object v_width = NOTHING;
        if (truth(7393009, not(7393012, isArray(7393016, v_studies)))) {
            return record("ok", false, "message", "event_study expects an array of abnormal_returns results");
        }
        v_cars = array();
        v_width = UNKNOWN;
        for (Object item_7398009 : iterable(7398009, v_studies)) {
            v_st = item_7398009;
            if (truth(7399013, isRecord(7399016, v_st))) {
                if (truth(7400017, get(7400022, v_st, "ok"))) {
                    if (truth(7401021, isUnknown(7401024, v_width))) {
                        v_width = get(7402035, v_st, "window");
                    }
                    if (truth(7406021, unequal(7406034, get(7406026, v_st, "window"), v_width))) {
                        return record("ok", false, "message", plus(7407138, plus(7407118, plus(7407108, plus(7407092, "event_study: event windows differ (", string(7407094, v_width)), " and "), string(7407120, get(7407129, v_st, "window"))), "); a CAAR over unequal windows has no meaning"));
                    }
                    v_cars = append(7409021, v_cars, get(7409036, v_st, "car"));
                }
            }
        }
        v_k = len(7414013, v_cars);
        if (truth(7415009, less(7415014, v_k, num(2L)))) {
            return record("ok", false, "message", plus(7416098, "event_study: needs at least 2 successful events, got ", string(7416100, v_k)));
        }
        v_contaminated = num(0L);
        v_oi = num(0L);
        while (truth(7432009, less(7432018, v_oi, len(7432020, v_studies)))) {
            v_a = get(7433024, v_studies, v_oi);
            if (truth(7434013, isRecord(7434016, v_a))) {
                if (truth(7435017, get(7435021, v_a, "ok"))) {
                    v_oj = num(0L);
                    while (truth(7437021, less(7437030, v_oj, len(7437032, v_studies)))) {
                        v_b = get(7438036, v_studies, v_oj);
                        if (truth(7439025, (switch (logic(7439037, unequal(7439031, v_oj, v_oi))) { case 0 -> false; case 1 -> logicalValue(7439037, isRecord(7439041, v_b)); default -> unknownLogical(7439037, isRecord(7439041, v_b), false); }))) {
                            if (truth(7440029, get(7440033, v_b, "ok"))) {
                                if (truth(7441033, (switch (logic(7441058, atLeast(7441044, get(7441037, v_b, "event"), get(7441048, v_a, "est_from")))) { case 0 -> false; case 1 -> logicalValue(7441058, atMost(7441070, get(7441063, v_b, "event"), get(7441074, v_a, "est_to"))); default -> unknownLogical(7441058, atMost(7441070, get(7441063, v_b, "event"), get(7441074, v_a, "est_to")), false); }))) {
                                    v_contaminated = plus(7442065, v_contaminated, num(1L));
                                    v_oj = len(7443042, v_studies);
                                }
                            }
                        }
                        v_oj = plus(7447033, v_oj, num(1L));
                    }
                }
            }
            v_oi = plus(7451021, v_oi, num(1L));
        }
        v_caar = mean(7454016, v_cars);
        v_sd = stdev(7455014, v_cars);
        v_t = UNKNOWN;
        v_p = UNKNOWN;
        if (truth(7458009, greater(7458015, v_sd, num(0L)))) {
            v_t = divide(7459022, v_caar, divide(7459028, v_sd, sqrt(7459030, v_k)));
            v_p = times(7460019, num(2L), minus(7460024, num(1L), StatsDistributions.tCdf(abs(7460032, v_t), minus(7460042, v_k, num(1L)))));
        }
        v_note = "";
        if (truth(7463009, greater(7463025, v_contaminated, num(0L)))) {
            v_note = plus(7464062, plus(7464050, plus(7464041, string(7464020, v_contaminated), " of "), string(7464052, v_k)), " events have another event inside their estimation window; their normal-return models are fitted on contaminated data");
        }
        return record("ok", true, "n", v_k, "caar", v_caar, "cars", v_cars, "sd", v_sd, "t", v_t, "p", v_p, "window", v_width, "df", minus(7467039, v_k, num(1L)), "contaminated", v_contaminated, "message", "", "note", v_note);
    }

    static Object smdVariance(Object v_d, Object v_n1, Object v_n2) {
        if (truth(7497009, (switch (logic(7497019, less(7497015, v_n1, num(1L)))) { case 1 -> true; case 0 -> logicalValue(7497019, less(7497025, v_n2, num(1L))); default -> unknownLogical(7497019, less(7497025, v_n2, num(1L)), true); }))) {
            return UNKNOWN;
        }
        return plus(7500038, divide(7500026, plus(7500020, v_n1, v_n2), times(7500032, v_n1, v_n2)), divide(7500048, times(7500043, v_d, v_d), times(7500053, num(2L), plus(7500059, v_n1, v_n2))));
    }

    static Object metaAnalysis(Object v_studies, Object v_spec) {
        Object v_cc = NOTHING;
        Object v_df = NOTHING;
        Object v_dlt = NOTHING;
        Object v_e = NOTHING;
        Object v_est = NOTHING;
        Object v_fixed = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_isq = NOTHING;
        Object v_k = NOTHING;
        Object v_lo = NOTHING;
        Object v_model = NOTHING;
        Object v_out_est = NOTHING;
        Object v_out_hi = NOTHING;
        Object v_out_lo = NOTHING;
        Object v_pv = NOTHING;
        Object v_q = NOTHING;
        Object v_qp = NOTHING;
        Object v_rw = NOTHING;
        Object v_rwy = NOTHING;
        Object v_scale = NOTHING;
        Object v_se = NOTHING;
        Object v_st = NOTHING;
        Object v_sw = NOTHING;
        Object v_sw2 = NOTHING;
        Object v_swy = NOTHING;
        Object v_tau2 = NOTHING;
        Object v_v = NOTHING;
        Object v_vs = NOTHING;
        Object v_w = NOTHING;
        Object v_weights = NOTHING;
        Object v_ys = NOTHING;
        Object v_z = NOTHING;
        Object v_zstat = NOTHING;
        if (truth(7511009, not(7511012, isArray(7511016, v_studies)))) {
            return record("ok", false, "message", "meta_analysis expects an array of study records");
        }
        v_model = "random";
        if (truth(7515009, has(7515012, v_spec, "model"))) {
            v_model = get(7516025, v_spec, "model");
        }
        if (truth(7518009, (switch (logic(7518029, unequal(7518018, v_model, "fixed"))) { case 0 -> false; case 1 -> logicalValue(7518029, unequal(7518039, v_model, "random")); default -> unknownLogical(7518029, unequal(7518039, v_model, "random"), false); }))) {
            return record("ok", false, "message", plus(7519091, plus(7519075, "meta_analysis: unknown model '", string(7519077, v_model)), "' (fixed, random)"));
        }
        v_scale = "identity";
        if (truth(7522009, has(7522012, v_spec, "scale"))) {
            v_scale = get(7523025, v_spec, "scale");
        }
        if (truth(7525009, (switch (logic(7525032, unequal(7525018, v_scale, "identity"))) { case 0 -> false; case 1 -> logicalValue(7525032, unequal(7525042, v_scale, "ratio")); default -> unknownLogical(7525032, unequal(7525042, v_scale, "ratio"), false); }))) {
            return record("ok", false, "message", plus(7526091, plus(7526075, "meta_analysis: unknown scale '", string(7526077, v_scale)), "' (identity, ratio)"));
        }
        v_ys = array();
        v_vs = array();
        v_idx = num(0L);
        for (Object item_7532009 : iterable(7532009, v_studies)) {
            v_st = item_7532009;
            if (truth(7533013, not(7533016, isRecord(7533020, v_st)))) {
                return record("ok", false, "message", plus(7534084, plus(7534070, "meta_analysis: study ", string(7534072, v_idx)), " is not a record"));
            }
            if (truth(7536013, not(7536016, has(7536020, v_st, "effect")))) {
                return record("ok", false, "message", plus(7537084, plus(7537070, "meta_analysis: study ", string(7537072, v_idx)), " has no effect"));
            }
            v_v = UNKNOWN;
            if (truth(7540013, has(7540016, v_st, "variance"))) {
                v_v = get(7541023, v_st, "variance");
            } else {
                if (truth(7543017, has(7543020, v_st, "se"))) {
                    v_v = times(7544031, get(7544027, v_st, "se"), get(7544035, v_st, "se"));
                }
            }
            if (truth(7547013, isUnknown(7547016, v_v))) {
                return record("ok", false, "message", plus(7548084, plus(7548070, "meta_analysis: study ", string(7548072, v_idx)), " has neither variance nor se"));
            }
            if (truth(7552013, atMost(7552018, v_v, num(0L)))) {
                return record("ok", false, "message", plus(7553120, plus(7553108, plus(7553084, plus(7553070, "meta_analysis: study ", string(7553072, v_idx)), " has a variance of "), string(7553110, v_v)), "; a non-positive variance is infinite weight"));
            }
            v_e = get(7555019, v_st, "effect");
            if (truth(7556013, equal(7556022, v_scale, "ratio"))) {
                if (truth(7557017, atMost(7557022, v_e, num(0L)))) {
                    return record("ok", false, "message", plus(7558128, plus(7558116, plus(7558088, plus(7558074, "meta_analysis: study ", string(7558076, v_idx)), " has a ratio effect of "), string(7558118, v_e)), "; a ratio must be positive to be pooled on the log scale"));
                }
                v_e = log(7560021, v_e);
            }
            v_ys = append(7562013, v_ys, v_e);
            v_vs = append(7563013, v_vs, v_v);
            v_idx = plus(7564023, v_idx, num(1L));
        }
        v_k = len(7567013, v_ys);
        if (truth(7568009, less(7568014, v_k, num(2L)))) {
            return record("ok", false, "message", plus(7569090, "meta_analysis: needs at least 2 studies, got ", string(7569092, v_k)));
        }
        v_sw = num(0L);
        v_swy = num(0L);
        v_sw2 = num(0L);
        v_i = num(0L);
        while (truth(7577009, less(7577017, v_i, v_k))) {
            v_w = divide(7578019, num(1L), get(7578023, v_vs, v_i));
            v_sw = plus(7579021, v_sw, v_w);
            v_swy = plus(7580023, v_swy, times(7580027, v_w, get(7580031, v_ys, v_i)));
            v_sw2 = plus(7581023, v_sw2, times(7581027, v_w, v_w));
            v_i = plus(7582019, v_i, num(1L));
        }
        v_fixed = divide(7584021, v_swy, v_sw);
        v_q = num(0L);
        v_i = num(0L);
        while (truth(7589009, less(7589017, v_i, v_k))) {
            v_w = divide(7590019, num(1L), get(7590023, v_vs, v_i));
            v_dlt = minus(7591025, get(7591021, v_ys, v_i), v_fixed);
            v_q = plus(7592019, v_q, times(7592029, times(7592023, v_w, v_dlt), v_dlt));
            v_i = plus(7593019, v_i, num(1L));
        }
        v_df = minus(7595016, v_k, num(1L));
        v_isq = num(0L);
        if (truth(7597009, (switch (logic(7597019, greater(7597014, v_q, v_df))) { case 0 -> false; case 1 -> logicalValue(7597019, greater(7597025, v_q, num(0L))); default -> unknownLogical(7597019, greater(7597025, v_q, num(0L)), false); }))) {
            v_isq = times(7598032, divide(7598028, minus(7598022, v_q, v_df), v_q), num(100L));
        }
        v_cc = minus(7600017, v_sw, divide(7600023, v_sw2, v_sw));
        v_tau2 = num(0L);
        if (truth(7602009, (switch (logic(7602019, greater(7602015, v_cc, num(0L)))) { case 0 -> false; case 1 -> logicalValue(7602019, greater(7602025, v_q, v_df)); default -> unknownLogical(7602019, greater(7602025, v_q, v_df), false); }))) {
            v_tau2 = divide(7603029, minus(7603023, v_q, v_df), v_cc);
        }
        if (truth(7607009, equal(7607018, v_model, "fixed"))) {
            v_est = v_fixed;
            v_se = sqrt(7609018, divide(7609025, num(1L), v_sw));
            v_weights = array();
            v_i = num(0L);
            while (truth(7612013, less(7612021, v_i, v_k))) {
                v_weights = append(7613017, v_weights, times(7613050, divide(7613045, divide(7613036, num(1L), get(7613040, v_vs, v_i)), v_sw), num(100L)));
                v_i = plus(7614023, v_i, num(1L));
            }
        } else {
            v_rw = num(0L);
            v_rwy = num(0L);
            v_i = num(0L);
            while (truth(7620013, less(7620021, v_i, v_k))) {
                v_w = divide(7621023, num(1L), plus(7621032, get(7621028, v_vs, v_i), v_tau2));
                v_rw = plus(7622025, v_rw, v_w);
                v_rwy = plus(7623027, v_rwy, times(7623031, v_w, get(7623035, v_ys, v_i)));
                v_i = plus(7624023, v_i, num(1L));
            }
            v_est = divide(7626023, v_rwy, v_rw);
            v_se = sqrt(7627018, divide(7627025, num(1L), v_rw));
            v_weights = array();
            v_i = num(0L);
            while (truth(7630013, less(7630021, v_i, v_k))) {
                v_weights = append(7631017, v_weights, times(7631059, divide(7631054, divide(7631036, num(1L), plus(7631045, get(7631041, v_vs, v_i), v_tau2)), v_rw), num(100L)));
                v_i = plus(7632023, v_i, num(1L));
            }
        }
        v_z = number("1.959963984540054");
        v_lo = minus(7637018, v_est, times(7637022, v_z, v_se));
        v_hi = plus(7638018, v_est, times(7638022, v_z, v_se));
        v_zstat = divide(7639021, v_est, v_se);
        v_pv = times(7640016, num(2L), minus(7640021, num(1L), StatsDistributions.normalCdf(abs(7640034, v_zstat), num(0L), num(1L))));
        v_qp = minus(7645016, num(1L), StatsDistributions.chi2Cdf(v_q, v_df));
        v_out_est = v_est;
        v_out_lo = v_lo;
        v_out_hi = v_hi;
        if (truth(7650009, equal(7650018, v_scale, "ratio"))) {
            v_out_est = exp(7651023, v_est);
            v_out_lo = exp(7652022, v_lo);
            v_out_hi = exp(7653022, v_hi);
        }
        return record("ok", true, "model", v_model, "scale", v_scale, "k", v_k, "estimate", v_out_est, "ci_low", v_out_lo, "ci_high", v_out_hi, "log_estimate", v_est, "se", v_se, "z", v_zstat, "p", v_pv, "q", v_q, "df", v_df, "q_p", v_qp, "i_squared", v_isq, "tau_squared", v_tau2, "weights", v_weights, "message", "");
    }

    static Object eggersTest(Object v_studies) {
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_note = NOTHING;
        Object v_prec = NOTHING;
        Object v_ses = NOTHING;
        Object v_snd = NOTHING;
        Object v_st = NOTHING;
        Object v_v = NOTHING;
        Object v_ys = NOTHING;
        v_ys = array();
        v_ses = array();
        for (Object item_7673009 : iterable(7673009, v_studies)) {
            v_st = item_7673009;
            if (truth(7674013, isRecord(7674016, v_st))) {
                v_v = UNKNOWN;
                if (truth(7676017, has(7676020, v_st, "variance"))) {
                    v_v = get(7677027, v_st, "variance");
                } else {
                    if (truth(7679021, has(7679024, v_st, "se"))) {
                        v_v = times(7680035, get(7680031, v_st, "se"), get(7680039, v_st, "se"));
                    }
                }
                if (truth(7683017, (switch (logic(7683038, not(7683020, isUnknown(7683024, v_v)))) { case 0 -> false; case 1 -> logicalValue(7683038, greater(7683044, v_v, num(0L))); default -> unknownLogical(7683038, greater(7683044, v_v, num(0L)), false); }))) {
                    v_ys = append(7684021, v_ys, get(7684034, v_st, "effect"));
                    v_ses = append(7685021, v_ses, sqrt(7685033, v_v));
                }
            }
        }
        v_k = len(7689013, v_ys);
        if (truth(7690009, less(7690014, v_k, num(3L)))) {
            return record("ok", false, "message", plus(7691088, "eggers_test: needs at least 3 studies, got ", string(7691090, v_k)));
        }
        v_snd = array();
        v_prec = array();
        v_i = num(0L);
        while (truth(7696009, less(7696017, v_i, v_k))) {
            v_snd = append(7697013, v_snd, divide(7697031, get(7697027, v_ys, v_i), get(7697036, v_ses, v_i)));
            v_prec = append(7698013, v_prec, divide(7698028, num(1L), get(7698033, v_ses, v_i)));
            v_i = plus(7699019, v_i, num(1L));
        }
        v_fit = StatsInference.ols(v_snd, v_prec);
        if (truth(7702009, isUnknown(7702012, v_fit))) {
            return record("ok", false, "message", "eggers_test: the regression did not fit");
        }
        v_note = "";
        if (truth(7706009, less(7706014, v_k, num(10L)))) {
            v_note = plus(7707040, plus(7707028, "with ", string(7707030, v_k)), " studies this test has little power; below about 10 it is not informative");
        }
        return record("ok", true, "k", v_k, "intercept", get(7709061, get(7709048, v_fit, "coefficients"), num(0L)), "se", get(7710036, get(7710025, v_fit, "std_errors"), num(0L)), "t", get(7710056, get(7710047, v_fit, "t_values"), num(0L)), "p", get(7710076, get(7710067, v_fit, "p_values"), num(0L)), "slope", get(7711041, get(7711028, v_fit, "coefficients"), num(1L)), "note", v_note, "message", "");
    }

}
