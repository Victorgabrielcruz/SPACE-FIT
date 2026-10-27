"""Persist documentary execution results; no app-code or remote mutations."""
from pathlib import Path
import json,re
root=Path(__file__).resolve().parents[3]
def read(p):return (root/p).read_text(encoding='utf-8-sig')
def write(p,t):
    (root/p).parent.mkdir(parents=True,exist_ok=True)
    (root/p).write_text(t,encoding='utf-8')
def append(p,t):write(p,read(p).rstrip()+'\n\n'+t+'\n')
task='docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md'
t=read(task).replace('\nREADY\n','\nDONE — Sprint 10, 2026-10-27\n',1).replace('- [ ]','- [x]')
t=re.sub(r'(?ms)(^## Current State\n).*?(?=^## )',r'\1\nDOCUMENTED / runtime NOT IMPLEMENTED. Checklist consolidado com base nas decisões aprovadas, sem enums ou efeitos novos.\n\n',t)
t+='\n## Completion Evidence\n\n[Checklist canônico](../../../../../03-architecture/completion-checklists.md) e [evidência AC/DoD](../../../../../../support/evidence/architecture/task-completion-001-2026-10-27.md). Somente escopo documental concluído; runtime e gates de capabilities permanecem abertos.\n'
write(task,t)
p='docs/09-management/implementation/task-index.md';t=read(p).replace('| READY | 1 |','| READY | 0 |').replace('| DONE | 16 |','| DONE | 17 |')
lines=t.splitlines()
for i,line in enumerate(lines):
    if line.startswith('| [TASK-COMPLETION-001]'):
        cells=line.split('|');cells[4]=' DONE ';cells[7]=' Sprint 10: checklist documental consolidado, 4/4 AC e 5/5 DoD; runtime segue nas Tasks próprias. ';lines[i]='|'.join(cells)
t='\n'.join(lines)+'\n\n## Resultado da Sprint 10\n\nCOMPLETION-001 DONE após consolidação documental. 79 Tasks: 17 Done, 0 Ready, 12 dependências abertas, 50 Blocked. [Snapshot final](../../../support/evidence/management/sprint-10-backlog.json). 002/003, CANCELLATION-004 e RETURN-005 receberam checklist definido; continuam bloqueadas pelos outros HARDs/runtime. Nenhuma Ready nova; nenhuma Sprint seguinte planejada.\n'
write(p,t)
p='docs/09-management/implementation/epics/EPIC-COMPLETION/overview.md';t=read(p)
t=t.replace('| READY | PEND-TECH-008/009 DECIDED; fontes aprovadas. | Sem blocker da consolidação documental; runtime permanece nas próximas Tasks. |','| DONE | PEND-TECH-008/009 DECIDED; fontes aprovadas. | Sprint 10: checklist documental; runtime 002/003 ainda BLOCKED. |')
t+='\n## Sprint 10 — consolidação documental\n\n[Checklist canônico](../../../../03-architecture/completion-checklists.md) concluído em COMPLETION-001. Epic continua NOT IMPLEMENTED para runtime: 1/3 Tasks Done, 002/003 Blocked. Não equivale à implementação de selos ou fechamento de riscos/segurança.\n'
write(p,t)
for p in ['docs/03-architecture/adr/ADR-002-refund-obligation-ledger-and-concurrency.md','docs/03-architecture/adr/ADR-004-durable-event-delivery-boundaries.md']:
    append(p,'## Complemento do owner — 2026-10-27\n\n[PEND-TECH-008/009 DECIDED](../../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md) e [checklist consolidado](../completion-checklists.md): notificação obrigatória satisfeita por intenção durável recuperável, sem aguardar provider. Unidade multiagregado usa Order → Return → Payment → Refund → RefundAttempt → Stock somente quando necessário; reler/revalidar após lock e nunca chamar provider sob lock. Não resolve os demais PENDs de Refund/Return nem comprova runtime.')
for p in ['docs/02-requirements/functional-requirements.md','docs/02-requirements/use-cases.md','docs/02-requirements/traceability-matrix.md']:
    append(p,'## Rastreabilidade de Completion — Sprint 10\n\nFR-013 / BR-027 / UC-003/010 → [checklist canônico](../03-architecture/completion-checklists.md) → TASK-COMPLETION-001 / #104 / Sprint 10. Revisão documental concluída; runtime NOT IMPLEMENTED nas Tasks COMPLETION-002/003 e capabilities. PEND-TECH-008/009 DECIDED não fecha outros PENDs ou gates.')
for id in ['TASK-COMPLETION-002','TASK-COMPLETION-003','TASK-CANCELLATION-004','TASK-RETURN-005']:
    p=next((root/'docs/09-management/implementation/epics').glob('*/tasks/'+id+'*.md'))
    t=p.read_text(encoding='utf-8')
    t+='\n## Dependência satisfeita — Sprint 10\n\nCOMPLETION-001 DONE e [checklist definido](../../../../../03-architecture/completion-checklists.md). Permanecem os outros HARDs e contratos/outcomes de runtime da Task. Nenhuma promoção automática para Ready.\n'
    if id=='TASK-COMPLETION-002':t=t.replace('Blocked até checklist e contracts causais.','Checklist COMPLETION-001 DONE; permanecem contracts/outcomes causais das capabilities e mensageria.')
    p.write_text(t,encoding='utf-8')
snapshot=json.loads(read('support/evidence/management/decisions-008-009-backlog-2026-10-27.json'))
snapshot['phase']='Sprint 10 Phase 16 / Phase 17';snapshot['counts']={'DONE':17,'READY':0,'READY WITH OPEN DEPENDENCIES':12,'BLOCKED':50}
for row in snapshot['tasks']:
    row['previous']=row['status']
    if row['id']=='TASK-COMPLETION-001':
        row['status']='DONE';row['reconciliation']='Checklist documental concluído, runtime não implementado.'
    if row['id'] in ['TASK-COMPLETION-002','TASK-COMPLETION-003','TASK-CANCELLATION-004','TASK-RETURN-005']:
        row['reconciliation']='COMPLETION-001 DONE; demais HARDs/outcomes de runtime mantêm BLOCKED.'
    content=(root/row['path']).read_text(encoding='utf-8-sig')
    for heading,key in [('Dependencies','dependencies'),('Blocking Conditions','blockers')]:
        m=re.search(r'^## '+heading+r'[^\n]*\n(.*?)(?=^## |\Z)',content,re.M|re.S)
        if m:row[key]=m.group(1).strip()
write('support/evidence/management/sprint-10-backlog.json',json.dumps(snapshot,ensure_ascii=False,indent=2)+'\n')
append('docs/09-management/sprints/sprint-roadmap.md','## Sprint 10 — checklist de Completion\n\nSomente COMPLETION-001 / #104: consolidar predicados/authorities aprovados após decisões 008/009. [Planning e resultado](sprint-10.md). Não planejar Sprint 11 neste run; nenhuma nova Task criada.')
print('Documentary execution persisted; 17 Done / 0 Ready / 12 open dependencies / 50 Blocked.')
