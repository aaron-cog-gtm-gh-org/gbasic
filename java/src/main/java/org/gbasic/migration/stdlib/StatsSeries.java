package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsSeries {
    private StatsSeries() {}

    static Object helperRangeMean(Object v_xs, Object v_lo, Object v_count) {
        Object v_i = NOTHING;
        Object v_s = NOTHING;
        v_s = num(0L);
        v_i = num(0L);
        while (truth(3540009, less(3540017, v_i, v_count))) {
            v_s = plus(3541019, v_s, get(3541023, v_xs, plus(3541027, v_lo, v_i)));
            v_i = plus(3542019, v_i, num(1L));
        }
        return divide(3544018, v_s, v_count);
    }

    static Object sma(Object v_xs, Object v_window) {
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_s = NOTHING;
        v_n = len(3551013, v_xs);
        if (truth(3552009, less(3552019, v_window, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3555009, greater(3555019, v_window, v_n))) {
            return UNKNOWN;
        }
        v_out = array();
        v_i = num(0L);
        while (truth(3560009, less(3560017, v_i, v_n))) {
            if (truth(3561013, less(3561018, v_i, minus(3561027, v_window, num(1L))))) {
                v_out = append(3562017, v_out, UNKNOWN);
            } else {
                v_s = num(0L);
                v_j = num(0L);
                while (truth(3566017, less(3566025, v_j, v_window))) {
                    v_s = plus(3567027, v_s, get(3567031, v_xs, minus(3567034, v_i, v_j)));
                    v_j = plus(3568027, v_j, num(1L));
                }
                v_out = append(3570017, v_out, divide(3570031, v_s, v_window));
            }
            v_i = plus(3572019, v_i, num(1L));
        }
        return v_out;
    }

    static Object ewma(Object v_xs, Object v_alpha) {
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_s = NOTHING;
        Object v_t = NOTHING;
        v_n = len(3581013, v_xs);
        if (truth(3582009, less(3582014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3585009, atMost(3585018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3588009, greater(3588018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        v_out = array(get(3591018, v_xs, num(0L)));
        v_s = get(3592015, v_xs, num(0L));
        v_t = num(1L);
        while (truth(3594009, less(3594017, v_t, v_n))) {
            v_s = plus(3595031, times(3595023, v_alpha, get(3595027, v_xs, v_t)), times(3595045, minus(3595036, num(1L), v_alpha), v_s));
            v_out = append(3596013, v_out, v_s);
            v_t = plus(3597019, v_t, num(1L));
        }
        return v_out;
    }

    static Object diff(Object v_xs, Object v_d) {
        Object v_cur = NOTHING;
        Object v_i = NOTHING;
        Object v_nxt = NOTHING;
        Object v_pass = NOTHING;
        if (truth(3606009, less(3606014, v_d, num(0L)))) {
            return UNKNOWN;
        }
        v_cur = array();
        v_i = num(0L);
        while (truth(3611009, less(3611017, v_i, len(3611019, v_xs)))) {
            v_cur = append(3612013, v_cur, get(3612027, v_xs, v_i));
            v_i = plus(3613019, v_i, num(1L));
        }
        v_pass = num(0L);
        while (truth(3616009, less(3616020, v_pass, v_d))) {
            if (truth(3617013, less(3617025, len(3617016, v_cur), num(2L)))) {
                return array();
            }
            v_nxt = array();
            v_i = num(1L);
            while (truth(3622013, less(3622021, v_i, len(3622023, v_cur)))) {
                v_nxt = append(3623017, v_nxt, minus(3623036, get(3623032, v_cur, v_i), get(3623041, v_cur, minus(3623044, v_i, num(1L)))));
                v_i = plus(3624023, v_i, num(1L));
            }
            v_cur = v_nxt;
            v_pass = plus(3627025, v_pass, num(1L));
        }
        return v_cur;
    }

    static Object acf(Object v_xs, Object v_nlags) {
        Object v_c0 = NOTHING;
        Object v_ck = NOTHING;
        Object v_d = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_t = NOTHING;
        Object v_xbar = NOTHING;
        v_n = len(3636013, v_xs);
        if (truth(3637009, less(3637014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(3640009, less(3640018, v_nlags, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3643009, atLeast(3643018, v_nlags, v_n))) {
            return UNKNOWN;
        }
        v_xbar = mean(3646016, v_xs);
        v_c0 = num(0L);
        v_i = num(0L);
        while (truth(3649009, less(3649017, v_i, v_n))) {
            v_d = minus(3650023, get(3650019, v_xs, v_i), v_xbar);
            v_c0 = plus(3651021, v_c0, times(3651025, v_d, v_d));
            v_i = plus(3652019, v_i, num(1L));
        }
        if (truth(3654009, equal(3654015, v_c0, num(0L)))) {
            return UNKNOWN;
        }
        v_out = array(num(1L));
        v_k = num(1L);
        while (truth(3659009, atMost(3659017, v_k, v_nlags))) {
            v_ck = num(0L);
            v_t = num(0L);
            while (truth(3662013, less(3662021, v_t, minus(3662025, v_n, v_k)))) {
                v_ck = plus(3663025, v_ck, times(3663042, minus(3663034, get(3663030, v_xs, v_t), v_xbar), minus(3663055, get(3663047, v_xs, plus(3663050, v_t, v_k)), v_xbar)));
                v_t = plus(3664023, v_t, num(1L));
            }
            v_out = append(3666013, v_out, divide(3666028, v_ck, v_c0));
            v_k = plus(3667019, v_k, num(1L));
        }
        return v_out;
    }

    static Object pacf(Object v_xs, Object v_nlags) {
        Object v_den = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_newphi = NOTHING;
        Object v_num = NOTHING;
        Object v_out = NOTHING;
        Object v_phi = NOTHING;
        Object v_pkk = NOTHING;
        Object v_r = NOTHING;
        v_r = StatsSeries.acf(v_xs, v_nlags);
        if (truth(3677009, isUnknown(3677012, v_r))) {
            return UNKNOWN;
        }
        v_out = array(num(1L));
        v_phi = array();
        v_k = num(1L);
        while (truth(3683009, atMost(3683017, v_k, v_nlags))) {
            if (truth(3684013, equal(3684018, v_k, num(1L)))) {
                v_pkk = get(3685024, v_r, num(1L));
                v_phi = array(v_pkk);
            } else {
                v_num = get(3688024, v_r, v_k);
                v_j = num(1L);
                while (truth(3690017, atMost(3690025, v_j, minus(3690030, v_k, num(1L))))) {
                    v_num = minus(3691031, v_num, times(3691044, get(3691036, v_phi, minus(3691039, v_j, num(1L))), get(3691047, v_r, minus(3691050, v_k, v_j))));
                    v_j = plus(3692027, v_j, num(1L));
                }
                v_den = num(1L);
                v_j = num(1L);
                while (truth(3696017, atMost(3696025, v_j, minus(3696030, v_k, num(1L))))) {
                    v_den = minus(3697031, v_den, times(3697044, get(3697036, v_phi, minus(3697039, v_j, num(1L))), get(3697047, v_r, v_j)));
                    v_j = plus(3698027, v_j, num(1L));
                }
                if (truth(3700017, equal(3700024, v_den, num(0L)))) {
                    return UNKNOWN;
                }
                v_pkk = divide(3703027, v_num, v_den);
                v_newphi = array();
                v_j = num(1L);
                while (truth(3706017, atMost(3706025, v_j, minus(3706030, v_k, num(1L))))) {
                    v_newphi = append(3707021, v_newphi, minus(3707047, get(3707039, v_phi, minus(3707042, v_j, num(1L))), times(3707053, v_pkk, get(3707058, v_phi, minus(3707065, minus(3707061, v_k, num(1L)), v_j)))));
                    v_j = plus(3708027, v_j, num(1L));
                }
                v_newphi = append(3710017, v_newphi, v_pkk);
                v_phi = v_newphi;
            }
            v_out = append(3713013, v_out, v_pkk);
            v_k = plus(3714019, v_k, num(1L));
        }
        return v_out;
    }

    static Object ses(Object v_xs, Object v_alpha, Object v_h) {
        Object v_e = NOTHING;
        Object v_f = NOTHING;
        Object v_fitted = NOTHING;
        Object v_forecast = NOTHING;
        Object v_i = NOTHING;
        Object v_last = NOTHING;
        Object v_level = NOTHING;
        Object v_n = NOTHING;
        Object v_sse = NOTHING;
        Object v_t = NOTHING;
        v_n = len(3725013, v_xs);
        if (truth(3726009, less(3726014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3729009, atMost(3729018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3732009, greater(3732018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3735009, less(3735014, v_h, num(0L)))) {
            return UNKNOWN;
        }
        v_level = array(get(3738020, v_xs, num(0L)));
        v_fitted = array(UNKNOWN);
        v_sse = num(0L);
        v_t = num(1L);
        while (truth(3742009, less(3742017, v_t, v_n))) {
            v_f = get(3743022, v_level, minus(3743025, v_t, num(1L)));
            v_fitted = append(3744013, v_fitted, v_f);
            v_e = minus(3745023, get(3745019, v_xs, v_t), v_f);
            v_sse = plus(3746023, v_sse, times(3746027, v_e, v_e));
            v_level = append(3747013, v_level, plus(3747041, times(3747033, v_alpha, get(3747037, v_xs, v_t)), times(3747055, minus(3747046, num(1L), v_alpha), get(3747062, v_level, minus(3747065, v_t, num(1L))))));
            v_t = plus(3748019, v_t, num(1L));
        }
        v_last = get(3750021, v_level, minus(3750024, v_n, num(1L)));
        v_forecast = array();
        v_i = num(0L);
        while (truth(3753009, less(3753017, v_i, v_h))) {
            v_forecast = append(3754013, v_forecast, v_last);
            v_i = plus(3755019, v_i, num(1L));
        }
        return record("level", v_level, "fitted", v_fitted, "forecast", v_forecast, "sse", v_sse, "alpha", v_alpha);
    }

    static Object holt(Object v_xs, Object v_alpha, Object v_beta, Object v_h) {
        Object v_e = NOTHING;
        Object v_f = NOTHING;
        Object v_fitted = NOTHING;
        Object v_forecast = NOTHING;
        Object v_k = NOTHING;
        Object v_lb = NOTHING;
        Object v_level = NOTHING;
        Object v_ll = NOTHING;
        Object v_n = NOTHING;
        Object v_nb = NOTHING;
        Object v_nl = NOTHING;
        Object v_pb = NOTHING;
        Object v_pl = NOTHING;
        Object v_sse = NOTHING;
        Object v_t = NOTHING;
        Object v_trend = NOTHING;
        v_n = len(3767013, v_xs);
        if (truth(3768009, less(3768014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(3771009, atMost(3771018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3774009, greater(3774018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3777009, less(3777017, v_beta, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3780009, greater(3780017, v_beta, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3783009, less(3783014, v_h, num(0L)))) {
            return UNKNOWN;
        }
        v_level = array(get(3786020, v_xs, num(0L)));
        v_trend = array(minus(3787024, get(3787020, v_xs, num(1L)), get(3787028, v_xs, num(0L))));
        v_fitted = array(UNKNOWN);
        v_sse = num(0L);
        v_t = num(1L);
        while (truth(3791009, less(3791017, v_t, v_n))) {
            v_pl = get(3792023, v_level, minus(3792026, v_t, num(1L)));
            v_pb = get(3793023, v_trend, minus(3793026, v_t, num(1L)));
            v_f = plus(3794020, v_pl, v_pb);
            v_fitted = append(3795013, v_fitted, v_f);
            v_e = minus(3796023, get(3796019, v_xs, v_t), v_f);
            v_sse = plus(3797023, v_sse, times(3797027, v_e, v_e));
            v_nl = plus(3798032, times(3798024, v_alpha, get(3798028, v_xs, v_t)), times(3798046, minus(3798037, num(1L), v_alpha), plus(3798052, v_pl, v_pb)));
            v_nb = plus(3799035, times(3799023, v_beta, minus(3799029, v_nl, v_pl)), times(3799048, minus(3799040, num(1L), v_beta), v_pb));
            v_level = append(3800013, v_level, v_nl);
            v_trend = append(3801013, v_trend, v_nb);
            v_t = plus(3802019, v_t, num(1L));
        }
        v_ll = get(3804019, v_level, minus(3804022, v_n, num(1L)));
        v_lb = get(3805019, v_trend, minus(3805022, v_n, num(1L)));
        v_forecast = array();
        v_k = num(1L);
        while (truth(3808009, atMost(3808017, v_k, v_h))) {
            v_forecast = append(3809013, v_forecast, plus(3809033, v_ll, times(3809037, v_k, v_lb)));
            v_k = plus(3810019, v_k, num(1L));
        }
        return record("level", v_level, "trend", v_trend, "fitted", v_fitted, "forecast", v_forecast, "sse", v_sse);
    }

    static Object holtWinters(Object v_xs, Object v_alpha, Object v_beta, Object v_gamma, Object v_period, Object v_h) {
        Object v_b0 = NOTHING;
        Object v_fitted = NOTHING;
        Object v_forecast = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_kk = NOTHING;
        Object v_l0 = NOTHING;
        Object v_levelL = NOTHING;
        Object v_mm = NOTHING;
        Object v_n = NOTHING;
        Object v_pb = NOTHING;
        Object v_pl = NOTHING;
        Object v_season = NOTHING;
        Object v_sp = NOTHING;
        Object v_t = NOTHING;
        Object v_trendB = NOTHING;
        v_n = len(3822013, v_xs);
        if (truth(3823009, less(3823019, v_period, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3826009, less(3826014, v_n, times(3826018, num(2L), v_period)))) {
            return UNKNOWN;
        }
        if (truth(3829009, atMost(3829018, v_alpha, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3832009, greater(3832018, v_alpha, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3835009, less(3835017, v_beta, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3838009, greater(3838017, v_beta, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3841009, less(3841018, v_gamma, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(3844009, greater(3844018, v_gamma, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3847009, less(3847014, v_h, num(0L)))) {
            return UNKNOWN;
        }
        v_l0 = StatsSeries.helperRangeMean(v_xs, num(0L), v_period);
        v_b0 = divide(3851053, minus(3851047, StatsSeries.helperRangeMean(v_xs, v_period, v_period), v_l0), v_period);
        v_season = array();
        v_i = num(0L);
        while (truth(3854009, less(3854017, v_i, v_period))) {
            v_season = append(3855013, v_season, minus(3855034, get(3855030, v_xs, v_i), v_l0));
            v_i = plus(3856019, v_i, num(1L));
        }
        v_levelL = v_l0;
        v_trendB = v_b0;
        v_fitted = array();
        v_i = num(0L);
        while (truth(3862009, less(3862017, v_i, v_period))) {
            v_fitted = append(3863013, v_fitted, UNKNOWN);
            v_i = plus(3864019, v_i, num(1L));
        }
        v_t = v_period;
        while (truth(3867009, less(3867017, v_t, v_n))) {
            v_sp = get(3868024, v_season, minus(3868027, v_t, v_period));
            v_pl = v_levelL;
            v_pb = v_trendB;
            v_fitted = append(3871013, v_fitted, plus(3871036, plus(3871031, v_pl, v_pb), v_sp));
            v_levelL = plus(3872043, times(3872028, v_alpha, minus(3872037, get(3872033, v_xs, v_t), v_sp)), times(3872057, minus(3872048, num(1L), v_alpha), plus(3872063, v_pl, v_pb)));
            v_trendB = plus(3873043, times(3873027, v_beta, minus(3873037, v_levelL, v_pl)), times(3873056, minus(3873048, num(1L), v_beta), v_pb));
            v_season = append(3874013, v_season, plus(3874053, times(3874034, v_gamma, minus(3874043, get(3874039, v_xs, v_t), v_levelL)), times(3874067, minus(3874058, num(1L), v_gamma), v_sp)));
            v_t = plus(3875019, v_t, num(1L));
        }
        v_forecast = array();
        v_k = num(1L);
        while (truth(3879009, atMost(3879017, v_k, v_h))) {
            v_kk = minus(3880020, v_k, num(1L));
            v_mm = minus(3881021, v_kk, times(3881030, v_period, floor(3881032, divide(3881041, v_kk, v_period))));
            v_forecast = append(3882013, v_forecast, plus(3882050, plus(3882037, v_levelL, times(3882041, v_k, v_trendB)), get(3882058, v_season, plus(3882070, minus(3882061, v_n, v_period), v_mm))));
            v_k = plus(3883019, v_k, num(1L));
        }
        return record("level", v_levelL, "trend", v_trendB, "season", v_season, "fitted", v_fitted, "forecast", v_forecast, "period", v_period);
    }

    static Object helperTiePairs(Object v_xs) {
        Object v_g = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_r = NOTHING;
        Object v_sorted = NOTHING;
        Object v_total = NOTHING;
        v_r = StatsInference.helperRank(v_xs);
        v_sorted = sort(3901018, v_r);
        v_total = num(0L);
        v_i = num(0L);
        v_n = len(3904013, v_sorted);
        while (truth(3905009, less(3905017, v_i, v_n))) {
            v_j = v_i;
            while (truth(3907013, (switch (logic(3907025, less(3907021, v_j, v_n))) { case 0 -> false; case 1 -> logicalValue(3907025, equal(3907039, get(3907035, v_sorted, v_j), get(3907047, v_sorted, v_i))); default -> unknownLogical(3907025, equal(3907039, get(3907035, v_sorted, v_j), get(3907047, v_sorted, v_i)), false); }))) {
                v_j = plus(3908023, v_j, num(1L));
            }
            v_g = minus(3910019, v_j, v_i);
            v_total = plus(3911027, v_total, divide(3911041, times(3911031, v_g, minus(3911036, v_g, num(1L))), num(2L)));
            v_i = v_j;
        }
        return v_total;
    }

    static Object helperCorrP(Object v_r, Object v_df) {
        Object v_denom = NOTHING;
        Object v_t = NOTHING;
        v_denom = minus(3920019, num(1L), times(3920023, v_r, v_r));
        if (truth(3921009, atMost(3921018, v_denom, num(0L)))) {
            return num(0L);
        }
        v_t = times(3924015, v_r, sqrt(3924017, divide(3924025, v_df, v_denom)));
        return times(3925018, num(2L), StatsDistributions.tCdf(minus(3925028, num(0L), abs(3925030, v_t)), v_df));
    }

    static Object spearman(Object v_x, Object v_y) {
        Object v_n = NOTHING;
        Object v_rho = NOTHING;
        v_n = len(3930013, v_x);
        if (truth(3931009, unequal(3931014, v_n, len(3931017, v_y)))) {
            return UNKNOWN;
        }
        if (truth(3934009, less(3934014, v_n, num(3L)))) {
            return UNKNOWN;
        }
        v_rho = correlation(3937015, StatsInference.helperRank(v_x), StatsInference.helperRank(v_y));
        if (truth(3938009, isUnknown(3938012, v_rho))) {
            return UNKNOWN;
        }
        return record("rho", v_rho, "p_value", StatsSeries.helperCorrP(v_rho, minus(3941052, v_n, num(2L))), "n", v_n);
    }

    static Object kendallTau(Object v_x, Object v_y) {
        Object v_cc = NOTHING;
        Object v_dd = NOTHING;
        Object v_denom = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_n0 = NOTHING;
        Object v_prod = NOTHING;
        Object v_tau = NOTHING;
        Object v_z = NOTHING;
        v_n = len(3948013, v_x);
        if (truth(3949009, unequal(3949014, v_n, len(3949017, v_y)))) {
            return UNKNOWN;
        }
        if (truth(3952009, less(3952014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_cc = num(0L);
        v_dd = num(0L);
        v_i = num(0L);
        while (truth(3958009, less(3958017, v_i, v_n))) {
            v_j = plus(3959019, v_i, num(1L));
            while (truth(3960013, less(3960021, v_j, v_n))) {
                v_prod = times(3961038, minus(3961030, get(3961026, v_x, v_j), get(3961033, v_x, v_i)), minus(3961046, get(3961042, v_y, v_j), get(3961049, v_y, v_i)));
                if (truth(3962017, greater(3962025, v_prod, num(0L)))) {
                    v_cc = plus(3963029, v_cc, num(1L));
                } else {
                    if (truth(3965021, less(3965029, v_prod, num(0L)))) {
                        v_dd = plus(3966033, v_dd, num(1L));
                    }
                }
                v_j = plus(3969023, v_j, num(1L));
            }
            v_i = plus(3971019, v_i, num(1L));
        }
        v_n0 = divide(3973026, times(3973016, v_n, minus(3973021, v_n, num(1L))), num(2L));
        v_denom = sqrt(3974017, times(3974043, minus(3974026, v_n0, StatsSeries.helperTiePairs(v_x)), minus(3974049, v_n0, StatsSeries.helperTiePairs(v_y))));
        if (truth(3975009, atMost(3975018, v_denom, num(0L)))) {
            return UNKNOWN;
        }
        v_tau = divide(3978025, minus(3978019, v_cc, v_dd), v_denom);
        v_z = divide(3979023, minus(3979017, v_cc, v_dd), sqrt(3979025, divide(3979056, times(3979042, times(3979032, v_n, minus(3979037, v_n, num(1L))), plus(3979051, times(3979047, num(2L), v_n), num(5L))), num(18L))));
        return record("tau", v_tau, "p_value", times(3980039, num(2L), StatsDistributions.helperNormCdfStd(minus(3980057, num(0L), abs(3980059, v_z)))), "n", v_n);
    }

    static Object partialCorrelation(Object v_x, Object v_y, Object v_z) {
        Object v_denom = NOTHING;
        Object v_n = NOTHING;
        Object v_r = NOTHING;
        Object v_rxy = NOTHING;
        Object v_rxz = NOTHING;
        Object v_ryz = NOTHING;
        v_n = len(3985013, v_x);
        if (truth(3986009, (switch (logic(3986024, unequal(3986014, v_n, len(3986017, v_y)))) { case 1 -> true; case 0 -> logicalValue(3986024, unequal(3986029, v_n, len(3986032, v_z))); default -> unknownLogical(3986024, unequal(3986029, v_n, len(3986032, v_z)), true); }))) {
            return UNKNOWN;
        }
        if (truth(3989009, less(3989014, v_n, num(4L)))) {
            return UNKNOWN;
        }
        v_rxy = correlation(3992015, v_x, v_y);
        v_rxz = correlation(3993015, v_x, v_z);
        v_ryz = correlation(3994015, v_y, v_z);
        v_denom = sqrt(3995017, times(3995038, minus(3995025, num(1L), times(3995031, v_rxz, v_rxz)), minus(3995043, num(1L), times(3995049, v_ryz, v_ryz))));
        if (truth(3996009, atMost(3996018, v_denom, num(0L)))) {
            return UNKNOWN;
        }
        v_r = divide(3999031, minus(3999018, v_rxy, times(3999024, v_rxz, v_ryz)), v_denom);
        return record("r", v_r, "p_value", StatsSeries.helperCorrP(v_r, minus(4000046, v_n, num(3L))), "n", v_n);
    }

    static Object pointBiserial(Object v_binary, Object v_x) {
        Object v_n = NOTHING;
        Object v_r = NOTHING;
        v_n = len(4006013, v_binary);
        if (truth(4007009, unequal(4007014, v_n, len(4007017, v_x)))) {
            return UNKNOWN;
        }
        if (truth(4010009, less(4010014, v_n, num(3L)))) {
            return UNKNOWN;
        }
        v_r = correlation(4013013, v_binary, v_x);
        if (truth(4014009, isUnknown(4014012, v_r))) {
            return UNKNOWN;
        }
        return record("r", v_r, "p_value", StatsSeries.helperCorrP(v_r, minus(4017046, v_n, num(2L))));
    }

    static Object cramersV(Object v_table) {
        Object v_cols = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_res = NOTHING;
        Object v_rows = NOTHING;
        Object v_total = NOTHING;
        v_res = StatsInference.chiSquareIndependence(v_table);
        if (truth(4023009, isUnknown(4023012, v_res))) {
            return UNKNOWN;
        }
        v_rows = len(4026016, v_table);
        v_cols = len(4027016, get(4027025, v_table, num(0L)));
        v_total = num(0L);
        v_i = num(0L);
        while (truth(4030009, less(4030017, v_i, v_rows))) {
            v_j = num(0L);
            while (truth(4032013, less(4032021, v_j, v_cols))) {
                v_total = plus(4033031, v_total, get(4033041, get(4033038, v_table, v_i), v_j));
                v_j = plus(4034023, v_j, num(1L));
            }
            v_i = plus(4036019, v_i, num(1L));
        }
        v_k = minus(4038031, min(4038013, array(v_rows, v_cols)), num(1L));
        if (truth(4039009, (switch (logic(4039023, atMost(4039018, v_total, num(0L)))) { case 1 -> true; case 0 -> logicalValue(4039023, less(4039028, v_k, num(1L))); default -> unknownLogical(4039023, less(4039028, v_k, num(1L)), true); }))) {
            return UNKNOWN;
        }
        return record("v", sqrt(4042021, divide(4042040, get(4042029, v_res, "statistic"), times(4042049, v_total, v_k))), "chi2", get(4042065, v_res, "statistic"), "dof", get(4042085, v_res, "df"));
    }

    static Object hedgesG(Object v_a, Object v_b) {
        Object v_d = NOTHING;
        Object v_jj = NOTHING;
        Object v_n1 = NOTHING;
        Object v_n2 = NOTHING;
        Object v_sp = NOTHING;
        v_n1 = len(4047014, v_a);
        v_n2 = len(4048014, v_b);
        if (truth(4049009, (switch (logic(4049019, less(4049015, v_n1, num(2L)))) { case 1 -> true; case 0 -> logicalValue(4049019, less(4049025, v_n2, num(2L))); default -> unknownLogical(4049019, less(4049025, v_n2, num(2L)), true); }))) {
            return UNKNOWN;
        }
        v_sp = sqrt(4052014, divide(4052069, plus(4052043, times(4052029, minus(4052024, v_n1, num(1L)), variance(4052031, v_a)), times(4052054, minus(4052049, v_n2, num(1L)), variance(4052056, v_b))), minus(4052080, plus(4052075, v_n1, v_n2), num(2L))));
        if (truth(4053009, atMost(4053015, v_sp, num(0L)))) {
            return UNKNOWN;
        }
        v_d = divide(4056033, minus(4056022, mean(4056014, v_a), mean(4056024, v_b)), v_sp);
        v_jj = minus(4057016, num(1L), divide(4057020, num(3L), minus(4057037, times(4057025, num(4L), plus(4057031, v_n1, v_n2)), num(9L))));
        return record("g", times(4058023, v_d, v_jj), "d", v_d);
    }

    static Object oddsRatio(Object v_table) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_c = NOTHING;
        Object v_d = NOTHING;
        Object v_hi = NOTHING;
        Object v_lo = NOTHING;
        Object v_orr = NOTHING;
        Object v_se = NOTHING;
        Object v_z = NOTHING;
        if (truth(4064009, (switch (logic(4064050, (switch (logic(4064028, unequal(4064023, len(4064012, v_table), num(2L)))) { case 1 -> true; case 0 -> logicalValue(4064028, unequal(4064045, len(4064031, get(4064040, v_table, num(0L))), num(2L))); default -> unknownLogical(4064028, unequal(4064045, len(4064031, get(4064040, v_table, num(0L))), num(2L)), true); }))) { case 1 -> true; case 0 -> logicalValue(4064050, unequal(4064067, len(4064053, get(4064062, v_table, num(1L))), num(2L))); default -> unknownLogical(4064050, unequal(4064067, len(4064053, get(4064062, v_table, num(1L))), num(2L)), true); }))) {
            return UNKNOWN;
        }
        v_a = get(4067021, get(4067018, v_table, num(0L)), num(0L));
        v_b = get(4068021, get(4068018, v_table, num(0L)), num(1L));
        v_c = get(4069021, get(4069018, v_table, num(1L)), num(0L));
        v_d = get(4070021, get(4070018, v_table, num(1L)), num(1L));
        if (truth(4071009, (switch (logic(4071039, (switch (logic(4071029, (switch (logic(4071019, atMost(4071014, v_a, num(0L)))) { case 1 -> true; case 0 -> logicalValue(4071019, atMost(4071024, v_b, num(0L))); default -> unknownLogical(4071019, atMost(4071024, v_b, num(0L)), true); }))) { case 1 -> true; case 0 -> logicalValue(4071029, atMost(4071034, v_c, num(0L))); default -> unknownLogical(4071029, atMost(4071034, v_c, num(0L)), true); }))) { case 1 -> true; case 0 -> logicalValue(4071039, atMost(4071044, v_d, num(0L))); default -> unknownLogical(4071039, atMost(4071044, v_d, num(0L)), true); }))) {
            return UNKNOWN;
        }
        v_orr = divide(4074023, times(4074018, v_a, v_d), times(4074028, v_b, v_c));
        v_se = sqrt(4075014, plus(4075041, plus(4075033, plus(4075025, divide(4075021, num(1L), v_a), divide(4075029, num(1L), v_b)), divide(4075037, num(1L), v_c)), divide(4075045, num(1L), v_d)));
        v_z = number("1.959963984540054");
        v_lo = exp(4077014, minus(4077027, log(4077018, v_orr), times(4077031, v_z, v_se)));
        v_hi = exp(4078014, plus(4078027, log(4078018, v_orr), times(4078031, v_z, v_se)));
        return record("odds_ratio", v_orr, "ci_low", v_lo, "ci_high", v_hi, "log_or_se", v_se);
    }

    static Object etaSquared(Object v_groups) {
        Object v_eta = NOTHING;
        Object v_k = NOTHING;
        Object v_msw = NOTHING;
        Object v_omega = NOTHING;
        Object v_res = NOTHING;
        Object v_ssb = NOTHING;
        Object v_sst = NOTHING;
        Object v_ssw = NOTHING;
        v_res = StatsInference.anovaOneway(v_groups);
        if (truth(4085009, isUnknown(4085012, v_res))) {
            return UNKNOWN;
        }
        v_ssb = get(4088018, v_res, "ss_between");
        v_ssw = get(4089018, v_res, "ss_within");
        v_msw = get(4090018, v_res, "ms_within");
        v_sst = plus(4091019, v_ssb, v_ssw);
        if (truth(4092009, atMost(4092016, v_sst, num(0L)))) {
            return UNKNOWN;
        }
        v_k = len(4095013, v_groups);
        v_eta = divide(4096019, v_ssb, v_sst);
        v_omega = divide(4097039, minus(4097022, v_ssb, times(4097032, minus(4097027, v_k, num(1L)), v_msw)), plus(4097046, v_sst, v_msw));
        return record("eta_squared", v_eta, "omega_squared", v_omega);
    }

}
