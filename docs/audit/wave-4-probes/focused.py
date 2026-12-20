from audit import *
P=W/'probes'
P.mkdir(parents=True,exist_ok=True)
classes.mkdir(exist_ok=True)
pin={'adapter':'aba.nacha','framing':'fixed','revision':'unresolved','record_length':94,'record_terminator':'\n',
     'asof':'2025-03-01','origin':'repro'}
for mode in ('fixed','terminated'):
    for field in pin:
        for k in ('unknown','nothing','nan','inf','i31','i53','i63'):
            option=dict(pin,framing=mode)
            option[field]=types[k]
            case('read-options.'+mode+'.'+field+'='+k,'finio.read_text','Finio.readText',[REG,'6'+' '*93,option],
                 ('count(@.source.records)','((List<?>)((Map<?,?>)((Map<?,?>)@).get("source")).get("records")).size()'))
for fn in ('effective','nominal','continuous','npv','xnpv','schedule'):
    a={'effective':[12],'nominal':[12],'continuous':[],'npv':[[usd('-1'),usd('2')]],
       'xnpv':[[usd('-1'),usd('2')],[D1,D2]],'schedule':[2,usd('5')]}[fn]
    for k in ('nan','inf','-inf'):
        proj= ('money.text(@)','((Money)@).text()') if fn in ('npv','xnpv') else ('count(@)','size(@)') if fn=='schedule' else None
        case('finance.'+fn+'.'+k,'finance.'+fn,'Finance.'+fn,[types[k],*a],proj)
src={'records':['abc'],'offsets':[0],'format':'test','revision':'v'}
case('nan source slice','finio.source_value','Finio.sourceValue',[src,[{'concept':'x','offset':0,'length':types['nan']}],0,'x'])
case('classify fallback','finio.classify_write','Finio.classifyWrite',[REG,{'adapter':'aba.nacha'}])
case('large exact rate','finance.accrue','Finance.accrue',[usd('25.000001'),types['i31'],D1,D2,'actual/365'],
     ('money.text(@)','((Money)@).text()'))
entry={'id':'demo','state':'implemented','acquisition_class':'OPEN','specification_sources':[{'source_type':'specification','source_url_or_reference':'local','date_retrieved':'2025-01-01'}]}
for k,v in [('false',False),('true',True),('one',1),('unknown',U),('money',types['usd'])]:
    case('registry implementation '+k,'finio.check_registry_entry','checkRegistryEntry',[dict(entry,implementation_allowed=v)])
for val in (types['nan'],types['inf'],types['-inf']):
    case('watch due '+val[1],'finio_watch.review_queue','FinioWatch.reviewQueue',[[{'id':'demo','next_review_due':val}],{},'2025-03-01'])
for fn,name,arg in [('pv','pv',usd('-25.000001')),('pmt','pmt',usd('25.000001')),('fv','fv',usd('-25.000001'))]:
    case('finance warning '+fn,'finance.'+fn,'Finance.'+name,[types['i53'],4,arg,usd('0'),'end'],
         ('money.text(@)','((Money)@).text()'))
program=[]
rows=[]
for i,(name,b,j) in enumerate(calls,10000):
    setup=''.join(line+'\n' if line.split()[1]+'.' in b else '\n' for line in SETUP.splitlines())
    (P/f'{i}.bas').write_text(setup+('result = ' if '\nprint ' in b else 'print ')+b+'\n')
    program.append(f'probe("{P/str(i)}",() -> {j});')
    rows.append((i,(name,b,j)))
f=P/'Focused.java'
f.write_text(JAVA.replace('NAME','Focused').replace('BODY','\n'.join(program)))
for cmd in (['javac','-cp',cp,'-d',str(classes),str(f)],['java','-Xmx128m','-cp',cp,'Focused']):
    p=run(cmd)
    if p.returncode:raise RuntimeError(p.stderr.decode())
with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
    result=list(pool.map(probe_result,rows))
(W/'focused.jsonl').write_text(''.join(json.dumps(x)+'\n' for x in result))
print(len(result),'matches',sum(x.get('match',False) for x in result),'mismatches',sum(x.get('match') is False for x in result),'untested',sum('untested' in x for x in result))
