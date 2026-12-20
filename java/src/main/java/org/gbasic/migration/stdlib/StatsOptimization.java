package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbFunction;

import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsOptimization {
    private StatsOptimization() {}

    static final GbFunction FN__curve_sse = new GbFunction(new GbFunction.Name("_curve_sse", "stats"),
            2, invocation -> helperCurveSse(invocation.argument(0), invocation.argument(1)));
    static Object helperRfmScore(Object v_v, Object v_lo, Object v_hi) {
        if (truth(5500009, atMost(5500014, v_v, v_lo))) {
            return num(1L);
        }
        if (truth(5503009, atMost(5503014, v_v, v_hi))) {
            return num(2L);
        }
        return num(3L);
    }

    static Object rfm(Object v_transactions) {
        Object v_c = NOTHING;
        Object v_ci = NOTHING;
        Object v_cust = NOTHING;
        Object v_custs = NOTHING;
        Object v_days = NOTHING;
        Object v_f33 = NOTHING;
        Object v_f67 = NOTHING;
        Object v_fq = NOTHING;
        Object v_freqs = NOTHING;
        Object v_fs = NOTHING;
        Object v_fsorted = NOTHING;
        Object v_i = NOTHING;
        Object v_lastday = NOTHING;
        Object v_m33 = NOTHING;
        Object v_m67 = NOTHING;
        Object v_mo = NOTHING;
        Object v_mons = NOTHING;
        Object v_ms = NOTHING;
        Object v_msorted = NOTHING;
        Object v_now = NOTHING;
        Object v_nt = NOTHING;
        Object v_out = NOTHING;
        Object v_r33 = NOTHING;
        Object v_r67 = NOTHING;
        Object v_recs = NOTHING;
        Object v_rs = NOTHING;
        Object v_rsorted = NOTHING;
        v_nt = len(5517014, v_transactions);
        if (truth(5518009, less(5518015, v_nt, num(1L)))) {
            return UNKNOWN;
        }
        v_custs = array();
        v_days = array();
        v_i = num(0L);
        while (truth(5524009, less(5524017, v_i, v_nt))) {
            v_c = get(5525032, get(5525029, v_transactions, v_i), "customer");
            if (truth(5526013, not(5526016, contains(5526020, v_custs, v_c)))) {
                v_custs = append(5527017, v_custs, v_c);
            }
            v_days = append(5529013, v_days, get(5529041, get(5529038, v_transactions, v_i), "day"));
            v_i = plus(5530019, v_i, num(1L));
        }
        v_custs = sort(5532017, v_custs);
        v_now = max(5533015, v_days);
        v_recs = array();
        v_freqs = array();
        v_mons = array();
        v_ci = num(0L);
        while (truth(5538009, less(5538018, v_ci, len(5538020, v_custs)))) {
            v_cust = get(5539025, v_custs, v_ci);
            v_lastday = minus(5540025, num(0L), num(1000000000L));
            v_fq = num(0L);
            v_mo = num(0L);
            v_i = num(0L);
            while (truth(5544013, less(5544021, v_i, v_nt))) {
                if (truth(5545017, equal(5545045, get(5545035, get(5545032, v_transactions, v_i), "customer"), v_cust))) {
                    v_fq = plus(5546029, v_fq, num(1L));
                    v_mo = plus(5547029, v_mo, get(5547046, get(5547043, v_transactions, v_i), "amount"));
                    if (truth(5548021, greater(5548044, get(5548039, get(5548036, v_transactions, v_i), "day"), v_lastday))) {
                        v_lastday = get(5549050, get(5549047, v_transactions, v_i), "day");
                    }
                }
                v_i = plus(5552023, v_i, num(1L));
            }
            v_recs = append(5554013, v_recs, minus(5554030, v_now, v_lastday));
            v_freqs = append(5555013, v_freqs, v_fq);
            v_mons = append(5556013, v_mons, v_mo);
            v_ci = plus(5557021, v_ci, num(1L));
        }
        v_rsorted = v_recs;
        v_rsorted = sort(5560019, v_rsorted);
        v_fsorted = v_freqs;
        v_fsorted = sort(5562019, v_fsorted);
        v_msorted = v_mons;
        v_msorted = sort(5564019, v_msorted);
        v_r33 = quantile(5565015, v_rsorted, divide(5565035, num(1L), num(3L)));
        v_r67 = quantile(5566015, v_rsorted, divide(5566035, num(2L), num(3L)));
        v_f33 = quantile(5567015, v_fsorted, divide(5567035, num(1L), num(3L)));
        v_f67 = quantile(5568015, v_fsorted, divide(5568035, num(2L), num(3L)));
        v_m33 = quantile(5569015, v_msorted, divide(5569035, num(1L), num(3L)));
        v_m67 = quantile(5570015, v_msorted, divide(5570035, num(2L), num(3L)));
        v_out = array();
        v_ci = num(0L);
        while (truth(5573009, less(5573018, v_ci, len(5573020, v_custs)))) {
            v_rs = minus(5574020, num(4L), StatsOptimization.helperRfmScore(get(5574037, v_recs, v_ci), v_r33, v_r67));
            v_fs = StatsOptimization.helperRfmScore(get(5575034, v_freqs, v_ci), v_f33, v_f67);
            v_ms = StatsOptimization.helperRfmScore(get(5576033, v_mons, v_ci), v_m33, v_m67);
            v_out = append(5577013, v_out, record("customer", get(5577042, v_custs, v_ci), "recency", get(5577061, v_recs, v_ci), "frequency", get(5577083, v_freqs, v_ci), "monetary", get(5577103, v_mons, v_ci), "r_score", v_rs, "f_score", v_fs, "m_score", v_ms, "rfm", plus(5577172, plus(5577162, times(5577156, v_rs, num(100L)), times(5577167, v_fs, num(10L))), v_ms)));
            v_ci = plus(5578021, v_ci, num(1L));
        }
        return v_out;
    }

    static Object funnel(Object v_steps) {
        Object v_conv = NOTHING;
        Object v_cum = NOTHING;
        Object v_drop = NOTHING;
        Object v_first = NOTHING;
        Object v_i = NOTHING;
        Object v_ns = NOTHING;
        Object v_out = NOTHING;
        Object v_prev = NOTHING;
        v_ns = len(5587014, v_steps);
        if (truth(5588009, less(5588015, v_ns, num(1L)))) {
            return UNKNOWN;
        }
        v_first = get(5591022, v_steps, num(0L));
        v_out = array();
        v_i = num(0L);
        while (truth(5594009, less(5594017, v_i, v_ns))) {
            v_prev = get(5595025, v_steps, v_i);
            if (truth(5596013, greater(5596018, v_i, num(0L)))) {
                v_prev = get(5597029, v_steps, minus(5597032, v_i, num(1L)));
            }
            v_conv = num(1L);
            v_drop = num(0L);
            if (truth(5601013, greater(5601018, v_i, num(0L)))) {
                if (truth(5602017, greater(5602025, v_prev, num(0L)))) {
                    v_conv = divide(5603037, get(5603033, v_steps, v_i), v_prev);
                    v_drop = divide(5604046, minus(5604034, v_prev, get(5604041, v_steps, v_i)), v_prev);
                } else {
                    v_conv = num(0L);
                }
            }
            v_cum = num(0L);
            if (truth(5610013, greater(5610022, v_first, num(0L)))) {
                v_cum = divide(5611032, get(5611028, v_steps, v_i), v_first);
            }
            v_out = append(5613013, v_out, record("stage", v_i, "count", get(5613049, v_steps, v_i), "conversion", v_conv, "cumulative", v_cum, "dropoff", v_drop));
            v_i = plus(5614019, v_i, num(1L));
        }
        return v_out;
    }

    static Object helperCohortActive(Object v_events, Object v_co, Object v_p) {
        Object v_i = NOTHING;
        Object v_seen = NOTHING;
        v_seen = array();
        v_i = num(0L);
        while (truth(5623009, less(5623017, v_i, len(5623019, v_events)))) {
            if (truth(5624013, equal(5624033, get(5624025, get(5624022, v_events, v_i), "cohort"), v_co))) {
                if (truth(5625017, equal(5625037, get(5625029, get(5625026, v_events, v_i), "period"), v_p))) {
                    if (truth(5626021, not(5626024, contains(5626028, v_seen, get(5626052, get(5626049, v_events, v_i), "customer"))))) {
                        v_seen = append(5627025, v_seen, get(5627047, get(5627044, v_events, v_i), "customer"));
                    }
                }
            }
            v_i = plus(5631019, v_i, num(1L));
        }
        return len(5633016, v_seen);
    }

    static Object cohortRetention(Object v_events) {
        Object v_active = NOTHING;
        Object v_ci = NOTHING;
        Object v_co = NOTHING;
        Object v_cohorts = NOTHING;
        Object v_i = NOTHING;
        Object v_ne = NOTHING;
        Object v_out = NOTHING;
        Object v_periods = NOTHING;
        Object v_pi = NOTHING;
        Object v_ret = NOTHING;
        Object v_size = NOTHING;
        v_ne = len(5641014, v_events);
        if (truth(5642009, less(5642015, v_ne, num(1L)))) {
            return UNKNOWN;
        }
        v_cohorts = array();
        v_periods = array();
        v_i = num(0L);
        while (truth(5648009, less(5648017, v_i, v_ne))) {
            if (truth(5649013, not(5649016, contains(5649020, v_cohorts, get(5649047, get(5649044, v_events, v_i), "cohort"))))) {
                v_cohorts = append(5650017, v_cohorts, get(5650042, get(5650039, v_events, v_i), "cohort"));
            }
            if (truth(5652013, not(5652016, contains(5652020, v_periods, get(5652047, get(5652044, v_events, v_i), "period"))))) {
                v_periods = append(5653017, v_periods, get(5653042, get(5653039, v_events, v_i), "period"));
            }
            v_i = plus(5655019, v_i, num(1L));
        }
        v_cohorts = sort(5657019, v_cohorts);
        v_periods = sort(5658019, v_periods);
        v_out = array();
        v_ci = num(0L);
        while (truth(5661009, less(5661018, v_ci, len(5661020, v_cohorts)))) {
            v_co = get(5662025, v_cohorts, v_ci);
            v_size = StatsOptimization.helperCohortActive(v_events, v_co, num(0L));
            v_ret = array();
            v_pi = num(0L);
            while (truth(5666013, less(5666022, v_pi, len(5666024, v_periods)))) {
                v_active = StatsOptimization.helperCohortActive(v_events, v_co, get(5667060, v_periods, v_pi));
                if (truth(5668017, greater(5668025, v_size, num(0L)))) {
                    v_ret = append(5669021, v_ret, divide(5669040, v_active, v_size));
                } else {
                    v_ret = append(5671021, v_ret, num(0L));
                }
                v_pi = plus(5673025, v_pi, num(1L));
            }
            v_out = append(5675013, v_out, record("cohort", v_co, "size", v_size, "retention", v_ret));
            v_ci = plus(5676021, v_ci, num(1L));
        }
        return v_out;
    }

    static Object helperNmCentroid(Object v_simplex, Object v_skip, Object v_n) {
        Object v_c = NOTHING;
        Object v_d = NOTHING;
        Object v_i = NOTHING;
        Object v_np1 = NOTHING;
        v_c = array();
        v_d = num(0L);
        while (truth(5693009, less(5693017, v_d, v_n))) {
            v_c = append(5694013, v_c, num(0L));
            v_d = plus(5695019, v_d, num(1L));
        }
        v_np1 = len(5697015, v_simplex);
        v_i = num(0L);
        while (truth(5699009, less(5699017, v_i, v_np1))) {
            if (truth(5700013, unequal(5700018, v_i, v_skip))) {
                v_d = num(0L);
                while (truth(5702017, less(5702025, v_d, v_n))) {
                    v_c = set(5703021, v_c, plus(5703033, get(5703029, v_c, v_d), get(5703045, get(5703042, v_simplex, v_i), v_d)), v_d);
                    v_d = plus(5704027, v_d, num(1L));
                }
            }
            v_i = plus(5707019, v_i, num(1L));
        }
        v_d = num(0L);
        while (truth(5710009, less(5710017, v_d, v_n))) {
            v_c = set(5711013, v_c, divide(5711025, get(5711021, v_c, v_d), v_n), v_d);
            v_d = plus(5712019, v_d, num(1L));
        }
        return v_c;
    }

    static Object optimize(Object v_objective, Object v_initial, Object v_opts, Object v_ctx) {
        Object v_astep = NOTHING;
        Object v_cen = NOTHING;
        Object v_converged = NOTHING;
        Object v_d = NOTHING;
        Object v_fc = NOTHING;
        Object v_fe = NOTHING;
        Object v_fr = NOTHING;
        Object v_fvals = NOTHING;
        Object v_hi = NOTHING;
        Object v_hi2 = NOTHING;
        Object v_i = NOTHING;
        Object v_iter = NOTHING;
        Object v_j = NOTHING;
        Object v_lo = NOTHING;
        Object v_maxiter = NOTHING;
        Object v_n = NOTHING;
        Object v_np1 = NOTHING;
        Object v_ok = NOTHING;
        Object v_simplex = NOTHING;
        Object v_tol = NOTHING;
        Object v_v = NOTHING;
        Object v_xc = NOTHING;
        Object v_xe = NOTHING;
        Object v_xr = NOTHING;
        v_n = len(5722013, v_initial);
        if (truth(5723009, less(5723014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        v_maxiter = times(5726023, num(400L), v_n);
        v_tol = pow(5727015, num(10L), num(-12L));
        v_astep = number("0.05");
        if (truth(5729009, not(5729012, isUnknown(5729016, v_opts)))) {
            v_ok = keys(5730018, v_opts);
            if (truth(5731013, contains(5731016, v_ok, "max_iter"))) {
                v_maxiter = get(5732031, v_opts, "max_iter");
            }
            if (truth(5734013, contains(5734016, v_ok, "tol"))) {
                v_tol = get(5735027, v_opts, "tol");
            }
        }
        v_simplex = array();
        v_fvals = array();
        v_v = v_initial;
        v_simplex = append(5741009, v_simplex, v_v);
        v_fvals = append(5742009, v_fvals, invoke(v_objective, 5742023, v_v, v_ctx));
        v_i = num(0L);
        while (truth(5744009, less(5744017, v_i, v_n))) {
            v_v = v_initial;
            if (truth(5746013, unequal(5746021, get(5746017, v_v, v_i), num(0L)))) {
                v_v = set(5747017, v_v, times(5747029, get(5747025, v_v, v_i), plus(5747034, num(1L), v_astep)), v_i);
            } else {
                v_v = set(5749017, v_v, v_astep, v_i);
            }
            v_simplex = append(5751013, v_simplex, v_v);
            v_fvals = append(5752013, v_fvals, invoke(v_objective, 5752027, v_v, v_ctx));
            v_i = plus(5753019, v_i, num(1L));
        }
        v_np1 = plus(5755017, v_n, num(1L));
        v_iter = num(0L);
        v_converged = false;
        while (truth(5758009, less(5758020, v_iter, v_maxiter))) {
            v_lo = num(0L);
            v_hi = num(0L);
            v_j = num(1L);
            while (truth(5762013, less(5762021, v_j, v_np1))) {
                if (truth(5763017, less(5763029, get(5763025, v_fvals, v_j), get(5763036, v_fvals, v_lo)))) {
                    v_lo = v_j;
                }
                if (truth(5766017, greater(5766029, get(5766025, v_fvals, v_j), get(5766036, v_fvals, v_hi)))) {
                    v_hi = v_j;
                }
                v_j = plus(5769023, v_j, num(1L));
            }
            v_hi2 = v_lo;
            v_j = num(0L);
            while (truth(5773013, less(5773021, v_j, v_np1))) {
                if (truth(5774017, unequal(5774022, v_j, v_hi))) {
                    if (truth(5775021, greater(5775033, get(5775029, v_fvals, v_j), get(5775040, v_fvals, v_hi2)))) {
                        v_hi2 = v_j;
                    }
                }
                v_j = plus(5779023, v_j, num(1L));
            }
            if (truth(5781013, atMost(5781043, abs(5781016, minus(5781030, get(5781025, v_fvals, v_hi), get(5781037, v_fvals, v_lo))), times(5781050, v_tol, plus(5781068, abs(5781053, get(5781062, v_fvals, v_lo)), v_tol))))) {
                v_converged = true;
                break;
            }
            v_cen = StatsOptimization.helperNmCentroid(v_simplex, v_hi, v_n);
            v_xr = array();
            v_d = num(0L);
            while (truth(5788013, less(5788021, v_d, v_n))) {
                v_xr = append(5789017, v_xr, plus(5789035, get(5789031, v_cen, v_d), minus(5789045, get(5789041, v_cen, v_d), get(5789058, get(5789054, v_simplex, v_hi), v_d))));
                v_d = plus(5790023, v_d, num(1L));
            }
            v_fr = invoke(v_objective, 5792018, v_xr, v_ctx);
            if (truth(5793013, less(5793019, v_fr, get(5793026, v_fvals, v_lo)))) {
                v_xe = array();
                v_d = num(0L);
                while (truth(5796017, less(5796025, v_d, v_n))) {
                    v_xe = append(5797021, v_xe, plus(5797039, get(5797035, v_cen, v_d), times(5797043, num(2L), minus(5797052, get(5797048, v_xr, v_d), get(5797057, v_cen, v_d)))));
                    v_d = plus(5798027, v_d, num(1L));
                }
                v_fe = invoke(v_objective, 5800022, v_xe, v_ctx);
                if (truth(5801017, less(5801023, v_fe, v_fr))) {
                    v_simplex = set(5802021, v_simplex, v_xe, v_hi);
                    v_fvals = set(5803021, v_fvals, v_fe, v_hi);
                } else {
                    v_simplex = set(5805021, v_simplex, v_xr, v_hi);
                    v_fvals = set(5806021, v_fvals, v_fr, v_hi);
                }
            } else {
                if (truth(5809017, less(5809023, v_fr, get(5809030, v_fvals, v_hi2)))) {
                    v_simplex = set(5810021, v_simplex, v_xr, v_hi);
                    v_fvals = set(5811021, v_fvals, v_fr, v_hi);
                } else {
                    v_xc = array();
                    v_d = num(0L);
                    while (truth(5815021, less(5815029, v_d, v_n))) {
                        v_xc = append(5816025, v_xc, plus(5816043, get(5816039, v_cen, v_d), times(5816049, number("0.5"), minus(5816067, get(5816063, get(5816059, v_simplex, v_hi), v_d), get(5816072, v_cen, v_d)))));
                        v_d = plus(5817031, v_d, num(1L));
                    }
                    v_fc = invoke(v_objective, 5819026, v_xc, v_ctx);
                    if (truth(5820021, less(5820027, v_fc, get(5820034, v_fvals, v_hi)))) {
                        v_simplex = set(5821025, v_simplex, v_xc, v_hi);
                        v_fvals = set(5822025, v_fvals, v_fc, v_hi);
                    } else {
                        v_i = num(0L);
                        while (truth(5825025, less(5825033, v_i, v_np1))) {
                            if (truth(5826029, unequal(5826034, v_i, v_lo))) {
                                v_d = num(0L);
                                while (truth(5828033, less(5828041, v_d, v_n))) {
                                    v_simplex = set(5829037, v_simplex, plus(5829068, get(5829064, get(5829060, v_simplex, v_lo), v_d), times(5829074, number("0.5"), minus(5829091, get(5829087, get(5829084, v_simplex, v_i), v_d), get(5829104, get(5829100, v_simplex, v_lo), v_d)))), v_i, v_d);
                                    v_d = plus(5830043, v_d, num(1L));
                                }
                                v_fvals = set(5832033, v_fvals, invoke(v_objective, 5832044, get(5832061, v_simplex, v_i), v_ctx), v_i);
                            }
                            v_i = plus(5834035, v_i, num(1L));
                        }
                    }
                }
            }
            v_iter = plus(5839025, v_iter, num(1L));
        }
        v_lo = num(0L);
        v_j = num(1L);
        while (truth(5843009, less(5843017, v_j, v_np1))) {
            if (truth(5844013, less(5844025, get(5844021, v_fvals, v_j), get(5844032, v_fvals, v_lo)))) {
                v_lo = v_j;
            }
            v_j = plus(5847019, v_j, num(1L));
        }
        return record("params", get(5849033, v_simplex, v_lo), "value", get(5849051, v_fvals, v_lo), "iterations", v_iter, "converged", v_converged);
    }

    static Object helperCurveSse(Object v_params, Object v_ctx) {
        Object v_d = NOTHING;
        Object v_f = NOTHING;
        Object v_i = NOTHING;
        Object v_total = NOTHING;
        Object v_xs = NOTHING;
        Object v_ys = NOTHING;
        v_f = get(5854016, v_ctx, "f");
        v_xs = get(5855017, v_ctx, "xs");
        v_ys = get(5856017, v_ctx, "ys");
        v_total = num(0L);
        v_i = num(0L);
        while (truth(5859009, less(5859017, v_i, len(5859019, v_xs)))) {
            v_d = minus(5860023, get(5860019, v_ys, v_i), invoke(v_f, 5860025, get(5860029, v_xs, v_i), v_params));
            v_total = plus(5861027, v_total, times(5861031, v_d, v_d));
            v_i = plus(5862019, v_i, num(1L));
        }
        return v_total;
    }

    static Object curveFit(Object v_f, Object v_xs, Object v_ys, Object v_initial) {
        Object v_ctx = NOTHING;
        Object v_d = NOTHING;
        Object v_e = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_params = NOTHING;
        Object v_pred = NOTHING;
        Object v_r2 = NOTHING;
        Object v_res = NOTHING;
        Object v_resid = NOTHING;
        Object v_sse = NOTHING;
        Object v_sst = NOTHING;
        Object v_ybar = NOTHING;
        v_n = len(5872013, v_xs);
        if (truth(5873009, less(5873014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(5876009, unequal(5876020, len(5876012, v_ys), v_n))) {
            return UNKNOWN;
        }
        v_ctx = record("f", v_f, "xs", v_xs, "ys", v_ys);
        v_res = StatsOptimization.optimize(FN__curve_sse, v_initial, UNKNOWN, v_ctx);
        if (truth(5881009, isUnknown(5881012, v_res))) {
            return UNKNOWN;
        }
        v_params = get(5884021, v_res, "params");
        v_ybar = mean(5885016, v_ys);
        v_sse = num(0L);
        v_sst = num(0L);
        v_resid = array();
        v_i = num(0L);
        while (truth(5890009, less(5890017, v_i, v_n))) {
            v_pred = invoke(v_f, 5891020, get(5891024, v_xs, v_i), v_params);
            v_d = minus(5892023, get(5892019, v_ys, v_i), v_pred);
            v_resid = append(5893013, v_resid, v_d);
            v_sse = plus(5894023, v_sse, times(5894027, v_d, v_d));
            v_e = minus(5895023, get(5895019, v_ys, v_i), v_ybar);
            v_sst = plus(5896023, v_sst, times(5896027, v_e, v_e));
            v_i = plus(5897019, v_i, num(1L));
        }
        v_r2 = num(1L);
        if (truth(5900009, greater(5900016, v_sst, num(0L)))) {
            v_r2 = minus(5901020, num(1L), divide(5901026, v_sse, v_sst));
        }
        return record("params", v_params, "residuals", v_resid, "sse", v_sse, "r_squared", v_r2, "iterations", get(5903092, v_res, "iterations"), "converged", get(5903119, v_res, "converged"));
    }

}
