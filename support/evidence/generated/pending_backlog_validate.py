"""Read-only documentary checks; writes its own result. No application tests."""
import json,re,subprocess,sys
from collections import Counter
from graphlib import TopologicalSorter
from pathlib import Path
from urllib.parse import unquote
ROOT=Path(__file__).resolve().parents[3]
BASE='0ad69a89cb0126176e3db0254d51be7d4704db6c'
def git(*args):return subprocess.check_output(['git',*args],cwd=ROOT,text=True,encoding='utf-8').strip()
def read(p):return (ROOT/p).read_text(encoding='utf-8-sig')
def section(t,h):
    m=re.search(r'^## '+re.escape(h)+r'[^\n]*\n(.*?)(?=^## |\Z)',t,re.M|re.S|re.I)
    return m.group(1).strip() if m else ''
checks=[]
def check(name,ok,detail=''):checks.append(dict(name=name,passed=bool(ok),detail=detail))
s=json.loads(read('support/evidence/management/pending-backlog-2026-10-27.json'));rows=s['tasks'];byid={r['id']:r for r in rows}
remote=json.loads(read('support/evidence/management/pending-backlog-remote.json'));rmap={r['id']:r for r in remote['tasks']};number={r['issue']:r['id'] for r in remote['tasks']}
check('79 distinct canonical IDs and remote Issues',len(rows)==len(byid)==len(rmap)==len(number)==79)
counts=Counter();acchanged=[];dodchanged=[]
for r in rows:
    t=read(r['path']);old=git('cat-file','blob',BASE+':'+r['path'])
    status=re.search(r'\b(READY WITH OPEN DEPENDENCIES|READY|DONE|BLOCKED)\b',section(t,'Status')).group(1)
    check(r['id']+' status matches evidence',status==r['status'])
    counts[status]+=1
    if section(t,'Acceptance Criteria')!=section(old,'Acceptance Criteria'):acchanged.append(r['id'])
    if section(t,'Definition of Done')!=section(old,'Definition of Done'):dodchanged.append(r['id'])
    check(r['id']+' scope/out-of-scope unchanged',all(section(t,h)==section(old,h) for h in ['Objective','Scope','Out of Scope']))
    check(r['id']+' has review, AC and DoD',r['classification'] and r['review'] and r['acceptanceCriteria'] and r['definitionOfDone'])
check('Expected inventory',dict(counts)=={'READY':3,'BLOCKED':50,'DONE':17,'READY WITH OPEN DEPENDENCIES':9},str(dict(counts)))
check('Every Acceptance Criterion unchanged',not acchanged,str(acchanged))
check('Every Definition of Done unchanged',not dodchanged,str(dodchanged))
index=read('docs/09-management/implementation/task-index.md')
im={}
for line in index.splitlines():
    m=re.match(r'^\| \[(TASK-[A-Z0-9-]+)\]',line)
    if m:im[m.group(1)]=line.split('|')[4].strip()
check('Index status agrees for 79 Tasks',len(im)==79 and all(im.get(r['id'])==r['status'] for r in rows))
graph={r['id']:{number[n] for n in r['dependencies'] if n in number} for r in remote['tasks']}
try:list(TopologicalSorter(graph).static_order());acyclic=True
except Exception:acyclic=False
check('140 native HARDs remain acyclic',sum(len(v) for v in graph.values())==140 and acyclic)
check('All Ready native HARDs satisfied',all(all(byid[p]['status']=='DONE' for p in graph[r['id']]) for r in rows if r['status']=='READY'))
check('Issues Closed/Open match Done/non-Done',all(rmap[r['id']]['state']==('closed' if r['status']=='DONE' else 'open') for r in rows))
check('Existing Completion001 remains Done',byid['TASK-COMPLETION-001']['status']=='DONE')
check('Order Alignment remains 5/5 Done',sum(r['status']=='DONE' for r in rows if r['id'].startswith('TASK-ORDER-ALIGNMENT-'))==5)
for id in ['008','009','010']:
    check('PEND-TECH-'+id+' remains decided',bool(re.search(r'^\| PEND-TECH-'+id+r' .*?\| DECIDED',read('docs/09-management/pending-decisions.md'),re.M)))
protected=['code','infra','AGENTS.md','docs/09-management/sprints','docs/10-client/legal/contract-responsibility-baseline.md','docs/10-client/legal/owner-legal-attention-register.md','docs/05-security','docs/09-management/risks.md','docs/09-management/conflicts.md','docs/09-management/release-readiness.md','docs/03-architecture/completion-checklists.md']
check('Application/schema/infra/sprints/legal/security/gates unchanged',git('diff',BASE,'--',*protected)=='')
changed=set(git('diff','--name-only',BASE).splitlines())|set(git('ls-files','--others','--exclude-standard').splitlines())
broken=[];links=0
for name in changed:
    if not name.endswith('.md') or name.startswith('graphify-out/'):continue
    p=ROOT/name
    for link in re.findall(r'\]\(([^)]+)\)',p.read_text(encoding='utf-8-sig')):
        target=link.split('#')[0].strip('<>')
        if not target or re.match(r'^[a-zA-Z]+:',target):continue
        links+=1
        if not (p.parent/unquote(target)).resolve().exists():broken.append([name,target])
check('Changed Markdown relative links resolve',not broken,f'{links} links; {broken}')
d=subprocess.run(['git','diff','--check'],cwd=ROOT,capture_output=True,text=True)
check('git diff --check',d.returncode==0,d.stdout+d.stderr)
check('No Sprint11',not (ROOT/'docs/09-management/sprints/sprint-11.md').exists())
if '--remote-updated' in sys.argv:
    check('Changed Issue notes read back',all('## Pending backlog reconciliation 2026-10-27' in rmap[r['id']]['body'] and 'Engineering status: '+r['status'] in rmap[r['id']]['body'] for r in rows if r['changed']))
result=dict(baseline=BASE,head=git('rev-parse','HEAD'),counts=dict(counts),checks=checks,passed=sum(c['passed'] for c in checks),failed=sum(not c['passed'] for c in checks),applicationTestsExecuted=0,limitations=['Project API INSUFFICIENT_SCOPES; Project fields not reconciled','SQL parser limited; migrations inspected directly','No application tests: documentary scope only','Graphify explain interrupted; query/path canonical verification used','Graphify AST update completed; additional semantic extraction agent write stalled and was interrupted; no semantic fragment merged'])
(ROOT/'support/evidence/management/pending-backlog-validation.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps({k:v for k,v in result.items() if k!='checks'},ensure_ascii=False))
for c in checks:
    if not c['passed']:print('FAILED',c['name'],c['detail'])
raise SystemExit(bool(result['failed']))
