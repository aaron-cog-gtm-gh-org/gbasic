import argparse
import base64
import os
from pathlib import Path
import subprocess


ROOT = Path(__file__).resolve().parents[3]
PREFIX = "org.gbasic.migration.examples."
PROGRAMS = (
    ("adventure/Adventure", "adventure/adventure", b"loo"),
    ("bag/Bag", "bag/bag", b"n"),
    ("bag/GeneratedAdventure", "bag/generated_adventure", b"loo"),
    ("InputTest", "input_test", b"Ada"),
    ("InputBirthYearConcatTest", "input_birth_year_concat_test", b"Ada"),
    ("InputNumberIntegrationTest", "input_number_integration_test", b"4"),
    ("InputTrimmedIntegrationTest", "input_trimmed_integration_test", b"  Ada  "),
)


def scenarios():
    for entry, source, partial in PROGRAMS:
        for label, data in (("eof", b""), ("blank", b"\n"), ("partial", partial)):
            yield entry, source, label, data
    for label, data in (
        ("area-eof", b"n\n1"),
        ("area-number-eof", b"n\n1\nroom\ndesc"),
        ("area-invalid-number", b"n\n1\nroom\ndesc\nnope"),
        ("area-blank-number", b"n\n1\nroom\ndesc\n\n"),
        ("item-eof", b"n\n3"),
        ("trigger-eof", b"n\n5"),
        ("save-eof", b"n\n9"),
        ("load-eof", b"n\n10"),
    ):
        yield "bag/Bag", "bag/bag", label, data
    yield "XlsxTryOpenTest", "xlsx_try_open_test", "missing-argument", b""


def b64(value):
    return base64.b64encode(value).decode("ascii")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--gbasic", required=True, type=Path)
    binary = parser.parse_args().gbasic.resolve(strict=True)
    rows = ["# case\tjava-class\tstdin-base64\tstdout-base64\tstderr-base64\tstatus"]
    for entry, source, label, data in scenarios():
        result = subprocess.run(
            [str(binary), f"examples/{source}.bas"], input=data, capture_output=True,
            cwd=ROOT, env={**os.environ, "GBASIC_PATH": "stdlib", "LC_ALL": "C"}, timeout=5,
        )
        assert result.returncode in (0, 1), (source, label, result.returncode)
        rows.append("\t".join((f"{source}/{label}", PREFIX + entry.replace("/", "."),
                              b64(data), b64(result.stdout), b64(result.stderr), str(result.returncode))))
    fixture = ROOT / "java/src/test/resources/stdin-native.tsv"
    fixture.write_text("\n".join(rows) + "\n", encoding="ascii")


if __name__ == "__main__":
    main()
