#!/usr/bin/env python3
"""Capture isolated native processes for the Wave 4 audit regressions."""
import base64
import argparse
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
    yield from boundaries()
    yield from type_sites()


def type_sites():
    malformed = {"numeric-text": '"1"', "text-type": '"abc"', "boolean-type": "true",
                 "array-type": "[]", "record-type": "{}", "unknown": "unknown",
                 "nothing": "nothing", "usd": '({USD}"1")'}
    layout = '[{concept:"x",offset:0,length:1}]'
    for key, value in malformed.items():
        for site, args in {
            "layout": f'{value},{{x:"A"}}',
            "values": f'{layout},{value}',
            "row": f'[{value}],{{}}',
            "concept": f'[{{concept:{value},offset:0,length:1}}],{{}}',
            "offset": f'[{{concept:"x",offset:{value},length:1}}],{{x:"A"}}',
            "length": f'[{{concept:"x",offset:0,length:{value}}}],{{x:"A"}}',
            "value": f'{layout},{{x:{value}}}',
        }.items():
            yield f"type-render-{site}", key, f"finio.render({args})"
        for site, expression in {
            "layout": f"finio.layout({value})",
            "layout-row": f"finio.layout([{value}])",
            "concepts-row": f"finio.concepts([{value}])",
            "source-text": f"finio.source_text({value})",
            "describe-location": f"finio.describe_location({value})",
            "coverage-layout": f"finio.coverage({value},1)",
            "coverage-width": f"finio.coverage({layout},{value})",
            "adapter": f"finio.adapter({value})",
            "find-adapter": f'finio.find_adapter({value},"aba.nacha")',
            "identify": f'finio.identify(finio_all.registry(),{value})',
            "read-options": f'finio.read_text(finio_all.registry(),"ABC",{value})',
            "validate": f"finio.validate(finio_all.registry(),{value})",
            "classify": f"finio.classify_write(finio_all.registry(),{value})",
            "write": f"finio.write_text(finio_all.registry(),{value})",
        }.items():
            yield f"type-{site}", key, expression
    for key, value in {"numeric-text": '"1"', "text-type": '"abc"', "space-number": '" +.1e+3 "',
                       "hex-text": '"0x1"', "long-number": '"' + "1" * 48 + '"'}.items():
        yield "warning-width", key, (
            'finio_nacha.validate_doc({records:[{kind:"file_header",raw:"A",byte_length:' + value
            + '}],entities:{header:unknown,control:unknown,batches:[]}})'
        )
    for target in ("record_size", "blocking_factor", "format_code", "batch-header-class", "batch-control-class",
                   "batch-count", "batch-hash", "batch-debit", "batch-credit",
                   "file-batch-count", "file-entry-count", "file-hash", "file-debit", "file-credit"):
        parts = target.split("-")
        if len(parts) == 1:
            dest = f"doc.records[doc.entities.header].fields.{target}.value"
        elif target.endswith("-class"):
            dest = f"doc.records[doc.entities.batches[0].{parts[1]}].fields.service_class_code.value"
        else:
            group, field = target.split("-", 1)
            rec = "doc.entities.batches[0].control" if group == "batch" else "doc.entities.control"
            field, attr = {
                "count": ("entry_addenda_count", "value"), "entry-count": ("entry_addenda_count", "value"),
                "hash": ("entry_hash", "value"), "batch-count": ("batch_count", "value"),
                "debit": ("total_debit_amount", "cents"), "credit": ("total_credit_amount", "cents"),
            }[field]
            dest = f"doc.records[{rec}].fields.{field}.{attr}"
        value = '"1"' if len(parts) > 1 and not target.endswith("-class") else "1"
        yield "warning-field", target, (
            'finio.read_file(finio_all.registry(),"tests/finio/nacha/payroll.ach",{})'
            f'\n{dest.replace("doc.", "result.")} = {value}'
            '\nprint count(finio_nacha.validate_doc(result))'
        )


def boundaries():
    values = ["0.999999999999999944", "0.999999999999999945", "1.000000000000000111",
              "1.000000000000000112", "1.999999999999999888", "1.999999999999999889",
              "2.000000000000000222", "2.000000000000000223", "-0.000000000000000001",
              "1.0", "1e0", "0.9999999999999999e0", "1.0000000000000002e0",
              "9007199254740991", "9007199254740992", "9007199254740993",
              "9223372036854775807", "9223372036854775808", "i64-min", "nan", "inf", "neg-inf"]
    for key in values:
        value = NUMBERS.get(key, key)
        for field in ("index", "offset", "length", "base"):
            index, offset, length, base = [value if field == p else default for p, default in
                                           zip(("index", "offset", "length", "base"), ("0", "1", "3", "13"))]
            yield "boundary-source-" + field, key, (
                f'finio.source_value({{records:["αbcdef","uvwxyz"],offsets:[{base},21],format:"test",revision:"v"}},'
                f' [{{concept:"x",offset:{offset},length:{length}}}], {index}, "x")'
            )
        opts = f'{{adapter:"aba.nacha",framing:"fixed",record_length:{value},revision:"unresolved"}}'
        yield "boundary-open", key, (
            f'finio.open_text("αbcdef", {{format:"test",revision:"v",framing:"fixed",record_length:{value}}})'
            '\nprint [result.records,result.offsets]'
        )
        yield "boundary-read", key, (
            f'finio.read_text(finio_all.registry(), "6" + repeat(" ",93), {opts})'
            '\nprint [count(result.source.records),result.source.offsets]'
        )
        yield "boundary-file", key, (
            f'finio.read_file(finio_all.registry(), "tests/finio/nacha/payroll.ach", {opts})'
            '\nprint [count(result.source.records),result.source.offsets]'
        )
        for field in ("offset", "length"):
            offset, length = (value, "1") if field == "offset" else ("0", value)
            yield "boundary-layout-" + field, key, f'finio.layout([{{concept:"x",offset:{offset},length:{length}}}])'
        src = '{records:["abc","xyz"],offsets:[0,10],format:"test",revision:"v"}'
        yield "boundary-read-field", key, (
            f'finio.read_field({src}, [{{concept:"x",offset:0,length:1}}], {value}, "x", "text")'
            '\nprint [result.status,result.value,result.raw,result.source.location]'
        )
        if key not in ("inf", "9007199254740991", "9007199254740992", "9007199254740993",
                       "9223372036854775807", "9223372036854775808"):
            yield "boundary-render-offset", key, f'finio.render([{{concept:"x",offset:{value},length:1}}],{{x:"A"}})'
            yield "boundary-render-length", key, f'finio.render([{{concept:"x",offset:0,length:{value}}}],{{x:"A"}})'
        yield "boundary-location", key, (
            f'finio.describe_location({{kind:"fixed_width",record:0,byte_offset:{value},byte_length:1}})'
        )
        yield "boundary-set", key, (
            'finio_nacha.set_field({records:[{kind:"file_header",raw:"1a",fields:{}},'
            f'{{kind:"batch_header",raw:"5b",fields:{{}}}}]}}, {value}, "record_type", "9")'
            '\nprint [result.records[0].raw,result.records[1].raw]'
        )
        yield "boundary-batch", key, (
            'finio_nacha.batch_totals([{fields:{receiving_dfi_identification:{status:"ok",value:"1"},'
            'amount:{status:"missing"},transaction_code:{}}},{fields:{receiving_dfi_identification:'
            '{status:"ok",value:"2"},amount:{status:"missing"},transaction_code:{}}}],'
            f'{{entries:[{{entry:{value},addenda:[]}}]}})'
        )
        # Native iterates once per byte for coverage; do not allocate or loop at wide positive lengths.
        if key not in ("inf", "neg-inf"):
            yield "boundary-coverage-offset", key, f'finio.coverage([{{offset:{value},length:1}}],4)'
        if key not in ("inf", "9007199254740991", "9007199254740992", "9007199254740993",
                       "9223372036854775807", "9223372036854775808"):
            yield "boundary-coverage-length", key, f'finio.coverage([{{offset:0,length:{value}}}],4)'
            yield "boundary-coverage-width", key, f'finio.coverage([{{offset:0,length:1}}],{value})'


def b64(value):
    return base64.b64encode(value).decode("ascii")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--gbasic", type=Path, default=ROOT / "gbasic", help="Path to a trusted native build")
    command = [parser.parse_args().gbasic.resolve()]
    env = os.environ | {"GBASIC_PATH": "stdlib", "TZ": "UTC", "LC_ALL": "C.UTF-8"}
    rows = []
    with tempfile.TemporaryDirectory() as work:
        probe = Path(work) / "probe.bas"
        for category, key, expression in cases():
            statement = "result = " if "\nprint " in expression else "print "
            probe.write_text("load finio\nload finio_all\nload finio_nacha\nload finance\nload finio_registry\n"
                             f"{statement}{expression}\n", encoding="utf-8")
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
