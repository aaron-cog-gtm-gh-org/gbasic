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
    "cal": "cal", "cal_list": "[cal]", "hour": "1 hour", "clock": '"09:00"',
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


def capture(native, case):
    ident, method, args, probe = case
    with tempfile.TemporaryDirectory() as tmp:
        source = Path(tmp) / "probe.bas"
        fixture = Path(tmp) / "fixture"
        if ident == "file_permission":
            if os.geteuid() == 0:
                raise ValueError("capture file permissions as an unprivileged user")
            fixture.touch(mode=0)
        elif ident == "file_symlink_loop":
            fixture.symlink_to(fixture.name)
        probe = probe.replace("@fixture@", str(fixture))
        source.write_text(SETUP + probe + "\nend program\n", encoding="utf-8")

        def run(*flags):
            return subprocess.run([native, *flags, source], cwd=ROOT, timeout=15, capture_output=True,
                                  env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C.UTF-8", "TZ": "UTC"})

        result = run()
        err = result.stderr.replace(os.fsencode(source), b"<matrix caller>").replace(os.fsencode(fixture), b"<fixture>")
        if result.returncode == 1:
            error = json.loads(run("--json-diagnostics").stderr)
            assert error["code"] == "GB_DIAG_RUNTIME_ERROR", (ident, error)
            metadata = [error["subcode"], error["path"], error["start"]["line"], error["start"]["column"],
                        error["message"].replace(str(fixture), "<fixture>")]
        else:
            assert result.returncode == 0, (ident, result)
            metadata = [0, "", 0, 0, ""]
    return [ident, method, str(result.returncode), *metadata, base64.b64encode(result.stdout).decode(),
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
