package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbFunction;

import static org.gbasic.migration.runtime.GbPrint.Missing.*;
import static org.gbasic.migration.runtime.GbValues.*;
import static org.gbasic.migration.stdlib.StatsSemantics.*;

// Generated from stdlib/stats.bas by tools/migrate_stats.py.
final class StatsRegression {
    private StatsRegression() {}

    static final GbFunction FN__mnl_negll = new GbFunction(new GbFunction.Name("_mnl_negll", "stats"),
            2, invocation -> helperMnlNegll(invocation.argument(0), invocation.argument(1)));
    static final GbFunction FN__ord_negll = new GbFunction(new GbFunction.Name("_ord_negll", "stats"),
            2, invocation -> helperOrdNegll(invocation.argument(0), invocation.argument(1)));
    static final GbFunction FN__nb_negll = new GbFunction(new GbFunction.Name("_nb_negll", "stats"),
            2, invocation -> helperNbNegll(invocation.argument(0), invocation.argument(1)));
    static Object helperWlsStep(Object v_bigx, Object v_w, Object v_z) {
        Object v_beta = NOTHING;
        Object v_c = NOTHING;
        Object v_i = NOTHING;
        Object v_inv = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_row = NOTHING;
        Object v_wx = NOTHING;
        Object v_wz = NOTHING;
        Object v_xt = NOTHING;
        v_n = len(1409013, v_bigx);
        v_wx = array();
        v_wz = array();
        v_i = num(0L);
        while (truth(1413009, less(1413017, v_i, v_n))) {
            v_row = array();
            v_p = len(1415017, get(1415025, v_bigx, v_i));
            v_c = num(0L);
            while (truth(1417013, less(1417021, v_c, v_p))) {
                v_row = append(1418017, v_row, times(1418034, get(1418030, v_w, v_i), get(1418043, get(1418040, v_bigx, v_i), v_c)));
                v_c = plus(1419023, v_c, num(1L));
            }
            v_wx = append(1421013, v_wx, v_row);
            v_wz = append(1422013, v_wz, times(1422029, get(1422025, v_w, v_i), get(1422032, v_z, v_i)));
            v_i = plus(1423019, v_i, num(1L));
        }
        v_xt = matrixMatTranspose(1425014, v_bigx);
        v_inv = matrixMatInverse(1426015, matrixMatMul(1426034, v_xt, v_wx));
        if (truth(1427009, isUnknown(1427012, v_inv))) {
            return UNKNOWN;
        }
        v_beta = matrixMatVec(1430016, v_inv, matrixMatVec(1430036, v_xt, v_wz));
        return record("beta", v_beta, "cov", v_inv);
    }

    static Object helperDesign(Object v_cols, Object v_n) {
        Object v_bigx = NOTHING;
        Object v_c = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_row = NOTHING;
        v_k = len(1437013, v_cols);
        v_bigx = array();
        v_i = num(0L);
        while (truth(1440009, less(1440017, v_i, v_n))) {
            v_row = array();
            v_row = append(1442013, v_row, num(1L));
            v_c = num(0L);
            while (truth(1444013, less(1444021, v_c, v_k))) {
                v_row = append(1445017, v_row, get(1445036, get(1445033, v_cols, v_c), v_i));
                v_c = plus(1446023, v_c, num(1L));
            }
            v_bigx = append(1448013, v_bigx, v_row);
            v_i = plus(1449019, v_i, num(1L));
        }
        return v_bigx;
    }

    static Object helperNormCols(Object v_xs, Object v_n) {
        Object v_c = NOTHING;
        Object v_cols = NOTHING;
        Object v_k = NOTHING;
        v_cols = v_xs;
        if (truth(1458009, greater(1458020, len(1458012, v_xs), num(0L)))) {
            if (truth(1459013, not(1459016, isArray(1459020, get(1459031, v_xs, num(0L)))))) {
                v_cols = array(v_xs);
            }
        }
        v_k = len(1463013, v_cols);
        v_c = num(0L);
        while (truth(1465009, less(1465017, v_c, v_k))) {
            if (truth(1466013, unequal(1466029, len(1466016, get(1466024, v_cols, v_c)), v_n))) {
                return UNKNOWN;
            }
            v_c = plus(1469019, v_c, num(1L));
        }
        return v_cols;
    }

    static Object logisticRegression(Object v_y, Object v_xs) {
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_converged = NOTHING;
        Object v_cov = NOTHING;
        Object v_d = NOTHING;
        Object v_delta = NOTHING;
        Object v_eta = NOTHING;
        Object v_fit = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_iter = NOTHING;
        Object v_j = NOTHING;
        Object v_loglik = NOTHING;
        Object v_mc = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_nb = NOTHING;
        Object v_p = NOTHING;
        Object v_w = NOTHING;
        Object v_wi = NOTHING;
        Object v_zw = NOTHING;
        v_n = len(1480013, v_y);
        if (truth(1481009, equal(1481014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(1485009, isUnknown(1485012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(1488023, len(1488013, v_cols), num(1L));
        if (truth(1489009, atMost(1489014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_beta = array();
        v_j = num(0L);
        while (truth(1495009, less(1495017, v_j, v_p))) {
            v_beta = append(1496013, v_beta, num(0L));
            v_j = plus(1497019, v_j, num(1L));
        }
        v_converged = false;
        v_cov = UNKNOWN;
        v_iter = num(0L);
        while (truth(1502009, less(1502020, v_iter, num(100L)))) {
            v_w = array();
            v_zw = array();
            v_i = num(0L);
            while (truth(1506013, less(1506021, v_i, v_n))) {
                v_eta = num(0L);
                v_j = num(0L);
                while (truth(1509017, less(1509025, v_j, v_p))) {
                    v_eta = plus(1510031, v_eta, times(1510044, get(1510040, get(1510037, v_bigx, v_i), v_j), get(1510050, v_beta, v_j)));
                    v_j = plus(1511027, v_j, num(1L));
                }
                v_mu = divide(1513024, num(1L), plus(1513029, num(1L), exp(1513031, minus(1513037, num(0L), v_eta))));
                v_wi = times(1514025, v_mu, minus(1514030, num(1L), v_mu));
                if (truth(1515017, less(1515023, v_wi, number("0.0000000001")))) {
                    v_wi = number("0.0000000001");
                }
                v_w = append(1518017, v_w, v_wi);
                v_zw = append(1519017, v_zw, plus(1519032, v_eta, divide(1519046, minus(1519040, get(1519036, v_y, v_i), v_mu), v_wi)));
                v_i = plus(1520023, v_i, num(1L));
            }
            v_fit = StatsRegression.helperWlsStep(v_bigx, v_w, v_zw);
            if (truth(1523013, isUnknown(1523016, v_fit))) {
                return UNKNOWN;
            }
            v_nb = get(1526021, v_fit, "beta");
            v_cov = get(1527022, v_fit, "cov");
            v_delta = num(0L);
            v_j = num(0L);
            while (truth(1530013, less(1530021, v_j, v_p))) {
                v_d = abs(1531021, minus(1531031, get(1531027, v_nb, v_j), get(1531037, v_beta, v_j)));
                if (truth(1532017, greater(1532022, v_d, v_delta))) {
                    v_delta = v_d;
                }
                v_j = plus(1535023, v_j, num(1L));
            }
            v_beta = v_nb;
            v_iter = plus(1538025, v_iter, num(1L));
            if (truth(1539013, less(1539022, v_delta, number("0.0000000001")))) {
                v_converged = true;
                break;
            }
        }
        v_fitted = array();
        v_loglik = num(0L);
        v_i = num(0L);
        while (truth(1547009, less(1547017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(1550013, less(1550021, v_j, v_p))) {
                v_eta = plus(1551027, v_eta, times(1551040, get(1551036, get(1551033, v_bigx, v_i), v_j), get(1551046, v_beta, v_j)));
                v_j = plus(1552023, v_j, num(1L));
            }
            v_mu = divide(1554020, num(1L), plus(1554025, num(1L), exp(1554027, minus(1554033, num(0L), v_eta))));
            v_fitted = append(1555013, v_fitted, v_mu);
            v_mc = v_mu;
            if (truth(1557013, less(1557019, v_mc, number("0.0000000001")))) {
                v_mc = number("0.0000000001");
            }
            if (truth(1560013, greater(1560019, v_mc, number("0.9999999999")))) {
                v_mc = number("0.9999999999");
            }
            v_loglik = plus(1563046, plus(1563029, v_loglik, times(1563036, get(1563032, v_y, v_i), log(1563038, v_mc))), times(1563059, minus(1563051, num(1L), get(1563054, v_y, v_i)), log(1563061, minus(1563067, num(1L), v_mc))));
            v_i = plus(1564019, v_i, num(1L));
        }
        return StatsRegression.helperGlmResult(v_beta, v_cov, v_fitted, v_loglik, v_iter, v_converged, v_n, v_p, StatsRegression.helperBernNullLl(v_y), "logit");
    }

    static Object poissonRegression(Object v_y, Object v_xs) {
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_converged = NOTHING;
        Object v_cov = NOTHING;
        Object v_d = NOTHING;
        Object v_delta = NOTHING;
        Object v_eta = NOTHING;
        Object v_fit = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_iter = NOTHING;
        Object v_j = NOTHING;
        Object v_loglik = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_nb = NOTHING;
        Object v_p = NOTHING;
        Object v_w = NOTHING;
        Object v_wi = NOTHING;
        Object v_zw = NOTHING;
        v_n = len(1572013, v_y);
        if (truth(1573009, equal(1573014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(1577009, isUnknown(1577012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(1580023, len(1580013, v_cols), num(1L));
        if (truth(1581009, atMost(1581014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_beta = array();
        v_j = num(0L);
        while (truth(1587009, less(1587017, v_j, v_p))) {
            v_beta = append(1588013, v_beta, num(0L));
            v_j = plus(1589019, v_j, num(1L));
        }
        v_converged = false;
        v_cov = UNKNOWN;
        v_iter = num(0L);
        while (truth(1594009, less(1594020, v_iter, num(100L)))) {
            v_w = array();
            v_zw = array();
            v_i = num(0L);
            while (truth(1598013, less(1598021, v_i, v_n))) {
                v_eta = num(0L);
                v_j = num(0L);
                while (truth(1601017, less(1601025, v_j, v_p))) {
                    v_eta = plus(1602031, v_eta, times(1602044, get(1602040, get(1602037, v_bigx, v_i), v_j), get(1602050, v_beta, v_j)));
                    v_j = plus(1603027, v_j, num(1L));
                }
                v_mu = exp(1605022, v_eta);
                v_wi = v_mu;
                if (truth(1607017, less(1607023, v_wi, number("0.0000000001")))) {
                    v_wi = number("0.0000000001");
                }
                v_w = append(1610017, v_w, v_wi);
                v_zw = append(1611017, v_zw, plus(1611032, v_eta, divide(1611046, minus(1611040, get(1611036, v_y, v_i), v_mu), v_wi)));
                v_i = plus(1612023, v_i, num(1L));
            }
            v_fit = StatsRegression.helperWlsStep(v_bigx, v_w, v_zw);
            if (truth(1615013, isUnknown(1615016, v_fit))) {
                return UNKNOWN;
            }
            v_nb = get(1618021, v_fit, "beta");
            v_cov = get(1619022, v_fit, "cov");
            v_delta = num(0L);
            v_j = num(0L);
            while (truth(1622013, less(1622021, v_j, v_p))) {
                v_d = abs(1623021, minus(1623031, get(1623027, v_nb, v_j), get(1623037, v_beta, v_j)));
                if (truth(1624017, greater(1624022, v_d, v_delta))) {
                    v_delta = v_d;
                }
                v_j = plus(1627023, v_j, num(1L));
            }
            v_beta = v_nb;
            v_iter = plus(1630025, v_iter, num(1L));
            if (truth(1631013, less(1631022, v_delta, number("0.0000000001")))) {
                v_converged = true;
                break;
            }
        }
        v_fitted = array();
        v_loglik = num(0L);
        v_i = num(0L);
        while (truth(1639009, less(1639017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(1642013, less(1642021, v_j, v_p))) {
                v_eta = plus(1643027, v_eta, times(1643040, get(1643036, get(1643033, v_bigx, v_i), v_j), get(1643046, v_beta, v_j)));
                v_j = plus(1644023, v_j, num(1L));
            }
            v_mu = exp(1646018, v_eta);
            v_fitted = append(1647013, v_fitted, v_mu);
            v_loglik = minus(1648051, minus(1648046, plus(1648029, v_loglik, times(1648036, get(1648032, v_y, v_i), log(1648038, v_mu))), v_mu), lgamma(1648053, plus(1648065, get(1648061, v_y, v_i), num(1L))));
            v_i = plus(1649019, v_i, num(1L));
        }
        return StatsRegression.helperGlmResult(v_beta, v_cov, v_fitted, v_loglik, v_iter, v_converged, v_n, v_p, StatsRegression.helperPoisNullLl(v_y), "log");
    }

    static Object helperBernNullLl(Object v_y) {
        Object v_n = NOTHING;
        Object v_pbar = NOTHING;
        Object v_s = NOTHING;
        v_n = len(1657013, v_y);
        v_s = sum(1658013, v_y);
        v_pbar = divide(1659018, v_s, v_n);
        if (truth(1660009, atMost(1660017, v_pbar, num(0L)))) {
            return num(0L);
        }
        if (truth(1663009, atLeast(1663017, v_pbar, num(1L)))) {
            return num(0L);
        }
        return plus(1666030, times(1666018, v_s, log(1666020, v_pbar)), times(1666040, minus(1666035, v_n, v_s), log(1666042, minus(1666048, num(1L), v_pbar))));
    }

    static Object helperPoisNullLl(Object v_y) {
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        v_n = len(1671013, v_y);
        v_m = mean(1672013, v_y);
        v_s = num(0L);
        v_i = num(0L);
        while (truth(1675009, less(1675017, v_i, v_n))) {
            v_s = minus(1676039, minus(1676035, plus(1676019, v_s, times(1676026, get(1676022, v_y, v_i), log(1676028, v_m))), v_m), lgamma(1676041, plus(1676053, get(1676049, v_y, v_i), num(1L))));
            v_i = plus(1677019, v_i, num(1L));
        }
        return v_s;
    }

    static Object helperCatNullLl(Object v_y, Object v_k) {
        Object v_c = NOTHING;
        Object v_counts = NOTHING;
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_s = NOTHING;
        v_n = len(1685013, v_y);
        v_counts = array();
        v_c = num(0L);
        while (truth(1688009, less(1688017, v_c, v_k))) {
            v_counts = append(1689013, v_counts, num(0L));
            v_c = plus(1690019, v_c, num(1L));
        }
        v_i = num(0L);
        while (truth(1693009, less(1693017, v_i, v_n))) {
            v_counts = set(1694013, v_counts, plus(1694041, get(1694034, v_counts, get(1694036, v_y, v_i)), num(1L)), get(1694021, v_y, v_i));
            v_i = plus(1695019, v_i, num(1L));
        }
        v_s = num(0L);
        v_c = num(0L);
        while (truth(1699009, less(1699017, v_c, v_k))) {
            if (truth(1700013, greater(1700026, get(1700022, v_counts, v_c), num(0L)))) {
                v_s = plus(1701023, v_s, times(1701035, get(1701031, v_counts, v_c), log(1701037, divide(1701051, get(1701047, v_counts, v_c), v_n))));
            }
            v_c = plus(1703019, v_c, num(1L));
        }
        return v_s;
    }

    static Object helperGlmResult(Object v_beta, Object v_cov, Object v_fitted, Object v_loglik, Object v_iter, Object v_converged, Object v_n, Object v_p, Object v_null_ll, Object v_link) {
        Object v_aic = NOTHING;
        Object v_bic = NOTHING;
        Object v_j = NOTHING;
        Object v_pseudo = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_v = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(1716009, less(1716017, v_j, v_p))) {
            v_v = get(1717023, get(1717020, v_cov, v_j), v_j);
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(1721013, atLeast(1721018, v_v, num(0L)))) {
                v_se = sqrt(1722022, v_v);
                if (truth(1723017, greater(1723023, v_se, num(0L)))) {
                    v_zv = divide(1724034, get(1724030, v_beta, v_j), v_se);
                    v_pv = times(1725028, num(2L), minus(1725033, num(1L), StatsDistributions.helperNormCdfStd(abs(1725049, v_zv))));
                }
            }
            v_ses = append(1728013, v_ses, v_se);
            v_zvals = append(1729013, v_zvals, v_zv);
            v_pvals = append(1730013, v_pvals, v_pv);
            v_j = plus(1731019, v_j, num(1L));
        }
        v_aic = minus(1733021, times(1733017, num(2L), v_p), times(1733025, num(2L), v_loglik));
        v_bic = minus(1734026, times(1734022, log(1734015, v_n), v_p), times(1734030, num(2L), v_loglik));
        v_pseudo = UNKNOWN;
        if (truth(1736009, unequal(1736020, v_null_ll, num(0L)))) {
            v_pseudo = minus(1737024, num(1L), divide(1737033, v_loglik, v_null_ll));
        }
        return record("coefficients", v_beta, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals, "fitted", v_fitted, "log_likelihood", v_loglik, "null_log_likelihood", v_null_ll, "pseudo_r2", v_pseudo, "aic", v_aic, "bic", v_bic, "iterations", v_iter, "converged", v_converged, "n", v_n, "df_resid", minus(1739256, v_n, v_p), "cov", v_cov, "link", v_link);
    }

    static Object confInt(Object v_model, Object v_level) {
        Object v_a = NOTHING;
        Object v_coefs = NOTHING;
        Object v_crit = NOTHING;
        Object v_hi = NOTHING;
        Object v_j = NOTHING;
        Object v_ks = NOTHING;
        Object v_lo = NOTHING;
        Object v_out = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        v_ks = keys(1748014, v_model);
        if (truth(1749009, not(1749012, contains(1749016, v_ks, "coefficients")))) {
            return UNKNOWN;
        }
        v_coefs = get(1752022, v_model, "coefficients");
        if (truth(1753009, greater(1753023, len(1753012, v_coefs), num(0L)))) {
            if (truth(1754013, isArray(1754016, get(1754030, v_coefs, num(0L))))) {
                return UNKNOWN;
            }
        }
        v_ses = get(1758020, v_model, "std_errors");
        v_a = minus(1759015, num(1L), v_level);
        v_crit = StatsDistributions.helperInvNormStd(minus(1760032, num(1L), divide(1760036, v_a, num(2L))));
        if (truth(1761009, contains(1761012, v_ks, "t_values"))) {
            v_crit = StatsDistributions.tQuantile(minus(1762033, num(1L), divide(1762037, v_a, num(2L))), get(1762047, v_model, "df"));
        }
        v_out = array();
        v_j = num(0L);
        while (truth(1766009, less(1766017, v_j, len(1766019, v_coefs)))) {
            v_se = get(1767021, v_ses, v_j);
            v_lo = UNKNOWN;
            v_hi = UNKNOWN;
            if (truth(1770013, not(1770016, isUnknown(1770020, v_se)))) {
                v_lo = minus(1771031, get(1771027, v_coefs, v_j), times(1771038, v_crit, v_se));
                v_hi = plus(1772031, get(1772027, v_coefs, v_j), times(1772038, v_crit, v_se));
            }
            v_out = append(1774013, v_out, record("low", v_lo, "high", v_hi));
            v_j = plus(1775019, v_j, num(1L));
        }
        return v_out;
    }

    static Object oddsRatios(Object v_model, Object v_level) {
        Object v_ci = NOTHING;
        Object v_coefs = NOTHING;
        Object v_hi = NOTHING;
        Object v_j = NOTHING;
        Object v_lo = NOTHING;
        Object v_out = NOTHING;
        v_ci = StatsRegression.confInt(v_model, v_level);
        if (truth(1785009, isUnknown(1785012, v_ci))) {
            return UNKNOWN;
        }
        v_coefs = get(1788022, v_model, "coefficients");
        v_out = array();
        v_j = num(0L);
        while (truth(1791009, less(1791017, v_j, len(1791019, v_coefs)))) {
            v_lo = UNKNOWN;
            v_hi = UNKNOWN;
            if (truth(1794013, not(1794016, isUnknown(1794020, get(1794036, get(1794033, v_ci, v_j), "low"))))) {
                v_lo = exp(1795022, get(1795031, get(1795028, v_ci, v_j), "low"));
                v_hi = exp(1796022, get(1796031, get(1796028, v_ci, v_j), "high"));
            }
            v_out = append(1798013, v_out, record("odds_ratio", exp(1798039, get(1798048, v_coefs, v_j)), "ci_low", v_lo, "ci_high", v_hi));
            v_j = plus(1799019, v_j, num(1L));
        }
        return v_out;
    }

    static Object dummyCode(Object v_labels) {
        Object v_col = NOTHING;
        Object v_cols = NOTHING;
        Object v_i = NOTHING;
        Object v_k = NOTHING;
        Object v_levels = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_v = NOTHING;
        v_n = len(1811013, v_labels);
        if (truth(1812009, equal(1812014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_levels = array();
        v_i = num(0L);
        while (truth(1817009, less(1817017, v_i, v_n))) {
            if (truth(1818013, not(1818016, contains(1818020, v_levels, get(1818043, v_labels, v_i))))) {
                v_levels = append(1819017, v_levels, get(1819038, v_labels, v_i));
            }
            v_i = plus(1821019, v_i, num(1L));
        }
        v_levels = sort(1823018, v_levels);
        v_k = len(1824013, v_levels);
        if (truth(1825009, less(1825014, v_k, num(2L)))) {
            return UNKNOWN;
        }
        v_cols = array();
        v_m = num(1L);
        while (truth(1830009, less(1830017, v_m, v_k))) {
            v_col = array();
            v_i = num(0L);
            while (truth(1833013, less(1833021, v_i, v_n))) {
                v_v = num(0L);
                if (truth(1835017, equal(1835030, get(1835026, v_labels, v_i), get(1835038, v_levels, v_m)))) {
                    v_v = num(1L);
                }
                v_col = append(1838017, v_col, v_v);
                v_i = plus(1839023, v_i, num(1L));
            }
            v_cols = append(1841013, v_cols, v_col);
            v_m = plus(1842019, v_m, num(1L));
        }
        return record("columns", v_cols, "levels", v_levels, "reference", get(1844066, v_levels, num(0L)));
    }

    static Object interaction(Object v_a, Object v_b) {
        Object v_i = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        v_n = len(1851013, v_a);
        if (truth(1852009, unequal(1852019, len(1852012, v_b), v_n))) {
            return UNKNOWN;
        }
        v_out = array();
        v_i = num(0L);
        while (truth(1857009, less(1857017, v_i, v_n))) {
            v_out = append(1858013, v_out, times(1858030, get(1858026, v_a, v_i), get(1858033, v_b, v_i)));
            v_i = plus(1859019, v_i, num(1L));
        }
        return v_out;
    }

    static Object olsRobust(Object v_y, Object v_xs, Object v_hc) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_e = NOTHING;
        Object v_ei2 = NOTHING;
        Object v_fitted = NOTHING;
        Object v_hi = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_meat = NOTHING;
        Object v_n = NOTHING;
        Object v_om = NOTHING;
        Object v_omega = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_row = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_v = NOTHING;
        Object v_xt = NOTHING;
        Object v_xtxinv = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_n = len(1872013, v_y);
        if (truth(1873009, equal(1873014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(1877009, isUnknown(1877012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(1880023, len(1880013, v_cols), num(1L));
        if (truth(1881009, atMost(1881014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_xt = matrixMatTranspose(1885014, v_bigx);
        v_xtxinv = matrixMatInverse(1886018, matrixMatMul(1886037, v_xt, v_bigx));
        if (truth(1887009, isUnknown(1887012, v_xtxinv))) {
            return UNKNOWN;
        }
        v_beta = matrixMatVec(1890016, v_xtxinv, matrixMatVec(1890039, v_xt, v_y));
        v_fitted = matrixMatVec(1891018, v_bigx, v_beta);
        v_e = array();
        v_i = num(0L);
        while (truth(1894009, less(1894017, v_i, v_n))) {
            v_e = append(1895013, v_e, minus(1895028, get(1895024, v_y, v_i), get(1895036, v_fitted, v_i)));
            v_i = plus(1896019, v_i, num(1L));
        }
        v_omega = array();
        v_i = num(0L);
        while (truth(1900009, less(1900017, v_i, v_n))) {
            v_ei2 = times(1901024, get(1901020, v_e, v_i), get(1901027, v_e, v_i));
            v_om = v_ei2;
            if (truth(1903013, equal(1903019, v_hc, "HC1"))) {
                v_om = divide(1904030, times(1904026, v_ei2, v_n), minus(1904035, v_n, v_p));
            }
            if (truth(1906013, equal(1906019, v_hc, "HC2"))) {
                v_v = matrixMatVec(1907021, v_xtxinv, get(1907048, v_bigx, v_i));
                v_hi = num(0L);
                v_a = num(0L);
                while (truth(1910017, less(1910025, v_a, v_p))) {
                    v_hi = plus(1911029, v_hi, times(1911042, get(1911038, get(1911035, v_bigx, v_i), v_a), get(1911045, v_v, v_a)));
                    v_a = plus(1912027, v_a, num(1L));
                }
                v_om = divide(1914026, v_ei2, minus(1914031, num(1L), v_hi));
            }
            if (truth(1916013, equal(1916019, v_hc, "HC3"))) {
                v_v = matrixMatVec(1917021, v_xtxinv, get(1917048, v_bigx, v_i));
                v_hi = num(0L);
                v_a = num(0L);
                while (truth(1920017, less(1920025, v_a, v_p))) {
                    v_hi = plus(1921029, v_hi, times(1921042, get(1921038, get(1921035, v_bigx, v_i), v_a), get(1921045, v_v, v_a)));
                    v_a = plus(1922027, v_a, num(1L));
                }
                v_om = divide(1924026, v_ei2, times(1924038, minus(1924032, num(1L), v_hi), minus(1924043, num(1L), v_hi)));
            }
            v_omega = append(1926013, v_omega, v_om);
            v_i = plus(1927019, v_i, num(1L));
        }
        v_meat = array();
        v_a = num(0L);
        while (truth(1931009, less(1931017, v_a, v_p))) {
            v_row = array();
            v_b = num(0L);
            while (truth(1934013, less(1934021, v_b, v_p))) {
                v_row = append(1935017, v_row, num(0L));
                v_b = plus(1936023, v_b, num(1L));
            }
            v_meat = append(1938013, v_meat, v_row);
            v_a = plus(1939019, v_a, num(1L));
        }
        v_i = num(0L);
        while (truth(1942009, less(1942017, v_i, v_n))) {
            v_a = num(0L);
            while (truth(1944013, less(1944021, v_a, v_p))) {
                v_b = num(0L);
                while (truth(1946017, less(1946025, v_b, v_p))) {
                    v_meat = set(1947021, v_meat, plus(1947045, get(1947041, get(1947038, v_meat, v_a), v_b), times(1947069, times(1947056, get(1947052, v_omega, v_i), get(1947065, get(1947062, v_bigx, v_i), v_a)), get(1947078, get(1947075, v_bigx, v_i), v_b))), v_a, v_b);
                    v_b = plus(1948027, v_b, num(1L));
                }
                v_a = plus(1950023, v_a, num(1L));
            }
            v_i = plus(1952019, v_i, num(1L));
        }
        v_cov = matrixMatMul(1954015, matrixMatMul(1954030, v_xtxinv, v_meat), v_xtxinv);
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(1959009, less(1959017, v_j, v_p))) {
            v_v = get(1960023, get(1960020, v_cov, v_j), v_j);
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(1964013, atLeast(1964018, v_v, num(0L)))) {
                v_se = sqrt(1965022, v_v);
                if (truth(1966017, greater(1966023, v_se, num(0L)))) {
                    v_zv = divide(1967034, get(1967030, v_beta, v_j), v_se);
                    v_pv = times(1968028, num(2L), minus(1968033, num(1L), StatsDistributions.helperNormCdfStd(abs(1968049, v_zv))));
                }
            }
            v_ses = append(1971013, v_ses, v_se);
            v_zvals = append(1972013, v_zvals, v_zv);
            v_pvals = append(1973013, v_pvals, v_pv);
            v_j = plus(1974019, v_j, num(1L));
        }
        return record("coefficients", v_beta, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals, "cov_type", v_hc, "fitted", v_fitted, "residuals", v_e, "n", v_n, "df", minus(1976145, v_n, v_p));
    }

    static Object helperAmeVec(Object v_beta, Object v_bigx, Object v_link) {
        Object v_d = NOTHING;
        Object v_eta = NOTHING;
        Object v_factor = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_p = NOTHING;
        Object v_pmu = NOTHING;
        Object v_s = NOTHING;
        v_n = len(1984013, v_bigx);
        v_p = len(1985013, v_beta);
        v_s = num(0L);
        v_i = num(0L);
        while (truth(1988009, less(1988017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(1991013, less(1991021, v_j, v_p))) {
                v_eta = plus(1992027, v_eta, times(1992040, get(1992036, get(1992033, v_bigx, v_i), v_j), get(1992046, v_beta, v_j)));
                v_j = plus(1993023, v_j, num(1L));
            }
            if (truth(1995013, equal(1995021, v_link, "probit"))) {
                v_d = divide(1996044, exp(1996021, minus(1996027, num(0L), divide(1996039, times(1996033, v_eta, v_eta), num(2L)))), StatsDistributions.helperSqrt2pi());
            } else {
                v_pmu = divide(1998025, num(1L), plus(1998030, num(1L), exp(1998032, minus(1998038, num(0L), v_eta))));
                v_d = times(1999025, v_pmu, minus(1999030, num(1L), v_pmu));
            }
            v_s = plus(2001019, v_s, v_d);
            v_i = plus(2002019, v_i, num(1L));
        }
        v_factor = divide(2004020, v_s, v_n);
        v_out = array();
        v_j = num(1L);
        while (truth(2007009, less(2007017, v_j, v_p))) {
            v_out = append(2008013, v_out, times(2008033, get(2008029, v_beta, v_j), v_factor));
            v_j = plus(2009019, v_j, num(1L));
        }
        return v_out;
    }

    static Object marginalEffects(Object v_model, Object v_xs) {
        Object v_am = NOTHING;
        Object v_ap = NOTHING;
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_bm = NOTHING;
        Object v_bp = NOTHING;
        Object v_c = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_covame = NOTHING;
        Object v_effects = NOTHING;
        Object v_gmat = NOTHING;
        Object v_h = NOTHING;
        Object v_ks = NOTHING;
        Object v_link = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_q = NOTHING;
        Object v_r = NOTHING;
        Object v_row = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_v = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_ks = keys(2021014, v_model);
        if (truth(2022009, not(2022012, contains(2022016, v_ks, "link")))) {
            return UNKNOWN;
        }
        if (truth(2025009, not(2025012, contains(2025016, v_ks, "cov")))) {
            return UNKNOWN;
        }
        v_link = get(2028021, v_model, "link");
        if (truth(2029009, unequal(2029017, v_link, "logit"))) {
            if (truth(2030013, unequal(2030021, v_link, "probit"))) {
                return UNKNOWN;
            }
        }
        v_beta = get(2034021, v_model, "coefficients");
        v_cov = get(2035020, v_model, "cov");
        v_p = len(2036013, v_beta);
        v_n = get(2037018, v_model, "n");
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(2039009, isUnknown(2039012, v_cols))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_effects = StatsRegression.helperAmeVec(v_beta, v_bigx, v_link);
        v_q = minus(2044015, v_p, num(1L));
        v_gmat = array();
        v_r = num(0L);
        while (truth(2047009, less(2047017, v_r, v_q))) {
            v_row = array();
            v_c = num(0L);
            while (truth(2050013, less(2050021, v_c, v_p))) {
                v_row = append(2051017, v_row, num(0L));
                v_c = plus(2052023, v_c, num(1L));
            }
            v_gmat = append(2054013, v_gmat, v_row);
            v_r = plus(2055019, v_r, num(1L));
        }
        v_c = num(0L);
        while (truth(2058009, less(2058017, v_c, v_p))) {
            v_h = times(2059025, number("0.00001"), plus(2059041, abs(2059028, get(2059036, v_beta, v_c)), num(1L)));
            v_bp = v_beta;
            v_bp = set(2061013, v_bp, plus(2061027, get(2061023, v_bp, v_c), v_h), v_c);
            v_bm = v_beta;
            v_bm = set(2063013, v_bm, minus(2063027, get(2063023, v_bm, v_c), v_h), v_c);
            v_ap = StatsRegression.helperAmeVec(v_bp, v_bigx, v_link);
            v_am = StatsRegression.helperAmeVec(v_bm, v_bigx, v_link);
            v_r = num(0L);
            while (truth(2067013, less(2067021, v_r, v_q))) {
                v_gmat = set(2068017, v_gmat, divide(2068046, minus(2068037, get(2068033, v_ap, v_r), get(2068041, v_am, v_r)), times(2068051, num(2L), v_h)), v_r, v_c);
                v_r = plus(2069023, v_r, num(1L));
            }
            v_c = plus(2071019, v_c, num(1L));
        }
        v_covame = matrixMatMul(2073018, matrixMatMul(2073033, v_gmat, v_cov), matrixMatTranspose(2073060, v_gmat));
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_r = num(0L);
        while (truth(2078009, less(2078017, v_r, v_q))) {
            v_v = get(2079026, get(2079023, v_covame, v_r), v_r);
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(2083013, atLeast(2083018, v_v, num(0L)))) {
                v_se = sqrt(2084022, v_v);
                if (truth(2085017, greater(2085023, v_se, num(0L)))) {
                    v_zv = divide(2086037, get(2086033, v_effects, v_r), v_se);
                    v_pv = times(2087028, num(2L), minus(2087033, num(1L), StatsDistributions.helperNormCdfStd(abs(2087049, v_zv))));
                }
            }
            v_ses = append(2090013, v_ses, v_se);
            v_zvals = append(2091013, v_zvals, v_zv);
            v_pvals = append(2092013, v_pvals, v_pv);
            v_r = plus(2093019, v_r, num(1L));
        }
        return record("effects", v_effects, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals);
    }

    static Object simpleSlopes(Object v_y, Object v_x, Object v_w, Object v_wvals) {
        Object v_bx = NOTHING;
        Object v_bxw = NOTHING;
        Object v_cov = NOTHING;
        Object v_df = NOTHING;
        Object v_i = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_out = NOTHING;
        Object v_pv = NOTHING;
        Object v_se = NOTHING;
        Object v_slope = NOTHING;
        Object v_tv = NOTHING;
        Object v_var = NOTHING;
        Object v_wv = NOTHING;
        Object v_xw = NOTHING;
        v_n = len(2105013, v_y);
        if (truth(2106009, equal(2106014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_xw = StatsRegression.interaction(v_x, v_w);
        v_m = StatsInference.ols(v_y, array(v_x, v_w, v_xw));
        if (truth(2111009, isUnknown(2111012, v_m))) {
            return UNKNOWN;
        }
        v_cov = get(2114016, v_m, "cov");
        v_bx = get(2115028, get(2115015, v_m, "coefficients"), num(1L));
        v_bxw = get(2116029, get(2116016, v_m, "coefficients"), num(3L));
        v_df = get(2117015, v_m, "df");
        v_out = array();
        v_i = num(0L);
        while (truth(2120009, less(2120017, v_i, len(2120019, v_wvals)))) {
            v_wv = get(2121023, v_wvals, v_i);
            v_slope = plus(2122024, v_bx, times(2122030, v_bxw, v_wv));
            v_var = plus(2123051, plus(2123029, get(2123025, get(2123022, v_cov, num(1L)), num(1L)), times(2123039, times(2123034, v_wv, v_wv), get(2123047, get(2123044, v_cov, num(3L)), num(3L)))), times(2123060, times(2123055, num(2L), v_wv), get(2123068, get(2123065, v_cov, num(1L)), num(3L))));
            v_se = UNKNOWN;
            v_tv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(2127013, atLeast(2127020, v_var, num(0L)))) {
                v_se = sqrt(2128022, v_var);
                if (truth(2129017, greater(2129023, v_se, num(0L)))) {
                    v_tv = divide(2130032, v_slope, v_se);
                    v_pv = times(2131028, num(2L), minus(2131033, num(1L), StatsDistributions.tCdf(abs(2131041, v_tv), v_df)));
                }
            }
            v_out = append(2134013, v_out, record("w", v_wv, "slope", v_slope, "se", v_se, "t", v_tv, "p_value", v_pv));
            v_i = plus(2135019, v_i, num(1L));
        }
        return record("interaction_coef", v_bxw, "interaction_p", get(2137066, get(2137057, v_m, "p_values"), num(3L)), "slopes", v_out);
    }

    static Object mediation(Object v_y, Object v_x, Object v_m, Object v_nboot) {
        Object v_a = NOTHING;
        Object v_b = NOTHING;
        Object v_bhi = NOTHING;
        Object v_bi = NOTHING;
        Object v_blo = NOTHING;
        Object v_boots = NOTHING;
        Object v_cd = NOTHING;
        Object v_ct = NOTHING;
        Object v_eff = NOTHING;
        Object v_full = NOTHING;
        Object v_hi_idx = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_indirect = NOTHING;
        Object v_lo_idx = NOTHING;
        Object v_n = NOTHING;
        Object v_nb = NOTHING;
        Object v_prop = NOTHING;
        Object v_rm = NOTHING;
        Object v_rx = NOTHING;
        Object v_ry = NOTHING;
        v_n = len(2147013, v_y);
        if (truth(2148009, less(2148014, v_n, num(3L)))) {
            return UNKNOWN;
        }
        if (truth(2151009, unequal(2151019, len(2151012, v_x), v_n))) {
            return UNKNOWN;
        }
        if (truth(2154009, unequal(2154019, len(2154012, v_m), v_n))) {
            return UNKNOWN;
        }
        v_full = StatsRegression.helperMedEffects(v_y, v_x, v_m, v_n);
        v_a = get(2158017, v_full, "a");
        v_b = get(2159017, v_full, "b");
        v_cd = get(2160018, v_full, "cprime");
        v_ct = get(2161018, v_full, "c");
        v_indirect = times(2162022, v_a, v_b);
        v_prop = UNKNOWN;
        if (truth(2164009, unequal(2164015, v_ct, num(0L)))) {
            v_prop = divide(2165029, v_indirect, v_ct);
        }
        v_boots = array();
        v_bi = num(0L);
        while (truth(2169009, less(2169018, v_bi, v_nboot))) {
            v_rx = array();
            v_rm = array();
            v_ry = array();
            v_i = num(0L);
            while (truth(2174013, less(2174021, v_i, v_n))) {
                v_idx = randomInt(2175023, num(0L), minus(2175039, v_n, num(1L)));
                v_rx = append(2176017, v_rx, get(2176029, v_x, v_idx));
                v_rm = append(2177017, v_rm, get(2177029, v_m, v_idx));
                v_ry = append(2178017, v_ry, get(2178029, v_y, v_idx));
                v_i = plus(2179023, v_i, num(1L));
            }
            v_eff = StatsRegression.helperMedEffects(v_ry, v_rx, v_rm, v_n);
            if (truth(2182013, not(2182016, isUnknown(2182020, v_eff)))) {
                v_boots = append(2183017, v_boots, times(2183037, get(2183034, v_eff, "a"), get(2183042, v_eff, "b")));
            }
            v_bi = plus(2185021, v_bi, num(1L));
        }
        v_boots = sort(2187017, v_boots);
        v_nb = len(2188014, v_boots);
        v_blo = UNKNOWN;
        v_bhi = UNKNOWN;
        if (truth(2191009, greater(2191015, v_nb, num(0L)))) {
            v_lo_idx = floor(2192022, times(2192034, number("0.025"), minus(2192040, v_nb, num(1L))));
            v_hi_idx = floor(2193022, times(2193034, number("0.975"), minus(2193040, v_nb, num(1L))));
            v_blo = get(2194024, v_boots, v_lo_idx);
            v_bhi = get(2195024, v_boots, v_hi_idx);
        }
        return record("a", v_a, "b", v_b, "c_total", v_ct, "c_direct", v_cd, "indirect", v_indirect, "prop_mediated", v_prop, "boot_low", v_blo, "boot_high", v_bhi, "nboot", v_nboot);
    }

    static Object helperMedEffects(Object v_y, Object v_x, Object v_m, Object v_n) {
        Object v_a = NOTHING;
        Object v_bm = NOTHING;
        Object v_bx = NOTHING;
        Object v_c = NOTHING;
        Object v_denom = NOTHING;
        Object v_dm = NOTHING;
        Object v_dx = NOTHING;
        Object v_dy = NOTHING;
        Object v_i = NOTHING;
        Object v_mm = NOTHING;
        Object v_mx = NOTHING;
        Object v_my = NOTHING;
        Object v_sm = NOTHING;
        Object v_smm = NOTHING;
        Object v_smy = NOTHING;
        Object v_sx = NOTHING;
        Object v_sxm = NOTHING;
        Object v_sxx = NOTHING;
        Object v_sxy = NOTHING;
        Object v_sy = NOTHING;
        v_sx = num(0L);
        v_sm = num(0L);
        v_sy = num(0L);
        v_i = num(0L);
        while (truth(2208009, less(2208017, v_i, v_n))) {
            v_sx = plus(2209021, v_sx, get(2209024, v_x, v_i));
            v_sm = plus(2210021, v_sm, get(2210024, v_m, v_i));
            v_sy = plus(2211021, v_sy, get(2211024, v_y, v_i));
            v_i = plus(2212019, v_i, num(1L));
        }
        v_mx = divide(2214017, v_sx, v_n);
        v_mm = divide(2215017, v_sm, v_n);
        v_my = divide(2216017, v_sy, v_n);
        v_sxx = num(0L);
        v_smm = num(0L);
        v_sxm = num(0L);
        v_sxy = num(0L);
        v_smy = num(0L);
        v_i = num(0L);
        while (truth(2223009, less(2223017, v_i, v_n))) {
            v_dx = minus(2224023, get(2224019, v_x, v_i), v_mx);
            v_dm = minus(2225023, get(2225019, v_m, v_i), v_mm);
            v_dy = minus(2226023, get(2226019, v_y, v_i), v_my);
            v_sxx = plus(2227023, v_sxx, times(2227028, v_dx, v_dx));
            v_smm = plus(2228023, v_smm, times(2228028, v_dm, v_dm));
            v_sxm = plus(2229023, v_sxm, times(2229028, v_dx, v_dm));
            v_sxy = plus(2230023, v_sxy, times(2230028, v_dx, v_dy));
            v_smy = plus(2231023, v_smy, times(2231028, v_dm, v_dy));
            v_i = plus(2232019, v_i, num(1L));
        }
        v_denom = minus(2234027, times(2234021, v_sxx, v_smm), times(2234033, v_sxm, v_sxm));
        if (truth(2235009, equal(2235016, v_sxx, num(0L)))) {
            return UNKNOWN;
        }
        if (truth(2238009, equal(2238018, v_denom, num(0L)))) {
            return UNKNOWN;
        }
        v_a = divide(2241017, v_sxm, v_sxx);
        v_bm = divide(2242038, minus(2242025, times(2242019, v_sxx, v_smy), times(2242031, v_sxm, v_sxy)), v_denom);
        v_bx = divide(2243038, minus(2243025, times(2243019, v_smm, v_sxy), times(2243031, v_sxm, v_smy)), v_denom);
        v_c = divide(2244017, v_sxy, v_sxx);
        return record("a", v_a, "b", v_bm, "cprime", v_bx, "c", v_c);
    }

    static Object probitRegression(Object v_y, Object v_xs) {
        Object v_beta = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_converged = NOTHING;
        Object v_cov = NOTHING;
        Object v_d = NOTHING;
        Object v_delta = NOTHING;
        Object v_dens = NOTHING;
        Object v_eta = NOTHING;
        Object v_fit = NOTHING;
        Object v_fitted = NOTHING;
        Object v_i = NOTHING;
        Object v_iter = NOTHING;
        Object v_j = NOTHING;
        Object v_loglik = NOTHING;
        Object v_mc = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_nb = NOTHING;
        Object v_p = NOTHING;
        Object v_w = NOTHING;
        Object v_wi = NOTHING;
        Object v_zw = NOTHING;
        v_n = len(2252013, v_y);
        if (truth(2253009, equal(2253014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(2257009, isUnknown(2257012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(2260023, len(2260013, v_cols), num(1L));
        if (truth(2261009, atMost(2261014, v_n, v_p))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_beta = array();
        v_j = num(0L);
        while (truth(2267009, less(2267017, v_j, v_p))) {
            v_beta = append(2268013, v_beta, num(0L));
            v_j = plus(2269019, v_j, num(1L));
        }
        v_converged = false;
        v_cov = UNKNOWN;
        v_iter = num(0L);
        while (truth(2274009, less(2274020, v_iter, num(100L)))) {
            v_w = array();
            v_zw = array();
            v_i = num(0L);
            while (truth(2278013, less(2278021, v_i, v_n))) {
                v_eta = num(0L);
                v_j = num(0L);
                while (truth(2281017, less(2281025, v_j, v_p))) {
                    v_eta = plus(2282031, v_eta, times(2282044, get(2282040, get(2282037, v_bigx, v_i), v_j), get(2282050, v_beta, v_j)));
                    v_j = plus(2283027, v_j, num(1L));
                }
                v_mu = StatsDistributions.helperNormCdfStd(v_eta);
                if (truth(2286017, less(2286023, v_mu, number("0.000000000001")))) {
                    v_mu = number("0.000000000001");
                }
                if (truth(2289017, greater(2289023, v_mu, number("0.999999999999")))) {
                    v_mu = number("0.999999999999");
                }
                v_dens = divide(2292047, exp(2292024, minus(2292030, num(0L), divide(2292042, times(2292036, v_eta, v_eta), num(2L)))), StatsDistributions.helperSqrt2pi());
                if (truth(2293017, less(2293025, v_dens, number("0.0000000001")))) {
                    v_dens = number("0.0000000001");
                }
                v_wi = divide(2296034, times(2296027, v_dens, v_dens), times(2296040, v_mu, minus(2296045, num(1L), v_mu)));
                v_w = append(2297017, v_w, v_wi);
                v_zw = append(2298017, v_zw, plus(2298032, v_eta, divide(2298046, minus(2298040, get(2298036, v_y, v_i), v_mu), v_dens)));
                v_i = plus(2299023, v_i, num(1L));
            }
            v_fit = StatsRegression.helperWlsStep(v_bigx, v_w, v_zw);
            if (truth(2302013, isUnknown(2302016, v_fit))) {
                return UNKNOWN;
            }
            v_nb = get(2305021, v_fit, "beta");
            v_cov = get(2306022, v_fit, "cov");
            v_delta = num(0L);
            v_j = num(0L);
            while (truth(2309013, less(2309021, v_j, v_p))) {
                v_d = abs(2310021, minus(2310031, get(2310027, v_nb, v_j), get(2310037, v_beta, v_j)));
                if (truth(2311017, greater(2311022, v_d, v_delta))) {
                    v_delta = v_d;
                }
                v_j = plus(2314023, v_j, num(1L));
            }
            v_beta = v_nb;
            v_iter = plus(2317025, v_iter, num(1L));
            if (truth(2318013, less(2318022, v_delta, number("0.0000000001")))) {
                v_converged = true;
                break;
            }
        }
        v_fitted = array();
        v_loglik = num(0L);
        v_i = num(0L);
        while (truth(2326009, less(2326017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(2329013, less(2329021, v_j, v_p))) {
                v_eta = plus(2330027, v_eta, times(2330040, get(2330036, get(2330033, v_bigx, v_i), v_j), get(2330046, v_beta, v_j)));
                v_j = plus(2331023, v_j, num(1L));
            }
            v_mu = StatsDistributions.helperNormCdfStd(v_eta);
            v_fitted = append(2334013, v_fitted, v_mu);
            v_mc = v_mu;
            if (truth(2336013, less(2336019, v_mc, number("0.000000000001")))) {
                v_mc = number("0.000000000001");
            }
            if (truth(2339013, greater(2339019, v_mc, number("0.999999999999")))) {
                v_mc = number("0.999999999999");
            }
            v_loglik = plus(2342046, plus(2342029, v_loglik, times(2342036, get(2342032, v_y, v_i), log(2342038, v_mc))), times(2342059, minus(2342051, num(1L), get(2342054, v_y, v_i)), log(2342061, minus(2342067, num(1L), v_mc))));
            v_i = plus(2343019, v_i, num(1L));
        }
        return StatsRegression.helperGlmResult(v_beta, v_cov, v_fitted, v_loglik, v_iter, v_converged, v_n, v_p, StatsRegression.helperBernNullLl(v_y), "probit");
    }

    static Object helperMleCov(Object v_objective, Object v_params, Object v_ctx) {
        Object v_fmn = NOTHING;
        Object v_fmp = NOTHING;
        Object v_fpm = NOTHING;
        Object v_fpp = NOTHING;
        Object v_hess = NOTHING;
        Object v_hh = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_m = NOTHING;
        Object v_mn = NOTHING;
        Object v_mp = NOTHING;
        Object v_pm = NOTHING;
        Object v_pp = NOTHING;
        Object v_row = NOTHING;
        Object v_val = NOTHING;
        v_m = len(2353013, v_params);
        v_hh = array();
        v_i = num(0L);
        while (truth(2356009, less(2356017, v_i, v_m))) {
            v_hh = append(2357013, v_hh, times(2357031, number("0.0001"), plus(2357049, abs(2357034, get(2357044, v_params, v_i)), num(1L))));
            v_i = plus(2358019, v_i, num(1L));
        }
        v_hess = array();
        v_i = num(0L);
        while (truth(2362009, less(2362017, v_i, v_m))) {
            v_row = array();
            v_j = num(0L);
            while (truth(2365013, less(2365021, v_j, v_m))) {
                v_row = append(2366017, v_row, num(0L));
                v_j = plus(2367023, v_j, num(1L));
            }
            v_hess = append(2369013, v_hess, v_row);
            v_i = plus(2370019, v_i, num(1L));
        }
        v_i = num(0L);
        while (truth(2373009, less(2373017, v_i, v_m))) {
            v_j = v_i;
            while (truth(2375013, less(2375021, v_j, v_m))) {
                v_pp = v_params;
                v_pp = set(2377017, v_pp, plus(2377031, get(2377027, v_pp, v_i), get(2377035, v_hh, v_i)), v_i);
                v_pp = set(2378017, v_pp, plus(2378031, get(2378027, v_pp, v_j), get(2378035, v_hh, v_j)), v_j);
                v_fpp = invoke(v_objective, 2379023, v_pp, v_ctx);
                v_pm = v_params;
                v_pm = set(2381017, v_pm, plus(2381031, get(2381027, v_pm, v_i), get(2381035, v_hh, v_i)), v_i);
                v_pm = set(2382017, v_pm, minus(2382031, get(2382027, v_pm, v_j), get(2382035, v_hh, v_j)), v_j);
                v_fpm = invoke(v_objective, 2383023, v_pm, v_ctx);
                v_mp = v_params;
                v_mp = set(2385017, v_mp, minus(2385031, get(2385027, v_mp, v_i), get(2385035, v_hh, v_i)), v_i);
                v_mp = set(2386017, v_mp, plus(2386031, get(2386027, v_mp, v_j), get(2386035, v_hh, v_j)), v_j);
                v_fmp = invoke(v_objective, 2387023, v_mp, v_ctx);
                v_mn = v_params;
                v_mn = set(2389017, v_mn, minus(2389031, get(2389027, v_mn, v_i), get(2389035, v_hh, v_i)), v_i);
                v_mn = set(2390017, v_mn, minus(2390031, get(2390027, v_mn, v_j), get(2390035, v_hh, v_j)), v_j);
                v_fmn = invoke(v_objective, 2391023, v_mn, v_ctx);
                v_val = divide(2392047, plus(2392040, minus(2392034, minus(2392028, v_fpp, v_fpm), v_fmp), v_fmn), times(2392060, times(2392052, num(4L), get(2392056, v_hh, v_i)), get(2392064, v_hh, v_j)));
                v_hess = set(2393017, v_hess, v_val, v_i, v_j);
                v_hess = set(2394017, v_hess, v_val, v_j, v_i);
                v_j = plus(2395023, v_j, num(1L));
            }
            v_i = plus(2397019, v_i, num(1L));
        }
        return matrixMatInverse(2399016, v_hess);
    }

    static Object helperNbNegll(Object v_params, Object v_ctx) {
        Object v_alpha = NOTHING;
        Object v_bigx = NOTHING;
        Object v_eta = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_ll = NOTHING;
        Object v_mu = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_r = NOTHING;
        Object v_y = NOTHING;
        v_y = get(2404016, v_ctx, "y");
        v_bigx = get(2405019, v_ctx, "bigx");
        v_p = get(2406016, v_ctx, "p");
        v_n = len(2407013, v_y);
        v_alpha = exp(2408017, get(2408027, v_params, v_p));
        v_r = divide(2409015, num(1L), v_alpha);
        v_ll = num(0L);
        v_i = num(0L);
        while (truth(2412009, less(2412017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(2415013, less(2415021, v_j, v_p))) {
                v_eta = plus(2416027, v_eta, times(2416040, get(2416036, get(2416033, v_bigx, v_i), v_j), get(2416048, v_params, v_j)));
                v_j = plus(2417023, v_j, num(1L));
            }
            if (truth(2419013, greater(2419020, v_eta, num(30L)))) {
                return pow(2420024, num(10L), num(12L));
            }
            v_mu = exp(2422018, v_eta);
            v_ll = plus(2423095, plus(2423071, minus(2423052, minus(2423040, plus(2423021, v_ll, lgamma(2423023, plus(2423035, get(2423031, v_y, v_i), v_r))), lgamma(2423042, v_r)), lgamma(2423054, plus(2423066, get(2423062, v_y, v_i), num(1L)))), times(2423075, v_r, log(2423077, divide(2423083, v_r, plus(2423088, v_r, v_mu))))), times(2423102, get(2423098, v_y, v_i), log(2423104, divide(2423111, v_mu, plus(2423116, v_r, v_mu)))));
            v_i = plus(2424019, v_i, num(1L));
        }
        return minus(2426018, num(0L), v_ll);
    }

    static Object negbinomRegression(Object v_y, Object v_xs) {
        Object v_aic = NOTHING;
        Object v_beta = NOTHING;
        Object v_bic = NOTHING;
        Object v_bigx = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_ctx = NOTHING;
        Object v_init = NOTHING;
        Object v_j = NOTHING;
        Object v_kpar = NOTHING;
        Object v_loglik = NOTHING;
        Object v_n = NOTHING;
        Object v_p = NOTHING;
        Object v_pois = NOTHING;
        Object v_prm = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_res = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_v = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_n = len(2435013, v_y);
        if (truth(2436009, equal(2436014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(2440009, isUnknown(2440012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(2443023, len(2443013, v_cols), num(1L));
        if (truth(2444009, atMost(2444014, v_n, plus(2444019, v_p, num(1L))))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_init = array();
        v_pois = StatsRegression.poissonRegression(v_y, v_xs);
        if (truth(2450009, isUnknown(2450012, v_pois))) {
            v_j = num(0L);
            while (truth(2452013, less(2452021, v_j, v_p))) {
                v_init = append(2453017, v_init, num(0L));
                v_j = plus(2454023, v_j, num(1L));
            }
        } else {
            v_j = num(0L);
            while (truth(2458013, less(2458021, v_j, v_p))) {
                v_init = append(2459017, v_init, get(2459047, get(2459034, v_pois, "coefficients"), v_j));
                v_j = plus(2460023, v_j, num(1L));
            }
        }
        v_init = append(2463009, v_init, log(2463022, number("0.5")));
        v_ctx = record("y", v_y, "bigx", v_bigx, "p", v_p);
        v_res = StatsOptimization.optimize(FN__nb_negll, v_init, record("max_iter", num(8000L), "tol", pow(2465064, num(10L), num(-10L))), v_ctx);
        if (truth(2466009, isUnknown(2466012, v_res))) {
            return UNKNOWN;
        }
        v_prm = get(2469018, v_res, "params");
        v_loglik = minus(2470020, num(0L), get(2470025, v_res, "value"));
        v_cov = StatsRegression.helperMleCov(FN__nb_negll, v_prm, v_ctx);
        v_beta = array();
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(2477009, less(2477017, v_j, v_p))) {
            v_beta = append(2478013, v_beta, get(2478029, v_prm, v_j));
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(2482013, not(2482016, isUnknown(2482020, v_cov)))) {
                v_v = get(2483027, get(2483024, v_cov, v_j), v_j);
                if (truth(2484017, atLeast(2484022, v_v, num(0L)))) {
                    v_se = sqrt(2485026, v_v);
                    if (truth(2486021, greater(2486027, v_se, num(0L)))) {
                        v_zv = divide(2487037, get(2487033, v_prm, v_j), v_se);
                        v_pv = times(2488032, num(2L), minus(2488037, num(1L), StatsDistributions.helperNormCdfStd(abs(2488053, v_zv))));
                    }
                }
            }
            v_ses = append(2492013, v_ses, v_se);
            v_zvals = append(2493013, v_zvals, v_zv);
            v_pvals = append(2494013, v_pvals, v_pv);
            v_j = plus(2495019, v_j, num(1L));
        }
        v_kpar = plus(2497018, v_p, num(1L));
        v_aic = minus(2498024, times(2498017, num(2L), v_kpar), times(2498028, num(2L), v_loglik));
        v_bic = minus(2499029, times(2499022, log(2499015, v_n), v_kpar), times(2499033, num(2L), v_loglik));
        return record("coefficients", v_beta, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals, "alpha", exp(2500096, get(2500103, v_prm, v_p)), "log_likelihood", v_loglik, "aic", v_aic, "bic", v_bic, "n", v_n, "converged", get(2500173, v_res, "converged"));
    }

    static Object helperOrdNegll(Object v_params, Object v_ctx) {
        Object v_bigx = NOTHING;
        Object v_cuts = NOTHING;
        Object v_eta = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_kcat = NOTHING;
        Object v_ll = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_nc = NOTHING;
        Object v_p = NOTHING;
        Object v_pr = NOTHING;
        Object v_y = NOTHING;
        Object v_yc = NOTHING;
        v_y = get(2508016, v_ctx, "y");
        v_bigx = get(2509019, v_ctx, "bigx");
        v_p = get(2510016, v_ctx, "p");
        v_kcat = get(2511019, v_ctx, "kcat");
        v_n = len(2512013, v_y);
        v_nc = minus(2513019, v_kcat, num(1L));
        v_cuts = array();
        v_cuts = append(2515009, v_cuts, get(2515028, v_params, v_p));
        v_m = num(1L);
        while (truth(2517009, less(2517017, v_m, v_nc))) {
            v_cuts = append(2518013, v_cuts, plus(2518038, get(2518030, v_cuts, minus(2518033, v_m, num(1L))), exp(2518040, get(2518050, v_params, plus(2518053, v_p, v_m)))));
            v_m = plus(2519019, v_m, num(1L));
        }
        v_ll = num(0L);
        v_i = num(0L);
        while (truth(2523009, less(2523017, v_i, v_n))) {
            v_eta = num(0L);
            v_j = num(0L);
            while (truth(2526013, less(2526021, v_j, v_p))) {
                v_eta = plus(2527027, v_eta, times(2527040, get(2527036, get(2527033, v_bigx, v_i), v_j), get(2527048, v_params, v_j)));
                v_j = plus(2528023, v_j, num(1L));
            }
            v_yc = get(2530019, v_y, v_i);
            if (truth(2531013, equal(2531019, v_yc, num(0L)))) {
                v_pr = divide(2532024, num(1L), plus(2532029, num(1L), exp(2532031, minus(2532037, num(0L), minus(2532048, get(2532044, v_cuts, num(0L)), v_eta)))));
            } else {
                if (truth(2534017, equal(2534023, v_yc, v_nc))) {
                    v_pr = minus(2535028, num(1L), divide(2535032, num(1L), plus(2535037, num(1L), exp(2535039, minus(2535045, num(0L), minus(2535061, get(2535052, v_cuts, minus(2535056, v_nc, num(1L))), v_eta))))));
                } else {
                    v_pr = minus(2537062, divide(2537028, num(1L), plus(2537033, num(1L), exp(2537035, minus(2537041, num(0L), minus(2537053, get(2537048, v_cuts, v_yc), v_eta))))), divide(2537066, num(1L), plus(2537071, num(1L), exp(2537073, minus(2537079, num(0L), minus(2537095, get(2537086, v_cuts, minus(2537090, v_yc, num(1L))), v_eta))))));
                }
            }
            if (truth(2540013, less(2540019, v_pr, number("0.000000000001")))) {
                v_pr = number("0.000000000001");
            }
            v_ll = plus(2543021, v_ll, log(2543023, v_pr));
            v_i = plus(2544019, v_i, num(1L));
        }
        return minus(2546018, num(0L), v_ll);
    }

    static Object ordinalRegression(Object v_y, Object v_xs) {
        Object v_aic = NOTHING;
        Object v_beta = NOTHING;
        Object v_bic = NOTHING;
        Object v_bigx = NOTHING;
        Object v_c = NOTHING;
        Object v_cols = NOTHING;
        Object v_counts = NOTHING;
        Object v_cov = NOTHING;
        Object v_ctx = NOTHING;
        Object v_cum = NOTHING;
        Object v_cuts = NOTHING;
        Object v_i = NOTHING;
        Object v_init = NOTHING;
        Object v_j = NOTHING;
        Object v_k = NOTHING;
        Object v_kcat = NOTHING;
        Object v_kpar = NOTHING;
        Object v_loglik = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_nc = NOTHING;
        Object v_nullll = NOTHING;
        Object v_p = NOTHING;
        Object v_pcum = NOTHING;
        Object v_prm = NOTHING;
        Object v_pseudo = NOTHING;
        Object v_pv = NOTHING;
        Object v_pvals = NOTHING;
        Object v_rawcuts = NOTHING;
        Object v_res = NOTHING;
        Object v_row = NOTHING;
        Object v_se = NOTHING;
        Object v_ses = NOTHING;
        Object v_v = NOTHING;
        Object v_zv = NOTHING;
        Object v_zvals = NOTHING;
        v_n = len(2555013, v_y);
        if (truth(2556009, equal(2556014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(2560009, isUnknown(2560012, v_cols))) {
            return UNKNOWN;
        }
        v_p = len(2563013, v_cols);
        if (truth(2564009, less(2564014, v_p, num(1L)))) {
            return UNKNOWN;
        }
        v_kcat = plus(2567023, max(2567016, v_y), num(1L));
        if (truth(2568009, less(2568017, v_kcat, num(2L)))) {
            return UNKNOWN;
        }
        v_nc = minus(2571019, v_kcat, num(1L));
        v_bigx = array();
        v_i = num(0L);
        while (truth(2574009, less(2574017, v_i, v_n))) {
            v_row = array();
            v_c = num(0L);
            while (truth(2577013, less(2577021, v_c, v_p))) {
                v_row = append(2578017, v_row, get(2578036, get(2578033, v_cols, v_c), v_i));
                v_c = plus(2579023, v_c, num(1L));
            }
            v_bigx = append(2581013, v_bigx, v_row);
            v_i = plus(2582019, v_i, num(1L));
        }
        v_counts = array();
        v_k = num(0L);
        while (truth(2587009, less(2587017, v_k, v_kcat))) {
            v_counts = append(2588013, v_counts, num(0L));
            v_k = plus(2589019, v_k, num(1L));
        }
        v_i = num(0L);
        while (truth(2592009, less(2592017, v_i, v_n))) {
            v_counts = set(2593013, v_counts, plus(2593041, get(2593034, v_counts, get(2593036, v_y, v_i)), num(1L)), get(2593021, v_y, v_i));
            v_i = plus(2594019, v_i, num(1L));
        }
        v_cum = num(0L);
        v_rawcuts = array();
        v_k = num(0L);
        while (truth(2599009, less(2599017, v_k, v_nc))) {
            v_cum = plus(2600023, v_cum, get(2600031, v_counts, v_k));
            v_pcum = divide(2601024, v_cum, v_n);
            if (truth(2602013, less(2602021, v_pcum, number("0.01")))) {
                v_pcum = number("0.01");
            }
            if (truth(2605013, greater(2605021, v_pcum, number("0.99")))) {
                v_pcum = number("0.99");
            }
            v_rawcuts = append(2608013, v_rawcuts, log(2608029, divide(2608038, v_pcum, minus(2608043, num(1L), v_pcum))));
            v_k = plus(2609019, v_k, num(1L));
        }
        v_init = array();
        v_j = num(0L);
        while (truth(2613009, less(2613017, v_j, v_p))) {
            v_init = append(2614013, v_init, num(0L));
            v_j = plus(2615019, v_j, num(1L));
        }
        v_init = append(2617009, v_init, get(2617029, v_rawcuts, num(0L)));
        v_m = num(1L);
        while (truth(2619009, less(2619017, v_m, v_nc))) {
            v_init = append(2620013, v_init, log(2620026, minus(2620041, get(2620037, v_rawcuts, v_m), get(2620050, v_rawcuts, minus(2620053, v_m, num(1L))))));
            v_m = plus(2621019, v_m, num(1L));
        }
        v_ctx = record("y", v_y, "bigx", v_bigx, "p", v_p, "kcat", v_kcat);
        v_res = StatsOptimization.optimize(FN__ord_negll, v_init, record("max_iter", num(10000L), "tol", pow(2624066, num(10L), num(-10L))), v_ctx);
        if (truth(2625009, isUnknown(2625012, v_res))) {
            return UNKNOWN;
        }
        v_prm = get(2628018, v_res, "params");
        v_loglik = minus(2629020, num(0L), get(2629025, v_res, "value"));
        v_cov = StatsRegression.helperMleCov(FN__ord_negll, v_prm, v_ctx);
        v_beta = array();
        v_ses = array();
        v_zvals = array();
        v_pvals = array();
        v_j = num(0L);
        while (truth(2636009, less(2636017, v_j, v_p))) {
            v_beta = append(2637013, v_beta, get(2637029, v_prm, v_j));
            v_se = UNKNOWN;
            v_zv = UNKNOWN;
            v_pv = UNKNOWN;
            if (truth(2641013, not(2641016, isUnknown(2641020, v_cov)))) {
                v_v = get(2642027, get(2642024, v_cov, v_j), v_j);
                if (truth(2643017, atLeast(2643022, v_v, num(0L)))) {
                    v_se = sqrt(2644026, v_v);
                    if (truth(2645021, greater(2645027, v_se, num(0L)))) {
                        v_zv = divide(2646037, get(2646033, v_prm, v_j), v_se);
                        v_pv = times(2647032, num(2L), minus(2647037, num(1L), StatsDistributions.helperNormCdfStd(abs(2647053, v_zv))));
                    }
                }
            }
            v_ses = append(2651013, v_ses, v_se);
            v_zvals = append(2652013, v_zvals, v_zv);
            v_pvals = append(2653013, v_pvals, v_pv);
            v_j = plus(2654019, v_j, num(1L));
        }
        v_cuts = array();
        v_cuts = append(2657009, v_cuts, get(2657025, v_prm, v_p));
        v_m = num(1L);
        while (truth(2659009, less(2659017, v_m, v_nc))) {
            v_cuts = append(2660013, v_cuts, plus(2660038, get(2660030, v_cuts, minus(2660033, v_m, num(1L))), exp(2660040, get(2660047, v_prm, plus(2660050, v_p, v_m)))));
            v_m = plus(2661019, v_m, num(1L));
        }
        v_kpar = plus(2663018, v_p, v_nc);
        v_aic = minus(2664024, times(2664017, num(2L), v_kpar), times(2664028, num(2L), v_loglik));
        v_bic = minus(2665029, times(2665022, log(2665015, v_n), v_kpar), times(2665033, num(2L), v_loglik));
        v_nullll = StatsRegression.helperCatNullLl(v_y, v_kcat);
        v_pseudo = UNKNOWN;
        if (truth(2668009, unequal(2668019, v_nullll, num(0L)))) {
            v_pseudo = minus(2669024, num(1L), divide(2669033, v_loglik, v_nullll));
        }
        return record("coefficients", v_beta, "std_errors", v_ses, "z_values", v_zvals, "p_values", v_pvals, "cutpoints", v_cuts, "log_likelihood", v_loglik, "null_log_likelihood", v_nullll, "pseudo_r2", v_pseudo, "aic", v_aic, "bic", v_bic, "n", v_n, "converged", get(2671218, v_res, "converged"));
    }

    static Object helperMnlNegll(Object v_params, Object v_ctx) {
        Object v_bigx = NOTHING;
        Object v_c = NOTHING;
        Object v_denom = NOTHING;
        Object v_eta = NOTHING;
        Object v_etas = NOTHING;
        Object v_i = NOTHING;
        Object v_j = NOTHING;
        Object v_kcat = NOTHING;
        Object v_ll = NOTHING;
        Object v_n = NOTHING;
        Object v_num = NOTHING;
        Object v_p = NOTHING;
        Object v_y = NOTHING;
        v_y = get(2679016, v_ctx, "y");
        v_bigx = get(2680019, v_ctx, "bigx");
        v_p = get(2681016, v_ctx, "p");
        v_kcat = get(2682019, v_ctx, "kcat");
        v_n = len(2683013, v_y);
        v_ll = num(0L);
        v_i = num(0L);
        while (truth(2686009, less(2686017, v_i, v_n))) {
            v_denom = num(1L);
            v_etas = array();
            v_c = num(1L);
            while (truth(2690013, less(2690021, v_c, v_kcat))) {
                v_eta = num(0L);
                v_j = num(0L);
                while (truth(2693017, less(2693025, v_j, v_p))) {
                    v_eta = plus(2694031, v_eta, times(2694044, get(2694040, get(2694037, v_bigx, v_i), v_j), get(2694052, v_params, plus(2694065, times(2694061, minus(2694056, v_c, num(1L)), v_p), v_j))));
                    v_j = plus(2695027, v_j, num(1L));
                }
                if (truth(2697017, greater(2697024, v_eta, num(30L)))) {
                    return pow(2698028, num(10L), num(12L));
                }
                v_etas = append(2700017, v_etas, v_eta);
                v_denom = plus(2701031, v_denom, exp(2701033, v_eta));
                v_c = plus(2702023, v_c, num(1L));
            }
            v_num = num(0L);
            if (truth(2705013, greater(2705021, get(2705017, v_y, v_i), num(0L)))) {
                v_num = get(2706027, v_etas, minus(2706033, get(2706029, v_y, v_i), num(1L)));
            }
            v_ll = minus(2708027, plus(2708021, v_ll, v_num), log(2708029, v_denom));
            v_i = plus(2709019, v_i, num(1L));
        }
        return minus(2711018, num(0L), v_ll);
    }

    static Object multinomialRegression(Object v_y, Object v_xs) {
        Object v_aic = NOTHING;
        Object v_allp = NOTHING;
        Object v_allse = NOTHING;
        Object v_allz = NOTHING;
        Object v_bic = NOTHING;
        Object v_bigx = NOTHING;
        Object v_brow = NOTHING;
        Object v_c = NOTHING;
        Object v_coefs = NOTHING;
        Object v_cols = NOTHING;
        Object v_cov = NOTHING;
        Object v_ctx = NOTHING;
        Object v_i = NOTHING;
        Object v_idx = NOTHING;
        Object v_init = NOTHING;
        Object v_j = NOTHING;
        Object v_kcat = NOTHING;
        Object v_loglik = NOTHING;
        Object v_m = NOTHING;
        Object v_n = NOTHING;
        Object v_nullll = NOTHING;
        Object v_p = NOTHING;
        Object v_prm = NOTHING;
        Object v_prow = NOTHING;
        Object v_pseudo = NOTHING;
        Object v_pv = NOTHING;
        Object v_res = NOTHING;
        Object v_se = NOTHING;
        Object v_srow = NOTHING;
        Object v_v = NOTHING;
        Object v_zrow = NOTHING;
        Object v_zv = NOTHING;
        v_n = len(2722013, v_y);
        if (truth(2723009, equal(2723014, v_n, num(0L)))) {
            return UNKNOWN;
        }
        v_cols = StatsRegression.helperNormCols(v_xs, v_n);
        if (truth(2727009, isUnknown(2727012, v_cols))) {
            return UNKNOWN;
        }
        v_p = plus(2730023, len(2730013, v_cols), num(1L));
        v_kcat = plus(2731023, max(2731016, v_y), num(1L));
        if (truth(2732009, less(2732017, v_kcat, num(3L)))) {
            return UNKNOWN;
        }
        if (truth(2735009, atMost(2735014, v_n, times(2735028, minus(2735023, v_kcat, num(1L)), v_p)))) {
            return UNKNOWN;
        }
        v_bigx = StatsRegression.helperDesign(v_cols, v_n);
        v_m = times(2739024, minus(2739019, v_kcat, num(1L)), v_p);
        v_init = array();
        v_i = num(0L);
        while (truth(2742009, less(2742017, v_i, v_m))) {
            v_init = append(2743013, v_init, num(0L));
            v_i = plus(2744019, v_i, num(1L));
        }
        v_ctx = record("y", v_y, "bigx", v_bigx, "p", v_p, "kcat", v_kcat);
        v_res = StatsOptimization.optimize(FN__mnl_negll, v_init, record("max_iter", num(20000L), "tol", pow(2747066, num(10L), num(-10L))), v_ctx);
        if (truth(2748009, isUnknown(2748012, v_res))) {
            return UNKNOWN;
        }
        v_prm = get(2751018, v_res, "params");
        v_loglik = minus(2752020, num(0L), get(2752025, v_res, "value"));
        v_cov = StatsRegression.helperMleCov(FN__mnl_negll, v_prm, v_ctx);
        v_coefs = array();
        v_allse = array();
        v_allz = array();
        v_allp = array();
        v_c = num(0L);
        while (truth(2759009, less(2759017, v_c, minus(2759024, v_kcat, num(1L))))) {
            v_brow = array();
            v_srow = array();
            v_zrow = array();
            v_prow = array();
            v_j = num(0L);
            while (truth(2765013, less(2765021, v_j, v_p))) {
                v_idx = plus(2766029, times(2766025, v_c, v_p), v_j);
                v_brow = append(2767017, v_brow, get(2767033, v_prm, v_idx));
                v_se = UNKNOWN;
                v_zv = UNKNOWN;
                v_pv = UNKNOWN;
                if (truth(2771017, not(2771020, isUnknown(2771024, v_cov)))) {
                    v_v = get(2772033, get(2772028, v_cov, v_idx), v_idx);
                    if (truth(2773021, atLeast(2773026, v_v, num(0L)))) {
                        v_se = sqrt(2774030, v_v);
                        if (truth(2775025, greater(2775031, v_se, num(0L)))) {
                            v_zv = divide(2776043, get(2776037, v_prm, v_idx), v_se);
                            v_pv = times(2777036, num(2L), minus(2777041, num(1L), StatsDistributions.helperNormCdfStd(abs(2777057, v_zv))));
                        }
                    }
                }
                v_srow = append(2781017, v_srow, v_se);
                v_zrow = append(2782017, v_zrow, v_zv);
                v_prow = append(2783017, v_prow, v_pv);
                v_j = plus(2784023, v_j, num(1L));
            }
            v_coefs = append(2786013, v_coefs, v_brow);
            v_allse = append(2787013, v_allse, v_srow);
            v_allz = append(2788013, v_allz, v_zrow);
            v_allp = append(2789013, v_allp, v_prow);
            v_c = plus(2790019, v_c, num(1L));
        }
        v_aic = minus(2792021, times(2792017, num(2L), v_m), times(2792025, num(2L), v_loglik));
        v_bic = minus(2793026, times(2793022, log(2793015, v_n), v_m), times(2793030, num(2L), v_loglik));
        v_nullll = StatsRegression.helperCatNullLl(v_y, v_kcat);
        v_pseudo = UNKNOWN;
        if (truth(2796009, unequal(2796019, v_nullll, num(0L)))) {
            v_pseudo = minus(2797024, num(1L), divide(2797033, v_loglik, v_nullll));
        }
        return record("coefficients", v_coefs, "std_errors", v_allse, "z_values", v_allz, "p_values", v_allp, "log_likelihood", v_loglik, "null_log_likelihood", v_nullll, "pseudo_r2", v_pseudo, "aic", v_aic, "bic", v_bic, "n", v_n, "converged", get(2799202, v_res, "converged"));
    }

}
