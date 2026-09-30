# Autonomous Loop Paused — Completion checkpoint

## Current Sprint / Phase / Status

Sprint 9 / Phase 17; preparação PROPOSED, não decisão oficial. PEND-TECH-008/009 PENDING. Nenhuma Task plenamente Ready, nenhuma Sprint 10 atribuída. Preparação no escopo existente COMPLETION-001, sem nova Task/Issue. Jurídico não bloqueia engenharia.

## Evidence / Why Owner Decision Is Required

[FR-013](../../../docs/02-requirements/functional-requirements.md), BR-027 e UC-010 exigem selo único/imutável, proibido com obrigação pendente/ambígua. UC-010 inclui notificações obrigatórias; BR-007 proíbe desfazer negócio/finanças/estoque válidos por falha de notificação. [ADR-001](../../../docs/03-architecture/adr/ADR-001-simplified-order-and-post-sale-model.md) determina trabalho durável após commit local. A [matriz](../../../docs/03-architecture/event-publication-decisions.md) separa reação/intenção interna Registry de envio externo outbox. Nenhuma dessas fontes decide se a obrigação de notificar está satisfeita na intenção durável ou na confirmação do provedor. Escolher muda o momento de conclusão apresentado ao cliente/loja e a dependência operacional externa.

[COMPLETION-001](../../../docs/09-management/implementation/epics/EPIC-COMPLETION/tasks/TASK-COMPLETION-001-resolve-completion-checklists.md) exige aprovação do owner. Cancellation-001 recebeu EPIC-ORDER-ALIGNMENT DONE, mas contrato de estados/coordenação permanece aberto em PEND-TECH-008/009. AC proíbe inventar estados finais. Return-001 exige PEND-TECH-007; Refund exige evidência provider e PEND-TECH-004–006. Não promover por proximidade temática.

## Checklist preparado — PROPOSED

Cancellation: decisão cancel×ship válida/atômica, resultado final do Refund aplicável sem ambiguidade financeira, compensação de estoque causal única e notificação obrigatória segundo decisão abaixo. Return: recebimento/inspeção/resolução aplicáveis, resultado final de Refund ou Exchange quando exigido, reintegração apenas de mercadoria fisicamente recebida e vendável, reconciliação obrigatória sem pendência e notificação obrigatória. Cada predicado aponta para autoridade/identidade persistidas. Selo único/imutável/auditado; estado Return/selo atômicos; correções posteriores compensatórias. Enums, resoluções e ordem global de locks não são escolhidos aqui; PEND-TECH-004/006/007/009 permanecem.

## Options

| Aspecto | A — Intenção durável | B — Confirmação do provedor |
| --- | --- | --- |
| Descrição / impacto | Obrigação satisfeita quando Notification registra intenção persistente para envio; demais efeitos obrigatórios concluídos. Envio externo segue separado/rastreável. | Obrigação satisfeita só após aceitação confirmada pelo provedor; demais efeitos concluídos. Não é prova de leitura pelo consumidor. |
| Benefícios | Conclusão independente da disponibilidade momentânea externa; fronteiras claras. | Selo comprova aceitação pelo provedor, evitando concluir com envio ainda não iniciado. |
| Riscos | Processo concluído com envio pendente; exige observabilidade/retry/apresentação corretos. | Timeout/indisponibilidade deixa processo aberto apesar de finanças/estoque válidos; exige reconciliação da ambiguidade. |
| Dados | Identidade/estado causal da intenção referenciado pelo selo; estado externo separado, histórico preservado. | Resultado do provedor como predicado adicional; conservar tentativas/ambiguidade. |
| Segurança | Idempotência, autorização, ausência de PII desnecessária; não ignora efeitos financeiros/estoque. | Mesmos controles, mais autenticidade/validação da confirmação externa; nunca confiar no frontend. |
| Compatibilidade | BR-007 preservada: envio falho não reverte negócio; distinguir conclusão interna da entrega da mensagem. | BR-007 preservada: falha impede selo, não reverte efeitos; depende do contrato do provider ainda pendente. |
| Esforço futuro | Retry/observabilidade/reconciliação nas Tasks Notification/Operations existentes. | Esses mecanismos mais confirmação externa, estados intermediários/timeout e recuperação antes do selo. |
| Reversibilidade | Versionar regra para novos processos; não reescrever selos existentes. | Idem; preservar significado/evidência histórica dos selos. |

## Recommended Technical Option

A, PROPOSED: separar obrigação interna durável do transporte externo reduz acoplamento sem desfazer negócio válido. Exige intenção realmente persistida, consumer idempotente e envio pendente observável/reconciliável; evento em memória não basta. Não fecha PEND-TECH-008 nem aprova estados/locks.

## Exact Owner Decision Needed

Para notificações obrigatórias de Completion, escolha **A (intenção durável registrada para envio)** ou **B (aceitação confirmada pelo provedor externo)**. Após resposta, consolidar checklist completo pelas autoridades aprovadas; PEND-TECH-009/demais decisões permanecem checkpoints próprios.

## Complete Ready Frontier Review

79 IDs únicos relidos no [snapshot](../../evidence/management/sprint-09-backlog.json): 16 Done, 0 Ready, 13 com dependências abertas, 50 Blocked. As treze fronteiras:

| Task | Blocker não jurídico remanescente |
| --- | --- |
| CANCELLATION-001 | Contrato/Completion/locks PEND-TECH-008/009; Order agora DONE |
| COMPLETION-001 | Owner/checklist PEND-TECH-008 |
| IDENTITY-HARDENING-003 | Limiter Task002 BLOCKED por parâmetros/semântica ainda não autorizados |
| IDENTITY-HARDENING-005 | Thresholds PEND-OPS-001; instrumentação parcial não satisfaz DoD |
| INFRASTRUCTURE-READINESS-001 | PEND-INFRA-001/acesso-provisionamento externo |
| NOTIFICATION-001 | PEND-TECH-003 provider/canal/política; matriz já decidida |
| OPERATIONS-READINESS-001 | Owner operacional/thresholds PEND-OPS-001 |
| OPERATIONS-READINESS-003 | Backup/RPO/RTO/retention PEND-OPS-002/DATA-001 |
| PASSWORD-RECOVERY-001 | Parâmetros/emissão concorrente PEND-TECH-001/002 |
| REFUND-001 | Produto/API/conta PEND-TECH-005; pesquisa possível não é contrato concluído |
| REFUND-002 | REFUND-001/estados/claim/reconciliação PEND-TECH-004/006 |
| RETURN-001 | Máquina/atores/inspeção/resoluções PEND-TECH-007 |
| STOCK-COMPENSATION-001 | Autorização RETURN/locks PEND-TECH-007/009 |

50 Blocked mantêm demais HARDs/gates próprios do snapshot. Order satisfaz apenas sua entrada, não substitui capabilities pós-venda, limites operacionais ou ambiente. RELEASE NOT READY; Phase 18 não executada.
