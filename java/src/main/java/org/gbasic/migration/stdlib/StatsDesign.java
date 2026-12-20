package org.gbasic.migration.stdlib;


import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsDesign {
    private StatsDesign() {}

    static Object helperRangeCdf(Object v_w, Object v_k) {
        Object v_coef = NOTHING;
        Object v_d = NOTHING;
        Object v_h = NOTHING;
        Object v_i = NOTHING;
        Object v_km1 = NOTHING;
        Object v_nz = NOTHING;
        Object v_sp = NOTHING;
        Object v_term = NOTHING;
        Object v_total = NOTHING;
        Object v_z = NOTHING;
        Object v_zb = NOTHING;
        if (truth(4518009, atMost(4518014, v_w, num(0L)))) {
            return num(0L);
        }
        v_nz = num(160L);
        v_zb = number("7.5");
        v_h = divide(4523022, times(4523016, num(2L), v_zb), v_nz);
        v_km1 = minus(4524017, v_k, num(1L));
        v_sp = StatsDistributions.helperSqrt2pi();
        v_z = minus(4526015, num(0L), v_zb);
        v_d = minus(4527030, StatsDistributions.helperNormCdfStd(v_z), StatsDistributions.helperNormCdfStd(minus(4527048, v_z, v_w)));
        v_total = times(4528043, divide(4528037, exp(4528018, minus(4528024, num(0L), divide(4528032, times(4528028, v_z, v_z), num(2L)))), v_sp), pow(4528045, v_d, v_km1));
        v_z = v_zb;
        v_d = minus(4530030, StatsDistributions.helperNormCdfStd(v_z), StatsDistributions.helperNormCdfStd(minus(4530048, v_z, v_w)));
        v_total = plus(4531023, v_total, times(4531051, divide(4531045, exp(4531026, minus(4531032, num(0L), divide(4531040, times(4531036, v_z, v_z), num(2L)))), v_sp), pow(4531053, v_d, v_km1)));
        v_coef = num(4L);
        v_i = num(1L);
        while (truth(4534009, less(4534017, v_i, v_nz))) {
            v_z = plus(4535026, minus(4535020, num(0L), v_zb), times(4535030, v_i, v_h));
            v_d = minus(4536034, StatsDistributions.helperNormCdfStd(v_z), StatsDistributions.helperNormCdfStd(minus(4536052, v_z, v_w)));
            v_term = times(4537046, divide(4537040, exp(4537021, minus(4537027, num(0L), divide(4537035, times(4537031, v_z, v_z), num(2L)))), v_sp), pow(4537048, v_d, v_km1));
            v_total = plus(4538027, v_total, times(4538034, v_coef, v_term));
            v_coef = minus(4539022, num(6L), v_coef);
            v_i = plus(4540019, v_i, num(1L));
        }
        return divide(4542030, times(4542026, times(4542018, v_k, v_total), v_h), num(3L));
    }

    static Object helperPtukey(Object v_q, Object v_k, Object v_v) {
        Object v_c = NOTHING;
        Object v_coef = NOTHING;
        Object v_f = NOTHING;
        Object v_h = NOTHING;
        Object v_i = NOTHING;
        Object v_lc = NOTHING;
        Object v_ns = NOTHING;
        Object v_smax = NOTHING;
        Object v_sv = NOTHING;
        Object v_total = NOTHING;
        if (truth(4549009, atMost(4549014, v_q, num(0L)))) {
            return num(0L);
        }
        if (truth(4552009, atMost(4552014, v_v, num(0L)))) {
            return UNKNOWN;
        }
        v_c = divide(4555015, v_v, num(2L));
        v_lc = minus(4556044, minus(4556025, times(4556016, v_c, log(4556018, v_v)), times(4556035, minus(4556030, v_c, num(1L)), log(4556037, num(2L)))), lgamma(4556046, v_c));
        v_smax = sqrt(4557016, divide(4557048, StatsDistributions.chi2Quantile(number("0.999999"), v_v), v_v));
        v_ns = num(80L);
        v_h = divide(4559018, v_smax, v_ns);
        v_sv = v_smax;
        v_total = times(4561063, exp(4561017, minus(4561044, plus(4561024, v_lc, times(4561034, minus(4561029, v_v, num(1L)), log(4561036, v_sv))), divide(4561058, times(4561053, times(4561048, v_v, v_sv), v_sv), num(2L)))), StatsDesign.helperRangeCdf(times(4561078, v_q, v_sv), v_k));
        v_coef = num(4L);
        v_i = num(1L);
        while (truth(4564009, less(4564017, v_i, v_ns))) {
            v_sv = times(4565020, v_i, v_h);
            v_f = exp(4566017, minus(4566044, plus(4566024, v_lc, times(4566034, minus(4566029, v_v, num(1L)), log(4566036, v_sv))), divide(4566058, times(4566053, times(4566048, v_v, v_sv), v_sv), num(2L))));
            v_total = plus(4567027, v_total, times(4567038, times(4567034, v_coef, v_f), StatsDesign.helperRangeCdf(times(4567053, v_q, v_sv), v_k)));
            v_coef = minus(4568022, num(6L), v_coef);
            v_i = plus(4569019, v_i, num(1L));
        }
        return divide(4571026, times(4571022, v_total, v_h), num(3L));
    }

    static Object helperQtukey(Object v_p, Object v_k, Object v_v) {
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_lo = NOTHING;
        Object v_mid = NOTHING;
        if (truth(4576009, atMost(4576014, v_p, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4579009, atLeast(4579014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_lo = num(0L);
        v_hi = num(100L);
        v_i = num(0L);
        while (truth(4585009, less(4585017, v_i, num(60L)))) {
            v_mid = divide(4586029, plus(4586023, v_lo, v_hi), num(2L));
            if (truth(4587013, less(4587035, StatsDesign.helperPtukey(v_mid, v_k, v_v), v_p))) {
                v_lo = v_mid;
            } else {
                v_hi = v_mid;
            }
            if (truth(4592013, less(4592024, minus(4592019, v_hi, v_lo), number("0.0001")))) {
                break;
            }
            v_i = plus(4595019, v_i, num(1L));
        }
        return divide(4597026, plus(4597020, v_lo, v_hi), num(2L));
    }

    static Object anovaTwoway(Object v_cells) {
        Object v_a = NOTHING;
        Object v_amean = NOTHING;
        Object v_b = NOTHING;
        Object v_bmean = NOTHING;
        Object v_cm = NOTHING;
        Object v_d = NOTHING;
        Object v_dfa = NOTHING;
        Object v_dfab = NOTHING;
        Object v_dfb = NOTHING;
        Object v_dfe = NOTHING;
        Object v_fa = NOTHING;
        Object v_fab = NOTHING;
        Object v_fb = NOTHING;
        Object v_grand = NOTHING;
        Object v_i = NOTHING;
        Object v_inter = NOTHING;
        Object v_j = NOTHING;
        Object v_msa = NOTHING;
        Object v_msab = NOTHING;
        Object v_msb = NOTHING;
        Object v_mse = NOTHING;
        Object v_n = NOTHING;
        Object v_ntot = NOTHING;
        Object v_r = NOTHING;
        Object v_ra = NOTHING;
        Object v_rab = NOTHING;
        Object v_rb = NOTHING;
        Object v_re = NOTHING;
        Object v_s = NOTHING;
        Object v_ssa = NOTHING;
        Object v_ssab = NOTHING;
        Object v_ssb = NOTHING;
        Object v_sse = NOTHING;
        v_a = len(4606013, v_cells);
        if (truth(4607009, less(4607014, v_a, num(2L)))) {
            return UNKNOWN;
        }
        v_b = len(4610013, get(4610022, v_cells, num(0L)));
        if (truth(4611009, less(4611014, v_b, num(2L)))) {
            return UNKNOWN;
        }
        v_n = len(4614013, get(4614025, get(4614022, v_cells, num(0L)), num(0L)));
        if (truth(4615009, less(4615014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_grand = num(0L);
        v_ntot = num(0L);
        v_i = num(0L);
        while (truth(4621009, less(4621017, v_i, v_a))) {
            if (truth(4622013, unequal(4622030, len(4622016, get(4622025, v_cells, v_i)), v_b))) {
                return UNKNOWN;
            }
            v_j = num(0L);
            while (truth(4626013, less(4626021, v_j, v_b))) {
                if (truth(4627017, unequal(4627037, len(4627020, get(4627032, get(4627029, v_cells, v_i), v_j)), v_n))) {
                    return UNKNOWN;
                }
                v_r = num(0L);
                while (truth(4631017, less(4631025, v_r, v_n))) {
                    v_grand = plus(4632035, v_grand, get(4632048, get(4632045, get(4632042, v_cells, v_i), v_j), v_r));
                    v_ntot = plus(4633033, v_ntot, num(1L));
                    v_r = plus(4634027, v_r, num(1L));
                }
                v_j = plus(4636023, v_j, num(1L));
            }
            v_i = plus(4638019, v_i, num(1L));
        }
        v_grand = divide(4640023, v_grand, v_ntot);
        v_amean = array();
        v_i = num(0L);
        while (truth(4644009, less(4644017, v_i, v_a))) {
            v_s = num(0L);
            v_j = num(0L);
            while (truth(4647013, less(4647021, v_j, v_b))) {
                v_r = num(0L);
                while (truth(4649017, less(4649025, v_r, v_n))) {
                    v_s = plus(4650027, v_s, get(4650040, get(4650037, get(4650034, v_cells, v_i), v_j), v_r));
                    v_r = plus(4651027, v_r, num(1L));
                }
                v_j = plus(4653023, v_j, num(1L));
            }
            v_amean = append(4655013, v_amean, divide(4655029, v_s, times(4655034, v_b, v_n)));
            v_i = plus(4656019, v_i, num(1L));
        }
        v_bmean = array();
        v_j = num(0L);
        while (truth(4661009, less(4661017, v_j, v_b))) {
            v_s = num(0L);
            v_i = num(0L);
            while (truth(4664013, less(4664021, v_i, v_a))) {
                v_r = num(0L);
                while (truth(4666017, less(4666025, v_r, v_n))) {
                    v_s = plus(4667027, v_s, get(4667040, get(4667037, get(4667034, v_cells, v_i), v_j), v_r));
                    v_r = plus(4668027, v_r, num(1L));
                }
                v_i = plus(4670023, v_i, num(1L));
            }
            v_bmean = append(4672013, v_bmean, divide(4672029, v_s, times(4672034, v_a, v_n)));
            v_j = plus(4673019, v_j, num(1L));
        }
        v_ssa = num(0L);
        v_i = num(0L);
        while (truth(4677009, less(4677017, v_i, v_a))) {
            v_ssa = plus(4678023, v_ssa, times(4678044, minus(4678035, get(4678031, v_amean, v_i), v_grand), minus(4678056, get(4678052, v_amean, v_i), v_grand)));
            v_i = plus(4679019, v_i, num(1L));
        }
        v_ssa = times(4681021, times(4681017, v_b, v_n), v_ssa);
        v_ssb = num(0L);
        v_j = num(0L);
        while (truth(4684009, less(4684017, v_j, v_b))) {
            v_ssb = plus(4685023, v_ssb, times(4685044, minus(4685035, get(4685031, v_bmean, v_j), v_grand), minus(4685056, get(4685052, v_bmean, v_j), v_grand)));
            v_j = plus(4686019, v_j, num(1L));
        }
        v_ssb = times(4688021, times(4688017, v_a, v_n), v_ssb);
        v_ssab = num(0L);
        v_sse = num(0L);
        v_i = num(0L);
        while (truth(4692009, less(4692017, v_i, v_a))) {
            v_j = num(0L);
            while (truth(4694013, less(4694021, v_j, v_b))) {
                v_cm = num(0L);
                v_r = num(0L);
                while (truth(4697017, less(4697025, v_r, v_n))) {
                    v_cm = plus(4698029, v_cm, get(4698042, get(4698039, get(4698036, v_cells, v_i), v_j), v_r));
                    v_r = plus(4699027, v_r, num(1L));
                }
                v_cm = divide(4701025, v_cm, v_n);
                v_inter = plus(4702050, minus(4702039, minus(4702028, v_cm, get(4702035, v_amean, v_i)), get(4702046, v_bmean, v_j)), v_grand);
                v_ssab = plus(4703029, v_ssab, times(4703037, v_inter, v_inter));
                v_r = num(0L);
                while (truth(4705017, less(4705025, v_r, v_n))) {
                    v_d = minus(4706040, get(4706036, get(4706033, get(4706030, v_cells, v_i), v_j), v_r), v_cm);
                    v_sse = plus(4707031, v_sse, times(4707035, v_d, v_d));
                    v_r = plus(4708027, v_r, num(1L));
                }
                v_j = plus(4710023, v_j, num(1L));
            }
            v_i = plus(4712019, v_i, num(1L));
        }
        v_ssab = times(4714018, v_n, v_ssab);
        v_dfa = minus(4715017, v_a, num(1L));
        v_dfb = minus(4716017, v_b, num(1L));
        v_dfab = times(4717024, minus(4717019, v_a, num(1L)), minus(4717029, v_b, num(1L)));
        v_dfe = times(4718021, times(4718017, v_a, v_b), minus(4718026, v_n, num(1L)));
        if (truth(4719009, less(4719016, v_dfe, num(1L)))) {
            return UNKNOWN;
        }
        v_mse = divide(4722019, v_sse, v_dfe);
        if (truth(4723009, atMost(4723016, v_mse, num(0L)))) {
            return UNKNOWN;
        }
        v_msa = divide(4726019, v_ssa, v_dfa);
        v_msb = divide(4727019, v_ssb, v_dfb);
        v_msab = divide(4728021, v_ssab, v_dfab);
        v_fa = divide(4729018, v_msa, v_mse);
        v_fb = divide(4730018, v_msb, v_mse);
        v_fab = divide(4731020, v_msab, v_mse);
        v_ra = record("ss", v_ssa, "df", v_dfa, "ms", v_msa, "statistic", v_fa, "p_value", minus(4732069, num(1L), StatsDistributions.fCdf(v_fa, v_dfa, v_dfe)));
        v_rb = record("ss", v_ssb, "df", v_dfb, "ms", v_msb, "statistic", v_fb, "p_value", minus(4733069, num(1L), StatsDistributions.fCdf(v_fb, v_dfb, v_dfe)));
        v_rab = record("ss", v_ssab, "df", v_dfab, "ms", v_msab, "statistic", v_fab, "p_value", minus(4734074, num(1L), StatsDistributions.fCdf(v_fab, v_dfab, v_dfe)));
        v_re = record("ss", v_sse, "df", v_dfe, "ms", v_mse);
        return record("a", v_ra, "b", v_rb, "interaction", v_rab, "residual", v_re);
    }

    static Object anovaRepeated(Object v_data) {
        Object v_c = NOTHING;
        Object v_cm = NOTHING;
        Object v_d = NOTHING;
        Object v_df1 = NOTHING;
        Object v_df2 = NOTHING;
        Object v_fstat = NOTHING;
        Object v_grand = NOTHING;
        Object v_k = NOTHING;
        Object v_mscond = NOTHING;
        Object v_mserr = NOTHING;
        Object v_n = NOTHING;
        Object v_peta = NOTHING;
        Object v_s = NOTHING;
        Object v_sm = NOTHING;
        Object v_sscond = NOTHING;
        Object v_sserr = NOTHING;
        Object v_sssubj = NOTHING;
        Object v_sstot = NOTHING;
        v_n = len(4743013, v_data);
        if (truth(4744009, less(4744014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_k = len(4747013, get(4747021, v_data, num(0L)));
        if (truth(4748009, less(4748014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_grand = num(0L);
        v_s = num(0L);
        while (truth(4753009, less(4753017, v_s, v_n))) {
            if (truth(4754013, unequal(4754029, len(4754016, get(4754024, v_data, v_s)), v_k))) {
                return UNKNOWN;
            }
            v_c = num(0L);
            while (truth(4758013, less(4758021, v_c, v_k))) {
                v_grand = plus(4759031, v_grand, get(4759040, get(4759037, v_data, v_s), v_c));
                v_c = plus(4760023, v_c, num(1L));
            }
            v_s = plus(4762019, v_s, num(1L));
        }
        v_grand = divide(4764023, v_grand, times(4764028, v_n, v_k));
        v_sscond = num(0L);
        v_c = num(0L);
        while (truth(4768009, less(4768017, v_c, v_k))) {
            v_cm = num(0L);
            v_s = num(0L);
            while (truth(4771013, less(4771021, v_s, v_n))) {
                v_cm = plus(4772025, v_cm, get(4772034, get(4772031, v_data, v_s), v_c));
                v_s = plus(4773023, v_s, num(1L));
            }
            v_cm = divide(4775021, v_cm, v_n);
            v_sscond = plus(4776029, v_sscond, times(4776044, minus(4776035, v_cm, v_grand), minus(4776050, v_cm, v_grand)));
            v_c = plus(4777019, v_c, num(1L));
        }
        v_sscond = times(4779020, v_n, v_sscond);
        v_sssubj = num(0L);
        v_s = num(0L);
        while (truth(4783009, less(4783017, v_s, v_n))) {
            v_sm = num(0L);
            v_c = num(0L);
            while (truth(4786013, less(4786021, v_c, v_k))) {
                v_sm = plus(4787025, v_sm, get(4787034, get(4787031, v_data, v_s), v_c));
                v_c = plus(4788023, v_c, num(1L));
            }
            v_sm = divide(4790021, v_sm, v_k);
            v_sssubj = plus(4791029, v_sssubj, times(4791044, minus(4791035, v_sm, v_grand), minus(4791050, v_sm, v_grand)));
            v_s = plus(4792019, v_s, num(1L));
        }
        v_sssubj = times(4794020, v_k, v_sssubj);
        v_sstot = num(0L);
        v_s = num(0L);
        while (truth(4797009, less(4797017, v_s, v_n))) {
            v_c = num(0L);
            while (truth(4799013, less(4799021, v_c, v_k))) {
                v_d = minus(4800032, get(4800028, get(4800025, v_data, v_s), v_c), v_grand);
                v_sstot = plus(4801031, v_sstot, times(4801035, v_d, v_d));
                v_c = plus(4802023, v_c, num(1L));
            }
            v_s = plus(4804019, v_s, num(1L));
        }
        v_sserr = minus(4806032, minus(4806023, v_sstot, v_sscond), v_sssubj);
        v_df1 = minus(4807017, v_k, num(1L));
        v_df2 = times(4808023, minus(4808018, v_n, num(1L)), minus(4808028, v_k, num(1L)));
        if (truth(4809009, atMost(4809018, v_sserr, num(0L)))) {
            return UNKNOWN;
        }
        v_mscond = divide(4812025, v_sscond, v_df1);
        v_mserr = divide(4813023, v_sserr, v_df2);
        v_fstat = divide(4814024, v_mscond, v_mserr);
        v_peta = divide(4815023, v_sscond, plus(4815033, v_sscond, v_sserr));
        return record("statistic", v_fstat, "df1", v_df1, "df2", v_df2, "p_value", minus(4816067, num(1L), StatsDistributions.fCdf(v_fstat, v_df1, v_df2)), "partial_eta2", v_peta);
    }

    static Object friedman(Object v_data) {
        Object v_c = NOTHING;
        Object v_colsum = NOTHING;
        Object v_corr = NOTHING;
        Object v_df = NOTHING;
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_ranks = NOTHING;
        Object v_s = NOTHING;
        Object v_ssbn = NOTHING;
        Object v_stat = NOTHING;
        Object v_ties = NOTHING;
        v_n = len(4823013, v_data);
        if (truth(4824009, less(4824014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_k = len(4827013, get(4827021, v_data, num(0L)));
        if (truth(4828009, less(4828014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_colsum = array();
        v_c = num(0L);
        while (truth(4833009, less(4833017, v_c, v_k))) {
            v_colsum = append(4834013, v_colsum, num(0L));
            v_c = plus(4835019, v_c, num(1L));
        }
        v_ties = num(0L);
        v_s = num(0L);
        while (truth(4839009, less(4839017, v_s, v_n))) {
            if (truth(4840013, unequal(4840029, len(4840016, get(4840024, v_data, v_s)), v_k))) {
                return UNKNOWN;
            }
            v_ranks = StatsInference.helperRank(get(4843031, v_data, v_s));
            v_c = num(0L);
            while (truth(4845013, less(4845021, v_c, v_k))) {
                v_colsum = set(4846017, v_colsum, plus(4846039, get(4846035, v_colsum, v_c), get(4846046, v_ranks, v_c)), v_c);
                v_c = plus(4847023, v_c, num(1L));
            }
            v_ties = plus(4849025, v_ties, StatsInference.helperTieTerm(get(4849041, v_data, v_s)));
            v_s = plus(4850019, v_s, num(1L));
        }
        v_ssbn = num(0L);
        v_c = num(0L);
        while (truth(4854009, less(4854017, v_c, v_k))) {
            v_ssbn = plus(4855025, v_ssbn, times(4855037, get(4855033, v_colsum, v_c), get(4855045, v_colsum, v_c)));
            v_c = plus(4856019, v_c, num(1L));
        }
        v_corr = minus(4858018, num(1L), divide(4858025, v_ties, times(4858044, times(4858030, v_k, minus(4858039, times(4858035, v_k, v_k), num(1L))), v_n)));
        v_stat = divide(4859066, minus(4859047, times(4859040, divide(4859020, num(12L), times(4859029, times(4859025, v_k, v_n), plus(4859034, v_k, num(1L)))), v_ssbn), times(4859055, times(4859051, num(3L), v_n), plus(4859060, v_k, num(1L)))), v_corr);
        v_df = minus(4860016, v_k, num(1L));
        return record("statistic", v_stat, "df", v_df, "p_value", minus(4861054, num(1L), StatsDistributions.chi2Cdf(v_stat, v_df)));
    }

    static Object tukeyHsd(Object v_groups) {
        Object v_d = NOTHING;
        Object v_dfw = NOTHING;
        Object v_gm = NOTHING;
        Object v_hw = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_md = NOTHING;
        Object v_means = NOTHING;
        Object v_mse = NOTHING;
        Object v_ng = NOTHING;
        Object v_ns = NOTHING;
        Object v_ntot = NOTHING;
        Object v_out = NOTHING;
        Object v_padj = NOTHING;
        Object v_q = NOTHING;
        Object v_qcrit = NOTHING;
        Object v_rej = NOTHING;
        Object v_se = NOTHING;
        Object v_ssw = NOTHING;
        v_k = len(4869013, v_groups);
        if (truth(4870009, less(4870014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_means = array();
        v_ns = array();
        v_ntot = num(0L);
        v_i = num(0L);
        while (truth(4877009, less(4877017, v_i, v_k))) {
            v_ng = len(4878018, get(4878028, v_groups, v_i));
            if (truth(4879013, less(4879019, v_ng, num(2L)))) {
                return UNKNOWN;
            }
            v_means = append(4882013, v_means, mean(4882027, get(4882038, v_groups, v_i)));
            v_ns = append(4883013, v_ns, v_ng);
            v_ntot = plus(4884025, v_ntot, v_ng);
            v_i = plus(4885019, v_i, num(1L));
        }
        v_dfw = minus(4887020, v_ntot, v_k);
        if (truth(4888009, less(4888016, v_dfw, num(1L)))) {
            return UNKNOWN;
        }
        v_ssw = num(0L);
        v_i = num(0L);
        while (truth(4893009, less(4893017, v_i, v_k))) {
            v_gm = get(4894023, v_means, v_i);
            v_j = num(0L);
            while (truth(4896013, less(4896021, v_j, get(4896025, v_ns, v_i)))) {
                v_d = minus(4897034, get(4897030, get(4897027, v_groups, v_i), v_j), v_gm);
                v_ssw = plus(4898027, v_ssw, times(4898031, v_d, v_d));
                v_j = plus(4899023, v_j, num(1L));
            }
            v_i = plus(4901019, v_i, num(1L));
        }
        v_mse = divide(4903019, v_ssw, v_dfw);
        if (truth(4904009, atMost(4904016, v_mse, num(0L)))) {
            return UNKNOWN;
        }
        v_qcrit = StatsDesign.helperQtukey(number("0.95"), v_k, v_dfw);
        v_out = array();
        v_i = num(0L);
        while (truth(4910009, less(4910017, v_i, v_k))) {
            v_j = plus(4911019, v_i, num(1L));
            while (truth(4912013, less(4912021, v_j, v_k))) {
                v_md = minus(4913031, get(4913027, v_means, v_i), get(4913038, v_means, v_j));
                v_se = sqrt(4914022, times(4914035, divide(4914031, v_mse, num(2L)), plus(4914048, divide(4914040, num(1L), get(4914044, v_ns, v_i)), divide(4914052, num(1L), get(4914056, v_ns, v_j)))));
                v_q = divide(4915029, abs(4915021, v_md), v_se);
                v_padj = minus(4916026, num(1L), StatsDesign.helperPtukey(v_q, v_k, v_dfw));
                v_hw = times(4917028, v_qcrit, v_se);
                v_rej = false;
                if (truth(4919017, less(4919025, v_padj, number("0.05")))) {
                    v_rej = true;
                }
                v_out = append(4922017, v_out, record("group1", v_i, "group2", v_j, "mean_diff", v_md, "p_adj", v_padj, "ci_low", minus(4922092, v_md, v_hw), "ci_high", plus(4922110, v_md, v_hw), "reject", v_rej));
                v_j = plus(4923023, v_j, num(1L));
            }
            v_i = plus(4925019, v_i, num(1L));
        }
        return v_out;
    }

    static Object nctCdf(Object v_x, Object v_df, Object v_ncp) {
        Object v_a = NOTHING;
        Object v_albeta = NOTHING;
        Object v_b = NOTHING;
        Object v_errbd = NOTHING;
        Object v_geven = NOTHING;
        Object v_godd = NOTHING;
        Object v_it = NOTHING;
        Object v_lambda = NOTHING;
        Object v_p = NOTHING;
        Object v_q = NOTHING;
        Object v_rxb = NOTHING;
        Object v_s = NOTHING;
        Object v_tnc = NOTHING;
        Object v_xeven = NOTHING;
        Object v_xodd = NOTHING;
        Object v_xx = NOTHING;
        if (truth(4939009, atMost(4939015, v_df, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4942009, less(4942014, v_x, num(0L)))) {
            return minus(4943022, num(1L), StatsDesign.nctCdf(minus(4943034, num(0L), v_x), v_df, minus(4943045, num(0L), v_ncp)));
        }
        v_xx = divide(4945020, times(4945016, v_x, v_x), plus(4945029, times(4945025, v_x, v_x), v_df));
        if (truth(4946009, atMost(4946015, v_xx, num(0L)))) {
            return StatsDistributions.helperNormCdfStd(minus(4947036, num(0L), v_ncp));
        }
        v_lambda = times(4949022, v_ncp, v_ncp);
        v_p = times(4950017, number("0.5"), exp(4950019, times(4950028, number("-0.5"), v_lambda)));
        v_q = times(4951034, times(4951030, divide(4951016, num(2L), StatsDistributions.helperSqrt2pi()), v_p), v_ncp);
        v_s = minus(4952017, number("0.5"), v_p);
        v_a = number("0.5");
        v_b = times(4954017, number("0.5"), v_df);
        v_rxb = pow(4955015, minus(4955021, num(1L), v_xx), v_b);
        v_albeta = minus(4956040, plus(4956028, lgamma(4956018, v_a), lgamma(4956030, v_b)), lgamma(4956042, plus(4956051, v_a, v_b)));
        v_xodd = StatsDistributions.helperBetai(v_a, v_b, v_xx);
        v_godd = times(4958024, times(4958018, num(2L), v_rxb), exp(4958026, minus(4958042, times(4958032, v_a, log(4958034, v_xx)), v_albeta)));
        v_xeven = minus(4959019, num(1L), v_rxb);
        v_geven = times(4960024, times(4960019, v_b, v_xx), v_rxb);
        v_tnc = plus(4961024, times(4961017, v_p, v_xodd), times(4961028, v_q, v_xeven));
        v_it = num(1L);
        v_errbd = num(1L);
        while (truth(4964009, (switch (logic(4964026, atMost(4964018, v_it, num(1000L)))) { case 0 -> false; case 1 -> logicalValue(4964026, greater(4964036, v_errbd, pow(4964038, num(10L), num(-12L)))); default -> unknownLogical(4964026, greater(4964036, v_errbd, pow(4964038, num(10L), num(-12L))), false); }))) {
            v_a = plus(4965019, v_a, num(1L));
            v_xodd = minus(4966025, v_xodd, v_godd);
            v_xeven = minus(4967027, v_xeven, v_geven);
            v_godd = divide(4968044, times(4968030, times(4968025, v_godd, v_xx), minus(4968039, plus(4968035, v_a, v_b), num(1L))), v_a);
            v_geven = divide(4969048, times(4969032, times(4969027, v_geven, v_xx), minus(4969041, plus(4969037, v_a, v_b), number("0.5"))), plus(4969053, v_a, number("0.5")));
            v_p = divide(4970028, times(4970019, v_p, v_lambda), times(4970033, num(2L), v_it));
            v_q = divide(4971028, times(4971019, v_q, v_lambda), plus(4971038, times(4971033, num(2L), v_it), num(1L)));
            v_s = minus(4972019, v_s, v_p);
            v_tnc = plus(4973034, plus(4973023, v_tnc, times(4973027, v_p, v_xodd)), times(4973038, v_q, v_xeven));
            v_errbd = times(4974027, times(4974023, num(2L), v_s), minus(4974035, v_xodd, v_godd));
            v_it = plus(4975021, v_it, num(1L));
        }
        v_tnc = plus(4977019, v_tnc, StatsDistributions.helperNormCdfStd(minus(4977037, num(0L), v_ncp)));
        if (truth(4978009, less(4978016, v_tnc, num(0L)))) {
            return num(0L);
        }
        if (truth(4981009, greater(4981016, v_tnc, num(1L)))) {
            return num(1L);
        }
        return v_tnc;
    }

    static Object ncfCdf(Object v_x, Object v_df1, Object v_df2, Object v_ncp) {
        Object v_cum = NOTHING;
        Object v_half = NOTHING;
        Object v_ib = NOTHING;
        Object v_j = NOTHING;
        Object v_s = NOTHING;
        Object v_w = NOTHING;
        Object v_xx = NOTHING;
        if (truth(4990009, atMost(4990016, v_df1, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4993009, atMost(4993016, v_df2, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(4996009, atMost(4996014, v_x, num(0L)))) {
            return num(0L);
        }
        v_xx = divide(4999022, times(4999018, v_df1, v_x), plus(4999033, times(4999029, v_df1, v_x), v_df2));
        v_half = divide(5000020, v_ncp, num(2L));
        v_w = exp(5001013, minus(5001019, num(0L), v_half));
        v_cum = num(0L);
        v_s = num(0L);
        v_j = num(0L);
        while (truth(5005009, atMost(5005017, v_j, num(2000L)))) {
            v_ib = StatsDistributions.helperBetai(plus(5006033, divide(5006029, v_df1, num(2L)), v_j), divide(5006042, v_df2, num(2L)), v_xx);
            v_s = plus(5007019, v_s, times(5007023, v_w, v_ib));
            v_cum = plus(5008023, v_cum, v_w);
            if (truth(5009013, (switch (logic(5009025, greater(5009018, v_j, v_half))) { case 0 -> false; case 1 -> logicalValue(5009025, less(5009037, minus(5009031, num(1L), v_cum), pow(5009039, num(10L), num(-12L)))); default -> unknownLogical(5009025, less(5009037, minus(5009031, num(1L), v_cum), pow(5009039, num(10L), num(-12L))), false); }))) {
                break;
            }
            v_w = divide(5012026, times(5012019, v_w, v_half), plus(5012031, v_j, num(1L)));
            v_j = plus(5013019, v_j, num(1L));
        }
        return v_s;
    }

    static Object powerTtest(Object v_effect_size, Object v_n, Object v_alpha, Object v_sided) {
        Object v_crit = NOTHING;
        Object v_df = NOTHING;
        Object v_nc = NOTHING;
        if (truth(5021009, less(5021014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_df = minus(5024020, times(5024016, num(2L), v_n), num(2L));
        v_nc = times(5025026, v_effect_size, sqrt(5025028, divide(5025035, v_n, num(2L))));
        if (truth(5026009, equal(5026018, v_sided, num(2L)))) {
            v_crit = StatsDistributions.tQuantile(minus(5027033, num(1L), divide(5027041, v_alpha, num(2L))), v_df);
            return plus(5028046, minus(5028022, num(1L), StatsDesign.nctCdf(v_crit, v_df, v_nc)), StatsDesign.nctCdf(minus(5028058, num(0L), v_crit), v_df, v_nc));
        }
        v_crit = StatsDistributions.tQuantile(minus(5030029, num(1L), v_alpha), v_df);
        return minus(5031018, num(1L), StatsDesign.nctCdf(v_crit, v_df, v_nc));
    }

    static Object powerTtestPaired(Object v_effect_size, Object v_n, Object v_alpha, Object v_sided) {
        Object v_crit = NOTHING;
        Object v_df = NOTHING;
        Object v_nc = NOTHING;
        if (truth(5037009, less(5037014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_df = minus(5040016, v_n, num(1L));
        v_nc = times(5041026, v_effect_size, sqrt(5041028, v_n));
        if (truth(5042009, equal(5042018, v_sided, num(2L)))) {
            v_crit = StatsDistributions.tQuantile(minus(5043033, num(1L), divide(5043041, v_alpha, num(2L))), v_df);
            return plus(5044046, minus(5044022, num(1L), StatsDesign.nctCdf(v_crit, v_df, v_nc)), StatsDesign.nctCdf(minus(5044058, num(0L), v_crit), v_df, v_nc));
        }
        v_crit = StatsDistributions.tQuantile(minus(5046029, num(1L), v_alpha), v_df);
        return minus(5047018, num(1L), StatsDesign.nctCdf(v_crit, v_df, v_nc));
    }

    static Object powerAnova(Object v_k, Object v_n, Object v_effect_size, Object v_alpha) {
        Object v_crit = NOTHING;
        Object v_df1 = NOTHING;
        Object v_df2 = NOTHING;
        Object v_nc = NOTHING;
        Object v_nt = NOTHING;
        if (truth(5054009, less(5054014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        if (truth(5057009, less(5057014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_nt = times(5060016, v_k, v_n);
        v_df1 = minus(5061017, v_k, num(1L));
        v_df2 = minus(5062018, v_nt, v_k);
        v_nc = times(5063040, times(5063026, v_effect_size, v_effect_size), v_nt);
        v_crit = StatsDistributions.fQuantile(minus(5064029, num(1L), v_alpha), v_df1, v_df2);
        return minus(5065018, num(1L), StatsDesign.ncfCdf(v_crit, v_df1, v_df2, v_nc));
    }

    static Object sampleSizeTtest(Object v_effect_size, Object v_power, Object v_alpha, Object v_sided) {
        Object v_n = NOTHING;
        if (truth(5071009, atMost(5071024, v_effect_size, num(0L)))) {
            return UNKNOWN;
        }
        v_n = num(2L);
        while (truth(5075009, atMost(5075017, v_n, num(100000L)))) {
            if (truth(5076013, atLeast(5076058, StatsDesign.powerTtest(v_effect_size, v_n, v_alpha, v_sided), v_power))) {
                return v_n;
            }
            v_n = plus(5079019, v_n, num(1L));
        }
        return UNKNOWN;
    }

    static Object cronbachAlpha(Object v_data) {
        Object v_alpha = NOTHING;
        Object v_col = NOTHING;
        Object v_i = NOTHING;
        Object v_itemvar = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        Object v_totals = NOTHING;
        Object v_tv = NOTHING;
        v_n = len(5094013, v_data);
        if (truth(5095009, less(5095014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_k = len(5098013, get(5098021, v_data, num(0L)));
        if (truth(5099009, less(5099014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_itemvar = num(0L);
        v_j = num(0L);
        while (truth(5104009, less(5104017, v_j, v_k))) {
            v_col = array();
            v_i = num(0L);
            while (truth(5107013, less(5107021, v_i, v_n))) {
                v_col = append(5108017, v_col, get(5108036, get(5108033, v_data, v_i), v_j));
                v_i = plus(5109023, v_i, num(1L));
            }
            v_itemvar = plus(5111031, v_itemvar, variance(5111033, v_col));
            v_j = plus(5112019, v_j, num(1L));
        }
        v_totals = array();
        v_i = num(0L);
        while (truth(5116009, less(5116017, v_i, v_n))) {
            v_s = num(0L);
            v_j = num(0L);
            while (truth(5119013, less(5119021, v_j, v_k))) {
                v_s = plus(5120023, v_s, get(5120032, get(5120029, v_data, v_i), v_j));
                v_j = plus(5121023, v_j, num(1L));
            }
            v_totals = append(5123013, v_totals, v_s);
            v_i = plus(5124019, v_i, num(1L));
        }
        v_tv = variance(5126014, v_totals);
        if (truth(5127009, atMost(5127015, v_tv, num(0L)))) {
            return UNKNOWN;
        }
        v_alpha = times(5130031, divide(5130020, v_k, minus(5130025, v_k, num(1L))), minus(5130036, num(1L), divide(5130046, v_itemvar, v_tv)));
        return record("alpha", v_alpha, "n_items", v_k, "n_subjects", v_n);
    }

    static Object cohensKappa(Object v_r1, Object v_r2) {
        Object v_agree = NOTHING;
        Object v_c = NOTHING;
        Object v_c1 = NOTHING;
        Object v_c2 = NOTHING;
        Object v_cat = NOTHING;
        Object v_cats = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_pe = NOTHING;
        Object v_po = NOTHING;
        v_n = len(5137013, v_r1);
        if (truth(5138009, less(5138014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(5141009, unequal(5141020, len(5141012, v_r2), v_n))) {
            return UNKNOWN;
        }
        v_cats = array();
        v_i = num(0L);
        while (truth(5146009, less(5146017, v_i, v_n))) {
            if (truth(5147013, not(5147016, contains(5147020, v_cats, get(5147037, v_r1, v_i))))) {
                v_cats = append(5148017, v_cats, get(5148032, v_r1, v_i));
            }
            if (truth(5150013, not(5150016, contains(5150020, v_cats, get(5150037, v_r2, v_i))))) {
                v_cats = append(5151017, v_cats, get(5151032, v_r2, v_i));
            }
            v_i = plus(5153019, v_i, num(1L));
        }
        v_agree = num(0L);
        v_i = num(0L);
        while (truth(5157009, less(5157017, v_i, v_n))) {
            if (truth(5158013, equal(5158022, get(5158018, v_r1, v_i), get(5158026, v_r2, v_i)))) {
                v_agree = plus(5159031, v_agree, num(1L));
            }
            v_i = plus(5161019, v_i, num(1L));
        }
        v_po = divide(5163020, v_agree, v_n);
        v_pe = num(0L);
        v_c = num(0L);
        while (truth(5166009, less(5166017, v_c, len(5166019, v_cats)))) {
            v_cat = get(5167023, v_cats, v_c);
            v_c1 = num(0L);
            v_c2 = num(0L);
            v_i = num(0L);
            while (truth(5171013, less(5171021, v_i, v_n))) {
                if (truth(5172017, equal(5172026, get(5172022, v_r1, v_i), v_cat))) {
                    v_c1 = plus(5173029, v_c1, num(1L));
                }
                if (truth(5175017, equal(5175026, get(5175022, v_r2, v_i), v_cat))) {
                    v_c2 = plus(5176029, v_c2, num(1L));
                }
                v_i = plus(5178023, v_i, num(1L));
            }
            v_pe = plus(5180021, v_pe, times(5180032, divide(5180027, v_c1, v_n), divide(5180038, v_c2, v_n)));
            v_c = plus(5181019, v_c, num(1L));
        }
        if (truth(5183009, atLeast(5183015, v_pe, num(1L)))) {
            return UNKNOWN;
        }
        return record("kappa", divide(5186035, minus(5186029, v_po, v_pe), minus(5186040, num(1L), v_pe)), "po", v_po, "pe", v_pe);
    }

    static Object icc(Object v_data) {
        Object v_cm = NOTHING;
        Object v_d = NOTHING;
        Object v_grand = NOTHING;
        Object v_i = NOTHING;
        Object v_icc1 = NOTHING;
        Object v_icc1k = NOTHING;
        Object v_icc2 = NOTHING;
        Object v_icc2k = NOTHING;
        Object v_icc3 = NOTHING;
        Object v_icc3k = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_msc = NOTHING;
        Object v_mse = NOTHING;
        Object v_msr = NOTHING;
        Object v_msw = NOTHING;
        Object v_n = NOTHING;
        Object v_rm = NOTHING;
        Object v_ssc = NOTHING;
        Object v_sse = NOTHING;
        Object v_ssr = NOTHING;
        Object v_sst = NOTHING;
        v_n = len(5195013, v_data);
        if (truth(5196009, less(5196014, v_n, num(2L)))) {
            return UNKNOWN;
        }
        v_k = len(5199013, get(5199021, v_data, num(0L)));
        if (truth(5200009, less(5200014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_grand = num(0L);
        v_i = num(0L);
        while (truth(5205009, less(5205017, v_i, v_n))) {
            v_j = num(0L);
            while (truth(5207013, less(5207021, v_j, v_k))) {
                v_grand = plus(5208031, v_grand, get(5208040, get(5208037, v_data, v_i), v_j));
                v_j = plus(5209023, v_j, num(1L));
            }
            v_i = plus(5211019, v_i, num(1L));
        }
        v_grand = divide(5213023, v_grand, times(5213028, v_n, v_k));
        v_ssr = num(0L);
        v_i = num(0L);
        while (truth(5216009, less(5216017, v_i, v_n))) {
            v_rm = num(0L);
            v_j = num(0L);
            while (truth(5219013, less(5219021, v_j, v_k))) {
                v_rm = plus(5220025, v_rm, get(5220034, get(5220031, v_data, v_i), v_j));
                v_j = plus(5221023, v_j, num(1L));
            }
            v_rm = divide(5223021, v_rm, v_k);
            v_d = minus(5224020, v_rm, v_grand);
            v_ssr = plus(5225023, v_ssr, times(5225027, v_d, v_d));
            v_i = plus(5226019, v_i, num(1L));
        }
        v_ssr = times(5228017, v_k, v_ssr);
        v_ssc = num(0L);
        v_j = num(0L);
        while (truth(5231009, less(5231017, v_j, v_k))) {
            v_cm = num(0L);
            v_i = num(0L);
            while (truth(5234013, less(5234021, v_i, v_n))) {
                v_cm = plus(5235025, v_cm, get(5235034, get(5235031, v_data, v_i), v_j));
                v_i = plus(5236023, v_i, num(1L));
            }
            v_cm = divide(5238021, v_cm, v_n);
            v_d = minus(5239020, v_cm, v_grand);
            v_ssc = plus(5240023, v_ssc, times(5240027, v_d, v_d));
            v_j = plus(5241019, v_j, num(1L));
        }
        v_ssc = times(5243017, v_n, v_ssc);
        v_sst = num(0L);
        v_i = num(0L);
        while (truth(5246009, less(5246017, v_i, v_n))) {
            v_j = num(0L);
            while (truth(5248013, less(5248021, v_j, v_k))) {
                v_d = minus(5249032, get(5249028, get(5249025, v_data, v_i), v_j), v_grand);
                v_sst = plus(5250027, v_sst, times(5250031, v_d, v_d));
                v_j = plus(5251023, v_j, num(1L));
            }
            v_i = plus(5253019, v_i, num(1L));
        }
        v_sse = minus(5255025, minus(5255019, v_sst, v_ssr), v_ssc);
        v_msr = divide(5256019, v_ssr, minus(5256024, v_n, num(1L)));
        v_msc = divide(5257019, v_ssc, minus(5257024, v_k, num(1L)));
        v_mse = divide(5258019, v_sse, times(5258030, minus(5258025, v_n, num(1L)), minus(5258035, v_k, num(1L))));
        v_msw = divide(5259027, plus(5259020, v_ssc, v_sse), times(5259032, v_n, minus(5259037, v_k, num(1L))));
        v_icc1 = divide(5260028, minus(5260021, v_msr, v_msw), plus(5260035, v_msr, times(5260045, minus(5260040, v_k, num(1L)), v_msw)));
        v_icc2 = divide(5261028, minus(5261021, v_msr, v_mse), plus(5261051, plus(5261035, v_msr, times(5261045, minus(5261040, v_k, num(1L)), v_mse)), divide(5261069, times(5261055, v_k, minus(5261062, v_msc, v_mse)), v_n)));
        v_icc3 = divide(5262028, minus(5262021, v_msr, v_mse), plus(5262035, v_msr, times(5262045, minus(5262040, v_k, num(1L)), v_mse)));
        v_icc1k = divide(5263029, minus(5263022, v_msr, v_msw), v_msr);
        v_icc2k = divide(5264029, minus(5264022, v_msr, v_mse), plus(5264036, v_msr, divide(5264050, minus(5264043, v_msc, v_mse), v_n)));
        v_icc3k = divide(5265029, minus(5265022, v_msr, v_mse), v_msr);
        return record("icc1", v_icc1, "icc2", v_icc2, "icc3", v_icc3, "icc1k", v_icc1k, "icc2k", v_icc2k, "icc3k", v_icc3k);
    }

    static Object helperIndexIn(Object v_lst, Object v_v) {
        Object v_i = NOTHING;
        v_i = num(0L);
        while (truth(5272009, less(5272017, v_i, len(5272019, v_lst)))) {
            if (truth(5273013, equal(5273023, get(5273019, v_lst, v_i), v_v))) {
                return v_i;
            }
            v_i = plus(5276019, v_i, num(1L));
        }
        return num(-1L);
    }

    static Object helperKrippDelta2(Object v_vals, Object v_nc, Object v_a, Object v_b, Object v_level) {
        Object v_d = NOTHING;
        Object v_g = NOTHING;
        Object v_hi = NOTHING;
        Object v_lo = NOTHING;
        Object v_s = NOTHING;
        if (truth(5285009, equal(5285018, v_level, "nominal"))) {
            if (truth(5286013, equal(5286018, v_a, v_b))) {
                return num(0L);
            }
            return num(1L);
        }
        if (truth(5291009, equal(5291018, v_level, "interval"))) {
            v_d = minus(5292025, get(5292021, v_vals, v_a), get(5292031, v_vals, v_b));
            return times(5293022, v_d, v_d);
        }
        if (truth(5295009, equal(5295018, v_level, "ordinal"))) {
            v_lo = v_a;
            v_hi = v_b;
            if (truth(5298013, less(5298018, v_b, v_a))) {
                v_lo = v_b;
                v_hi = v_a;
            }
            v_s = num(0L);
            v_g = v_lo;
            while (truth(5304013, atMost(5304021, v_g, v_hi))) {
                v_s = plus(5305023, v_s, get(5305027, v_nc, v_g));
                v_g = plus(5306023, v_g, num(1L));
            }
            v_s = minus(5308019, v_s, divide(5308037, plus(5308028, get(5308024, v_nc, v_a), get(5308032, v_nc, v_b)), num(2L)));
            return times(5309022, v_s, v_s);
        }
        return UNKNOWN;
    }

    static Object krippendorffAlpha(Object v_data, Object v_level) {
        Object v_a = NOTHING;
        Object v_ai = NOTHING;
        Object v_b = NOTHING;
        Object v_bj = NOTHING;
        Object v_c = NOTHING;
        Object v_d2 = NOTHING;
        Object v_dexp = NOTHING;
        Object v_dobs = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_mu = NOTHING;
        Object v_nc = NOTHING;
        Object v_nobs = NOTHING;
        Object v_ntot = NOTHING;
        Object v_nunits = NOTHING;
        Object v_o = NOTHING;
        Object v_present = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_s = NOTHING;
        Object v_v = NOTHING;
        Object v_vals = NOTHING;
        Object v_vv = NOTHING;
        v_nobs = len(5319016, v_data);
        if (truth(5320009, less(5320017, v_nobs, num(1L)))) {
            return UNKNOWN;
        }
        v_nunits = len(5323018, get(5323026, v_data, num(0L)));
        if (truth(5324009, less(5324019, v_nunits, num(1L)))) {
            return UNKNOWN;
        }
        v_vals = array();
        v_r = num(0L);
        while (truth(5329009, less(5329017, v_r, v_nobs))) {
            v_c = num(0L);
            while (truth(5331013, less(5331021, v_c, v_nunits))) {
                v_v = get(5332028, get(5332025, v_data, v_r), v_c);
                if (truth(5333017, not(5333020, isUnknown(5333024, v_v)))) {
                    if (truth(5334021, not(5334024, contains(5334028, v_vals, v_v)))) {
                        v_vals = append(5335025, v_vals, v_v);
                    }
                }
                v_c = plus(5338023, v_c, num(1L));
            }
            v_r = plus(5340019, v_r, num(1L));
        }
        v_vals = sort(5342016, v_vals);
        v_vv = len(5343014, v_vals);
        if (truth(5344009, less(5344015, v_vv, num(2L)))) {
            return UNKNOWN;
        }
        v_o = array();
        v_a = num(0L);
        while (truth(5349009, less(5349017, v_a, v_vv))) {
            v_row = array();
            v_b = num(0L);
            while (truth(5352013, less(5352021, v_b, v_vv))) {
                v_row = append(5353017, v_row, num(0L));
                v_b = plus(5354023, v_b, num(1L));
            }
            v_o = append(5356013, v_o, v_row);
            v_a = plus(5357019, v_a, num(1L));
        }
        v_c = num(0L);
        while (truth(5360009, less(5360017, v_c, v_nunits))) {
            v_present = array();
            v_r = num(0L);
            while (truth(5363013, less(5363021, v_r, v_nobs))) {
                v_v = get(5364028, get(5364025, v_data, v_r), v_c);
                if (truth(5365017, not(5365020, isUnknown(5365024, v_v)))) {
                    v_present = append(5366021, v_present, v_v);
                }
                v_r = plus(5368023, v_r, num(1L));
            }
            v_mu = len(5370018, v_present);
            if (truth(5371013, atLeast(5371019, v_mu, num(2L)))) {
                v_i = num(0L);
                while (truth(5373017, less(5373025, v_i, v_mu))) {
                    v_j = num(0L);
                    while (truth(5375021, less(5375029, v_j, v_mu))) {
                        if (truth(5376025, unequal(5376030, v_i, v_j))) {
                            v_ai = StatsDesign.helperIndexIn(v_vals, get(5377057, v_present, v_i));
                            v_bj = StatsDesign.helperIndexIn(v_vals, get(5378057, v_present, v_j));
                            v_o = set(5379029, v_o, plus(5379051, get(5379046, get(5379042, v_o, v_ai), v_bj), divide(5379055, num(1L), minus(5379061, v_mu, num(1L)))), v_ai, v_bj);
                        }
                        v_j = plus(5381031, v_j, num(1L));
                    }
                    v_i = plus(5383027, v_i, num(1L));
                }
            }
            v_c = plus(5386019, v_c, num(1L));
        }
        v_nc = array();
        v_a = num(0L);
        while (truth(5390009, less(5390017, v_a, v_vv))) {
            v_s = num(0L);
            v_b = num(0L);
            while (truth(5393013, less(5393021, v_b, v_vv))) {
                v_s = plus(5394023, v_s, get(5394029, get(5394026, v_o, v_a), v_b));
                v_b = plus(5395023, v_b, num(1L));
            }
            v_nc = append(5397013, v_nc, v_s);
            v_a = plus(5398019, v_a, num(1L));
        }
        v_ntot = sum(5400016, v_nc);
        if (truth(5401009, atMost(5401017, v_ntot, num(1L)))) {
            return UNKNOWN;
        }
        v_dobs = num(0L);
        v_dexp = num(0L);
        v_a = num(0L);
        while (truth(5407009, less(5407017, v_a, v_vv))) {
            v_b = num(0L);
            while (truth(5409013, less(5409021, v_b, v_vv))) {
                v_d2 = StatsDesign.helperKrippDelta2(v_vals, v_nc, v_a, v_b, v_level);
                v_dobs = plus(5411029, v_dobs, times(5411039, get(5411035, get(5411032, v_o, v_a), v_b), v_d2));
                v_dexp = plus(5412029, v_dexp, times(5412045, times(5412037, get(5412033, v_nc, v_a), get(5412041, v_nc, v_b)), v_d2));
                v_b = plus(5413023, v_b, num(1L));
            }
            v_a = plus(5415019, v_a, num(1L));
        }
        v_dexp = divide(5417021, v_dexp, minus(5417029, v_ntot, num(1L)));
        if (truth(5418009, atMost(5418017, v_dexp, num(0L)))) {
            return UNKNOWN;
        }
        return record("alpha", minus(5421027, num(1L), divide(5421034, v_dobs, v_dexp)));
    }

    static Object propTest1(Object v_x, Object v_n, Object v_p0) {
        Object v_phat = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_z = NOTHING;
        Object v_zc = NOTHING;
        if (truth(5435009, less(5435014, v_n, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(5438009, atMost(5438015, v_p0, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(5441009, atLeast(5441015, v_p0, num(1L)))) {
            return UNKNOWN;
        }
        v_phat = divide(5444018, v_x, v_n);
        v_z = divide(5445025, minus(5445019, v_phat, v_p0), sqrt(5445027, divide(5445046, times(5445035, v_p0, minus(5445040, num(1L), v_p0)), v_n)));
        v_pv = times(5446016, num(2L), minus(5446021, num(1L), StatsDistributions.helperNormCdfStd(abs(5446037, v_z))));
        v_zc = StatsDistributions.helperInvNormStd(number("0.975"));
        v_se = sqrt(5448014, divide(5448037, times(5448024, v_phat, minus(5448029, num(1L), v_phat)), v_n));
        return record("z", v_z, "p_value", v_pv, "phat", v_phat, "ci_low", minus(5449062, v_phat, times(5449067, v_zc, v_se)), "ci_high", plus(5449087, v_phat, times(5449092, v_zc, v_se)));
    }

    static Object propTest2(Object v_s1, Object v_n1, Object v_s2, Object v_n2) {
        Object v_denom = NOTHING;
        Object v_diff = NOTHING;
        Object v_p1 = NOTHING;
        Object v_p2 = NOTHING;
        Object v_pp = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_z = NOTHING;
        Object v_zc = NOTHING;
        if (truth(5456009, less(5456015, v_n1, num(1L)))) {
            return UNKNOWN;
        }
        if (truth(5459009, less(5459015, v_n2, num(1L)))) {
            return UNKNOWN;
        }
        v_p1 = divide(5462017, v_s1, v_n1);
        v_p2 = divide(5463017, v_s2, v_n2);
        v_diff = minus(5464019, v_p1, v_p2);
        v_pp = divide(5465024, plus(5465018, v_s1, v_s2), plus(5465030, v_n1, v_n2));
        v_denom = times(5466031, times(5466020, v_pp, minus(5466025, num(1L), v_pp)), plus(5466041, divide(5466036, num(1L), v_n1), divide(5466045, num(1L), v_n2)));
        if (truth(5467009, atMost(5467018, v_denom, num(0L)))) {
            return UNKNOWN;
        }
        v_z = divide(5470018, v_diff, sqrt(5470020, v_denom));
        v_pv = times(5471016, num(2L), minus(5471021, num(1L), StatsDistributions.helperNormCdfStd(abs(5471037, v_z))));
        v_zc = StatsDistributions.helperInvNormStd(number("0.975"));
        v_se = sqrt(5473014, plus(5473038, divide(5473033, times(5473022, v_p1, minus(5473027, num(1L), v_p1)), v_n1), divide(5473054, times(5473043, v_p2, minus(5473048, num(1L), v_p2)), v_n2)));
        return record("z", v_z, "p_value", v_pv, "diff", v_diff, "ci_low", minus(5474062, v_diff, times(5474067, v_zc, v_se)), "ci_high", plus(5474087, v_diff, times(5474092, v_zc, v_se)));
    }

    static Object abTest(Object v_control, Object v_variant) {
        Object v_pc = NOTHING;
        Object v_pv = NOTHING;
        Object v_r = NOTHING;
        Object v_sig = NOTHING;
        v_r = StatsDesign.propTest2(get(5482032, v_variant, "successes"), get(5482051, v_variant, "n"), get(5482062, v_control, "successes"), get(5482081, v_control, "n"));
        if (truth(5483009, isUnknown(5483012, v_r))) {
            return UNKNOWN;
        }
        v_pc = divide(5486032, get(5486021, v_control, "successes"), get(5486041, v_control, "n"));
        if (truth(5487009, atMost(5487015, v_pc, num(0L)))) {
            return UNKNOWN;
        }
        v_pv = divide(5490032, get(5490021, v_variant, "successes"), get(5490041, v_variant, "n"));
        v_sig = false;
        if (truth(5492009, less(5492022, get(5492013, v_r, "p_value"), number("0.05")))) {
            v_sig = true;
        }
        return record("lift", divide(5495034, minus(5495028, v_pv, v_pc), v_pc), "diff", get(5495047, v_r, "diff"), "p_value", get(5495064, v_r, "p_value"), "ci_low", get(5495083, v_r, "ci_low"), "ci_high", get(5495102, v_r, "ci_high"), "significant", v_sig);
    }

}
