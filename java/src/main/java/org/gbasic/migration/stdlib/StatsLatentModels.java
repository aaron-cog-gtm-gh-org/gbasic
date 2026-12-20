package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsLatentModels {
    private StatsLatentModels() {}

    static Object factorAnalysis(Object v_cols, Object v_spec) {
        Object v_a = NOTHING;
        Object v_best = NOTHING;
        Object v_c = NOTHING;
        Object v_comm = NOTHING;
        Object v_converged = NOTHING;
        Object v_d = NOTHING;
        Object v_delta = NOTHING;
        Object v_eig = NOTHING;
        Object v_ev = NOTHING;
        Object v_evals = NOTHING;
        Object v_f = NOTHING;
        Object v_h = NOTHING;
        Object v_heywood = NOTHING;
        Object v_i = NOTHING;
        Object v_it = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_key = NOTHING;
        Object v_kv = NOTHING;
        Object v_loadings = NOTHING;
        Object v_maxit = NOTHING;
        Object v_n = NOTHING;
        Object v_newc = NOTHING;
        Object v_nf = NOTHING;
        Object v_note = NOTHING;
        Object v_order = NOTHING;
        Object v_r = NOTHING;
        Object v_rotate = NOTHING;
        Object v_rotated = NOTHING;
        Object v_row = NOTHING;
        Object v_rr = NOTHING;
        Object v_sc = NOTHING;
        Object v_ss = NOTHING;
        Object v_uniq = NOTHING;
        Object v_v = NOTHING;
        Object v_varexp = NOTHING;
        if (truth(8223009, (switch (logic(8223031, not(8223012, isArray(8223016, v_cols)))) { case 1 -> true; case 0 -> logicalValue(8223031, equal(8223044, len(8223034, v_cols), num(0L))); default -> unknownLogical(8223031, equal(8223044, len(8223034, v_cols), num(0L)), true); }))) {
            return record("ok", false, "message", "factor_analysis: no variables");
        }
        if (truth(8226009, not(8226012, isArray(8226016, get(8226029, v_cols, num(0L)))))) {
            return record("ok", false, "message", "factor_analysis expects an array of columns");
        }
        v_k = len(8229013, v_cols);
        v_n = len(8230013, get(8230021, v_cols, num(0L)));
        for (Object item_8231009 : iterable(8231009, v_cols)) {
            v_c = item_8231009;
            if (truth(8232013, unequal(8232023, len(8232016, v_c), v_n))) {
                return record("ok", false, "message", "factor_analysis: columns differ in length");
            }
        }
        if (truth(8236009, less(8236014, v_k, num(3L)))) {
            return record("ok", false, "message", plus(8237094, "factor_analysis: needs at least 3 variables, got ", string(8237096, v_k)));
        }
        if (truth(8239009, less(8239014, v_n, v_k))) {
            return record("ok", false, "message", plus(8240109, plus(8240097, plus(8240074, plus(8240062, "factor_analysis: ", string(8240064, v_n)), " observations for "), string(8240099, v_k)), " variables; a correlation matrix that size is not estimable"));
        }
        v_nf = num(1L);
        if (truth(8244009, has(8244012, v_spec, "factors"))) {
            v_nf = get(8245022, v_spec, "factors");
        }
        if (truth(8247009, (switch (logic(8247019, less(8247015, v_nf, num(1L)))) { case 1 -> true; case 0 -> logicalValue(8247019, atLeast(8247025, v_nf, v_k)); default -> unknownLogical(8247019, atLeast(8247025, v_nf, v_k), true); }))) {
            return record("ok", false, "message", plus(8248116, plus(8248104, plus(8248085, plus(8248072, "factor_analysis: asked for ", string(8248074, v_nf)), " factors from "), string(8248106, v_k)), " variables; a factor model needs fewer factors than variables"));
        }
        v_maxit = num(50L);
        if (truth(8251009, has(8251012, v_spec, "max_iter"))) {
            v_maxit = get(8252025, v_spec, "max_iter");
        }
        v_rotate = true;
        if (truth(8255009, has(8255012, v_spec, "rotate"))) {
            v_rotate = get(8256026, v_spec, "rotate");
        }
        v_r = StatsSurvival.helperCorrMatrix(v_cols);
        v_comm = array();
        v_i = num(0L);
        while (truth(8265009, less(8265017, v_i, v_k))) {
            v_best = num(0L);
            v_j = num(0L);
            while (truth(8268013, less(8268021, v_j, v_k))) {
                if (truth(8269017, unequal(8269022, v_i, v_j))) {
                    v_a = abs(8270025, get(8270033, get(8270030, v_r, v_i), v_j));
                    if (truth(8271021, greater(8271026, v_a, v_best))) {
                        v_best = v_a;
                    }
                }
                v_j = plus(8275023, v_j, num(1L));
            }
            v_comm = append(8277013, v_comm, v_best);
            v_i = plus(8278019, v_i, num(1L));
        }
        v_loadings = array();
        v_evals = array();
        v_it = num(0L);
        v_converged = false;
        while (truth(8285009, (switch (logic(8285026, less(8285018, v_it, v_maxit))) { case 0 -> false; case 1 -> logicalValue(8285026, not(8285030, v_converged)); default -> unknownLogical(8285026, not(8285030, v_converged), false); }))) {
            v_rr = array();
            v_i = num(0L);
            while (truth(8290013, less(8290021, v_i, v_k))) {
                v_row = array();
                v_j = num(0L);
                while (truth(8293017, less(8293025, v_j, v_k))) {
                    if (truth(8294021, equal(8294026, v_i, v_j))) {
                        v_row = append(8295025, v_row, get(8295041, v_comm, v_i));
                    } else {
                        v_row = append(8297025, v_row, get(8297041, get(8297038, v_r, v_i), v_j));
                    }
                    v_j = plus(8299027, v_j, num(1L));
                }
                v_rr = append(8301017, v_rr, v_row);
                v_i = plus(8302023, v_i, num(1L));
            }
            v_eig = StatsMultivariate.helperJacobiEigen(v_rr);
            v_order = array();
            v_i = num(0L);
            while (truth(8309013, less(8309021, v_i, v_k))) {
                v_order = append(8310017, v_order, v_i);
                v_i = plus(8311023, v_i, num(1L));
            }
            v_i = num(1L);
            while (truth(8314013, less(8314021, v_i, v_k))) {
                v_key = get(8315028, v_order, v_i);
                v_kv = get(8316032, get(8316025, v_eig, "values"), v_key);
                v_j = minus(8317023, v_i, num(1L));
                while (truth(8318017, (switch (logic(8318030, atLeast(8318025, v_j, num(0L)))) { case 0 -> false; case 1 -> logicalValue(8318030, less(8318055, get(8318044, get(8318037, v_eig, "values"), get(8318050, v_order, v_j)), v_kv)); default -> unknownLogical(8318030, less(8318055, get(8318044, get(8318037, v_eig, "values"), get(8318050, v_order, v_j)), v_kv), false); }))) {
                    v_order = set(8319021, v_order, get(8319041, v_order, v_j), plus(8319029, v_j, num(1L)));
                    v_j = minus(8320027, v_j, num(1L));
                }
                v_order = set(8322017, v_order, v_key, plus(8322025, v_j, num(1L)));
                v_i = plus(8323023, v_i, num(1L));
            }
            v_loadings = array();
            v_evals = array();
            v_i = num(0L);
            while (truth(8329013, less(8329021, v_i, v_k))) {
                v_loadings = append(8330017, v_loadings, array());
                v_i = plus(8331023, v_i, num(1L));
            }
            v_f = num(0L);
            while (truth(8334013, less(8334021, v_f, v_nf))) {
                v_ev = get(8335032, get(8335025, v_eig, "values"), get(8335038, v_order, v_f));
                v_evals = append(8336017, v_evals, v_ev);
                v_sc = num(0L);
                if (truth(8338017, greater(8338023, v_ev, num(0L)))) {
                    v_sc = sqrt(8339026, v_ev);
                }
                v_v = num(0L);
                while (truth(8342017, less(8342025, v_v, v_k))) {
                    v_loadings = set(8343021, v_loadings, get(8343043, v_loadings, v_v), v_v);
                    v_loadings = appendAt(8349021, v_loadings, times(8349066, get(8349062, get(8349052, get(8349044, v_eig, "vectors"), get(8349058, v_order, v_f)), v_v), v_sc), v_v);
                    v_v = plus(8350027, v_v, num(1L));
                }
                v_f = plus(8352023, v_f, num(1L));
            }
            v_newc = array();
            v_delta = num(0L);
            v_v = num(0L);
            while (truth(8359013, less(8359021, v_v, v_k))) {
                v_h = num(0L);
                v_f = num(0L);
                while (truth(8362017, less(8362025, v_f, v_nf))) {
                    v_h = plus(8363027, v_h, times(8363044, get(8363040, get(8363037, v_loadings, v_v), v_f), get(8363057, get(8363054, v_loadings, v_v), v_f)));
                    v_f = plus(8364027, v_f, num(1L));
                }
                v_newc = append(8366017, v_newc, v_h);
                v_d = abs(8367021, minus(8367027, v_h, get(8367033, v_comm, v_v)));
                if (truth(8368017, greater(8368022, v_d, v_delta))) {
                    v_delta = v_d;
                }
                v_v = plus(8371023, v_v, num(1L));
            }
            v_comm = v_newc;
            if (truth(8374013, less(8374022, v_delta, number("0.0001")))) {
                v_converged = true;
            }
            v_it = plus(8377021, v_it, num(1L));
        }
        v_heywood = num(0L);
        for (Object item_8386009 : iterable(8386009, v_comm)) {
            v_h = item_8386009;
            if (truth(8387013, atLeast(8387018, v_h, num(1L)))) {
                v_heywood = plus(8388035, v_heywood, num(1L));
            }
        }
        v_rotated = false;
        if (truth(8393009, (switch (logic(8393019, v_rotate)) { case 0 -> false; case 1 -> logicalValue(8393019, greater(8393026, v_nf, num(1L))); default -> unknownLogical(8393019, greater(8393026, v_nf, num(1L)), false); }))) {
            v_loadings = StatsLatentModels.helperVarimax(v_loadings, v_nf);
            v_rotated = true;
        }
        v_uniq = array();
        v_varexp = array();
        v_f = num(0L);
        while (truth(8401009, less(8401017, v_f, v_nf))) {
            v_ss = num(0L);
            v_v = num(0L);
            while (truth(8404013, less(8404021, v_v, v_k))) {
                v_ss = plus(8405025, v_ss, times(8405042, get(8405038, get(8405035, v_loadings, v_v), v_f), get(8405055, get(8405052, v_loadings, v_v), v_f)));
                v_v = plus(8406023, v_v, num(1L));
            }
            v_varexp = append(8408013, v_varexp, times(8408035, divide(8408031, v_ss, v_k), num(100L)));
            v_f = plus(8409019, v_f, num(1L));
        }
        v_v = num(0L);
        while (truth(8412009, less(8412017, v_v, v_k))) {
            v_uniq = append(8413013, v_uniq, minus(8413028, num(1L), get(8413034, v_comm, v_v)));
            v_v = plus(8414019, v_v, num(1L));
        }
        v_note = "";
        if (truth(8418009, greater(8418020, v_heywood, num(0L)))) {
            v_note = plus(8419036, string(8419020, v_heywood), " variable(s) have a communality of 1 or more (a Heywood case): the model is misspecified, usually too many factors for too few variables");
        }
        return record("ok", true, "loadings", v_loadings, "communalities", v_comm, "uniquenesses", v_uniq, "eigenvalues", v_evals, "variance_explained", v_varexp, "n_factors", v_nf, "iterations", v_it, "converged", v_converged, "rotated", v_rotated, "heywood", v_heywood, "note", v_note, "message", "");
    }

    static Object helperQuarterAngle(Object v_a, Object v_b) {
        Object v_c2 = NOTHING;
        Object v_c4 = NOTHING;
        Object v_ct = NOTHING;
        Object v_r = NOTHING;
        Object v_s4 = NOTHING;
        Object v_sgn = NOTHING;
        v_r = sqrt(8450013, plus(8450024, times(8450020, v_a, v_a), times(8450028, v_b, v_b)));
        if (truth(8451009, equal(8451014, v_r, num(0L)))) {
            return record("c", num(1L), "s", num(0L));
        }
        v_ct = divide(8454016, v_b, v_r);
        if (truth(8455009, greater(8455015, v_ct, num(1L)))) {
            v_ct = num(1L);
        }
        if (truth(8458009, less(8458015, v_ct, num(-1L)))) {
            v_ct = num(-1L);
        }
        v_sgn = num(1L);
        if (truth(8462009, less(8462014, v_a, num(0L)))) {
            v_sgn = num(-1L);
        }
        v_c2 = sqrt(8465014, divide(8465028, plus(8465022, num(1L), v_ct), num(2L)));
        v_c4 = sqrt(8466014, divide(8466028, plus(8466022, num(1L), v_c2), num(2L)));
        v_s4 = times(8467018, v_sgn, sqrt(8467020, divide(8467034, minus(8467028, num(1L), v_c2), num(2L))));
        return record("c", v_c4, "s", v_s4);
    }

    static Object helperVarimax(Object v_loadings, Object v_nf) {
        Object v_aa = NOTHING;
        Object v_ang = NOTHING;
        Object v_bb = NOTHING;
        Object v_k = NOTHING;
        Object v_lam = NOTHING;
        Object v_moved = NOTHING;
        Object v_p = NOTHING;
        Object v_q = NOTHING;
        Object v_sa = NOTHING;
        Object v_sb = NOTHING;
        Object v_sc = NOTHING;
        Object v_sd = NOTHING;
        Object v_sweep = NOTHING;
        Object v_t = NOTHING;
        Object v_u = NOTHING;
        Object v_v = NOTHING;
        Object v_x = NOTHING;
        Object v_y = NOTHING;
        v_k = len(8472013, v_loadings);
        v_lam = v_loadings;
        v_sweep = num(0L);
        while (truth(8475009, less(8475021, v_sweep, num(100L)))) {
            v_moved = num(0L);
            v_p = num(0L);
            while (truth(8478013, less(8478021, v_p, minus(8478026, v_nf, num(1L))))) {
                v_q = plus(8479023, v_p, num(1L));
                while (truth(8480017, less(8480025, v_q, v_nf))) {
                    v_sa = num(0L);
                    v_sb = num(0L);
                    v_sc = num(0L);
                    v_sd = num(0L);
                    v_v = num(0L);
                    while (truth(8493021, less(8493029, v_v, v_k))) {
                        v_x = get(8494035, get(8494032, v_lam, v_v), v_p);
                        v_y = get(8495035, get(8495032, v_lam, v_v), v_q);
                        v_u = minus(8496035, times(8496031, v_x, v_x), times(8496039, v_y, v_y));
                        v_t = times(8497035, times(8497031, num(2L), v_x), v_y);
                        v_sa = plus(8498033, v_sa, v_u);
                        v_sb = plus(8499033, v_sb, v_t);
                        v_sc = minus(8500041, plus(8500033, v_sc, times(8500037, v_u, v_u)), times(8500045, v_t, v_t));
                        v_sd = plus(8501033, v_sd, times(8501041, times(8501037, num(2L), v_u), v_t));
                        v_v = plus(8502031, v_v, num(1L));
                    }
                    v_aa = minus(8504029, v_sd, divide(8504043, times(8504038, times(8504033, num(2L), v_sa), v_sb), v_k));
                    v_bb = minus(8505029, v_sc, divide(8505051, minus(8505040, times(8505035, v_sa, v_sa), times(8505045, v_sb, v_sb)), v_k));
                    v_ang = StatsLatentModels.helperQuarterAngle(v_aa, v_bb);
                    if (truth(8507021, greater(8507035, abs(8507024, get(8507031, v_ang, "s")), number("0.000001")))) {
                        v_moved = plus(8508039, v_moved, num(1L));
                        v_v = num(0L);
                        while (truth(8510025, less(8510033, v_v, v_k))) {
                            v_x = get(8511039, get(8511036, v_lam, v_v), v_p);
                            v_y = get(8512039, get(8512036, v_lam, v_v), v_q);
                            v_lam = set(8513029, v_lam, plus(8513051, times(8513043, v_x, get(8513048, v_ang, "c")), times(8513055, v_y, get(8513060, v_ang, "s"))), v_v, v_p);
                            v_lam = set(8514029, v_lam, plus(8514055, minus(8514043, num(0L), times(8514047, v_x, get(8514052, v_ang, "s"))), times(8514059, v_y, get(8514064, v_ang, "c"))), v_v, v_q);
                            v_v = plus(8515035, v_v, num(1L));
                        }
                    }
                    v_q = plus(8518027, v_q, num(1L));
                }
                v_p = plus(8520023, v_p, num(1L));
            }
            if (truth(8522013, equal(8522022, v_moved, num(0L)))) {
                v_sweep = num(100L);
            }
            v_sweep = plus(8525027, v_sweep, num(1L));
        }
        return v_lam;
    }

}
