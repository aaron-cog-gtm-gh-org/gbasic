#!/usr/bin/env python3
"""Capture complete native CLI results for the five-format cookbook recipe."""

import base64
import json
import os
from pathlib import Path
import shutil
import subprocess
import tempfile

REPO = Path(__file__).resolve().parents[1]
RECIPE = Path("examples/finio_cookbook/06_one_call_five_formats.bas")
OUT = REPO / "java/src/test/resources/wave-4-02-finio-file-matrix.tsv"
FILES = (
    "nacha/payroll.ach", "bai2/statement.bai", "camt/statement.xml",
    "ofx/statement_v1.ofx", "pain/payments.xml",
)
MUTATIONS = ("bom", "invalid_utf8", "truncated", "wrong_format", "missing", "directory")


def b64(value):
    return base64.b64encode(value).decode("ascii")


def mutate(path, mutation):
    original = path.read_bytes()
    if mutation == "missing" or mutation == "directory":
        path.unlink()
        if mutation == "directory":
            path.mkdir()
    elif mutation == "bom":
        path.write_bytes(b"\xef\xbb\xbf" + original)
    elif mutation == "invalid_utf8":
        offset = original.index(b"<MsgId>") + len(b"<MsgId>") if path.suffix == ".xml" else len(original) // 2
        path.write_bytes(original[:offset] + b"\xff" + original[offset + 1:])
    elif mutation == "truncated":
        path.write_bytes(original[:len(original) // 2])
    else:
        path.write_bytes(b"not a financial file\n")


def capture(cwd, filename, mutation):
    def native(*args):
        return subprocess.run(
            [REPO / "gbasic", *args, RECIPE], cwd=cwd, capture_output=True, timeout=30,
            env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C"},
        )

    fixtures = cwd / "tests/finio"
    for original in FILES:
        target = fixtures / original
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(REPO / "tests/finio" / original, target)
    if filename:
        mutate(fixtures / filename, mutation)
    result = native()
    assert result.returncode in (0, 1), result
    diagnostic = ("", "", "", "", "")
    if result.returncode:
        machine = native("--json-diagnostics")
        assert (machine.returncode, machine.stdout) == (result.returncode, result.stdout), machine
        error = json.loads(machine.stderr)
        diagnostic = (str(error["subcode"]), error["path"], str(error["start"]["line"]),
                      str(error["start"]["column"]), b64(error["message"].encode("utf-8")))
    shutil.rmtree(fixtures)
    return (filename, mutation, str(result.returncode), b64(result.stdout), b64(result.stderr), *diagnostic)


def main():
    modules = subprocess.check_output([REPO / "gbasic", "--modules"])
    assert b"xml\tbuilt\tlibxml2" in modules, "Build gbasic with libxml2 first"
    with tempfile.TemporaryDirectory(prefix="finio-file-matrix-") as tmp:
        cwd = Path(tmp)
        for directory in ("examples", "stdlib"):
            (cwd / directory).symlink_to(REPO / directory, target_is_directory=True)
        rows = [capture(cwd, "", "tracked")]
        rows.extend(capture(cwd, filename, mutation) for filename in FILES for mutation in MUTATIONS)
    header = "fixture\tmutation\tstatus\tstdout_b64\tstderr_b64\tcode\tsource\tline\tcolumn\tmessage_b64\n"
    OUT.write_text(header + "".join("\t".join(row) + "\n" for row in rows), encoding="utf-8")
    print(f"{len(rows)} native file cases; {sum(row[2] != '0' for row in rows)} nonzero exits")


if __name__ == "__main__":
    main()
