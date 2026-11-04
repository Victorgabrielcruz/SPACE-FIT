"""Document integrity and baseline verification, not application/runtime tests."""
import argparse,json,re,subprocess
from pathlib import Path
from collections import Counter
from graphlib import TopologicalSorter
from urllib.parse import unquote
root=Path(__file__).resolve().parents[3]
base='69f9c9f55dfdae38cd770def83559e728a18abe7'
target='TASK-OPERATIONS-READINESS-001'
p=argparse.ArgumentParser();p.add_argument('mode',choices=['execution','review']);args=p.parse_args()
checks=[]
def check(name,ok,detail=''):checks.append(dict(name=name,passed=bool(ok),detail=detail))
def read(p):return (root/p).read_text(encoding='utf-8-sig')
def git(*a):return subprocess.check_output(['git',*a],cwd=root,text=True,encoding='utf-8').strip()
def section(t,h):
    m=re.search(r'^## '+re.escape(h)+r'\b[^\n]*\n(.*?)(?=^## |\Z)',t,re.M|re.S|re.I)
    return m.group(1).strip() if m else ''
initial=json.loads(read('support/evidence/management/pending-backlog-2026-10-27.json'))['tasks']
rows=json.loads(read('support/evidence/management/sprint-11-backlog.json'))['tasks']
byid={r['id']:r for r in rows}
remote=json.loads(read('support/evidence/management/sprint-11-remote-'+('done' if args.mode=='review' else 'inspect')+'.json'))['tasks']
oldremote=json.loads(read('support/evidence/management/pending-backlog-remote.json'))['tasks']
check('79 unique canonical IDs, unchanged Task set',len(rows)==len(byid)==79 and set(byid)=={r['id'] for r in initial})
check('79 scalar unique remote Issue numbers',len(remote)==79 and len({r['issue'] for r in remote})==79 and all(isinstance(r['issue'],int) for r in remote))
number={r['issue']:r['id'] for r in remote};rmap={r['id']:r for r in remote}
graph={r['id']:{number[n] for n in r['dependencies'] if n in number} for r in remote}
check('All native HARD targets mapped',all(n in number for r in remote for n in r['dependencies']))
try:list(TopologicalSorter(graph).static_order());acyclic=True
except Exception:acyclic=False
check('140 native HARDs acyclic',sum(map(len,graph.values()))==140 and acyclic)
check('Native HARD edges unchanged since previous reconciliation',all(sorted(rmap[r['id']]['dependencies'])==sorted(r['dependencies']) for r in oldremote))
counts=Counter();status_mismatches=[];scope_changes=[];ac_changes=[]
for r in rows:
    t=read(r['path']);old=git('cat-file','blob',base+':'+r['path'])
    status=re.search(r'\b(READY WITH OPEN DEPENDENCIES|READY|DONE|BLOCKED)\b',section(t,'Status')).group(1);counts[status]+=1
    if status!=r['status']:status_mismatches.append(r['id'])
    for h in ['Objective','Scope','Out of Scope','Dependencies']:
        if section(t,h)!=section(old,h):scope_changes.append((r['id'],h))
    for h in ['Acceptance Criteria','Definition of Done']:
        normalize=lambda s:s.replace('- [x]','- [ ]')
        if normalize(section(t,h))!=normalize(section(old,h)):ac_changes.append((r['id'],h))
check('All 79 Task statuses agree with snapshot',not status_mismatches,str(status_mismatches))
check('Scope, objectives, dependencies and out-of-scope unchanged',not scope_changes,str(scope_changes))
check('Original AC/DoD text preserved',not ac_changes,str(ac_changes))
check('Exactly OPS001 status changed',[(r['id'],byid[r['id']]['status']) for r in initial if r['status']!=byid[r['id']]['status']]==[(target,'DONE')])
check('Backlog counts 18/2/9/50',dict(counts)=={'DONE':18,'READY':2,'READY WITH OPEN DEPENDENCIES':9,'BLOCKED':50},str(dict(counts)))
check('Ready HARDs satisfied',all(all(byid[d]['status']=='DONE' for d in graph[r['id']]) for r in rows if r['status']=='READY'))
check('Ready frontier unchanged except committed Task',{r['id'] for r in rows if r['status']=='READY'}=={'TASK-CANCELLATION-001','TASK-STOCK-COMPENSATION-001'})
check('OPS002 remains Blocked despite OPS001 Done',byid['TASK-OPERATIONS-READINESS-002']['status']=='BLOCKED')
index=read('docs/09-management/implementation/task-index.md');im={}
for line in index.splitlines():
    m=re.match(r'^\| \[(TASK-[A-Z0-9-]+)\]',line)
    if m:im[m.group(1)]=line.split('|')[4].strip()
check('Index matches all 79 Tasks',len(im)==79 and all(im[r['id']]==r['status'] for r in rows))
t=read(byid[target]['path'])
check('4 AC and 5 DoD checked',section(t,'Acceptance Criteria').count('- [x]')==4 and section(t,'Definition of Done').count('- [x]')==5)
protected=['code','infra','AGENTS.md','docs/02-requirements','docs/03-architecture','docs/04-api','docs/05-security','docs/06-quality','docs/07-infrastructure','docs/10-client','docs/09-management/risks.md','docs/09-management/conflicts.md','docs/09-management/release-readiness.md','docs/09-management/decisions']
check('Application/schema/API/infra/decisions/security/legal/gates unchanged',git('diff',base,'--',*protected)=='')
changed=set(git('diff','--name-only',base).splitlines())|set(git('ls-files','--others','--exclude-standard').splitlines())
check('No next Sprint created',not (root/'docs/09-management/sprints/sprint-12.md').exists())
pending=read('docs/09-management/pending-decisions.md')
for id,state in [('PEND-TECH-008','DECIDED'),('PEND-TECH-009','DECIDED'),('PEND-TECH-010','DECIDED'),('PEND-OPS-001','PENDING'),('PEND-OPS-002','PENDING'),('PEND-SEC-001','OPEN / RELEASE BLOCKER')]:
    line=next(l for l in pending.splitlines() if l.startswith('| '+id+' |'))
    check(id+' state preserved',state in line.split('|')[3])
broken=[];links=0
for name in changed:
    if not name.endswith('.md') or name.startswith('graphify-out/'):continue
    file=root/name
    if not file.exists():continue
    for link in re.findall(r'\]\(([^)]+)\)',file.read_text(encoding='utf-8-sig')):
        destination=link.split('#')[0].strip('<>')
        if not destination or re.match(r'^[a-zA-Z]+:',destination):continue
        links+=1
        if not (file.parent/unquote(destination)).resolve().exists():broken.append([name,destination])
check('Changed Markdown relative links and source citations resolve',not broken,f'{links} links; {broken}')
catalog=read('docs/08-operations/monitoring.md')
table=catalog.split('## Catálogo por fluxo, fonte e lacuna')[1].split('## Triagem')[0]
table_rows=[l for l in table.splitlines() if l.startswith('|')]
check('Signal catalog table has four columns',len(table_rows)>=18 and all(len(l.split('|'))==6 for l in table_rows))
check('Catalog distinguishes no operational validation',all(s in catalog for s in ['NOT OPERATIONALLY VALIDATED','PEND-OPS-001','GAP','CONSULTÁVEL','Owner / Technical Operator']))
sources={
 'local metrics only':('code/back/spacefit/src/main/java/com/spacefit/storefrontcontent/infrastructure/observability/StorefrontContentMetrics.java',['Counter','Timer']),
 'fallback registry':('code/back/spacefit/src/main/java/com/spacefit/storefrontcontent/infrastructure/config/StorefrontContentInfrastructureConfiguration.java',['SimpleMeterRegistry']),
 'outbox failure log':('code/back/spacefit/src/main/java/com/spacefit/messaging/infrastructure/dispatch/OutboxDispatcher.java',['failure.getClass().getSimpleName()','markFailed']),
 'payment lease state':('code/back/spacefit/src/main/java/com/spacefit/payment/infrastructure/persistence/JdbcPaymentAttemptRecoveryQueue.java',['recovery_lease_until','skip locked']),
 'webhook state':('code/back/spacefit/src/main/java/com/spacefit/payment/infrastructure/persistence/JdbcOrderWebhookInbox.java',['processed_at','on conflict (request_id) do nothing']),
 'conditional alarm':('infra/aws/spacefit-messaging.yaml',['PaymentProcessingDlqAlarm','AlarmActions: !If']),
 'audit key restriction':('code/back/spacefit/src/main/java/com/spacefit/identity/domain/audit/AuditLog.java',['FORBIDDEN_KEY_FRAGMENTS','validateMetadata'])}
for name,(path,tokens) in sources.items():check('Source verification: '+name,all(s in read(path) for s in tokens))
check('No Actuator dependency claimed', 'spring-boot-starter-actuator' not in read('code/back/spacefit/pom.xml'))
g=json.loads(read('graphify-out/graph.json'));ids={n['id'] for n in g['nodes']}
check('Graph endpoints exist',all(e['source'] in ids and e['target'] in ids for e in g['links']))
semantic=json.loads(read('support/evidence/management/sprint-11-graph-semantic.json'))
check('Explicit catalog semantic fragment preserved in Graphify',all(n['id'] in ids for n in semantic['nodes']) and len(semantic['nodes'])==20 and len(semantic['edges'])==34)
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True,text=True)
check('git diff --check',diff.returncode==0,diff.stdout+diff.stderr)
if args.mode=='review':
    check('79 Issue states agree Done/non-Done',all(rmap[r['id']]['state']==('closed' if r['status']=='DONE' else 'open') for r in rows))
    check('OPS001 Issue closed as completed',rmap[target]['state']=='closed' and rmap[target]['stateReason']=='completed')
    check('Only committed Issue state changed',all(rmap[r['id']]['state']==r['state'] for r in json.loads(read('support/evidence/management/sprint-11-remote-inspect.json'))['tasks'] if r['id']!=target))
    check('Execution commit published and review performed separately',git('rev-parse','HEAD')==git('rev-parse','origin/feat/sprint-11') and 'deliver operational' in git('log','-1','--format=%s'))
result=dict(mode=args.mode,baseline=base,head=git('rev-parse','HEAD'),counts=dict(counts),checks=checks,tests=len(checks),failures=sum(not c['passed'] for c in checks),errors=0,skipped=0,applicationTestsExecuted=0)
out=root/f'support/evidence/management/sprint-11-validation-{args.mode}.json'
out.write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps({k:v for k,v in result.items() if k!='checks'}))
for c in checks:
    if not c['passed']:print('FAILED:',c['name'],c['detail'])
raise SystemExit(bool(result['failures']))
