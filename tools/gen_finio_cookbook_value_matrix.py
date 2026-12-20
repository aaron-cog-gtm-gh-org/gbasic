#!/usr/bin/env python3
"""Regenerate the native Finio value oracle; Java consumes the serialized inputs."""

import base64
from concurrent.futures import ThreadPoolExecutor
from copy import deepcopy
import json
import os
from pathlib import Path
import subprocess
import tempfile

REPO = Path(__file__).resolve().parents[1]
OUT = REPO / "java/src/test/resources/wave-4-02-finio-value-matrix.tsv"
PAYROLL = "tests/finio/nacha/payroll.ach"
VALIDATION_FILES = {
    "bai2": "tests/finio/bai2/statement.bai",
    "iso20022.camt053": "tests/finio/camt/statement.xml",
    "ofx": "tests/finio/ofx/statement_v1.ofx",
    "iso20022.pain001": "tests/finio/pain/payments.xml",
}
MISSING = object()


def ref(name):
    return {"$": name}


VALUES = {
    "unknown": ref("unknown"), "nothing": ref("nothing"), "array": [1],
    "record": {"test": 1}, "string": "sample", "usd": ref("usd"), "eur": ref("eur"),
    "int": 94, "decimal": ref("decimal"), "binary64": ref("binary64"),
    "wide31": ref("wide31"), "wide53": ref("wide53"), "wide63": ref("wide63"),
}
LITERALS = {
    "unknown": "unknown", "nothing": "nothing", "usd": '{USD}"1.25"', "eur": '{EUR}"1.25"',
    "decimal": "94.000000000000001", "binary64": "9.4e1", "wide31": "2147483648",
    "wide53": "9007199254740993", "wide63": "9223372036854775808",
    "registry": "registry", "payload": "payload", "document": "document",
    "recognise": "recogniser", "read": "reader", "validate": "validator",
}
SYNTHETIC = {"adapters": [{"id": "synthetic", "recognise": ref("recognise"), "read": ref("read"),
                            "validate": ref("validate"), "revisions": ["v1"], "byte_fidelity": True}],
             "ids": ["synthetic"]}


def basic(value):
    if isinstance(value, dict):
        if "$file_document" in value:
            return "finio.read_file(registry, " + basic(value["$file_document"]) + ", {})"
        if "$" in value:
            return LITERALS[value["$"]]
        if "$callback" in value:
            return {"recognise": "recogniser", "read": "reader", "validate": "validator"}[value["$callback"]]
        return "{" + ", ".join(f"{key}: {basic(item)}" for key, item in value.items()) + "}"
    if isinstance(value, list):
        return "[" + ", ".join(map(basic, value)) + "]"
    return json.dumps(value, ensure_ascii=False)


def matrix():
    def sweep(label, target, inputs, path):
        for name, value in [*VALUES.items(), ("missing", MISSING)]:
            changed = deepcopy(inputs)
            owner = changed
            for key in path[:-1]:
                owner = owner[key]
            if value is MISSING:
                if isinstance(owner, list):
                    continue
                owner.pop(path[-1], None)
            else:
                owner[path[-1]] = value
            yield f"{target}.{label}.{name}", target, changed

    registry, payload, doc = map(ref, ("registry", "payload", "document"))
    calls = {
        "registry": [], "ids": [], "find_adapter": [registry, "aba.nacha"],
        "identify": [registry, payload], "read_text": [registry, payload, {}],
        "read_file": [registry, PAYROLL, {}], "validate": [registry, doc],
    }
    for target, args in calls.items():
        yield f"{target}.control", target, args
        for pos in range(len(args)):
            yield from sweep(f"arg{pos}", target, args, (pos,))

    for target in ("find_adapter", "identify", "read_text", "read_file", "validate"):
        arg = "not-registered" if target == "find_adapter" else "!" if target != "read_file" else PAYROLL
        if target == "validate":
            arg = {"adapter": "synthetic"}
        args = [SYNTHETIC, arg]
        if target in ("read_file", "read_text"):
            args.append({"adapter": "synthetic", "framing": "lines"})
        for label, path in [
            ("reg.adapters", ("adapters",)), ("reg.adapters.item", ("adapters", 0)),
            ("reg.item.id", ("adapters", 0, "id")), ("reg.ids", ("ids",)),
            ("reg.ids.item", ("ids", 0)),
        ]:
            yield from sweep(label, target, args, (0, *path))
        fields = {
            "identify": ["recognise"], "read_text": ["read", "revisions", "byte_fidelity"],
            "read_file": ["read", "revisions", "byte_fidelity"], "validate": ["validate"],
        }
        for field in fields.get(target, ()):
            yield from sweep(f"reg.adapter.{field}", target, args, (0, "adapters", 0, field))

    for target, text in (("read_text", payload), ("read_file", PAYROLL)):
        for field, default in (("adapter", "aba.nacha"), ("revision", "nacha-2024"), ("asof", ref("unknown")),
                               ("framing", "lines"), ("record_length", 94),
                               ("record_terminator", "/"), ("origin", "test"), ("extra", "test")):
            options = {field: default}
            active_registry = registry
            active_text = text
            if field in {"record_length", "record_terminator"}:
                active_registry = SYNTHETIC
                active_text = "abc" if target == "read_text" else text
                options = {"adapter": "synthetic", "framing": "fixed" if field == "record_length" else "terminated", **options}
            yield from sweep(f"options.{field}", target, [active_registry, active_text, options], (2, field))

    base = {"adapter": "aba.nacha", "records": [{"byte_length": 94, "raw": "1", "kind": "file_header"}],
            "entities": {"header": ref("unknown"), "control": ref("unknown"), "batches": []}}
    for path in [
        ("adapter",), ("records",), ("records", 0), ("entities",), ("records", 0, "byte_length"),
        ("records", 0, "kind"), ("records", 0, "raw"), ("entities", "header"),
        ("entities", "control"), ("entities", "batches"),
    ]:
        yield from sweep("doc." + ".".join(map(str, path)), "validate", [registry, base], (1, *path))

    def ach_field(value, **extra):
        return {"status": "ok", "value": value, "raw": "0", **extra}

    def ach_row(raw, kind, fields):
        return {"byte_length": 94, "raw": raw, "kind": kind, "fields": fields}

    def ach_control(*counts):
        return {**{key: ach_field(0) for key in counts},
                "total_debit_amount": ach_field(ref("usd"), cents=0),
                "total_credit_amount": ach_field(ref("usd"), cents=125),
                "service_class_code": ach_field("200")}

    full = {"adapter": "aba.nacha",
            "records": [
                ach_row("1", "file_header", {k: ach_field(v) for k, v in
                        (("record_size", "094"), ("blocking_factor", "10"), ("format_code", "1"))}),
                ach_row("5", "batch_header", {"service_class_code": ach_field("200")}),
                ach_row("6", "entry_detail", {"receiving_dfi_identification": ach_field("12345678"),
                        "amount": ach_field(ref("usd"), cents=125), "transaction_code": ach_field("22", direction="credit")}),
                ach_row("8", "batch_control", ach_control("entry_addenda_count", "entry_hash")),
                ach_row("9", "file_control", ach_control("batch_count", "entry_addenda_count", "entry_hash", "block_count")),
            ],
            "entities": {"header": 0, "control": 4, "batches": [{"header": 1, "control": 3,
                           "entries": [{"entry": 2, "addenda": []}]}]}}
    yield "validate.doc.complete-control", "validate", [registry, full]
    for path in [
        ("entities", "batches", 0), ("entities", "batches", 0, "header"), ("entities", "batches", 0, "control"),
        ("entities", "batches", 0, "entries"), ("entities", "batches", 0, "entries", 0),
        ("entities", "batches", 0, "entries", 0, "entry"), ("entities", "batches", 0, "entries", 0, "addenda"),
    ]:
        yield from sweep("doc." + ".".join(map(str, path)), "validate", [registry, full], (1, *path))
    for idx, row in enumerate(full["records"]):
        yield from sweep(f"doc.records.{idx}.fields", "validate", [registry, full], (1, "records", idx, "fields"))
        for concept, fields in row["fields"].items():
            prefix = (1, "records", idx, "fields", concept)
            yield from sweep(f"doc.records.{idx}.fields.{concept}", "validate", [registry, full], prefix)
            for field in fields:
                if field == "raw" and idx not in (3, 4):
                    continue
                test_doc = deepcopy(full)
                if field == "raw":
                    test_doc["records"][idx]["fields"][concept]["status"] = "invalid"
                yield from sweep(f"doc.records.{idx}.{concept}.{field}", "validate", [registry, test_doc], (*prefix, field))

    def callback_registry(name, value):
        result = deepcopy(SYNTHETIC)
        result["adapters"][0][name] = {"$callback": name, "return": value}
        return result

    callback_cases = (
        ("identify", "recognise", {"classification": "strong", "revision": "v1", "framing": "lines",
                                    "record_length": 0, "record_terminator": "", "reasons": []}, ["abc"]),
        ("read_text", "read", {"records": [], "entities": {}, "loss": []}, ["abc", {"adapter": "synthetic"}]),
        ("validate", "validate", [{"code": "probe", "severity": "note", "message": "probe", "record": 0,
                                    "concept": "test", "expected": "yes", "found": "no"}], [{"adapter": "synthetic"}]),
    )
    for target, name, result, args in callback_cases:
        base_args = [callback_registry(name, result), *args]
        prefix = (0, "adapters", 0, name, "return")
        yield from (test for test in sweep("callback.return", target, base_args, prefix)
                    if not test[0].endswith(".missing"))
        if isinstance(result, list):
            yield from sweep("callback.issue", target, base_args, (*prefix, 0))
            for field in result[0]:
                yield from sweep("callback.issue." + field, target, base_args, (*prefix, 0, field))
        else:
            for field in result:
                yield from sweep("callback.return." + field, target, base_args, (*prefix, field))

    yield "read_text.options-before-registry", "read_text", [ref("unknown"), ref("unknown"), ref("unknown")]
    yield "read_file.read-before-options", "read_file", [ref("unknown"), "tests/finio/not-present", ref("unknown")]
    yield "read_file.path-before-options", "read_file", [ref("unknown"), ref("unknown"), ref("unknown")]
    yield "validate.adapter-before-registry", "validate", [ref("unknown"), {}]
    yield "validate.row-length-before-raw", "validate", [registry, {**base, "records": [{}]}]
    yield "validate.rows-before-entities", "validate", [registry, {"adapter": "aba.nacha", "records": ref("unknown")}]
    broken = deepcopy(full)
    broken["entities"]["batches"][0].update({"control": "bad", "entries": ref("unknown")})
    yield "validate.batch-entries-before-index", "validate", [registry, broken]
    for adapter, entities in (
        ("bai2", {"header": ref("unknown"), "trailer": ref("unknown"), "groups": []}),
        ("iso20022.camt053", {"statements": []}),
        ("ofx", {"statements": []}),
        ("iso20022.pain001", {"header": ref("unknown"), "blocks": []}),
    ):
        value = {"adapter": adapter, "records": [], "entities": entities}
        args = [registry, value]
        yield f"validate.{adapter}.empty", "validate", args
        for path in [("records",), ("entities",), *(("entities", key) for key in entities)]:
            yield from sweep(adapter + ".".join(("", *path)), "validate", args, (1, *path))
        items = next(key for key, value in entities.items() if isinstance(value, list))
        item_doc = {**value, "entities": {**entities, items: [{}]}}
        yield from sweep(f"{adapter}.entities.{items}.item", "validate", [registry, item_doc],
                         (1, "entities", items, 0))
        yield f"validate.{adapter}.row.missing-kind", "validate", [registry, {**value, "records": [{}]}]
        yield f"validate.{adapter}.parsed-document", "validate", [registry, {"$file_document": VALIDATION_FILES[adapter]}]

    nested = {
        "bai2": ([], "groups", {"header": 0, "trailer": ref("unknown"), "accounts": []},
                 ["header", "trailer", "accounts"]),
        "iso20022.camt053": ([{"fields": {"statement_id": {"value": "example"}}}], "statements",
                           {"statement": 0, "currency": "USD", "balances": [], "entries": [], "summary": ref("unknown")},
                           ["statement", "currency", "balances", "entries", "summary"]),
        "ofx": ([{"kind": "transaction", "index": 0, "fields": {}}], "statements",
                {"transactions": [0], "period": ref("unknown")}, ["transactions", "period"]),
        "iso20022.pain001": ([{"fields": {"number_of_transactions": {"status": "ok", "value": 0},
                                        "control_sum": {"status": "ok", "value": "0"}}}], "blocks",
                            {"payment_info": 0, "transactions": []}, ["payment_info", "transactions"]),
    }
    for adapter, (records, key, item, fields) in nested.items():
        ents = {key: [item]}
        if adapter in ("bai2", "iso20022.pain001"):
            ents["header"] = ref("unknown")
        if adapter == "bai2":
            ents["trailer"] = ref("unknown")
        doc = {"adapter": adapter, "records": records, "entities": ents}
        yield f"validate.{adapter}.nested.control", "validate", [registry, doc]
        for field in fields:
            yield from sweep(f"{adapter}.nested.{field}", "validate", [registry, doc],
                             (1, "entities", key, 0, field))

    yield from review_pairs()


def review_pairs():
    def recognition(value, **changes):
        reg = deepcopy(SYNTHETIC)
        reg["adapters"][0].update(recognise={"$callback": "recognise", "return": value}, **changes)
        return reg

    for adapter in ("aba.nacha", "iso20022.camt053", "bai2", "ofx", "iso20022.pain001"):
        for kind, text in (("money", ref("eur")), ("record", {"text": "data"})):
            yield f"review.{adapter}.{kind}.recognise-before-revision", "read_text", [
                ref("registry"), text, {"adapter": adapter, "revision": "bad"}]
            yield f"review.{adapter}.{kind}.revision-before-open", "read_text", [
                ref("registry"), text, {"adapter": adapter, "revision": "bad", "framing": "lines"}]
    for name, revisions, requested in (
        ("exact-inexact", [94], ref("binary64")),
        ("exact-decimal", [ref("decimal")], 94),
        ("array-revisions-number-and-string", [94, "94"], "94"),
        ("string-revisions", "v1|v2", "v2"),
        ("string-revisions-wrong-needle", "v1|v2", ref("eur")),
        ("noncollection-revisions", False, ref("eur")),
        ("array-revisions-mixed-currency", [ref("usd")], ref("eur")),
        ("array-revisions-records", [{"value": 94}], {"value": ref("binary64")}),
    ):
        reg = recognition({"classification": "strong", "revision": requested}, revisions=revisions)
        yield f"review.revisions.{name}", "read_text", [reg, "abc", {"adapter": "synthetic", "revision": requested}]
    for name, answer in (
        ("recognition-before-text", {"classification": False, "revision": ref("eur")}),
        ("reasons-before-revision", {"classification": "strong", "revision": ref("eur"), "reasons": False}),
        ("framing-before-length", {"classification": "strong", "revision": "v1",
                                  "framing": ref("eur"), "record_length": False}),
    ):
        yield f"review.{name}", "read_text", [recognition(answer), "abc", {}]

    missing = ref("unknown")
    validation_pairs = (
        ("aba.nacha", [{"kind": missing, "byte_length": ref("eur")}],
         {"header": {}, "control": missing, "batches": []}),
        ("aba.nacha", [{"kind": "file_header", "byte_length": 94, "raw": False}],
         {"header": {}, "control": missing, "batches": []}),
        ("bai2", [], {"header": missing, "trailer": 999, "groups": [{"trailer": missing, "accounts": False}]}),
        ("bai2", [{"kind": "unknown"}], {"header": missing, "trailer": missing, "groups": False}),
        ("iso20022.camt053", [], {"statements": [{"statement": ref("eur"), "balances": False}]}),
        ("iso20022.camt053", [{"fields": {"statement_id": {"value": "S"}}}],
         {"statements": [{"statement": 0, "currency": "EUR", "balances": False, "entries": False}]}),
        ("ofx", [{"kind": "status", "fields": {"CODE": {"value": ref("eur")}}}], {"statements": False}),
        ("ofx", [{"kind": "transaction", "index": 0, "fields": {}}],
         {"statements": [{"transactions": [0, 999], "period": False}]}),
        ("iso20022.pain001", [], {"header": ref("eur"), "blocks": [{"payment_info": 99, "transactions": False}]}),
        ("iso20022.pain001", [{"fields": {}}],
         {"header": missing, "blocks": [{"payment_info": 0, "transactions": False}, False]}),
    )
    for i, (adapter, records, entities) in enumerate(validation_pairs):
        yield f"review.{adapter}.validate.{i}", "validate", [
            ref("registry"), {"adapter": adapter, "records": records, "entities": entities}]


PREFIX = """load finio
load finio_all
function recogniser(value)
    return {classification: "strong", revision: "v1"}
end function
function reader(source, revision)
    return {records: [], entities: {}}
end function
function validator(doc)
    return []
end function
program main()
    registry = finio_all.registry()
    f {file}= "tests/finio/nacha/payroll.ach"
    payload = read(f)
    document = finio.read_text(registry, payload, {})
"""
CALL_LINE = len(PREFIX.splitlines()) + 1
PROJECTION = {
    "registry": "r.ids", "ids": "r", "find_adapter": "r.id",
    "identify": "[r.classification, count(r.candidates), r.why]",
    "read_file": "[r.adapter, r.revision, r.classification, count(r.records), r.source.origin, r.byte_fidelity]",
    "read_text": "[r.adapter, r.revision, r.classification, count(r.records), r.source.origin, r.byte_fidelity]",
    "validate": "r",
}


def b64(value):
    return base64.b64encode(value).decode("ascii")


def capture(case):
    label, target, args = case
    lib = "finio_all" if target in ("registry", "ids") else "finio"
    call = f"    r = {lib}.{target}({', '.join(map(basic, args))})"
    preamble = PREFIX
    if args and isinstance(args[0], dict) and args[0].get("adapters"):
        for adapter in args[0]["adapters"] if isinstance(args[0]["adapters"], list) else []:
            if not isinstance(adapter, dict):
                continue
            for name, default in (("recognise", '{classification: "strong", revision: "v1"}'),
                                  ("read", "{records: [], entities: {}}"), ("validate", "[]")):
                callback = adapter.get(name)
                if isinstance(callback, dict) and "$callback" in callback:
                    preamble = preamble.replace(f"    return {default}\n", f"    return {basic(callback['return'])}\n", 1)
    program = preamble + call + f"\n    print {PROJECTION[target]}\nend program\n"
    with tempfile.TemporaryDirectory(prefix="finio-value-") as tmp:
        cwd = Path(tmp)
        for folder in ("stdlib", "tests"):
            (cwd / folder).symlink_to(REPO / folder, target_is_directory=True)
        (cwd / "probe.bas").write_text(program, encoding="utf-8")

        def native(*flags):
            return subprocess.run([REPO / "gbasic", *flags, "probe.bas"], cwd=cwd, capture_output=True,
                                  timeout=15, env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C"})

        result = native()
        diagnostic = ("", "", "", "", "")
        if result.returncode:
            machine = native("--json-diagnostics")
            assert (machine.returncode, machine.stdout) == (result.returncode, result.stdout), machine
            error = json.loads(machine.stderr)
            assert error["code"] == "GB_DIAG_RUNTIME_ERROR", (case, error, program)
            diagnostic = (str(error["subcode"]), error["path"], str(error["start"]["line"]),
                          str(error["start"]["column"]), b64(error["message"].encode()))
    return (label, target, b64(json.dumps(args).encode()), str(CALL_LINE), str(result.returncode),
            b64(result.stdout), b64(result.stderr), *diagnostic)


def main():
    cases = list(matrix())
    assert len({case[0] for case in cases}) == len(cases)
    with ThreadPoolExecutor(max_workers=min(os.cpu_count() or 4, 12)) as pool:
        rows = list(pool.map(capture, cases))
    header = "case\ttarget\targs_b64\tcall_line\tstatus\tstdout_b64\tstderr_b64\tcode\tsource\tline\tcolumn\tmessage_b64\n"
    OUT.write_text(header + "".join("\t".join(row) + "\n" for row in rows), encoding="utf-8")
    print(f"{len(rows)} native value cases; {sum(row[4] != '0' for row in rows)} nonzero exits")


if __name__ == "__main__":
    main()
