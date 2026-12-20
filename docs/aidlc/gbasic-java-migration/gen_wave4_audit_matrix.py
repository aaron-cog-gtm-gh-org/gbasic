#!/usr/bin/env python3
"""Capture isolated native processes for the Wave 4 audit regressions."""
import base64
import json
import os
from pathlib import Path
import subprocess
import tempfile

ROOT = Path(__file__).resolve().parents[3]
RESOURCE = ROOT / "java/src/test/resources/wave-4-audit-native.tsv"
NUMBERS = {
    "nan": "(1e999 - 1e999)", "inf": "1e999", "neg-inf": "(-1e999)",
    "i32": "2147483648", "i53": "9007199254740992", "i53-next": "9007199254740993",
    "i64-max": "9223372036854775807", "neg-i64-literal": "-9223372036854775808",
    "i64-min": "(-9223372036854775807 - 1)",
    "u64": "18446744073709551616", "fraction": "1.25", "zero": "0", "one": "1", "two": "2",
}


def cases():
    valid_source = '{records:["abc"],offsets:[BASE],format:"test",revision:"v"}'
    for key, value in NUMBERS.items():
        for category in ("length", "offset", "index", "base"):
            offset, length, index, base = ("0", "2", "0", "0")
            if category == "offset":
                offset = value
            elif category == "length":
                length = value
            elif category == "index":
                index = value
            else:
                base = value
            source = valid_source.replace("BASE", base)
            yield "source-" + category, key, (
                f'finio.source_value({source}, [{{concept:"x",offset:{offset},length:{length}}}], {index}, "x")'
            )
        for mode in ("open", "read"):
            if mode == "open":
                expr = f'finio.open_text("abcdef", {{format:"test",revision:"v",framing:"fixed",record_length:{value}}})'
                yield "open-width", key, f"({expr}).records"
            else:
                expr = ('finio.read_text(finio_all.registry(), "6" + repeat(" ",93), '
                        f'{{adapter:"aba.nacha",framing:"fixed",record_length:{value},revision:"unresolved"}})')
                yield "read-width", key, f"count(({expr}).source.records)"
        yield "layout-offset", key, f'finio.layout([{{concept:"x",offset:{value},length:2}}])'
        yield "layout-length", key, f'finio.layout([{{concept:"x",offset:0,length:{value}}}])'
        yield "coverage-offset", key, f'finio.coverage([{{offset:{value},length:2}}], 4)'
        yield "coverage-length", key, f'finio.coverage([{{offset:-1,length:{value}}}], 4)'
        if key not in ("inf", "i32", "i53", "i53-next", "i64-max", "u64"):
            yield "coverage-width", key, f'finio.coverage([{{offset:0,length:2}}], {value})'
        if key not in ("zero", "fraction"):
            yield "set-index", key, f'finio_nacha.set_field({{records:[]}}, {value}, "x", "")'
    registry = ('{id:"demo",state:"STATE",acquisition_class:"OPEN",'
                'specification_sources:[{source_type:"specification",source_url_or_reference:"local",'
                'date_retrieved:"2025-01-01"}]VALUE}')
    flags = NUMBERS | {"true": "true", "false": "false", "unknown": "unknown",
                       "nothing": "nothing", "usd": '({USD}"1")', "eur": '({EUR}"1")',
                       "text": '"1"', "empty": None}
    for state in ("implemented", "verified", "researched"):
        for key, value in flags.items():
            entry = registry.replace("STATE", state).replace("VALUE",
                    f",implementation_allowed:{value}" if value is not None else "")
            yield "registry-" + state, key, f"finio.check_registry_entry({entry})"
    for key, value in flags.items():
        if value is not None:
            yield "registry-input", key, f"finio.check_registry_entry({value})"
            yield "registry-implementable", key, (
                'finio_registry.implementable([{id:"demo",acquisition_class:"OPEN",'
                f"implementation_allowed:{value}}}])"
            )
    yield "classify", "fallback", 'finio.classify_write(finio_all.registry(), {adapter:"aba.nacha"})'
    yield "accrue", "wide", ('money.text(finance.accrue(({USD}"25.000001"),2147483648,'
                             '({date}"2025-02-01"),({date}"2025-06-01"),"actual/365"))')
    for function, amount in (("pv", '-25.000001'), ("pmt", '25.000001'), ("fv", '-25.000001')):
        yield "warn", function, f'finance.{function}(9007199254740993,4,({{USD}}"{amount}"),({{USD}}"0"))'


def b64(value):
    return base64.b64encode(value).decode("ascii")


def main():
    env = os.environ | {"GBASIC_PATH": "stdlib", "TZ": "UTC", "LC_ALL": "C.UTF-8"}
    rows = []
    with tempfile.TemporaryDirectory() as work:
        probe = Path(work) / "probe.bas"
        for category, key, expression in cases():
            probe.write_text("load finio\nload finio_all\nload finio_nacha\nload finance\nload finio_registry\n"
                             f"print {expression}\n", encoding="utf-8")
            command = [ROOT / "gbasic"]
            p = subprocess.run([*command, probe], cwd=ROOT, env=env, capture_output=True, timeout=5)
            diag = ["", "", "", "", "-"]
            if p.returncode:
                structured = subprocess.run([*command, "--json-diagnostics", probe], cwd=ROOT,
                                            env=env, capture_output=True, timeout=5)
                errors = [json.loads(line) for line in structured.stderr.splitlines() if line.startswith(b"{")]
                err = errors[-1]
                if err["path"] == str(probe):
                    raise ValueError((category, key, p.stderr.decode()))
                diag = [str(err["subcode"]), err["path"], str(err["start"]["line"]),
                        str(err["start"]["column"]), b64(err["message"].encode())]
            stderr = p.stderr.replace(str(probe).encode(), b"<audit probe>")
            rows.append("\t".join([category, key, str(p.returncode), b64(p.stdout), b64(stderr), *diag]))
    RESOURCE.write_text("\n".join(rows) + "\n", encoding="utf-8")
    print(f"{len(rows)} isolated native captures")


if __name__ == "__main__":
    main()
