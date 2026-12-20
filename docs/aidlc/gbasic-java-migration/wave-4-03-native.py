#!/usr/bin/env python3
"""Capture native streams/status and compare standalone FINIO examples and returned XML."""
import argparse
import base64
import json
import os
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
EXAMPLES = {
    "02_where_a_value_came_from": "Example02WhereAValueCameFrom",
    "07_what_was_not_claimed": "Example07WhatWasNotClaimed",
    "08_writing_and_refusing": "Example08WritingAndRefusing",
    "09_the_acquisition_queue": "Example09TheAcquisitionQueue",
    "10_keeping_them_current": "Example10KeepingThemCurrent",
}
NAMES = list(EXAMPLES)
PAYROLL = Path("tests/finio/nacha/payroll.ach")
PAIN = Path("tests/finio/pain")
RESOURCE = ROOT / "java/src/test/resources/wave-4-03-native.tsv"
ARTIFACTS = ("payments.xml", "long_name.xml", "mixed_currency.xml")
PACKAGE = "org.gbasic.migration.examples.finio_cookbook."
ENV = {k: v for k, v in os.environ.items() if k != "JDK_JAVA_OPTIONS"}
ENV["GBASIC_PATH"] = "stdlib"
VALUES = {
    "unknown": "unknown", "nothing": "nothing", "array": "[]", "record": "{}",
    "string": '"token"', "money_usd": "usd", "money_eur": "eur", "integer": "1",
    "decimal": "1.00000000000000001", "binary64": "1.5e0",
    "wide_i32": "2147483648", "wide_i64": "9223372036854775808",
    "false": "false", "limit_64": 'repeat("x", 64)', "limit_65": 'repeat("x", 65)',
    "multi_64": 'repeat("é", 32)', "multi_66": 'repeat("é", 33)', "missing": None,
}
CALL_VALUES = {k: v for k, v in VALUES.items() if not k.startswith(("limit_", "multi_"))}
CALL_VALUES.update({"i32_below": "2147483647", "i64_below": "9223372036854775807",
                    "u64": "18446744073709551616", "u64_above": "18446744073709551617"})


def run(cwd, command, prefix):
    p = subprocess.run(command, cwd=cwd, env=ENV, capture_output=True, timeout=60, check=False)
    (cwd / (prefix + ".stdout")).write_bytes(p.stdout)
    (cwd / (prefix + ".stderr")).write_bytes(p.stderr)
    (cwd / (prefix + ".status")).write_text(f"{p.returncode}\n")
    return p.stdout, p.stderr, p.returncode


def fixtures(cwd):
    for name in ("examples", "stdlib"):
        (cwd / name).symlink_to(ROOT / name, target_is_directory=True)
    for name in (PAYROLL, *(PAIN / n for n in ARTIFACTS)):
        dest = cwd / name
        dest.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(ROOT / name, dest)


def variant(cwd, name):
    payroll = cwd / PAYROLL
    pain = cwd / PAIN
    if name == "missing-payroll":
        payroll.unlink()
    elif name == "directory-payroll":
        payroll.unlink()
        payroll.mkdir()
    elif name == "unrecognised-payroll":
        payroll.write_bytes(b"not-ach")
    elif name == "other-adapter":
        shutil.copyfile(pain / "payments.xml", payroll)
    elif name == "malformed-name":
        data = payroll.read_bytes()
        assert data[244:245] == b"A"
        payroll.write_bytes(data[:244] + b"\xff" + data[245:])
    elif name in ("changed-amount", "invalid-amount"):
        data = payroll.read_bytes()
        assert data[219:229] == b"0000125000"
        payroll.write_bytes(data[:219] + (b"0000125001" if name == "changed-amount" else b"bad0000000") + data[229:])
    elif name == "already-uninterpreted":
        payroll.write_bytes(payroll.read_bytes().replace(b"705PAYROLL", b"405PAYROLL"))
    elif name == "missing-payment":
        (pain / "payments.xml").unlink()
    elif name == "representable-mixed":
        shutil.copyfile(pain / "payments.xml", pain / "mixed_currency.xml")
    elif name.startswith(("ach-", "xml-")):
        fmt, damage = name.split("-", 1)
        path = payroll if fmt == "ach" else pain / "payments.xml"
        data = path.read_bytes()
        if damage == "bom":
            data = b"\xef\xbb\xbf" + data
        elif damage == "invalid-utf8":
            offset = 244 if fmt == "ach" else data.index(b"<Nm>") + 4
            data = data[:offset] + b"\xff" + data[offset + 1:]
        elif damage == "truncated":
            data = data[:len(data) // 2]
        elif damage == "wrong-format":
            data = b"not a financial document\n"
        else:
            raise ValueError(damage)
        path.write_bytes(data)
    elif name != "tracked":
        raise ValueError(name)


def native(cwd, source, prefix, json_mode=False):
    command = [str(ROOT / "gbasic")]
    if json_mode:
        command.append("--json-diagnostics")
    return run(cwd, [*command, source], prefix)


def b64(data):
    return base64.b64encode(data).decode("ascii")


def row(kind, name, target, captured, diagnostic=None):
    out, err, status = captured
    return [kind, name, target, str(status), b64(out), b64(err),
            str(diagnostic["subcode"]) if diagnostic else "",
            diagnostic["path"] if diagnostic else "",
            str(diagnostic["start"]["line"]) if diagnostic else "",
            str(diagnostic["start"]["column"]) if diagnostic else "",
            b64(diagnostic["message"].encode()) if diagnostic else ""]


def checked_run(cwd, source):
    captured = native(cwd, source, "native")
    diagnostic = None
    if captured[2]:
        structured = native(cwd, source, "native-json", True)
        assert captured[0] == structured[0] and captured[2] == structured[2], (source, structured)
        diagnostic = json.loads(structured[1])
    return captured, diagnostic


def watch_source(value, key):
    fields = {"adapter": '"bai2"', "revision": '"2"', "kind": '"unknown_field"',
              "detail": '"token"', "seen": '"2026-09-16"', "where": '"row 1"'}
    if key == "kind+detail":
        fields["kind"], fields["detail"] = value, 'repeat("x", 65)'
    elif value is None:
        del fields[key]
    else:
        fields[key] = value
    record = ", ".join(f"{k}: {v}" for k, v in fields.items() if v is not None)
    return 'load finio_watch\nusd {USD}= "1"\neur {EUR}= "1"\n' + (
        f"o = finio_watch.observation({{{record}}})\n"
        'print string(o["adapter"])\nprint string(o["revision"])\nprint string(o["kind"])\n'
        'print string(o["detail"])\nprint string(o["seen"])\nprint string(o["where"])\n')


REGISTRY_CASES = {
    "queue-only": "[]",
    "nacha-only": "[finio_all.adapters()[0]]",
    "evidence-only": "[finio_all.adapters()[2], finio_all.adapters()[0]]",
    "custom": 'concat(finio_all.adapters(), [{registry_entry: {id: "sample.format", family: "sample", '
              'acquisition_class: "PUBLIC_VENDOR", implementation_allowed: true}}])',
    "queue-clash": 'concat(finio_all.adapters(), [{registry_entry: {id: "fix"}}])',
    "adapter-clash": "concat(finio_all.adapters(), [finio_all.adapters()[0]])",
}


def registry_source(cwd, adapters):
    original = (ROOT / "examples/finio_cookbook/09_the_acquisition_queue.bas").read_text()
    (cwd / "probe.bas").write_text(
        original.replace("finio_registry.all(finio_all.adapters())", f"finio_registry.all({adapters})"), encoding="utf-8")


CALLS = {
    "layout_for": ("kind",),
    "source_text": ("source", "text"),
    "source_value": ("src", "lay", "record_index", "concept", "lay.row", "lay.concept", "lay.offset",
                     "lay.length", "lay.offset+lay.length", "src.records", "src.records.row", "src.offsets",
                     "src.offsets.row", "src.format", "src.revision"),
    "layout": ("fields", "row", "concept", "offset", "length", "offset+length"),
    "watch_source": ("kind", "detail", "reference", "watching", "last_seen", "last_checked", "reference+watching"),
    "watch_check": ("src", "observed", "today", "reference", "watching", "last_seen",
                    "ok", "content", "message", "ok+content"),
    "watch_observations_for": ("log", "log.row", "log.adapter", "adapter"),
    "registry_all": ("entries", "row", "registry_entry", "id"),
    "registry_coverage": ("entries", "row", "family"),
    "registry_group": ("entries", "row", "acquisition_class", "id", "acquisition_class+id"),
    "registry_implementable": ("entries", "row", "acquisition_class", "id", "implementation_allowed"),
    "registry_blocked": ("entries", "row", "acquisition_class", "id", "blocked_by"),
    "describe_location": ("location", "kind", "record", "byte_offset", "byte_length", "byte_offset+byte_length",
                          "delimited.row", "delimited.column", "spreadsheet.sheet", "spreadsheet.row",
                          "spreadsheet.column", "spreadsheet.cell", "xml.path", "xml.occurrence", "xml.line",
                          "json.json_pointer"),
}


def record(fields, changes):
    fields.update(changes)
    return "{" + ", ".join(f"{k}: {v}" for k, v in fields.items() if v is not None) + "}"


def call_source(function, position, value):
    if function == "layout_for":
        expr = f"finio_nacha.layout_for({value})"
    elif function == "source_text":
        source = value if position == "source" else record({}, {"text": value})
        expr = f"finio.source_text({source})"
    elif function == "source_value":
        fields = {"concept": '"sample"', "offset": "0", "length": "2"}
        changes = {"offset": value, "length": None} if position == "lay.offset+lay.length" else (
            {position[4:]: value} if position.startswith("lay.") and position != "lay.row" else {})
        layout_row = value if position == "lay.row" else record(fields, changes)
        layout = value if position == "lay" else f"[{layout_row}]"
        fields = {"records": '["abcdef", "ghijkl"]', "offsets": "[0, 7]", "format": '"sample"', "revision": '"1"'}
        changes = {}
        if position in ("src.records.row", "src.offsets.row"):
            field = position.split(".")[1]
            changes[field] = f"[{value}]" if value is not None else "[]"
        elif position.startswith("src."):
            changes[position[4:]] = value
        src = value if position == "src" else record(fields, changes)
        index = value if position == "record_index" else "0"
        concept = value if position == "concept" else '"sample"'
        expr = f"finio.source_value({src}, {layout}, {index}, {concept})"
    elif function == "layout":
        if position == "fields":
            fields = value
        elif position == "row":
            fields = f"[{value}]"
        else:
            changes = {"offset": value, "length": "[]"} if position == "offset+length" else {position: value}
            fields = "[" + record({"concept": '"sample"', "offset": "0", "length": "2"}, changes) + "]"
        expr = f"finio.layout({fields})"
    elif function == "watch_source":
        kind = value if position == "kind" else '"document"'
        changes = {"reference": value, "watching": None} if position == "reference+watching" else {position: value}
        detail = value if position == "detail" else record({"reference": '"source"', "watching": '"change"'},
                                                           {} if position == "kind" else changes)
        expr = f"finio_watch.source({kind}, {detail})"
    elif function == "watch_check":
        src = value if position == "src" else record(
            {"reference": '"source"', "watching": '"change"'},
            {position: value} if position in ("reference", "watching", "last_seen") else {})
        changes = {"ok": value, "content": None} if position == "ok+content" else (
            {position: value} if position in ("ok", "content", "message") else {})
        observed = value if position == "observed" else record(
            {"ok": "false" if position == "message" else "true", "content": '"payload"'}, changes)
        today = value if position == "today" else '"2026-09-16"'
        expr = f"finio_watch.check({src}, {observed}, {today})"
    elif function == "watch_observations_for":
        item = value if position == "log.row" else record(
            {"adapter": '"sample"'}, {"adapter": value} if position == "log.adapter" else {})
        log = value if position == "log" else record({"sample": item}, {})
        adapter = value if position == "adapter" else '"sample"'
        expr = f"finio_watch.observations_for({log}, {adapter})"
    elif function.startswith("registry_"):
        operation = {"all": "all", "coverage": "coverage", "group": "by_acquisition_class",
                     "implementable": "implementable", "blocked": "blocked"}[function.removeprefix("registry_")]
        if position == "entries":
            entries = value
        elif position == "row":
            entries = f"[{value}]"
        elif operation == "all":
            entry = value if position == "registry_entry" else record({}, {"id": value})
            entries = "[" + record({}, {"registry_entry": entry}) + "]"
        else:
            classification = '"CONTROLLED"' if operation == "blocked" else '"OPEN"'
            changes = {"acquisition_class": value, "id": None} if position == "acquisition_class+id" else {position: value}
            entries = "[" + record({"id": '"sample"', "family": '"sample family"', "acquisition_class": classification,
                                      "implementation_allowed": "true", "blocked_by": '"blocked"'}, changes) + "]"
        expr = f"finio_registry.{operation}({entries})"
    elif function == "describe_location":
        if position == "location":
            loc = value
        else:
            kind, field = position.split(".") if "." in position else ("fixed_width", position)
            fields = {
                "fixed_width": {"record": "2", "byte_offset": "10", "byte_length": "3"},
                "delimited": {"row": "2", "column": "3"},
                "spreadsheet": {"sheet": '"sheet"', "row": "2", "column": "3"},
                "xml": {"path": '"/sample"', "occurrence": "1", "line": "2"},
                "json": {"json_pointer": '"/sample"'},
            }[kind]
            changes = {"byte_offset": value, "byte_length": "[]"} if field == "byte_offset+byte_length" else {field: value}
            loc = record({"kind": f'"{kind}"', **fields}, changes)
        expr = f"finio.describe_location({loc})"
    else:
        raise ValueError(function)
    return ("load finio\nload finio_nacha\nload finio_watch\nload finio_registry\n"
            'usd {USD}= "1"\neur {EUR}= "1"\nprint string(' + expr + ")\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("output", type=Path, help="new isolated output directory outside the checkout")
    parser.add_argument("--capture", action="store_true", help="write tracked native TSV expectations")
    parser.add_argument("--compare", action="store_true", help="compare Java CLI and artifact outputs")
    args = parser.parse_args()
    work = args.output.resolve()
    if work.is_relative_to(ROOT):
        parser.error("output directory must be outside the checkout")
    work.mkdir()
    rows = []
    mismatches = []
    raw = 0
    ach_damage = tuple("ach-" + x for x in ("bom", "invalid-utf8", "truncated", "wrong-format"))
    xml_damage = tuple("xml-" + x for x in ("bom", "invalid-utf8", "truncated", "wrong-format"))
    for name, modes in zip(NAMES, [
        ("tracked", "missing-payroll", "directory-payroll", "unrecognised-payroll", "changed-amount", "invalid-amount",
         "other-adapter", "malformed-name", *ach_damage),
        ("tracked", "missing-payroll", "directory-payroll", "unrecognised-payroll", "already-uninterpreted", *ach_damage),
        ("tracked", "missing-payment", "representable-mixed", *xml_damage), ("tracked",), ("tracked",),
    ]):
        for mode in modes:
            case = f"{name[:2]}-{mode}"
            cwd = work / case
            cwd.mkdir()
            fixtures(cwd)
            variant(cwd, mode)
            source = f"examples/finio_cookbook/{name}.bas"
            captured, diagnostic = checked_run(cwd, source)
            if mode == "tracked":
                assert captured == ((ROOT / source).with_suffix(".out").read_bytes(), b"", 0), source
            rows.append(row("cli", mode, name, captured, diagnostic))
            if args.compare:
                actual = run(cwd, ["java", "-cp", str(ROOT / "java/target/classes"), PACKAGE + EXAMPLES[name]], "java")
                raw += int(b'Exception in thread' in actual[1])
                if captured != actual:
                    mismatches.append(case)

    for name, adapters in REGISTRY_CASES.items():
        cwd = work / f"registry-{name}"
        cwd.mkdir()
        (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
        registry_source(cwd, adapters)
        captured, diagnostic = checked_run(cwd, "probe.bas")
        rows.append(row("registry", name, "example09", captured, diagnostic))

    for function, positions in CALLS.items():
        for position in positions:
            for name, value in CALL_VALUES.items():
                if value is None and position in ("kind", "source", "fields", "row", "location", "detail", "entries",
                                                  "src", "observed", "today", "log", "adapter",
                                                  "lay", "lay.row", "record_index", "concept"):
                    if not ((function == "describe_location" and position == "kind")
                            or (function == "layout" and position == "concept")):
                        continue
                cwd = work / f"call-{function}-{position}-{name}"
                cwd.mkdir()
                (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
                (cwd / "probe.bas").write_text(call_source(function, position, value), encoding="utf-8")
                captured, diagnostic = checked_run(cwd, "probe.bas")
                rows.append(row("call", name, f"{function}/{position}", captured, diagnostic))

    for key in ("adapter", "revision", "kind", "detail", "seen", "where", "kind+detail"):
        for name, value in VALUES.items():
            cwd = work / f"watch-{key}-{name}"
            cwd.mkdir()
            (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
            (cwd / "probe.bas").write_text(watch_source(value, key), encoding="utf-8")
            captured, diagnostic = checked_run(cwd, "probe.bas")
            rows.append(row("watch", name, key, captured, diagnostic))

    for name, allow in (("payments.xml", False), ("long_name.xml", False), ("long_name.xml", True),
                        ("mixed_currency.xml", False), ("mixed_currency.xml", True)):
        cwd = work / f"write-{name}-{allow}"
        cwd.mkdir()
        fixtures(cwd)
        (cwd / "probe.bas").write_text(
            "load finio\nload finio_all\nreg = finio_all.registry()\n"
            f'doc = finio.read_file(reg, "{PAIN / name}", {{}})\n'
            f'out = finio.write_text(reg, doc, {str(allow).lower()})\n'
            'f {file}= "artifact.xml"\nwrite(f, out.text)\n', encoding="utf-8")
        captured, diagnostic = checked_run(cwd, "probe.bas")
        artifact = cwd / "artifact.xml"
        rows.append(row("write", str(allow).lower(), name, captured, diagnostic)
                    + [b64(artifact.read_bytes()) if artifact.exists() else ""])
    matrix = "".join("\t".join([*entry, "end"]) + "\n" for entry in rows).encode()
    if args.capture:
        RESOURCE.write_bytes(matrix)
    else:
        assert matrix == RESOURCE.read_bytes(), "native expectation drift"
    print(f"Captured {len(rows)} native cases; CLI mismatches={len(mismatches)} raw Java exceptions={raw}")
    if mismatches:
        parser.exit(1, "\n".join(mismatches) + "\n")


if __name__ == "__main__":
    main()
