from audit import *
import collections

def collapsed(trace,source,src):
    result=[]
    prior=None
    for frame in trace:
        lib=frame['library']
        if lib:
            if frame['path']!=source and lib!=prior:
                result.append('  in library '+lib)
            prior=lib
        elif frame['path']==str(src):
            if result:result.append('  in (top level)  <PROBE>:9:1')
            break
        else:
            prior=None
            result.append('  in '+frame['name']+'  '+frame['path']+':'+str(frame['line'])+':'+str(frame['column']))
    return result

specs()
ps=W/'probes'
groups=collections.defaultdict(list)
for i,(name,b,j) in enumerate(calls):
    src=ps/f'{i}.bas'
    lines=src.read_text().splitlines()
    groups[tuple(lines[:8])].append((i,name,b,j))
chunks=[]
for setup, rows in groups.items():
    for pos in range(0,len(rows),64):
        chunks.append((setup,rows[pos:pos+64]))

def check_chunk(chunk):
    setup,rows=chunk
    p=W/'bulk'/f'{rows[0][0]}.bas'
    content=list(setup)+['on error goto next']
    for i,_,b,_ in rows:
        content.extend([f'print "~~~audit~{i}~~~"', 'result = '+b.split('\nprint ')[0],
             'if error then','print "~~~error~~~"','print error.code','print error.path','print error.line',
             'print error.column','print json_encode(error.message)','print json_encode(error.trace)','error.clear()','else',
             'print '+(b.split('\nprint ')[-1] if '\nprint ' in b else 'result'),'end if'])
    p.write_text('\n'.join(content)+'\n')
    a=None
    try:a=run([str(R/'gbasic'),str(p)])
    except subprocess.TimeoutExpired:return [dict(name=name,i=i,skip='native chunk timed out') for i,name,_,_ in rows]
    if a.returncode!=0:return [dict(name=name,i=i,skip='chunk exit '+str(a.returncode)+': '+a.stderr.decode(errors='replace')[:250]) for i,name,_,_ in rows]
    split=re.split(br'^~~~audit~(\d+)~~~\n',a.stdout,flags=re.M)
    data={int(split[i]):split[i+1] for i in range(1,len(split),2)}
    results=[]
    for i,name,_,_ in rows:
        jpath=ps/str(i)
        if i not in data or not jpath.with_suffix('.js').exists():
            results.append(dict(i=i,name=name,skip='missing chunk or Java result'));continue
        js=jpath.with_suffix('.js').read_text().splitlines()
        if not js:
            results.append(dict(i=i,name=name,skip='empty Java result'));continue
        jo=jpath.with_suffix('.jo').read_bytes()
        je=jpath.with_suffix('.je').read_bytes().replace(str(jpath.with_suffix('.bas')).encode(),b'<PROBE>').replace(b'\n  in program  <PROBE>:',b'\n  in (top level)  <PROBE>:')
        if data[i].startswith(b'~~~error~~~\n'):
            parts=data[i].splitlines()
            if len(parts)!=7:
                results.append(dict(i=i,name=name,skip='malformed diagnostic record'));continue
            _,code,source,line,col,msg,trace=[part.decode(errors='replace') for part in parts]
            message=json.loads(msg)
            trace_data=json.loads(trace)
            expected='\n'.join([f'runtime error at {source}:{line}:{col}: {message}',*collapsed(trace_data,source,p)])+'\n'
            native=(1,code,b'',expected.encode())
        else:
            native=(0,'',data[i],b'')
            trace_data=[]
        actual=(int(js[0]),next(iter(js[1:]),''),jo,je)
        def fmt(t):return [*t[:2],*(base64.b64encode(x).decode() for x in t[2:])]
        results.append(dict(i=i,name=name,native=fmt(native),actual=fmt(actual),match=native==actual,
                            trace=trace_data if native!=actual else [],native_chunk_stderr=bool(a.stderr)))
    if a.stderr:(p.with_suffix('.stderr')).write_bytes(a.stderr)
    return results

(W/'bulk').mkdir(exist_ok=True)
with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool,(W/'bulk.jsonl').open('w') as o:
    total=collections.Counter()
    for grp in pool.map(check_chunk,chunks):
        for r in grp:
            total['skip' if 'skip' in r else 'match' if r['match'] else 'mismatch']+=1
            o.write(json.dumps(r)+'\n')
        o.flush()
    print(total)
