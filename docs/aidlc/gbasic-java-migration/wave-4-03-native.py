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
WIDE_COVERAGE = {"negative_i32": "-2147483648", "negative_i64": "-9223372036854775808",
                 "negative_u64": "-18446744073709551616", "negative_decimal": "-2147483648.000000001",
                 "negative_binary64": "-2147483648e0", "positive_decimal": "2147483648.000000001",
                 "positive_binary64": "2147483648e0"}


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
        errors = [item for item in map(json.loads, structured[1].splitlines()) if item["severity"] == "error"]
        diagnostic, = errors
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

READ_POSITIONS = ("reg", "reg.adapters", "reg.adapters.row", "reg.adapters.id", "reg.ids", "options", "options.adapter",
                  "options.revision", "options.asof", "options.framing", "options.record_length",
                  "options.record_terminator", "options.origin", "options.framing+options.revision")
WRITE_CONCEPTS = ("message_id", "payment_info_id", "debtor", "creditor", "remittance",
                  "end_to_end_id", "instruction_id")
WRITE_POSITIONS = ("reg", "reg.adapters", "reg.adapters.row", "reg.adapters.id", "reg.ids", "doc",
                   "doc.adapter", "doc.records", "doc.records.row", "doc.records.fields", "doc.entities",
                   "doc.entities.header", "doc.entities.blocks", "doc.entities.blocks.row",
                   "doc.entities.blocks.payment_info", "doc.entities.blocks.transactions",
                   "doc.entities.blocks.transactions.row", "doc.records.fields.amount",
                   "doc.records.fields.amount.status", "doc.records.fields.amount.currency",
                   *(f"doc.records.fields.{concept}{suffix}" for concept in WRITE_CONCEPTS
                     for suffix in ("", ".status", ".value")), "doc.records+doc.entities")


def io_source(function, position, value, fixture=PAIN / "payments.xml", mode="explicit"):
    def field(path, default):
        return value if path == position else default

    src = str(fixture)
    original = f'finio.read_file(finio_all.registry(), "{src}", {{}})'
    adapters = field("reg.adapters", "[{}]" if position == "reg.adapters.id"
                     else f"[{value}]" if position == "reg.adapters.row" and value is not None else "[]")
    if position == "reg.adapters.id":
        adapters = "[" + record({"id": value}, {}) + "]"
    ids = field("reg.ids", "[]")
    reg = field("reg", record({"adapters": adapters, "ids": ids}, {}) if position.startswith("reg.")
                else "finio_all.registry()")
    prefix = "load finio\nload finio_all\nusd {USD}= \"1\"\neur {EUR}= \"1\"\n"
    if function in ("read_file", "read_text"):
        adapter = "aba.nacha" if fixture == PAYROLL else "iso20022.pain001"
        opts = {}
        if mode != "automatic":
            opts["adapter"] = f'"{adapter}"'
        if mode == "explicit":
            opts["framing"] = '"lines"'
        if position == "options.record_length":
            opts["framing"] = '"fixed"'
        if position == "options.record_terminator":
            opts["framing"] = '"terminated"'
        if position == "options.framing+options.revision":
            opts.update(framing=value, revision='"does-not-exist"')
        elif position.startswith("options."):
            opts[position[8:]] = value
        options = field("options", record(opts, {}))
        text = field("text", "read(f)")
        path = field("path", f'"{src}"')
        prefix += f'f {{file}}= "{src}"\n'
        expr = f"finio.{function}({reg}, {path if function == 'read_file' else text}, {options})"
        return prefix + f"doc = {expr}\nprint string(doc.adapter)\nprint string(doc.revision)\n"
    prefix += "doc = " + original + "\n"
    paths = {"doc.records.row": "doc.records[2]", "doc.records.fields": "doc.records[2].fields",
             "doc.entities.blocks.row": "doc.entities.blocks[0]",
             "doc.entities.blocks.payment_info": "doc.entities.blocks[0].payment_info",
             "doc.entities.blocks.transactions": "doc.entities.blocks[0].transactions",
             "doc.entities.blocks.transactions.row": "doc.entities.blocks[0].transactions[0]"}
    if position.startswith("doc.records.fields."):
        concept = position.split(".")[3]
        index = 0 if concept == "message_id" else 1 if concept in ("payment_info_id", "debtor") else 2
        paths[position] = position.replace("doc.records.", f"doc.records[{index}].")
    if position == "doc.records+doc.entities":
        prefix += f'doc = {{adapter: "iso20022.pain001", entities: {value or "{}"}}}\n'
    elif position.startswith("doc."):
        leaf = paths.get(position, position)
        if value is None:
            if leaf.endswith("]"):
                prefix += f"{leaf[:leaf.rindex('[')]} = []\n"
            else:
                parent, key = leaf.rsplit(".", 1)
                prefix += f'{parent} = remove_key({parent}, "{key}")\n'
        else:
            prefix += f"{leaf} = {value}\n"
    arg = field("doc", "doc")
    if function == "classify_write":
        return prefix + f"print string(finio.classify_write({reg}, {arg}))\n"
    allow = field("allow_lossy", "true")
    if position == "allow_lossy":
        prefix += f'doc = finio.read_file(finio_all.registry(), "{PAIN / "long_name.xml"}", {{}})\n'
    args = f"{reg}, {arg}" + (f", {allow}" if allow is not None else "")
    return prefix + f'out = finio.write_text({args})\nf {{file}}= "artifact.xml"\nwrite(f, out.text)\n'


def registry_source(cwd, adapters):
    original = (ROOT / "examples/finio_cookbook/09_the_acquisition_queue.bas").read_text()
    (cwd / "probe.bas").write_text(
        original.replace("finio_registry.all(finio_all.adapters())", f"finio_registry.all({adapters})"), encoding="utf-8")


ADAPTER_FIELDS = {
    "id": '"sample.format"', "revisions": '["1"]', "recognise": "recogniser", "read": "reader",
    "validate": "validator", "write": "writer", "classify_write": "classifier",
    "registry_entry": '{id: "sample.format", state: "discovered", acquisition_class: "OPEN"}',
    "byte_fidelity": "false", "semantic_fidelity": "true",
}
ENTRY_FIELDS = ("id name family domain authority description representation transport known_revisions effective_dates "
                "specification_sources acquisition_class spec_public spec_acquisition_method implementation_allowed "
                "spec_redistribution_allowed sample_redistribution_allowed state recognition_status read_status write_status "
                "validation_status test_vectors known_variants known_extensions blocked_by last_reviewed next_review_due "
                "last_checked current_known_revision next_expected_revision watch_sources maintenance_priority").split()
CITATION = {"source_type": '"standards_body"', "source_url_or_reference": '"https://example.invalid/spec"',
            "date_retrieved": '"2026-09-15"', "note": '"synthetic"'}
VECTOR = {"name": '"sample"', "source_url_or_reference": '"https://example.invalid/spec"',
          "date_retrieved": '"2026-09-15"', "licence": '"synthetic"', "usage": '"permitted"',
          "redistribution": '"permitted"', "note": '"synthetic"'}
ADAPTER_PROBES = {
    "adapter": ("spec", *ADAPTER_FIELDS, "revisions.row", "revisions+read", "recognise+byte_fidelity",
                *(f"registry_entry.{key}" for key in ENTRY_FIELDS),
                *(f"registry_entry.{key}.{subkey}" for key, fields in
                  (("specification_sources", CITATION), ("test_vectors", VECTOR)) for subkey in ("row", *fields)),
                "registry_entry.state+acquisition_class"),
    "read_text": ("id", "recognise", "read", "revisions", "revisions.row", "byte_fidelity", "read+byte_fidelity"),
    "validate": ("id", "validate"),
    "classify_write": ("id", "classify_write"),
    "write_text": ("id", "write", "classify_write", "byte_fidelity", "write+classify_write"),
    "write_file": ("write", "classify_write", "byte_fidelity"),
}


def custom_source(function, position, value):
    changes = {}
    if position == "revisions.row":
        changes["revisions"] = f"[{value}]" if value is not None else "[]"
    elif position.startswith("registry_entry."):
        entry = {"id": '"sample.format"', "state": '"discovered"', "acquisition_class": '"OPEN"'}
        key, *nested = position.split(".")[1:]
        if nested:
            subkey, = nested
            child = value if subkey == "row" else record(dict(CITATION if key == "specification_sources" else VECTOR),
                                                        {subkey: value})
            entry[key] = f"[{child}]" if child is not None else "[]"
        else:
            first, *rest = key.split("+")
            entry[first] = value
            entry.update(dict.fromkeys(rest))
        changes["registry_entry"] = record(entry, {})
    elif position != "spec":
        first, *rest = position.split("+")
        changes[first] = value
        changes.update(dict.fromkeys(rest))
    spec = value if position == "spec" else record(dict(ADAPTER_FIELDS), changes)
    prefix = ('load finio\nusd {USD}= "1"\neur {EUR}= "1"\n'
              'function recogniser(text)\n return {classification: "exact", framing: "lines"}\nend function\n'
              'function reader(src, revision)\n return {}\nend function\n'
              'function validator(doc)\n return []\nend function\n'
              'function classifier(doc)\n return {classification: "representable"}\nend function\n'
              'function writer(doc)\n return {text: "custom payload"}\nend function\n'
              f'spec = {spec}\nreg = {{adapters: [spec], ids: ["sample.format"]}}\n'
              'doc = {adapter: "sample.format", revision: "1"}\n')
    expr = {
        "adapter": "type(finio.adapter(spec))",
        "read_text": 'finio.read_text(reg, "custom payload", {adapter: "sample.format"}).byte_fidelity',
        "validate": "count(finio.validate(reg, doc))",
        "classify_write": "finio.classify_write(reg, doc).classification",
        "write_text": "finio.write_text(reg, doc).byte_fidelity",
        "write_file": 'finio.write_file(reg, doc, "artifact.xml").byte_fidelity',
    }[function]
    return prefix + f"print string({expr})\n"


def registry_audit_source(cwd):
    source = (ROOT / "tests/finio/registry_test.bas").read_text()
    original = "adapters = finio_all.adapters()\n"
    assert source.count(original) == 1
    custom = '''custom = finio.adapter({ id: "sample.format", revisions: ["1"],
        recognise: stub_recognise, read: stub_read, byte_fidelity: false,
        registry_entry: { id: "sample.format", family: "sample",
            state: "researched", acquisition_class: "OPEN", implementation_allowed: true,
            specification_sources: [{source_type: "standards_body",
                source_url_or_reference: "https://example.invalid/spec", date_retrieved: "2026-09-15"}] } })
adapters = concat(finio_all.adapters(), [custom])
'''
    source = source.replace(original, custom)
    source = source.replace("concat(finio_all.adapters(), [ clash ])", "concat(adapters, [ clash ])")
    suite = (ROOT / "tests/run_finio_registry.sh").read_text()
    citations = suite.split('cat > "$scratch/cite.bas" <<\'BEOF\'\n', 1)[1].split("\nBEOF", 1)[0]
    citations = citations.split("    urls = 0\n", 1)[1].split("\nend program", 1)[0]
    source += "\nurls = 0\n" + "\n".join(line[4:] for line in citations.splitlines()) + "\n"
    report = suite.split('cat > "$scratch/rep.bas" <<\'BEOF\'\n', 1)[1].split("\nBEOF", 1)[0]
    report = report.split("    byc = ", 1)[1].split("\nend program", 1)[0]
    source += "\n" + "\n".join(line[4:] for line in ("    byc = " + report).splitlines()) + "\n"
    (cwd / "probe.bas").write_text(source, encoding="utf-8")


CALLS = {
    "layout_for": ("kind",),
    "source_text": ("source", "text"),
    "source_value": ("src", "lay", "record_index", "concept", "lay.row", "lay.concept", "lay.offset",
                     "lay.length", "lay.offset+lay.length", "src.records", "src.records.row", "src.offsets",
                     "src.offsets.row", "src.format", "src.revision"),
    "layout": ("fields", "row", "concept", "offset", "length", "offset+length"),
    "coverage": ("layout", "layout.row", "layout.offset", "layout.length", "record_length",
                 "layout.offset+layout.length"),
    "watch_source": ("kind", "detail", "reference", "watching", "last_seen", "last_checked", "reference+watching"),
    "watch_check": ("src", "observed", "today", "reference", "watching", "last_seen",
                    "ok", "content", "message", "ok+content"),
    "watch_observations_for": ("log", "log.row", "log.adapter", "adapter"),
    "watch_observe": ("log", "input", "input.adapter", "input.revision", "input.kind", "input.detail",
                      "input.seen", "input.where", "log.row", "log.occurrences", "log.first_seen",
                      "log.last_seen", "log.where", "log.where.row", "log.occurrences+log.last_seen"),
    "watch_review_queue": ("entries", "entries.row", "entries.id", "entries.maintenance_priority",
                           "entries.next_review_due", "log", "log.row", "log.adapter", "log.occurrences",
                           "today", "entries.id+log.occurrences"),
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
    elif function == "coverage":
        changes = {"offset": value, "length": None} if position == "layout.offset+layout.length" else (
            {position[7:]: value} if position in ("layout.offset", "layout.length") else {})
        field = value if position == "layout.row" else record({"offset": "0", "length": "2"}, changes)
        layout = value if position == "layout" else f"[{field}]" if field is not None else "[]"
        length = value if position == "record_length" else "4"
        if position == "wide_span_refusal":
            layout = f"[{{offset: -1, length: {value}}}]"
        expr = f"finio.coverage({layout}, {length})"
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
    elif function == "watch_observe":
        fields = {"adapter": '"sample"', "revision": '"1"', "kind": '"unknown_field"',
                  "detail": '"token"', "seen": '"2026-09-16"', "where": '"row 1"'}
        incoming = value if position == "input" else record(
            fields, {position[6:]: value} if position.startswith("input.") else {})
        changes = {"occurrences": value, "last_seen": None} if position == "log.occurrences+log.last_seen" else (
            {"where": "[]" if value is None else f"[{value}]"} if position == "log.where.row" else
            {position[4:]: value} if position.startswith("log.") and position != "log.row" else {})
        existing = value if position == "log.row" else record(
            {"first_seen": '"2026-09-15"', "last_seen": '"2026-09-17"', "occurrences": "1", "where": '["row 0"]'},
            changes)
        log = value if position == "log" else ('{"sample/1/unknown_field/token": ' + existing + "}"
                                               if existing is not None else "{}")
        expr = f"finio_watch.observe({log}, {incoming})"
    elif function == "watch_review_queue":
        changes = {"id": value} if position == "entries.id+log.occurrences" else (
            {position[8:]: value} if position.startswith("entries.") and position != "entries.row" else {})
        entry = value if position == "entries.row" else record(
            {"id": '"sample"', "maintenance_priority": '"periodic"', "next_review_due": '"2026-09-15"'}, changes)
        entries = value if position == "entries" else f"[{entry}]" if entry is not None else "[]"
        changes = {"occurrences": None} if position == "entries.id+log.occurrences" else (
            {position[4:]: value} if position.startswith("log.") and position != "log.row" else {})
        item = value if position == "log.row" else record({"adapter": '"sample"', "occurrences": "1"}, changes)
        log = value if position == "log" else record({"sample": item}, {})
        today = value if position == "today" else '"2026-09-16"'
        expr = f"finio_watch.review_queue({entries}, {log}, {today})"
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


REVIEW_CASES = {
    "duplicate-numeric-concept": 'finio.layout([{concept: 1, offset: 0, length: 1}, {concept: 1e0, offset: -1, length: 0}])',
    "duplicate-typed-concept": 'finio.layout([{concept: "x", offset: 0, length: 1}, {concept: "x", offset: -1, length: 0}])',
    "negative-offset-zero-length": 'finio.layout([{concept: "x", offset: -1, length: 0}])',
    "missing-length-negative-offset": 'finio.layout([{concept: "x", offset: -1}])',
    "record-layout": 'finio.layout([{concept: "x", offset: 0, length: 1}])',
    "xml-record-location": 'finio.describe_location({kind: "xml", path: "/a", occurrence: 2, line: 9})',
    "location-offset-before-length": 'finio.describe_location({kind: "fixed_width", record: 0, byte_offset: [], byte_length: "bad"})',
    "unknown-index-empty-source": 'finio.source_value({records: []}, [{concept: "x", offset: 0, length: 1}], unknown, "x")',
    "unknown-index-bad-source": 'finio.source_value({records: false}, [{concept: "x", offset: 0, length: 1}], unknown, "x")',
    "watch-log-record": 'finio_watch.review_queue([], {x: {adapter: "x", occurrences: 2}}, "2026-12-20")',
    "watch-log-adapter-before-occurrences": 'finio_watch.review_queue([], {x: {occurrences: false}}, "2026-12-20")',
}


def review_case(work, name, expression):
    cwd = work / f"review-{name}"
    cwd.mkdir()
    (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
    (cwd / "probe.bas").write_text(
        "load finio\nload finio_watch\nresult = " + expression
        + "\nprint string(result)\n", encoding="utf-8")
    captured, diagnostic = checked_run(cwd, "probe.bas")
    return row("review", name, "two-field", captured, diagnostic)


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
    seen_probes = set()

    def new_probe(kind, source, variant=None):
        key = (kind, source, variant)
        if key in seen_probes:
            return False
        seen_probes.add(key)
        return True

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

    cwd = work / "registry-audit"
    cwd.mkdir()
    (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
    registry_audit_source(cwd)
    captured, diagnostic = checked_run(cwd, "probe.bas")
    assert captured[2] == 0 and b"checks: 28\nmismatches: 0\n" in captured[0], captured
    rows.append(row("registry-audit", "custom-adapter", "28-assertions-and-citations", captured, diagnostic))

    for function, positions in CALLS.items():
        for position in positions:
            for name, value in CALL_VALUES.items():
                if function == "coverage" and (
                        value is None and position in ("layout", "record_length")
                        or position in ("record_length", "layout.length") and
                        name in ("i32_below", "wide_i32", "i64_below", "wide_i64", "u64", "u64_above")):
                    continue
                if value is None and position in ("kind", "source", "fields", "row", "location", "detail", "entries",
                                                  "src", "observed", "today", "log", "adapter",
                                                  "lay", "lay.row", "record_index", "concept", "input"):
                    if not ((function == "describe_location" and position == "kind")
                            or (function == "layout" and position == "concept")):
                        continue
                source = call_source(function, position, value)
                if not new_probe("call", source):
                    continue
                cwd = work / f"call-{function}-{position}-{name}"
                cwd.mkdir()
                (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
                (cwd / "probe.bas").write_text(source, encoding="utf-8")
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

    for function, positions in (
            ("read_file", ("path", *READ_POSITIONS)), ("read_text", ("text", *READ_POSITIONS)),
            ("classify_write", WRITE_POSITIONS),
            ("write_text", (*WRITE_POSITIONS, "allow_lossy", "doc.source", "doc.source.text", "doc.revision"))):
        for position in positions:
            for name, value in CALL_VALUES.items():
                if value is None and position in ("path", "text", "reg", "options", "doc"):
                    continue
                source = io_source(function, position, value)
                if not new_probe("io", source):
                    continue
                cwd = work / f"io-{function}-{position}-{name}"
                cwd.mkdir()
                fixtures(cwd)
                (cwd / "probe.bas").write_text(source, encoding="utf-8")
                captured, diagnostic = checked_run(cwd, "probe.bas")
                artifact = cwd / "artifact.xml"
                rows.append(row("io", name, f"{function}/{position}", captured, diagnostic)
                            + [b64(artifact.read_bytes()) if artifact.exists() else ""])

    for fmt, fixture in (("ach", PAYROLL), ("xml", PAIN / "payments.xml")):
        for mode in ("automatic", "recognise", "explicit"):
            for function, arg in (("read_file", "path"), ("read_text", "text")):
                cases = [(position, name, value) for position in (arg, *READ_POSITIONS)
                         for name, value in CALL_VALUES.items()
                         if value is not None or position not in (arg, "reg", "options")]
                cases += [("fixture", damage, None)
                          for damage in ("bom", "invalid-utf8", "truncated", "wrong-format")]
                for position, name, value in cases:
                    source = io_source(function, position, value, fixture, mode)
                    if not new_probe("io", source, name if position == "fixture" else None):
                        continue
                    target = f"{function}/{position}/{fmt}/{mode}"
                    cwd = work / f"io-{target.replace('/', '-')}-{name}"
                    cwd.mkdir()
                    fixtures(cwd)
                    if position == "fixture":
                        variant(cwd, f"{fmt}-{name}")
                    (cwd / "probe.bas").write_text(source, encoding="utf-8")
                    captured, diagnostic = checked_run(cwd, "probe.bas")
                    rows.append(row("io", name, target, captured, diagnostic) + [""])

    for position in ("record_length", "layout.length", "layout.offset", "wide_span_refusal"):
        for name, value in (WIDE_COVERAGE if position == "layout.offset" else
                            {k: v for k, v in WIDE_COVERAGE.items() if k.startswith("negative_") == (position != "wide_span_refusal")}
                            | ({k: CALL_VALUES[k] for k in ("wide_i32", "wide_i64", "u64")} if position == "wide_span_refusal" else {})).items():
            source = call_source("coverage", position, value)
            if not new_probe("call", source):
                continue
            cwd = work / f"coverage-{position}-{name}"
            cwd.mkdir()
            (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
            (cwd / "probe.bas").write_text(source, encoding="utf-8")
            captured, diagnostic = checked_run(cwd, "probe.bas")
            rows.append(row("call", name, f"coverage/{position}", captured, diagnostic))

    for function, positions in ADAPTER_PROBES.items():
        for position in positions:
            for name, value in {**CALL_VALUES, "true": "true"}.items():
                if position == "spec" and value is None:
                    continue
                source = custom_source(function, position, value)
                if not new_probe("custom", source):
                    continue
                cwd = work / f"custom-{function}-{position}-{name}"
                cwd.mkdir()
                (cwd / "stdlib").symlink_to(ROOT / "stdlib", target_is_directory=True)
                (cwd / "probe.bas").write_text(source, encoding="utf-8")
                captured, diagnostic = checked_run(cwd, "probe.bas")
                artifact = cwd / "artifact.xml"
                rows.append(row("custom", name, f"{function}/{position}", captured, diagnostic)
                            + [b64(artifact.read_bytes()) if artifact.exists() else ""])

    for name, fixture in (("nacha", PAYROLL), ("pain", PAIN / "payments.xml")):
        for function, statement in (
                ("validate", "print count(finio.validate(reg, doc))\n"),
                ("classify_write", "print finio.classify_write(reg, doc).classification\n"),
                ("write_text", 'out = finio.write_text(reg, doc, true)\nf {file}= "artifact.xml"\nwrite(f, out.text)\n'),
                ("write_file", 'out = finio.write_file(reg, doc, "artifact.xml", true)\n')):
            cwd = work / f"dispatch-{name}-{function}"
            cwd.mkdir()
            fixtures(cwd)
            (cwd / "probe.bas").write_text(
                "load finio\nload finio_all\nreg = finio_all.registry()\n"
                f'doc = finio.read_file(reg, "{fixture}", {{}})\n' + statement, encoding="utf-8")
            captured, diagnostic = checked_run(cwd, "probe.bas")
            assert captured[2] == 0, captured
            artifact = cwd / "artifact.xml"
            rows.append(row("dispatch", name, function, captured, diagnostic)
                        + [b64(artifact.read_bytes()) if artifact.exists() else ""])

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
    rows.extend(review_case(work, name, expr) for name, expr in REVIEW_CASES.items())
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
