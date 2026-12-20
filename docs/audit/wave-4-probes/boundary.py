"""Independent FINIO numeric-site and shared indexing probes for 899bfd7c."""
from audit import P, REG, SETUP, both, calls, case, expr, number, types


def boundary_inputs():
    values = {k: types[k] for k in ('nan', 'inf', '-inf', 'i31', 'i53', 'i63', 'usd', 'unknown', 'nothing')}
    values.update({s: number(s) for s in (
        '-1.00000000000000010', '-0.99999999999999994', '-0.99999999999999995',
        '-0.5', '0', '0.99999999999999994', '0.99999999999999995',
        '1.00000000000000011', '1.00000000000000012', '1.99999999999999988',
        '1.99999999999999990', '2', '2.00000000000000022', '2.00000000000000023',
        '2.99999999999999977', '2.99999999999999979', '9007199254740992',
        '18446744073709549568', '18446744073709551616')})
    values['negative-zero'] = both('(-0e0)', 'GbNumber.inexact(-0.0)')
    values['numeric-text'] = '1'
    values['nonnumeric-text'] = 'width'
    values['eur'] = types['eur']
    src = {'format': 'sample', 'revision': 'r', 'records': [' 123a', ' 456b', ' 789c'], 'offsets': [9, 19, 29]}
    initial = {'concept': 'column', 'offset': 1, 'length': 3}
    doc = both(f'finio.read_file(finio_all.registry(),"{P}",{{}})', 'fixture()')
    cb = [dict(fields={'receiving_dfi_identification': {'status': 'ok', 'value': s},
                       'amount': {'status': 'ok', 'cents': i},
                       'transaction_code': {'direction': 'credit'}})
          for i, s in enumerate(('1234', '2345', '3456'))]
    direct = []
    validate_paths = {
        'byte_length': 'records[0].byte_length', 'file.header': 'entities.header',
        'file.control': 'entities.control', 'batch.header': 'entities.batches[0].header',
        'batch.control': 'entities.batches[0].control', 'entry': 'entities.batches[0].entries[0].entry'}
    locations = [
        ('fixed_width', {'record': 2, 'byte_offset': 8, 'byte_length': 3}, ('record', 'byte_offset', 'byte_length')),
        ('delimited', {'row': 2, 'column': 3}, ('row', 'column')),
        ('spreadsheet', {'sheet': 'S', 'row': 2, 'column': 3}, ('row', 'column')),
        ('xml', {'path': '/x', 'occurrence': 2, 'line': 3, 'byte_offset': 8, 'byte_length': 3},
         ('occurrence', 'line', 'byte_offset', 'byte_length')),
    ]

    for tag, v in values.items():
        b, j = (expr(v, side) for side in (0, 1))
        wide = tag in ('inf', 'i31', 'i53', 'i63', '9007199254740992',
                       '18446744073709549568', '18446744073709551616')
        for position in ('record', 'offset', 'length', 'base'):
            spec = [dict(initial, **{position: v})] if position in initial else [initial]
            data = dict(src, offsets=[v, 19, 29]) if position == 'base' else src
            index = v if position == 'record' else 0
            case(f'boundary.source.{position}.{tag}', 'finio.source_value', 'Finio.sourceValue', [data, spec, index, 'column'])
            case(f'boundary.field.{position}.{tag}', 'finio.read_field', 'Finio.readField',
                 [data, spec, index, 'column', 'digits'], ('[@.status,@.value,@.raw]', 'fieldResult(@)'))
        for pos in ('offset', 'length'):
            case(f'boundary.layout.{pos}.{tag}', 'finio.layout', 'Finio.layout', [[dict(initial, **{pos: v})]])
            if not wide:
                case(f'boundary.render.{pos}.{tag}', 'finio.render', 'Finio.render',
                     [[dict(initial, **{pos: v})], {'column': 'ABC'}])
            elif tag != 'inf':
                neg = both(f'(-({b}))', f'GbOps.arithmetic(GbOps.Arithmetic.SUBTRACT,0,{j},new GbOps.Site("probe",1,1))')
                field = dict(initial, offset=v if pos == 'offset' else neg, length=v if pos == 'length' else neg)
                case(f'boundary.render.{pos}.bounded.{tag}', 'finio.render', 'Finio.render', [[field], {'column': 'ABC'}])
            case(f'boundary.coverage.{pos}.{tag}', 'finio.coverage', 'Finio.coverage',
                 [[dict(initial, **{pos: v})] if pos == 'offset' or not wide else [dict(initial, offset=-2, length=v)], 4])
        if not wide:
            case(f'boundary.coverage.width.{tag}', 'finio.coverage', 'Finio.coverage', [[initial], v])
        options = {'framing': 'fixed', 'record_length': v, 'revision': 'unresolved'}
        case(f'boundary.open.{tag}', 'finio.open_text', 'openDetail',
             ['αbcd', dict(options, format='sample')], ('[@.records,@.offsets,@.terminators]', '@'))
        read_options = dict(options, adapter='aba.nacha')
        case(f'boundary.read-text.{tag}', 'finio.read_text', 'Finio.readText',
             [REG, '6' + ' ' * 93, read_options], ('@.source.offsets', '((Map<?,?>)((Map<?,?>)@).get("source")).get("offsets")'))
        case(f'boundary.read-file.{tag}', 'finio.read_file', 'readFile',
             [REG, P, read_options], ('@.source.offsets', '((Map<?,?>)((Map<?,?>)@).get("source")).get("offsets")'))
        case(f'boundary.nacha.set.{tag}', 'finio_nacha.set_field', 'FinioNacha.setField',
             [doc, v, 'individual_name', 'MARIA'.ljust(22)],
             ('@.records[2].raw','((Map<?,?>)((List<?>)((Map<?,?>)@).get("records")).get(2)).get("raw")'))
        case(f'boundary.nacha.batch.entry.{tag}', 'finio_nacha.batch_totals', 'FinioNacha.batchTotals',
             [cb, {'entries': [{'entry': v, 'addenda': []}]}])
        for kind, detail, positions in locations:
            for pos in positions:
                mutated = dict(detail, **{pos: v})
                case(f'boundary.location.{kind}.{pos}.{tag}', 'finio.location', 'makeLocation', [kind, mutated])
                case(f'boundary.describe.{kind}.{pos}.{tag}', 'finio.describe_location', 'Finio.describeLocation',
                     [dict(kind=kind, **mutated)])
        for pos in ('record', 'byte_offset', 'byte_length'):
            detail = dict(record=2, byte_offset=8, byte_length=3, why='probe')
            detail[pos] = v
            case(f'boundary.loss.{pos}.{tag}', 'finio.loss_note', 'lossNote', ['uninterpreted', detail])
        for path, target in validate_paths.items():
            script = f'load finio_all\nload finio\nload finio_nacha\ndoc = {doc[1]}\ndoc.{target} = {b}\n\n\n\nprint finio_nacha.validate_doc(doc)\n'
            direct.append((f'boundary.nacha.validate.{path}.{tag}', script, f'validateNumeric("{path}",{j})'))
        for name, basic, java, column in (
            ('array', f'a = ["first","second","third"]\nprint a[{b}]',
             f'GbOps.index(List.of("first","second","third"),{j},SITE)', 8),
            ('array-write', f'a = ["first","second","third"]\na[{b}] = "new"\nprint a',
             f'writeIndex({j},SITE)', 1),
            ('slice-start', f'x = "αbc"\nprint byte_slice(x,{b},2)',
             f'new Finio.Raw(GbOps.byteSlice(new Finio.Raw("αbc").bytes(),{j},2,SITE))', 1),
            ('slice-count', f'x = "αbc"\nprint byte_slice(x,1,{b})',
             f'new Finio.Raw(GbOps.byteSlice(new Finio.Raw("αbc").bytes(),1,{j},SITE))', 1),
        ):
            direct.append((f'boundary.runtime.{name}.{tag}', '\n' * 7 + basic + '\n',
                           java.replace('SITE', f'new GbOps.Site(PROBE_CALLER,9,{column})')))

    for width in (0, 1, 53, 54, 55, 75, 76, 77, 93, 94, 95):
        record = {'kind': 'entry_detail', 'raw': '6' * width, 'fields': {}}
        for index in (0, number('0.99999999999999995')):
            case(f'boundary.nacha.short.{width}.{expr(index, 0)}', 'finio_nacha.set_field', 'FinioNacha.setField',
                 [{'records': [record, dict(record, raw='7' * width)]}, index, 'individual_name', 'MARIA'.ljust(22)],
                 ('[@.records[0].raw,@.records[1].raw]', 'rawPair(@)'))

    rows = []
    for name, basic, java in calls:
        setup = ''.join(line + '\n' if line.split()[1] + '.' in basic else '\n' for line in SETUP.splitlines())
        rows.append((name, setup + ('result = ' if '\nprint ' in basic else 'print ') + basic + '\n', java))
    calls.clear()
    return [dict(id=i, name=n, basic=b, java_expression=j) for i, (n, b, j) in enumerate(rows + direct, 30000)]
