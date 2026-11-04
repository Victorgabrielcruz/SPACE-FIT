"""Read-only traceability checks; does not replace runtime tests or code review."""
import json,re,subprocess
from pathlib import Path
from collections import Counter
root=Path(__file__).resolve().parents[3]
def read(p):return (root/p).read_text(encoding='utf-8-sig')
def data(p):return json.loads(read(p))
results=[]
def check(name,condition):
    results.append({'check':name,'passed':bool(condition)})
base=data('support/evidence/management/sprint-11-backlog.json')
now=data('support/evidence/management/sprint-12-backlog.json')
remote=data('support/evidence/management/sprint-12-remote-inspect.json')
done={'TASK-CANCELLATION-001','TASK-STOCK-COMPENSATION-001'}
check('79 stable Task IDs',len(now['tasks'])==79 and {r['id'] for r in now['tasks']}=={r['id'] for r in base['tasks']})
check('Backlog counts',Counter(r['status'] for r in now['tasks'])=={'DONE':20,'READY':1,'BLOCKED':49,'READY WITH OPEN DEPENDENCIES':9})
for old,row in zip(base['tasks'],now['tasks']):
    text=read(row['path'])
    original=subprocess.check_output(['git','show','0ada0fe96e27814f1ac379cfacb38a724aee6187:'+row['path']],cwd=root).decode('utf-8-sig').replace('\r\n','\n')
    if row['id'] not in done|{'TASK-CANCELLATION-002'}:
        check(row['id']+' canonical specification unchanged',text==original)
        check(row['id']+' classification unchanged',row['status']==old['status'])
        continue
    check(row['id']+' canonical status',re.search(r'## Status\s+([^\n]+)',text)[1]==row['status'])
    for field,heading in [('scope','Scope'),('outOfScope','Out of Scope'),('acceptanceCriteria','Acceptance Criteria'),('definitionOfDone','Definition of Done')]:
        match=re.search(r'## '+heading+r'\n\n(.*?)(?=\n\n## |\Z)',text,re.S)
        check(row['id']+' preserve '+field,match is not None and match[1].replace('[x]','[ ]').strip()==old[field].replace('[x]','[ ]').strip())
    check(row['id']+' status delta authorized',row['status']==('DONE' if row['id'] in done else 'READY' if row['id']=='TASK-CANCELLATION-002' else old['status']))
check('140 HARD edges',sum(len(r['dependencies']) for r in remote['tasks'])==140)
deps={r['issue']:r['dependencies'] for r in remote['tasks']}
visiting=set();visited=set()
def visit(n):
    if n in visiting:raise ValueError('cycle')
    if n in visited:return
    visiting.add(n)
    for d in deps.get(n,[]):visit(d)
    visiting.remove(n);visited.add(n)
try:
    for n in deps:visit(n)
    acyclic=True
except ValueError:acyclic=False
check('HARD graph acyclic',acyclic)
statuses={r['issue']:r['status'] for r in now['tasks']}
check('Only new Ready has fulfilled HARDs',deps[101]==[100,137] and all(statuses[d]=='DONE' for d in deps[101]))
check('Dependent tasks remain blocked',all(statuses[n]=='BLOCKED' for n in [108,171,172,173]))
backend=data('support/evidence/testing/sprint-12-backend-final-summary.json')
check('Backend650 mandatory green',all(backend[k]==v for k,v in {'tests':650,'suites':166,'failures':0,'errors':0,'skipped':0,'exitCode':0}.items()))
front=data('support/evidence/testing/sprint-12-frontend-tests.json')
check('Frontend75 green',front['numTotalTests']==75 and front['numPassedTests']==75 and front['numFailedTests']==front['numPendingTests']==0)
check('Frontend final checks exit0',all(data('support/evidence/testing/sprint-12-frontend-final-exit.json')[k]==0 for k in ['tests','typecheck','lint']))
check('Graph update executed',data('support/evidence/testing/sprint-12-graphify-exit.json')['exitCode']==0)
graph=data('graphify-out/graph.json');nodes={n['id'] for n in graph['nodes']};edges=graph.get('links',graph.get('edges',[]))
check('Graph has CancellationService',any('CancellationService' in str(n.get('label','')) for n in graph['nodes']))
check('Graph endpoints valid',all(e['source'] in nodes and e['target'] in nodes for e in edges))
graph_health={'nodes':len(nodes),'edges':len(edges),'selfLoops':sum(e['source']==e['target'] for e in edges),'sqlParserUnavailable':True,'semanticDocsNotRefreshed':True}
tracked=subprocess.check_output(['git','ls-tree','-r','--name-only','0ada0fe96e27814f1ac379cfacb38a724aee6187','code/back/spacefit/src/main/resources/db/migration'],cwd=root,text=True).splitlines()
unchanged=True
for p in tracked:
    old=subprocess.check_output(['git','show','0ada0fe96e27814f1ac379cfacb38a724aee6187:'+p],cwd=root)
    if old.replace(b'\r\n',b'\n')!=(root/p).read_bytes().replace(b'\r\n',b'\n'):unchanged=False
check('Applied migrations unchanged',unchanged)
new=[p for p in (root/'code/back/spacefit/src/main/resources/db/migration').rglob('*.sql') if str(p.relative_to(root)).replace('\\','/') not in tracked]
check('Exactly3 additive migrations',len(new)==3)
if (root/'support/evidence/management/sprint-12-remote-done.json').exists():
    final=data('support/evidence/management/sprint-12-remote-done.json')
    check('Remote79 HARD140 unchanged',{r['issue']:r['dependencies'] for r in final['tasks']}==deps)
    check('Remote delivered issues closed completed',all(r['state']=='closed' and r['stateReason']=='completed' for r in final['tasks'] if r['id'] in done))
    check('Remote only2 newly closed',all(r['state']==('closed' if statuses[r['issue']]=='DONE' else 'open') for r in final['tasks']))
output={'passed':sum(r['passed'] for r in results),'failed':sum(not r['passed'] for r in results),'graphHealth':graph_health,'results':results}
(root/'support/evidence/testing/sprint-12-traceability-checks.json').write_text(json.dumps(output,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps({k:v for k,v in output.items() if k!='results'}))
for r in results:
    if not r['passed']:print('FAIL',r['check'])
raise SystemExit(bool(output['failed']))
