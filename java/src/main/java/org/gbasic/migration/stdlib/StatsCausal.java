package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsCausal {
    private StatsCausal() {}

    static Object helperCausalOpt(Object v_spec, Object v_name, Object v_dflt) {
        Object v_v = NOTHING;
        if (truth(8556009, not(8556012, isRecord(8556016, v_spec)))) {
            return v_dflt;
        }
        if (truth(8559009, not(8559012, has(8559016, v_spec, v_name)))) {
            return v_dflt;
        }
        v_v = get(8562017, v_spec, v_name);
        if (truth(8563009, isUnknown(8563012, v_v))) {
            return v_dflt;
        }
        return v_v;
    }

    static Object helperBinary01(Object v_v) {
        if (truth(8573009, isBoolean(8573012, v_v))) {
            if (truth(8574013, v_v)) {
                return num(1L);
            }
            return num(0L);
        }
        if (truth(8579009, not(8579012, isNumber(8579016, v_v)))) {
            return UNKNOWN;
        }
        if (truth(8582009, equal(8582014, v_v, num(1L)))) {
            return num(1L);
        }
        if (truth(8585009, equal(8585014, v_v, num(0L)))) {
            return num(0L);
        }
        return UNKNOWN;
    }

    static Object helperBinaryCol(Object v_xs, Object v_n) {
        Object v_b = NOTHING;
        Object v_i = NOTHING;
        Object v_out = NOTHING;
        v_out = array();
        v_i = num(0L);
        while (truth(8595009, less(8595017, v_i, v_n))) {
            v_b = StatsCausal.helperBinary01(get(8596029, v_xs, v_i));
            if (truth(8597013, isUnknown(8597016, v_b))) {
                return UNKNOWN;
            }
            v_out = append(8600013, v_out, v_b);
            v_i = plus(8601019, v_i, num(1L));
        }
        return v_out;
    }

    static Object helperCatCols(Object v_a, Object v_b) {
        Object v_c = NOTHING;
        Object v_out = NOTHING;
        v_out = array();
        for (Object item_8609009 : iterable(8609009, v_a)) {
            v_c = item_8609009;
            v_out = append(8610013, v_out, v_c);
        }
        for (Object item_8612009 : iterable(8612009, v_b)) {
            v_c = item_8612009;
            v_out = append(8613013, v_out, v_c);
        }
        return v_out;
    }

    static Object helperZerosSq(Object v_p) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_m = NOTHING;
        Object v_row = NOTHING;
        v_m = array();
        v_a = num(0L);
        while (truth(8622009, less(8622017, v_a, v_p))) {
            v_row = array();
            v_b = num(0L);
            while (truth(8625013, less(8625021, v_b, v_p))) {
                v_row = append(8626017, v_row, num(0L));
                v_b = plus(8627023, v_b, num(1L));
            }
            v_m = append(8629013, v_m, v_row);
            v_a = plus(8630019, v_a, num(1L));
        }
        return v_m;
    }

    static Object helperSandwich(Object v_bread, Object v_meat) {
        return matrixMatMul(8637016, matrixMatMul(8637031, v_bread, v_meat), v_bread);
    }

    static Object helperMeatWeighted(Object v_bigx, Object v_w, Object v_p, Object v_n) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        v_m = StatsCausal.helperZerosSq(v_p);
        v_i = num(0L);
        while (truth(8644009, less(8644017, v_i, v_n))) {
            v_a = num(0L);
            while (truth(8646013, less(8646021, v_a, v_p))) {
                v_b = num(0L);
                while (truth(8648017, less(8648025, v_b, v_p))) {
                    v_m = set(8649021, v_m, plus(8649039, get(8649035, get(8649032, v_m, v_a), v_b), times(8649059, times(8649046, get(8649042, v_w, v_i), get(8649055, get(8649052, v_bigx, v_i), v_a)), get(8649068, get(8649065, v_bigx, v_i), v_b))), v_a, v_b);
                    v_b = plus(8650027, v_b, num(1L));
                }
                v_a = plus(8652023, v_a, num(1L));
            }
            v_i = plus(8654019, v_i, num(1L));
        }
        return v_m;
    }

    static Object helperHcWeights(Object v_bigx, Object v_e, Object v_xtxinv, Object v_p, Object v_n, Object v_hc) {
        Object v_a = NOTHING;
        Object v_ei2 = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_om = NOTHING;
        Object v_v = NOTHING;
        Object v_w = NOTHING;
        if (truth(8661009, (switch (logic(8661056, (switch (logic(8661040, (switch (logic(8661024, unequal(8661015, v_hc, "HC0"))) { case 0 -> false; case 1 -> logicalValue(8661024, unequal(8661031, v_hc, "HC1")); default -> unknownLogical(8661024, unequal(8661031, v_hc, "HC1"), false); }))) { case 0 -> false; case 1 -> logicalValue(8661040, unequal(8661047, v_hc, "HC2")); default -> unknownLogical(8661040, unequal(8661047, v_hc, "HC2"), false); }))) { case 0 -> false; case 1 -> logicalValue(8661056, unequal(8661063, v_hc, "HC3")); default -> unknownLogical(8661056, unequal(8661063, v_hc, "HC3"), false); }))) {
            return UNKNOWN;
        }
        v_w = array();
        v_i = num(0L);
        while (truth(8666009, less(8666017, v_i, v_n))) {
            v_ei2 = times(8667024, get(8667020, v_e, v_i), get(8667027, v_e, v_i));
            v_om = v_ei2;
            if (truth(8669013, equal(8669019, v_hc, "HC1"))) {
                v_om = divide(8670030, times(8670026, v_ei2, v_n), minus(8670035, v_n, v_p));
            }
            if (truth(8672013, (switch (logic(8672027, equal(8672019, v_hc, "HC2"))) { case 1 -> true; case 0 -> logicalValue(8672027, equal(8672033, v_hc, "HC3")); default -> unknownLogical(8672027, equal(8672033, v_hc, "HC3"), true); }))) {
                v_v = matrixMatVec(8673021, v_xtxinv, get(8673048, v_bigx, v_i));
                v_hi = num(0L);
                v_a = num(0L);
                while (truth(8676017, less(8676025, v_a, v_p))) {
                    v_hi = plus(8677029, v_hi, times(8677042, get(8677038, get(8677035, v_bigx, v_i), v_a), get(8677045, v_v, v_a)));
                    v_a = plus(8678027, v_a, num(1L));
                }
                if (truth(8680017, equal(8680023, v_hc, "HC2"))) {
                    v_om = divide(8681030, v_ei2, minus(8681035, num(1L), v_hi));
                } else {
                    v_om = divide(8683030, v_ei2, times(8683042, minus(8683036, num(1L), v_hi), minus(8683047, num(1L), v_hi)));
                }
            }
            v_w = append(8686013, v_w, v_om);
            v_i = plus(8687019, v_i, num(1L));
        }
        return v_w;
    }

    static Object helperMeatCluster(Object v_bigx, Object v_e, Object v_groups, Object v_p, Object v_n) {
        Object v_a = NOTHING;
        Object v_adj = NOTHING;
        Object v_b = NOTHING;
        Object v_g = NOTHING;
        Object v_gi = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_keys = NOTHING;
        Object v_m = NOTHING;
        Object v_scores = NOTHING;
        Object v_slot = NOTHING;
        Object v_v = NOTHING;
        v_slot = record();
        v_keys = array();
        v_i = num(0L);
        while (truth(8704009, less(8704017, v_i, v_n))) {
            v_k = plus(8705021, "g", string(8705023, get(8705036, v_groups, v_i)));
            if (truth(8706013, not(8706016, has(8706020, v_slot, v_k)))) {
                v_slot = set(8707017, v_slot, len(8707027, v_keys), v_k);
                v_keys = append(8708017, v_keys, v_k);
            }
            v_i = plus(8710019, v_i, num(1L));
        }
        v_g = len(8712013, v_keys);
        if (truth(8713009, less(8713014, v_g, num(2L)))) {
            return UNKNOWN;
        }
        v_scores = array();
        v_j = num(0L);
        while (truth(8718009, less(8718017, v_j, v_g))) {
            v_v = array();
            v_a = num(0L);
            while (truth(8721013, less(8721021, v_a, v_p))) {
                v_v = append(8722017, v_v, num(0L));
                v_a = plus(8723023, v_a, num(1L));
            }
            v_scores = append(8725013, v_scores, v_v);
            v_j = plus(8726019, v_j, num(1L));
        }
        v_i = num(0L);
        while (truth(8729009, less(8729017, v_i, v_n))) {
            v_gi = get(8730022, v_slot, plus(8730027, "g", string(8730029, get(8730042, v_groups, v_i))));
            v_a = num(0L);
            while (truth(8732013, less(8732021, v_a, v_p))) {
                v_scores = set(8733017, v_scores, plus(8733047, get(8733043, get(8733039, v_scores, v_gi), v_a), times(8733060, get(8733056, get(8733053, v_bigx, v_i), v_a), get(8733063, v_e, v_i))), v_gi, v_a);
                v_a = plus(8734023, v_a, num(1L));
            }
            v_i = plus(8736019, v_i, num(1L));
        }
        v_adj = times(8738029, divide(8738018, v_g, minus(8738023, v_g, num(1L))), divide(8738040, minus(8738035, v_n, num(1L)), minus(8738045, v_n, v_p)));
        v_m = StatsCausal.helperZerosSq(v_p);
        v_j = num(0L);
        while (truth(8741009, less(8741017, v_j, v_g))) {
            v_a = num(0L);
            while (truth(8743013, less(8743021, v_a, v_p))) {
                v_b = num(0L);
                while (truth(8745017, less(8745025, v_b, v_p))) {
                    v_m = set(8746021, v_m, plus(8746039, get(8746035, get(8746032, v_m, v_a), v_b), times(8746060, times(8746045, v_adj, get(8746056, get(8746053, v_scores, v_j), v_a)), get(8746071, get(8746068, v_scores, v_j), v_b))), v_a, v_b);
                    v_b = plus(8747027, v_b, num(1L));
                }
                v_a = plus(8749023, v_a, num(1L));
            }
            v_j = plus(8751019, v_j, num(1L));
        }
        return record("meat", v_m, "groups", v_g);
    }

    static Object helperFitCov(Object v_y, Object v_cols, Object v_n, Object v_hc, Object v_groups) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cm = NOTHING;
        Object v_cov = NOTHING;
        Object v_ctype = NOTHING;
        Object v_d = NOTHING;
        Object v_dof = NOTHING;
        Object v_e = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_ng = NOTHING;
        Object v_normal = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_r = NOTHING;
        Object v_r2 = NOTHING;
        Object v_rss = NOTHING;
        Object v_s2 = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_stats = NOTHING;
        Object v_sv = NOTHING;
        Object v_tss = NOTHING;
        Object v_v = NOTHING;
        Object v_w = NOTHING;
        Object v_xt = NOTHING;
        Object v_xtxinv = NOTHING;
        Object v_ybar = NOTHING;
        v_p = plus(8764023, len(8764013, v_cols), num(1L));
        if (truth(8765009, atMost(8765014, v_n, v_p))) {
            return record("ok", false, "message", plus(8766105, plus(8766093, plus(8766082, plus(8766070, "not enough observations (", string(8766072, v_n)), ") for "), string(8766095, v_p)), " parameters"));
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_xt = matrixMatTranspose(8769014, v_bigx);
        v_xtxinv = matrixMatInverse(8770018, matrixMatMul(8770037, v_xt, v_bigx));
        if (truth(8771009, isUnknown(8771012, v_xtxinv))) {
            return record("ok", false, "message", "design matrix is singular: a column is collinear with the others");
        }
        v_beta = matrixMatVec(8774016, v_xtxinv, matrixMatVec(8774039, v_xt, v_y));
        v_fitted = matrixMatVec(8775018, v_bigx, v_beta);
        v_e = array();
        v_rss = num(0L);
        v_i = num(0L);
        while (truth(8779009, less(8779017, v_i, v_n))) {
            v_r = minus(8780022, get(8780018, v_y, v_i), get(8780030, v_fitted, v_i));
            v_e = append(8781013, v_e, v_r);
            v_rss = plus(8782023, v_rss, times(8782027, v_r, v_r));
            v_i = plus(8783019, v_i, num(1L));
        }
        v_ybar = mean(8785016, v_y);
        v_tss = num(0L);
        v_i = num(0L);
        while (truth(8788009, less(8788017, v_i, v_n))) {
            v_d = minus(8789022, get(8789018, v_y, v_i), v_ybar);
            v_tss = plus(8790023, v_tss, times(8790027, v_d, v_d));
            v_i = plus(8791019, v_i, num(1L));
        }
        v_r2 = UNKNOWN;
        if (truth(8794009, greater(8794016, v_tss, num(0L)))) {
            v_r2 = minus(8795020, num(1L), divide(8795026, v_rss, v_tss));
        }
        v_dof = minus(8798017, v_n, v_p);
        v_ctype = "classic";
        v_ng = num(0L);
        v_normal = false;
        v_cov = UNKNOWN;
        if (truth(8803009, not(8803012, isUnknown(8803016, v_groups)))) {
            v_cm = StatsCausal.helperMeatCluster(v_bigx, v_e, v_groups, v_p, v_n);
            if (truth(8805013, isUnknown(8805016, v_cm))) {
                return record("ok", false, "message", "clustering needs at least two clusters");
            }
            v_cov = StatsCausal.helperSandwich(v_xtxinv, get(8808039, v_cm, "meat"));
            v_ctype = "cluster";
            v_ng = get(8810020, v_cm, "groups");
            v_dof = minus(8811022, v_ng, num(1L));
        } else {
            if (truth(8813013, equal(8813019, v_hc, ""))) {
                v_s2 = divide(8814026, v_rss, minus(8814031, v_n, v_p));
                v_cov = StatsCausal.helperZerosSq(v_p);
                v_a = num(0L);
                while (truth(8817017, less(8817025, v_a, v_p))) {
                    v_b = num(0L);
                    while (truth(8819021, less(8819029, v_b, v_p))) {
                        v_cov = set(8820025, v_cov, times(8820040, v_s2, get(8820051, get(8820048, v_xtxinv, v_a), v_b)), v_a, v_b);
                        v_b = plus(8821031, v_b, num(1L));
                    }
                    v_a = plus(8823027, v_a, num(1L));
                }
            } else {
                v_w = StatsCausal.helperHcWeights(v_bigx, v_e, v_xtxinv, v_p, v_n, v_hc);
                if (truth(8827017, isUnknown(8827020, v_w))) {
                    return record("ok", false, "message", plus(8828093, plus(8828080, "unknown covariance option '", string(8828082, v_hc)), "' (expected HC0, HC1, HC2 or HC3)"));
                }
                v_cov = StatsCausal.helperSandwich(v_xtxinv, StatsCausal.helperMeatWeighted(v_bigx, v_w, v_p, v_n));
                v_ctype = v_hc;
                v_normal = true;
            }
        }
        v_ses = array();
        v_stats = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(8840009, less(8840017, v_j, v_p))) {
            v_v = get(8841023, get(8841020, v_cov, v_j), v_j);
            v_se = UNKNOWN;
            v_sv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(8845013, (switch (logic(8845029, isNumber(8845016, v_v))) { case 0 -> false; case 1 -> logicalValue(8845029, atLeast(8845035, v_v, num(0L))); default -> unknownLogical(8845029, atLeast(8845035, v_v, num(0L)), false); }))) {
                v_se = sqrt(8846022, v_v);
                if (truth(8847017, greater(8847023, v_se, num(0L)))) {
                    v_sv = divide(8848034, get(8848030, v_beta, v_j), v_se);
                    if (truth(8849021, v_normal)) {
                        v_pv = times(8850032, num(2L), minus(8850037, num(1L), StatsDistributions.helperNormCdfStd(abs(8850053, v_sv))));
                    } else {
                        v_pv = times(8852032, num(2L), minus(8852037, num(1L), StatsDistributions.tCdf(abs(8852045, v_sv), v_dof)));
                    }
                }
            }
            v_ses = append(8856013, v_ses, v_se);
            v_stats = append(8857013, v_stats, v_sv);
            v_pvals = append(8858013, v_pvals, v_pv);
            v_j = plus(8859019, v_j, num(1L));
        }
        return record("ok", true, "coefficients", v_beta, "std_errors", v_ses, "stat_values", v_stats, "p_values", v_pvals, "fitted", v_fitted, "residuals", v_e, "rss", v_rss, "r_squared", v_r2, "cov", v_cov, "cov_type", v_ctype, "normal", v_normal, "groups", v_ng, "n", v_n, "df", v_dof, "params", v_p, "message", "");
    }

    static Object helperFDrop(Object v_y, Object v_cols, Object v_n, Object v_q) {
        Object v_d2 = NOTHING;
        Object v_f = NOTHING;
        Object v_full = NOTHING;
        Object v_i = NOTHING;
        Object v_keep = NOTHING;
        Object v_pv = NOTHING;
        Object v_rest = NOTHING;
        v_full = StatsCausal.helperFitCov(v_y, v_cols, v_n, "", UNKNOWN);
        if (truth(8870009, not(8870012, get(8870020, v_full, "ok")))) {
            return v_full;
        }
        v_keep = array();
        v_i = num(0L);
        while (truth(8875009, less(8875017, v_i, minus(8875029, len(8875019, v_cols), v_q)))) {
            v_keep = append(8876013, v_keep, get(8876030, v_cols, v_i));
            v_i = plus(8877019, v_i, num(1L));
        }
        v_rest = StatsCausal.helperFitCov(v_y, v_keep, v_n, "", UNKNOWN);
        if (truth(8880009, not(8880012, get(8880020, v_rest, "ok")))) {
            return v_rest;
        }
        v_d2 = minus(8883016, v_n, get(8883022, v_full, "params"));
        if (truth(8884009, (switch (logic(8884026, atMost(8884021, get(8884016, v_full, "rss"), num(0L)))) { case 1 -> true; case 0 -> logicalValue(8884026, atMost(8884032, v_d2, num(0L))); default -> unknownLogical(8884026, atMost(8884032, v_d2, num(0L)), true); }))) {
            return record("ok", true, "f_stat", UNKNOWN, "df1", v_q, "df2", v_d2, "p_value", UNKNOWN, "message", "the unrestricted fit has no residual variation");
        }
        v_f = divide(8887041, divide(8887036, minus(8887024, get(8887019, v_rest, "rss"), get(8887030, v_full, "rss")), v_q), divide(8887053, get(8887048, v_full, "rss"), v_d2));
        v_pv = UNKNOWN;
        if (truth(8889009, atLeast(8889014, v_f, num(0L)))) {
            v_pv = minus(8890020, num(1L), StatsDistributions.fCdf(v_f, v_q, v_d2));
        }
        return record("ok", true, "f_stat", v_f, "df1", v_q, "df2", v_d2, "p_value", v_pv, "r_squared", get(8892084, v_full, "r_squared"), "message", "");
    }

    static Object did(Object v_y, Object v_treated, Object v_post, Object v_spec) {
        Object v_att = NOTHING;
        Object v_cell = NOTHING;
        Object v_cells = NOTHING;
        Object v_cnts = NOTHING;
        Object v_cols = NOTHING;
        Object v_covs = NOTHING;
        Object v_crit = NOTHING;
        Object v_cv = NOTHING;
        Object v_fit = NOTHING;
        Object v_groups = NOTHING;
        Object v_hc = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_inter = NOTHING;
        Object v_level = NOTHING;
        Object v_lo = NOTHING;
        Object v_n = NOTHING;
        Object v_names = NOTHING;
        Object v_pcol = NOTHING;
        Object v_raw = NOTHING;
        Object v_se = NOTHING;
        Object v_sums = NOTHING;
        Object v_tcol = NOTHING;
        v_n = len(8917013, v_y);
        if (truth(8918009, equal(8918014, v_n, num(0L)))) {
            return record("ok", false, "message", "no observations");
        }
        if (truth(8921009, unequal(8921025, len(8921012, v_treated), v_n))) {
            return record("ok", false, "message", plus(8922098, plus(8922080, plus(8922057, "treated has ", string(8922059, len(8922066, v_treated))), " rows, y has "), string(8922100, v_n)));
        }
        if (truth(8924009, unequal(8924022, len(8924012, v_post), v_n))) {
            return record("ok", false, "message", plus(8925092, plus(8925074, plus(8925054, "post has ", string(8925056, len(8925063, v_post))), " rows, y has "), string(8925094, v_n)));
        }
        v_tcol = StatsCausal.helperBinaryCol(v_treated, v_n);
        if (truth(8928009, isUnknown(8928012, v_tcol))) {
            return record("ok", false, "message", "treated must be 0/1 or true/false");
        }
        v_pcol = StatsCausal.helperBinaryCol(v_post, v_n);
        if (truth(8932009, isUnknown(8932012, v_pcol))) {
            return record("ok", false, "message", "post must be 0/1 or true/false");
        }
        v_sums = array(num(0L), num(0L), num(0L), num(0L));
        v_cnts = array(num(0L), num(0L), num(0L), num(0L));
        v_inter = array();
        v_i = num(0L);
        while (truth(8943009, less(8943017, v_i, v_n))) {
            if (truth(8944013, not(8944016, isNumber(8944020, get(8944031, v_y, v_i))))) {
                return record("ok", false, "message", plus(8945063, plus(8945051, "y[", string(8945053, v_i)), "] is not a number"));
            }
            v_cell = plus(8947032, times(8947028, get(8947024, v_tcol, v_i), num(2L)), get(8947038, v_pcol, v_i));
            v_sums = set(8948013, v_sums, plus(8948037, get(8948030, v_sums, v_cell), get(8948040, v_y, v_i)), v_cell);
            v_cnts = set(8949013, v_cnts, plus(8949037, get(8949030, v_cnts, v_cell), num(1L)), v_cell);
            v_inter = append(8950013, v_inter, times(8950035, get(8950031, v_tcol, v_i), get(8950041, v_pcol, v_i)));
            v_i = plus(8951019, v_i, num(1L));
        }
        v_names = array("control_pre", "control_post", "treated_pre", "treated_post");
        v_i = num(0L);
        while (truth(8955009, less(8955017, v_i, num(4L)))) {
            if (truth(8956013, equal(8956024, get(8956020, v_cnts, v_i), num(0L)))) {
                return record("ok", false, "message", plus(8957083, plus(8957072, "no observations in the ", get(8957079, v_names, v_i)), " cell"));
            }
            v_i = plus(8959019, v_i, num(1L));
        }
        v_cells = record();
        v_i = num(0L);
        while (truth(8963009, less(8963017, v_i, num(4L)))) {
            v_cells = set(8964013, v_cells, divide(8964039, get(8964035, v_sums, v_i), get(8964045, v_cnts, v_i)), get(8964024, v_names, v_i));
            v_i = plus(8965019, v_i, num(1L));
        }
        v_raw = minus(8967056, minus(8967035, get(8967021, v_cells, "treated_post"), get(8967042, v_cells, "treated_pre")), minus(8967078, get(8967064, v_cells, "control_post"), get(8967085, v_cells, "control_pre")));
        v_covs = array();
        v_cv = StatsCausal.helperCausalOpt(v_spec, "covariates", UNKNOWN);
        if (truth(8971009, not(8971012, isUnknown(8971016, v_cv)))) {
            v_covs = StatsRegression.helperNormCols(v_cv, v_n);
            if (truth(8973013, isUnknown(8973016, v_covs))) {
                return record("ok", false, "message", plus(8974094, plus(8974082, "a covariate column does not have ", string(8974084, v_n)), " rows"));
            }
        }
        v_cols = StatsCausal.helperCatCols(array(v_tcol, v_pcol, v_inter), v_covs);
        v_groups = StatsCausal.helperCausalOpt(v_spec, "cluster", UNKNOWN);
        if (truth(8980009, not(8980012, isUnknown(8980016, v_groups)))) {
            if (truth(8981013, unequal(8981028, len(8981016, v_groups), v_n))) {
                return record("ok", false, "message", plus(8982101, plus(8982083, plus(8982061, "cluster has ", string(8982063, len(8982070, v_groups))), " rows, y has "), string(8982103, v_n)));
            }
        }
        v_hc = StatsCausal.helperCausalOpt(v_spec, "hc", "");
        v_fit = StatsCausal.helperFitCov(v_y, v_cols, v_n, v_hc, v_groups);
        if (truth(8987009, not(8987012, get(8987019, v_fit, "ok")))) {
            return v_fit;
        }
        v_level = StatsCausal.helperCausalOpt(v_spec, "level", number("0.95"));
        v_att = get(8992031, get(8992018, v_fit, "coefficients"), num(3L));
        v_se = get(8993028, get(8993017, v_fit, "std_errors"), num(3L));
        v_lo = UNKNOWN;
        v_hi = UNKNOWN;
        if (truth(8996009, isNumber(8996012, v_se))) {
            if (truth(8997013, get(8997019, v_fit, "normal"))) {
                v_crit = StatsDistributions.normalQuantile(minus(8998042, num(1L), divide(8998056, minus(8998047, num(1L), v_level), num(2L))), num(0L), num(1L));
            } else {
                v_crit = StatsDistributions.tQuantile(minus(9000037, num(1L), divide(9000051, minus(9000042, num(1L), v_level), num(2L))), get(9000059, v_fit, "df"));
            }
            v_lo = minus(9002022, v_att, times(9002029, v_crit, v_se));
            v_hi = plus(9003022, v_att, times(9003029, v_crit, v_se));
        }
        return record("ok", true, "att", v_att, "std_error", v_se, "t_value", get(9005077, get(9005065, v_fit, "stat_values"), num(3L)), "p_value", get(9005103, get(9005094, v_fit, "p_values"), num(3L)), "conf_low", v_lo, "conf_high", v_hi, "level", v_level, "means", v_cells, "counts", record("control_pre", get(9005192, v_cnts, num(0L)), "control_post", get(9005215, v_cnts, num(1L)), "treated_pre", get(9005237, v_cnts, num(2L)), "treated_post", get(9005260, v_cnts, num(3L))), "diff_in_means", v_raw, "saturated", equal(9005308, len(9005298, v_covs), num(0L)), "coefficients", get(9005330, v_fit, "coefficients"), "std_errors", get(9005360, v_fit, "std_errors"), "residuals", get(9005387, v_fit, "residuals"), "cov_type", get(9005412, v_fit, "cov_type"), "clusters", get(9005436, v_fit, "groups"), "r_squared", get(9005459, v_fit, "r_squared"), "n", v_n, "df", get(9005484, v_fit, "df"), "message", "");
    }

    static Object preTrends(Object v_y, Object v_treated, Object v_period, Object v_treat_start) {
        Object v_b = NOTHING;
        Object v_base = NOTHING;
        Object v_cols = NOTHING;
        Object v_d = NOTHING;
        Object v_dcol = NOTHING;
        Object v_dummies = NOTHING;
        Object v_fit = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_lcol = NOTHING;
        Object v_leads = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_note = NOTHING;
        Object v_np = NOTHING;
        Object v_out = NOTHING;
        Object v_pre = NOTHING;
        Object v_ps = NOTHING;
        Object v_q = NOTHING;
        Object v_ref = NOTHING;
        Object v_seen = NOTHING;
        Object v_test = NOTHING;
        Object v_ts = NOTHING;
        Object v_ys = NOTHING;
        v_n = len(9021013, v_y);
        if (truth(9022009, equal(9022014, v_n, num(0L)))) {
            return record("ok", false, "message", "no observations");
        }
        if (truth(9025009, (switch (logic(9025030, unequal(9025025, len(9025012, v_treated), v_n))) { case 1 -> true; case 0 -> logicalValue(9025030, unequal(9025045, len(9025033, v_period), v_n)); default -> unknownLogical(9025030, unequal(9025045, len(9025033, v_period), v_n), true); }))) {
            return record("ok", false, "message", plus(9026091, plus(9026079, "treated and period must both have ", string(9026081, v_n)), " rows"));
        }
        v_ys = array();
        v_ts = array();
        v_ps = array();
        v_seen = record();
        v_pre = array();
        v_i = num(0L);
        while (truth(9034009, less(9034017, v_i, v_n))) {
            if (truth(9035013, not(9035016, isNumber(9035020, get(9035036, v_period, v_i))))) {
                return record("ok", false, "message", plus(9036068, plus(9036056, "period[", string(9036058, v_i)), "] is not a number"));
            }
            if (truth(9038013, less(9038026, get(9038022, v_period, v_i), v_treat_start))) {
                v_b = StatsCausal.helperBinary01(get(9039038, v_treated, v_i));
                if (truth(9040017, isUnknown(9040020, v_b))) {
                    return record("ok", false, "message", "treated must be 0/1 or true/false");
                }
                v_ys = append(9043017, v_ys, get(9043029, v_y, v_i));
                v_ts = append(9044017, v_ts, v_b);
                v_ps = append(9045017, v_ps, get(9045034, v_period, v_i));
                v_k = plus(9046025, "p", string(9046027, get(9046040, v_period, v_i)));
                if (truth(9047017, not(9047020, has(9047024, v_seen, v_k)))) {
                    v_seen = set(9048021, v_seen, true, v_k);
                    v_pre = append(9049021, v_pre, get(9049039, v_period, v_i));
                }
            }
            v_i = plus(9052019, v_i, num(1L));
        }
        v_m = len(9054013, v_ys);
        if (truth(9055009, equal(9055014, v_m, num(0L)))) {
            return record("ok", false, "message", plus(9056075, "no observations before period ", string(9056077, v_treat_start)));
        }
        v_pre = sort(9058015, v_pre);
        v_np = len(9059014, v_pre);
        if (truth(9060009, less(9060015, v_np, num(2L)))) {
            return record("ok", false, "message", plus(9061110, "a pre-trend test needs at least two pre-treatment periods, found ", string(9061112, v_np)));
        }
        v_ref = get(9063018, v_pre, minus(9063022, v_np, num(1L)));
        v_dummies = array();
        v_leads = array();
        v_j = num(0L);
        while (truth(9070009, less(9070017, v_j, minus(9070022, v_np, num(1L))))) {
            v_dcol = array();
            v_lcol = array();
            v_i = num(0L);
            while (truth(9074013, less(9074021, v_i, v_m))) {
                v_d = num(0L);
                if (truth(9076017, equal(9076026, get(9076022, v_ps, v_i), get(9076031, v_pre, v_j)))) {
                    v_d = num(1L);
                }
                v_dcol = append(9079017, v_dcol, v_d);
                v_lcol = append(9080017, v_lcol, times(9080032, v_d, get(9080036, v_ts, v_i)));
                v_i = plus(9081023, v_i, num(1L));
            }
            v_dummies = append(9083013, v_dummies, v_dcol);
            v_leads = append(9084013, v_leads, v_lcol);
            v_j = plus(9085019, v_j, num(1L));
        }
        v_cols = StatsCausal.helperCatCols(StatsCausal.helperCatCols(array(v_ts), v_dummies), v_leads);
        v_q = len(9088013, v_leads);
        v_test = StatsCausal.helperFDrop(v_ys, v_cols, v_m, v_q);
        if (truth(9090009, not(9090012, get(9090020, v_test, "ok")))) {
            return v_test;
        }
        v_fit = StatsCausal.helperFitCov(v_ys, v_cols, v_m, "", UNKNOWN);
        if (truth(9094009, not(9094012, get(9094019, v_fit, "ok")))) {
            return v_fit;
        }
        v_base = plus(9097018, num(1L), v_q);
        v_out = array();
        v_j = num(0L);
        while (truth(9100009, less(9100017, v_j, v_q))) {
            v_out = append(9101013, v_out, record("period", get(9101038, v_pre, v_j), "coefficient", get(9101072, get(9101059, v_fit, "coefficients"), plus(9101082, plus(9101078, v_base, num(1L)), v_j)), "std_error", get(9101113, get(9101102, v_fit, "std_errors"), plus(9101123, plus(9101119, v_base, num(1L)), v_j)), "t_value", get(9101153, get(9101141, v_fit, "stat_values"), plus(9101163, plus(9101159, v_base, num(1L)), v_j)), "p_value", get(9101190, get(9101181, v_fit, "p_values"), plus(9101200, plus(9101196, v_base, num(1L)), v_j))));
            v_j = plus(9102019, v_j, num(1L));
        }
        v_note = plus(9104104, plus(9104091, "a large p-value is the absence of evidence against parallel trends over ", string(9104093, v_np)), " pre-period(s), not evidence for it");
        return record("ok", true, "f_stat", get(9105040, v_test, "f_stat"), "df1", get(9105058, v_test, "df1"), "df2", get(9105073, v_test, "df2"), "p_value", get(9105092, v_test, "p_value"), "leads", v_out, "reference", v_ref, "periods", v_np, "n", v_m, "note", v_note, "message", "");
    }

    static Object iv2sls(Object v_y, Object v_endog, Object v_instruments, Object v_spec) {
        Object v_a = NOTHING;
        Object v_ainv = NOTHING;
        Object v_b = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_bigz = NOTHING;
        Object v_cm = NOTHING;
        Object v_cov = NOTHING;
        Object v_crit = NOTHING;
        Object v_ctype = NOTHING;
        Object v_dof = NOTHING;
        Object v_ecols = NOTHING;
        Object v_ex = NOTHING;
        Object v_fitted = NOTHING;
        Object v_fscols = NOTHING;
        Object v_groups = NOTHING;
        Object v_hausman = NOTHING;
        Object v_hc = NOTHING;
        Object v_hcols = NOTHING;
        Object v_hi = NOTHING;
        Object v_ht = NOTHING;
        Object v_i = NOTHING;
        Object v_isweak = NOTHING;
        Object v_j = NOTHING;
        Object v_jstat = NOTHING;
        Object v_ke = NOTHING;
        Object v_kz = NOTHING;
        Object v_level = NOTHING;
        Object v_lo = NOTHING;
        Object v_minf = NOTHING;
        Object v_n = NOTHING;
        Object v_ng = NOTHING;
        Object v_normal = NOTHING;
        Object v_note = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_r = NOTHING;
        Object v_rss = NOTHING;
        Object v_s1 = NOTHING;
        Object v_s2 = NOTHING;
        Object v_sargan = NOTHING;
        Object v_sdf = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_sg = NOTHING;
        Object v_stage1 = NOTHING;
        Object v_stats = NOTHING;
        Object v_sv = NOTHING;
        Object v_t1 = NOTHING;
        Object v_u = NOTHING;
        Object v_v = NOTHING;
        Object v_vhat = NOTHING;
        Object v_w = NOTHING;
        Object v_weak = NOTHING;
        Object v_xcols = NOTHING;
        Object v_xhat = NOTHING;
        Object v_xht = NOTHING;
        Object v_zcols = NOTHING;
        Object v_zt = NOTHING;
        Object v_ztzinv = NOTHING;
        v_n = len(9142013, v_y);
        if (truth(9143009, equal(9143014, v_n, num(0L)))) {
            return record("ok", false, "message", "no observations");
        }
        v_ecols = StatsRegression.helperNormCols(v_endog, v_n);
        if (truth(9147009, isUnknown(9147012, v_ecols))) {
            return record("ok", false, "message", plus(9148092, plus(9148080, "an endogenous column does not have ", string(9148082, v_n)), " rows"));
        }
        v_zcols = StatsRegression.helperNormCols(v_instruments, v_n);
        if (truth(9151009, isUnknown(9151012, v_zcols))) {
            return record("ok", false, "message", plus(9152092, plus(9152080, "an instrument column does not have ", string(9152082, v_n)), " rows"));
        }
        v_xcols = array();
        v_ex = StatsCausal.helperCausalOpt(v_spec, "exog", UNKNOWN);
        if (truth(9156009, not(9156012, isUnknown(9156016, v_ex)))) {
            v_xcols = StatsRegression.helperNormCols(v_ex, v_n);
            if (truth(9158013, isUnknown(9158016, v_xcols))) {
                return record("ok", false, "message", plus(9159095, plus(9159083, "an exogenous column does not have ", string(9159085, v_n)), " rows"));
            }
        }
        v_ke = len(9162014, v_ecols);
        v_kz = len(9163014, v_zcols);
        if (truth(9164009, equal(9164015, v_ke, num(0L)))) {
            return record("ok", false, "message", "no endogenous regressor given");
        }
        if (truth(9167009, less(9167015, v_kz, v_ke))) {
            return record("ok", false, "message", plus(9168122, plus(9168109, plus(9168076, plus(9168063, "under-identified: ", string(9168065, v_kz)), " excluded instrument(s) for "), string(9168111, v_ke)), " endogenous regressor(s)"));
        }
        v_p = plus(9171020, plus(9171015, num(1L), v_ke), len(9171022, v_xcols));
        if (truth(9172009, atMost(9172014, v_n, v_p))) {
            return record("ok", false, "message", plus(9173105, plus(9173093, plus(9173082, plus(9173070, "not enough observations (", string(9173072, v_n)), ") for "), string(9173095, v_p)), " parameters"));
        }
        v_bigx = StatsRegression.helperDesign(StatsCausal.helperCatCols(v_ecols, v_xcols), v_n);
        v_bigz = StatsRegression.helperDesign(StatsCausal.helperCatCols(v_zcols, v_xcols), v_n);
        v_zt = matrixMatTranspose(9177014, v_bigz);
        v_ztzinv = matrixMatInverse(9178018, matrixMatMul(9178037, v_zt, v_bigz));
        if (truth(9179009, isUnknown(9179012, v_ztzinv))) {
            return record("ok", false, "message", "the instrument matrix is singular: two instruments carry the same information");
        }
        v_xhat = matrixMatMul(9184016, v_bigz, matrixMatMul(9184037, v_ztzinv, matrixMatMul(9184060, v_zt, v_bigx)));
        v_xht = matrixMatTranspose(9185015, v_xhat);
        v_ainv = matrixMatInverse(9186016, matrixMatMul(9186035, v_xht, v_xhat));
        if (truth(9187009, isUnknown(9187012, v_ainv))) {
            return record("ok", false, "message", "the instruments do not identify the endogenous regressor(s)");
        }
        v_beta = matrixMatVec(9190016, v_ainv, matrixMatVec(9190037, v_xht, v_y));
        v_fitted = matrixMatVec(9192018, v_bigx, v_beta);
        v_u = array();
        v_rss = num(0L);
        v_i = num(0L);
        while (truth(9196009, less(9196017, v_i, v_n))) {
            v_r = minus(9197022, get(9197018, v_y, v_i), get(9197030, v_fitted, v_i));
            v_u = append(9198013, v_u, v_r);
            v_rss = plus(9199023, v_rss, times(9199027, v_r, v_r));
            v_i = plus(9200019, v_i, num(1L));
        }
        v_groups = StatsCausal.helperCausalOpt(v_spec, "cluster", UNKNOWN);
        if (truth(9204009, not(9204012, isUnknown(9204016, v_groups)))) {
            if (truth(9205013, unequal(9205028, len(9205016, v_groups), v_n))) {
                return record("ok", false, "message", plus(9206101, plus(9206083, plus(9206061, "cluster has ", string(9206063, len(9206070, v_groups))), " rows, y has "), string(9206103, v_n)));
            }
        }
        v_hc = StatsCausal.helperCausalOpt(v_spec, "hc", "");
        v_dof = minus(9210017, v_n, v_p);
        v_ctype = "classic";
        v_ng = num(0L);
        v_normal = false;
        v_cov = UNKNOWN;
        if (truth(9215009, not(9215012, isUnknown(9215016, v_groups)))) {
            v_cm = StatsCausal.helperMeatCluster(v_xhat, v_u, v_groups, v_p, v_n);
            if (truth(9217013, isUnknown(9217016, v_cm))) {
                return record("ok", false, "message", "clustering needs at least two clusters");
            }
            v_cov = StatsCausal.helperSandwich(v_ainv, get(9220037, v_cm, "meat"));
            v_ctype = "cluster";
            v_ng = get(9222020, v_cm, "groups");
            v_dof = minus(9223022, v_ng, num(1L));
        } else {
            if (truth(9225013, equal(9225019, v_hc, ""))) {
                v_s2 = divide(9226026, v_rss, v_dof);
                v_cov = StatsCausal.helperZerosSq(v_p);
                v_a = num(0L);
                while (truth(9229017, less(9229025, v_a, v_p))) {
                    v_b = num(0L);
                    while (truth(9231021, less(9231029, v_b, v_p))) {
                        v_cov = set(9232025, v_cov, times(9232040, v_s2, get(9232049, get(9232046, v_ainv, v_a), v_b)), v_a, v_b);
                        v_b = plus(9233031, v_b, num(1L));
                    }
                    v_a = plus(9235027, v_a, num(1L));
                }
            } else {
                v_w = StatsCausal.helperHcWeights(v_xhat, v_u, v_ainv, v_p, v_n, v_hc);
                if (truth(9239017, isUnknown(9239020, v_w))) {
                    return record("ok", false, "message", plus(9240093, plus(9240080, "unknown covariance option '", string(9240082, v_hc)), "' (expected HC0, HC1, HC2 or HC3)"));
                }
                v_cov = StatsCausal.helperSandwich(v_ainv, StatsCausal.helperMeatWeighted(v_xhat, v_w, v_p, v_n));
                v_ctype = v_hc;
                v_normal = true;
            }
        }
        v_ses = array();
        v_stats = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(9252009, less(9252017, v_j, v_p))) {
            v_v = get(9253023, get(9253020, v_cov, v_j), v_j);
            v_se = UNKNOWN;
            v_sv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(9257013, (switch (logic(9257029, isNumber(9257016, v_v))) { case 0 -> false; case 1 -> logicalValue(9257029, atLeast(9257035, v_v, num(0L))); default -> unknownLogical(9257029, atLeast(9257035, v_v, num(0L)), false); }))) {
                v_se = sqrt(9258022, v_v);
                if (truth(9259017, greater(9259023, v_se, num(0L)))) {
                    v_sv = divide(9260034, get(9260030, v_beta, v_j), v_se);
                    if (truth(9261021, v_normal)) {
                        v_pv = times(9262032, num(2L), minus(9262037, num(1L), StatsDistributions.helperNormCdfStd(abs(9262053, v_sv))));
                    } else {
                        v_pv = times(9264032, num(2L), minus(9264037, num(1L), StatsDistributions.tCdf(abs(9264045, v_sv), v_dof)));
                    }
                }
            }
            v_ses = append(9268013, v_ses, v_se);
            v_stats = append(9269013, v_stats, v_sv);
            v_pvals = append(9270013, v_pvals, v_pv);
            v_j = plus(9271019, v_j, num(1L));
        }
        v_fscols = StatsCausal.helperCatCols(v_xcols, v_zcols);
        v_stage1 = array();
        v_vhat = array();
        v_weak = false;
        v_minf = UNKNOWN;
        v_j = num(0L);
        while (truth(9282009, less(9282017, v_j, v_ke))) {
            v_t1 = StatsCausal.helperFDrop(get(9283031, v_ecols, v_j), v_fscols, v_n, v_kz);
            if (truth(9284013, not(9284016, get(9284022, v_t1, "ok")))) {
                return v_t1;
            }
            v_s1 = StatsCausal.helperFitCov(get(9287032, v_ecols, v_j), v_fscols, v_n, "", UNKNOWN);
            if (truth(9288013, not(9288016, get(9288022, v_s1, "ok")))) {
                return v_s1;
            }
            v_vhat = append(9291013, v_vhat, get(9291028, v_s1, "residuals"));
            v_isweak = true;
            if (truth(9293013, isNumber(9293016, get(9293028, v_t1, "f_stat")))) {
                if (truth(9294017, atLeast(9294030, get(9294022, v_t1, "f_stat"), num(10L)))) {
                    v_isweak = false;
                }
                if (truth(9297017, isUnknown(9297020, v_minf))) {
                    v_minf = get(9298030, v_t1, "f_stat");
                } else {
                    if (truth(9300021, less(9300034, get(9300026, v_t1, "f_stat"), v_minf))) {
                        v_minf = get(9301034, v_t1, "f_stat");
                    }
                }
            }
            if (truth(9305013, v_isweak)) {
                v_weak = true;
            }
            v_stage1 = append(9308013, v_stage1, record("f_stat", get(9308040, v_t1, "f_stat"), "df1", get(9308056, v_t1, "df1"), "df2", get(9308069, v_t1, "df2"), "p_value", get(9308086, v_t1, "p_value"), "r_squared", get(9308109, v_s1, "r_squared"), "weak", v_isweak));
            v_j = plus(9309019, v_j, num(1L));
        }
        v_sargan = UNKNOWN;
        if (truth(9316009, greater(9316015, v_kz, v_ke))) {
            v_sg = StatsCausal.helperFitCov(v_u, StatsCausal.helperCatCols(v_zcols, v_xcols), v_n, "", UNKNOWN);
            if (truth(9318013, get(9318018, v_sg, "ok"))) {
                if (truth(9319017, isNumber(9319020, get(9319032, v_sg, "r_squared")))) {
                    v_jstat = times(9320031, v_n, get(9320035, v_sg, "r_squared"));
                    v_sdf = minus(9321030, v_kz, v_ke);
                    v_sargan = record("statistic", v_jstat, "df", v_sdf, "p_value", minus(9322070, num(1L), StatsDistributions.chi2Cdf(v_jstat, v_sdf)));
                }
            }
        }
        v_hausman = UNKNOWN;
        v_hcols = StatsCausal.helperCatCols(StatsCausal.helperCatCols(v_ecols, v_xcols), v_vhat);
        v_ht = StatsCausal.helperFDrop(v_y, v_hcols, v_n, v_ke);
        if (truth(9333009, get(9333014, v_ht, "ok"))) {
            v_hausman = record("f_stat", get(9334035, v_ht, "f_stat"), "df1", get(9334051, v_ht, "df1"), "df2", get(9334064, v_ht, "df2"), "p_value", get(9334081, v_ht, "p_value"));
        }
        v_level = StatsCausal.helperCausalOpt(v_spec, "level", number("0.95"));
        v_lo = UNKNOWN;
        v_hi = UNKNOWN;
        if (truth(9340009, isNumber(9340012, get(9340025, v_ses, num(1L))))) {
            if (truth(9341013, v_normal)) {
                v_crit = StatsDistributions.normalQuantile(minus(9342042, num(1L), divide(9342056, minus(9342047, num(1L), v_level), num(2L))), num(0L), num(1L));
            } else {
                v_crit = StatsDistributions.tQuantile(minus(9344037, num(1L), divide(9344051, minus(9344042, num(1L), v_level), num(2L))), v_dof);
            }
            v_lo = minus(9346026, get(9346022, v_beta, num(1L)), times(9346033, v_crit, get(9346038, v_ses, num(1L))));
            v_hi = plus(9347026, get(9347022, v_beta, num(1L)), times(9347033, v_crit, get(9347038, v_ses, num(1L))));
        }
        v_note = "";
        if (truth(9350009, v_weak)) {
            v_note = "weak instrument: the first-stage F is below 10, so this estimate is biased toward OLS and its interval under-covers";
        }
        return record("ok", true, "estimate", get(9353042, v_beta, num(1L)), "std_error", get(9353061, v_ses, num(1L)), "t_value", get(9353080, v_stats, num(1L)), "p_value", get(9353099, v_pvals, num(1L)), "conf_low", v_lo, "conf_high", v_hi, "level", v_level, "coefficients", v_beta, "std_errors", v_ses, "t_values", v_stats, "p_values", v_pvals, "cov", v_cov, "cov_type", v_ctype, "normal", v_normal, "clusters", v_ng, "residuals", v_u, "fitted", v_fitted, "rss", v_rss, "first_stage", v_stage1, "weak", v_weak, "min_first_stage_f", v_minf, "sargan", v_sargan, "wu_hausman", v_hausman, "endogenous", v_ke, "instruments", v_kz, "exogenous", len(9353454, v_xcols), "overidentified", minus(9353485, v_kz, v_ke), "n", v_n, "df", v_dof, "note", v_note, "message", "");
    }

}
