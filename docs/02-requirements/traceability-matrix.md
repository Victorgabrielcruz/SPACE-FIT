# Matriz de rastreabilidade

## Leitura

Esta matriz conecta a baseline esperada às decisões e às evidências atuais. Um endpoint ou teste existente não promove a implementação atual a requisito; `NOT DEFINED` significa que a baseline ainda não aprovou contrato técnico suficiente.

## Requisitos funcionais

| Requisito | UC | BR / decisão / ADR | Componente esperado | API / dados | Testes e evidências | Estado |
|---|---|---|---|---|---|---|
| FR-001 | UC-001 | BR-001/003/032; ADR-001 | Order; cliente/ator autorizado | lifecycle e comandos autorizados SHIPPED/DELIVERED, timestamps próprios e consumers canônicos; PAID adapter legado | [Sprint 9](../../support/evidence/testing/task-order-alignment-005-2026-09-30.md), cadeia PostgreSQL/Registry + regressão 633 backend e 17 frontend | IMPLEMENTED IN ENGINEERING; release gates preservados |
| FR-002 | UC-003 | BR-002–007/027; ADR-001/002/004/007 | Cancellation, Order, Payment, Catalog, Notification | API NOT DEFINED; `CancellationProcess` e Completion ausentes | REQUIRED por NFR-013/SEC-WO-001; testes ausentes | NOT IMPLEMENTED / RELEASE BLOCKED; CONF-002/005/006 |
| FR-003 | UC-002 | BR-024; ADR-005; PEND-LEGAL-001/002 | Checkout, Order, Payment, Customer | novos Orders/Payments excluem entrega externa; histórico preservado; aceite versionado imutável e own GET | [Sprint 8](../../support/evidence/testing/task-order-alignment-004-2026-09-30.md) e [Sprint 9](../../support/evidence/testing/task-order-alignment-005-2026-09-30.md) | IMPLEMENTED IN ENGINEERING; conteúdo provisório homologação; jurídico definitivo release gate |
| FR-004 | UC-004 | BR-004/005/013–015/019; ADR-001/003; PEND-TECH-007 | Return, Order, Customer | Fundação persistente Sprint 16. API cliente segue Return003. | Modelo, constraints e concorrência da fundação validados. | PARTIAL; solicitação pública pendente; CONF-007 |
| FR-005 | UC-005 | BR-013/016–019; ADR-003; PEND-TECH-007 | Return, Catalog | [Operação administrativa local](../03-architecture/return-administration-contract.md) Sprint 17. Fatos separados de recebimento, inspeção, resolução e chegada. | API/autoridade, PostgreSQL, stale/replay, concorrência, rollback e efeito externo zero. [Evidência](../../support/evidence/testing/sprint-17-return-administration.md). | PARTIAL; efeitos integrados pendentes; CONF-006/007 |
| FR-006 | UC-006 | BR-020–022; ADR-003; PEND-TECH-007 | Return, Exchange, Catalog | API NOT DEFINED; ExchangeProcess/reserva causal ausentes | REQUIRED; ausentes | NOT IMPLEMENTED; CONF-006/007 |
| FR-007 | UC-007 | BR-008–012; ADR-002/007; PEND-TECH-004–006 | Payment, provider adapter | API NOT DEFINED; Refund/Attempt ledger ausente | REQUIRED por SEC-WO-001; cobrança atual não prova Refund | NOT IMPLEMENTED / RELEASE BLOCKED; CONF-004/005 |
| FR-008 | UC-007 | BR-016/023/026; ADR-002/003 | Return, Payment | API NOT DEFINED; Allocation ausente | REQUIRED; ausentes | NOT IMPLEMENTED; CONF-005/007 |
| FR-009 | UC-008 | BR-007; ADR-004; PEND-TECH-003/010 | Notification, Messaging | API de negócio NOT DEFINED; resultado durável de notificação não comprovado | REQUIRED; testes atuais de Messaging não cobrem novos fluxos | NOT IMPLEMENTED |
| FR-010 | UC-008 | NFR-005; PEND-TECH-007 | Return, Customer, Identity | API/projeção autorizada NOT DEFINED | REQUIRED: ownership/minimização; ausentes | NOT IMPLEMENTED |
| FR-011 | UC-009 | BR-029–031; ADR-006; PEND-TECH-001–003 | Identity, Notification | endpoints e processo de recuperação ausentes | REQUIRED por SEC-IDENT-001; ausentes | NOT IMPLEMENTED; CONF-008–010 |
| FR-012 | UC-007 | BR-025; ADR-002 | Payment, projeções cliente/admin | APIs atuais expõem cobrança; resumo derivado de Refund ausente | REQUIRED; ausentes | NOT IMPLEMENTED; CONF-004/005 |
| FR-013 | UC-003/010 | BR-027; ADR-001–004/007; PEND-TECH-008/009 | Cancellation, Return | Completion e endpoints ausentes | REQUIRED por SEC-WO-001; ausentes | NOT IMPLEMENTED / RELEASE BLOCKED |

## Requisitos não funcionais

| Requisito | Aplicação | Evidência atual | Verificação necessária | Estado |
|---|---|---|---|---|
| NFR-001 — idempotência | UC-003/006/007/008/010; ADR-002/004 | há idempotência/replay em partes de cobrança, estoque e messaging | testes dos novos processos, mensagens, webhook, retry e restart | PARTIAL / REQUIRED |
| NFR-002 — concorrência | UC-003–007/010; ADR-002/003 | locks existem em domínios atuais; ordem global pendente | races reais e constraints dos novos agregados | PARTIAL; PEND-TECH-009 |
| NFR-003 — trabalho durável | UC-003/007/008; ADR-004 | outbox/messaging e recovery de cobrança existem parcialmente | matriz de mecanismo por publicação, crash/restart e DLQ | PARTIAL; CONF-011/PEND-TECH-010 |
| NFR-004 — auditoria | todos os fluxos críticos | Identity/Catalog/Storefront têm trilhas em partes | ator, antes/depois, motivos e sanitização nos novos processos | PARTIAL / REQUIRED |
| NFR-005 — autorização | UC-003–009 | sessão, filter chain deny-by-default e testes de alguns endpoints | IDOR/BOLA, ownership, mass assignment e minimização nos novos fluxos | PARTIAL / RELEASE GATES |
| NFR-006 — segurança financeira | UC-003/007/010; ADR-002/007 | cobrança atual possui recovery/reconciliação parcial | matriz SEC-WO-001, Refund concorrente e RISK-FIN-006 | OPEN / RELEASE BLOCKER |
| NFR-007 — observabilidade | ADR-004/007 | métricas Storefront e alarme da Payment DLQ; [monitoramento](../08-operations/monitoring.md) | sinais/alertas dos novos processos e validação operacional | PARTIAL; PEND-OPS-001 |
| NFR-008 — privacidade/retenção | todos; ADR-007 | princípios documentados; períodos/classes não fechados | validação jurídica/fiscal/contábil e política por classe | PENDING; PEND-DATA-001 |
| NFR-009 — backup/restore | ADR-007 | desenho em [backup/restore](../08-operations/backup-restore.md); provisionamento/teste não comprovados | restore isolado, reconciliação e evidência | DESIGNED / PENDING; PEND-OPS-002/CONF-012 |
| NFR-010 — staging | ADR-007 | nenhum ambiente canônico comprovado | provisionamento isolado e exercício completo | PENDING; PEND-INFRA-001 |
| NFR-011 — gate jurídico | UC-002/004 | gate registrado | validação externa antes de compras reais | PENDING / RELEASE GATE; PEND-LEGAL-001/002 |
| NFR-012 — password recovery | UC-009; ADR-006 | capacidade de revogar sessões existe; fluxo ausente | threat model e testes SEC-IDENT-001 | NOT IMPLEMENTED; PEND-TECH-001–003 |
| NFR-013 — testes/evidências | SEC-WO-001/SEC-IDENT-001 | [estratégia](../06-quality/testing-strategy.md) e [matriz](../06-quality/security-evidence-matrix.md); evidência histórica de cobrança | executar e preservar resultados aplicáveis a cada invariante | OPEN / RELEASE BLOCKERS |

## Fontes complementares

- [estado dos módulos](../03-architecture/module-status.md);
- [API HTTP atual](../04-api/api.md);
- [riscos](../09-management/risks.md);
- [dívida técnica](../09-management/technical-debt.md);
- [conflitos](../09-management/conflicts.md);
- [decisões pendentes](../09-management/pending-decisions.md).

## Rastreabilidade de Completion — Sprint 10

FR-013 / BR-027 / UC-003/010 → [checklist canônico](../03-architecture/completion-checklists.md) → TASK-COMPLETION-001 / #104 / Sprint 10. Revisão documental concluída; runtime NOT IMPLEMENTED nas Tasks COMPLETION-002/003 e capabilities. PEND-TECH-008/009 DECIDED não fecha outros PENDs ou gates.
