"""Compare all Wave 4 programs and a warning-prioritized sample of Waves 0–3."""
from concurrent.futures import ThreadPoolExecutor
import csv
import json
import subprocess
import sys

import audit


def priority(program):
    target = program['target']
    source = audit.R / 'java/src/main/java' / target['package'].replace('.', '/') / (target['class'] + '.java')
    if not source.is_file():
        return -10
    text = source.read_text()
    return (20 * ('GbWarnings' in text) + 15 * ('GbOps' in text) + 8 * ('GbValues' in text)
            + 4 * any(key in program['source'] for key in ('compare', 'equality', 'exact', 'array', 'string', 'xml')))


def cases():
    inventory = json.loads((audit.R / '.migration/batches.json').read_text())
    programs = [(batch['wave'], program) for batch in inventory['batches'] for program in batch['programs']
                if program['goldens'] and program['goldens'][0].endswith('.out')]
    yield from (item for item in programs if item[0] == 4)
    for wave in range(4):
        yield from sorted((item for item in programs if item[0] == wave), key=lambda item: -priority(item[1]))[:11]


def run(args):
    return subprocess.run(args, cwd=audit.R, env=audit.env, capture_output=True, stdin=subprocess.DEVNULL, timeout=180)


def check(case):
    wave, program = case
    result = audit.golden(program)
    return (wave, program['source'], result['stream_match'], result['native_golden'], result['java_golden'],
            result['native']['status'], result['java']['status'])


if __name__ == '__main__':
    audit.run = run
    writer = csv.writer(sys.stdout, delimiter='\t', lineterminator='\n')
    writer.writerow(('wave', 'source', 'stream_and_status_match', 'native_golden', 'java_golden', 'native_exit', 'java_exit'))
    with ThreadPoolExecutor(max_workers=6) as pool:
        writer.writerows(pool.map(check, cases()))
