"""Independent diagnostic, source-position and warning-lifetime probes."""
from audit import P, SETUP, U, N, both, expr, number, types


DRIVER_HELPERS = '''
  static PrintStream tee(PrintStream perStream, PrintStream combined) {
    return new PrintStream(new OutputStream() {
      @Override public void write(int b) { perStream.write(b); combined.write(b); }
      @Override public void write(byte[] b, int off, int len) {
        perStream.write(b,off,len); combined.write(b,off,len);
      }
    },true,java.nio.charset.StandardCharsets.UTF_8);
  }
  static Object ordered(GbOps.Site first, GbOps.Site second) {
    GbPrint.print("before");
    for (int i=0; i<3; i++) GbPrint.print(GbOps.compare(GbOps.Comparison.EQ,1,"1",first));
    GbPrint.print(GbOps.compare(GbOps.Comparison.NE,"2",2,second));
    return "after";
  }
  static Object orderedWatch() {
    GbPrint.print("before");
    var log = rec("one",rec("adapter",1),"two",rec("adapter",2));
    for (int i=0; i<2; i++) GbPrint.print(FinioWatch.observationsFor((Object)log,"1"));
    return "after";
  }
'''


def round4_inputs():
    rows = []

    def add(name, script, java):
        rows.append(dict(id=40000 + len(rows), name='round4.' + name, basic=script + '\n', java_expression=java))

    def call(name, basic, java, args, shape='plain'):
        bs, js = (','.join(('' if side == 0 else '(Object)') + expr(v, side) for v in args) for side in (0, 1))
        source = f'{basic}({bs})'
        driver = f'{java}({js})'
        if shape == 'nested':
            source = '[' + source + ']'
            driver = 'List.of(' + driver + ')'
        elif shape == 'multiline':
            source = basic + '(\n    ' + ',\n    '.join(expr(v, 0) for v in args) + '\n)'
        setup = ''.join(line + '\n' if line.split()[1] + '.' in source else '\n' for line in SETUP.splitlines())
        add(name + '.' + shape, setup + 'print ' + source, driver)

    spec = {'concept': 'x', 'offset': 1, 'length': 2}
    val = {'x': 'AB'}
    invalid = [
        ('layout-type', '2', val), ('values-type', [spec], ['AB']),
        ('empty-layout', [], val), ('bad-item-empty-values', [N], {}),
        ('bad-item-with-values', [N], val), ('missing-concept', [{'offset': 1, 'length': 2}], {}),
        ('concept-number', [dict(spec, concept=1)], {}), ('concept-unknown', [dict(spec, concept=U)], {}),
        ('concept-array', [dict(spec, concept=['x'])], {}), ('unknown-key', [spec], {'y': 'AB'}),
        ('missing-offset', [{'concept': 'x', 'length': 2}], val),
        ('missing-length', [{'concept': 'x', 'offset': 1}], val),
        ('missing-value', [spec], {}), ('value-number', [spec], {'x': 12}),
        ('value-money', [spec], {'x': types['usd']}), ('value-empty', [spec], {'x': ''}),
        ('value-short', [spec], {'x': 'A'}), ('value-long', [spec], {'x': 'ABC'}),
        ('value-multibyte', [spec], {'x': 'αb'}), ('negative-offset', [dict(spec, offset=-1)], val),
        ('offset-money', [dict(spec, offset=types['usd'])], val),
        ('length-money', [dict(spec, length=types['usd'])], val),
        ('offset-nothing', [dict(spec, offset=N)], val), ('length-nothing', [dict(spec, length=N)], val),
        ('offset-unknown', [dict(spec, offset=U)], val), ('length-unknown', [dict(spec, length=U)], val),
        ('offset-text', [dict(spec, offset='0.5')], val), ('length-text', [dict(spec, length='2')], val),
    ]
    for key, lay, values in invalid + [('control', [spec], val)]:
        for shape in ('plain', 'nested', 'multiline'):
            call('render.' + key, 'finio.render', 'Finio.render', [lay, values], shape)

    src = {'records': [' AB'], 'offsets': [0], 'format': 'audit', 'revision': 'r'}
    for name, basic, java, args in (
        ('layout.absent', 'finio.layout', 'Finio.layout', [[{'concept': 'x', 'offset': 1}]]),
        ('layout.width', 'finio.layout', 'Finio.layout', [[dict(spec, length='2')]]),
        ('layout.offset', 'finio.layout', 'Finio.layout', [[dict(spec, offset='1')]]),
        ('source.index', 'finio.source_value', 'Finio.sourceValue', [src, [spec], '1', 'x']),
        ('source.concept', 'finio.source_value', 'Finio.sourceValue', [src, [spec], 0, '1']),
        ('source.slice', 'finio.source_value', 'Finio.sourceValue', [src, [dict(spec, length='2')], 0, 'x']),
        ('coverage.width', 'finio.coverage', 'Finio.coverage', [[spec], '2']),
        ('coverage.offset', 'finio.coverage', 'Finio.coverage', [[dict(spec, offset='1')], 4]),
        ('coverage.length', 'finio.coverage', 'Finio.coverage', [[dict(spec, length='2')], 4]),
        ('nacha.batch.entry', 'finio_nacha.batch_totals', 'FinioNacha.batchTotals', [[{'fields': {}}], {'entries': [{'entry': '0', 'addenda': []}]}]),
        ('nacha.set.index', 'finio_nacha.set_field', 'FinioNacha.setField', [{'records': []}, '0', 'x', 'A']),
        ('nacha.set.concept', 'finio_nacha.set_field', 'FinioNacha.setField', [{'records': [{'kind': 'entry_detail', 'raw': '6', 'fields': {}}]}, 0, 3, 'A']),
        ('nacha.set.text', 'finio_nacha.set_field', 'FinioNacha.setField', [{'records': [{'kind': 'entry_detail', 'raw': '6', 'fields': {}}]}, 0, 'individual_name', 123]),
    ):
        for shape in ('plain', 'nested', 'multiline'):
            call(name, basic, java, args, shape)

    for name, v in {'decimal': '9.4e1', 'ascii-space': ' 94 ', 'tiny-exp': '1e-9999',
                    'number-prefix': '94a', 'hex': '0x5e', 'comma': '9,4', 'native-number': 94}.items():
        script = f'load finio_all\nload finio\nload finio_nacha\ndoc = finio.read_file(finio_all.registry(),"{P}",{{}})\ndoc.records[0].byte_length = {expr(v, 0)}\n\n\n\nprint finio_nacha.validate_doc(doc)'
        add('nacha.length.' + name, script, f'validateNumeric("byte_length",{expr(v, 1)})')

    texts = {'integer': '1', 'signed-decimal': '-.5', 'trailing-dot': '12.', 'long': '0' * 44 + '1',
             'exp': '+001.00E-2', 'huge-exponent': '1e9999999999', 'comma': '1,00', 'hex': '0x1',
             'infinity': 'Inf', 'nan': 'NaN', 'just-dot': '.', 'just-sign': '+', 'empty': '',
             'spacing': '  +1 ', 'embedded-space': '1 0', 'unicode-digit': '１',
             'unicode-space': '\u00a01', 'separator': '1_000',
             'nul': both('("1" + chr(0))','"1\\u0000"'),
             'tab': both('(chr(9) + "1" + chr(9))','"\\t1\\t"'),
             'newline': both('("1" + chr(10))','"1\\n"'),
             'vertical-tab': both('(chr(11) + "1")','"\\u000b1"')}
    for tag, value in texts.items():
        for op, constant in (('=', 'EQ'), ('!=', 'NE'), ('<', 'LT')):
            for swapped in (False, True):
                args = [value, 1] if swapped else [1, value]
                b, j = ([expr(v, side) for v in args] for side in (0, 1))
                line = f'print ({b[0]} {op} {b[1]})'
                col = len(('print (' + b[0] + ' ').encode('utf-8')) + 1
                add(f'op.{tag}.{constant}.{int(swapped)}', '\n' * 8 + line,
                    f'GbOps.compare(GbOps.Comparison.{constant},{j[0]},{j[1]},new GbOps.Site(PROBE_CALLER,9,{col}))')
    for tag, value in {'true': True, 'unknown': U, 'nothing': N, 'money': types['usd'],
                       'nan': types['nan'], 'inf': types['inf'], 'wide': number('9007199254740993'),
                       'negative-zero': both('(-0e0)','GbNumber.inexact(-0.0)')}.items():
        b, j = (expr(value, side) for side in (0, 1))
        line = f'print ({b} = "1")'
        add(f'op.kind.{tag}', '\n' * 8 + line,
            f'GbOps.compare(GbOps.Comparison.EQ,{j},"1",new GbOps.Site(PROBE_CALLER,9,{len("print (" + b + " ") + 1}))')
    for tag in ('repeat', 'next-run'):
        add(f'sequence.{tag}', 'print "before"\nfor i = 1 to 3\n    print (1 = "1")\nend for\nprint ("2" != 2)\nprint "after"',
            'ordered(new GbOps.Site(PROBE_CALLER,3,14),new GbOps.Site(PROBE_CALLER,5,12))')
    for tag in ('watch', 'watch-next-run'):
        add(f'sequence.{tag}', 'load finio_watch\nprint "before"\nlog = {one:{adapter:1},two:{adapter:2}}\nfor i = 1 to 2\n    print finio_watch.observations_for(log,"1")\nend for\nprint "after"',
            'orderedWatch()')
    add('sequence.nacha-error',
        f'load finio_all\nload finio\nload finio_nacha\ndoc = finio.read_file(finio_all.registry(),"{P}",{{}})'
        '\ndoc.records[0].byte_length = "94"\nprint "before"\n\n\nprint finio_nacha.validate_doc(doc)',
        '{ GbPrint.print("before"); return validateNumeric("byte_length","94"); }')
    for tag, operator, b in (
        ('sum', 'ADD', '9223372036854775807 + 1'),
        ('difference', 'SUBTRACT', '(-9223372036854775807) - 2'),
        ('product', 'MULTIPLY', '9223372036854775807 * 2')):
        left, op, right = b.rsplit(' ', 2)
        col = len('print (' + left + ' ') + 1
        literal = left.strip('()') + 'L'
        add('exactness.' + tag, '\n' * 8 + f'print ({b})',
            f'GbOps.arithmetic(GbOps.Arithmetic.{operator},{literal},{right},new GbOps.Site(PROBE_CALLER,9,{col}))')
    return rows
