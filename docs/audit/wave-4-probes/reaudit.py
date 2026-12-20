"""Replay retained cases, with one untrapped native process per call."""
import argparse
import base64
from collections import Counter
from concurrent.futures import ThreadPoolExecutor
import json
import os
from pathlib import Path
import subprocess

from audit import JAVA, R, W, classes, cp, env, run
from package_evidence import capture, encode, read_rows, write_rows

ARCHIVE = Path(__file__).resolve().parent
SETS = ('bulk', 'strict', 'focused', 'fresh')
WORKERS = int(os.environ.get('WAVE4_JOBS', '8'))


def inputs(kind):
    if kind == 'fresh':
        from fresh import fresh_inputs
        return fresh_inputs()
    rows = []
    for old in read_rows(ARCHIVE / f'{kind}.jsonl.gz'):
        rows.append(dict(id=old['id'], name=old['name'],
                         basic=old['basic'].replace(old['work'], str(W)),
                         java_expression=old['java_expression'].replace(old['work'], str(W))))
    return rows


def prepare_fixtures():
    for fixture in read_rows(ARCHIVE / 'fixtures.jsonl.gz'):
        p = W / fixture['path']
        if fixture['kind'] == 'directory':
            p.mkdir(parents=True, exist_ok=True)
        elif fixture['kind'] == 'file':
            p.parent.mkdir(parents=True, exist_ok=True)
            p.write_bytes(base64.b64decode(fixture['bytes_b64']))
        elif p.exists():
            raise RuntimeError(f'Expected an absent file: {p}')


def parallel(fn, items):
    with ThreadPoolExecutor(max_workers=WORKERS) as pool:
        yield from pool.map(fn, items)


def native_call(task):
    kind, row = task
    path = W / kind / f"{row['id']}.bas"
    try:
        p = run([str(R / 'gbasic'), str(path)])
        diag = None
        if p.returncode != 0:
            metadata = run([str(R / 'gbasic'), '--json-diagnostics', str(path)])
            diags = [json.loads(line) for line in metadata.stderr.splitlines() if line.startswith(b'{')]
            diag = diags[-1] if diags else None
        result = capture(p.returncode, diag and diag['subcode'], encode(p.stdout), encode(p.stderr))
        return dict(**row, native=result, native_json_diagnostic=diag)
    except subprocess.TimeoutExpired as exc:
        return dict(**row, native=None, capture_error=f'native timed out: {exc.timeout}s',
                    partial_stdout_b64=encode(exc.stdout or b''), partial_stderr_b64=encode(exc.stderr or b''))


def native(kinds):
    prepare_fixtures()
    for kind in kinds:
        rows = inputs(kind)
        folder = W / kind
        folder.mkdir(parents=True, exist_ok=True)
        for row in rows:
            (folder / f"{row['id']}.bas").write_text(row['basic'], encoding='utf-8')
        write_rows(W / f'{kind}-native.jsonl.gz', parallel(native_call, ((kind, row) for row in rows)))
        print(f'{kind}: {len(rows)} native calls captured', flush=True)


def java_group(task):
    kind, rows = task
    name = f"Replay_{kind}_{rows[0]['id']}"
    path = W / 'drivers' / f'{name}.java'
    dest = W / 'java' / kind
    body = '\n'.join(f'probe({json.dumps(str(dest / str(row["id"])))},() -> {row["java_expression"]});' for row in rows)
    driver = JAVA.replace('  interface Call', '''  @SuppressWarnings("unchecked")
  static Object openRecords(Object text, Object opts) {
    return Finio.openText(new Finio.Raw((String) text), (Map<String,Object>) opts).records();
  }
  @SuppressWarnings("unchecked")
  static Object makeLocation(Object kind, Object opts) {
    return Finio.location((String) kind, (Map<String,Object>) opts);
  }
  @SuppressWarnings("unchecked")
  static Object lossNote(Object kind, Object detail) {
    return Finio.lossNote((String) kind, (Map<String,Object>) detail);
  }
  interface Call''')
    path.write_text(driver.replace('NAME', name).replace('BODY', body), encoding='utf-8')
    for cmd in (['javac', '-cp', cp, '-d', str(classes), str(path)], ['java', '-Xmx128m', '-cp', cp, name]):
        subprocess.run(cmd, cwd=R, env=env, check=True, timeout=60)


def java(kinds):
    prepare_fixtures()
    classes.mkdir(parents=True, exist_ok=True)
    (W / 'drivers').mkdir(exist_ok=True)
    for kind in kinds:
        (W / 'java' / kind).mkdir(parents=True, exist_ok=True)
        rows = inputs(kind)
        width = 100 if kind == 'bulk' else len(rows)
        list(parallel(java_group, ((kind, rows[i:i+width]) for i in range(0, len(rows), width))))
        print(f'{kind}: {len(rows)} Java calls captured', flush=True)


def collect(kinds, output):
    output.mkdir(parents=True, exist_ok=True)
    for kind in kinds:
        counts = Counter()

        def compare():
            for row in read_rows(W / f'{kind}-native.jsonl.gz'):
                java_kind = 'bulk' if kind == 'strict' else kind
                path = W / 'java' / java_kind / str(row['id'])
                n = row['native']
                try:
                    status, *codes = path.with_suffix('.js').read_text().splitlines()
                    j = capture(int(status), codes[0] if codes else None, encode(path.with_suffix('.jo').read_bytes()),
                                encode(path.with_suffix('.je').read_bytes()))
                except (FileNotFoundError, ValueError):
                    j = None
                row['java'] = j
                if n is None or j is None:
                    row['status'] = 'unresolved'
                    row['reasons'] = [row.get('capture_error', 'Java per-call capture missing')]
                else:
                    def compare_tuple(engine, caller):
                        err = base64.b64decode(engine['stderr_b64']).replace(os.fsencode(caller), b'<PROBE>.bas')
                        return engine['status'], engine['code'], engine['stdout_b64'], err

                    ncaller = W / kind / f"{row['id']}.bas"
                    jcaller = path.with_suffix('.bas')
                    row['status'] = 'match' if compare_tuple(n, ncaller) == compare_tuple(j, jcaller) else 'differ'
                    if row['status'] == 'differ' and (
                            row['name'] in ('finance.accrue.1=i31', 'large exact rate', 'fresh.finance.accrue.wide')
                            and n['stdout_b64'] == encode(b'17650551237.528869\n')
                            and j['stdout_b64'] == encode(b'17650551237.528871\n')
                            and n['status'] == j['status'] == 0 and n['stderr_b64'] == j['stderr_b64'] == ''):
                        row['finding'] = 'F4'
                        row['accepted'] = True
                    elif row['status'] == 'differ' and row['name'] in (
                            'fresh.slice.record.0.999999999999999945',
                            'fresh.coverage.offset.0.999999999999999945',
                            'fresh.nacha.set.0.999999999999999945'):
                        row['finding'] = 'F7'
                    elif row['status'] == 'differ' and row['name'] in (
                            'fresh.open.width.0.999999999999999945',
                            'fresh.open.width.1.000000000000000111',
                            'fresh.read.width.1.000000000000000111',
                            'fresh.read-file.width.0.999999999999999945',
                            'fresh.read-file.width.1.000000000000000111'):
                        row['finding'] = 'F8'
                counts[row['status']] += 1
                if row.get('accepted'):
                    counts['accepted'] += 1
                yield row

        write_rows(output / f'{kind}.jsonl.gz', compare())
        print(f"{kind}: {sum(counts[s] for s in ('match','differ','unresolved'))} rows; "
              f"match={counts['match']} differ={counts['differ']} accepted={counts['accepted']} unresolved={counts['unresolved']}")


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('action', choices=('native', 'java', 'collect'))
    parser.add_argument('sets', nargs='*', choices=SETS)
    parser.add_argument('--output', type=Path, default=W / 'bundle')
    args = parser.parse_args()
    if args.action == 'native':
        native(args.sets)
    elif args.action == 'java':
        if 'strict' in args.sets:
            parser.error('strict reuses the bulk Java groups')
        java(args.sets)
    else:
        collect(args.sets, args.output)
