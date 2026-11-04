"""Reconcile the two delivered foundations, preserving original scope and decisions."""
import json,re
from pathlib import Path
from collections import Counter
root=Path(__file__).resolve().parents[3]
def read(p): return (root/p).read_text(encoding='utf-8-sig')
def write(p,t): (root/p).write_text(t,encoding='utf-8')
snapshot=json.loads(read('support/evidence/management/sprint-11-backlog.json'))
done={'TASK-CANCELLATION-001','TASK-STOCK-COMPENSATION-001'}
ready='TASK-CANCELLATION-002'
note='Sprint 12: fundação implementada, quatro AC e cinco DoD verificados; efeitos e consumidores continuam fora do escopo.'
ready_note='CANCELLATION-001 e ORDER-ALIGNMENT-002 DONE; PEND-TECH-009 DECIDED. READY para decisão atômica, sem implementação nem Sprint futura atribuída.'
for row in snapshot['tasks']:
    if row['id'] not in done|{ready}: continue
    target='DONE' if row['id'] in done else 'READY'
    row['status']=target;row['review']=note if target=='DONE' else ready_note
    row['blockers']=row['review']
    t=read(row['path'])
    t=re.sub(r'(## Status\n\n)[^\n]+',lambda m:m[1]+target,t,count=1)
    if target=='DONE':
        t=t.replace('- [ ]','- [x]')
        t=re.sub(r'(## Current State\n\n).*?(?=\n\n## )',lambda m:m[1]+note,t,count=1,flags=re.S)
        row['acceptanceCriteria']=row['acceptanceCriteria'].replace('- [ ]','- [x]')
        row['definitionOfDone']=row['definitionOfDone'].replace('- [ ]','- [x]')
    t=re.sub(r'(## Blocking Conditions\n\n).*?(?=\n\n## )',lambda m:m[1]+row['blockers'],t,count=1,flags=re.S)
    t+='\n## Sprint 12 — reconciliação, 2026-11-04\n\n'+row['review']+' [Evidência AC/DoD e validações](../../../../../../support/evidence/testing/sprint-12-foundations.md). [Sprint 12](../../../../sprints/sprint-12.md). Anotações anteriores sem implementação são históricas. RELEASE NOT READY; Phase 18 não executada.\n'
    write(row['path'],t)
    epic=str(Path(row['path']).parent.parent/'overview.md')
    e=read(epic)
    e='\n'.join(line.replace('| READY |','| DONE |') if line.startswith('| ['+row['id']+']') and target=='DONE' else line.replace('| BLOCKED |','| READY |') if line.startswith('| ['+row['id']+']') else line for line in e.splitlines())+'\n'
    write(epic,e)
for epic in ['EPIC-CANCELLATION','EPIC-STOCK-COMPENSATION']:
    path=f'docs/09-management/implementation/epics/{epic}/overview.md'
    write(path,read(path)+'\n## Sprint 12 — fundação entregue\n\nTask 001 DONE (1/4 do Epic); Epic permanece parcial. Cancellation002 READY, sem execução; consumidores de estoque e demais efeitos permanecem nas Tasks próprias. [Sprint 12](../../../sprints/sprint-12.md). Nenhum release gate fechado.\n')
snapshot.update(counts=dict(Counter(r['status'] for r in snapshot['tasks'])),date='2026-11-04',baseline='0ada0fe96e27814f1ac379cfacb38a724aee6187',sprint=12,source='Canonical specifications and Sprint 12 implementation/tests; earlier classification fields remain historical.')
write('support/evidence/management/sprint-12-backlog.json',json.dumps(snapshot,ensure_ascii=False,indent=2)+'\n')
path='docs/09-management/implementation/task-index.md';t=read(path)
for old,new in [('| READY | 2 |','| READY | 1 |'),('| BLOCKED | 50 |','| BLOCKED | 49 |'),('| DONE | 18 |','| DONE | 20 |')]:t=t.replace(old,new,1)
rows={r['id']:r for r in snapshot['tasks'] if r['id'] in done|{ready}}
lines=t.splitlines()
for i,line in enumerate(lines):
    match=re.match(r'\| \[(TASK-[^]]+)\]',line)
    if match and match[1] in rows:
        row=rows[match[1]];cells=line.split('|');cells[4]=' '+row['status']+' ';cells[7]=' '+row['blockers']+' ';lines[i]='|'.join(cells)
t='\n'.join(lines)+'\n\n## Sprint 12 — reconciliação\n\nCANCELLATION-001/#100 e STOCK-COMPENSATION-001/#170 DONE: fundações, sem decisão cancel×ship ou execução dos efeitos. **79 Tasks: 20 Done / 1 Ready / 9 Ready with open dependencies / 49 Blocked**. Somente CANCELLATION-002/#101 recém-Ready; nenhuma Sprint futura atribuída. #108/#171/#172/#173 continuam Blocked por predecessores/decisões restantes, apesar de Stock001 satisfeito. [Snapshot individual](../../../support/evidence/management/sprint-12-backlog.json), [evidência](../../../support/evidence/testing/sprint-12-foundations.md), [Sprint](../sprints/sprint-12.md). Snapshots anteriores são históricos; RELEASE NOT READY e parada após Phase 17.\n'
write(path,t)
path='docs/09-management/sprints/sprint-roadmap.md';t=read(path)
t=t.replace('| Ciclos seguintes | Sem Tasks committed | Após a reconciliação anterior, Cancellation001 e Stock001 são Ready; nenhum compromisso futuro nesta execução. Cleanup permanece proposta, RELEASE NOT READY e Phase 18 fora do escopo. |','| [Sprint 12](sprint-12.md) | `COMPLETED — PHASE 17 RECONCILED` | Duas fundações entregues: CANCELLATION-001/#100 e STOCK-COMPENSATION-001/#170; 650 testes backend e 75 frontend PASS. |\n| Ciclos seguintes | Sem Tasks committed | Cancellation002 Ready; nenhuma Sprint futura atribuída. Cleanup permanece proposta; RELEASE NOT READY. |')
write(path,t+'\n## Sprint 12 — novo run em 2026-11-04\n\nDuas Tasks committed neste run autorizado; [plano e resultado](sprint-12.md). A parada da Sprint 11 é histórica. Parar após Phase 17, sem Sprint 13 ou Phase 18.\n')
for path,heading,body in [
('docs/03-architecture/data-model.md','Sprint 12 — fundações persistentes','Cancellation tem intenção imutável em orders.cancellation_process, UNIQUE(order_id); Catalog adiciona vínculo ao movimento original e provenance causal sem reescrever histórico. [Contrato Cancellation](cancellation-contract.md) e [estoque causal](causal-stock-contract.md) documentam campos/constraints e limites.'),
('docs/08-operations/monitoring.md','Sprint 12 — atualização de disponibilidade','A intenção persistente de Cancellation e os tipos causais do Catalog agora existem; isso não implementa consumidores, decisão cancel×ship, métricas/alertas ou compensação. [Evidência da Sprint 12](../../support/evidence/testing/sprint-12-foundations.md). PEND-OPS-001/002 e demais gaps operacionais permanecem.')]:
    write(path,read(path)+'\n## '+heading+'\n\n'+body+'\n')
print(snapshot['counts'])
