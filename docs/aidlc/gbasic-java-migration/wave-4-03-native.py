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
    for name, modes in zip(NAMES, [
        ("tracked", "missing-payroll", "directory-payroll", "unrecognised-payroll", "changed-amount", "invalid-amount",
         "other-adapter", "malformed-name"),
        ("tracked", "missing-payroll", "directory-payroll", "unrecognised-payroll", "already-uninterpreted"),
        ("tracked", "missing-payment", "representable-mixed"), ("tracked",), ("tracked",),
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
