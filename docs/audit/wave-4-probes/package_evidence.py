import argparse
import base64
from collections import Counter
import gzip
import json
from pathlib import Path
import re

from audit import W

SETS = {
    'bulk': 'bulk.jsonl',
    'strict': 'probes.jsonl',
    'focused': 'focused.jsonl',
}
EXPECTED = {
    'bulk': (9398, 90, 256),
    'strict': (1263, 12, 0),
    'focused': (120, 10, 0),
}
CATEGORIES = {
    'nan-slice': ('F1', (1, 0, 1)),
    'nan-framing': ('F1', (0, 0, 1)),
    'registry-boolean-and-diagnostic': ('F2', (34, 4, 4)),
    'unordered-classification': ('F3', (54, 7, 1)),
    'accrual-factor-precision': ('F4', (1, 0, 1)),
    'process-wide-warning-deduplication': ('F5', (0, 1, 2)),
}


def read_rows(path):
    fopen = gzip.open if path.suffix == '.gz' else open
    with fopen(path, 'rt', encoding='utf-8') as stream:
        yield from map(json.loads, stream)


def write_rows(path, rows):
    with path.open('wb') as raw, gzip.GzipFile(filename='', fileobj=raw, mode='wb', mtime=0) as zipped:
        for row in rows:
            zipped.write((json.dumps(row, ensure_ascii=True, separators=(',', ':')) + '\n').encode())


def encode(data):
    return base64.b64encode(data).decode('ascii')


def capture(status, code, stdout, stderr):
    return dict(status=status, code=int(code) if code else None, stdout_b64=stdout, stderr_b64=stderr)


def java_capture(i):
    p = W / 'probes' / str(i)
    try:
        status, *codes = p.with_suffix('.js').read_text().splitlines()
        return capture(int(status), next(iter(codes), ''), encode(p.with_suffix('.jo').read_bytes()),
                       encode(p.with_suffix('.je').read_bytes()))
    except (FileNotFoundError, ValueError):
        return None


def java_inputs():
    pattern = re.compile(r'^ *probe\("[^"\n]*/(\d+)",\(\) -> (.*)\);$', re.M)
    for p in sorted((W / 'probes').glob('*.java')):
        for i, expression in pattern.findall(p.read_text()):
            yield int(i), expression


def chunks():
    for p in sorted((W / 'bulk').glob('*.bas'), key=lambda f: int(f.stem)):
        source = p.read_text()
        stderr = p.with_suffix('.stderr')
        yield dict(id=int(p.stem), basic=source,
                   row_ids=list(map(int, re.findall(r'^print "~~~audit~(\d+)~~~"$', source, re.M))),
                   stderr_b64=encode(stderr.read_bytes() if stderr.exists() else b''))


def classify(row, batch_stderr):
    n, j, name = row['native'], row['java'], row['name']
    reasons = [row['capture_error']] if 'capture_error' in row else []
    if n is None:
        reasons.append('native per-row capture missing')
    if j is None:
        reasons.append('Java per-row capture missing')
    if 'native_chunk' in row:
        if batch_stderr:
            reasons.append('native stderr is shared by the trapped chunk; warnings cannot be assigned reliably to individual rows')
        if j is not None and b'warning:' in base64.b64decode(j['stderr_b64']):
            reasons.append('Java emitted a warning; the corresponding native per-row stderr is unavailable')
    if reasons:
        return dict(status='unresolved', reasons=reasons)
    nerr, jerr = (base64.b64decode(c['stderr_b64']) for c in (n, j))
    if 'native_chunk' in row:
        jerr = jerr.replace(f"{row['work']}/probes/{row['id']}.bas".encode(), b'<PROBE>')
    if (n['status'], n['code'], n['stdout_b64'], nerr) == (j['status'], j['code'], j['stdout_b64'], jerr):
        return dict(status='match')

    nout, jout = (base64.b64decode(c['stdout_b64']) for c in (n, j))
    if (name.startswith('finio.classify_write.') or name == 'classify fallback') and (
            n['status'] == j['status'] == 0 and nerr == jerr and json.loads(nout) == json.loads(jout)):
        key = 'unordered-classification'
    elif (name.startswith('finio.check_registry_entry.') or name.startswith('registry implementation ')) and (
            b'without implementation_allowed being true (Axiom 12)' in jerr and b'Finio.checkRegistryEntry' in jerr):
        key = 'registry-boolean-and-diagnostic'
    elif (name == 'finio.source_value.1.0.length=nan' or name == 'nan source slice') and (
            n['status'] == j['status'] == 0 and nerr == jerr and nout.replace(b'"raw":"abc"', b'"raw":""') == jout):
        key = 'nan-slice'
    elif name == 'read-options.fixed.record_length=nan' and (
            nout == b'1\n' and j['code'] == 1003 and b'finio.bas:72:13: byte_slice:' in jerr):
        key = 'nan-framing'
    elif name in ('finance.accrue.1=i31', 'large exact rate') and (
            nout == b'17650551237.528869\n' and jout == b'17650551237.528871\n' and nerr == jerr):
        key = 'accrual-factor-precision'
    elif (name == 'finance.pv.0=i53' or name.startswith('finance warning ')) and (
            n['status'] == j['status'] and n['code'] == j['code'] and nout == jout
            and nerr.startswith(b'warning: ') and b'[2112]\n' in nerr and nerr.partition(b'\n')[2] == jerr):
        key = 'process-wide-warning-deduplication'
    else:
        return dict(status='differ', category='unclassified', finding=None)
    return dict(status='differ', category=key, finding=CATEGORIES[key][0])


def pack(out):
    out.mkdir(parents=True, exist_ok=True)
    inputs = dict(java_inputs())
    batches = list(chunks())
    batch_by_row = {i: b for b in batches for i in b['row_ids']}
    write_rows(out / 'native-chunks.jsonl.gz', batches)

    def engine_rows(kind):
        for item in read_rows(W / SETS[kind]):
            i = item['i']
            basic = (W / 'probes' / f'{i}.bas').read_text()
            row = dict(id=i, name=item['name'], work=str(W), basic=basic,
                       java_expression=inputs[i],
                       native=None, java=java_capture(i))
            if kind == 'bulk':
                batch = batch_by_row[i]
                row['native_chunk'] = batch['id']
                if 'native' in item:
                    row['native'] = capture(*item['native'])
                    if item['trace']:
                        row['native_trapped_trace'] = item['trace']
                if 'skip' in item:
                    row['capture_error'] = item['skip']
            else:
                batch = None
                if 'untested' in item:
                    row['capture_error'] = item['untested']
                else:
                    n = item['native']
                    row['native'] = capture(n['status'], item['meta'][-1]['subcode'] if item['meta'] else None,
                                            n['stdout'], n['stderr'])
                    row['native_json_diagnostic'] = item['meta']
            row.update(classify(row, batch and batch['stderr_b64']))
            yield row

    for kind in SETS:
        write_rows(out / f'{kind}.jsonl.gz', engine_rows(kind))

    def fixture_rows():
        for folder in ('nacha', 'pain'):
            for variant in ('bom', 'badutf8', 'truncated', 'wrong', 'missing', 'directory'):
                rel = Path('files', folder, variant)
                p = W / rel
                kind = 'directory' if p.is_dir() else 'file' if p.is_file() else 'missing'
                yield dict(path=str(rel), kind=kind, bytes_b64=encode(p.read_bytes()) if kind == 'file' else None)

    write_rows(out / 'fixtures.jsonl.gz', fixture_rows())


def verify(out, reference):
    batches = {b['id']: b for b in read_rows(out / 'native-chunks.jsonl.gz')}
    counts = {}
    category_counts = {}
    native_warning_chunks = set()
    all_rows = {}
    for kind in SETS:
        counts[kind] = Counter()
        category_counts[kind] = Counter()
        rows = all_rows[kind] = {}
        for row in read_rows(out / f'{kind}.jsonl.gz'):
            i = row['id']
            assert i not in rows and row['basic'] and row['java_expression'], (kind, i)
            rows[i] = row
            batch = batches.get(row.get('native_chunk'))
            if kind == 'bulk':
                assert batch and i in batch['row_ids'], i
            result = classify(row, batch and batch['stderr_b64'])
            for k, v in result.items():
                assert row[k] == v, (kind, i, k)
            counts[kind][row['status']] += 1
            if row['status'] == 'differ':
                category_counts[kind][row['category']] += 1
            if row['status'] == 'unresolved' and batch and batch['stderr_b64']:
                native_warning_chunks.add(batch['id'])
        status_counts = tuple(counts[kind][s] for s in ('match', 'differ', 'unresolved'))
        print(f'{kind}: {len(rows)} rows; match/differ/unresolved = {status_counts}')
        if reference:
            assert status_counts == EXPECTED[kind], kind
    bulk, strict, focused = (all_rows[k] for k in SETS)
    assert sorted(bulk) == list(range(9744)) and len(strict) == 1275 and sorted(focused) == list(range(10000, 10130))
    assert sorted(i for b in batches.values() for i in b['row_ids']) == sorted(bulk)
    for i, row in strict.items():
        assert all(row[k] == bulk[i][k] for k in ('name', 'basic', 'java_expression', 'java')), i
    for key in sorted(set(CATEGORIES).union(*(c.keys() for c in category_counts.values()))):
        values = tuple(category_counts[k][key] for k in SETS)
        print(f'{key}: {values}')
        if reference:
            assert values == CATEGORIES[key][1], key
    fixtures = list(read_rows(out / 'fixtures.jsonl.gz'))
    assert Counter(f['kind'] for f in fixtures) == {'file': 8, 'missing': 2, 'directory': 2}
    print(f'{len(fixtures)} fixtures; native warning chunks: {sorted(native_warning_chunks)}')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Package retained Wave 4 captures or verify a packaged bundle.')
    parser.add_argument('action', choices=('pack', 'verify'))
    parser.add_argument('directory', type=Path)
    parser.add_argument('--reference', action='store_true', help='Require the historical audit counts.')
    args = parser.parse_args()
    if args.action == 'pack':
        pack(args.directory)
    verify(args.directory, args.reference)
