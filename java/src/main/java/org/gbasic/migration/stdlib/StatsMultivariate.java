package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsMultivariate {
    private StatsMultivariate() {}

    static Object zscoreOutliers(Object v_xs, Object v_threshold) {
        Object v_i = NOTHING;
        Object v_indices = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_scores = NOTHING;
        Object v_sd = NOTHING;
        Object v_values = NOTHING;
        Object v_z = NOTHING;
        v_n = len(2820013, v_xs);
        if (truth(2821009, less(2821014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(2824009, atMost(2824022, v_threshold, num(0L)))) {
            return UNKNOWN;
        }
        v_m = mean(2827013, v_xs);
        v_sd = pstdev(2828014, v_xs);
        v_indices = array();
        v_values = array();
        v_scores = array();
        v_i = num(0L);
        while (truth(2833009, less(2833017, v_i, v_n))) {
            v_z = num(0L);
            if (truth(2835013, greater(2835019, v_sd, num(0L)))) {
                v_z = divide(2836033, minus(2836028, get(2836024, v_xs, v_i), v_m), v_sd);
            }
            v_scores = append(2838013, v_scores, v_z);
            if (truth(2839013, greater(2839023, abs(2839016, v_z), v_threshold))) {
                v_indices = append(2840017, v_indices, v_i);
                v_values = append(2841017, v_values, get(2841034, v_xs, v_i));
            }
            v_i = plus(2843019, v_i, num(1L));
        }
        return record("indices", v_indices, "values", v_values, "scores", v_scores, "mean", v_m, "stdev", v_sd, "threshold", v_threshold);
    }

    static Object iqrOutliers(Object v_xs, Object v_k) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_indices = NOTHING;
        Object v_lo = NOTHING;
        Object v_n = NOTHING;
        Object v_q1 = NOTHING;
        Object v_q3 = NOTHING;
        Object v_spread = NOTHING;
        Object v_values = NOTHING;
        v_n = len(2852013, v_xs);
        if (truth(2853009, less(2853014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(2856009, less(2856014, v_k, num(0L)))) {
            return UNKNOWN;
        }
        v_q1 = quantile(2859014, v_xs, number("0.25"));
        v_q3 = quantile(2860014, v_xs, number("0.75"));
        v_spread = minus(2861021, v_q3, v_q1);
        v_lo = minus(2862017, v_q1, times(2862021, v_k, v_spread));
        v_hi = plus(2863017, v_q3, times(2863021, v_k, v_spread));
        v_indices = array();
        v_values = array();
        v_i = num(0L);
        while (truth(2867009, less(2867017, v_i, v_n))) {
            if (truth(2868013, (switch (logic(2868027, less(2868022, get(2868018, v_xs, v_i), v_lo))) { case 1 -> true; case 0 -> logicalValue(2868027, greater(2868036, get(2868032, v_xs, v_i), v_hi)); default -> unknownLogical(2868027, greater(2868036, get(2868032, v_xs, v_i), v_hi), true); }))) {
                v_indices = append(2869017, v_indices, v_i);
                v_values = append(2870017, v_values, get(2870034, v_xs, v_i));
            }
            v_i = plus(2872019, v_i, num(1L));
        }
        return record("indices", v_indices, "values", v_values, "lower", v_lo, "upper", v_hi, "q1", v_q1, "q3", v_q3, "iqr", v_spread, "k", v_k);
    }

    static Object helperDist2(Object v_a, Object v_b) {
        Object v_d = NOTHING;
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        Object v_s = NOTHING;
        v_s = num(0L);
        v_i = num(0L);
        v_m = len(2883013, v_a);
        while (truth(2884009, less(2884017, v_i, v_m))) {
            v_d = minus(2885022, get(2885018, v_a, v_i), get(2885025, v_b, v_i));
            v_s = plus(2886019, v_s, times(2886023, v_d, v_d));
            v_i = plus(2887019, v_i, num(1L));
        }
        return v_s;
    }

    static Object helperEuclid(Object v_a, Object v_b) {
        return sqrt(2894016, StatsMultivariate.helperDist2(v_a, v_b));
    }

    static Object helperCopyPoint(Object v_pt) {
        Object v_i = NOTHING;
        Object v_r = NOTHING;
        v_r = array();
        v_i = num(0L);
        while (truth(2902009, less(2902017, v_i, len(2902019, v_pt)))) {
            v_r = append(2903013, v_r, get(2903025, v_pt, v_i));
            v_i = plus(2904019, v_i, num(1L));
        }
        return v_r;
    }

    static Object helperConcat(Object v_a, Object v_b) {
        Object v_i = NOTHING;
        Object v_r = NOTHING;
        v_r = array();
        v_i = num(0L);
        while (truth(2913009, less(2913017, v_i, len(2913019, v_a)))) {
            v_r = append(2914013, v_r, get(2914024, v_a, v_i));
            v_i = plus(2915019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(2918009, less(2918017, v_i, len(2918019, v_b)))) {
            v_r = append(2919013, v_r, get(2919024, v_b, v_i));
            v_i = plus(2920019, v_i, num(1L));
        }
        return v_r;
    }

    static Object kmeans(Object v_data, Object v_k, Object v_max_iter) {
        Object v_best = NOTHING;
        Object v_bestj = NOTHING;
        Object v_c = NOTHING;
        Object v_centroids = NOTHING;
        Object v_changed = NOTHING;
        Object v_chosen = NOTHING;
        Object v_converged = NOTHING;
        Object v_counts = NOTHING;
        Object v_cum = NOTHING;
        Object v_d = NOTHING;
        Object v_d2 = NOTHING;
        Object v_dd = NOTHING;
        Object v_i = NOTHING;
        Object v_inertia = NOTHING;
        Object v_iter = NOTHING;
        Object v_j = NOTHING;
        Object v_labels = NOTHING;
        Object v_lbl = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_picked = NOTHING;
        Object v_row = NOTHING;
        Object v_sums = NOTHING;
        Object v_target = NOTHING;
        Object v_total = NOTHING;
        v_n = len(2933013, v_data);
        if (truth(2934009, equal(2934014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(2937009, less(2937014, v_k, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(2940009, greater(2940014, v_k, v_n))) {
            return UNKNOWN;
        }
        v_p = len(2943013, get(2943021, v_data, num(0L)));
        v_centroids = array();
        v_centroids = append(2948009, v_centroids, StatsMultivariate.helperCopyPoint(get(2948043, v_data, randomInt(2948044, num(0L), minus(2948060, v_n, num(1L))))));
        v_c = num(1L);
        while (truth(2950009, less(2950017, v_c, v_k))) {
            v_d2 = array();
            v_total = num(0L);
            v_i = num(0L);
            while (truth(2954013, less(2954021, v_i, v_n))) {
                v_best = StatsMultivariate.helperDist2(get(2955035, v_data, v_i), get(2955049, v_centroids, num(0L)));
                v_j = num(1L);
                while (truth(2957017, less(2957025, v_j, v_c))) {
                    v_dd = StatsMultivariate.helperDist2(get(2958037, v_data, v_i), get(2958051, v_centroids, v_j));
                    if (truth(2959021, less(2959027, v_dd, v_best))) {
                        v_best = v_dd;
                    }
                    v_j = plus(2962027, v_j, num(1L));
                }
                v_d2 = append(2964017, v_d2, v_best);
                v_total = plus(2965031, v_total, v_best);
                v_i = plus(2966023, v_i, num(1L));
            }
            v_chosen = minus(2968024, v_n, num(1L));
            if (truth(2969013, atMost(2969022, v_total, num(0L)))) {
                v_chosen = randomInt(2970026, num(0L), minus(2970042, v_n, num(1L)));
            } else {
                v_target = times(2972035, random(2972026), v_total);
                v_cum = num(0L);
                v_i = num(0L);
                v_picked = false;
                while (truth(2976017, (switch (logic(2976029, less(2976025, v_i, v_n))) { case 0 -> false; case 1 -> logicalValue(2976029, equal(2976040, v_picked, false)); default -> unknownLogical(2976029, equal(2976040, v_picked, false), false); }))) {
                    v_cum = plus(2977031, v_cum, get(2977035, v_d2, v_i));
                    if (truth(2978021, atLeast(2978028, v_cum, v_target))) {
                        v_chosen = v_i;
                        v_picked = true;
                    }
                    v_i = plus(2982027, v_i, num(1L));
                }
            }
            v_centroids = append(2985013, v_centroids, StatsMultivariate.helperCopyPoint(get(2985047, v_data, v_chosen)));
            v_c = plus(2986019, v_c, num(1L));
        }
        v_labels = array();
        v_i = num(0L);
        while (truth(2992009, less(2992017, v_i, v_n))) {
            v_labels = append(2993013, v_labels, num(0L));
            v_i = plus(2994019, v_i, num(1L));
        }
        v_iter = num(0L);
        v_converged = false;
        while (truth(2998009, (switch (logic(2998031, less(2998020, v_iter, v_max_iter))) { case 0 -> false; case 1 -> logicalValue(2998031, equal(2998045, v_converged, false)); default -> unknownLogical(2998031, equal(2998045, v_converged, false), false); }))) {
            v_changed = false;
            v_i = num(0L);
            while (truth(3001013, less(3001021, v_i, v_n))) {
                v_best = StatsMultivariate.helperDist2(get(3002035, v_data, v_i), get(3002049, v_centroids, num(0L)));
                v_bestj = num(0L);
                v_j = num(1L);
                while (truth(3005017, less(3005025, v_j, v_k))) {
                    v_dd = StatsMultivariate.helperDist2(get(3006037, v_data, v_i), get(3006051, v_centroids, v_j));
                    if (truth(3007021, less(3007027, v_dd, v_best))) {
                        v_best = v_dd;
                        v_bestj = v_j;
                    }
                    v_j = plus(3011027, v_j, num(1L));
                }
                if (truth(3013017, unequal(3013030, get(3013026, v_labels, v_i), v_bestj))) {
                    v_changed = true;
                }
                v_labels = set(3016017, v_labels, v_bestj, v_i);
                v_i = plus(3017023, v_i, num(1L));
            }
            v_sums = array();
            v_counts = array();
            v_j = num(0L);
            while (truth(3023013, less(3023021, v_j, v_k))) {
                v_row = array();
                v_d = num(0L);
                while (truth(3026017, less(3026025, v_d, v_p))) {
                    v_row = append(3027021, v_row, num(0L));
                    v_d = plus(3028027, v_d, num(1L));
                }
                v_sums = append(3030017, v_sums, v_row);
                v_counts = append(3031017, v_counts, num(0L));
                v_j = plus(3032023, v_j, num(1L));
            }
            v_i = num(0L);
            while (truth(3035013, less(3035021, v_i, v_n))) {
                v_lbl = get(3036029, v_labels, v_i);
                v_counts = set(3037017, v_counts, plus(3037043, get(3037037, v_counts, v_lbl), num(1L)), v_lbl);
                v_d = num(0L);
                while (truth(3039017, less(3039025, v_d, v_p))) {
                    v_sums = set(3040021, v_sums, plus(3040049, get(3040045, get(3040040, v_sums, v_lbl), v_d), get(3040058, get(3040055, v_data, v_i), v_d)), v_lbl, v_d);
                    v_d = plus(3041027, v_d, num(1L));
                }
                v_i = plus(3043023, v_i, num(1L));
            }
            v_j = num(0L);
            while (truth(3046013, less(3046021, v_j, v_k))) {
                if (truth(3047017, greater(3047030, get(3047026, v_counts, v_j), num(0L)))) {
                    v_d = num(0L);
                    while (truth(3049021, less(3049029, v_d, v_p))) {
                        v_centroids = set(3050025, v_centroids, divide(3050054, get(3050050, get(3050047, v_sums, v_j), v_d), get(3050062, v_counts, v_j)), v_j, v_d);
                        v_d = plus(3051031, v_d, num(1L));
                    }
                }
                v_j = plus(3054023, v_j, num(1L));
            }
            v_iter = plus(3056025, v_iter, num(1L));
            if (truth(3057013, equal(3057024, v_changed, false))) {
                v_converged = true;
            }
        }
        v_inertia = num(0L);
        v_i = num(0L);
        while (truth(3064009, less(3064017, v_i, v_n))) {
            v_inertia = plus(3065031, v_inertia, StatsMultivariate.helperDist2(get(3065044, v_data, v_i), get(3065058, v_centroids, get(3065065, v_labels, v_i))));
            v_i = plus(3066019, v_i, num(1L));
        }
        return record("labels", v_labels, "centroids", v_centroids, "inertia", v_inertia, "iterations", v_iter, "converged", v_converged, "k", v_k);
    }

    static Object helperLinkDist(Object v_ca, Object v_cb, Object v_pd, Object v_method) {
        Object v_acc = NOTHING;
        Object v_cnt = NOTHING;
        Object v_d = NOTHING;
        Object v_first = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        v_first = true;
        v_acc = num(0L);
        v_cnt = num(0L);
        v_i = num(0L);
        while (truth(3080009, less(3080017, v_i, len(3080019, v_ca)))) {
            v_j = num(0L);
            while (truth(3082013, less(3082021, v_j, len(3082023, v_cb)))) {
                v_d = get(3083030, get(3083023, v_pd, get(3083026, v_ca, v_i)), get(3083033, v_cb, v_j));
                if (truth(3084017, equal(3084027, v_method, "single"))) {
                    if (truth(3085021, v_first)) {
                        v_acc = v_d;
                        v_first = false;
                    } else {
                        if (truth(3089025, less(3089030, v_d, v_acc))) {
                            v_acc = v_d;
                        }
                    }
                } else {
                    if (truth(3094021, equal(3094031, v_method, "complete"))) {
                        if (truth(3095025, v_first)) {
                            v_acc = v_d;
                            v_first = false;
                        } else {
                            if (truth(3099029, greater(3099034, v_d, v_acc))) {
                                v_acc = v_d;
                            }
                        }
                    } else {
                        v_acc = plus(3104035, v_acc, v_d);
                        v_cnt = plus(3105035, v_cnt, num(1L));
                    }
                }
                v_j = plus(3108023, v_j, num(1L));
            }
            v_i = plus(3110019, v_i, num(1L));
        }
        if (truth(3112009, equal(3112019, v_method, "average"))) {
            if (truth(3113013, greater(3113020, v_cnt, num(0L)))) {
                return divide(3114028, v_acc, v_cnt);
            }
            return num(0L);
        }
        return v_acc;
    }

    static Object hierarchical(Object v_data, Object v_method) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_bd = NOTHING;
        Object v_bi = NOTHING;
        Object v_bj = NOTHING;
        Object v_dd = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_id1 = NOTHING;
        Object v_id2 = NOTHING;
        Object v_ids = NOTHING;
        Object v_j = NOTHING;
        Object v_lo = NOTHING;
        Object v_members = NOTHING;
        Object v_merged = NOTHING;
        Object v_merges = NOTHING;
        Object v_n = NOTHING;
        Object v_newids = NOTHING;
        Object v_newmembers = NOTHING;
        Object v_next_id = NOTHING;
        Object v_pd = NOTHING;
        Object v_row = NOTHING;
        Object v_sz = NOTHING;
        Object v_t = NOTHING;
        v_n = len(3126013, v_data);
        if (truth(3127009, less(3127014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3130009, (switch (logic(3130056, (switch (logic(3130031, unequal(3130019, v_method, "single"))) { case 0 -> false; case 1 -> logicalValue(3130031, unequal(3130042, v_method, "complete")); default -> unknownLogical(3130031, unequal(3130042, v_method, "complete"), false); }))) { case 0 -> false; case 1 -> logicalValue(3130056, unequal(3130067, v_method, "average")); default -> unknownLogical(3130056, unequal(3130067, v_method, "average"), false); }))) {
            return UNKNOWN;
        }
        v_pd = array();
        v_i = num(0L);
        while (truth(3136009, less(3136017, v_i, v_n))) {
            v_row = array();
            v_j = num(0L);
            while (truth(3139013, less(3139021, v_j, v_n))) {
                v_row = append(3140017, v_row, StatsMultivariate.helperEuclid(get(3140041, v_data, v_i), get(3140050, v_data, v_j)));
                v_j = plus(3141023, v_j, num(1L));
            }
            v_pd = append(3143013, v_pd, v_row);
            v_i = plus(3144019, v_i, num(1L));
        }
        v_members = array();
        v_ids = array();
        v_i = num(0L);
        while (truth(3151009, less(3151017, v_i, v_n))) {
            v_members = append(3152013, v_members, array(v_i));
            v_ids = append(3153013, v_ids, v_i);
            v_i = plus(3154019, v_i, num(1L));
        }
        v_merges = array();
        v_next_id = v_n;
        while (truth(3158009, greater(3158028, len(3158015, v_members), num(1L)))) {
            v_bi = num(0L);
            v_bj = num(1L);
            v_bd = StatsMultivariate.helperLinkDist(get(3161036, v_members, num(0L)), get(3161048, v_members, num(1L)), v_pd, v_method);
            v_a = num(0L);
            while (truth(3163013, less(3163021, v_a, len(3163023, v_members)))) {
                v_b = plus(3164023, v_a, num(1L));
                while (truth(3165017, less(3165025, v_b, len(3165027, v_members)))) {
                    v_dd = StatsMultivariate.helperLinkDist(get(3166044, v_members, v_a), get(3166056, v_members, v_b), v_pd, v_method);
                    if (truth(3167021, less(3167027, v_dd, v_bd))) {
                        v_bd = v_dd;
                        v_bi = v_a;
                        v_bj = v_b;
                    }
                    v_b = plus(3172027, v_b, num(1L));
                }
                v_a = plus(3174023, v_a, num(1L));
            }
            v_id1 = get(3176022, v_ids, v_bi);
            v_id2 = get(3177022, v_ids, v_bj);
            v_lo = v_id1;
            v_hi = v_id2;
            if (truth(3180013, less(3180020, v_id2, v_id1))) {
                v_lo = v_id2;
                v_hi = v_id1;
            }
            v_sz = plus(3184035, len(3184018, get(3184029, v_members, v_bi)), len(3184037, get(3184048, v_members, v_bj)));
            v_merges = append(3185013, v_merges, array(v_lo, v_hi, v_bd, v_sz));
            v_merged = StatsMultivariate.helperConcat(get(3186037, v_members, v_bi), get(3186050, v_members, v_bj));
            v_newmembers = array();
            v_newids = array();
            v_t = num(0L);
            while (truth(3190013, less(3190021, v_t, len(3190023, v_members)))) {
                if (truth(3191017, (switch (logic(3191028, unequal(3191022, v_t, v_bi))) { case 0 -> false; case 1 -> logicalValue(3191028, unequal(3191034, v_t, v_bj)); default -> unknownLogical(3191028, unequal(3191034, v_t, v_bj), false); }))) {
                    v_newmembers = append(3192021, v_newmembers, get(3192047, v_members, v_t));
                    v_newids = append(3193021, v_newids, get(3193039, v_ids, v_t));
                }
                v_t = plus(3195023, v_t, num(1L));
            }
            v_newmembers = append(3197013, v_newmembers, v_merged);
            v_newids = append(3198013, v_newids, v_next_id);
            v_members = v_newmembers;
            v_ids = v_newids;
            v_next_id = plus(3201031, v_next_id, num(1L));
        }
        return record("merges", v_merges, "n", v_n, "method", v_method);
    }

    static Object cutTree(Object v_model, Object v_k) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_i = NOTHING;
        Object v_id = NOTHING;
        Object v_labels = NOTHING;
        Object v_lbl = NOTHING;
        Object v_m = NOTHING;
        Object v_members = NOTHING;
        Object v_merges = NOTHING;
        Object v_n = NOTHING;
        Object v_nmerge = NOTHING;
        Object v_row = NOTHING;
        Object v_t = NOTHING;
        Object v_total_ids = NOTHING;
        v_n = get(3209018, v_model, "n");
        v_merges = get(3210023, v_model, "merges");
        if (truth(3211009, less(3211014, v_k, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3214009, greater(3214014, v_k, v_n))) {
            return UNKNOWN;
        }
        v_total_ids = minus(3217027, times(3217023, num(2L), v_n), num(1L));
        v_members = array();
        v_i = num(0L);
        while (truth(3220009, less(3220017, v_i, v_total_ids))) {
            v_members = append(3221013, v_members, array());
            v_i = plus(3222019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(3225009, less(3225017, v_i, v_n))) {
            v_members = set(3226013, v_members, array(v_i), v_i);
            v_i = plus(3227019, v_i, num(1L));
        }
        v_nmerge = minus(3229020, v_n, v_k);
        v_m = num(0L);
        while (truth(3231009, less(3231017, v_m, v_nmerge))) {
            v_row = get(3232025, v_merges, v_m);
            v_a = get(3233020, v_row, num(0L));
            v_b = get(3234020, v_row, num(1L));
            v_members = set(3235013, v_members, StatsMultivariate.helperConcat(get(3235045, v_members, v_a), get(3235057, v_members, v_b)), plus(3235023, v_n, v_m));
            v_members = set(3236013, v_members, array(), v_a);
            v_members = set(3237013, v_members, array(), v_b);
            v_m = plus(3238019, v_m, num(1L));
        }
        v_labels = array();
        v_i = num(0L);
        while (truth(3242009, less(3242017, v_i, v_n))) {
            v_labels = append(3243013, v_labels, num(0L));
            v_i = plus(3244019, v_i, num(1L));
        }
        v_lbl = num(0L);
        v_id = num(0L);
        while (truth(3248009, less(3248018, v_id, v_total_ids))) {
            if (truth(3249013, greater(3249033, len(3249016, get(3249027, v_members, v_id)), num(0L)))) {
                v_t = num(0L);
                while (truth(3251017, less(3251025, v_t, len(3251027, get(3251038, v_members, v_id))))) {
                    v_labels = set(3252021, v_labels, v_lbl, get(3252039, get(3252035, v_members, v_id), v_t));
                    v_t = plus(3253027, v_t, num(1L));
                }
                v_lbl = plus(3255027, v_lbl, num(1L));
            }
            v_id = plus(3257021, v_id, num(1L));
        }
        return v_labels;
    }

    static Object helperJacobiEigen(Object v_a) {
        Object v_app = NOTHING;
        Object v_apq = NOTHING;
        Object v_aqq = NOTHING;
        Object v_col = NOTHING;
        Object v_converged = NOTHING;
        Object v_cs = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_off = NOTHING;
        Object v_p = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_s = NOTHING;
        Object v_sn = NOTHING;
        Object v_spr = NOTHING;
        Object v_sqr = NOTHING;
        Object v_srp = NOTHING;
        Object v_srq = NOTHING;
        Object v_sweep = NOTHING;
        Object v_t = NOTHING;
        Object v_theta = NOTHING;
        Object v_v = NOTHING;
        Object v_values = NOTHING;
        Object v_vectors = NOTHING;
        Object v_vrp = NOTHING;
        Object v_vrq = NOTHING;
        v_n = len(3269013, v_a);
        v_s = array();
        v_i = num(0L);
        while (truth(3272009, less(3272017, v_i, v_n))) {
            v_row = array();
            v_j = num(0L);
            while (truth(3275013, less(3275021, v_j, v_n))) {
                v_row = append(3276017, v_row, get(3276033, get(3276030, v_a, v_i), v_j));
                v_j = plus(3277023, v_j, num(1L));
            }
            v_s = append(3279013, v_s, v_row);
            v_i = plus(3280019, v_i, num(1L));
        }
        v_v = matrixMatIdentity(3282013, v_n);
        v_sweep = num(0L);
        v_converged = false;
        while (truth(3285009, (switch (logic(3285027, less(3285021, v_sweep, num(100L)))) { case 0 -> false; case 1 -> logicalValue(3285027, equal(3285041, v_converged, false)); default -> unknownLogical(3285027, equal(3285041, v_converged, false), false); }))) {
            v_off = num(0L);
            v_p = num(0L);
            while (truth(3288013, less(3288021, v_p, minus(3288025, v_n, num(1L))))) {
                v_q = plus(3289023, v_p, num(1L));
                while (truth(3290017, less(3290025, v_q, v_n))) {
                    v_off = plus(3291031, v_off, abs(3291033, get(3291041, get(3291038, v_s, v_p), v_q)));
                    v_q = plus(3292027, v_q, num(1L));
                }
                v_p = plus(3294023, v_p, num(1L));
            }
            if (truth(3296013, less(3296020, v_off, number("0.00000000000001")))) {
                v_converged = true;
            } else {
                v_p = num(0L);
                while (truth(3300017, less(3300025, v_p, minus(3300029, v_n, num(1L))))) {
                    v_q = plus(3301027, v_p, num(1L));
                    while (truth(3302021, less(3302029, v_q, v_n))) {
                        v_apq = get(3303035, get(3303032, v_s, v_p), v_q);
                        if (truth(3304025, greater(3304037, abs(3304028, v_apq), num(0L)))) {
                            v_app = get(3305039, get(3305036, v_s, v_p), v_p);
                            v_aqq = get(3306039, get(3306036, v_s, v_q), v_q);
                            v_theta = divide(3307049, minus(3307042, v_aqq, v_app), times(3307054, num(2L), v_apq));
                            v_t = num(0L);
                            if (truth(3309029, atLeast(3309038, v_theta, num(0L)))) {
                                v_t = divide(3310039, num(1L), plus(3310048, v_theta, sqrt(3310050, plus(3310069, times(3310061, v_theta, v_theta), num(1L)))));
                            } else {
                                v_t = minus(3312039, num(0L), divide(3312043, num(1L), plus(3312056, minus(3312048, num(0L), v_theta), sqrt(3312058, plus(3312077, times(3312069, v_theta, v_theta), num(1L))))));
                            }
                            v_cs = divide(3314036, num(1L), sqrt(3314038, plus(3314049, times(3314045, v_t, v_t), num(1L))));
                            v_sn = times(3315036, v_t, v_cs);
                            v_r = num(0L);
                            while (truth(3318029, less(3318037, v_r, v_n))) {
                                v_srp = get(3319043, get(3319040, v_s, v_r), v_p);
                                v_srq = get(3320043, get(3320040, v_s, v_r), v_q);
                                v_s = set(3321033, v_s, minus(3321052, times(3321046, v_cs, v_srp), times(3321057, v_sn, v_srq)), v_r, v_p);
                                v_s = set(3322033, v_s, plus(3322052, times(3322046, v_sn, v_srp), times(3322057, v_cs, v_srq)), v_r, v_q);
                                v_r = plus(3323039, v_r, num(1L));
                            }
                            v_r = num(0L);
                            while (truth(3327029, less(3327037, v_r, v_n))) {
                                v_spr = get(3328043, get(3328040, v_s, v_p), v_r);
                                v_sqr = get(3329043, get(3329040, v_s, v_q), v_r);
                                v_s = set(3330033, v_s, minus(3330052, times(3330046, v_cs, v_spr), times(3330057, v_sn, v_sqr)), v_p, v_r);
                                v_s = set(3331033, v_s, plus(3331052, times(3331046, v_sn, v_spr), times(3331057, v_cs, v_sqr)), v_q, v_r);
                                v_r = plus(3332039, v_r, num(1L));
                            }
                            v_r = num(0L);
                            while (truth(3336029, less(3336037, v_r, v_n))) {
                                v_vrp = get(3337043, get(3337040, v_v, v_r), v_p);
                                v_vrq = get(3338043, get(3338040, v_v, v_r), v_q);
                                v_v = set(3339033, v_v, minus(3339052, times(3339046, v_cs, v_vrp), times(3339057, v_sn, v_vrq)), v_r, v_p);
                                v_v = set(3340033, v_v, plus(3340052, times(3340046, v_sn, v_vrp), times(3340057, v_cs, v_vrq)), v_r, v_q);
                                v_r = plus(3341039, v_r, num(1L));
                            }
                        }
                        v_q = plus(3344031, v_q, num(1L));
                    }
                    v_p = plus(3346027, v_p, num(1L));
                }
            }
            v_sweep = plus(3349027, v_sweep, num(1L));
        }
        v_values = array();
        v_i = num(0L);
        while (truth(3353009, less(3353017, v_i, v_n))) {
            v_values = append(3354013, v_values, get(3354032, get(3354029, v_s, v_i), v_i));
            v_i = plus(3355019, v_i, num(1L));
        }
        v_vectors = array();
        v_i = num(0L);
        while (truth(3359009, less(3359017, v_i, v_n))) {
            v_col = array();
            v_r = num(0L);
            while (truth(3362013, less(3362021, v_r, v_n))) {
                v_col = append(3363017, v_col, get(3363033, get(3363030, v_v, v_r), v_i));
                v_r = plus(3364023, v_r, num(1L));
            }
            v_vectors = append(3366013, v_vectors, v_col);
            v_i = plus(3367019, v_i, num(1L));
        }
        return record("values", v_values, "vectors", v_vectors);
    }

    static Object pca(Object v_data, Object v_ncomp) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_bigabs = NOTHING;
        Object v_bigval = NOTHING;
        Object v_bmax = NOTHING;
        Object v_c = NOTHING;
        Object v_centered = NOTHING;
        Object v_comp = NOTHING;
        Object v_components = NOTHING;
        Object v_cov = NOTHING;
        Object v_eig = NOTHING;
        Object v_explained = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_j = NOTHING;
        Object v_means = NOTHING;
        Object v_n = NOTHING;
        Object v_order = NOTHING;
        Object v_p = NOTHING;
        Object v_ratio = NOTHING;
        Object v_row = NOTHING;
        Object v_sab = NOTHING;
        Object v_sc = NOTHING;
        Object v_scores = NOTHING;
        Object v_sgn = NOTHING;
        Object v_sj = NOTHING;
        Object v_tmp = NOTHING;
        Object v_totvar = NOTHING;
        Object v_vals = NOTHING;
        Object v_vec = NOTHING;
        Object v_vecs = NOTHING;
        v_n = len(3382013, v_data);
        if (truth(3383009, less(3383014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_p = len(3386013, get(3386021, v_data, num(0L)));
        if (truth(3387009, less(3387018, v_ncomp, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(3390009, greater(3390018, v_ncomp, v_p))) {
            return UNKNOWN;
        }
        v_means = array();
        v_j = num(0L);
        while (truth(3395009, less(3395017, v_j, v_p))) {
            v_sj = num(0L);
            v_i = num(0L);
            while (truth(3398013, less(3398021, v_i, v_n))) {
                v_sj = plus(3399025, v_sj, get(3399034, get(3399031, v_data, v_i), v_j));
                v_i = plus(3400023, v_i, num(1L));
            }
            v_means = append(3402013, v_means, divide(3402030, v_sj, v_n));
            v_j = plus(3403019, v_j, num(1L));
        }
        v_centered = array();
        v_i = num(0L);
        while (truth(3407009, less(3407017, v_i, v_n))) {
            v_row = array();
            v_j = num(0L);
            while (truth(3410013, less(3410021, v_j, v_p))) {
                v_row = append(3411017, v_row, minus(3411040, get(3411036, get(3411033, v_data, v_i), v_j), get(3411047, v_means, v_j)));
                v_j = plus(3412023, v_j, num(1L));
            }
            v_centered = append(3414013, v_centered, v_row);
            v_i = plus(3415019, v_i, num(1L));
        }
        v_cov = array();
        v_a = num(0L);
        while (truth(3419009, less(3419017, v_a, v_p))) {
            v_row = array();
            v_b = num(0L);
            while (truth(3422013, less(3422021, v_b, v_p))) {
                v_sab = num(0L);
                v_i = num(0L);
                while (truth(3425017, less(3425025, v_i, v_n))) {
                    v_sab = plus(3426031, v_sab, times(3426048, get(3426044, get(3426041, v_centered, v_i), v_a), get(3426061, get(3426058, v_centered, v_i), v_b)));
                    v_i = plus(3427027, v_i, num(1L));
                }
                v_row = append(3429017, v_row, divide(3429033, v_sab, minus(3429038, v_n, num(1L))));
                v_b = plus(3430023, v_b, num(1L));
            }
            v_cov = append(3432013, v_cov, v_row);
            v_a = plus(3433019, v_a, num(1L));
        }
        v_eig = StatsMultivariate.helperJacobiEigen(v_cov);
        v_vals = get(3436019, v_eig, "values");
        v_vecs = get(3437019, v_eig, "vectors");
        v_order = array();
        v_i = num(0L);
        while (truth(3441009, less(3441017, v_i, v_p))) {
            v_order = append(3442013, v_order, v_i);
            v_i = plus(3443019, v_i, num(1L));
        }
        v_a = num(0L);
        while (truth(3446009, less(3446017, v_a, v_p))) {
            v_bmax = v_a;
            v_b = plus(3448019, v_a, num(1L));
            while (truth(3449013, less(3449021, v_b, v_p))) {
                if (truth(3450017, greater(3450035, get(3450024, v_vals, get(3450030, v_order, v_b)), get(3450041, v_vals, get(3450047, v_order, v_bmax))))) {
                    v_bmax = v_b;
                }
                v_b = plus(3453023, v_b, num(1L));
            }
            v_tmp = get(3455024, v_order, v_a);
            v_order = set(3456013, v_order, get(3456029, v_order, v_bmax), v_a);
            v_order = set(3457013, v_order, v_tmp, v_bmax);
            v_a = plus(3458019, v_a, num(1L));
        }
        v_totvar = num(0L);
        v_j = num(0L);
        while (truth(3462009, less(3462017, v_j, v_p))) {
            v_totvar = plus(3463029, v_totvar, get(3463035, v_vals, v_j));
            v_j = plus(3464019, v_j, num(1L));
        }
        v_components = array();
        v_explained = array();
        v_ratio = array();
        v_c = num(0L);
        while (truth(3470009, less(3470017, v_c, v_ncomp))) {
            v_idx = get(3471024, v_order, v_c);
            v_vec = get(3472023, v_vecs, v_idx);
            v_bigabs = num(0L);
            v_bigval = num(0L);
            v_j = num(0L);
            while (truth(3477013, less(3477021, v_j, v_p))) {
                if (truth(3478017, greater(3478032, abs(3478020, get(3478027, v_vec, v_j)), v_bigabs))) {
                    v_bigabs = abs(3479030, get(3479037, v_vec, v_j));
                    v_bigval = get(3480033, v_vec, v_j);
                }
                v_j = plus(3482023, v_j, num(1L));
            }
            v_sgn = num(1L);
            if (truth(3485013, less(3485023, v_bigval, num(0L)))) {
                v_sgn = minus(3486025, num(0L), num(1L));
            }
            v_comp = array();
            v_j = num(0L);
            while (truth(3490013, less(3490021, v_j, v_p))) {
                v_comp = append(3491017, v_comp, times(3491034, v_sgn, get(3491039, v_vec, v_j)));
                v_j = plus(3492023, v_j, num(1L));
            }
            v_components = append(3494013, v_components, v_comp);
            v_explained = append(3495013, v_explained, get(3495035, v_vals, v_idx));
            if (truth(3496013, greater(3496023, v_totvar, num(0L)))) {
                v_ratio = append(3497017, v_ratio, divide(3497041, get(3497035, v_vals, v_idx), v_totvar));
            } else {
                v_ratio = append(3499017, v_ratio, num(0L));
            }
            v_c = plus(3501019, v_c, num(1L));
        }
        v_scores = array();
        v_i = num(0L);
        while (truth(3505009, less(3505017, v_i, v_n))) {
            v_row = array();
            v_c = num(0L);
            while (truth(3508013, less(3508021, v_c, v_ncomp))) {
                v_sc = num(0L);
                v_j = num(0L);
                while (truth(3511017, less(3511025, v_j, v_p))) {
                    v_sc = plus(3512029, v_sc, times(3512046, get(3512042, get(3512039, v_centered, v_i), v_j), get(3512061, get(3512058, v_components, v_c), v_j)));
                    v_j = plus(3513027, v_j, num(1L));
                }
                v_row = append(3515017, v_row, v_sc);
                v_c = plus(3516023, v_c, num(1L));
            }
            v_scores = append(3518013, v_scores, v_row);
            v_i = plus(3519019, v_i, num(1L));
        }
        return record("components", v_components, "explained_variance", v_explained, "explained_variance_ratio", v_ratio, "scores", v_scores, "mean", v_means, "n", v_n);
    }

}
