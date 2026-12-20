package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbFunction;

import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsEconometrics {
    private StatsEconometrics() {}

    static final GbFunction FN__garch_negll = new GbFunction(new GbFunction.Name("_garch_negll", "stats"),
            2, invocation -> helperGarchNegll(invocation.argument(0), invocation.argument(1)));
    static final GbFunction FN__arma_negll = new GbFunction(new GbFunction.Name("_arma_negll", "stats"),
            2, invocation -> helperArmaNegll(invocation.argument(0), invocation.argument(1)));
    static final GbFunction FN__arma_css_obj = new GbFunction(new GbFunction.Name("_arma_css_obj", "stats"),
            2, invocation -> helperArmaCssObj(invocation.argument(0), invocation.argument(1)));
    static Object arFit(Object v_xs, Object v_p) {
        Object v_aic = NOTHING;
        Object v_beta = NOTHING;
        Object v_bic = NOTHING;
        Object v_bigx = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_kparams = NOTHING;
        Object v_llf = NOTHING;
        Object v_n = NOTHING;
        Object v_ne = NOTHING;
        Object v_phi = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_sigma2 = NOTHING;
        Object v_sse = NOTHING;
        Object v_t = NOTHING;
        Object v_xt = NOTHING;
        Object v_xtxinv = NOTHING;
        Object v_y = NOTHING;
        v_n = len(5918013, v_xs);
        if (truth(5919009, less(5919014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(5922009, less(5922014, v_n, plus(5922018, v_p, num(2L))))) {
            return UNKNOWN;
        }
        v_bigx = array();
        v_y = array();
        v_t = v_p;
        while (truth(5928009, less(5928017, v_t, v_n))) {
            v_row = array(num(1L));
            v_j = num(0L);
            while (truth(5931013, less(5931021, v_j, v_p))) {
                v_row = append(5932017, v_row, get(5932031, v_xs, minus(5932038, minus(5932034, v_t, num(1L)), v_j)));
                v_j = plus(5933023, v_j, num(1L));
            }
            v_bigx = append(5935013, v_bigx, v_row);
            v_y = append(5936013, v_y, get(5936025, v_xs, v_t));
            v_t = plus(5937019, v_t, num(1L));
        }
        v_xt = matrixMatTranspose(5939014, v_bigx);
        v_xtxinv = matrixMatInverse(5940018, matrixMatMul(5940037, v_xt, v_bigx));
        v_beta = matrixMatVec(5941016, v_xtxinv, matrixMatVec(5941039, v_xt, v_y));
        v_ne = len(5942014, v_y);
        v_fitted = matrixMatVec(5943018, v_bigx, v_beta);
        v_sse = num(0L);
        v_i = num(0L);
        while (truth(5946009, less(5946017, v_i, v_ne))) {
            v_r = minus(5947022, get(5947018, v_y, v_i), get(5947030, v_fitted, v_i));
            v_sse = plus(5948023, v_sse, times(5948027, v_r, v_r));
            v_i = plus(5949019, v_i, num(1L));
        }
        v_sigma2 = divide(5951022, v_sse, v_ne);
        v_llf = times(5952025, times(5952020, number("-0.5"), v_ne), plus(5952057, plus(5952043, log(5952028, times(5952034, num(2L), StatsDistributions.helperPi())), log(5952045, v_sigma2)), num(1L)));
        v_kparams = plus(5953021, v_p, num(2L));
        v_aic = plus(5954024, times(5954018, num(-2L), v_llf), times(5954028, num(2L), v_kparams));
        v_bic = plus(5955024, times(5955018, num(-2L), v_llf), times(5955034, log(5955026, v_ne), v_kparams));
        v_phi = array();
        v_i = num(1L);
        while (truth(5958009, atMost(5958017, v_i, v_p))) {
            v_phi = append(5959013, v_phi, get(5959029, v_beta, v_i));
            v_i = plus(5960019, v_i, num(1L));
        }
        return record("const", get(5962029, v_beta, num(0L)), "phi", v_phi, "sigma2", v_sigma2, "aic", v_aic, "bic", v_bic, "llf", v_llf, "n", v_ne);
    }

    static Object arForecast(Object v_model, Object v_xs, Object v_h) {
        Object v_hist = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_p = NOTHING;
        Object v_pred = NOTHING;
        Object v_s = NOTHING;
        v_p = len(5968013, get(5968022, v_model, "phi"));
        v_n = len(5969013, v_xs);
        if (truth(5970009, less(5970014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_hist = array();
        v_i = num(0L);
        while (truth(5975009, less(5975017, v_i, v_n))) {
            v_hist = append(5976013, v_hist, get(5976028, v_xs, v_i));
            v_i = plus(5977019, v_i, num(1L));
        }
        v_out = array();
        v_s = num(0L);
        while (truth(5981009, less(5981017, v_s, v_h))) {
            v_pred = get(5982025, v_model, "const");
            v_j = num(0L);
            while (truth(5984013, less(5984021, v_j, v_p))) {
                v_pred = plus(5985029, v_pred, times(5985044, get(5985040, get(5985036, v_model, "phi"), v_j), get(5985050, v_hist, minus(5985065, minus(5985061, len(5985051, v_hist), num(1L)), v_j))));
                v_j = plus(5986023, v_j, num(1L));
            }
            v_out = append(5988013, v_out, v_pred);
            v_hist = append(5989013, v_hist, v_pred);
            v_s = plus(5990019, v_s, num(1L));
        }
        return v_out;
    }

    static Object helperArmaCssObj(Object v_params, Object v_ctx) {
        Object v_e = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_pred = NOTHING;
        Object v_q = NOTHING;
        Object v_sse = NOTHING;
        Object v_start = NOTHING;
        Object v_t = NOTHING;
        Object v_xs = NOTHING;
        v_xs = get(5998017, v_ctx, "xs");
        v_p = get(5999016, v_ctx, "p");
        v_q = get(6000016, v_ctx, "q");
        v_n = len(6001013, v_xs);
        v_e = array();
        v_i = num(0L);
        while (truth(6004009, less(6004017, v_i, v_n))) {
            v_e = append(6005013, v_e, num(0L));
            v_i = plus(6006019, v_i, num(1L));
        }
        v_start = v_p;
        if (truth(6009009, greater(6009014, v_q, v_start))) {
            v_start = v_q;
        }
        v_sse = num(0L);
        v_t = v_start;
        while (truth(6014009, less(6014017, v_t, v_n))) {
            v_pred = get(6015026, v_params, num(0L));
            v_j = num(0L);
            while (truth(6017013, less(6017021, v_j, v_p))) {
                v_pred = plus(6018029, v_pred, times(6018045, get(6018037, v_params, plus(6018040, num(1L), v_j)), get(6018049, v_xs, minus(6018056, minus(6018052, v_t, num(1L)), v_j))));
                v_j = plus(6019023, v_j, num(1L));
            }
            v_j = num(0L);
            while (truth(6022013, less(6022021, v_j, v_q))) {
                v_pred = plus(6023029, v_pred, times(6023049, get(6023037, v_params, plus(6023044, plus(6023040, num(1L), v_p), v_j)), get(6023052, v_e, minus(6023059, minus(6023055, v_t, num(1L)), v_j))));
                v_j = plus(6024023, v_j, num(1L));
            }
            v_e = set(6026013, v_e, minus(6026026, get(6026022, v_xs, v_t), v_pred), v_t);
            v_sse = plus(6027023, v_sse, times(6027030, get(6027026, v_e, v_t), get(6027033, v_e, v_t)));
            v_t = plus(6028019, v_t, num(1L));
        }
        return v_sse;
    }

    static Object armaCssFit(Object v_xs, Object v_p, Object v_q) {
        Object v_ctx = NOTHING;
        Object v_i = NOTHING;
        Object v_init = NOTHING;
        Object v_n = NOTHING;
        Object v_phi = NOTHING;
        Object v_pr = NOTHING;
        Object v_res = NOTHING;
        Object v_theta = NOTHING;
        v_n = len(6039013, v_xs);
        if (truth(6040009, less(6040014, v_n, plus(6040022, plus(6040018, v_p, v_q), num(2L))))) {
            return UNKNOWN;
        }
        v_ctx = record("xs", v_xs, "p", v_p, "q", v_q);
        v_init = array();
        v_init = append(6045009, v_init, times(6045031, mean(6045022, v_xs), number("0.4")));
        v_i = num(0L);
        while (truth(6047009, less(6047017, v_i, plus(6047021, v_p, v_q)))) {
            v_init = append(6048013, v_init, number("0.3"));
            v_i = plus(6049019, v_i, num(1L));
        }
        v_res = StatsOptimization.optimize(FN__arma_css_obj, v_init, record("max_iter", num(20000L), "tol", pow(6051069, num(10L), num(-12L))), v_ctx);
        if (truth(6052009, isUnknown(6052012, v_res))) {
            return UNKNOWN;
        }
        v_pr = get(6055017, v_res, "params");
        v_phi = array();
        v_i = num(0L);
        while (truth(6058009, less(6058017, v_i, v_p))) {
            v_phi = append(6059013, v_phi, get(6059027, v_pr, plus(6059030, num(1L), v_i)));
            v_i = plus(6060019, v_i, num(1L));
        }
        v_theta = array();
        v_i = num(0L);
        while (truth(6064009, less(6064017, v_i, v_q))) {
            v_theta = append(6065013, v_theta, get(6065029, v_pr, plus(6065036, plus(6065032, num(1L), v_p), v_i)));
            v_i = plus(6066019, v_i, num(1L));
        }
        return record("const", get(6068027, v_pr, num(0L)), "phi", v_phi, "theta", v_theta, "sse", get(6068064, v_res, "value"), "iterations", get(6068087, v_res, "iterations"), "converged", get(6068114, v_res, "converged"));
    }

    static Object helperArmaLyap(Object v_tmat, Object v_rrt, Object v_r) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_l = NOTHING;
        Object v_m = NOTHING;
        Object v_minv = NOTHING;
        Object v_mm = NOTHING;
        Object v_nn = NOTHING;
        Object v_p0 = NOTHING;
        Object v_r2 = NOTHING;
        Object v_rhs = NOTHING;
        Object v_row = NOTHING;
        Object v_val = NOTHING;
        Object v_x = NOTHING;
        v_r2 = times(6075016, v_r, v_r);
        v_m = array();
        v_rhs = array();
        v_a = num(0L);
        while (truth(6079009, less(6079017, v_a, v_r2))) {
            v_row = array();
            v_b = num(0L);
            while (truth(6082013, less(6082021, v_b, v_r2))) {
                v_row = append(6083017, v_row, num(0L));
                v_b = plus(6084023, v_b, num(1L));
            }
            v_m = append(6086013, v_m, v_row);
            v_rhs = append(6087013, v_rhs, num(0L));
            v_a = plus(6088019, v_a, num(1L));
        }
        v_i = num(0L);
        while (truth(6091009, less(6091017, v_i, v_r))) {
            v_k = num(0L);
            while (truth(6093013, less(6093021, v_k, v_r))) {
                v_mm = plus(6094028, times(6094024, v_i, v_r), v_k);
                v_rhs = set(6095017, v_rhs, get(6095033, get(6095030, v_rrt, v_i), v_k), v_mm);
                v_j = num(0L);
                while (truth(6097017, less(6097025, v_j, v_r))) {
                    v_l = num(0L);
                    while (truth(6099021, less(6099029, v_l, v_r))) {
                        v_nn = plus(6100036, times(6100032, v_j, v_r), v_l);
                        v_val = times(6101042, get(6101038, get(6101035, v_tmat, v_i), v_j), get(6101051, get(6101048, v_tmat, v_k), v_l));
                        if (truth(6102025, equal(6102031, v_mm, v_nn))) {
                            v_m = set(6103029, v_m, minus(6103043, num(1L), v_val), v_mm, v_nn);
                        } else {
                            v_m = set(6105029, v_m, minus(6105043, num(0L), v_val), v_mm, v_nn);
                        }
                        v_l = plus(6107031, v_l, num(1L));
                    }
                    v_j = plus(6109027, v_j, num(1L));
                }
                v_k = plus(6111023, v_k, num(1L));
            }
            v_i = plus(6113019, v_i, num(1L));
        }
        v_minv = matrixMatInverse(6115016, v_m);
        if (truth(6116009, isUnknown(6116012, v_minv))) {
            return UNKNOWN;
        }
        v_x = matrixMatVec(6119013, v_minv, v_rhs);
        v_p0 = array();
        v_i = num(0L);
        while (truth(6122009, less(6122017, v_i, v_r))) {
            v_row = array();
            v_k = num(0L);
            while (truth(6125013, less(6125021, v_k, v_r))) {
                v_row = append(6126017, v_row, get(6126030, v_x, plus(6126037, times(6126033, v_i, v_r), v_k)));
                v_k = plus(6127023, v_k, num(1L));
            }
            v_p0 = append(6129013, v_p0, v_row);
            v_i = plus(6130019, v_i, num(1L));
        }
        return v_p0;
    }

    static Object helperArmaLl(Object v_params, Object v_ctx) {
        Object v_a = NOTHING;
        Object v_bigp = NOTHING;
        Object v_f = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_kk = NOTHING;
        Object v_kvec = NOTHING;
        Object v_ldet = NOTHING;
        Object v_llf = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_na = NOTHING;
        Object v_newp = NOTHING;
        Object v_p = NOTHING;
        Object v_p0 = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_rrt = NOTHING;
        Object v_rvec = NOTHING;
        Object v_s = NOTHING;
        Object v_sigma2 = NOTHING;
        Object v_ssum = NOTHING;
        Object v_t = NOTHING;
        Object v_tmat = NOTHING;
        Object v_tp = NOTHING;
        Object v_v = NOTHING;
        Object v_y = NOTHING;
        v_y = get(6140016, v_ctx, "y");
        v_p = get(6141016, v_ctx, "p");
        v_q = get(6142016, v_ctx, "q");
        v_mu = get(6143020, v_params, num(0L));
        v_r = v_p;
        if (truth(6145009, greater(6145018, plus(6145014, v_q, num(1L)), v_r))) {
            v_r = plus(6146019, v_q, num(1L));
        }
        v_tmat = array();
        v_i = num(0L);
        while (truth(6150009, less(6150017, v_i, v_r))) {
            v_row = array();
            v_j = num(0L);
            while (truth(6153013, less(6153021, v_j, v_r))) {
                v_row = append(6154017, v_row, num(0L));
                v_j = plus(6155023, v_j, num(1L));
            }
            v_tmat = append(6157013, v_tmat, v_row);
            v_i = plus(6158019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(6161009, less(6161017, v_i, v_r))) {
            if (truth(6162013, less(6162018, v_i, v_p))) {
                v_tmat = set(6163017, v_tmat, get(6163036, v_params, plus(6163039, num(1L), v_i)), v_i, num(0L));
            }
            v_i = plus(6165019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(6168009, less(6168017, v_i, minus(6168021, v_r, num(1L))))) {
            v_tmat = set(6169013, v_tmat, num(1L), v_i, plus(6169023, v_i, num(1L)));
            v_i = plus(6170019, v_i, num(1L));
        }
        v_rvec = array();
        v_i = num(0L);
        while (truth(6174009, less(6174017, v_i, v_r))) {
            v_rvec = append(6175013, v_rvec, num(0L));
            v_i = plus(6176019, v_i, num(1L));
        }
        v_rvec = set(6178009, v_rvec, num(1L), num(0L));
        v_i = num(0L);
        while (truth(6180009, less(6180017, v_i, v_q))) {
            v_rvec = set(6181013, v_rvec, get(6181033, v_params, plus(6181040, plus(6181036, num(1L), v_p), v_i)), plus(6181020, num(1L), v_i));
            v_i = plus(6182019, v_i, num(1L));
        }
        v_rrt = array();
        v_i = num(0L);
        while (truth(6186009, less(6186017, v_i, v_r))) {
            v_row = array();
            v_j = num(0L);
            while (truth(6189013, less(6189021, v_j, v_r))) {
                v_row = append(6190017, v_row, times(6190037, get(6190033, v_rvec, v_i), get(6190043, v_rvec, v_j)));
                v_j = plus(6191023, v_j, num(1L));
            }
            v_rrt = append(6193013, v_rrt, v_row);
            v_i = plus(6194019, v_i, num(1L));
        }
        v_bigp = StatsEconometrics.helperArmaLyap(v_tmat, v_rrt, v_r);
        if (truth(6197009, isUnknown(6197012, v_bigp))) {
            return UNKNOWN;
        }
        v_a = array();
        v_i = num(0L);
        while (truth(6202009, less(6202017, v_i, v_r))) {
            v_a = append(6203013, v_a, num(0L));
            v_i = plus(6204019, v_i, num(1L));
        }
        v_n = len(6206013, v_y);
        v_ssum = num(0L);
        v_ldet = num(0L);
        v_t = num(0L);
        while (truth(6210009, less(6210017, v_t, v_n))) {
            v_v = minus(6211029, minus(6211023, get(6211019, v_y, v_t), v_mu), get(6211032, v_a, num(0L)));
            v_f = get(6212024, get(6212021, v_bigp, num(0L)), num(0L));
            if (truth(6213013, atMost(6213018, v_f, num(0L)))) {
                return UNKNOWN;
            }
            v_ssum = plus(6216025, v_ssum, divide(6216033, times(6216029, v_v, v_v), v_f));
            v_ldet = plus(6217025, v_ldet, log(6217027, v_f));
            v_kvec = array();
            v_i = num(0L);
            while (truth(6220013, less(6220021, v_i, v_r))) {
                v_kvec = append(6221017, v_kvec, divide(6221041, get(6221037, get(6221034, v_bigp, v_i), num(0L)), v_f));
                v_i = plus(6222023, v_i, num(1L));
            }
            v_i = num(0L);
            while (truth(6225013, less(6225021, v_i, v_r))) {
                v_a = set(6226017, v_a, plus(6226029, get(6226025, v_a, v_i), times(6226039, get(6226035, v_kvec, v_i), v_v)), v_i);
                v_i = plus(6227023, v_i, num(1L));
            }
            v_p0 = array();
            v_j = num(0L);
            while (truth(6231013, less(6231021, v_j, v_r))) {
                v_p0 = append(6232017, v_p0, get(6232035, get(6232032, v_bigp, num(0L)), v_j));
                v_j = plus(6233023, v_j, num(1L));
            }
            v_i = num(0L);
            while (truth(6236013, less(6236021, v_i, v_r))) {
                v_j = num(0L);
                while (truth(6238017, less(6238025, v_j, v_r))) {
                    v_bigp = set(6239021, v_bigp, minus(6239045, get(6239041, get(6239038, v_bigp, v_i), v_j), times(6239055, get(6239051, v_kvec, v_i), get(6239059, v_p0, v_j))), v_i, v_j);
                    v_j = plus(6240027, v_j, num(1L));
                }
                v_i = plus(6242023, v_i, num(1L));
            }
            v_na = array();
            v_i = num(0L);
            while (truth(6246013, less(6246021, v_i, v_r))) {
                v_s = num(0L);
                v_j = num(0L);
                while (truth(6249017, less(6249025, v_j, v_r))) {
                    v_s = plus(6250027, v_s, times(6250040, get(6250036, get(6250033, v_tmat, v_i), v_j), get(6250043, v_a, v_j)));
                    v_j = plus(6251027, v_j, num(1L));
                }
                v_na = append(6253017, v_na, v_s);
                v_i = plus(6254023, v_i, num(1L));
            }
            v_a = v_na;
            v_tp = array();
            v_i = num(0L);
            while (truth(6259013, less(6259021, v_i, v_r))) {
                v_row = array();
                v_j = num(0L);
                while (truth(6262017, less(6262025, v_j, v_r))) {
                    v_s = num(0L);
                    v_kk = num(0L);
                    while (truth(6265021, less(6265030, v_kk, v_r))) {
                        v_s = plus(6266031, v_s, times(6266045, get(6266040, get(6266037, v_tmat, v_i), v_kk), get(6266055, get(6266051, v_bigp, v_kk), v_j)));
                        v_kk = plus(6267033, v_kk, num(1L));
                    }
                    v_row = append(6269021, v_row, v_s);
                    v_j = plus(6270027, v_j, num(1L));
                }
                v_tp = append(6272017, v_tp, v_row);
                v_i = plus(6273023, v_i, num(1L));
            }
            v_newp = array();
            v_i = num(0L);
            while (truth(6277013, less(6277021, v_i, v_r))) {
                v_row = array();
                v_j = num(0L);
                while (truth(6280017, less(6280025, v_j, v_r))) {
                    v_s = num(0L);
                    v_kk = num(0L);
                    while (truth(6283021, less(6283030, v_kk, v_r))) {
                        v_s = plus(6284031, v_s, times(6284043, get(6284038, get(6284035, v_tp, v_i), v_kk), get(6284052, get(6284049, v_tmat, v_j), v_kk)));
                        v_kk = plus(6285033, v_kk, num(1L));
                    }
                    v_row = append(6287021, v_row, plus(6287035, v_s, get(6287043, get(6287040, v_rrt, v_i), v_j)));
                    v_j = plus(6288027, v_j, num(1L));
                }
                v_newp = append(6290017, v_newp, v_row);
                v_i = plus(6291023, v_i, num(1L));
            }
            v_bigp = v_newp;
            v_t = plus(6294019, v_t, num(1L));
        }
        v_sigma2 = divide(6296023, v_ssum, v_n);
        v_llf = times(6297020, number("-0.5"), plus(6297064, plus(6297060, plus(6297042, times(6297025, v_n, log(6297027, times(6297033, num(2L), StatsDistributions.helperPi()))), times(6297046, v_n, log(6297048, v_sigma2))), v_n), v_ldet));
        return record("llf", v_llf, "sigma2", v_sigma2, "astate", v_a, "tmat", v_tmat, "r", v_r);
    }

    static Object helperArmaNegll(Object v_params, Object v_ctx) {
        Object v_res = NOTHING;
        v_res = StatsEconometrics.helperArmaLl(v_params, v_ctx);
        if (truth(6306009, isUnknown(6306012, v_res))) {
            return pow(6307020, num(10L), num(12L));
        }
        return minus(6309018, num(0L), get(6309023, v_res, "llf"));
    }

    static Object armaFit(Object v_xs, Object v_p, Object v_q) {
        Object v_aic = NOTHING;
        Object v_bic = NOTHING;
        Object v_ctx = NOTHING;
        Object v_i = NOTHING;
        Object v_init = NOTHING;
        Object v_kpar = NOTHING;
        Object v_ll = NOTHING;
        Object v_n = NOTHING;
        Object v_phi = NOTHING;
        Object v_pr = NOTHING;
        Object v_res = NOTHING;
        Object v_theta = NOTHING;
        v_n = len(6316013, v_xs);
        if (truth(6317009, less(6317014, v_n, plus(6317022, plus(6317018, v_p, v_q), num(3L))))) {
            return UNKNOWN;
        }
        v_ctx = record("y", v_xs, "p", v_p, "q", v_q);
        v_init = array();
        v_init = append(6322009, v_init, mean(6322022, v_xs));
        v_i = num(0L);
        while (truth(6324009, less(6324017, v_i, plus(6324021, v_p, v_q)))) {
            v_init = append(6325013, v_init, number("0.1"));
            v_i = plus(6326019, v_i, num(1L));
        }
        v_res = StatsOptimization.optimize(FN__arma_negll, v_init, record("max_iter", num(4000L), "tol", pow(6328066, num(10L), num(-11L))), v_ctx);
        if (truth(6329009, isUnknown(6329012, v_res))) {
            return UNKNOWN;
        }
        v_pr = get(6332017, v_res, "params");
        v_ll = StatsEconometrics.helperArmaLl(v_pr, v_ctx);
        if (truth(6334009, isUnknown(6334012, v_ll))) {
            return UNKNOWN;
        }
        v_phi = array();
        v_i = num(0L);
        while (truth(6339009, less(6339017, v_i, v_p))) {
            v_phi = append(6340013, v_phi, get(6340027, v_pr, plus(6340030, num(1L), v_i)));
            v_i = plus(6341019, v_i, num(1L));
        }
        v_theta = array();
        v_i = num(0L);
        while (truth(6345009, less(6345017, v_i, v_q))) {
            v_theta = append(6346013, v_theta, get(6346029, v_pr, plus(6346036, plus(6346032, num(1L), v_p), v_i)));
            v_i = plus(6347019, v_i, num(1L));
        }
        v_kpar = plus(6349022, plus(6349018, v_p, v_q), num(2L));
        v_aic = plus(6350027, times(6350018, num(-2L), get(6350022, v_ll, "llf")), times(6350031, num(2L), v_kpar));
        v_bic = plus(6351027, times(6351018, num(-2L), get(6351022, v_ll, "llf")), times(6351036, log(6351029, v_n), v_kpar));
        return record("const", get(6352027, v_pr, num(0L)), "phi", v_phi, "theta", v_theta, "sigma2", get(6352066, v_ll, "sigma2"), "llf", get(6352082, v_ll, "llf"), "aic", v_aic, "bic", v_bic);
    }

    static Object arimaFit(Object v_xs, Object v_p, Object v_d, Object v_q) {
        Object v_m = NOTHING;
        Object v_series = NOTHING;
        v_series = v_xs;
        if (truth(6361009, greater(6361014, v_d, num(0L)))) {
            v_series = StatsSeries.diff(v_xs, v_d);
        }
        if (truth(6364009, equal(6364014, v_q, num(0L)))) {
            v_m = StatsEconometrics.arFit(v_series, v_p);
            if (truth(6366013, isUnknown(6366016, v_m))) {
                return UNKNOWN;
            }
            return record("p", v_p, "d", v_d, "q", v_q, "const", get(6369048, v_m, "const"), "phi", get(6369062, v_m, "phi"), "theta", array(), "sigma2", get(6369088, v_m, "sigma2"), "aic", get(6369103, v_m, "aic"), "bic", get(6369115, v_m, "bic"));
        }
        v_m = StatsEconometrics.armaFit(v_series, v_p, v_q);
        if (truth(6372009, isUnknown(6372012, v_m))) {
            return UNKNOWN;
        }
        return record("p", v_p, "d", v_d, "q", v_q, "const", get(6375044, v_m, "const"), "phi", get(6375058, v_m, "phi"), "theta", get(6375072, v_m, "theta"), "sigma2", get(6375089, v_m, "sigma2"), "aic", get(6375104, v_m, "aic"), "bic", get(6375116, v_m, "bic"));
    }

    static Object armaForecast(Object v_model, Object v_xs, Object v_h) {
        Object v_a = NOTHING;
        Object v_acc = NOTHING;
        Object v_ctx = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_mu = NOTHING;
        Object v_na = NOTHING;
        Object v_out = NOTHING;
        Object v_p = NOTHING;
        Object v_params = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        Object v_res = NOTHING;
        Object v_s = NOTHING;
        Object v_tmat = NOTHING;
        v_p = len(6384013, get(6384022, v_model, "phi"));
        v_q = len(6385013, get(6385022, v_model, "theta"));
        v_params = array();
        v_params = append(6387009, v_params, get(6387029, v_model, "const"));
        v_i = num(0L);
        while (truth(6389009, less(6389017, v_i, v_p))) {
            v_params = append(6390013, v_params, get(6390037, get(6390033, v_model, "phi"), v_i));
            v_i = plus(6391019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(6394009, less(6394017, v_i, v_q))) {
            v_params = append(6395013, v_params, get(6395039, get(6395033, v_model, "theta"), v_i));
            v_i = plus(6396019, v_i, num(1L));
        }
        v_ctx = record("y", v_xs, "p", v_p, "q", v_q);
        v_res = StatsEconometrics.helperArmaLl(v_params, v_ctx);
        if (truth(6400009, isUnknown(6400012, v_res))) {
            return UNKNOWN;
        }
        v_a = get(6403016, v_res, "astate");
        v_tmat = get(6404019, v_res, "tmat");
        v_r = get(6405016, v_res, "r");
        v_mu = get(6406019, v_model, "const");
        v_out = array();
        v_s = num(0L);
        while (truth(6409009, less(6409017, v_s, v_h))) {
            v_out = append(6410013, v_out, plus(6410028, v_mu, get(6410031, v_a, num(0L))));
            v_na = array();
            v_i = num(0L);
            while (truth(6413013, less(6413021, v_i, v_r))) {
                v_acc = num(0L);
                v_j = num(0L);
                while (truth(6416017, less(6416025, v_j, v_r))) {
                    v_acc = plus(6417031, v_acc, times(6417044, get(6417040, get(6417037, v_tmat, v_i), v_j), get(6417047, v_a, v_j)));
                    v_j = plus(6418027, v_j, num(1L));
                }
                v_na = append(6420017, v_na, v_acc);
                v_i = plus(6421023, v_i, num(1L));
            }
            v_a = v_na;
            v_s = plus(6424019, v_s, num(1L));
        }
        return v_out;
    }

    static Object arimaForecast(Object v_model, Object v_xs, Object v_h) {
        Object v_arm = NOTHING;
        Object v_dfc = NOTHING;
        Object v_dser = NOTHING;
        Object v_i = NOTHING;
        Object v_last = NOTHING;
        Object v_out = NOTHING;
        if (truth(6435009, equal(6435020, get(6435017, v_model, "d"), num(0L)))) {
            if (truth(6436013, greater(6436033, len(6436016, get(6436025, v_model, "theta")), num(0L)))) {
                return StatsEconometrics.armaForecast(v_model, v_xs, v_h);
            }
            v_arm = record("const", get(6439033, v_model, "const"), "phi", get(6439051, v_model, "phi"));
            return StatsEconometrics.arForecast(v_arm, v_xs, v_h);
        }
        if (truth(6442009, unequal(6442020, get(6442017, v_model, "d"), num(1L)))) {
            return UNKNOWN;
        }
        v_dser = StatsSeries.diff(v_xs, num(1L));
        if (truth(6446009, greater(6446029, len(6446012, get(6446021, v_model, "theta")), num(0L)))) {
            v_dfc = StatsEconometrics.armaForecast(v_model, v_dser, v_h);
        } else {
            v_arm = record("const", get(6449033, v_model, "const"), "phi", get(6449051, v_model, "phi"));
            v_dfc = StatsEconometrics.arForecast(v_arm, v_dser, v_h);
        }
        if (truth(6452009, isUnknown(6452012, v_dfc))) {
            return UNKNOWN;
        }
        v_out = array();
        v_last = get(6456018, v_xs, minus(6456027, len(6456019, v_xs), num(1L)));
        v_i = num(0L);
        while (truth(6458009, less(6458017, v_i, v_h))) {
            v_last = plus(6459025, v_last, get(6459030, v_dfc, v_i));
            v_out = append(6460013, v_out, v_last);
            v_i = plus(6461019, v_i, num(1L));
        }
        return v_out;
    }

    static Object helperGarchBackcast(Object v_resid) {
        Object v_acc = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_tau = NOTHING;
        Object v_w = NOTHING;
        Object v_wsum = NOTHING;
        v_n = len(6474013, v_resid);
        v_tau = num(75L);
        if (truth(6476009, less(6476014, v_n, v_tau))) {
            v_tau = v_n;
        }
        v_wsum = num(0L);
        v_acc = num(0L);
        v_i = num(0L);
        while (truth(6482009, less(6482017, v_i, v_tau))) {
            v_w = pow(6483017, number("0.94"), v_i);
            v_wsum = plus(6484025, v_wsum, v_w);
            v_acc = plus(6485023, v_acc, times(6485038, times(6485027, v_w, get(6485034, v_resid, v_i)), get(6485045, v_resid, v_i)));
            v_i = plus(6486019, v_i, num(1L));
        }
        return divide(6488020, v_acc, v_wsum);
    }

    static Object helperGarchNegll(Object v_params, Object v_ctx) {
        Object v_alpha = NOTHING;
        Object v_bc = NOTHING;
        Object v_beta = NOTHING;
        Object v_h = NOTHING;
        Object v_i = NOTHING;
        Object v_ll = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_omega = NOTHING;
        Object v_r = NOTHING;
        Object v_resid = NOTHING;
        Object v_t = NOTHING;
        v_r = get(6495016, v_ctx, "r");
        v_mu = get(6496020, v_params, num(0L));
        v_omega = get(6497023, v_params, num(1L));
        v_alpha = get(6498023, v_params, num(2L));
        v_beta = get(6499022, v_params, num(3L));
        if (truth(6500009, atMost(6500018, v_omega, num(0L)))) {
            return pow(6501020, num(10L), num(12L));
        }
        if (truth(6503009, less(6503018, v_alpha, num(0L)))) {
            return pow(6504020, num(10L), num(12L));
        }
        if (truth(6506009, less(6506017, v_beta, num(0L)))) {
            return pow(6507020, num(10L), num(12L));
        }
        if (truth(6509009, atLeast(6509025, plus(6509018, v_alpha, v_beta), num(1L)))) {
            return pow(6510020, num(10L), num(12L));
        }
        v_n = len(6512013, v_r);
        v_resid = array();
        v_i = num(0L);
        while (truth(6515009, less(6515017, v_i, v_n))) {
            v_resid = append(6516013, v_resid, minus(6516032, get(6516028, v_r, v_i), v_mu));
            v_i = plus(6517019, v_i, num(1L));
        }
        v_bc = StatsEconometrics.helperGarchBackcast(v_resid);
        v_h = plus(6520032, plus(6520019, v_omega, times(6520027, v_alpha, v_bc)), times(6520039, v_beta, v_bc));
        v_ll = num(0L);
        v_t = num(0L);
        while (truth(6523009, less(6523017, v_t, v_n))) {
            if (truth(6524013, greater(6524018, v_t, num(0L)))) {
                v_h = plus(6525065, plus(6525027, v_omega, times(6525050, times(6525035, v_alpha, get(6525042, v_resid, minus(6525045, v_t, num(1L)))), get(6525057, v_resid, minus(6525060, v_t, num(1L))))), times(6525072, v_beta, v_h));
            }
            if (truth(6527013, atMost(6527018, v_h, num(0L)))) {
                return pow(6528024, num(10L), num(12L));
            }
            v_ll = minus(6530021, v_ll, times(6530027, number("0.5"), plus(6530054, plus(6530045, log(6530030, times(6530036, num(2L), StatsDistributions.helperPi())), log(6530047, v_h)), divide(6530076, times(6530065, get(6530061, v_resid, v_t), get(6530072, v_resid, v_t)), v_h))));
            v_t = plus(6531019, v_t, num(1L));
        }
        return minus(6533018, num(0L), v_ll);
    }

    static Object garchFit(Object v_r) {
        Object v_aic = NOTHING;
        Object v_bic = NOTHING;
        Object v_ctx = NOTHING;
        Object v_init = NOTHING;
        Object v_kpar = NOTHING;
        Object v_llf = NOTHING;
        Object v_n = NOTHING;
        Object v_pr = NOTHING;
        Object v_res = NOTHING;
        v_n = len(6540013, v_r);
        if (truth(6541009, less(6541014, v_n, num(8L)))) {
            return UNKNOWN;
        }
        v_ctx = record("r", v_r);
        v_init = array(mean(6545017, v_r), number("0.1"), number("0.1"), number("0.8"));
        v_res = StatsOptimization.optimize(FN__garch_negll, v_init, record("max_iter", num(8000L), "tol", pow(6546067, num(10L), num(-10L))), v_ctx);
        if (truth(6547009, isUnknown(6547012, v_res))) {
            return UNKNOWN;
        }
        v_pr = get(6550017, v_res, "params");
        v_llf = minus(6551017, num(0L), get(6551022, v_res, "value"));
        v_kpar = num(4L);
        v_aic = plus(6553024, times(6553018, num(-2L), v_llf), times(6553028, num(2L), v_kpar));
        v_bic = plus(6554024, times(6554018, num(-2L), v_llf), times(6554033, log(6554026, v_n), v_kpar));
        return record("mu", get(6555024, v_pr, num(0L)), "omega", get(6555038, v_pr, num(1L)), "alpha", get(6555052, v_pr, num(2L)), "beta", get(6555065, v_pr, num(3L)), "persistence", plus(6555089, get(6555085, v_pr, num(2L)), get(6555093, v_pr, num(3L))), "llf", v_llf, "aic", v_aic, "bic", v_bic);
    }

    static Object helperOlsDesign(Object v_bigx, Object v_y) {
        Object v_beta = NOTHING;
        Object v_e = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_resid = NOTHING;
        Object v_rss = NOTHING;
        Object v_xt = NOTHING;
        Object v_xtxinv = NOTHING;
        v_n = len(6573013, v_bigx);
        if (truth(6574009, equal(6574014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_k = len(6577013, get(6577021, v_bigx, num(0L)));
        if (truth(6578009, atMost(6578014, v_n, v_k))) {
            return UNKNOWN;
        }
        v_xt = matrixMatTranspose(6581014, v_bigx);
        v_xtxinv = matrixMatInverse(6582018, matrixMatMul(6582037, v_xt, v_bigx));
        if (truth(6583009, isUnknown(6583012, v_xtxinv))) {
            return UNKNOWN;
        }
        v_beta = matrixMatVec(6586016, v_xtxinv, matrixMatVec(6586039, v_xt, v_y));
        v_fitted = matrixMatVec(6587018, v_bigx, v_beta);
        v_resid = array();
        v_rss = num(0L);
        v_i = num(0L);
        while (truth(6591009, less(6591017, v_i, v_n))) {
            v_e = minus(6592022, get(6592018, v_y, v_i), get(6592030, v_fitted, v_i));
            v_resid = append(6593013, v_resid, v_e);
            v_rss = plus(6594023, v_rss, times(6594027, v_e, v_e));
            v_i = plus(6595019, v_i, num(1L));
        }
        return record("beta", v_beta, "xtxinv", v_xtxinv, "resid", v_resid, "fitted", v_fitted, "rss", v_rss, "n", v_n, "k", v_k);
    }

    static Object durbinWatson(Object v_resid) {
        Object v_d = NOTHING;
        Object v_den = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_num = NOTHING;
        v_n = len(6605013, v_resid);
        if (truth(6606009, less(6606014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_num = num(0L);
        v_den = times(6610024, get(6610020, v_resid, num(0L)), get(6610031, v_resid, num(0L)));
        v_i = num(1L);
        while (truth(6612009, less(6612017, v_i, v_n))) {
            v_d = minus(6613026, get(6613022, v_resid, v_i), get(6613033, v_resid, minus(6613036, v_i, num(1L))));
            v_num = plus(6614023, v_num, times(6614027, v_d, v_d));
            v_den = plus(6615023, v_den, times(6615034, get(6615030, v_resid, v_i), get(6615041, v_resid, v_i)));
            v_i = plus(6616019, v_i, num(1L));
        }
        if (truth(6618009, equal(6618016, v_den, num(0L)))) {
            return UNKNOWN;
        }
        return divide(6621020, v_num, v_den);
    }

    static Object ljungBox(Object v_xs, Object v_lags) {
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        v_n = len(6629013, v_xs);
        if (truth(6630009, less(6630017, v_lags, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(6633009, atLeast(6633017, v_lags, v_n))) {
            return UNKNOWN;
        }
        v_r = StatsSeries.acf(v_xs, v_lags);
        if (truth(6637009, isUnknown(6637012, v_r))) {
            return UNKNOWN;
        }
        v_q = num(0L);
        v_k = num(1L);
        while (truth(6642009, atMost(6642017, v_k, v_lags))) {
            v_q = plus(6643019, v_q, divide(6643033, times(6643026, get(6643022, v_r, v_k), get(6643029, v_r, v_k)), minus(6643038, v_n, v_k)));
            v_k = plus(6644019, v_k, num(1L));
        }
        v_q = times(6646025, times(6646015, v_n, plus(6646020, v_n, num(2L))), v_q);
        return record("statistic", v_q, "df", v_lags, "p_value", minus(6647053, num(1L), StatsDistributions.chi2Cdf(v_q, v_lags)));
    }

    static Object archLm(Object v_resid, Object v_lags) {
        Object v_bigx = NOTHING;
        Object v_d = NOTHING;
        Object v_dbar = NOTHING;
        Object v_dep = NOTHING;
        Object v_e2 = NOTHING;
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_lm = NOTHING;
        Object v_n = NOTHING;
        Object v_nobs = NOTHING;
        Object v_r = NOTHING;
        Object v_r2 = NOTHING;
        Object v_row = NOTHING;
        Object v_t = NOTHING;
        Object v_tss = NOTHING;
        v_n = len(6655013, v_resid);
        if (truth(6656009, less(6656017, v_lags, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(6659009, atMost(6659014, v_n, plus(6659026, times(6659019, num(2L), v_lags), num(1L))))) {
            return UNKNOWN;
        }
        v_e2 = array();
        v_i = num(0L);
        while (truth(6664009, less(6664017, v_i, v_n))) {
            v_e2 = append(6665013, v_e2, times(6665033, get(6665029, v_resid, v_i), get(6665040, v_resid, v_i)));
            v_i = plus(6666019, v_i, num(1L));
        }
        v_nobs = minus(6668018, v_n, v_lags);
        v_dep = array();
        v_bigx = array();
        v_r = num(0L);
        while (truth(6672009, less(6672017, v_r, v_nobs))) {
            v_t = plus(6673022, v_lags, v_r);
            v_dep = append(6674013, v_dep, get(6674027, v_e2, v_t));
            v_row = array(num(1L));
            v_j = num(1L);
            while (truth(6677013, atMost(6677021, v_j, v_lags))) {
                v_row = append(6678017, v_row, get(6678031, v_e2, minus(6678034, v_t, v_j)));
                v_j = plus(6679023, v_j, num(1L));
            }
            v_bigx = append(6681013, v_bigx, v_row);
            v_r = plus(6682019, v_r, num(1L));
        }
        v_fit = StatsEconometrics.helperOlsDesign(v_bigx, v_dep);
        if (truth(6685009, isUnknown(6685012, v_fit))) {
            return UNKNOWN;
        }
        v_dbar = mean(6688016, v_dep);
        v_tss = num(0L);
        v_i = num(0L);
        while (truth(6691009, less(6691017, v_i, v_nobs))) {
            v_d = minus(6692024, get(6692020, v_dep, v_i), v_dbar);
            v_tss = plus(6693023, v_tss, times(6693027, v_d, v_d));
            v_i = plus(6694019, v_i, num(1L));
        }
        if (truth(6696009, equal(6696016, v_tss, num(0L)))) {
            return UNKNOWN;
        }
        v_r2 = minus(6699016, num(1L), divide(6699026, get(6699021, v_fit, "rss"), v_tss));
        v_lm = times(6700019, v_nobs, v_r2);
        return record("statistic", v_lm, "df", v_lags, "p_value", minus(6701054, num(1L), StatsDistributions.chi2Cdf(v_lm, v_lags)));
    }

    static Object breuschPagan(Object v_resid, Object v_xs) {
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_d = NOTHING;
        Object v_df = NOTHING;
        Object v_e2 = NOTHING;
        Object v_ebar = NOTHING;
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_lm = NOTHING;
        Object v_n = NOTHING;
        Object v_tss = NOTHING;
        v_n = len(6709013, v_resid);
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(6711009, isUnknown(6711012, v_cols))) {
            return UNKNOWN;
        }
        v_e2 = array();
        v_i = num(0L);
        while (truth(6716009, less(6716017, v_i, v_n))) {
            v_e2 = append(6717013, v_e2, times(6717033, get(6717029, v_resid, v_i), get(6717040, v_resid, v_i)));
            v_i = plus(6718019, v_i, num(1L));
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_fit = StatsEconometrics.helperOlsDesign(v_bigx, v_e2);
        if (truth(6722009, isUnknown(6722012, v_fit))) {
            return UNKNOWN;
        }
        v_ebar = mean(6725016, v_e2);
        v_tss = num(0L);
        v_i = num(0L);
        while (truth(6728009, less(6728017, v_i, v_n))) {
            v_d = minus(6729023, get(6729019, v_e2, v_i), v_ebar);
            v_tss = plus(6730023, v_tss, times(6730027, v_d, v_d));
            v_i = plus(6731019, v_i, num(1L));
        }
        if (truth(6733009, equal(6733016, v_tss, num(0L)))) {
            return UNKNOWN;
        }
        v_df = len(6736014, v_cols);
        v_lm = times(6737016, v_n, minus(6737021, num(1L), divide(6737031, get(6737026, v_fit, "rss"), v_tss)));
        return record("statistic", v_lm, "df", v_df, "p_value", minus(6738052, num(1L), StatsDistributions.chi2Cdf(v_lm, v_df)));
    }

    static Object helperMackinnonp(Object v_stat, Object v_trend) {
        Object v_coef = NOTHING;
        Object v_large = NOTHING;
        Object v_maxs = NOTHING;
        Object v_mins = NOTHING;
        Object v_p = NOTHING;
        Object v_small = NOTHING;
        Object v_star = NOTHING;
        Object v_val = NOTHING;
        Object v_xp = NOTHING;
        v_maxs = num(0L);
        v_mins = num(0L);
        v_star = num(0L);
        v_small = array();
        v_large = array();
        if (truth(6750009, equal(6750018, v_trend, "n"))) {
            v_maxs = pow(6751020, num(10L), num(30L));
            v_mins = number("-19.04");
            v_star = number("-1.04");
            v_small = array(number("0.6344"), number("1.2378"), number("0.032496"));
            v_large = array(number("0.4797"), number("0.93557"), number("-0.06999"), number("0.033066"));
        }
        if (truth(6757009, equal(6757018, v_trend, "c"))) {
            v_maxs = number("2.74");
            v_mins = number("-18.83");
            v_star = number("-1.61");
            v_small = array(number("2.1659"), number("1.4412"), number("0.038269"));
            v_large = array(number("1.7339"), number("0.93202"), number("-0.12745"), number("-0.010368"));
        }
        if (truth(6764009, equal(6764018, v_trend, "ct"))) {
            v_maxs = number("0.7");
            v_mins = number("-16.18");
            v_star = number("-2.89");
            v_small = array(number("3.2512"), number("1.6047"), number("0.049588"));
            v_large = array(number("2.5261"), number("0.61654"), number("-0.37956"), number("-0.060285"));
        }
        if (truth(6771009, equal(6771023, len(6771012, v_small), num(0L)))) {
            return UNKNOWN;
        }
        if (truth(6774009, greater(6774017, v_stat, v_maxs))) {
            return num(1L);
        }
        if (truth(6777009, less(6777017, v_stat, v_mins))) {
            return num(0L);
        }
        v_coef = v_large;
        if (truth(6781009, atMost(6781017, v_stat, v_star))) {
            v_coef = v_small;
        }
        v_val = num(0L);
        v_xp = num(1L);
        v_p = num(0L);
        while (truth(6787009, less(6787017, v_p, len(6787019, v_coef)))) {
            v_val = plus(6788023, v_val, times(6788033, get(6788029, v_coef, v_p), v_xp));
            v_xp = times(6789021, v_xp, v_stat);
            v_p = plus(6790019, v_p, num(1L));
        }
        return StatsDistributions.helperNormCdfStd(v_val);
    }

    static Object helperMackinnoncrit(Object v_trend, Object v_nobs, Object v_idx) {
        Object v_b = NOTHING;
        Object v_rows = NOTHING;
        Object v_t = NOTHING;
        v_rows = array();
        if (truth(6800009, equal(6800018, v_trend, "n"))) {
            v_rows = array(array(number("-2.56574"), number("-2.2358"), number("-3.627"), num(0L)), array(number("-1.941"), number("-0.2686"), number("-3.365"), number("31.223")), array(number("-1.61682"), number("0.2656"), number("-2.714"), number("25.364")));
        }
        if (truth(6803009, equal(6803018, v_trend, "c"))) {
            v_rows = array(array(number("-3.43035"), number("-6.5393"), number("-16.786"), number("-79.433")), array(number("-2.86154"), number("-2.8903"), number("-4.234"), number("-40.04")), array(number("-2.56677"), number("-1.5384"), number("-2.809"), num(0L)));
        }
        if (truth(6806009, equal(6806018, v_trend, "ct"))) {
            v_rows = array(array(number("-3.95877"), number("-9.0531"), number("-28.428"), number("-134.155")), array(number("-3.41049"), number("-4.3904"), number("-9.036"), number("-45.374")), array(number("-3.12705"), number("-2.5856"), number("-3.925"), number("-22.38")));
        }
        if (truth(6809009, equal(6809022, len(6809012, v_rows), num(0L)))) {
            return UNKNOWN;
        }
        v_b = get(6812017, v_rows, v_idx);
        v_t = v_nobs;
        return plus(6814049, plus(6814032, plus(6814021, get(6814017, v_b, num(0L)), divide(6814028, get(6814024, v_b, num(1L)), v_t)), divide(6814039, get(6814035, v_b, num(2L)), times(6814044, v_t, v_t))), divide(6814056, get(6814052, v_b, num(3L)), times(6814065, times(6814061, v_t, v_t), v_t)));
    }

    static Object adfTest(Object v_xs, Object v_lags, Object v_trend) {
        Object v_bigx = NOTHING;
        Object v_dep = NOTHING;
        Object v_dof = NOTHING;
        Object v_dy = NOTHING;
        Object v_fit = NOTHING;
        Object v_j = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_nobs = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_sigma2 = NOTHING;
        Object v_t = NOTHING;
        Object v_tstat = NOTHING;
        Object v_v = NOTHING;
        v_n = len(6824013, v_xs);
        if (truth(6825009, less(6825017, v_lags, num(0L)))) {
            return UNKNOWN;
        }
        v_dy = StatsSeries.diff(v_xs, num(1L));
        v_m = len(6829013, v_dy);
        v_nobs = minus(6830018, v_m, v_lags);
        if (truth(6831009, less(6831017, v_nobs, num(3L)))) {
            return UNKNOWN;
        }
        v_dep = array();
        v_bigx = array();
        v_r = num(0L);
        while (truth(6837009, less(6837017, v_r, v_nobs))) {
            v_t = plus(6838022, v_lags, v_r);
            v_row = array(get(6839022, v_xs, plus(6839028, v_lags, v_r)));
            v_dep = append(6840013, v_dep, get(6840027, v_dy, v_t));
            v_j = num(1L);
            while (truth(6842013, atMost(6842021, v_j, v_lags))) {
                v_row = append(6843017, v_row, get(6843031, v_dy, minus(6843034, v_t, v_j)));
                v_j = plus(6844023, v_j, num(1L));
            }
            if (truth(6846013, equal(6846022, v_trend, "c"))) {
                v_row = append(6847017, v_row, num(1L));
            }
            if (truth(6849013, equal(6849022, v_trend, "ct"))) {
                v_row = append(6850017, v_row, num(1L));
                v_row = append(6851017, v_row, plus(6851031, v_r, num(1L)));
            }
            v_bigx = append(6853013, v_bigx, v_row);
            v_r = plus(6854019, v_r, num(1L));
        }
        v_fit = StatsEconometrics.helperOlsDesign(v_bigx, v_dep);
        if (truth(6857009, isUnknown(6857012, v_fit))) {
            return UNKNOWN;
        }
        v_dof = minus(6860020, v_nobs, get(6860025, v_fit, "k"));
        if (truth(6861009, atMost(6861016, v_dof, num(0L)))) {
            return UNKNOWN;
        }
        v_sigma2 = divide(6864026, get(6864021, v_fit, "rss"), v_dof);
        v_v = times(6865020, v_sigma2, get(6865035, get(6865032, get(6865025, v_fit, "xtxinv"), num(0L)), num(0L)));
        if (truth(6866009, atMost(6866014, v_v, num(0L)))) {
            return UNKNOWN;
        }
        v_tstat = divide(6869029, get(6869025, get(6869020, v_fit, "beta"), num(0L)), sqrt(6869031, v_v));
        return record("statistic", v_tstat, "p_value", StatsEconometrics.helperMackinnonp(v_tstat, v_trend), "lags", v_lags, "nobs", v_nobs, "trend", v_trend, "crit_1", StatsEconometrics.helperMackinnoncrit(v_trend, v_nobs, num(0L)), "crit_5", StatsEconometrics.helperMackinnoncrit(v_trend, v_nobs, num(1L)), "crit_10", StatsEconometrics.helperMackinnoncrit(v_trend, v_nobs, num(2L)));
    }

    static Object neweyWest(Object v_y, Object v_xs, Object v_maxlags) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_e = NOTHING;
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_l = NOTHING;
        Object v_meat = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_row = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_t = NOTHING;
        Object v_vv = NOTHING;
        Object v_w = NOTHING;
        Object v_xtxinv = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_n = len(6879013, v_y);
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(6881009, isUnknown(6881012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(6884023, len(6884013, v_cols), num(1L));
        if (truth(6885009, atMost(6885014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_fit = StatsEconometrics.helperOlsDesign(v_bigx, v_y);
        if (truth(6890009, isUnknown(6890012, v_fit))) {
            return UNKNOWN;
        }
        v_e = get(6893016, v_fit, "resid");
        v_meat = array();
        v_a = num(0L);
        while (truth(6896009, less(6896017, v_a, v_p))) {
            v_row = array();
            v_b = num(0L);
            while (truth(6899013, less(6899021, v_b, v_p))) {
                v_row = append(6900017, v_row, num(0L));
                v_b = plus(6901023, v_b, num(1L));
            }
            v_meat = append(6903013, v_meat, v_row);
            v_a = plus(6904019, v_a, num(1L));
        }
        v_i = num(0L);
        while (truth(6908009, less(6908017, v_i, v_n))) {
            v_a = num(0L);
            while (truth(6910013, less(6910021, v_a, v_p))) {
                v_b = num(0L);
                while (truth(6912017, less(6912025, v_b, v_p))) {
                    v_meat = set(6913021, v_meat, plus(6913045, get(6913041, get(6913038, v_meat, v_a), v_b), times(6913078, times(6913071, times(6913058, get(6913054, get(6913051, v_bigx, v_i), v_a), get(6913067, get(6913064, v_bigx, v_i), v_b)), get(6913074, v_e, v_i)), get(6913081, v_e, v_i))), v_a, v_b);
                    v_b = plus(6914027, v_b, num(1L));
                }
                v_a = plus(6916023, v_a, num(1L));
            }
            v_i = plus(6918019, v_i, num(1L));
        }
        v_l = num(1L);
        while (truth(6922009, atMost(6922017, v_l, v_maxlags))) {
            v_w = minus(6923019, num(1L), divide(6923023, v_l, plus(6923034, v_maxlags, num(1L))));
            v_t = v_l;
            while (truth(6925013, less(6925021, v_t, v_n))) {
                v_a = num(0L);
                while (truth(6927017, less(6927025, v_a, v_p))) {
                    v_b = num(0L);
                    while (truth(6929021, less(6929029, v_b, v_p))) {
                        v_meat = set(6930025, v_meat, plus(6930049, get(6930045, get(6930042, v_meat, v_a), v_b), times(6930122, times(6930115, times(6930053, v_w, plus(6930084, times(6930067, get(6930063, get(6930060, v_bigx, v_t), v_a), get(6930080, get(6930073, v_bigx, minus(6930076, v_t, v_l)), v_b)), times(6930101, get(6930097, get(6930090, v_bigx, minus(6930093, v_t, v_l)), v_a), get(6930110, get(6930107, v_bigx, v_t), v_b)))), get(6930118, v_e, v_t)), get(6930125, v_e, minus(6930128, v_t, v_l)))), v_a, v_b);
                        v_b = plus(6931031, v_b, num(1L));
                    }
                    v_a = plus(6933027, v_a, num(1L));
                }
                v_t = plus(6935023, v_t, num(1L));
            }
            v_l = plus(6937019, v_l, num(1L));
        }
        v_xtxinv = get(6939021, v_fit, "xtxinv");
        v_cov = matrixMatMul(6940015, matrixMatMul(6940030, v_xtxinv, v_meat), v_xtxinv);
        v_beta = get(6941019, v_fit, "beta");
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(6946009, less(6946017, v_j, v_p))) {
            v_vv = get(6947024, get(6947021, v_cov, v_j), v_j);
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(6951013, atLeast(6951019, v_vv, num(0L)))) {
                v_se = sqrt(6952022, v_vv);
                if (truth(6953017, greater(6953023, v_se, num(0L)))) {
                    v_zv = divide(6954034, get(6954030, v_beta, v_j), v_se);
                    v_pv = times(6955028, num(2L), minus(6955033, num(1L), StatsDistributions.helperNormCdfStd(abs(6955049, v_zv))));
                }
            }
            v_ses = append(6958013, v_ses, v_se);
            v_zvals = append(6959013, v_zvals, v_zv);
            v_pvals = append(6960013, v_pvals, v_pv);
            v_j = plus(6961019, v_j, num(1L));
        }
        return record("coefficients", v_beta, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals, "cov", v_cov, "cov_type", "HAC", "maxlags", v_maxlags, "fitted", get(6963145, v_fit, "fitted"), "residuals", v_e, "n", v_n, "df", minus(6963180, v_n, v_p));
    }

}
