"""Capture native apply/payoff behavior for one mutated input at a time."""

from base64 import b64encode
from concurrent.futures import ThreadPoolExecutor
from itertools import product
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory


ROOT = Path(__file__).resolve().parents[1]
TARGET = ROOT / "java/src/test/resources/lending-cookbook/apply_matrix.tsv"
TYPES = {
    "missing": None,
    "nothing": "nothing",
    "unknown": "unknown",
    "string": '"invalid"',
    "integer": "100",
    "decimal": "0.12500000000000001",
    "binary64": "1.25e-1",
    "usd": '({USD}"25.00")',
    "eur": '({EUR}"25.00")',
    "array": "[1, 2]",
    "record": "{ sample: 1 }",
    "date": "opened",
    "boolean": "true",
    "duration": "1 day",
    "wide53": "9007199254740993",
    "wide63": "9223372036854775808",
    "wide64": "18446744073709551616",
}
LOAN = {
    "principal": 'principal',
    "rate": "0.12",
    "term": "12",
    "opened": "opened",
    "basis": '"amortized"',
    "waterfall": '"fees_interest_principal"',
    "day_count": '"actual/365"',
    "periods_per_year": "12",
}


def record(fields):
    return "{ " + ", ".join(f"{k}: {v}" for k, v in fields.items() if v is not None) + " }"


def program(mode, field, typename):
    if mode.startswith("public-"):
        return public_program(mode.removeprefix("public-"), field, typename)
    loan = LOAN.copy()
    kind = mode.removeprefix("event-").removesuffix("-next") if mode.startswith("event-") else "fee"
    if mode == "loan-payment":
        kind = "payment"
    row = {"on": "event_on", "kind": json.dumps(kind), "amount": "payment"}
    quote_on = "quote_on"
    events = None
    value = TYPES[typename]
    if mode == "loan-empty":
        events = "[]"
    if mode == "loan-daily":
        loan["basis"] = '"daily_simple"'
        row.update(kind='"rate_change"', amount="0.10")
    if mode.startswith("loan-"):
        loan[field] = value
    elif mode.startswith("event-"):
        row[field] = value
    elif mode in ("row", "row-opened-nothing"):
        if mode == "row-opened-nothing":
            loan["opened"] = "nothing"
        events = f"[{value or 'unknown'}]"
    elif mode == "as_of":
        quote_on = value or "unknown"
    if events is None:
        followup = ', { on: quote_on, kind: "fee", amount: payment }' if mode.endswith("-next") else ""
        events = f"[{record(row)}{followup}]"
    return f'''program main()
  load lending
  principal {{USD}}= "10000.00"
  payment {{USD}}= "25.00"
  opened {{date}}= "2026-01-01"
  event_on {{date}}= "2026-02-01"
  quote_on {{date}}= "2026-03-10"
  l = {record(loan)}
  rows = {events}
  st = lending.apply(l, rows, true)
  print string(st)
  q = lending.payoff(l, rows, {quote_on})
  print string(q)
end program
'''


def public_program(function, field, typename):
    value = TYPES[typename]
    loan = LOAN.copy()
    row = {"on": "event_on", "kind": '"payment"', "amount": "payment"}
    accounts = dict(receivable='"AR"', cash='"CASH"', interest_income='"INT"', fee_income='"FEE"')
    chart = dict(AR="{ code: \"AR\", name: \"AR\", kind: \"asset\", side: \"debit\" }",
                 CASH="true", INT="true", FEE="true")
    whole = value or "unknown"
    if field.startswith("loan."):
        loan[field[5:]] = value
        if function == "schedule" and field == "loan.term" and typename.startswith("wide"):
            loan["principal"] = "nothing"
    if field.startswith("row."):
        row[field[4:]] = value
    if field.startswith("accounts."):
        accounts[field[9:]] = value
    if field.startswith("chart.AR."):
        chart["AR"] = record(dict(code='"AR"', name='"AR"', kind='"asset"', side='"debit"')
                             | {field[9:]: value})
    elif field.startswith("chart."):
        chart[field[6:]] = value
    args = {
        "loan": whole if field == "loan" else record(loan),
        "events": whole if field == "events" else f"[{whole if field == 'row' else record(row)}]",
        "history": whole if field == "history" else "true",
        "as_of": whole if field == "as_of" else "quote_on",
        "accounts": whole if field == "accounts" else record(accounts),
        "chart": whole if field == "chart" else record(chart),
        "first": whole if field == "first" else "principal",
        "second": whole if field == "second" else "payment",
    }
    params = ", ".join(args[key] for key in PUBLIC_ARGS[function])
    return f'''program main()
  load lending
  principal {{USD}}= "10000.00"
  payment {{USD}}= "25.00"
  opened {{date}}= "2026-01-01"
  event_on {{date}}= "2026-02-01"
  quote_on {{date}}= "2026-03-10"
  print string(lending.{function}({params}))
end program
'''


PUBLIC_ARGS = {
    "loan": ("loan",),
    "period_rate": ("loan",),
    "payment": ("loan",),
    "schedule": ("loan",),
    "apply": ("loan", "events", "history"),
    "payoff": ("loan", "events", "as_of"),
    "entries": ("chart", "loan", "events", "accounts"),
    **dict.fromkeys(("ltv", "dti", "payment_to_income", "dscr"), ("first", "second")),
}


def public_fields(args):
    nested = {
        "loan": tuple(f"loan.{key}" for key in LOAN),
        "events": ("row", "row.on", "row.kind", "row.amount"),
        "accounts": ("accounts.receivable", "accounts.cash", "accounts.interest_income", "accounts.fee_income"),
        "chart": ("chart.AR", "chart.CASH", "chart.INT", "chart.FEE",
                  "chart.AR.code", "chart.AR.name", "chart.AR.kind", "chart.AR.side"),
    }
    return [field for arg in args for field in (arg, *nested.get(arg, ()))]


def capture(case, folder):
    src = folder / ("-".join(case) + ".gbas")
    src.write_text(program(*case), encoding="utf-8")
    env = {**os.environ, "GBASIC_PATH": "stdlib"}
    run = subprocess.run(["./gbasic", str(src)], cwd=ROOT, env=env, capture_output=True, timeout=15)
    if run.returncode not in (0, 1):
        raise RuntimeError(f"{case}: unexpected exit {run.returncode}: {run.stderr!r}")
    diagnostic = ["", "", "", "", ""]
    if run.returncode:
        structured = subprocess.run(["./gbasic", "--json-diagnostics", str(src)],
                                    cwd=ROOT, env=env, capture_output=True, check=False)
        detail, = map(json.loads, structured.stderr.splitlines())
        if detail["code"] != "GB_DIAG_RUNTIME_ERROR" or not detail["path"].startswith("stdlib/"):
            raise RuntimeError(f"{case}: unexpected diagnostic {detail}")
        diagnostic = [str(detail["subcode"]), detail["path"], str(detail["start"]["line"]),
                      str(detail["start"]["column"]), detail["message"]]
    stderr = run.stderr.replace(os.fsencode(src), b"<matrix caller>")
    encoded = [b64encode(stream).decode("ascii") if stream else "-" for stream in (run.stdout, stderr)]
    return "\t".join((*case, str(run.returncode), *diagnostic, *encoded))


def main():
    types = tuple(TYPES)
    cases = [
        *product(("loan-empty", "loan-fee", "loan-payment", "loan-daily"), LOAN, types),
        *product(("event-payment", "event-fee", "event-rate_change"), ("on", "kind", "amount"), types),
        *product(("event-rate_change-next",), ("amount",), types),
        *product(("row", "as_of"), ("value",), types[1:]),
        ("row-opened-nothing", "value", "integer"),
        *((f"public-{fn}", field, typ) for fn, args in PUBLIC_ARGS.items()
          for field in public_fields(args) for typ in types),
    ]
    with TemporaryDirectory() as tmp, ThreadPoolExecutor(max_workers=8) as executor:
        lines = list(executor.map(lambda case: capture(case, Path(tmp)), cases))
    TARGET.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Captured {len(lines)} native apply/payoff cases")


if __name__ == "__main__":
    main()
