#!/usr/bin/env python3
"""Generate and capture native ./gbasic expectations for the Wave 4-04 finio_tutorial matrix.

Covers:
- Every input position (including nested fields and multi-field combinations) of every
  Finio / FinioNacha / FinioWatch / FinioRegistry public function called by the 5
  finio_tutorial examples, crossed with 14 gBASIC value types (unknown, nothing, array,
  record, string, Money USD/EUR, exact int, exact decimal, binary64, wide >=2^31/2^53/2^63,
  negative int).
- File-level malformed inputs for read_file and scan: UTF-8 BOM, invalid UTF-8, truncated,
  wrong format (unpinned and pinned), missing file, directory, and file-as-directory.
- Exact exit status, stdout, full stderr (including stack trace lines), and structured
  --json-diagnostics (code, source, line, column, message).
"""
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
load finio
load finio_all
load finio_nacha
load finio_watch
load finio_registry
reg = finio_all.registry()
adapters = finio_all.adapters()
entries = finio_registry.all(adapters)
doc = finio.read_file(reg, "tests/finio/nacha/payroll.ach", {})
valid_obs = { adapter: "aba.nacha", revision: "unresolved", kind: "unknown_code", detail: "99", where: "drop", seen: "2026-10-01" }
valid_log = finio_watch.observe({}, valid_obs)
"""

VALUES = {
    "unknown": "unknown",
    "nothing": "nothing",
    "array": "[]",
    "record": "{}",
    "string": '"bad"',
    "money_usd": '({USD}"5.00")',
    "money_eur": '({EUR}"5.00")',
    "exact_int": "1",
    "exact_dec": "1.5",
    "binary64": "1.5e0",
    "wide_31": "2147483648",
    "wide_53": "9007199254740993",
    "wide_63": "9223372036854775808",
    "neg_int": "-1",
}

TYPES = (
    "unknown",
    "nothing",
    "array",
    "record",
    "string",
    "money_usd",
    "money_eur",
    "exact_int",
    "exact_dec",
    "binary64",
    "wide_31",
    "wide_53",
    "wide_63",
    "neg_int",
)

# Representative types for nested fields (includes all required categories)
NESTED_TYPES = TYPES


def build_cases():
    # --- 1. finio_nacha.set_field(doc, record_index, concept, text) ---
    # Valid baseline call: finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER          ")
    for t in TYPES:
        yield (
            f"set_field.pos0_doc.{t}",
            "set_field_pos0",
            t,
            f'r = finio_nacha.set_field({VALUES[t]}, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.pos1_index.{t}",
            "set_field_pos1",
            t,
            f'r = finio_nacha.set_field(doc, {VALUES[t]}, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.pos2_concept.{t}",
            "set_field_pos2",
            t,
            f'r = finio_nacha.set_field(doc, 2, {VALUES[t]}, "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.pos3_text.{t}",
            "set_field_pos3",
            t,
            f'r = finio_nacha.set_field(doc, 2, "individual_name", {VALUES[t]})\nprint r.adapter',
        )

    # set_field nested doc fields: records, records[2], records[2].kind, records[2].raw, records[2].fields
    for t in NESTED_TYPES:
        yield (
            f"set_field.nested.doc_records.{t}",
            "set_field_nested_records",
            t,
            f'd = doc\nd.records = {VALUES[t]}\nr = finio_nacha.set_field(d, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.nested.rec2.{t}",
            "set_field_nested_rec2",
            t,
            f'd = doc\nd.records[2] = {VALUES[t]}\nr = finio_nacha.set_field(d, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.nested.rec2_kind.{t}",
            "set_field_nested_rec2_kind",
            t,
            f'd = doc\nd.records[2].kind = {VALUES[t]}\nr = finio_nacha.set_field(d, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.nested.rec2_raw.{t}",
            "set_field_nested_rec2_raw",
            t,
            f'd = doc\nd.records[2].raw = {VALUES[t]}\nr = finio_nacha.set_field(d, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )
        yield (
            f"set_field.nested.rec2_fields.{t}",
            "set_field_nested_rec2_fields",
            t,
            f'd = doc\nd.records[2].fields = {VALUES[t]}\nr = finio_nacha.set_field(d, 2, "individual_name", "ALICE MERCER          ")\nprint r.adapter',
        )

    # set_field multi-field & boundary combinations (precedence + valid + padding/short/long)
    yield (
        "set_field.combo.valid_edit",
        "set_field_combo",
        "valid_edit",
        'r = finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER          ")\nprint r.records[2].fields.individual_name.value + "|" + doc.records[2].fields.individual_name.value',
    )
    yield (
        "set_field.combo.short_text",
        "set_field_combo",
        "short_text",
        'r = finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER")\nprint r.adapter',
    )
    yield (
        "set_field.combo.long_text",
        "set_field_combo",
        "long_text",
        'r = finio_nacha.set_field(doc, 2, "individual_name", "ALICE MERCER EXTRA LONG")\nprint r.adapter',
    )
    yield (
        "set_field.combo.oob_index_and_bad_concept_and_bad_text",
        "set_field_combo",
        "oob_and_bad_concept_and_text",
        'r = finio_nacha.set_field(doc, 999, "no_such", "x")\nprint r.adapter',
    )
    yield (
        "set_field.combo.padding_kind_and_bad_concept_and_bad_text",
        "set_field_combo",
        "padding_kind_and_bad_concept",
        'd = doc\nd.records[2].kind = "padding"\nr = finio_nacha.set_field(d, 2, "no_such", "x")\nprint r.adapter',
    )
    yield (
        "set_field.combo.unknown_kind_and_bad_concept_and_bad_text",
        "set_field_combo",
        "unknown_kind_and_bad_concept",
        'd = doc\nd.records[2].kind = "unknown"\nr = finio_nacha.set_field(d, 2, "no_such", "x")\nprint r.adapter',
    )
    yield (
        "set_field.combo.missing_records_and_bad_index",
        "set_field_combo",
        "missing_records_and_bad_index",
        'r = finio_nacha.set_field({}, -5, "no_such", "x")\nprint r.adapter',
    )
    yield (
        "set_field.combo.bad_concept_and_bad_text",
        "set_field_combo",
        "bad_concept_and_bad_text",
        'r = finio_nacha.set_field(doc, 2, "no_such_concept", 123)\nprint r.adapter',
    )

    # --- 2. finio_nacha.write_doc(doc) ---
    for t in TYPES:
        yield (
            f"write_doc.pos0_doc.{t}",
            "write_doc_pos0",
            t,
            f'w = finio_nacha.write_doc({VALUES[t]})\nprint byte_count(w.text)',
        )
        yield (
            f"write_doc.nested.source.{t}",
            "write_doc_nested_source",
            t,
            f'd = doc\nd.source = {VALUES[t]}\nw = finio_nacha.write_doc(d)\nprint byte_count(w.text)',
        )
        yield (
            f"write_doc.nested.records.{t}",
            "write_doc_nested_records",
            t,
            f'd = doc\nd.records = {VALUES[t]}\nw = finio_nacha.write_doc(d)\nprint byte_count(w.text)',
        )
        yield (
            f"write_doc.nested.terminators.{t}",
            "write_doc_nested_terminators",
            t,
            f'd = doc\nd.source.terminators = {VALUES[t]}\nw = finio_nacha.write_doc(d)\nprint byte_count(w.text)',
        )
        yield (
            f"write_doc.nested.rec0.{t}",
            "write_doc_nested_rec0",
            t,
            f'd = doc\nd.records[0] = {VALUES[t]}\nw = finio_nacha.write_doc(d)\nprint byte_count(w.text)',
        )
        yield (
            f"write_doc.nested.rec0_raw.{t}",
            "write_doc_nested_rec0_raw",
            t,
            f'd = doc\nd.records[0].raw = {VALUES[t]}\nw = finio_nacha.write_doc(d)\nprint byte_count(w.text)',
        )
    yield (
        "write_doc.combo.valid",
        "write_doc_combo",
        "valid",
        'w = finio_nacha.write_doc(doc)\nprint string(byte_count(w.text)) + "|" + string(count(w.loss))',
    )
    yield (
        "write_doc.combo.missing_source_and_bad_records",
        "write_doc_combo",
        "missing_source_and_bad_records",
        'w = finio_nacha.write_doc({ records: 123 })\nprint byte_count(w.text)',
    )
    yield (
        "write_doc.combo.bad_source_and_missing_records",
        "write_doc_combo",
        "bad_source_and_missing_records",
        'w = finio_nacha.write_doc({ source: 123 })\nprint byte_count(w.text)',
    )

    # --- 3. finio.scan(reg, directory) ---
    for t in TYPES:
        yield (
            f"scan.pos0_reg.{t}",
            "scan_pos0",
            t,
            f's = finio.scan({VALUES[t]}, "tests/finio/foreign/")\nprint s.examined',
        )
        yield (
            f"scan.pos1_dir.{t}",
            "scan_pos1",
            t,
            f's = finio.scan(reg, {VALUES[t]})\nprint s.examined',
        )

    # --- 4. finio.read_file(reg, path, options) ---
    for t in TYPES:
        yield (
            f"read_file.pos0_reg.{t}",
            "read_file_pos0",
            t,
            f'd = finio.read_file({VALUES[t]}, "tests/finio/nacha/payroll.ach", {{}})\nprint d.adapter',
        )
        yield (
            f"read_file.pos1_path.{t}",
            "read_file_pos1",
            t,
            f'd = finio.read_file(reg, {VALUES[t]}, {{}})\nprint d.adapter',
        )
        yield (
            f"read_file.pos2_opts.{t}",
            "read_file_pos2",
            t,
            f'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", {VALUES[t]})\nprint d.adapter',
        )
        yield (
            f"read_file.nested.opt_adapter.{t}",
            "read_file_opt_adapter",
            t,
            f'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", {{ adapter: {VALUES[t]} }})\nprint d.adapter',
        )
        yield (
            f"read_file.nested.opt_revision.{t}",
            "read_file_opt_revision",
            t,
            f'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", {{ revision: {VALUES[t]} }})\nprint d.adapter',
        )
    yield (
        "read_file.combo.unknown_option_key",
        "read_file_combo",
        "unknown_option_key",
        'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", { bogus_opt: 1 })\nprint d.adapter',
    )
    yield (
        "read_file.combo.pinned_adapter_and_bad_revision",
        "read_file_combo",
        "pinned_adapter_and_bad_revision",
        'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", { adapter: "aba.nacha", revision: "2099" })\nprint d.adapter',
    )
    yield (
        "read_file.combo.bad_adapter_and_bad_revision",
        "read_file_combo",
        "bad_adapter_and_bad_revision",
        'd = finio.read_file(reg, "tests/finio/nacha/payroll.ach", { adapter: "no.such", revision: "2099" })\nprint d.adapter',
    )

    # --- 5. finio.validate(reg, doc) ---
    for t in TYPES:
        yield (
            f"validate.pos0_reg.{t}",
            "validate_pos0",
            t,
            f'v = finio.validate({VALUES[t]}, doc)\nprint count(v)',
        )
        yield (
            f"validate.pos1_doc.{t}",
            "validate_pos1",
            t,
            f'v = finio.validate(reg, {VALUES[t]})\nprint count(v)',
        )
        yield (
            f"validate.nested.doc_adapter.{t}",
            "validate_nested_adapter",
            t,
            f'd = doc\nd.adapter = {VALUES[t]}\nv = finio.validate(reg, d)\nprint count(v)',
        )
        yield (
            f"validate.nested.doc_records.{t}",
            "validate_nested_records",
            t,
            f'd = doc\nd.records = {VALUES[t]}\nv = finio.validate(reg, d)\nprint count(v)',
        )
        yield (
            f"validate.nested.doc_entities.{t}",
            "validate_nested_entities",
            t,
            f'd = doc\nd.entities = {VALUES[t]}\nv = finio.validate(reg, d)\nprint count(v)',
        )
    yield (
        "validate.combo.missing_adapter_and_bad_records",
        "validate_combo",
        "missing_adapter_and_bad_records",
        'v = finio.validate(reg, { records: 123 })\nprint count(v)',
    )
    yield (
        "validate.combo.unknown_adapter_and_bad_records",
        "validate_combo",
        "unknown_adapter_and_bad_records",
        'v = finio.validate(reg, { adapter: "no.such", records: 123 })\nprint count(v)',
    )

    # --- 6. finio_watch.observe, observations_for, review_queue, finio_registry.all ---
    for t in TYPES:
        yield (
            f"watch_observe.pos0_log.{t}",
            "watch_observe_pos0",
            t,
            f'l = finio_watch.observe({VALUES[t]}, valid_obs)\nprint count(keys(l))',
        )
        yield (
            f"watch_observe.pos1_obs.{t}",
            "watch_observe_pos1",
            t,
            f'l = finio_watch.observe({{}}, {VALUES[t]})\nprint count(keys(l))',
        )
        yield (
            f"watch_observations_for.pos0_log.{t}",
            "watch_obs_for_pos0",
            t,
            f'o = finio_watch.observations_for({VALUES[t]}, "aba.nacha")\nprint count(o)',
        )
        yield (
            f"watch_observations_for.pos1_adapter.{t}",
            "watch_obs_for_pos1",
            t,
            f'o = finio_watch.observations_for(valid_log, {VALUES[t]})\nprint count(o)',
        )
        yield (
            f"watch_review_queue.pos0_entries.{t}",
            "watch_review_queue_pos0",
            t,
            f'q = finio_watch.review_queue({VALUES[t]}, valid_log, "2027-10-01")\nprint count(q)',
        )
        yield (
            f"watch_review_queue.pos1_log.{t}",
            "watch_review_queue_pos1",
            t,
            f'q = finio_watch.review_queue(entries, {VALUES[t]}, "2027-10-01")\nprint count(q)',
        )
        yield (
            f"watch_review_queue.pos2_today.{t}",
            "watch_review_queue_pos2",
            t,
            f'q = finio_watch.review_queue(entries, valid_log, {VALUES[t]})\nprint count(q)',
        )
        yield (
            f"registry_all.pos0_adapters.{t}",
            "registry_all_pos0",
            t,
            f'e = finio_registry.all({VALUES[t]})\nprint count(e)',
        )

    # Nested obs fields in finio_watch.observe
    for field in ("adapter", "revision", "kind", "detail", "where", "seen"):
        for t in ("unknown", "nothing", "exact_int", "array", "record", "money_usd", "wide_63"):
            yield (
                f"watch_observe.nested.obs_{field}.{t}",
                f"watch_observe_nested_{field}",
                t,
                f'o = valid_obs\no.{field} = {VALUES[t]}\nl = finio_watch.observe({{}}, o)\nprint count(keys(l))',
            )
    yield (
        "watch_observe.combo.detail_over_64_bytes",
        "watch_observe_combo",
        "detail_over_64_bytes",
        'o = valid_obs\no.detail = "01234567890123456789012345678901234567890123456789012345678901234"\nl = finio_watch.observe({}, o)\nprint count(keys(l))',
    )

    # --- 7. File-level malformed inputs for read_file & scan ---
    for kind in (
        "bom",
        "invalid_utf8",
        "truncated",
        "wrong_format",
        "wrong_format_pinned_nacha",
        "missing_file",
        "directory",
    ):
        opts = '{ adapter: "aba.nacha" }' if kind == "wrong_format_pinned_nacha" else "{}"
        yield (
            f"malformed.read_file.{kind}",
            "malformed_read_file",
            kind,
            f'd = finio.read_file(reg, "@fixture@", {opts})\nprint d.adapter + "|" + string(count(d.records)) + "|" + string(count(finio.validate(reg, d)))',
        )
    for kind in ("mixed_malformed_dir", "missing_dir", "file_as_dir"):
        yield (
            f"malformed.scan.{kind}",
            "malformed_scan",
            kind,
            's = finio.scan(reg, "@fixture@")\nprint string(s.examined) + "|" + string(count(s.unknown)) + "|" + string(count(s.ambiguous)) + "|" + string(count(s.unreadable))',
        )


    for name, expression in (
        ("read-corrupt-registry-and-options", "finio.read_file({adapters: []}, \"tests/finio/nacha/payroll.ach\", {adapter: \"bad\", framing: \"bad\"})"),
        ("read-empty-registry-with-ids", "finio.read_file({adapters: [], ids: [\"other\"]}, \"tests/finio/nacha/payroll.ach\", {})"),
        ("read-path-precedes-options", "finio.read_file(42, \"tests/finio/nacha/definitely-missing.ach\", nothing)"),
        ("read-option-unknown-origin", "finio.read_file(reg, \"tests/finio/nacha/payroll.ach\", {origin: unknown}).source.origin"),
        ("scan-empty-record-registry", "finio.scan({adapters: [], ids: []}, \"tests/finio/foreign\").examined"),
        ("scan-bad-adapters", "finio.scan({adapters: nothing}, \"tests/finio/foreign\").examined"),
        ("validate-map-record-and-header", "finio.validate(reg, {adapter: \"aba.nacha\", records: [false], entities: {header: {}}})"),
        ("validate-typed-and-malformed-record", "finio.validate(reg, {adapter: \"aba.nacha\", records: [false], entities: {header: {}}})"),
        ("validate-typed-empty-records", "finio.validate(reg, {adapter: \"aba.nacha\", records: [], entities: {header: {}}})"),
        ("validate-boolean-batch-entries", 'finio.validate(reg, {adapter: "aba.nacha", records: [], entities: {header: unknown, control: unknown, batches: [{control: 0, entries: false}]}})'),
        ("write-typed-string-raw", "type(finio_nacha.write_doc({source: {terminators: []}, records: [{raw: \"A\"}]}))"),
        ("write-typed-missing-raw", "finio_nacha.write_doc({source: {terminators: []}, records: [{}]})"),
        ("set-typed-negative-and-bad-concept", "finio_nacha.set_field(doc, -2, \"bad\", \"x\")"),
        ("watch-bad-log-row-and-adapter", "finio_watch.observations_for({key: 1}, nothing)"),
        ("watch-unrelated-scalar-log-entry", "count(finio_watch.observe({unrelated: 1}, valid_obs))"),
        ("watch-colliding-scalar-log-entry", "count(finio_watch.observe({ \"aba.nacha/unresolved/unknown_code/99\": 1 }, valid_obs))"),
        ("queue-bad-entry-and-bad-log", "finio_watch.review_queue([nothing], [], nothing)"),
        ("queue-no-due-and-bad-log", "finio_watch.review_queue([], [], nothing)"),
        ("queue-bad-log-typed-null", "finio_watch.review_queue([], nothing, nothing)"),
        ("registry-typed-null", "finio_registry.all(nothing)"),
    ):
        yield f"review.{name}", "review", name, f"print {expression}"
    for name, options in (
        ("framing-record", '{framing: {}, record_length: nothing}'),
        ("framing-money", '{framing: {USD}"5.00"}'),
        ("fixed-string-length", '{framing: "fixed", record_length: "bad"}'),
        ("fixed-fractional-length", '{framing: "fixed", record_length: 1.5}'),
        ("fixed-wide-length", '{framing: "fixed", record_length: 2147483648}'),
        ("terminated-boolean-terminator", '{framing: "terminated", record_terminator: false}'),
        ("lines-ignore-length-and-terminator", '{framing: "lines", record_length: [], record_terminator: nothing}'),
    ):
        yield (
            f"review.{name}",
            "review",
            name,
            f'print finio.read_file(reg, "tests/finio/nacha/payroll.ach", {options}).source.record_length',
        )


    yield from document_cases()


def document_cases():
    formats = (
        ("nacha", "aba.nacha", "nacha/bad_total.ach", "header: unknown, control: unknown, batches: []", "batches"),
        ("camt", "iso20022.camt053", "camt/bad_balance.xml", "statements: []", "statements"),
        ("pain", "iso20022.pain001", "pain/bad_block_sum.xml", "header: unknown, blocks: []", "blocks"),
        ("bai2", "bai2", "bai2/bad_total.bai", "header: unknown, trailer: unknown, groups: []", "groups"),
        ("ofx", "ofx", "ofx/duplicate_fitid.ofx", "statements: []", "statements"),
    )
    for fmt, adapter, path, entities, collection in formats:
        shapes = {
            "empty": "{}",
            "adapter_only": f'{{adapter: "{adapter}", revision: "probe"}}',
            "minimal": (f'{{adapter: "{adapter}", revision: "probe", records: [], entities: {{{entities}}}, '
                        'source: {text: "<Document/>", terminators: []}}'),
            "wrong_records": "d\nd.records = false",
            "wrong_entities": "d\nd.entities = false",
            "empty_entities": "d\nd.entities = {}",
            "wrong_nested_collection": f"d\nd.entities.{collection} = false",
            "wrong_nested_item": f"d\nd.entities.{collection} = [false]",
            "wrong_nested_detail": {
                "nacha": "d\nd.entities.batches = [{header: 0, control: unknown, entries: false}]",
                "camt": "d\nd.entities.statements = [{statement: 0}]",
                "pain": "d\nd.entities.blocks = [{payment_info: 0}]",
                "bai2": "d\nd.entities.groups = [{trailer: unknown}]",
                "ofx": "d\nd.entities.statements = [{transactions: [0], period: unknown}]",
            }[fmt],
            "wrong_source": "d\nd.source = false",
            "empty_source": "d\nd.source = {}",
            "non_string_text": "d\nd.source.text = false",
            "missing_revision": "{adapter: d.adapter, records: d.records, entities: d.entities, source: d.source}",
            "typical": ("{adapter: t.adapter, revision: t.revision, records: t.records, entities: t.entities, "
                        "source: {text: t.source.text, terminators: t.source.terminators}}"),
        }
        minimal = shapes["minimal"]
        ops = {
            "validate": 'print join(finio.validate(reg, d).code, ",")',
            "classify": 'print finio.classify_write(reg, d).classification',
            "write_text": 'print finio.write_text(reg, d, true).text',
            "write_file": 'print finio.write_file(reg, d, "@fixture@", true).text',
        }
        for shape, expr in shapes.items():
            expr = expr.replace("d\nd.", minimal + "\nd.", 1)
            prep = (
                f't = finio.read_file(reg, "tests/finio/{path}", {{}})\n'
                if shape == "typical" else (f"d = {minimal}\n" if shape == "missing_revision" else "")
            )
            for op, expression in ops.items():
                token = f"{fmt}:{shape}:{op}"
                yield f"document.{fmt}.{shape}.{op}", "document", token, prep + "d = " + expr + "\n" + expression


def populate_malformed_fixture(fixture: Path, kind: str):
    payroll = (ROOT / "tests/finio/nacha/payroll.ach").read_bytes()
    if kind == "bom":
        fixture.write_bytes(b"\xef\xbb\xbf" + payroll)
    elif kind == "invalid_utf8":
        # Replace individual_name bytes in record 2 (after 2 lines of 95 bytes) with invalid UTF-8
        mut = bytearray(payroll)
        # Put invalid UTF-8 inside entry detail individual_name (line 2 offset 54..58)
        off = 95 * 2 + 54
        mut[off:off + 4] = b"\xff\xfe\x80\x81"
        fixture.write_bytes(bytes(mut))
    elif kind == "truncated":
        fixture.write_bytes(payroll[:40])
    elif kind in ("wrong_format", "wrong_format_pinned_nacha"):
        fixture.write_bytes(b"not a financial file at all\njust plain text\n")
    elif kind == "missing_file" or kind == "missing_dir":
        pass  # do not create
    elif kind == "directory":
        fixture.mkdir()
    elif kind == "file_as_dir":
        fixture.write_bytes(b"hello\n")
    elif kind == "mixed_malformed_dir":
        fixture.mkdir()
        (fixture / "01_bom.ach").write_bytes(b"\xef\xbb\xbf" + payroll)
        mut = bytearray(payroll)
        mut[95 * 2 + 54:95 * 2 + 58] = b"\xff\xfe\x80\x81"
        (fixture / "02_bad_utf8.ach").write_bytes(bytes(mut))
        (fixture / "03_truncated.ach").write_bytes(payroll[:40])
        (fixture / "04_wrong.txt").write_bytes(b"not a financial file at all\n")


def capture(native: Path, case):
    ident, method, arg_token, probe = case
    with tempfile.TemporaryDirectory(prefix="wave404-mat-") as tmp:
        source = Path(tmp) / "probe.bas"
        fixture = Path(tmp) / "fixture"
        if ident.startswith("malformed."):
            populate_malformed_fixture(fixture, arg_token)
        probe_text = probe.replace("@fixture@", str(fixture))
        source.write_text(SETUP + probe_text + "\nend program\n", encoding="utf-8")

        def run(*flags):
            return subprocess.run(
                [str(native), *flags, str(source)],
                cwd=ROOT,
                timeout=15,
                capture_output=True,
                env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C.UTF-8", "TZ": "UTC"},
            )

        result = run()
        err = (
            result.stderr
            .replace(os.fsencode(source), b"<matrix caller>")
            .replace(os.fsencode(fixture), b"<fixture>")
        )
        out = result.stdout.replace(os.fsencode(fixture), b"<fixture>")
        if result.returncode == 1:
            diag_res = run("--json-diagnostics")
            # --json-diagnostics may emit multiple JSON lines (e.g. warnings then error); take last
            lines = [ln for ln in diag_res.stderr.decode("utf-8", errors="replace").splitlines() if ln.strip()]
            error = json.loads(lines[-1])
            assert error["code"] == "GB_DIAG_RUNTIME_ERROR", (ident, error)
            metadata = [
                error["subcode"],
                error["path"].replace(str(source), "<matrix caller>"),
                error["start"]["line"],
                error["start"]["column"],
                error["message"].replace(str(fixture), "<fixture>"),
            ]
        else:
            assert result.returncode == 0, (ident, result.returncode, result.stderr)
            metadata = [0, "", 0, 0, ""]
    return [
        ident,
        method,
        str(result.returncode),
        *metadata,
        base64.b64encode(out).decode(),
        base64.b64encode(err).decode(),
        base64.b64encode(arg_token.encode()).decode(),
    ]


def main():
    cli = argparse.ArgumentParser(description=__doc__)
    cli.add_argument("native", type=Path, nargs="?", default=ROOT / "gbasic")
    opts = cli.parse_args()
    output = ROOT / "java/src/test/resources/wave-4-04-finio-tutorial-native-matrix.tsv"
    all_cases = list(build_cases())
    with ThreadPoolExecutor(max_workers=12) as executor:
        rows = list(executor.map(lambda c: capture(opts.native.resolve(), c), all_cases))
    assert len({row[0] for row in rows}) == len(rows), "duplicate case IDs"
    output.write_text(
        "id\tmethod\texit\tcode\tsource\tline\tcolumn\tmessage\tstdout\tstderr\targuments\n"
        + "".join("\t".join(map(str, row)) + "\n" for row in rows),
        encoding="utf-8",
    )
    ok_count = sum(1 for r in rows if r[2] == "0")
    err_count = sum(1 for r in rows if r[2] != "0")
    print(f"Captured {len(rows)} native cases ({ok_count} exit=0, {err_count} exit=1) -> {output}")


if __name__ == "__main__":
    main()
