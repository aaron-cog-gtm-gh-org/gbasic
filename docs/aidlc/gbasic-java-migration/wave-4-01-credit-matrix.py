"""Capture source-derived gBASIC cases against copies outside the checkout."""

import argparse
import base64
import concurrent.futures
import copy
import json
import os
from pathlib import Path
import subprocess
from tempfile import TemporaryDirectory

ROOT = Path(__file__).resolve().parents[3]
STEMS = ("01_the_status_table", "02_delinquency", "03_migration",
         "04_roll_rates", "05_vintage", "06_losses")
FOLDER = Path("examples/credit_cookbook")
OUTPUT = ROOT / "java/src/test/resources/wave-4-01-credit-native.tsv"
LIBRARIES = """
  load credit
  load lending
  jan {date}= "2026-01-01"
  feb {date}= "2026-02-01"
  mar {date}= "2026-03-01"
  oct {date}= "2026-10-01"
  nov {date}= "2026-11-01"
  dec {date}= "2026-12-01"
  usd {USD}= "12000.00"
  eur {EUR}= "12000.00"
"""
ATOMS = {
    "unknown": "unknown", "nothing": "nothing", "int": "2", "decnum": "1.99999999999999999",
    "binary64": "2e0", "wide": "2147483648", "wideNeg": "-2147483648",
    "max": "9223372036854775807", "beyond": "9223372036854775808", "string": '"oops"',
    "array": "[]", "record": "{}", "usd": "usd", "eur": "eur", "jan": "jan", "feb": "feb",
    "mar": "mar", "oct": "oct", "nov": "nov", "dec": "dec", "zero": "0", "one": "1",
    "true": "true", "x1": '"X1"', "x2": '"X2"', "other": '"Y"', "q": '"Q"',
    "current": '"current"', "charged": '"charged_off"',
    "rate": "0.09", "periods": "12", "term": "24",
    "big_usd": "big_usd", "billion": "2500000000", "low31": "2147483647",
    "high31": "2147483649", "low53": "9007199254740991", "at53": "9007199254740992",
    "high53": "9007199254740993", "low63": "9223372036854775806",
    "high63": "9223372036854775809", "mba": '"mba"', "ots": '"ots"',
    "original": '"original"', "outstanding": '"outstanding"', "quarter": '"quarter"',
    "daily_simple": '"daily_simple"', "amortized": '"amortized"',
    "waterfall": '"fees_interest_principal"', "day_count": '"30/360"',
    "payment": '"payment"', "fee": '"fee"', "rate_change": '"rate_change"',
    "days": '"days"', "months": '"months"', "month": '"month"', "year": '"year"',
    "small_usd": '{USD}"25.00"',
    "negative_usd": '{USD}"-25.00"',
    "end": '"end"',
    "nan": "(1e308 * 1e308) - (1e308 * 1e308)",
    "positive_inf": "1e308 * 1e308", "negative_inf": "-1e308 * 1e308",
    "negative_zero": "-0e0",
    "loan": 'lending.loan({ principal: usd, rate: 0.09, term: 24, opened: jan, basis: "amortized", waterfall: "fees_interest_principal", day_count: "30/360" })',
}
KINDS = ("unknown", "nothing", "array", "record", "string", "usd", "eur", "int",
         "decnum", "binary64", "wide", "wideNeg", "max", "beyond", "jan", "true")
BIG = {"wide", "max", "beyond"}
ABSENT = object()

UPSTREAM_KINDS = (*KINDS, "zero", "low31", "high31", "billion", "low53", "at53",
                  "high53", "low63", "high63", "big_usd")


def positions(value, path):
    yield path
    if isinstance(value, (dict, list)):
        items = value.items() if isinstance(value, dict) else enumerate(value)
        for key, member in items:
            yield from positions(member, (*path, key))


def upstream_cases():
    loan = dict(principal="usd", rate="rate", term="term", opened="jan", basis="amortized",
                waterfall="waterfall", day_count="day_count", periods_per_year="periods")
    event = dict(on="feb", kind="payment", amount="small_usd")
    second = dict(on="mar", kind="payment", amount="small_usd")
    rows = [dict(id="x1", opened="jan", as_of="feb", status="current"),
            dict(id="x1", opened="jan", as_of="mar", status="charged")]
    losses = [dict(rows[1], balance="usd", recovery="unknown"),
              dict(rows[0], as_of="oct", balance="usd", recovery="small_usd")]
    scopes = (
        ("credit.bucket", [["feb", "mar"], "mar", "ots"]),
        ("credit.check", [rows]),
        ("credit.migration", [rows, "feb", "mar"]),
        ("credit.roll_rates", [rows, "feb", "mar"]),
        ("credit.vintage", [rows, dict(bad=["charged"], basis="original", cohort_by="quarter")]),
        ("credit.losses", [losses, dict(cohort_by="quarter")]),
        ("credit.observe", [[dict(id="x1", loan=loan, events=[event, second])], ["feb", "mar"], "mba"]),
        ("lending.loan", [loan]),
        ("lending.payment", [loan]),
        ("lending.payoff", [loan, [event, second], "oct"]),
        ("dates.between", ["jan", "feb", "months"]),
        ("dates.days_between", ["jan", "feb"]),
    )
    for operation, args in scopes:
        yield (0, operation, "control", args)
        for i, value in enumerate(args):
            for path in positions(value, (i,)):
                for kind in UPSTREAM_KINDS:
                    yield (0, operation, f"{'.'.join(map(str, path))}={kind}", replace(args, path, kind))
                if isinstance(path[-1], str):
                    yield (0, operation, f"{'.'.join(map(str, path))}=missing", replace(args, path, ABSENT))
        if len(args) > 1:
            yield (0, operation, "two-invalid-arguments", replace(replace(args, (0,), "nothing"), (1,), "record"))
    yield (0, "credit.observe", "date-before-event-fields", [[dict(id="x1", loan=loan, events=[{}])], ["jan"], "mba"])
    yield (0, "credit.vintage", "check-before-bad-and-basis", [[{}], dict(bad="nothing", basis="nothing")])
    yield (0, "lending.loan", "missing-field-before-principal-type",
           [replace([dict(loan, principal="record")], (0, "rate"), ABSENT)[0]])
    yield (0, "lending.payoff", "daily-simple-fee-and-rate-change",
           [dict(loan, basis="daily_simple"), [dict(event, kind="fee"), dict(second, kind="rate_change", amount="rate")], "oct"])
    for kind in ("fee", "rate_change"):
        for amount in (*UPSTREAM_KINDS, ABSENT):
            variant = replace([dict(event, kind=kind)], (0, "amount"), amount)[0]
            label = "missing" if amount is ABSENT else amount
            yield (0, "lending.payoff", f"1.0.amount={label}/{kind}", [loan, [variant, second], "oct"])
    yield (0, "credit.losses", "billions-and-recovery", [[dict(losses[0], balance="big_usd"), losses[1]], {}])
    for grain in ("quarter", "month", "year"):
        opened = dict(year="wide", month="int")
        for field in ("year", "month"):
            for kind in (*UPSTREAM_KINDS, ABSENT):
                record = replace([opened], (0, field), kind)[0]
                label = "missing" if kind is ABSENT else kind
                yield (0, "credit.losses", f"0.0.opened.{field}={label}/{grain}",
                       [[dict(losses[0], opened=record)], dict(cohort_by=grain)])

    for operation, args in (
        ("credit.bucket", ["record", "nothing", "record"]),
        ("credit.check", [[{}]]),
        ("credit.migration", [[{}], "nothing", "nothing"]),
        ("credit.roll_rates", [[{}], "nothing", "nothing"]),
        ("credit.vintage", [rows, {}]),
        ("credit.losses", [[dict(rows[1])], {}]),
        ("credit.observe", [["record"], ["feb"], "mba"]),
        ("lending.loan", ["record"]),
        ("lending.payment", ["record"]),
        ("lending.payoff", [loan, [{}], "nothing"]),
        ("dates.between", ["jan", "feb", "record"]),
        ("dates.days_between", ["nothing", "feb"]),
    ):
        yield (-1, operation, "uncaught", args)
    yield (-1, "lending.loan", "uncaught-through-finance", [dict(loan, day_count="string")])
    yield (-1, "credit.observe", "uncaught-through-lending",
           [[dict(id="x1", loan=replace([loan], (0, "term"), ABSENT)[0])], ["feb"], "mba"])


def finance_cases():
    payment, present, balloon = "negative_usd", "usd", "small_usd"
    flows, dates = [payment, balloon, balloon], ["jan", "feb", "mar"]
    scopes = (
        ("pmt", ["rate", "term", present, balloon, "end"]),
        ("pv", ["rate", "term", payment, balloon, "end"]),
        ("fv", ["rate", "term", payment, present, "end"]),
        ("nper", ["rate", payment, present, balloon, "end"]),
        ("rate", ["term", payment, present, balloon, "end"]),
        ("periodic", ["rate", "periods"]),
        ("effective", ["rate", "periods"]),
        ("nominal", ["rate", "periods"]),
        ("continuous", ["rate"]),
        ("from_continuous", ["rate"]),
        ("year_fraction", ["jan", "mar", "day_count"]),
        ("accrue", [present, "rate", "jan", "mar", "day_count"]),
        ("npv", ["rate", flows]),
        ("irr", [flows]),
        ("xnpv", ["rate", flows, dates]),
        ("xirr", [flows, dates]),
        ("schedule", ["rate", "int", present]),
        ("sln", [present, balloon, "int"]),
        ("syd", [present, balloon, "int", "one"]),
        ("ddb", [present, balloon, "int", "one"]),
    )
    specials = ("nan", "positive_inf", "negative_inf", "negative_zero")
    for verb, args in scopes:
        for i, value in enumerate(args):
            for path in positions(value, (i,)):
                for kind in specials:
                    varied = replace(args, path, kind)
                    label = f"{'.'.join(map(str, path))}={kind}"
                    if verb == "ddb" and path == (3,) and kind == "positive_inf":
                        # Let the unbounded loop enter its body and stop on the first subtraction.
                        varied[1] = "eur"
                        label += "/mixed-currency"
                    yield (0, "finance." + verb, label, varied)
    for kind in specials:
        for verb in ("pmt", "pv", "fv", "nper", "rate", "schedule"):
            args = next(args for name, args in scopes if name == verb)
            yield (0, "finance." + verb, f"nan-principal+{kind}",
                   replace(replace(args, (0,), kind), (3 if verb == "fv" else 2,), "nan"))
        loan = dict(principal="nan", rate=kind, term="term", periods_per_year="periods")
        yield (0, "lending.payment", f"nan-principal+{kind}", [loan])
        yield (0, "lending.payment", f"numeric-rate={kind}", [dict(loan, principal=present)])
    yield (0, "finance.pmt", "nan-rate-and-inf-count", ["nan", "positive_inf", present])
    yield (0, "finance.xnpv", "nan-rate-zero-offset-only", ["nan", [present], ["jan"]])


def gbasic(value):
    if isinstance(value, dict):
        return "{" + ", ".join(k + ": " + gbasic(v) for k, v in value.items()) + "}"
    if isinstance(value, list):
        return "[" + ", ".join(map(gbasic, value)) + "]"
    return ATOMS[value]


def wire(value):
    if isinstance(value, dict):
        return ["R", str(len(value))] + [part for k, v in value.items() for part in (k, *wire(v))]
    if isinstance(value, list):
        return ["A", str(len(value))] + [part for v in value for part in wire(v)]
    return [value]


def replace(args, path, value):
    new = copy.deepcopy(args)
    dest = new
    for key in path[:-1]:
        dest = dest[key]
    if value is ABSENT:
        del dest[path[-1]]
    else:
        dest[path[-1]] = value
    return new


def cases():
    def sweep(recipe, target, args, paths=None, size_pos=()):
        yield (recipe, target, "control", args)
        for pos in paths if paths is not None else [(i,) for i in range(len(args))]:
            for kind in KINDS:
                if pos in size_pos and kind in BIG:
                    continue
                yield (recipe, target, f"{'.'.join(map(str, pos))}={kind}", replace(args, pos, kind))
            if isinstance(pos[-1], str):
                yield (recipe, target, f"{'.'.join(map(str, pos))}=missing", replace(args, pos, ABSENT))

    yield from sweep(1, "terms", ["jan", "usd"])
    yield from sweep(1, "entry", ["x1", "loan", "int"], size_pos=((2,),))
    for recipe in (1, 2):
        yield from sweep(recipe, "ymd", ["jan"])
        date_fields = {"year": "wide", "month": "int", "day": "one"}
        yield from sweep(recipe, "ymd", [date_fields], [(0, field) for field in date_fields])
        yield (recipe, "ymd", "year-before-month", [{"month": "unknown"}])
        yield (recipe, "ymd", "month-before-day", [{"year": "wide", "month": "nothing"}])
        yield from sweep(recipe, "two", ["one"])
    for recipe in (1, 2, 3, 5):
        yield from sweep(recipe, "fill", ["x1", "int"], size_pos=((1,),))
    yield from sweep(2, "due", [["feb", "mar"], "feb"], [(0,), (0, 0), (0, 1), (1,)])
    yield (2, "due", "empty", [[], "unknown"])
    yield (2, "due", "different-currencies", [["usd"], "eur"])
    yield (2, "due", "two-bad-values", [["unknown", "usd"], "eur"])
    yield from sweep(2, "method", [["feb"], "mar"], [(0,), (0, 0), (1,)])
    for recipe in (3, 4, 5):
        yield from sweep(recipe, "terms", ["jan", "usd"])
    for recipe in (3, 5):
        yield from sweep(recipe, "stream", ["loan", "int"], size_pos=((1,),))
        raw_loan = {"principal": "usd", "rate": "rate", "term": "term", "opened": "jan",
                    "periods_per_year": "periods"}
        yield from sweep(recipe, "stream", [raw_loan, "int"], [(0, "opened")])
        yield (recipe, "stream", "no-events-skip-opened", [replace([raw_loan], (0, "opened"), ABSENT)[0], "zero"])
        yield from sweep(recipe, "payoff", ["x1", "jan", "usd", "int"], size_pos=((3,),))
        yield (recipe, "stream", "paid-before-invalid-count", ["nothing", "record"])
        yield (recipe, "payoff", "fractional-month", ["x1", "jan", "usd", "decnum"])
        yield (recipe, "payoff", "nonpositive-count", ["x1", "jan", "usd", "wideNeg"])
    for recipe in (3, 4, 5, 6):
        yield from sweep(recipe, "plain", ["x1", "jan", "usd", "int"], size_pos=((3,),))
        yield (recipe, "plain", "loan-before-invalid-count", ["x1", "array", "record", "string"])
    for recipe in (4, 5):
        yield from sweep(recipe, "pct", ["int"])
        yield (recipe, "pct_twice", "warning-once-per-site", ["max"])
    point = {"age": "int", "rate": "binary64", "at_risk": "wide"}
    series = {"series": {"Q": [point]}}
    for operation, field in (("at_age", "rate"), ("at_risk", "at_risk")):
        yield from sweep(5, operation, [series, "q", "int"],
                         [(0,), (0, "series"), (0, "series", "Q"), (0, "series", "Q", 0),
                          (0, "series", "Q", 0, "age"), (0, "series", "Q", 0, field), (1,), (2,)])
        yield (5, operation, "empty-series", [{"series": {"Q": []}}, "q", "record"])
        yield (5, operation, "skip-bad-unused-field",
               [{"series": {"Q": [{"age": "zero"}, point]}}, "q", "int"])
        yield (5, operation, "lookup-before-age", [{}, "int", "unknown"])
    row = {"id": "x1", "opened": "jan", "as_of": "dec", "status": "current", "balance": "usd"}
    yield from sweep(3, "empty_date", [[row], "dec"],
                     [(0,), (0, 0), *((0, 0, field) for field in row), (1,)])
    yield from sweep(5, "missing_basis", [[row]], [(0,), (0, 0), *((0, 0, field) for field in row)])
    for operation, args in (
            ("loss_rows", [[row], "oct", "nov", "dec", "usd"]),
            ("missing_balance", [[dict(row, id="x2", as_of="nov", status="charged")], "nov"]),
            ("early_recovery", [[dict(row, as_of="mar")], "mar", "usd"])):
        paths = [(i,) for i in range(len(args))] + [(0, 0), *((0, 0, field) for field in row)]
        yield from sweep(6, operation, args, paths)
    yield (6, "loss_rows", "short-circuit-id", [[{"id": "other"}], "unknown", "unknown", "unknown", "usd"])
    yield (6, "loss_rows", "id-precedes-date-and-balance", [[{"opened": "nothing"}], "oct", "nov", "dec", "usd"])
    yield (6, "loss_rows", "both-conjuncts-unknown", [[dict(row, id="unknown", as_of="unknown")],
           "oct", "nov", "dec", "usd"])
    yield from upstream_cases()
    yield from finance_cases()


def caller(recipe, operation, arguments):
    native_name = {"terms": "loan_from" if recipe == 1 else "terms", "due": "due_by",
                   "payoff": "paid_off_at" if recipe == 3 else "prepaid",
                   "fill": "pad" if recipe == 5 else "fill", "pct_twice": "pct"}.get(operation, operation)
    args = list(map(gbasic, arguments))
    if operation == "method":
        return f'credit.bucket({args[0]}, {args[1]}, "whatever")'
    if operation == "empty_date":
        return f'credit.migration({args[0]}, {{date}}"2020-01-01", {args[1]})'
    if operation == "missing_basis":
        return f'credit.vintage({args[0]}, {{ cohort_by: "quarter" }})'
    return native_name + "(" + ", ".join(args) + ")"


def render_case(original, recipe, operation, arguments):
    if recipe <= 0:
        preamble = LIBRARIES + '  load dates\n  big_usd {USD}= "2500000000.12"\n'
        if operation.startswith("finance."):
            preamble += "  load finance\n"
        call = caller(recipe, operation, arguments)
        if recipe == -1:
            return ('program main()\n  print "before"\n  print probe()\nend program\n\nfunction probe()\n'
                    + preamble + '  return ' + call + '\nend function\n')
        return ("program main()\n" + preamble + "  on error goto next\n  r = " + call + """
  if error then
    print "ERROR"
    print error.code
    print error.path
    print error.line
    print error.column
    print error.message
    error.clear()
  else
    print r
  end if
end program
""")
    lines = original.splitlines()
    start = lines.index("program main()")
    end = lines.index("end program")
    lines[start + 1:end] = [""] * (end - start - 1)
    if recipe == 6:
        for line, text in {39: "function loss_rows(observed, oct, nov, dec, recovered)",
                           59: "  return table", 60: "end function",
                           88: "function missing_balance(table, nov)", 99: "  return x", 100: "end function",
                           107: "function early_recovery(table, mar, recovered)",
                           118: "  return x", 119: "end function"}.items():
            lines[line - 1] = text
        for a, b in ((40, 58), (89, 98), (108, 117)):
            lines[a - 1:b] = original.splitlines()[a - 1:b]
        lines[end] = ""
        end = 37
        lines[end] = "end program"
    print_result = {
        "terms": 'print [r.opened, r.principal]',
        "stream": 'print r',
        "plain": 'print [r.id, r.events]',
        "entry": 'print [r.id, r.events]',
        "payoff": 'print [r.id, r.events]',
        "missing_balance": 'print r.count',
        "early_recovery": 'print r.count',
        "pct_twice": "print r\n    print " + caller(recipe, operation, arguments),
    }.get(operation, "print r")
    call = caller(recipe, operation, arguments)
    body = (LIBRARIES.strip("\n") + f"""
  on error goto next
  r = {call}
  if error then
    print "ERROR"
    print error.code
    print error.path
    print error.line
    print error.column
    print error.message
    error.clear()
  else
    {print_result}
  end if
""").splitlines()
    assert len(body) <= end - start - 1
    lines[start + 1:start + 1 + len(body)] = body
    return "\n".join(lines) + "\n"


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("scratch", type=Path, help="existing directory outside the checkout")
    parser.add_argument("--check", action="store_true", help="compare to the tracked expectations")
    options = parser.parse_args()
    scratch = options.scratch.resolve(strict=True)
    if scratch.is_relative_to(ROOT) or not scratch.is_dir():
        parser.error("scratch must be a directory outside the checkout")
    sources = [(ROOT / FOLDER / (stem + ".bas")).read_text(encoding="utf-8") for stem in STEMS]

    def capture(case):
        recipe, op, label, values = case
        source = FOLDER / ((STEMS[recipe - 1] if recipe > 0 else "upstream_matrix") + ".bas")
        diagnostic = None
        with TemporaryDirectory(dir=scratch) as name:
            work = Path(name)
            (work / FOLDER).mkdir(parents=True)
            (work / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
            (work / source).write_text(render_case(sources[recipe - 1], recipe, op, values), encoding="utf-8")
            run = subprocess.run([ROOT / "gbasic", source], cwd=work, stdin=subprocess.DEVNULL,
                                 capture_output=True, env=dict(os.environ, GBASIC_PATH="stdlib", TZ="UTC"),
                                 timeout=15)
            if recipe == -1:
                machine = subprocess.run([ROOT / "gbasic", "--json-diagnostics", source], cwd=work,
                                         stdin=subprocess.DEVNULL, capture_output=True,
                                         env=dict(os.environ, GBASIC_PATH="stdlib", TZ="UTC"), timeout=15)
                assert run.returncode == machine.returncode == 1 and run.stdout == machine.stdout
                error = json.loads(machine.stderr)
                assert error["code"] == "GB_DIAG_RUNTIME_ERROR"
                diagnostic = (error["subcode"], error["path"], error["start"]["line"],
                              error["start"]["column"], error["message"])
            elif run.returncode != 0:
                raise RuntimeError((recipe, op, label, run.returncode, run.stdout, run.stderr))
        b64 = lambda payload: base64.b64encode(payload).decode("ascii") if payload else "-"
        cells = (str(recipe), op, label, " ".join(wire(values)), str(run.returncode),
                 b64(run.stdout), b64(run.stderr))
        if diagnostic:
            cells += (b64("\n".join(map(str, diagnostic)).encode("utf-8")),)
        return "\t".join(cells)

    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        rows = list(pool.map(capture, cases()))
    result = "\n".join(rows) + "\n"
    if options.check:
        if result != OUTPUT.read_text(encoding="utf-8"):
            raise SystemExit("native matrix differs from tracked expectations")
    else:
        OUTPUT.write_text(result, encoding="utf-8")
    print(f"{len(rows)} native matrix cases; {sum(row.endswith(chr(9) + '-') for row in rows)} with empty stderr")


if __name__ == "__main__":
    main()
