"""Reconcile only the committed documentary task; no new task or owner policy."""
import json,re
from pathlib import Path
from collections import Counter
root=Path(__file__).resolve().parents[3]
def read(p):return (root/p).read_text(encoding='utf-8-sig')
def write(p,t):(root/p).write_text(t,encoding='utf-8')
snapshot=json.loads(read('support/evidence/management/pending-backlog-2026-10-27.json'))
target='TASK-OPERATIONS-READINESS-001'
for row in snapshot['tasks']:
    if row['id']==target:
        row['status']='DONE'
        row['blockers']='Inventário/processo documental concluído na Sprint 11; runtime, thresholds, pessoas/canais e validação operacional permanecem nas Tasks próprias e PEND-OPS-001.'
        row['review']='Sprint 11: quatro AC e cinco DoD documentais verificados; não comprova monitoramento implantado.'
    if row['id']=='TASK-OPERATIONS-READINESS-002':
        row['blockers']='OPS001 DONE documental; permanece BLOCKED por INFRASTRUCTURE-READINESS-002, capability instrumentation e valores/roteamento/validação de alertas aprovados (PEND-OPS-001).'
snapshot['counts']=dict(Counter(r['status'] for r in snapshot['tasks']))
snapshot['date']='2026-11-04'
snapshot['baseline']='69f9c9f55dfdae38cd770def83559e728a18abe7'
snapshot['sprint']=11
snapshot['source']='Canonical Task specifications; initial remote readback + native HARDs; Sprint 11 documentary evidence. Previous classification fields are historical unless review updated.'
write('support/evidence/management/sprint-11-backlog.json',json.dumps(snapshot,ensure_ascii=False,indent=2)+'\n')
row=next(r for r in snapshot['tasks'] if r['id']==target)
t=read(row['path']);t=t.replace('## Status\n\nREADY','## Status\n\nDONE',1)
t=t.replace('- [ ]','- [x]')
t=t.replace('PARTIAL/PENDING; logs/health existem, alerts/abuse/reconciliation coverage incompletos.','Catálogo documental concluído na Sprint 11; runtime e validação operacional continuam parciais/pendentes, conforme fontes verificadas.')
t+='\n## Sprint 11 — evidência documental, 2026-11-04\n\nDONE no escopo de inventário/processo. [Catálogo canônico](../../../../../08-operations/monitoring.md), [evidência AC/DoD](../../../../../../support/evidence/operations/task-operations-readiness-001-2026-11-04.md) e [Sprint 11](../../../../sprints/sprint-11.md). Quatro AC e cinco DoD documentais verificados; nenhum threshold, pessoa/canal, provider, dashboard ou alerta implantado. PEND-OPS-001 continua PENDING; RELEASE NOT READY.\n'
write(row['path'],t)
epic='docs/09-management/implementation/epics/EPIC-OPERATIONS-READINESS/overview.md'
t=read(epic)
lines=t.splitlines()
for i,line in enumerate(lines):
    if line.startswith('| [TASK-OPERATIONS-READINESS-001]'):lines[i]=line.replace('| READY |','| DONE |')
t='\n'.join(lines)+'\n\n## Sprint 11 — resultado documental\n\nOPS001 DONE: [catálogo operacional](../../../../08-operations/monitoring.md) e processo de thresholds verificados, sem configuração/valores finais. Epic permanece PARTIALLY IMPLEMENTED: 1/5 Tasks DONE, 002/004/005 BLOCKED e 003 com dependências abertas. PEND-OPS-001/002 e gates reais preservados.\n'
write(epic,t)
index='docs/09-management/implementation/task-index.md';t=read(index)
t=t.replace('| READY | 3 |','| READY | 2 |',1).replace('| DONE | 17 |','| DONE | 18 |',1)
lines=t.splitlines()
for i,line in enumerate(lines):
    if line.startswith('| [TASK-OPERATIONS-READINESS-001]'):
        cells=line.split('|');cells[4]=' DONE ';cells[6]=' Sprint 11: inventário/processo documental concluídos; valores/configuração e operação permanecem PENDING. ';lines[i]='|'.join(cells)
t='\n'.join(lines)+'\n\n## Sprint 11 — reconciliação\n\nOPS001/#131 DONE documental (catálogo, owner/lacunas, processo de thresholds e redaction), sem implementar alertas. 79 Tasks: **18 Done / 2 Ready / 9 Ready with open dependencies / 50 Blocked**. Ready: CANCELLATION-001/#100 e STOCK-COMPENSATION-001/#170, sem Sprint. OPS002 recebeu predecessor documental satisfeito, mas permanece BLOCKED por infraestrutura/capability instrumentation e decisão/configuração operacional; nenhuma Task recém-Ready. [Snapshot individual completo](../../../support/evidence/management/sprint-11-backlog.json) e [Sprint](../sprints/sprint-11.md). Snapshots anteriores são históricos. RELEASE NOT READY; parar após Phase 17, sem Sprint 12 ou Phase 18.\n'
write(index,t)
path='docs/08-operations/monitoring.md';t=read(path).replace('ADR-002-refund-obligation-and-attempts.md','ADR-002-refund-obligation-ledger-and-concurrency.md')
t=t.replace('conservam escopo |\n| | | | Identity produz','conservam escopo | Identity produz')
write(path,t)
print(snapshot['counts'])
