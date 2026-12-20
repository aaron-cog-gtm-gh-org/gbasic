#!/usr/bin/env python3
"""Capture native values, process streams and structured errors for the Wave 3 audit."""
import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[1]
SETUP = """program main(args)
load dates
load lending
load deposits
load credit
load finance
load finio
load finio_all
d {date}= "2024-02-29"
next_day {date}= "2024-03-01"
cal = dates.calendar({hours:{open:"09:00",close:"17:00"}})
"""

VALUES = {
    "unknown": "unknown", "nothing": "nothing", "array": "[]", "record": "{}",
    "string": '"bad"', "integer": "1", "decimal": "1.5", "inexact": "1.5e0",
    "wide": "9007199254740993", "money": '({USD}"5")', "eur": '({EUR}"5")',
    "date": "d", "next_day": "next_day", "civil": '"2024-02-29"', "time": '({time}"12:00")',
    "time_stamp": '({datetime}"2024-02-29 12:00:00")',
    "cal": "cal", "closed": 'dates.calendar({weekend:["thursday"]})',
    "cal_list": "[cal]", "hour": "1 hour", "clock": '"09:00"',
    "days": '"days"', "bounds": "{from:d,count:1}", "series": "{every:1 day}",
    "tiny": '({USD}"0.000001")', "zero": '({USD}"0")', "neg_tiny": '({USD}"-0.000001")',
    "small": '({USD}"0.005001")',
}
TYPES = ("unknown", "nothing", "array", "record", "string", "integer", "decimal",
         "inexact", "wide", "money", "eur", "date", "civil", "hour", "time")


def cases():
    dates = {
        "dayname": ("date",), "days_between": ("date", "next_day"),
        "end_of_month": ("date",), "start_of_month": ("date",),
        "calendar": ("record",), "is_business_day": ("date", "cal"),
        "next_business_day": ("date", "cal"), "previous_business_day": ("date", "cal"),
        "add_business_days": ("date", "integer", "cal"),
        "business_days_between": ("date", "next_day", "cal"), "merge": ("cal_list",),
        "between": ("date", "next_day", "days"), "at": ("date", "clock"),
        "matches": ("date", "record", "cal"), "select": ("record", "date", "cal"),
        "series": ("series", "bounds", "cal"), "is_business_time": ("date", "cal"),
        "add_business_hours": ("date", "hour", "cal"),
        "business_hours_between": ("date", "next_day", "cal"),
    }
    weekdays = ("monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday")
    modifiers = {"end_of_month", "start_of_month"}
    for direction in ("next", "previous"):
        for weekday in weekdays:
            method = direction + "_" + weekday
            dates[method] = ("date",)
            modifiers.add(method)
    for name, args in dates.items():
        for i in range(len(args)):
            for kind in dict.fromkeys((*TYPES, args[i])):
                if kind == "wide" and name == "add_business_days" and i == 1:
                    continue
                changed = list(args)
                changed[i] = kind
                expr = ", ".join(VALUES[token] for token in changed)
                call = ("x {" + name.replace("_", " ") + "}= " + expr + "\nprint x"
                        if name in modifiers else f"print dates.{name}({expr})")
                yield f"dates.{name}.{i}.{kind}", name, ",".join(changed), call
    def basic(value):
        if isinstance(value, dict):
            return "{" + ",".join(f'{key}:{basic(item)}' for key, item in value.items()) + "}"
        if isinstance(value, list):
            return "[" + ",".join(map(basic, value)) + "]"
        return VALUES.get(value, value)

    def nested(name, label, args):
        return (f"nested.{name}.{label}", "nested_" + name, json.dumps(args, separators=(",", ":")),
                f"print dates.{name}({','.join(map(basic, args))})")

    selectors = ("weekday", "day", "month", "kind", "except", "nth", "within", "after", "on_or_after",
                 "before", "on_or_before", "roll", "at", "every", "when")
    for field in selectors:
        shapes = [(kind, kind) for kind in TYPES] + [("missing", None)]
        if field in ("weekday", "month", "except"):
            shapes += [(f"item.{kind}", [kind]) for kind in TYPES]
        if field in ("after", "on_or_after", "before", "on_or_before"):
            shapes += [(f"day.{kind}", {"day": kind}) for kind in (*TYPES, "32")]
        for label, value in shapes:
            spec = {} if value is None else {field: value}
            if field == "within":
                spec["nth"] = "integer"
            yield nested("matches", f"{field}.{label}", ["date", spec, "cal"])
            yield nested("select", f"{field}.{label}", [spec, "date", "cal"])
            step = {"every": "hour", **spec}
            yield nested("series", f"{field}.{label}", [step, {"from":"date","count":"2","through":"next_day"}, "cal"])
            if field != "when":
                yield nested("series", f"when.{field}.{label}",
                             [{"every":'"month"', "when":spec}, {"from":"date","count":"2","through":"next_day"}, "cal"])
    for kind in (*TYPES, "missing"):
        selection = {"on_or_after": "date"}
        if kind != "missing":
            selection["roll"] = kind
        yield nested("select", f"active_roll.{kind}", [selection, "date", "closed"])
        cal_fields = {"weekend":[], "holidays":[]}
        for field in ("weekend", "holidays", "observe", "hours"):
            yield nested("calendar", f"{field}.{kind}", [{} if kind == "missing" else {field:kind}])
        for field in ("weekend", "holidays", "hours"):
            calendar = {**cal_fields, "hours":{"open":"clock","close":'"17:00"'}, field:kind}
            if kind == "missing":
                del calendar[field]
            yield nested("is_business_time", f"calendar.{field}.{kind}", ["time_stamp", calendar])
            if field == "hours":
                yield nested("merge", f"hours.{kind}", [["cal", calendar]])
        for field in ("weekend", "holidays"):
            if kind != "missing":
                yield nested("calendar", f"{field}.item.{kind}", [{field:[kind]}])
            calendar = {"weekend":[], "holidays":[], field:kind}
            if kind == "missing":
                del calendar[field]
            yield nested("merge", f"{field}.{kind}", [[calendar]])
        for edge in ("open", "close"):
            hours = {"open":"clock", "close":'"17:00"', edge:kind}
            if kind == "missing":
                del hours[edge]
            yield nested("calendar", f"hours.{edge}.{kind}", [{"hours":hours}])
            yield nested("is_business_time", f"hours.{edge}.{kind}",
                         ["time_stamp", {"weekend":[], "holidays":[], "hours":hours}])
            for prefix, calendars in (("first", []), ("next", ["cal"])):
                yield nested("merge", f"{prefix}.hours.{edge}.{kind}", [[*calendars, {**cal_fields,"hours":hours}]])
        for field in ("from", "count", "through"):
            bounds = {"from":"date","count":"integer","through":"next_day",field:kind}
            if kind == "missing":
                del bounds[field]
            yield nested("series", f"bounds.{field}.{kind}", [{"every":"hour"}, bounds, "cal"])
        for field in ("years", "months", "total_seconds"):
            duration = {"years":"0","months":"0","total_seconds":"3600",field:kind}
            if kind == "missing":
                del duration[field]
            yield nested("add_business_hours", f"duration.{field}.{kind}", ["date", duration, "cal"])
    yield nested("series", "when.without_every", [{"when":{"weekday":'"thursday"'}}, {"from":"date","count":"1"}, "cal"])
    for name in ("ltv", "dti", "payment_to_income", "dscr"):
        for kind in (*TYPES, "tiny", "neg_tiny", "zero", "small"):
            yield (f"lending.{name}.{kind}", name, f"small,{kind}",
                   f"print lending.{name}({VALUES['small']}, {VALUES[kind]})")

    numbers = ["1", "1.0", "1e0", "1.00000000000000001", "9007199254740993", "9007199254740992",
               "9007199254740992e0", "9223372036854775808", "9223372036854775808e0"]
    for left in numbers:
        for right in numbers:
            for shape in ("array", "record", "nested"):
                def wrap(n):
                    return {"array": f"[{n}]", "record": f'{{"x":{n}}}',
                            "nested": f'[{{"x":[{{"leaf":{n}}}]}}]'}[shape]
                a, b = wrap(left), wrap(right)
                yield f"eq.{shape}.{left}.{right}", "eq", a + "\t" + b, f"print [{a} = {b}, {a} != {b}]"

    probes = {
        "deposit_tier": 'deposits.tiered_rate([{from:({USD}"0"),rate:0.1},{from:({USD}"2"),rate:"high"}], ({USD}"5"), "whole")',
        "deposit_trace": 'deposits.tiered_interest([{from:({USD}"0"),rate:unknown}], ({USD}"5"), d, next_day, "actual/365")',
        "lending_trace": 'lending.period_rate({rate:0.125,periods_per_year:0})',
        "credit_trace": 'credit.vintage([{id:"r",opened:nothing,as_of:d,status:"current",balance:({USD}"67")}], {basis:"original",bad:["charged_off"],cohort_by:"quarter"})',
        "credit_stacked_trace": 'credit.observe([{id:"r",loan:{rate:"bad",periods_per_year:12,term:2,principal:({USD}"5")},events:[]}], [], "mba")',
        "lending_period_zero": 'lending.payoff({opened:d,principal:({USD}"67"),rate:0.1,basis:"amortized",periods_per_year:0}, [], next_day)',
        "credit_observe_zero": 'credit.observe([{id:"r",loan:{periods_per_year:0},events:[]}], [next_day], "mba")',
        "finance_nper_zero": 'finance.nper(0, ({USD}"0"), ({USD}"5"), 0, "end")',
        "finance_periodic_zero": 'finance.periodic(0.12, 0)',
        "finance_pmt_zero": 'finance.pmt(1e-20, 1, ({USD}"5"))',
        "finance_pv_zero": 'finance.pv(-0.9999999999999999, 50, ({USD}"5"))',
        "finance_date_trace": 'finance.year_fraction(({time}"12:00"), d, "actual/365")',
        "dates_fractional_hours": 'dates.add_business_hours(d, {years:0,months:0,total_seconds:0.5},cal)',
        "dates_nested_merge": 'dates.merge([unknown])',
        "dates_nested_calendar": 'dates.calendar({weekend:unknown})',
        "dates_nested_series": 'dates.series({every:1 day},{from:d,count:unknown},cal)',
        "file_missing": 'finio.read_file(finio_all.registry(), "java/no-wave3-audit-file.xml", {})',
        "file_directory": 'finio.read_file(finio_all.registry(), "java", {})',
        "file_not_directory": 'finio.read_file(finio_all.registry(), "java/pom.xml/child", {})',
        "file_permission": 'finio.read_file(finio_all.registry(), "@fixture@", {})',
        "file_symlink_loop": 'finio.read_file(finio_all.registry(), "@fixture@", {})',
    }
    for name, expr in probes.items():
        yield name, name, "-", f"print {expr}"
    loan = ('{principal:({USD}"120.004999"),rate:0.125,term:3,opened:d,'
            'basis:"daily_simple",waterfall:"interest_principal_fees",day_count:({USD}"1"),periods_per_year:12}')
    deposit = ('{opened:d,balance:({USD}"5"),rate:0.125,day_count:({USD}"1"),'
               'balance_method:"daily",crediting:7}')
    roles = '{receivable:"recv",cash:"cash",interest_income:"interest",fee_income:"fee"}'
    pain = '"iso20022.pain001"'
    layout = '[{concept:"x",offset:0,length:1}]'
    src = 'finio.open_text("x",{format:"test",revision:"1"})'
    traces = {
        "loan": f"lending.loan({loan})",
        "loan_local": "lending.loan({})",
        "payment": "lending.payment({rate:0.125,periods_per_year:0})",
        "schedule": "lending.schedule({rate:0.125,periods_per_year:0})",
        "service": f'lending.apply({loan},[{{on:next_day,kind:"fee",amount:({{USD}}"1")}}],false)',
        "entries": f'lending.entries({{}},{{opened:nothing,principal:({{USD}}"5")}},[],{roles})',
        "account": "deposits.account({})",
        "deposit_apply": f"deposits.apply({deposit},[],next_day)",
        "tiered_rate": 'deposits.tiered_rate([],({USD}"5"),"whole")',
        "certificate": f"deposits.certificate({deposit})",
        "matures": 'deposits.matures({opened:d,term_days:"bad"})',
        "redeem": f"deposits.redeem({deposit},next_day)",
        "credit_bucket": 'credit.bucket([1],2,"ots")',
        "credit_check": "credit.check({})",
        "credit_migration": "credit.migration([],next_day,d)",
        "credit_roll_rates": "credit.roll_rates([],next_day,d)",
        "credit_losses": "credit.losses({}, {})",
        "finio_open_text": 'finio.open_text("x",{framing:"fixed"})',
        "finio_source_text": "finio.source_text({})",
        "finio_layout": "finio.layout([])",
        "finio_render": f"finio.render({layout},{{}})",
        "finio_concepts": "finio.concepts([{}])",
        "finio_location": 'finio.location("bad",{})',
        "finio_describe_location": 'finio.describe_location({kind:"bad"})',
        "finio_source_value": f'finio.source_value({src},{layout},1,"x")',
        "finio_semantic_value": 'finio.semantic_value("x","x",[],[])',
        "finio_read_field": f'finio.read_field({src},{layout},0,"x","bad")',
        "finio_check_specification_source": 'finio.check_specification_source({source_type:"bad"},"source")',
        "finio_check_test_vector": 'finio.check_test_vector({},"vector")',
        "finio_check_registry_entry": "finio.check_registry_entry({})",
        "finio_adapter_rule": "finio.adapter_rule({})",
        "finio_adapter": 'finio.adapter({id:"dummy",revisions:[],recognise:unknown,read:unknown,registry_entry:{},byte_fidelity:false})',
        "finio_registry": f'finio.registry([finio.find_adapter(finio_all.registry(),{pain}),finio.find_adapter(finio_all.registry(),{pain})])',
        "finio_find_adapter": 'finio.find_adapter(finio_all.registry(),"bad")',
        "finio_read_text": 'finio.read_text(finio.registry([]),"ignored",{})',
        "finio_validate": 'finio.validate(finio.registry([]),{adapter:"bad"})',
        "finio_classify_write": 'finio.classify_write(finio.registry([]),{adapter:"bad"})',
        "finio_write_text": 'finio.write_text(finio.registry([]),{adapter:"bad"})',
        "finio_write_file_local": 'finio.write_file(finio.registry([]),{adapter:"bad"},"unused")',
        "finio_loss_note": 'finio.loss_note("bad","bad")',
        "finio_coverage": 'finio.coverage([{concept:"x",offset:-1,length:1}],1)',
    }
    for name, expr in traces.items():
        yield f"trace.{name}", f"trace_{name}", "-", f"print {expr}"
    callback_cases = {
        "identify": 'finio.identify(reg,"x")',
        "read_text_recognise": 'finio.read_text(reg,"x",{adapter:"audit"})',
        "read_text": 'finio.read_text(reg,"x",{adapter:"audit",framing:"lines"})',
        "read_file": 'finio.read_file(reg,"java/pom.xml",{adapter:"audit",framing:"lines"})',
        "validate": 'finio.validate(reg,doc)',
        "classify_write": 'finio.classify_write(reg,doc)',
        "write_text_classify": 'finio.write_text(reg,doc)',
        "write_text": 'finio.write_text(reg,doc)',
        "write_file": 'finio.write_file(reg,doc,"unused")',
        "scan": 'finio.scan(reg,"tests/finio/pain")',
    }
    for name, expr in callback_cases.items():
        classify = "audit_callback.fail_one" if "classify" in name else "audit_callback.representable"
        probe = ('a = {id:"audit",revisions:["1"],recognise:audit_callback.fail_one,read:audit_callback.fail_two,'
                 f'validate:audit_callback.fail_one,write:audit_callback.fail_one,classify_write:{classify},byte_fidelity:false}}\n'
                 'reg = finio.registry([a])\n'
                 'doc = {adapter:"audit"}\n'
                 f'print {expr}')
        yield f"callback.{name}", f"callback_{name}", "-", probe
    for operation in ("write", "scan"):
        for failure in ("missing", "permission", "not_directory", "symlink_loop", "directory"):
            name = f"file_{operation}_{failure}"
            call = ('finio.write_file(finio_all.registry(), finio.read_file(finio_all.registry(), '
                    '"tests/finio/pain/payments.xml", {}), "@fixture@", true)' if operation == "write"
                    else 'finio.scan(finio_all.registry(), "@fixture@")')
            yield name, name, "-", "print " + call
    yield "file_scan_unreadable", "file_scan_unreadable", "-", 'print finio.scan(finio_all.registry(), "@fixture@")'


def capture(native, case):
    ident, method, args, probe = case
    with tempfile.TemporaryDirectory() as tmp:
        source = Path(tmp) / "probe.bas"
        fixture = Path(tmp) / "fixture"
        callback = Path(tmp) / "audit_callback.bas"
        if ident.startswith("callback."):
            callback.write_text('library audit_callback\n'
                                'function fail_one(a)\n    error "callback refused"\nend function\n'
                                'function fail_two(a,b)\n    error "callback refused"\nend function\n'
                                'function representable(a)\n    return {classification:"representable"}\nend function\n'
                                'end library\n', encoding="utf-8")
        if ident == "file_permission":
            if os.geteuid() == 0:
                raise ValueError("capture file permissions as an unprivileged user")
            fixture.touch(mode=0)
        elif ident == "file_symlink_loop":
            fixture.symlink_to(fixture.name)
        elif ident.startswith(("file_write_", "file_scan_")):
            failure = ident.split("_", 2)[2]
            if failure == "unreadable":
                fixture.mkdir()
                (fixture / "nested").mkdir()
                (fixture / "dangling").symlink_to("missing")
                (fixture / "denied").touch(mode=0)
            elif failure == "directory":
                fixture.mkdir()
            elif failure == "permission":
                fixture.mkdir(mode=0)
            elif failure == "not_directory":
                fixture.touch()
            elif failure == "symlink_loop":
                fixture.symlink_to(fixture.name)
            if failure == "not_directory" or (ident.startswith("file_write_") and failure in ("missing", "permission")):
                fixture = fixture / "child"
        probe = probe.replace("@fixture@", str(fixture))
        setup = SETUP + ("load audit_callback\n" if ident.startswith("callback.") else "")
        source.write_text(setup + probe + "\nend program\n", encoding="utf-8")

        def run(*flags):
            return subprocess.run([native, *flags, source], cwd=ROOT, timeout=15, capture_output=True,
                                  env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C.UTF-8", "TZ": "UTC"})

        result = run()
        err = (result.stderr.replace(os.fsencode(source), b"<matrix caller>")
               .replace(os.fsencode(fixture), b"<fixture>").replace(os.fsencode(callback), b"<audit callback>"))
        if result.returncode == 1:
            error = json.loads(run("--json-diagnostics").stderr)
            assert error["code"] == "GB_DIAG_RUNTIME_ERROR", (ident, error)
            metadata = [error["subcode"], error["path"].replace(str(callback), "<audit callback>"),
                        error["start"]["line"], error["start"]["column"],
                        error["message"].replace(str(fixture), "<fixture>")]
        else:
            assert result.returncode == 0, (ident, result)
            metadata = [0, "", 0, 0, ""]
    return [ident, method, str(result.returncode), *metadata,
            base64.b64encode(result.stdout.replace(os.fsencode(fixture), b"<fixture>")).decode(),
            base64.b64encode(err).decode(), base64.b64encode(args.encode()).decode()]


if __name__ == "__main__":
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("native", type=Path)
    opts = cli.parse_args()
    output = ROOT / "java/src/test/resources/wave-3-audit-native.tsv"
    with ThreadPoolExecutor(max_workers=12) as executor:
        rows = list(executor.map(lambda case: capture(opts.native.resolve(), case), cases()))
    assert len({row[0] for row in rows}) == len(rows)
    output.write_text("id\tmethod\texit\tcode\tsource\tline\tcolumn\tmessage\tstdout\tstderr\targuments\n"
                      + "".join("\t".join(map(str, row)) + "\n" for row in rows), encoding="utf-8")
    print(f"Captured {len(rows)} native audit cases.")
