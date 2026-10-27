"""Reproducible documentation/backlog reconciliation for owner decisions 008/009.
Run once on Sprint 9 baseline; no application-code or remote mutations.
"""
import json, re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
def read(p): return (ROOT / p).read_text(encoding='utf-8-sig')
def write(p, text):
    (ROOT / p).parent.mkdir(parents=True, exist_ok=True)
    (ROOT / p).write_text(text, encoding='utf-8')
def section(text, heading):
    m = re.search(r'^## '+re.escape(heading)+r'[^\n]*\n(.*?)(?=^## |\Z)', text, re.M|re.S)
    return m.group(1).strip() if m else ''
def replace_section(text, heading, value):
    pattern = r'(^## '+re.escape(heading)+r'[^\n]*\n).*?(?=^## |\Z)'
    result, count = re.subn(pattern, lambda m:m.group(1)+'\n'+value+'\n\n', text, count=1, flags=re.M|re.S)
    assert count == 1, heading
    return result
decision = 'docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md'
pending = 'docs/09-management/pending-decisions.md'
t = read(pending)
t = re.sub(r'^\| PEND-TECH-008 .*$', '| PEND-TECH-008 | Conclusão | DECIDED — implementação pendente | Owner 2026-10-27: efeitos de negócio concluídos + obrigação de notificação durável/recuperável; confirmação externa não condiciona Completion. [Decisão](decisions/owner-completion-lock-coordination-2026-10-27.md). | Consolidação documental COMPLETION-001; implementação/provas nas Tasks respectivas. |', t, flags=re.M)
t = re.sub(r'^\| PEND-TECH-009 .*$', '| PEND-TECH-009 | Coordenação por locks | DECIDED — implementação pendente | Order → Return → Payment → Refund → RefundAttempt → Stock; somente locks necessários, IDs determinísticos, revalidação pós-lock, nenhum provider sob lock. [Decisão](decisions/owner-completion-lock-coordination-2026-10-27.md). | Mesma política para HTTP/async/retry; estados específicos de Refund/Return permanecem pendentes. |', t, flags=re.M)
t += '\n## PEND-TECH-008/009 — histórico e aplicação\n\nPENDING até o checkpoint da Sprint 9; DECIDED pelo owner em 2026-10-27. A [decisão canônica](decisions/owner-completion-lock-coordination-2026-10-27.md) preserva a proposta anterior e define as obrigações de mensageria e a ordem global. Decisão não comprova runtime nem fecha PEND-TECH-004–007, CONF-011, riscos ou gates de segurança.\n'
write(pending,t)

refs = {
 'docs/03-architecture/architecture.md':'## Coordenação multiagregado decidida em 2026-10-27\n\n[Política canônica](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): Order → Return → Payment → Refund → RefundAttempt → Stock, somente recursos necessários, IDs ordenados, releitura/autorização/invariantes após lock. Nenhum provider sob lock; rollback integral e retry transitório limitado/seguro. Aplicável igualmente a HTTP, webhook, consumers, workers e reconciliação. Decisão não afirma migração global de todos os caminhos atuais.',
 'docs/03-architecture/messaging.md':'## Obrigações de notificação e Completion — PEND-TECH-008 DECIDED\n\n[Decisão do owner](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): efeitos obrigatórios de negócio concluídos e intenção durável recuperável bastam para Completion; envio externo é assíncrono e não condiciona commit. Registry interno/outbox externo preservados, um mecanismo primário por boundary. Mensageria responde por causal/correlation identity, dedup/idempotência, retry/restart, tentativas preservadas, estado observável, reconciliação e recuperação operacional. Falha externa não reverte negócio nem elimina obrigação. Publicação sem consumer/obrigação recuperável e sendEmail() síncrono isolado não satisfazem o predicado. Esta obrigação aprovada não afirma que os fluxos pós-venda já estejam implementados.',
 'docs/03-architecture/event-publication-decisions.md':'## Atualização explícita PEND-TECH-008/009 — 2026-10-27\n\nA [decisão posterior do owner](../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md) resolve notificação no Completion e ordem global de locks. Nas linhas históricas que citam PEND-TECH-007–009, somente 007 permanece pendente. INTERNAL DURABLE Registry / EXTERNAL outbox permanece PEND-TECH-010 DECIDED; payloads, estados completos de capabilities, claim/lease de Refund e provas de runtime não são criados por esta atualização.',
 'docs/03-architecture/adr/ADR-001-simplified-order-and-post-sale-model.md':'## Complemento do owner — 2026-10-27\n\n[PEND-TECH-008/009 DECIDED](../../09-management/decisions/owner-completion-lock-coordination-2026-10-27.md): Completion exige efeitos obrigatórios e obrigação durável recuperável de notificação, sem aguardar provider; Order primeiro e ordem global canônica para transações multiagregado. Primeiro commit válido vence em cancel×ship. Nenhuma integração externa sob lock. Não altera os estados de Order nem cria enums de Cancellation/Return.',
 'docs/09-management/decisions/phase-6-decision-register.md':'## Complemento posterior — PEND-TECH-008/009, 2026-10-27\n\nA [decisão explícita](owner-completion-lock-coordination-2026-10-27.md) substitui apenas a leitura de “notificações em estado terminal permitido” que exigisse confirmação externa: obrigação de notificação duravelmente registrada e recuperável satisfaz o predicado de Completion. Demais efeitos obrigatórios e ausência de ambiguidade permanecem. Ordem global de locks decidida; detalhes de Refund/Return ainda pendentes conservam seu escopo. Linhas históricas acima preservadas.',
}
for p,addition in refs.items(): write(p,read(p).rstrip()+'\n\n'+addition+'\n')

p='docs/02-requirements/business-rules.md';t=read(p)
t=t.replace('Selos de conclusão são únicos, imutáveis e proibidos enquanto houver efeito obrigatório pendente ou ambíguo.', 'Selos de conclusão são únicos, imutáveis e proibidos enquanto houver efeito obrigatório de negócio pendente ou ambíguo. Para notificação obrigatória, intenção durável e recuperável satisfaz o predicado; aceitação/entrega externa não condiciona o selo (PEND-TECH-008 DECIDED em 2026-10-27).')
write(p,t)
p='docs/02-requirements/functional-requirements.md';t=read(p)
t=t.replace('  - correções posteriores usam operações compensatórias e auditáveis em vez de reescrever o histórico.', '  - notificação obrigatória exige intenção durável recuperável, sem aguardar aceitação/entrega externa; falha do provider não reverte o negócio nem apaga a obrigação (PEND-TECH-008 DECIDED);\n  - correções posteriores usam operações compensatórias e auditáveis em vez de reescrever o histórico.')
write(p,t)
p='docs/02-requirements/use-cases.md';t=read(p)
t=t.replace('- **Garantias:** conclusão prematura é proibida; correções posteriores são compensatórias e auditáveis.', '- **Garantias:** conclusão prematura é proibida; notificação obrigatória está satisfeita por intenção durável recuperável, independentemente de confirmação externa (PEND-TECH-008 DECIDED). Falha do provider mantém obrigação observável/recuperável sem reverter negócio. Coordenação segue PEND-TECH-009 DECIDED. Correções posteriores são compensatórias e auditáveis.')
write(p,t)

reasons={
 'TASK-CANCELLATION-001':'Order Alignment DONE e PEND-TECH-008/009 DECIDED. Permanece contrato completo de estados/resultados por efeito de Cancellation ainda não formalizado: a decisão nova define Completion/notificação e locks, não aprova esses enums/transições. AC exige apenas estados aprovados; manter dependências abertas sem inventar contrato. Jurídico não bloqueia engenharia.',
 'TASK-CANCELLATION-002':'PEND-TECH-009 DECIDED e Order002 DONE; predecessor HARD CANCELLATION-001 ainda aberto. Primeiro commit válido vence e revalidação pós-lock seguem decisão canônica.',
 'TASK-CANCELLATION-004':'PEND-TECH-008 DECIDED; permanecem CANCELLATION-003, COMPLETION-001/002 e efeitos consumidores. Confirmação externa da notificação não é predecessor de Completion.',
 'TASK-COMPLETION-001':'Nenhum blocker decisório para a consolidação documental: PEND-TECH-008/009 DECIDED, Phase 6/FR/BR/UC/ADRs fornecem predicados. Outcomes de runtime não são predecessores desta revisão documental; nomes/contratos ainda pendentes permanecem reservados sem invenção.',
 'TASK-COMPLETION-003':'PEND-TECH-009 DECIDED; permanecem HARD COMPLETION-002 e efeitos obrigatórios implementados, além dos gates próprios de operação.',
 'TASK-STOCK-COMPENSATION-001':'PEND-TECH-009 DECIDED; autorização/resoluções finais de RETURN ainda dependem de PEND-TECH-007. Tipos conhecidos não bastam ao DoD integral.',
 'TASK-STOCK-COMPENSATION-002':'PEND-TECH-009/010 DECIDED; permanecem STOCK-COMPENSATION-001 e CANCELLATION-002 (Order001/002 DONE).',
}
baseline=json.loads(read('support/evidence/management/sprint-09-backlog.json'))
prior={r['id']:r['status'] for r in baseline['tasks']}
rows=[]
for path in sorted((ROOT/'docs/09-management/implementation/epics').glob('*/tasks/TASK-*.md')):
 t=path.read_text(encoding='utf-8-sig');id=re.search(r'^# (TASK-[A-Z0-9-]+)',t).group(1)
 if id in reasons: t=replace_section(t,'Blocking Conditions',reasons[id])
 if id=='TASK-COMPLETION-001':
  t=replace_section(t,'Status','READY')
  t=replace_section(t,'Dependencies','DECISION: PEND-TECH-008/009 DECIDED em 2026-10-27; INPUT: Phase 6, FR-013, BR-027, UC-003/010 e ADRs aceitos. Implementação das capabilities não é HARD desta Task documental.')
  t=replace_section(t,'Current State','DECIDED / consolidação documental ainda não executada. PEND-TECH-008 resolveu a notificação e PEND-TECH-009 resolveu coordenação; esta Task não implementa runtime.')
  t=replace_section(t,'Concurrency / Idempotency Considerations','PEND-TECH-009 DECIDED: aplicar a ordem canônica; esta Task apenas referencia invariantes, sem implementar locks.')
 if 'PEND-TECH-008' in t or 'PEND-TECH-009' in t:
  t+='\n## Reconciliação owner — 2026-10-27\n\nPEND-TECH-008/009 DECIDED; formulações anteriores de pendência desses dois IDs são históricas. [Decisão canônica](../../../../decisions/owner-completion-lock-coordination-2026-10-27.md). Permanecem HARDs e demais PENDs/gates da Task, incluindo 004–007 quando aplicáveis; decisão não prova implementação.\n'
 if t!=path.read_text(encoding='utf-8-sig'): path.write_text(t,encoding='utf-8')
 status=prior[id]
 if id=='TASK-COMPLETION-001': status='READY'
 rows.append(dict(id=id,path=path.relative_to(ROOT).as_posix(),previous=prior[id],status=status,dependencies=section(t,'Dependencies'),blockers=section(t,'Blocking Conditions'),reconciliation=reasons.get(id,'Estado preservado: predecessores/gates próprios ainda aplicáveis; decisões 008/009 não concluem capabilities nem resolvem outros PENDs.')))
assert len(rows)==len(set(r['id'] for r in rows))==79
counts=Counter(r['status'] for r in rows)
assert counts=={'DONE':16,'READY':1,'READY WITH OPEN DEPENDENCIES':12,'BLOCKED':50},counts
write('support/evidence/management/decisions-008-009-backlog-2026-10-27.json',json.dumps(dict(date='2026-10-27',baseline='3a57985492298cc05cdd282e7530a4c2d91703db',uniqueIds=79,counts=dict(counts),tasks=rows),ensure_ascii=False,indent=2)+'\n')

p='docs/09-management/implementation/task-index.md';t=read(p)
t=t.replace('| READY | 0 |','| READY | 1 |').replace('| READY WITH OPEN DEPENDENCIES | 13 |','| READY WITH OPEN DEPENDENCIES | 12 |')
for id,reason in reasons.items():
 lines=t.splitlines()
 for i,line in enumerate(lines):
  if line.startswith('| ['+id+']'):
   cells=line.split('|');cells[7]=' '+reason+' '
   if id=='TASK-COMPLETION-001':cells[4]=' READY '
   lines[i]='|'.join(cells)
 t='\n'.join(lines)+'\n'
t+='\n## Reconciliação 008/009 — antes da Sprint 10\n\n[Owner decidiu em 2026-10-27](../decisions/owner-completion-lock-coordination-2026-10-27.md). 79 IDs reavaliados: 16 Done, 1 Ready (COMPLETION-001), 12 dependências abertas, 50 Blocked. [Snapshot individual](../../../support/evidence/management/decisions-008-009-backlog-2026-10-27.json). Nenhuma Sprint atribuída por esta etapa; nenhum runtime declarado concluído.\n'
write(p,t)
p='docs/09-management/implementation/epics/EPIC-COMPLETION/overview.md';t=read(p)
t=t.replace('`PEND-TECH-008`: bloqueia o checklist formal de Completion.','`PEND-TECH-008`: DECIDED; checklist documental em COMPLETION-001, implementação ainda não comprovada.').replace('`PEND-TECH-009`: bloqueia a ordem global de locks e detalhes concorrentes.','`PEND-TECH-009`: DECIDED; ordem global canônica, provas concorrentes nas Tasks de implementação.')
t=t.replace('| READY WITH OPEN DEPENDENCIES | DECISION: owner; INPUT: contracts dos Epics consumidores. | Tasks de persistência/conclusão bloqueadas até PEND-TECH-008. |','| READY | PEND-TECH-008/009 DECIDED; fontes aprovadas. | Sem blocker da consolidação documental; runtime permanece nas próximas Tasks. |')
write(p,t)
print(json.dumps(dict(uniqueIds=79,counts=dict(counts),ready=['TASK-COMPLETION-001']),ensure_ascii=False))
