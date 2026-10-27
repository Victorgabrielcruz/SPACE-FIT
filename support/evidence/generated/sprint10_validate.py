"""Read-only checks of inventory, decision traceability, relative links and scope.
Writes only its evidence JSON; does not execute application tests.
"""
import argparse, json, re, subprocess
from collections import Counter
from pathlib import Path
from urllib.parse import unquote
root=Path(__file__).resolve().parents[3]
parser=argparse.ArgumentParser();parser.add_argument('--phase',choices=['decisions','planning','execution','review'],required=True);args=parser.parse_args()
def git(*a):return subprocess.check_output(['git',*a],cwd=root,text=True).strip()
checks=[]
def check(name,ok,detail=''):
    checks.append(dict(name=name,passed=bool(ok),detail=detail))
rows=[]
for p in sorted((root/'docs/09-management/implementation/epics').glob('*/tasks/TASK-*.md')):
    t=p.read_text(encoding='utf-8-sig');id=re.search(r'^# (TASK-[A-Z0-9-]+)',t).group(1)
    status=re.search(r'^## Status[^\n]*\n(.*?)(?=^## |\Z)',t,re.M|re.S).group(1)
    status=re.search(r'\b(READY WITH OPEN DEPENDENCIES|READY|DONE|BLOCKED|IN_PROGRESS|REVIEW|TESTING|CANCELLED)\b',status).group(1)
    rows.append(dict(id=id,status=status,path=p.relative_to(root).as_posix()))
counts=dict(Counter(r['status'] for r in rows))
expected={'DONE':16,'READY':1,'READY WITH OPEN DEPENDENCIES':12,'BLOCKED':50} if args.phase in ['decisions','planning'] else {'DONE':17,'READY WITH OPEN DEPENDENCIES':12,'BLOCKED':50}
check('79 unique canonical Tasks',len(rows)==len({r['id'] for r in rows})==79)
check('Expected reconciled counts',counts==expected,str(counts))
index=(root/'docs/09-management/implementation/task-index.md').read_text(encoding='utf-8')
indexrows={m.group(1):m.group(2).strip() for m in re.finditer(r'^\| \[(TASK-[A-Z0-9-]+)\].*?\| \[EPIC-[^\n]*?\|[^|]*\|([^|]+)\|',index,re.M)}
check('Index and all Task statuses agree',len(indexrows)==79 and all(indexrows.get(r['id'])==r['status'] for r in rows))
pending=(root/'docs/09-management/pending-decisions.md').read_text(encoding='utf-8')
check('008 and 009 decided; 010 preserved',all(re.search(r'^\| '+id+r' .*?\| DECIDED',pending,re.M) for id in ['PEND-TECH-008','PEND-TECH-009','PEND-TECH-010']))
decision=(root/'docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md').read_text(encoding='utf-8')
check('Canonical lock order recorded','Order → Return → Payment → Refund → RefundAttempt → Stock' in decision)
check('Notification delivery independent of business completion','Business completion != external delivery confirmation' in decision)
check('Previous checklists proposal preserved',git('diff','3a57985492298cc05cdd282e7530a4c2d91703db','--','support/assessments/audit/pend-tech-008-completion-checkpoint-2026-09-30.md')=='')
check('Legal artifacts preserved',git('diff','3a57985492298cc05cdd282e7530a4c2d91703db','--','docs/10-client/legal/contract-responsibility-baseline.md','docs/10-client/legal/owner-legal-attention-register.md')=='')
check('Application, infra, contracts, migrations and tests unchanged',git('diff','3a57985492298cc05cdd282e7530a4c2d91703db','--','code','infra')=='')
check('Sprints 1 to 9 unchanged',git('diff','3a57985492298cc05cdd282e7530a4c2d91703db','--',*[f'docs/09-management/sprints/sprint-{i:02}.md' for i in range(1,10)])=='')
check('Risk/security/conflict registers preserved',git('diff','3a57985492298cc05cdd282e7530a4c2d91703db','--','docs/09-management/risks.md','docs/09-management/conflicts.md','docs/05-security','docs/09-management/release-readiness.md')=='')
if args.phase=='review':
    remote=json.loads((root/'support/evidence/management/sprint-10-issues-inspect.json').read_text(encoding='utf-8-sig'))
    mapping={r['id']:r for r in remote}
    check('79 distinct scalar remote Issue IDs',len(mapping)==len({r['issue'] for r in remote})==79)
    check('All canonical Done/Open states match remote Issues',all(mapping[r['id']]['state']==('closed' if r['status']=='DONE' else 'open') for r in rows))
    graph=json.loads((root/'graphify-out/graph.json').read_text(encoding='utf-8'))
    labels={n.get('label') for n in graph['nodes']}
    check('Graph contains canonical new decision/checklist concepts',{'PEND-TECH-008 DECIDED','PEND-TECH-009 DECIDED','CancellationCompletion','ReturnCompletion'}<=labels)
    task=(root/'docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md').read_text(encoding='utf-8')
    check('4 AC and 5 DoD checked; no unchecked acceptance item',task.count('- [x]')==9 and '- [ ]' not in task)
    check('No Sprint 11 planned',(root/'docs/09-management/sprints/sprint-11.md').exists()==False)
changed=set(git('diff','--name-only','3a57985492298cc05cdd282e7530a4c2d91703db').splitlines())|set(git('ls-files','--others','--exclude-standard').splitlines())
broken=[];links=0
for name in sorted(changed):
    p=root/name
    if p.suffix!='.md' or not p.exists() or name.startswith('graphify-out/'):continue
    for link in re.findall(r'\]\(([^)]+)\)',p.read_text(encoding='utf-8-sig')):
        target=link.split('#')[0].strip('<>')
        if not target or re.match(r'^[a-zA-Z]+:',target):continue
        links+=1
        if not (p.parent/unquote(target)).resolve().exists():broken.append(dict(source=name,target=target))
check('All changed Markdown relative file links resolve',not broken,f'{links} links; {broken}')
diff=subprocess.run(['git','diff','--check'],cwd=root,capture_output=True,text=True)
check('git diff --check',diff.returncode==0,diff.stdout+diff.stderr)
result=dict(phase=args.phase,baseline='3a57985492298cc05cdd282e7530a4c2d91703db',head=git('rev-parse','HEAD'),counts=counts,checks=checks,passed=sum(c['passed'] for c in checks),failed=sum(not c['passed'] for c in checks),applicationTestsExecuted=0,exitCode=0 if all(c['passed'] for c in checks) else 1)
(root/f'support/evidence/management/sprint-10-validation-{args.phase}.json').write_text(json.dumps(result,ensure_ascii=False,indent=2)+'\n',encoding='utf-8')
print(json.dumps(result,ensure_ascii=False,indent=2))
raise SystemExit(result['exitCode'])
