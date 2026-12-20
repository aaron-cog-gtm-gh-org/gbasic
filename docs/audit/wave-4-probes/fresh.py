"""Targeted boundary and negative controls for the Wave 4 fixes."""
from audit import D1, D2, N, REG, SETUP, U, both, calls, case, number, types, usd


def fresh_inputs():
    values = {k: types[k] for k in ('nan', 'inf', '-inf', 'i31', 'i53', 'i63', 'imax')}
    values.update({s: number(s) for s in (
        '0', '-1', '2', '0.5', '0.999999999999999944', '0.999999999999999945',
        '1.000000000000000111', '1.000000000000000112', '1.75',
        '2147483647', '9007199254740991', '9007199254740992', '9007199254740994',
        '9007199254740991.5', '9007199254740992.5', '9007199254740992e0',
        '18446744073709551616')})
    values['negative-i53-next'] = both('(-9007199254740993)', 'n("-9007199254740993")')
    values['computed-i64-min'] = both('(-9223372036854775807 - 1)', 'n("-9223372036854775808")')
    source = {'records': ['αbcdef', 'uvwxyz'], 'offsets': [13, 21], 'format': 'test', 'revision': 'audit'}
    locations = (
        ({'kind': 'fixed_width', 'record': 1, 'byte_offset': 3, 'byte_length': 2}, ('record', 'byte_offset', 'byte_length')),
        ({'kind': 'delimited', 'row': 1, 'column': 2}, ('row', 'column')),
        ({'kind': 'spreadsheet', 'sheet': 'test', 'row': 1, 'column': 2}, ('row', 'column')),
        ({'kind': 'xml', 'path': '/sample', 'occurrence': 1, 'line': 2}, ('occurrence', 'line')),
    )
    doc = both('finio.read_file(finio_all.registry(),"tests/finio/nacha/payroll.ach",{})', 'fixture()')
    for key, v in values.items():
        for position in ('offset', 'length', 'record', 'base'):
            spec = {'concept': 'x', 'offset': 1, 'length': 3}
            if position in spec:
                spec[position] = v
            src = dict(source, offsets=[v, 21]) if position == 'base' else source
            case(f'fresh.slice.{position}.{key}', 'finio.source_value', 'Finio.sourceValue',
                 [src, [spec], v if position == 'record' else 0, 'x'])
        for position in ('offset', 'length'):
            field = dict({'concept': 'field', 'offset': 1, 'length': 2}, **{position: v})
            case(f'fresh.layout.{position}.{key}', 'finio.layout', 'Finio.layout', [[field]])
        for mode, location_fields in locations:
            for position in location_fields:
                case(f'fresh.describe.{mode["kind"]}.{position}.{key}', 'finio.describe_location',
                     'Finio.describeLocation', [dict(mode, **{position: v})])
        case(f'fresh.open.width.{key}', 'finio.open_text', 'openRecords',
             ['αbcdef', {'format': 'test', 'revision': 'audit', 'framing': 'fixed', 'record_length': v}],
             ('@.records', '@'))
        case(f'fresh.read.width.{key}', 'finio.read_text', 'Finio.readText',
             [REG, '6' + ' ' * 93, {'adapter': 'aba.nacha', 'framing': 'fixed', 'record_length': v,
                                   'revision': 'unresolved'}],
             ('@.source.records', '((Map<?,?>)((Map<?,?>)@).get("source")).get("records")'))
        case(f'fresh.coverage.offset.{key}', 'finio.coverage', 'Finio.coverage', [[{'offset': v, 'length': 1}], 4])
        case(f'fresh.coverage.length.{key}', 'finio.coverage', 'Finio.coverage', [[{'offset': -1, 'length': v}], 4])
        if key in ('nan', '-inf', '0', '-1', '0.5', '0.999999999999999944', '1.75', 'computed-i64-min'):
            case(f'fresh.coverage.width.{key}', 'finio.coverage', 'Finio.coverage', [[{'offset': 0, 'length': 1}], v])
        case(f'fresh.nacha.set.{key}', 'finio_nacha.set_field', 'FinioNacha.setField',
             [doc, v, 'individual_name', 'TESS'.ljust(22)],
             ('@.records[2].raw', '((Map<?,?>)((List<?>)((Map<?,?>)@).get("records")).get(2)).get("raw")'))

    flags = dict(values, missing=None, true=True, false=False, unknown=U, nothing=N, usd=types['usd'],
                 eur=types['eur'], text='1', yes='true', list=[1], record={'allowed': 1})
    flags.update({s: number(s) for s in ('1', '1.0', '1e0', '0e0')})
    entry = {'id': 'audit.permission', 'acquisition_class': 'OPEN', 'specification_sources': [
        {'source_type': 'specification', 'source_url_or_reference': 'local', 'date_retrieved': '2025-04-17'}]}
    for tag, flag in flags.items():
        record = entry if flag is None else dict(entry, implementation_allowed=flag)
        for state in ('implemented', 'verified', 'spec_obtained'):
            case(f'fresh.registry.check.{state}.{tag}', 'finio.check_registry_entry', 'Finio.checkRegistryEntry',
                 [dict(record, state=state)])
        case(f'fresh.registry.implementable.{tag}', 'finio_registry.implementable', 'FinioRegistry.implementable', [[record]])
        if flag is not None:
            case(f'fresh.registry.top-level.{tag}', 'finio.check_registry_entry', 'Finio.checkRegistryEntry', [flag])

    for adapter in ('aba.nacha', 'bai2', 'iso20022.camt053', 'ofx', 'iso20022.pain001'):
        case(f'fresh.classify.{adapter}', 'finio.classify_write', 'Finio.classifyWrite', [REG, {'adapter': adapter}])
    for repeat in range(3):
        for fn, amount in (('pmt', '25.000001'), ('pv', '-25.000001'), ('fv', '-25.000001')):
            case(f'fresh.finance.warning.{fn}.{repeat}', 'finance.' + fn, 'Finance.' + fn,
                 [number('9007199254740993'), 4, usd(amount), usd('0'), 'end'])
        case(f'fresh.finance.warning.nonoverflown.{repeat}', 'finance.fv', 'Finance.fv',
             [number('0.025'), 1, usd('-25.000001'), usd('0'), 'end'])
    case('fresh.finance.accrue.wide', 'finance.accrue', 'Finance.accrue',
         [usd('25.000001'), number('2147483648'), D1, D2, 'actual/365'], ('money.text(@)', '((Money)@).text()'))

    for mode, fields in locations:
        kind = mode['kind']
        details = {k: v for k, v in mode.items() if k != 'kind'}
        if kind == 'xml':
            details.update(byte_offset=7, byte_length=2)
            fields += ('byte_offset', 'byte_length')
        for position in fields:
            for key, v in values.items():
                case(f'fresh.location.{kind}.{position}.{key}', 'finio.location', 'makeLocation',
                     [kind, dict(details, **{position: v})])
    for key, v in values.items():
        case(f'fresh.read-file.width.{key}', 'finio.read_file', 'readFile',
             [REG, 'tests/finio/nacha/payroll.ach',
              {'adapter': 'aba.nacha', 'framing': 'fixed', 'record_length': v, 'revision': 'unresolved'}],
             ('count(@.source.records)', '((List<?>)((Map<?,?>)((Map<?,?>)@).get("source")).get("records")).size()'))
        for position in ('record', 'byte_offset', 'byte_length'):
            detail = dict(record=1, byte_offset=2, byte_length=3, why='audit')
            detail[position] = v
            case(f'fresh.loss-note.{position}.{key}', 'finio.loss_note', 'lossNote', ['narrowed', detail])

    rows = []
    for i, (name, basic, java) in enumerate(calls, 20000):
        setup = ''.join(line + '\n' if line.split()[1] + '.' in basic else '\n' for line in SETUP.splitlines())
        rows.append(dict(id=i, name=name, basic=setup + ('result = ' if '\nprint ' in basic else 'print ') + basic + '\n',
                         java_expression=java))
    calls.clear()
    return rows
