"""Reconcile approved documentation only. No application or remote mutations."""
import json, re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[3]
BASE = '0ad69a89cb0126176e3db0254d51be7d4704db6c'
def read(p): return (ROOT / p).read_text(encoding='utf-8-sig')
def write(p, text):
    (ROOT / p).parent.mkdir(parents=True, exist_ok=True)
    (ROOT / p).write_text(text, encoding='utf-8')
def section(t, h):
    m = re.search(r'^## '+re.escape(h)+r'[^\n]*\n(.*?)(?=^## |\Z)', t, re.M|re.S|re.I)
    return m.group(1).strip() if m else ''
def replace(t,h,v):
    p=r'(^## '+re.escape(h)+r'[^\n]*\n).*?(?=^## |\Z)'
    t,n=re.subn(p,lambda m:m.group(1)+'\n'+v+'\n\n',t,count=1,flags=re.M|re.S)
    assert n==1,h
    return t

reviews={
'CANCELLATION-001':('A/B/G','Order Alignment 5/5 DONE; 008/009/010 DECIDED. Phase 6 §1, FR-002, BR-002–007/027, ADR-001 e contrato técnico derivado bastam aos quatro AC. Nenhuma transição material ausente no escopo; runtime/AC/DoD ainda não executados.'),
'CANCELLATION-002':('A/E','ORDER-ALIGNMENT-002 DONE e 009 DECIDED; HARD CANCELLATION-001 ainda não implementado. AC de exclusão mútua/rollback exige esse processo.'),
'CANCELLATION-003':('A/E/G','010 e matriz DONE; HARD CANCELLATION-002, REFUND-004, STOCK-COMPENSATION-002, NOTIFICATION-001 e primitives de mensageria ainda abertos. AC origem única exige contratos/consumidores reais.'),
'CANCELLATION-004':('A/E/G','COMPLETION-001 DONE, 008 DECIDED; HARD CANCELLATION-003, COMPLETION-002 e efeitos de negócio não implementados. AC estado causal e crash/restart não se prova com checklist.'),
'COMPLETION-002':('A/E','Checklist COMPLETION-001 DONE; AC causal/reconstruível exige contracts/outcomes das capabilities e mensageria ainda ausentes. Não requer selo final do produtor como entrada circular.'),
'COMPLETION-003':('A/E/F','009 DECIDED; HARD COMPLETION-002 e efeitos obrigatórios não implementados. Operação é gate no escopo de validação/release, sem exigir provider de notificação para selo.'),
'EXCHANGE-001':('C/E','RETURN-004/005 não implementados; PEND-TECH-007 mantém atores/resoluções. AC de Exchange autorizado exige Return elegível; gate jurídico apenas release.'),
'EXCHANGE-002':('A/E','009/010 DECIDED; EXCHANGE-001 e STOCK-COMPENSATION-001 não DONE. AC reserva concorrente e causa exige seus contratos/persistência.'),
'EXCHANGE-003':('E','EXCHANGE-002 e STOCK-COMPENSATION-004 não implementados; AC fulfillment único exige reserva e movimento reais.'),
'EXCHANGE-004':('E','EXCHANGE-003, NOTIFICATION-002 e MESSAGING-RELIABILITY-003/004 abertos; AC outcome/recovery não é apenas nome de evento.'),
'IDENTITY-HARDENING-002':('C/E','Threat model 001 DONE; limites/janelas, semântica de falha e deployment do limiter não autorizados. AC concorrência/deployment não pode ser validado com valores inventados.'),
'IDENTITY-HARDENING-003':('A/E/G','Threat model 001 DONE; integração com limiter 002 ausente e política de resposta anti-enumeração deve seguir a matriz. AC de integração não se satisfaz com races/constraints isoladas.'),
'IDENTITY-HARDENING-005':('E/G','Threshold final está fora do escopo/AC. Permanecem limiter e recovery sem implementação para AC cada operação tem outcome; instrumentar só registration/login seria parcial. Não converter SOFT em novo HARD; preservar dependência de cobertura integral.'),
'INFRASTRUCTURE-READINESS-001':('C/D','Escopo inclui decisão concreta de plataforma/ownership/acesso, ainda PEND-INFRA-001. AC admite explicitar pendências, mas não prova a resolução integral da Task; opções podem ser preparadas sem provisionar.'),
'INFRASTRUCTURE-READINESS-002':('C/D/E','Design 001, autorização/acesso cloud e prova de provisionamento ausentes; AC IaC + recursos isolados não se satisfaz com template/fake.'),
'INFRASTRUCTURE-READINESS-003':('C/E','001/002 e parâmetros de segurança do edge ausentes. AC client IP confiável/enforcement requer implantação escolhida e autorizada.'),
'INFRASTRUCTURE-READINESS-004':('D/E','Staging 002 e contas/secrets sandbox ausentes. AC connectivity/isolation requer ambiente real autorizado; Refund005 não é blocker genérico do checkout original.'),
'INFRASTRUCTURE-READINESS-005':('E','QG-004 DONE; 002–004 não implementadas. AC deploy/migrations/isolamento exige staging autorizado; E2E checkout é downstream, não HARD inverso.'),
'MESSAGING-RELIABILITY-003':('A/C/E','Matriz 001 DONE e 010 DECIDED; escopo inteiro inclui claim/lease/recovery de Refund sob PEND-TECH-006. AC falha permanente/recovery seguro exige essa semântica; primitives genéricas isoladas seriam parciais.'),
'MESSAGING-RELIABILITY-004':('C/D/E','001 DONE; 003 ausente, configuração/validação DLQ depende de ambiente e PEND-OPS-001. AC destino/recovery/runbook reais não se prova só documentalmente.'),
'MESSAGING-RELIABILITY-005':('E','002 e QG-004 DONE; 003/004 e publicações consumidoras ausentes. AC restart/obrigação/efeito requer implementação; fake só cobre parte da validação do escopo.'),
'NOTIFICATION-001':('A/C/D','010 e 008 definem boundary/durabilidade/falhas; e-mail é canal aprovado para recovery e Cancellation. PEND-TECH-003 ainda contém proteção do conteúdo secreto recuperável e contrato de entrega; matriz canônica reserva payload/policy com PEND-DATA-001. AC mínimo payload + segurança do contrato inteiro não está provado. Provider não é requisito para contrato pós-venda isolado; dividir recovery seria mudança de escopo, não executada.'),
'NOTIFICATION-002':('E','001, primitives 003 e source outcomes ainda abertos; AC dedup/recuperação exige handlers e contratos. Nenhuma confirmação externa passa a gate de Completion.'),
'NOTIFICATION-003':('C/D/E/G','INPUT contrato producer PASSWORD-RECOVERY-006, não seu DONE integral, conforme Phase 14. HARD NOTIFICATION-001 e INFRASTRUCTURE-READINESS-004; PEND-TECH-003 e provider validation permanecem. Fake não dispensa provider do escopo inteiro.'),
'NOTIFICATION-004':('C/E/F','Return002/003 e boundary001 ausentes; PEND007 define contexto/ator. AC campos aprovados/IDOR permanece; jurídico apenas release, não proibição genérica de desenvolvimento.'),
'NOTIFICATION-005':('E','002/003/004 e Messaging005 não implementados; QG004 DONE. AC todos os fluxos exige implementação e alvo autorizado.'),
'OPERATIONS-READINESS-001':('A/B/G','Phase 6 §8 e matriz 010 já aprovam sinais proporcionais e Owner / Technical Operator. Escopo/AC exigem inventário, owner ou gap, processo de seleção e redaction, preservando PEND-OPS-001; não exigem escolher thresholds ou implementar alertas. Integralmente executável como documentação.'),
'OPERATIONS-READINESS-002':('C/D/E','Inventário001 não DONE, infra002 e instrumentação ausentes; thresholds/rotas operacionais dependem de PEND-OPS-001. AC alerta exercitado requer ambiente.'),
'OPERATIONS-READINESS-003':('C/D/F','Scope inclui decisão de tecnologia/RPO/RTO/retenção. PEND-OPS-002/PEND-DATA-001 e infra concretos ausentes; registrar PENDING é permitido, mas não equivale a resolver objetivos do escopo. Backup recuperável já aprovado; números não.'),
'OPERATIONS-READINESS-004':('E','003, infra002/004 e reconciliação das capabilities ausentes. AC restauração e invariantes exige drill real autorizado; não executar neste run.'),
'OPERATIONS-READINESS-005':('D/E','Ops002, infra005, contatos/contratos não demonstrados; AC cenários staging exercitados não é tabletop/documentação isolada.'),
'PASSWORD-RECOVERY-001':('C','Phase 6 §9 aprova código seguro/neutro/uso único; PEND-TECH-001 parâmetros/concorrência e 002 sessões não decididos. AC pergunta + persistência da decisão exige owner; preparação não é DONE.'),
'PASSWORD-RECOVERY-002':('C/E','001 não DONE e PEND-TECH-001 aberto. AC lifecycle/concorrência depende de emissão/limites aprovados; nomes de tabelas não são blocker.'),
'PASSWORD-RECOVERY-003':('C/E','002 e limiter IH002 ausentes, parâmetros001 abertos. Provider não impede fake, mas AC reenvio/limiter integral requer predecessores.'),
'PASSWORD-RECOVERY-004':('C/E','001/002 e IH002 abertos. AC consumo concorrente/expiração/esgotamento exige política e implementação.'),
'PASSWORD-RECOVERY-005':('C/E','004 ausente e política de sessões002 aberta; AC sessões/falha parcial é decisão de segurança, não nome de enum. InvalidateAll existente não comprova aprovação pós-reset.'),
'PASSWORD-RECOVERY-006':('C/D/E','001 Notification e adapter003 não DONE; parâmetros de conteúdo, provider/config/sandbox003 pendentes. HARD003 mantido na direção de implementação Phase14; contrato do producer pode anteceder adapter sem runtime Done.'),
'PASSWORD-RECOVERY-007':('C/E','PEND-SEC-002 define poderes de suporte; público002–006 ainda não implementado. AC exige decisão autorizada, controle/procedimento e teste; não inferir bypass nem fechar SEC-IDENT-001.'),
'PAYMENT-CHECKOUT-002':('D/E','Checkout001 DONE; infra004/005 e sandbox autorizado ausentes. AC cartão/Pix/webhook/DLQ/ambiguidade exige execução externa de teste real, não fake; PEND-TECH-005 é Refund, não este fluxo.'),
'PAYMENT-CHECKOUT-003':('E/F','HARD checkout002 não DONE; OrderAlignment5/5 e checkout001 DONE. AC jornada real staging com ownership/retry não pode ser substituído por prova local; jurídico apenas release.'),
'REFUND-001':('D','AC perguntas oficiais respondidas ou unknown explícito; escopo valida produto/API/contexto real e perguntas sandbox autorizadas. Contrato de cobrança Orders API não prova refunds. Necessária investigação oficial específica, sem provider/conta escolhido por inferência; não pesquisado/concluído neste checkpoint.'),
'REFUND-002':('A/B/C/D','Obrigação/Attempts, commit de saldo, persist-first, ambiguidade conservadora, ausência de retry automático e locks já decididos. Nomes de enums deriváveis; PEND-004/006 não pode fechar inteiro: evidência de provider001 e política de retomada/claim/lease/liberação material ainda exigem análise/autoridade.'),
'REFUND-003':('C/E','002 aberto; AC constraints/idempotência/allocations exige contrato consolidado. Ausência de implementação não reabre invariantes já decididas; enum técnico isolado não basta ao DoD inteiro.'),
'REFUND-004':('A/E','003 e contratos causais ainda ausentes; 009 DECIDED. AC mesma causa/over-refund/IDOR exige ledger e validação autoritativa, não source runtime final circular.'),
'REFUND-005':('C/D/E','001/002/003 e Messaging003 não DONE; provider005 e claim006 abertos. AC chamada após intenção/claim/retry conservador exige contrato oficial e fake+sandbox do escopo.'),
'REFUND-006':('C/D/E','005, Messaging003/004, Ops002 ausentes; contrato oficial de consulta/webhooks e recuperação financeira ainda pendentes. Não reaproveitar contrato da cobrança sem prova.'),
'REFUND-007':('E','003/004 ausentes; impacto real legado deve ser inventariado. AC ledger-derived e compatibilidade exige modelo financeiro implementado.'),
'RETURN-001':('A/B/C','Phase6§3 já decide categorias, recebimento/inspeção, HOLD, NO_REFUND fundamentado, elegibilidade e selos. Nomes técnicos deriváveis; ainda faltam matriz fina de atores/autoridades e resoluções estruturadas com consequências financeiras/administrativas de PEND007. Sem autoridade suficiente para aceitar catálogo inteiro.'),
'RETURN-002':('A/C/E','Order001/004 DONE; Return001/PEND007 aberto. AC quantidades/transições/histórico requer máquina detalhada consolidada, não novo gate jurídico.'),
'RETURN-003':('A/E/F','Order004 DONE; Return002 ausente e PEND007 próprio. AC ownership/elegibilidade/duplicata requer modelo; jurídico só release.'),
'RETURN-004':('C/E','Return002 e decisão001 ausentes; PEND007 atores/resoluções materiais. AC cliente não administra/transição stale exige authority definida.'),
'RETURN-005':('A/E/G','Checklist001 DONE. HARD Return004, Refund004, Notification001; contrato Exchange001/Stock003 é input de interface, não DONE invertido, conforme Phase14. Runtime integrado e AC efeitos/causalidade continuam exigidos; nenhum consumidor dispensado.'),
'SECURITY-VALIDATION-002':('C/D/E','IH002/003/005, recovery003–006, edge/staging003/005 ausentes; QG004 DONE. AC multi-instance/bypass requer controles e alvo autorizado, não apenas threat model.'),
'SECURITY-VALIDATION-003':('E','IH004 e QG004 DONE; APIs/capabilities e infra005 ausentes. AC matriz de recursos/atores inteira e staging requer implementações; local Order isolado não fecha gate.'),
'SECURITY-VALIDATION-004':('E','Refund003–007, Cancellation002–004, Completion003 e staging ausentes; QG004 DONE. AC financeiros/replay/cross-user exige fluxo implementado.'),
'SECURITY-VALIDATION-005':('D/E','Refund001/006, Messaging003/005, infra004/005 abertos. AC contrato oficial/forge/replay exige evidência específica e ambiente autorizado.'),
'SECURITY-VALIDATION-006':('E','Capabilities, Messaging005, Completion003, Ops004 e staging ausentes. AC fault/restart/concurrency transversal não se prova com locks documentados.'),
'SECURITY-VALIDATION-007':('E/F','Suites002–006 e infra/ops não concluídas. AC cobertura/risco exige resultados; não aceitar risco nem fechar gates globalmente.'),
'STOCK-COMPENSATION-001':('A/B/G','ADR003/Phase6§1/3/4 e BR006/017/020–022 já definem tipos, causas e proteção da API genérica. 009 DECIDED. Escopo não executa inspeção/resolução de Return; quatro AC de mapping/causa/histórico/proteção são implementáveis integralmente sem decidir PEND007.'),
'STOCK-COMPENSATION-002':('A/E','Order001/002 DONE e 009/010 DECIDED; HARD Stock001 e Cancellation002 não DONE. AC reversal único/rollback exige os dois.'),
'STOCK-COMPENSATION-003':('A/C/E','Stock001 e Return004/005 ausentes; regra SELLABLE aprovada, mas consumer precisa autoridade de inspeção/resolução007 e contratos reais. AC causa autorizada não é simples enum.'),
'STOCK-COMPENSATION-004':('A/C/E','Stock001 e Exchange001/002 ausentes. 009 DECIDED; reserva/expiração/liberação precisa semântica aprovada no contexto de Exchange, sem expirar obrigação por inferência. AC failure releases per approved semantics preservado.'),
}
ready={'CANCELLATION-001','STOCK-COMPENSATION-001','OPERATIONS-READINESS-001'}
newdeps={
'CANCELLATION-001':'HARD SATISFIED: ORDER-ALIGNMENT-001–005 DONE. PEND-TECH-008/009/010 DECIDED. Contrato técnico derivado em docs/03-architecture/cancellation-contract.md; consumidores de runtime não são HARD desta Task.',
'STOCK-COMPENSATION-001':'INPUT APROVADO: ADR-003, Phase 6 §1/3/4 e BR-006/017/020–022. PEND-TECH-009 DECIDED. PEND-TECH-007 pertence aos consumidores de inspeção/resolução, não aos tipos/referências/proteção da API genérica desta Task.',
'OPERATIONS-READINESS-001':'INPUT: Phase 6 §8, matriz canônica de publicações e threat models/capability specifications. Owner funcional aprovado: Owner / Technical Operator. PEND-OPS-001 permanece para valores/configuração final nas Tasks posteriores, não como HARD deste inventário/processo.',
'NOTIFICATION-003':'HARD: NOTIFICATION-001 e INFRASTRUCTURE-READINESS-004; DECISION: PEND-TECH-003. INPUT de contrato: PASSWORD-RECOVERY-006, sem exigir seu DONE integral; adapter precede integração do producer, conforme mapeamento acíclico da Phase 14.',
'RETURN-005':'HARD: RETURN-004, REFUND-004, NOTIFICATION-001; COMPLETION-001 DONE; ARCH: MESSAGING-RELIABILITY. INPUTS de contrato: STOCK-COMPENSATION-003 e EXCHANGE-001, sem HARD inverso de DONE; consumidores/validação integrada continuam no escopo, conforme Phase 14.',
}
changed_ids=ready|set(newdeps)|{'CANCELLATION-003','CANCELLATION-004','EXCHANGE-002','IDENTITY-HARDENING-003','IDENTITY-HARDENING-005'}
prior=json.loads(read('support/evidence/management/sprint-10-backlog.json'))
prior={t['id']:t for t in prior['tasks']}
remote=json.loads(read('support/evidence/management/pending-backlog-remote.json'))
mapping={t['id']:t for t in remote['tasks']}
rows=[]
for p in sorted((ROOT/'docs/09-management/implementation/epics').glob('*/tasks/TASK-*.md')):
    t=p.read_text(encoding='utf-8-sig');id=re.search(r'^# (TASK-[A-Z0-9-]+)',t).group(1);key=id[5:]
    before=prior[id]['status'];status='READY' if key in ready else before
    cat,reason=reviews.get(key,('A','DONE preservado: AC/DoD e evidência de execução já registrados na Task e revisão da Sprint correspondente. Nenhuma nova execução/revalidação de runtime neste run; gates globais não fechados.'))
    assert before=='DONE' or key in reviews,id
    if key in changed_ids:
        if key in ready: t=replace(t,'Status','READY')
        if key in newdeps: t=replace(t,'Dependencies',newdeps[key])
        t=replace(t,'Blocking Conditions',reason)
        if key=='CANCELLATION-001':
            t=replace(t,'Concurrency / Idempotency Considerations','PEND-TECH-009 DECIDED: Order primeiro, somente locks necessários, IDs ordenados, revalidação após lock. Identidade causal e constraints únicas; confirmação atômica em CANCELLATION-002.')
            t=replace(t,'API Impact','REQUIRED: solicitação/consulta autenticadas e ownership conforme contrato Order. Documentar rotas/DTOs/erros na implementação; distinguir intenção registrada de decisão local e Completion conforme contrato técnico derivado, sem novas permissões.')
        if key=='STOCK-COMPENSATION-001':
            t=replace(t,'Concurrency / Idempotency Considerations','Chave/constraint causal única; PEND-TECH-009 DECIDED rege a ordem de locks necessários. Consumidores validam a resolução autorizada sem permitir criação arbitrária pela API genérica.')
        t+='\n## Reavaliação do backlog — 2026-10-27\n\nClassificação '+cat+'. '+reason+' [Checkpoint e evidência](../../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Escopo, AC e DoD preservados; nenhuma Sprint atribuída e nenhuma implementação realizada.\n'
        if key=='CANCELLATION-001':t+='\n[Contrato técnico derivado](../../../../../03-architecture/cancellation-contract.md).\n'
        p.write_text(t,encoding='utf-8')
    rows.append(dict(id=id,issue=mapping[id]['issue'],path=p.relative_to(ROOT).as_posix(),previous=before,status=status,classification=cat,review=reason,changed=key in changed_ids,scope=section(t,'Scope'),outOfScope=section(t,'Out of Scope'),dependencies=section(t,'Dependencies'),blockers=section(t,'Blocking Conditions'),acceptanceCriteria=section(t,'Acceptance Criteria'),definitionOfDone=section(t,'Definition of Done'),evidence=section(t,'Evidence'),nativeHardIssues=mapping[id]['dependencies']))
assert len(rows)==len({r['id'] for r in rows})==79
counts=dict(Counter(t['status'] for t in rows))
assert counts=={'READY':3,'BLOCKED':50,'DONE':17,'READY WITH OPEN DEPENDENCIES':9},counts
write('support/evidence/management/pending-backlog-2026-10-27.json',json.dumps(dict(baseline=BASE,date='2026-10-27',counts=counts,uniqueIds=79,tasks=rows),ensure_ascii=False,indent=2)+'\n')
index='docs/09-management/implementation/task-index.md';t=read(index)
for s,n in counts.items():t=re.sub(r'^\| '+re.escape(s)+r' \| \d+ \|$',f'| {s} | {n} |',t,flags=re.M)
byid={r['id']:r for r in rows}
lines=t.splitlines()
for i,line in enumerate(lines):
    m=re.match(r'^\| \[(TASK-[A-Z0-9-]+)\]',line)
    if m and byid[m.group(1)]['changed']:
        r=byid[m.group(1)];c=line.split('|');c[4]=' '+r['status']+' ';c[6]=' '+r['dependencies']+' ';c[7]=' '+r['review']+' ';lines[i]='|'.join(c)
t='\n'.join(lines)+'\n'
t+='\n## Reconciliação de pendências — 2026-10-27, após Sprint 10\n\n79 Tasks revistas por escopo, AC/DoD, predecessores e gates: **17 Done / 3 Ready / 9 Ready with open dependencies / 50 Blocked**. Ready: CANCELLATION-001, STOCK-COMPENSATION-001 e OPERATIONS-READINESS-001. [Checkpoint](../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md); [snapshot individual](../../../support/evidence/management/pending-backlog-2026-10-27.json). Classificação anterior de Cancellation001 substituída por derivação técnica de comportamento aprovado. Três referências circulares de contrato alinhadas ao mapeamento da Phase 14; nenhum HARD nativo retirado. Sem nova Task/Issue/Sprint/implementação ou fechamento de gates.\n'
write(index,t)
for key in ready:
    p=next((ROOT/'docs/09-management/implementation/epics').glob(f'*/tasks/TASK-{key}-*.md'))
    overview=p.parent.parent/'overview.md';t=overview.read_text(encoding='utf-8-sig')
    t+='\n## Reconciliação administrativa — 2026-10-27\n\nTASK-'+key+' READY conforme [checkpoint](../../../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md). Linhas históricas em sentido contrário são substituídas apenas para essa Task; não altera critérios do Epic, scope/AC/DoD ou release gates. Nenhuma implementação ou nova Sprint nesta execução.\n'
    overview.write_text(t,encoding='utf-8')
pending='docs/09-management/pending-decisions.md'
t=read(pending)+'\n## Revisão de classificação — 2026-10-27\n\n[Checkpoint de reconciliação](../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md): 008/009/010 já DECIDED (A); ausência de runtime é E. Cancelamento básico e movimentos causais de estoque são B/G dentro de decisões aprovadas, sem fechar PEND-TECH-004–007. PEND-OPS-001 não bloqueia inventário/processo de thresholds (OPERATIONS-READINESS-001), cujo AC preserva o próprio PEND. Valores/configuração permanecem C/D. E-mail de recovery e Cancellation já é canal aprovado; provider/proteção do conteúdo de recovery em 003 conservam escopo C/D. Gate jurídico permanece F. Nenhuma nova decisão material recebida neste run; detalhes de sessões002 continuam exigindo owner.\n'
write(pending,t)
owner='docs/09-management/decisions/owner-completion-lock-coordination-2026-10-27.md'
write(owner,read(owner)+'\n## Correção administrativa posterior — 2026-10-27\n\nA classificação anterior de Cancellation-001 no parágrafo de reconciliação acima é histórica e foi reavaliada por autorização explícita do owner no prompt “Pending Decisions Resolution & Backlog Unlock”. [Contrato derivado](../../03-architecture/cancellation-contract.md) e [checkpoint](../../../support/assessments/audit/pending-backlog-checkpoint-2026-10-27.md): Phase 6/FR/BR/ADRs já aprovam as transições de negócio necessárias a 001; representação de progresso é detalhe técnico, não pendência de aprovação de enums. 001 passa a READY, permanece NOT IMPLEMENTED. Nenhuma cláusula das decisões 008/009/010 foi alterada e nenhum novo comportamento de negócio foi aprovado.\n')
print(json.dumps(dict(counts=counts,changedTasks=[r['id'] for r in rows if r['changed']]),ensure_ascii=False))
