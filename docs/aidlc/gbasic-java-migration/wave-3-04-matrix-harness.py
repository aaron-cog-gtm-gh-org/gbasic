#!/usr/bin/env python3
"""
Generate and execute the native gBASIC value-type comparison matrix across every
input position (including nested fields) of stdlib/deposits.bas and stdlib/credit.bas
plus GbOps primitives, writing exact native expectations to
java/src/test/resources/wave-3-04-native-matrix.tsv.
"""
import concurrent.futures
import json
import os
import subprocess
import sys
import tempfile
from pathlib import Path

import wave_3_04_independent_sweep as independent

REPO = Path(__file__).resolve().parents[3]
GBASIC = str(Path(os.environ.get("GBASIC", REPO / "gbasic")).resolve())
OUT_TSV = REPO / "java/src/test/resources/wave-3-04-native-matrix.tsv"

# 13 gBASIC value types (plus "missing" for record fields)
VALUES = [
    ("unknown", "unknown"),
    ("nothing", "nothing"),
    ("bool", "true"),
    ("int0", "0"),
    ("int5", "5"),
    ("decimal", "1.5"),
    ("binary64", "1.5 * 1e0"),
    ("wide_int", "2147483648"),
    ("string", '"bad"'),
    ("money_usd", 'v_usd'),
    ("money_eur", 'v_eur'),
    ("date", 'v_date'),
    ("array", "[]"),
    ("record", "{}"),
]

PREAMBLE = """
load deposits
load credit
load lending
v_usd {USD}= "50.00"
v_eur {EUR}= "50.00"
v_date {date}= "2026-01-15"
d_open {date}= "2026-01-01"
d_in {date}= "2026-01-10"
d_cred {date}= "2026-01-31"
d_after {date}= "2026-02-10"
d_thru {date}= "2026-02-15"
d_due1 {date}= "2026-02-01"
d_due2 {date}= "2026-03-01"
d_asof {date}= "2026-04-01"
d_m2 {date}= "2026-05-01"
m_1000 {USD}= "1000.00"
m_50 {USD}= "50.00"
m_500 {USD}= "500.00"
m_0 {USD}= "0.00"
m_10000 {USD}= "10000.00"
"""

def build_cases():
    """Return list of (case_id, target, field_path, val_name, gb_snippet)."""
    cases = []

    def add_field_cases(prefix, target, field_path, template_with_val, template_missing=None):
        if template_missing is not None:
            cases.append((f"{prefix}.{field_path}=missing", target, field_path, "missing", template_missing))
        for vname, vexpr in VALUES:
            cases.append((f"{prefix}.{field_path}={vname}", target, field_path, vname,
                          template_with_val.replace("__VAL__", vexpr)))

    # --- 1. deposits.account ---
    add_field_cases("dep_account", "deposits.account", "spec",
        'r = deposits.account(__VAL__)\nprint string(r["balance"])')
    for f in ["opened", "balance", "rate", "day_count", "balance_method", "crediting"]:
        base = {
            "opened": "d_open", "balance": "m_1000", "rate": "0.05",
            "day_count": '"actual/365"', "balance_method": '"daily"', "crediting": "30"
        }
        def rec_expr(override=None, omit=None):
            parts = []
            for k, v in base.items():
                if k == omit:
                    continue
                parts.append(f"{k}: {override if k == f and override is not None else v}")
            return "{ " + ", ".join(parts) + " }"
        add_field_cases("dep_account", "deposits.account", f"spec.{f}",
            f'r = deposits.account({rec_expr("__VAL__")})\nprint string(r["balance"])',
            f'r = deposits.account({rec_expr(omit=f)})\nprint string(r["balance"])')

    # --- 2. deposits.apply (top-level + acct fields + events at in-period, crediting-date, post-crediting) ---
    mk_acct = 'acct = deposits.account({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30 })'
    print_apply = 'print string(r["balance"]) + "|" + string(r["credited"]) + "|" + string(r["accrued"]) + "|" + string(r["available"])'

    add_field_cases("dep_apply", "deposits.apply", "acct",
        f'r = deposits.apply(__VAL__, [], d_cred)\n{print_apply}')
    add_field_cases("dep_apply", "deposits.apply", "events",
        f'{mk_acct}\nr = deposits.apply(acct, __VAL__, d_cred)\n{print_apply}')
    add_field_cases("dep_apply", "deposits.apply", "through",
        f'{mk_acct}\nr = deposits.apply(acct, [], __VAL__)\n{print_apply}')

    # Raw acct fields passed directly to apply
    acct_base = {
        "opened": "d_open", "balance": "m_1000", "rate": "0.05",
        "day_count": '"actual/365"', "balance_method": '"daily"', "crediting": "30"
    }
    for f in ["opened", "balance", "rate", "day_count", "balance_method", "crediting"]:
        def a_rec(override=None, omit=None):
            parts = []
            for k, v in acct_base.items():
                if k == omit:
                    continue
                parts.append(f"{k}: {override if k == f and override is not None else v}")
            return "{ " + ", ".join(parts) + " }"
        add_field_cases("dep_apply", "deposits.apply", f"acct.{f}",
            f'r = deposits.apply({a_rec("__VAL__")}, [], d_cred)\n{print_apply}',
            f'r = deposits.apply({a_rec(omit=f)}, [], d_cred)\n{print_apply}')

    # Event row & nested fields at 3 placements: in-period (d_in, through=d_cred), on crediting date (d_cred, through=d_cred), post-crediting (d_after, through=d_thru)
    for tag, ev_date, thru_date in [
        ("ev_in", "d_in", "d_cred"),
        ("ev_cred", "d_cred", "d_cred"),
        ("ev_post", "d_after", "d_thru"),
    ]:
        add_field_cases(f"dep_apply_{tag}", "deposits.apply", f"{tag}.row",
            f'{mk_acct}\nr = deposits.apply(acct, [__VAL__], {thru_date})\n{print_apply}')
        add_field_cases(f"dep_apply_{tag}", "deposits.apply", f"{tag}.on",
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: __VAL__, kind: "deposit", amount: m_50 }}], {thru_date})\n{print_apply}',
            f'{mk_acct}\nr = deposits.apply(acct, [{{ kind: "deposit", amount: m_50 }}], {thru_date})\n{print_apply}')
        add_field_cases(f"dep_apply_{tag}", "deposits.apply", f"{tag}.kind",
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, kind: __VAL__, amount: m_50 }}], {thru_date})\n{print_apply}',
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, amount: m_50 }}], {thru_date})\n{print_apply}')
        add_field_cases(f"dep_apply_{tag}", "deposits.apply", f"{tag}.dep_amount",
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, kind: "deposit", amount: __VAL__ }}], {thru_date})\n{print_apply}',
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, kind: "deposit" }}], {thru_date})\n{print_apply}')
        add_field_cases(f"dep_apply_{tag}", "deposits.apply", f"{tag}.wd_amount",
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, kind: "withdrawal", amount: __VAL__ }}], {thru_date})\n{print_apply}',
            f'{mk_acct}\nr = deposits.apply(acct, [{{ on: {ev_date}, kind: "withdrawal" }}], {thru_date})\n{print_apply}')

    # --- 3. deposits.tiered_rate ---
    tiers_ok = '[{ from: m_0, rate: 0.01 }, { from: m_1000, rate: 0.05 }]'
    add_field_cases("dep_trate", "deposits.tiered_rate", "tiers",
        'print string(deposits.tiered_rate(__VAL__, m_500, "whole"))')
    add_field_cases("dep_trate", "deposits.tiered_rate", "balance",
        f'print string(deposits.tiered_rate({tiers_ok}, __VAL__, "whole"))')
    add_field_cases("dep_trate", "deposits.tiered_rate", "mode",
        f'print string(deposits.tiered_rate({tiers_ok}, m_500, __VAL__))')
    add_field_cases("dep_trate", "deposits.tiered_rate", "tiers[0]",
        'print string(deposits.tiered_rate([__VAL__], m_500, "whole"))')
    add_field_cases("dep_trate", "deposits.tiered_rate", "tiers[0].from",
        'print string(deposits.tiered_rate([{ from: __VAL__, rate: 0.01 }], m_500, "whole"))',
        'print string(deposits.tiered_rate([{ rate: 0.01 }], m_500, "whole"))')
    add_field_cases("dep_trate", "deposits.tiered_rate", "tiers[0].rate",
        'print string(deposits.tiered_rate([{ from: m_0, rate: __VAL__ }], m_500, "whole"))',
        'print string(deposits.tiered_rate([{ from: m_0 }], m_500, "whole"))')

    # --- 4. deposits.tiered_interest ---
    add_field_cases("dep_tint", "deposits.tiered_interest", "tiers",
        'print string(deposits.tiered_interest(__VAL__, m_1000, d_open, d_cred, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "balance",
        f'print string(deposits.tiered_interest({tiers_ok}, __VAL__, d_open, d_cred, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "start",
        f'print string(deposits.tiered_interest({tiers_ok}, m_1000, __VAL__, d_cred, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "finish",
        f'print string(deposits.tiered_interest({tiers_ok}, m_1000, d_open, __VAL__, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "convention",
        f'print string(deposits.tiered_interest({tiers_ok}, m_1000, d_open, d_cred, __VAL__))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "tiers[0]",
        'print string(deposits.tiered_interest([__VAL__], m_1000, d_open, d_cred, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "tiers[0].from",
        'print string(deposits.tiered_interest([{ from: __VAL__, rate: 0.01 }], m_1000, d_open, d_cred, "actual/365"))',
        'print string(deposits.tiered_interest([{ rate: 0.01 }], m_1000, d_open, d_cred, "actual/365"))')
    add_field_cases("dep_tint", "deposits.tiered_interest", "tiers[0].rate",
        'print string(deposits.tiered_interest([{ from: m_0, rate: __VAL__ }], m_1000, d_open, d_cred, "actual/365"))',
        'print string(deposits.tiered_interest([{ from: m_0 }], m_1000, d_open, d_cred, "actual/365"))')

    # --- 5. deposits.certificate / matures / redeem ---
    mk_cert = 'cert = deposits.certificate({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, term_days: 90, penalty_days: 30 })'
    add_field_cases("dep_cert", "deposits.certificate", "spec",
        'r = deposits.certificate(__VAL__)\nprint string(r["term_days"])')
    add_field_cases("dep_cert", "deposits.certificate", "spec.term_days",
        'r = deposits.certificate({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, term_days: __VAL__, penalty_days: 30 })\nprint string(r["term_days"])',
        'r = deposits.certificate({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, penalty_days: 30 })\nprint string(r["term_days"])')
    add_field_cases("dep_cert", "deposits.certificate", "spec.penalty_days",
        'r = deposits.certificate({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, term_days: 90, penalty_days: __VAL__ })\nprint string(r["penalty_days"])',
        'r = deposits.certificate({ opened: d_open, balance: m_1000, rate: 0.05, day_count: "actual/365", balance_method: "daily", crediting: 30, term_days: 90 })\nprint string(r["penalty_days"])')

    add_field_cases("dep_matures", "deposits.matures", "cert",
        'print string(deposits.matures(__VAL__))')
    add_field_cases("dep_matures", "deposits.matures", "cert.opened",
        'print string(deposits.matures({ opened: __VAL__, term_days: 90 }))',
        'print string(deposits.matures({ term_days: 90 }))')
    add_field_cases("dep_matures", "deposits.matures", "cert.term_days",
        'print string(deposits.matures({ opened: d_open, term_days: __VAL__ }))',
        'print string(deposits.matures({ opened: d_open }))')

    print_redeem = 'print string(r["proceeds"]) + "|" + string(r["early"]) + "|" + string(r["principal_reduced"])'
    add_field_cases("dep_redeem", "deposits.redeem", "cert",
        f'r = deposits.redeem(__VAL__, d_cred)\n{print_redeem}')
    add_field_cases("dep_redeem", "deposits.redeem", "as_of",
        f'{mk_cert}\nr = deposits.redeem(cert, __VAL__)\n{print_redeem}')
    cert_base = {
        "opened": "d_open", "balance": "m_1000", "rate": "0.05",
        "day_count": '"actual/365"', "term_days": "90", "penalty_days": "30"
    }
    for f in ["opened", "balance", "rate", "day_count", "term_days", "penalty_days"]:
        def c_rec(override=None, omit=None):
            parts = []
            for k, v in cert_base.items():
                if k == omit:
                    continue
                parts.append(f"{k}: {override if k == f and override is not None else v}")
            return "{ " + ", ".join(parts) + " }"
        add_field_cases("dep_redeem", "deposits.redeem", f"cert.{f}",
            f'r = deposits.redeem({c_rec("__VAL__")}, d_cred)\n{print_redeem}',
            f'r = deposits.redeem({c_rec(omit=f)}, d_cred)\n{print_redeem}')

    # --- 6. credit.bucket ---
    add_field_cases("cr_bucket", "credit.bucket", "unpaid",
        'print string(credit.bucket(__VAL__, d_asof, "mba"))')
    add_field_cases("cr_bucket", "credit.bucket", "unpaid[0]",
        'print string(credit.bucket([__VAL__], d_asof, "mba"))')
    add_field_cases("cr_bucket", "credit.bucket", "as_of",
        'print string(credit.bucket([d_due1], __VAL__, "mba"))')
    add_field_cases("cr_bucket", "credit.bucket", "method",
        'print string(credit.bucket([d_due1], d_asof, __VAL__))')

    # --- 7. credit.check ---
    add_field_cases("cr_check", "credit.check", "tbl",
        'print string(credit.check(__VAL__))')
    add_field_cases("cr_check", "credit.check", "tbl[0]",
        'print string(credit.check([__VAL__]))')
    row_base = {"id": '"L1"', "opened": "d_open", "as_of": "d_asof", "status": '"current"'}
    for f in ["id", "opened", "as_of", "status"]:
        def r_rec(override=None, omit=None):
            parts = []
            for k, v in row_base.items():
                if k == omit:
                    continue
                parts.append(f"{k}: {override if k == f and override is not None else v}")
            return "{ " + ", ".join(parts) + " }"
        add_field_cases("cr_check", "credit.check", f"tbl[0].{f}",
            f'print string(credit.check([{r_rec("__VAL__")}]))',
            f'print string(credit.check([{r_rec(omit=f)}]))')

    # --- 8. credit.migration & credit.roll_rates ---
    good_tbl = '[{ id: "L1", opened: d_open, as_of: d_asof, status: "current", balance: m_1000 }, { id: "L1", opened: d_open, as_of: d_m2, status: "dpd_30", balance: m_1000 }]'
    add_field_cases("cr_mig", "credit.migration", "tbl",
        'r = credit.migration(__VAL__, d_asof, d_m2)\nprint string(r["from_count"])')
    add_field_cases("cr_mig", "credit.migration", "from_date",
        f'r = credit.migration({good_tbl}, __VAL__, d_m2)\nprint string(r["from_count"])')
    add_field_cases("cr_mig", "credit.migration", "to_date",
        f'r = credit.migration({good_tbl}, d_asof, __VAL__)\nprint string(r["from_count"])')

    # --- 9. credit.vintage ---
    add_field_cases("cr_vint", "credit.vintage", "tbl",
        'r = credit.vintage(__VAL__, { basis: "original" })\nprint string(count(r["cohorts"]))')
    add_field_cases("cr_vint", "credit.vintage", "spec",
        f'r = credit.vintage({good_tbl}, __VAL__)\nprint string(count(r["cohorts"]))')
    add_field_cases("cr_vint", "credit.vintage", "spec.basis",
        f'r = credit.vintage({good_tbl}, {{ basis: __VAL__ }})\nprint string(count(r["cohorts"]))',
        f'r = credit.vintage({good_tbl}, {{}})\nprint string(count(r["cohorts"]))')
    add_field_cases("cr_vint", "credit.vintage", "spec.bad",
        f'r = credit.vintage({good_tbl}, {{ basis: "original", bad: __VAL__ }})\nprint string(count(r["cohorts"]))')
    add_field_cases("cr_vint", "credit.vintage", "spec.cohort_by",
        f'r = credit.vintage({good_tbl}, {{ basis: "original", cohort_by: __VAL__ }})\nprint string(count(r["cohorts"]))')

    # --- 10. credit.losses ---
    co_tbl = '[{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", balance: m_1000, recovery: m_50 }]'
    add_field_cases("cr_loss", "credit.losses", "tbl",
        'r = credit.losses(__VAL__, {})\nprint string(r["count"])')
    add_field_cases("cr_loss", "credit.losses", "spec",
        f'r = credit.losses({co_tbl}, __VAL__)\nprint string(r["count"])')
    add_field_cases("cr_loss", "credit.losses", "spec.cohort_by",
        f'r = credit.losses({co_tbl}, {{ cohort_by: __VAL__ }})\nprint string(r["count"])')
    add_field_cases("cr_loss", "credit.losses", "tbl[0].balance",
        'r = credit.losses([{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", balance: __VAL__, recovery: m_50 }], {})\nprint string(r["gross"]) + "|" + string(r["net"])',
        'r = credit.losses([{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", recovery: m_50 }], {})\nprint string(r["gross"]) + "|" + string(r["net"])')
    add_field_cases("cr_loss", "credit.losses", "tbl[0].recovery",
        'r = credit.losses([{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", balance: m_1000, recovery: __VAL__ }], {})\nprint string(r["gross"]) + "|" + string(r["net"])',
        'r = credit.losses([{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", balance: m_1000 }], {})\nprint string(r["gross"]) + "|" + string(r["net"])')
    add_field_cases("cr_loss_rec", "credit.losses", "row2.recovery",
        'r = credit.losses([{ id: "L1", opened: d_open, as_of: d_asof, status: "charged_off", balance: m_1000 }, { id: "L1", opened: d_open, as_of: d_m2, status: "charged_off", balance: m_1000, recovery: __VAL__ }], {})\nprint string(r["by_cohort"]["2026-01"]["net"])')

    # --- 11. credit.observe ---
    mk_loan = 'ln = lending.loan({ principal: m_10000, rate: 0.06, term: 12, periods_per_year: 12, opened: d_open, basis: "amortized", waterfall: "fees_interest_principal", day_count: "actual/365" })'
    add_field_cases("cr_obs", "credit.observe", "book",
        'r = credit.observe(__VAL__, [d_asof], "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "dates",
        f'{mk_loan}\nr = credit.observe([{{ id: "L1", loan: ln }}], __VAL__, "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "dates[0]",
        f'{mk_loan}\nr = credit.observe([{{ id: "L1", loan: ln }}], [__VAL__], "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "method",
        f'{mk_loan}\nr = credit.observe([{{ id: "L1", loan: ln }}], [d_asof], __VAL__)\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "book[0]",
        'r = credit.observe([__VAL__], [d_asof], "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "book[0].id",
        f'{mk_loan}\nr = credit.observe([{{ id: __VAL__, loan: ln }}], [d_asof], "mba")\nprint string(count(r))',
        f'{mk_loan}\nr = credit.observe([{{ loan: ln }}], [d_asof], "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "book[0].loan",
        'r = credit.observe([{ id: "L1", loan: __VAL__ }], [d_asof], "mba")\nprint string(count(r))',
        'r = credit.observe([{ id: "L1" }], [d_asof], "mba")\nprint string(count(r))')
    add_field_cases("cr_obs", "credit.observe", "book[0].events",
        f'{mk_loan}\nr = credit.observe([{{ id: "L1", loan: ln, events: __VAL__ }}], [d_asof], "mba")\nprint string(count(r))')
    # Nested loan fields passed directly into observe
    loan_base = {
        "principal": "m_10000", "rate": "0.06", "term": "12", "periods_per_year": "12",
        "opened": "d_open", "basis": '"amortized"',
        "waterfall": '"fees_interest_principal"', "day_count": '"actual/365"'
    }
    for f in ["periods_per_year", "opened", "term", "principal"]:
        def l_rec(override=None, omit=None):
            parts = []
            for k, v in loan_base.items():
                if k == omit:
                    continue
                parts.append(f"{k}: {override if k == f and override is not None else v}")
            return "{ " + ", ".join(parts) + " }"
        add_field_cases("cr_obs", "credit.observe", f"book[0].loan.{f}",
            f'r = credit.observe([{{ id: "L1", loan: {l_rec("__VAL__")} }}], [d_asof], "mba")\nprint string(count(r))',
            f'r = credit.observe([{{ id: "L1", loan: {l_rec(omit=f)} }}], [d_asof], "mba")\nprint string(count(r))')

    return cases

def run_one(case):
    case_id, target, field_path, val_name, snippet = case
    code = PREAMBLE + "\n" + snippet + "\n"
    with tempfile.NamedTemporaryFile("w", suffix=".bas", delete=False) as f:
        f.write(code)
        path = f.name
    try:
        try:
            p = subprocess.run(
                [GBASIC, "--json-diagnostics", path],
                env={**os.environ, "GBASIC_PATH": str(REPO / "stdlib")},
                capture_output=True,
                text=True,
                timeout=30,
            )
        except subprocess.TimeoutExpired:
            return (case_id, target, field_path, val_name, "TIMEOUT", "0", "", "0", "0", "timeout")
        if p.returncode == 0:
            out = p.stdout.strip().replace("\t", " ").replace("\n", "\\n")
            return (case_id, target, field_path, val_name, "OK", "0", "", "0", "0", out)
        # Parse last JSON diagnostic line
        err_lines = [ln for ln in p.stderr.splitlines() if ln.strip().startswith("{")]
        if err_lines:
            d = json.loads(err_lines[-1])
            src = d.get("path", "")
            # Normalize to repo-relative stdlib/... if under repo
            repo_prefix = str(REPO) + "/"
            if src.startswith(repo_prefix):
                src = src[len(repo_prefix):]
            if src == path:
                src = "<caller>"
            return (
                case_id, target, field_path, val_name, "ERR",
                str(d.get("subcode", "")),
                src,
                str(d.get("start", {}).get("line", 0)),
                str(d.get("start", {}).get("column", 0)),
                d.get("message", "").replace("\t", " ").replace("\n", "\\n"),
            )
        return (case_id, target, field_path, val_name, "RAW_ERR", str(p.returncode), "", "0", "0",
                p.stderr.strip().replace("\t", " ").replace("\n", "\\n"))
    finally:
        os.unlink(path)

def main():
    cases = build_cases()
    print(f"Running {len(cases)} native gBASIC probes...", file=sys.stderr)
    with concurrent.futures.ThreadPoolExecutor(max_workers=min(16, (os.cpu_count() or 4) * 2)) as ex:
        results = list(ex.map(run_one, cases))
        results.extend(ex.map(lambda case: independent.capture(case, GBASIC, REPO), independent.build_cases()))
    OUT_TSV.parent.mkdir(parents=True, exist_ok=True)
    with open(OUT_TSV, "w", encoding="utf-8") as f:
        f.write("case_id\ttarget\tfield_path\tval_name\tkind\tcode\tsource\tline\tcol\tpayload\texit\tstdout_base64\targuments\n")
        for row in results:
            f.write("\t".join(row) + "\n")
    ok_n = sum(1 for r in results if r[4] == "OK")
    err_n = sum(1 for r in results if r[4] == "ERR")
    raw_n = sum(1 for r in results if r[4] == "RAW_ERR")
    print(f"Wrote {len(results)} rows to {OUT_TSV} (OK={ok_n}, ERR={err_n}, RAW_ERR={raw_n})", file=sys.stderr)

if __name__ == "__main__":
    main()
