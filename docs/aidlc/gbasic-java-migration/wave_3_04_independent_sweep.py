"""Capture the independent PR #61 field sweep and combined inputs from native."""

import base64
import json
import os
import subprocess
import tempfile
from pathlib import Path

X = object()


def lit(native, wire):
    return native, wire


def str_(text):
    return lit(json.dumps(text), json.dumps(text))


def num(text):
    return lit(text, text)


def render(value, mutation, wire=False, missing=False):
    if value is X:
        return mutation[wire]
    if isinstance(value, dict):
        fields = (json.dumps(k) + ":" + render(v, mutation, wire, missing)
                  for k, v in value.items() if not (missing and v is X))
        return "{" + ",".join(fields) + "}"
    if isinstance(value, list):
        return "[" + ",".join(render(v, mutation, wire, missing) for v in value) + "]"
    return value[wire]
opened, end, later = (lit(name, json.dumps({"$date": date})) for name, date in (
    ("opened", "2026-01-01"), ("ended", "2026-01-02"), ("later", "2026-01-03")))
usd, eur = (lit(name, json.dumps({"$money": [ccy, amount]})) for name, ccy, amount in (
    ("usd", "USD", "100.00"), ("eur", "EUR", "12.34")))
acct = dict(opened=opened,balance=usd,rate=num("0.12"),day_count=str_("actual/365"),balance_method=str_("daily"),crediting=num("30"))
cert = dict(acct,term_days=num("180"),penalty_days=num("90"))
loan = dict(principal=usd,opened=opened,rate=num("0.12"),term=num("12"),basis=str_("amortized"),waterfall=str_("fees_interest_principal"),day_count=str_("actual/365"),periods_per_year=num("12"))
event = dict(on=end,kind=str_("deposit"),amount=usd)
levent = dict(on=end,kind=str_("fee"),amount=usd)
row = dict(id=str_("L1"),opened=opened,as_of=end,status=str_("charged_off"),balance=usd)
recovery = dict(row,as_of=later,recovery=usd)
tier = dict(rate=num("0.02"), **{"from":lit("zero", '{"$money":["USD","0.00"]}')})
vintage = dict(bad=[str_("charged_off")],basis=str_("original"),cohort_by=str_("month"))

cases = {}
def case(k, module, native, *args, modes=None):
    cases[k]=(module, native, args, modes)

def each(fields,name,module,native,base,tail=(),pack=lambda x:x):
    for k in fields:
        case(f"{name}.{k}",module,native,pack(dict(base,**{k:X})),*tail)

case("account.spec","deposits","account",X)
each(acct,"account","deposits","account",acct)
case("apply.events","deposits","apply",acct,X,later)
case("apply.event","deposits","apply",acct,[X],later)
case("apply.through","deposits","apply",acct,[event],X)
each(acct,"apply","deposits","apply",acct,([event],later))
for k in event:
    case(f"apply.event.{k}","deposits","apply",acct,[dict(event,**{k:X})],later)
case("apply.withdrawal.amount","deposits","apply",acct,[dict(event,kind=str_("withdrawal"),amount=X)],later)
case("tier.tiers","deposits","tiered_rate",X,usd,str_("whole"))
case("tier.mode","deposits","tiered_rate",[tier],usd,X)
case("tier.balance","deposits","tiered_rate",[tier],X,str_("whole"))
each(tier,"tier","deposits","tiered_rate",tier,(usd,str_("whole")),pack=lambda x:[x])
case("interest.tiers","deposits","tiered_interest",X,usd,opened,later,str_("actual/365"))
case("interest.balance","deposits","tiered_interest",[tier],X,opened,later,str_("actual/365"))
case("interest.start","deposits","tiered_interest",[tier],usd,X,later,str_("actual/365"))
case("interest.finish","deposits","tiered_interest",[tier],usd,opened,X,str_("actual/365"))
case("interest.convention","deposits","tiered_interest",[tier],usd,opened,later,X)
each(tier,"interest","deposits","tiered_interest",tier,(usd,opened,later,str_("actual/365")),pack=lambda x:[x])
each(cert,"certificate","deposits","certificate",cert)
case("certificate.spec","deposits","certificate",X)
each(("opened","term_days"),"matures","deposits","matures",cert)
each(("opened","balance","rate","day_count","term_days","penalty_days"),"redeem","deposits","redeem",cert,(end,))
case("redeem.as_of","deposits","redeem",cert,X)

case("bucket.unpaid","credit","bucket",X,end,str_("mba"))
case("bucket.due_date","credit","bucket",[X],end,str_("mba"))
case("bucket.as_of","credit","bucket",[opened],X,str_("mba"))
case("bucket.method","credit","bucket",[opened],end,X)
case("check.table","credit","check",X)
case("check.row","credit","check",[X])
each(("id","opened","as_of","status"),"check","credit","check",row,pack=lambda x:[x])
for na in ("migration", "roll_rates"):
    case(f"{na}.table","credit",na,X,end,later)
    case(f"{na}.from_date","credit",na,[row],X,later)
    case(f"{na}.to_date","credit",na,[row],end,X)
    each(("id","opened","as_of","status"),na,"credit",na,row,(end,later),pack=lambda x:[x])
case("vintage.table","credit","vintage",X,vintage)
case("vintage.spec","credit","vintage",[row],X)
case("vintage.bad_item","credit","vintage",[row],dict(vintage,bad=[X]))
for k in vintage:
    case(f"vintage.{k}","credit","vintage",[row],dict(vintage,**{k:X}))
each(("id","opened","as_of","status"),"vintage.row","credit","vintage",row,(vintage,),pack=lambda x:[x])
case("losses.table","credit","losses",X,{})
case("losses.spec","credit","losses",[row],X)
case("losses.cohort_by","credit","losses",[row],dict(cohort_by=X))
each(("id","opened","as_of","status","balance"),"losses.row","credit","losses",row,({},),pack=lambda x:[x])
case("losses.recovery","credit","losses",[row,dict(recovery,recovery=X)],{})
case("losses.recovery_date","credit","losses",[row,dict(recovery,as_of=X)],{})
book = dict(id=str_("L1"),loan=loan,events=[levent])
case("observe.book","credit","observe",X,[end],str_("mba"))
case("observe.item","credit","observe",[X],[end],str_("mba"))
case("observe.dates","credit","observe",[book],X,str_("mba"))
case("observe.date","credit","observe",[book],[X],str_("mba"))
case("observe.method","credit","observe",[book],[end],X)
each(book,"observe","credit","observe",book,([end],str_("mba")),pack=lambda x:[x])
for k in loan:
    case(f"observe.loan.{k}","credit","observe",[dict(book,loan=dict(loan,**{k:X}))],[end],str_("mba"))
for k in levent:
    case(f"observe.event.{k}","credit","observe",[dict(book,events=[dict(levent,**{k:X})])],[end],str_("mba"))

values = dict(array=lit("[1]", "[1]"),record=lit("{x: 1}", '{"x":1}'),
              string=str_("bad"),usd=usd,eur=eur,nothing=lit("nothing","nothing"),
              unknown=lit("unknown","unknown"),integer=num("12"),decimal=num("1.12500000000000001"),
              binary64=num("1.125e0"),zero_int=num("0"),wide=num("9007199254740993"),missing=lit("unknown","unknown"))
values["date"]=end
basic_setup = '''program main(args)
load deposits
load credit
opened {date}= "2026-01-01"
ended {date}= "2026-01-02"
later {date}= "2026-01-03"
usd {USD}= "100.00"
eur {EUR}= "12.34"
zero {USD}= "0.00"
'''

PAIR_MODES = ("string", "missing", "eur")
case("pair.deposit.large_rate_short_credit", "deposits", "apply",
     dict(acct, rate=X, crediting=num("1")), [event], later, modes=PAIR_MODES)
case("pair.deposit.balance_and_missing_amount", "deposits", "apply",
     dict(acct, balance=str_("start"), crediting=num("1")), [dict(event, amount=X)], end, modes=PAIR_MODES)
case("pair.deposit.opened_and_kind", "deposits", "apply",
     dict(acct, opened=values["nothing"]), [dict(event, kind=X)], end, modes=PAIR_MODES)
case("pair.deposit.next_tier", "deposits", "tiered_interest",
     [tier, dict(tier, rate=str_("bad"), **{"from": X})], usd, opened, later, str_("actual/365"), modes=PAIR_MODES)
case("pair.credit.observe_opened_and_periods", "credit", "observe",
     [dict(book, loan=dict(loan, opened=str_("bad"), periods_per_year=X))], [end], str_("mba"), modes=PAIR_MODES)
case("pair.credit.recovery_and_currency", "credit", "losses",
     [dict(row, balance=eur), dict(recovery, recovery=X)], {}, modes=PAIR_MODES)
case("pair.credit.bad_cohort", "credit", "vintage",
     [row], dict(vintage, cohort_by=X, bad=[usd]), modes=PAIR_MODES)


def build_cases():
    for field, (module, method, args, modes) in cases.items():
        for mode in modes or values:
            missing = mode == "missing"
            mutation = values[mode]
            native_args = ", ".join(render(arg, mutation, missing=missing) for arg in args)
            wire_args = render(list(args), mutation, wire=True, missing=missing)
            target = f"{module}.{method}"
            code = basic_setup + f"x = {mutation[0]}\nprint string({target}({native_args}))\nend program\n"
            yield f"independent.{field}={mode}", target, field, mode, code, wire_args


def capture(case, native, repo):
    case_id, target, field, mode, code, args = case
    with tempfile.TemporaryDirectory() as directory:
        source = Path(directory) / "probe.bas"
        source.write_text(code, encoding="utf-8")
        result = subprocess.run([native, "--json-diagnostics", source], cwd=repo,
                                env={**os.environ, "GBASIC_PATH": "stdlib"},
                                capture_output=True, timeout=30)
    stdout = base64.b64encode(result.stdout).decode("ascii")
    if result.returncode == 0 and not result.stderr:
        return (case_id, target, field, mode, "OK", "0", "", "0", "0", "", "0", stdout, args)
    diagnostics = [json.loads(line) for line in result.stderr.splitlines()]
    if result.returncode != 1 or len(diagnostics) != 1 or diagnostics[0]["code"] != "GB_DIAG_RUNTIME_ERROR":
        raise RuntimeError(f"Unexpected native result for {case_id}: {result}")
    err = diagnostics[0]
    return (case_id, target, field, mode, "ERR", str(err["subcode"]), err["path"],
            str(err["start"]["line"]), str(err["start"]["column"]), err["message"], "1", stdout, args)
