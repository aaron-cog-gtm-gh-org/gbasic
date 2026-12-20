import base64, concurrent.futures, json, os, pathlib, re, subprocess

R=pathlib.Path(__file__).resolve().parents[3]
W=pathlib.Path(os.environ.get('WAVE4_WORK', pathlib.Path.home()/'wave4-evidence')).expanduser().resolve()
env=dict(os.environ, GBASIC_PATH='stdlib', LC_ALL='C.UTF-8', TZ='UTC')
env.pop('JDK_JAVA_OPTIONS',None)
classes=W/'classes'
cp=os.pathsep.join(map(str,(classes,R/'java/target/classes')))
def run(args):
    return subprocess.run(args,cwd=R,env=env,capture_output=True,stdin=subprocess.DEVNULL,timeout=12)
def summary(p):
    return {'status':p.returncode,'stdout':base64.b64encode(p.stdout).decode(),'stderr':base64.b64encode(p.stderr).decode()}
def golden(p):
    f=p['target']['package']+'.'+p['target']['class']
    a=run([str(R/'gbasic'),p['source']])
    b=run(['java','-cp',cp,f])
    g=(R/p['goldens'][0]).read_bytes()
    return dict(p, native=summary(a), java=summary(b), stream_match=(a.returncode,a.stdout,a.stderr)==(b.returncode,b.stdout,b.stderr), native_golden=a.stdout==g,java_golden=b.stdout==g,spec=(R/'docs/specs'/ (pathlib.Path(p['source']).stem+'.md')).exists())
def both(b,j): return ('!',b,j)
def expr(x,i):
    if isinstance(x,tuple): return x[i+1]
    if isinstance(x,str): return json.dumps(x,ensure_ascii=False)
    if isinstance(x,bool): return str(x).lower()
    if isinstance(x,list): return ('[' if not i else 'List.of(')+','.join(expr(a,i) for a in x)+(']' if not i else ')')
    if isinstance(x,dict):
        return ('{' if not i else 'rec(')+','.join((k+':' if not i else json.dumps(k)+',')+expr(a,i) for k,a in x.items())+('}' if not i else ')')
    if isinstance(x,int): return str(x) if not i else 'n("'+str(x)+'")'
    raise ValueError(x)
def number(x): return both(x,'n("'+x+'")')
def usd(x): return both('({USD}"'+x+'")','Money.of("USD","'+x+'")')
def date(x): return both('({date}"'+x+'")','GbDateTime.parseCivil("'+x+'")')
U=both('unknown','UNKNOWN'); N=both('nothing','NOTHING')
types={'unknown':U,'nothing':N,'array':["🎈"],'record':{'surprise':17},'string':'q ? ε',
       'usd':usd('1.000001'),'eur':both('({EUR}"1.000001")','Money.of("EUR","1.000001")'),
       'int':-3,'decimal':number('2.000000000000000001'),'binary':number('2.25e0'),
       'nan':both('(1e999 - 1e999)','GbNumber.inexact(Double.longBitsToDouble(0xfff8000000000000L))'),'inf':both('1e999','GbNumber.inexact(Double.POSITIVE_INFINITY)'),
       '-inf':both('(-1e999)','GbNumber.inexact(Double.NEGATIVE_INFINITY)'),
       'i31':number('2147483648'),'i53':number('9007199254740993'),'i63':number('9223372036854775808'),
       'imax':number('9223372036854775807')}
calls=[]
def case(name,b,j,args,project=None):
    b=b+'('+','.join(expr(a,0) for a in args)+')'
    j=j+'('+','.join('(Object)'+expr(a,1) for a in args)+')'
    if project:
        b,j=b+'\nprint '+project[0].replace('@','result'),project[1].replace('@',j)
    calls.append((name,b,j))
def paths(x,p=()):
    yield p
    if isinstance(x,list):
        for k,v in enumerate(x): yield from paths(v,p+(k,))
    if isinstance(x,dict):
        for k,v in x.items(): yield from paths(v,p+(k,))
def alter(x,p,v):
    if not p:return v
    y=x.copy()
    y[p[0]]=alter(x[p[0]],p[1:],v)
    return y
def suite(b,j,args,project=None,skip=()):
    case(b+'.control',b,j,args,project)
    same=lambda p:'.'.join(map(str,p))
    ps=[p for p in paths(args) if p and p not in skip]
    for p in ps:
        for k,v in types.items():
            if b=='finio.coverage' and (p==(1,) or p==(0,0,'length')) and k in {'inf','i31','i53','imax','i63'}:continue
            if b=='finio.coverage' and p==(0,0,'offset') and k in {'i53','imax','i63','-inf'}:continue
            if b=='credit.observe' and p[-1]=='term' and k in {'inf','i31','i53','imax','i63'}:continue
            case(b+'.'+same(p)+'='+k,b,j,alter(args,p,v),project)
    for i,p in enumerate(ps):
        for q in ps[i+1:]:
            if q[:len(p)]==p:continue
            case(b+'.'+same(p)+'=unknown+'+same(q)+'=eur',b,j,alter(alter(args,p,U),q,types['eur']),project)

P='tests/finio/nacha/payroll.ach'
D1=date('2025-02-01'); D2=date('2025-06-01')
REG=both('finio_all.registry()','FinioAll.registry()')
DOC=both('finio.read_file(finio_all.registry(),"'+P+'",{})','fixture()')
RAW=both('finio.source_text('+DOC[1]+'.source)','(Finio.Raw)((Map<?,?>)fixture().get("source")).get("text")')
LAY=both('finio_nacha.layout_for("entry_detail")','FinioNacha.layoutFor((Object)"entry_detail")')
SRC=both(DOC[1]+'.source','fixture().get("source")')
row={'id':'A9','opened':D1,'as_of':D1,'status':'current','balance':usd('10.000001'),'original':usd('15.000001')}
row2=dict(row,as_of=D2,status='charged_off',balance=usd('9.999999'))
loan={'principal':usd('100.000001'),'rate':number('0.0123'),'term':3,'opened':D1,
      'basis':'periodic','waterfall':'interest_principal_fees','periods_per_year':12,'day_count':'actual/365'}
BL=both('lending.loan('+expr(loan,0)+')','Lending.loan('+expr(loan,1)+')')
docshape={'adapter':'aba.nacha','revision':'unresolved','loss':[],'source':{'terminators':['\n']},
          'records':[{'kind':'entry_detail','raw':'6'+' '*93,'fields':{}}]}
obs={'adapter':'aba.nacha','revision':'sample','kind':'unknown_code','detail':'x7','seen':'2025-03-01',
     'where':{'kind':'fixed_width','record':2,'byte_offset':45,'byte_length':1}}
entries=[{'id':'aba.nacha','acquisition_class':'OPEN','state':'researched','domain':'payments','implementation_allowed':True,
          'maintenance_priority':'active','next_review_due':'2025-02-28','blocked_by':'unspecified'}]
sw={'kind':'document','reference':'fixture','watching':'tag changed','last_seen':'1234','last_checked':'2025-02-17'}
regshape={'adapters':both('finio_all.adapters()','FinioAll.adapters()'),'ids':['aba.nacha']}
count=('count(@)','size(@)')
def specs():
    for b,j,a in [
        ('credit.bucket','Credit.bucket',[[D1],D2,'mba']),
        ('credit.check','Credit.check',[[row]]),
        ('credit.migration','Credit.migration',[[row,row2],D1,D2]),
        ('credit.roll_rates','Credit.rollRates',[[row,row2],D1,D2]),
        ('credit.vintage','Credit.vintage',[[row,row2],{'basis':'original','cohort_by':'quarter','bad':['charged_off']}]),
        ('credit.losses','Credit.losses',[[row2,dict(row2,as_of=date('2025-07-01'),recovery=usd('1.000002'))],{'cohort_by':'month'}]),
        ('credit.observe','Credit.observe',[[{'id':'A9','loan':BL,'events':[{'on':D1,'amount':usd('1'),'kind':'payment'}]}],[D1,D2],'mba']),
        ('lending.loan','Lending.loan',[loan]),
        ('lending.payment','Lending.payment',[loan]),
        ('lending.payoff','Lending.payoff',[BL,[{'on':D1,'amount':usd('1'),'kind':'payment'}],D2]),
        ('finio.layout','Finio.layout',[[{'concept':'bank','offset':2,'length':3}]]),
        ('finio.describe_location','Finio.describeLocation',[{'kind':'fixed_width','record':2,'byte_offset':4,'byte_length':5}]),
        ('finio.describe_location','Finio.describeLocation',[{'kind':'xml','path':'/root/a','occurrence':2,'line':5,'column':7}]),
        ('finio.describe_location','Finio.describeLocation',[{'kind':'json','json_pointer':'/k'}]),
        ('finio.describe_location','Finio.describeLocation',[{'kind':'delimited','row':4,'column':2}]),
        ('finio.describe_location','Finio.describeLocation',[{'kind':'spreadsheet','sheet':'S','row':4,'column':2,'cell':'B4'}]),
        ('finio.source_text','Finio.sourceText',[{'text':'abcdefgh'}]),
        ('finio.source_value','Finio.sourceValue',[SRC,LAY,2,'individual_name']),
        ('finio.source_value','Finio.sourceValue',[{'records':['abc'],'offsets':[0],'format':'custom','revision':'beta'},[{'concept':'x','offset':0,'length':2}],0,'x']),
        ('finio.coverage','Finio.coverage',[[{'concept':'bank','offset':2,'length':3}],9]),
        ('finio.classify_write','Finio.classifyWrite',[regshape,{'adapter':'aba.nacha','loss':[]}]),
        ('finio.write_text','Finio.writeText',[REG,DOC,False]),
        ('finio.validate','Finio.validate',[regshape,DOC]),
        ('finio.identify','Finio.identify',[regshape,RAW]),
        ('finio.read_text','Finio.readText',[REG,RAW,{'adapter':'aba.nacha','revision':'unresolved','origin':'audit'}]),
        ('finio_nacha.layout_for','FinioNacha.layoutFor',['entry_detail']),
        ('finio_watch.source','FinioWatch.source',['document', {k:v for k,v in sw.items() if k!='kind'}]),
        ('finio_watch.check','FinioWatch.check',[sw,{'ok':True,'content':'independent fixture','message':'not readable'},'2025-03-07']),
        ('finio_watch.check','FinioWatch.check',[sw,{'ok':False,'message':'not readable'},'2025-03-07']),
        ('finio_watch.observe','FinioWatch.observe',[{},obs]),
        ('finio_watch.observations_for','FinioWatch.observationsFor',[{'one':dict(obs,occurrences=2,first_seen='2025-02-19',last_seen='2025-02-27')},'aba.nacha']),
        ('finio_watch.review_queue','FinioWatch.reviewQueue',[entries,{'one':dict(obs,occurrences=2,first_seen='2025-02-19',last_seen='2025-02-27')},'2025-03-07']),
        ('finio_registry.by_acquisition_class','FinioRegistry.byAcquisitionClass',[entries]),
        ('finio_registry.implementable','FinioRegistry.implementable',[entries]),
        ('finio_registry.blocked','FinioRegistry.blocked',[entries]),
        ('finio_registry.coverage','FinioRegistry.coverage',[entries]),
        ('finio_registry.all','FinioRegistry.all',[[{'registry_entry':entries[0]}]]),
        ('finio_nacha.write_doc','FinioNacha.writeDoc',[DOC]),
        ('finio_nacha.write_doc','FinioNacha.writeDoc',[docshape]),
        ('finio_nacha.set_field','FinioNacha.setField',[DOC,2,'individual_name','JEANNE'.ljust(22)]),
        ('finio_nacha.set_field','FinioNacha.setField',[docshape,0,'individual_name','JEANNE'.ljust(22)]),
        ('finance.pmt','Finance.pmt',[number('0.0125'),4,usd('25.000001'),usd('0'),'end']),
        ('finance.pv','Finance.pv',[number('0.0125'),4,usd('-25.000001'),usd('0'),'end']),
        ('finance.fv','Finance.fv',[number('0.0125'),4,usd('-25.000001'),usd('0'),'end']),
        ('finance.nper','Finance.nper',[number('0.0125'),usd('-25.000001'),usd('60.000001'),usd('0'),'end']),
        ('finance.rate','Finance.rate',[4,usd('-25.000001'),usd('60.000001'),usd('0'),'end']),
        ('finance.periodic','Finance.periodic',[number('0.0125'),12]),
        ('finance.accrue','Finance.accrue',[usd('25.000001'),number('0.0125'),D1,D2,'actual/365']),
    ]:
        if b=='finio.write_text':
            proj=('[ @.byte_fidelity,byte_count(@.text) ]','written(@)')
        elif b=='finio_nacha.write_doc':
            proj=('@.text','((Map<?,?>)@).get("text")')
        elif b in ('finio.read_text','finio_nacha.set_field'):
            proj=('@.adapter','((Map<?,?>)@).get("adapter")')
        elif b in ('finance.pmt','finance.pv','finance.fv','finance.accrue'):
            proj=('money.text(@)','((Money)@).text()')
        else: proj=None
        suite(b,j,a,proj)
    suite('finio.find_adapter','Finio.findAdapter',[regshape,'aba.nacha'],('@.id','adapterId(@)'))
    suite('finio.read_file','readFile',[regshape,P,{'origin':'audit','adapter':'aba.nacha','revision':'unresolved'}],('@.adapter','((Map<?,?>)@).get("adapter")'))
    suite('finio.scan','Finio.scan',[regshape,'tests/finio/foreign'],('[@.examined,@.counts]','scan(@)'))
    entry={k:v for k,v in entries[0].items() if k!='domain'}
    entry=dict(entry,state='implemented',specification_sources=[{'source_url_or_reference':'local-notice','source_type':'specification','date_retrieved':'2025-03-02','note':'note'}],
        watch_sources=[sw],test_vectors=[{'name':'vector','source_url_or_reference':'local','date_retrieved':'2025-03-02','usage':'permitted','redistribution':'unstated','licence':'local','note':'test'}])
    suite('finio.check_registry_entry','checkRegistryEntry',[entry],skip=((0,),))
    for b,j in [('finio.acquisition_classes','Finio.acquisitionClasses'),('finio_all.ids','FinioAll.ids'),
                ('finio_all.registry','FinioAll.registry'),('finio_all.adapters','FinioAll.adapters')]:
        proj=('@.ids','((Finio.Registry)@).ids()') if b.endswith('.registry') else count if b.endswith('.adapters') else None
        case(b,b,j,[],proj)
    for stem in ['nacha/payroll.ach','pain/long_name.xml']:
        original=(R/'tests/finio'/stem).read_bytes()
        fixt=W/'files'/stem.split('/')[0]
        fixt.mkdir(parents=True,exist_ok=True)
        for kind,content in {'bom':b'\xef\xbb\xbf'+original,'badutf8':original[:202]+b'\xc0'+original[203:],'truncated':original[:221],
            'wrong':b'not a financial record\r\nhello\n','missing':None,'directory':None}.items():
            p=fixt/kind
            if kind=='directory': p.mkdir(exist_ok=True)
            elif content is not None:p.write_bytes(content)
            for b,j,proj in [('finio.read_file','readFile',('@.adapter','((Map<?,?>)@).get("adapter")'))]:
                case(b+'.'+stem+'.'+kind,b,j,[REG,str(p),{}],proj)

SETUP=''.join('load '+x+'\n' for x in ('credit','lending','finance','finio','finio_all','finio_watch','finio_registry','finio_nacha'))
JAVA='''import java.util.*;
import java.io.*;
import java.nio.file.*;
import org.gbasic.migration.stdlib.*;
import org.gbasic.migration.runtime.*;
import static org.gbasic.migration.runtime.GbPrint.Missing.*;
class NAME {
  static GbNumber n(String s){ return GbNumber.parse(s); }
  static Map<String,Object> rec(Object... args){var m=new LinkedHashMap<String,Object>();for(int i=0;i<args.length;i+=2)m.put((String)args[i],args[i+1]);return m;}
  static Object size(Object v){return ((List<?>)v).size();}
  static Object adapterId(Object v){return v instanceof Finio.Adapter x?x.id():((Map<?,?>)v).get("id");}
  static Map<String,Object> readFile(Object a,Object b,Object c){ return Finio.readFile(a,b,c,Path.of("")); }
  static boolean checkRegistryEntry(Object a){return Finio.checkRegistryEntry((Map<String,Object>)a);}
  static Map<String,Object> fixture(){return readFile(FinioAll.registry(),"tests/finio/nacha/payroll.ach",Map.of());}
  static Object scan(Finio.Scan s){return List.of(s.examined(),s.counts());}
  static Object written(Map<?,?> s){return List.of(s.get("byte_fidelity"),((Finio.Raw)s.get("text")).bytes().length);}
  static Object display(Object v) {
    if(v instanceof Finio.Raw r)return GbText.decodeUtf8(r.bytes());
    if(v instanceof Finio.Field f)return rec("concept",f.concept(),"offset",f.offset(),"length",f.length());
    if(v instanceof Finio.SourceValue s)return rec("raw",display(s.raw()),"location",s.location(),"format",s.format(),"revision",s.revision());
    if(v instanceof Finio.Coverage c)return rec("gaps",display(c.gaps()),"overlaps",display(c.overlaps()),"complete",c.complete());
    if(v instanceof Finio.Span s)return rec("offset",s.offset(),"length",s.length());
    if(v instanceof Map<?,?> m){var out=new LinkedHashMap<>();m.forEach((k,x)->out.put(k,display(x)));return out;}
    if(v instanceof List<?> l)return l.stream().map(NAME::display).toList();
    return v;
  }
  interface Call{Object get() throws Exception;}
  static void probe(String path, Call call) throws Exception {
    var out=System.out;var err=System.err;
    try(var stdout=new PrintStream(path+".jo");var stderr=new PrintStream(path+".je");var status=new PrintStream(path+".js")){
      System.setOut(stdout);System.setErr(stderr);
      try { GbWarnings.inNewRun(() -> {
        try { GbPrint.print(display(call.get())); status.println(0); }
        catch(GbRuntimeException e){e.addCallerFrame(new GbRuntimeException.Frame("(top level)",null,path+".bas",9,1));stderr.println(e.diagnostic());status.println(1);status.println(e.code());}
        catch(Finio.FileException e){stderr.println(e.diagnostic());status.println(1);status.println(e.code());}
        catch(GbError e){stderr.println(new GbRuntimeException((int)e.code(),e.getMessage(),e.source(),(int)e.line(),(int)e.column()).diagnostic());status.println(1);status.println(e.code());}
        catch(Throwable e){e.printStackTrace(stderr);status.println(1);}
      }); }
      finally {System.setOut(out);System.setErr(err);}
    }
  }
  public static void main(String[] args) throws Exception {
  BODY
  }
}
'''
def probe_result(elt):
    i,(name,b,j)=elt
    p=W/'probes'/str(i)
    src=p.with_suffix('.bas')
    try:
        a=run([str(R/'gbasic'),str(src)])
        meta=[]
        if a.returncode:
            d=run([str(R/'gbasic'),'--json-diagnostics',str(src)])
            meta=[json.loads(s) for s in d.stderr.decode(errors='replace').splitlines() if s.startswith('{')]
        status=p.with_suffix('.js').read_text().splitlines()
        if not status:return dict(i=i,name=name,b=b,j=j,untested='Java timed out')
        jout=p.with_suffix('.jo').read_bytes()
        jerr=p.with_suffix('.je').read_bytes()
        code=meta[-1].get('subcode') if meta else None
        return dict(i=i,name=name,b=b,j=j,native=summary(a),java={'status':int(status[0]),'stdout':base64.b64encode(jout).decode(),'stderr':base64.b64encode(jerr).decode()},
                    meta=meta[-1:] ,jcode=status[1:] ,match=(a.returncode,a.stdout,a.stderr,str(code) if code is not None else '')==(int(status[0]),jout,jerr,next(iter(status[1:]),'')))
    except (subprocess.TimeoutExpired,FileNotFoundError) as e:
        return dict(i=i,name=name,b=b,j=j,untested=str(e))
def main():
    import sys
    batches=json.loads((R/'.migration/batches.json').read_text())['batches']
    with concurrent.futures.ThreadPoolExecutor(max_workers=8) as pool:
        if 'golden' in sys.argv:
            for batch in batches:
                if batch['wave']!=4:continue
                results=list(pool.map(golden,batch['programs']))
                (W/(batch['id']+'.json')).write_text(json.dumps(results,indent=2))
                for p in results:print(p['source'],p['stream_match'],p['native_golden'],p['java_golden'],p['spec'],p['native']['status'],p['java']['status'])
            return
        specs()
        print(len(calls),flush=True)
        ps=W/'probes'
        ps.mkdir(parents=True,exist_ok=True)
        classes.mkdir(exist_ok=True)
        def setup(value):
            return ''.join(line+'\n' if line.split()[1]+'.' in value else '\n' for line in SETUP.splitlines())
        for i,(name,b,j) in enumerate(calls):
            (ps/f'{i}.bas').write_text(setup(b)+('result = ' if '\nprint ' in b else 'print ')+b+'\n')
        def java_chunk(start):
            name='Audit'+str(start)
            f=ps/(name+'.java')
            invoke='\n'.join(f'probe("{ps/i.__str__()}",() -> {calls[i][2]});' for i in range(start,min(start+100,len(calls))))
            f.write_text(JAVA.replace('NAME',name).replace('BODY',invoke))
            p=run(['javac','-cp',cp,'-d',str(classes),str(f)])
            if p.returncode:
                print(name,p.stderr.decode(),flush=True)
                return
            try:
                p=run(['java','-Xmx128m','-cp',cp,name])
                if p.returncode:print(name,p.stderr.decode(),flush=True)
            except subprocess.TimeoutExpired:print(name,'Timed out',flush=True)
        if 'native' not in sys.argv:list(pool.map(java_chunk,range(0,len(calls),100)))
        if 'java' in sys.argv:return
        def selected(elt):
            i,(name,b,j)=elt
            if name.endswith(('.control','.bom','.badutf8','.truncated','.wrong','.missing','.directory')) or '.control' in name: return True
            return i%13==0 or ('+' not in name and name.endswith(('=nan','=inf','=-inf')) and (name.startswith('finance.') or i%3==0))
        results=[]
        with (W/'probes.jsonl').open('w') as f:
            for x in pool.map(probe_result,filter(selected,enumerate(calls)) if 'sample' in sys.argv else enumerate(calls)):
                results.append(x)
                f.write(json.dumps(x)+'\n');f.flush()
        print('matches',sum(x.get('match',False) for x in results),'mismatches',sum(x.get('match') is False for x in results),'untested',sum('untested' in x for x in results))
if __name__=='__main__': main()
