# Phase 12 — Implementation Epic Roadmap

## Purpose

Este roadmap transforma a baseline encerrada na Phase 11 em workstreams de implementação. Ele define fronteiras, dependências, gates e a entrada usada pela Phase 13. A decomposição concluída está no [`task-index.md`](task-index.md) e nas especificações locais sob [`epics/`](epics/).

**Reentrada focal de 2026-09-25:** a Phase 18 e a decisão do owner sobre checkout Mercado Pago real acrescentaram `EPIC-PAYMENT-CHECKOUT`, sem alterar os Epics válidos de Refund, Order, Infraestrutura, Operações, Qualidade ou Segurança. O inventário atual tem **16 Epics**. Nenhuma Sprint foi planejada ou alterada nesta reentrada.

A direção das setas no grafo é **capacidade habilitadora → capacidade dependente**. Dependência de implementação, dependência de release e dependência externa permanecem distintas.

## Epic Inventory

| Epic | Capability | Current State | Priority | Hard Dependencies | Open PENDs | Security Gate | Release Impact |
|---|---|---|---|---|---|---|---|
| [EPIC-QUALITY-GATE](epics/EPIC-QUALITY-GATE/overview.md) | Saúde da suíte backend e evidência de qualidade | COMPLETED no escopo do Epic: QG-001–005 DONE; gate backend integral 595/0/0/0 na Sprint 3 | CRITICAL | — | — | Suporta NFR-013 e evidência dos SEC-WOs; não os conclui | Development e quality/release gate |
| [EPIC-IDENTITY-HARDENING](epics/EPIC-IDENTITY-HARDENING/overview.md) | Proteção dos endpoints públicos, sessões e autorização | PARTIALLY IMPLEMENTED / BLOCKED FOR PUBLIC EXPOSURE | CRITICAL | Infraestrutura para o controle de edge, no release | PEND-OPS-001; PEND-INFRA-001 como dependências de validação/deploy | Identity public exposure gate | Security e produção |
| [EPIC-PASSWORD-RECOVERY](epics/EPIC-PASSWORD-RECOVERY/overview.md) | Recuperação de senha por código de e-mail | NOT IMPLEMENTED | HIGH | Identity Hardening; Notification para entrega completa | PEND-TECH-001–003 | SEC-IDENT-001 | Recovery e Identity exposure |
| [EPIC-ORDER-ALIGNMENT](epics/EPIC-ORDER-ALIGNMENT/overview.md) | Fulfillment canônico e entrega externa | DONE IN ENGINEERING — Tasks 001–005, Sprint 9; release gates preservados | CRITICAL | — | PEND-LEGAL-001/002 são release dependencies | Ownership e autoridade server-side | Order/checkout e legal gate |
| [EPIC-PAYMENT-CHECKOUT](epics/EPIC-PAYMENT-CHECKOUT/overview.md) | Cobrança original do checkout de Order via Mercado Pago real | PARTIALLY IMPLEMENTED / RELEASE BLOCKED | CRITICAL | Infra 004/005 para staging; Quality Gate e Operations para release | PEND-INFRA-001 bloqueia staging; PEND-OPS-001/002 e legais são gates de release; PEND-TECH-005 não é predecessor de checkout | Seleção segura, idempotência, webhook e evidência de cobrança original | Checkout real do MVP / integração externa |
| [EPIC-MESSAGING-RELIABILITY](epics/EPIC-MESSAGING-RELIABILITY/overview.md) | Fronteiras Modulith/outbox e entrega durável | PARTIALLY IMPLEMENTED / CONFLICTING | CRITICAL | Quality Gate como dependency de evidência | PEND-OPS-001; PEND-TECH-010 DECIDED, Tasks 001/002 DONE; 003–005 pendentes | Segurança de efeitos assíncronos | Financial, notification e production gates |
| [EPIC-NOTIFICATION](epics/EPIC-NOTIFICATION/overview.md) | Notificações duráveis e contato operacional | NOT IMPLEMENTED para novos fluxos | HIGH | Messaging Reliability | PEND-TECH-003; PEND-OPS-001 | PII, abuso e entrega confiável | Recovery e pós-venda |
| [EPIC-STOCK-COMPENSATION](epics/EPIC-STOCK-COMPENSATION/overview.md) | Movimentos causais de compensação e reintegração | PARTIALLY IMPLEMENTED / CONFLICTING | CRITICAL | Order/Return semantics conforme o fluxo | PEND-TECH-007/009 | SEC-WO-001 | Financial/inventory gate |
| [EPIC-REFUND](epics/EPIC-REFUND/overview.md) | Ledger, execução e reconciliação de Refund | NOT IMPLEMENTED / RELEASE BLOCKER | CRITICAL | Messaging Reliability; provider externo para integração real | PEND-TECH-004–006/009; PEND-SEC-001 | SEC-WO-001 | Financial flow release gate |
| [EPIC-CANCELLATION](epics/EPIC-CANCELLATION/overview.md) | Cancellation pré-envio durável | NOT IMPLEMENTED | CRITICAL | Order Alignment; Refund; Stock Compensation; Messaging Reliability | PEND-TECH-004–006/008–009; PEND-SEC-001 | SEC-WO-001 | Cancellation/financial gate |
| [EPIC-RETURN](epics/EPIC-RETURN/overview.md) | Solicitação, inspeção e resolução de Return | NOT IMPLEMENTED | CRITICAL | Order Alignment; Refund; Stock Compensation; Messaging Reliability | PEND-TECH-004–009; PEND-LEGAL-001 | SEC-WO-001 quando produz Refund | Return/financial/legal gates |
| [EPIC-EXCHANGE](epics/EPIC-EXCHANGE/overview.md) | Exchange equivalente e fulfillment único | NOT IMPLEMENTED | HIGH | Return; Stock Compensation; Messaging Reliability | PEND-TECH-007/009; PEND-LEGAL-001 | Authorization/idempotency validation | Exchange/legal gate |
| [EPIC-COMPLETION](epics/EPIC-COMPLETION/overview.md) | Selos únicos e imutáveis de conclusão | NOT IMPLEMENTED / RELEASE BLOCKER | CRITICAL | Cancellation e Return; resultados estáveis de Refund/Stock/Notification | PEND-TECH-008/009 | SEC-WO-001 | Post-sale financial gate |
| [EPIC-SECURITY-VALIDATION](epics/EPIC-SECURITY-VALIDATION/overview.md) | Validação transversal e evidências de segurança | DESIGNED / EVIDENCE INCOMPLETE | CRITICAL | Controles implementados nos Epics afetados; ambiente autorizado | PEND-SEC-001 e PENDs dos fluxos avaliados | SEC-WO-001; SEC-IDENT-001 | Security, financial e Identity gates |
| [EPIC-INFRASTRUCTURE-READINESS](epics/EPIC-INFRASTRUCTURE-READINESS/overview.md) | Staging, edge e infraestrutura de produção | DESIGNED / PARTIALLY VERSIONED / NOT PROVISIONED | CRITICAL | Decisão de staging | PEND-INFRA-001; PEND-OPS-002 | Edge/IP rate limit e deployment security | Staging e production gates |
| [EPIC-OPERATIONS-READINESS](epics/EPIC-OPERATIONS-READINESS/overview.md) | Observabilidade, backup/restore e resposta operacional | DESIGNED / PARTIALLY IMPLEMENTED / NOT VALIDATED | CRITICAL | Infrastructure Readiness para exercícios implantados | PEND-OPS-001/002; PEND-DATA-001 | Abuse monitoring, recovery e redaction | Production gate |

## Dependency Graph

```mermaid
flowchart TD
    Q[EPIC-QUALITY-GATE]
    I[EPIC-IDENTITY-HARDENING]
    P[EPIC-PASSWORD-RECOVERY]
    O[EPIC-ORDER-ALIGNMENT]
    PC[EPIC-PAYMENT-CHECKOUT]
    M[EPIC-MESSAGING-RELIABILITY]
    N[EPIC-NOTIFICATION]
    S[EPIC-STOCK-COMPENSATION]
    F[EPIC-REFUND]
    C[EPIC-CANCELLATION]
    R[EPIC-RETURN]
    E[EPIC-EXCHANGE]
    K[EPIC-COMPLETION]
    V[EPIC-SECURITY-VALIDATION]
    X[EPIC-INFRASTRUCTURE-READINESS]
    A[EPIC-OPERATIONS-READINESS]

    X -->|edge/release| I
    I -->|security foundation| P
    M -->|durable delivery| N
    N -->|email delivery| P

    O -->|Order states| C
    O -->|deliveredAt/ownership| R
    M -->|durable effects| F
    M -->|durable effects| C
    M -->|durable effects| R
    F -->|refund obligation| C
    F -->|refund resolution| R
    S -->|stock reversal| C
    S -->|reinstatement| R
    R -->|received/inspected item| E
    S -->|reservation/fulfillment| E

    C -->|process state| K
    R -->|process state| K
    F -->|financial result| K
    S -->|inventory result| K
    N -->|required outcome| K

    X -->|deployed environment| A
    X -->|staging/config para checkout| PC
    PC -.->|resultado de pagamento aprovado| O
    PC -->|controles a validar| V
    A -->|operational evidence| V
    I -->|controls to validate| V
    P -->|controls to validate| V
    C -->|controls to validate| V
    R -->|controls to validate| V
    E -->|controls to validate| V
    F -->|controls to validate| V
    K -->|controls to validate| V

    Q -.->|reliable feedback| I
    Q -.->|reliable feedback| O
    Q -.->|reliable feedback| M
    Q -.->|release evidence| V
    Q -.->|feedback e release gate| PC
```

## Dependency Explanation

- **Identity Hardening → Password Recovery — SECURITY DEPENDENCY:** recovery reutiliza sessão, autorização e a proteção por identidade; não pode introduzir endpoints públicos sem a estratégia em camadas.
- **Infrastructure Readiness → Identity Hardening — RELEASE DEPENDENCY:** o limiter de aplicação pertence ao contexto de Identity; o limiter por IP exige edge/proxy configurado e comprovadamente provisionado.
- **Messaging Reliability → Notification/Refund/Cancellation/Return — ARCHITECTURAL DEPENDENCY:** os novos efeitos duráveis precisam de uma única fronteira de entrega por publicação, sem dupla entrega Modulith/outbox.
- **Order Alignment → Cancellation/Return — HARD DEPENDENCY:** Cancellation decide contra `SHIPPED`; Return depende de pedido entregue e `deliveredAt` confiável.
- **Payment Checkout — CAPABILITY BOUNDARY:** Payment seleciona e processa a cobrança original; Order consome o resultado. Infraestrutura fornece secrets/staging, mas não implementa o provider; Refund conserva contrato, ledger, webhooks e reconciliação próprios. O teste E2E de checkout usa a interface de Order sem criar dependência circular entre os dois Epics.
- **Refund e Stock Compensation → Cancellation/Return — HARD COMPLETION DEPENDENCY:** os processos originam obrigações distintas que não podem ser simuladas dentro de Order ou Return.
- **Return → Exchange — HARD DEPENDENCY:** Exchange somente pode ser autorizada após recebimento/inspeção e variante substituta confirmada.
- **Cancellation/Return/Refund/Stock/Notification → Completion — HARD INVARIANT DEPENDENCY:** o selo só existe depois que todos os efeitos obrigatórios estiverem estáveis.
- **Capability Epics → Security Validation — SECURITY/RELEASE DEPENDENCY:** controles pertencem às capacidades; o Epic transversal constrói e executa a validação, preserva evidência e avalia risco residual.
- **Infrastructure Readiness → Operations Readiness — HARD VALIDATION DEPENDENCY:** backup, restore, alertas, rollout e rollback só podem ser validados contra ambiente definido e autorizado.
- **Quality Gate → demais Epics — SOFT IMPLEMENTATION / HARD RELEASE DEPENDENCY:** o planejamento pode prosseguir, mas suíte backend vermelha não fornece feedback ou evidência de release confiáveis.

As setas não definem Sprints. Epics com dependências comuns podem ser detalhados ou executados em paralelo quando a Phase 13/15 demonstrar que isso é seguro.

## Cross-Epic Boundary Decisions

- Controles funcionais e de segurança são implementados dentro do Epic da capacidade; `EPIC-SECURITY-VALIDATION` não os substitui.
- `EPIC-STOCK-COMPENSATION` pertence à capacidade Catalog e serve Cancellation, Return e Exchange sem transferir ownership de estoque.
- `EPIC-REFUND` pertence à capacidade Payment; Cancellation e Return somente criam a intenção/causa autorizada.
- `EPIC-PAYMENT-CHECKOUT` também pertence à capacidade Payment, mas cobre somente cobrança original de Order. `PEND-TECH-005` é específico de Refund; configuração segura é de Infraestrutura e evidência funcional em staging é de Payment Checkout.
- `EPIC-NOTIFICATION` comunica resultados; falha de entrega não desfaz estado de negócio, financeiro ou de estoque.
- Compatibilidade de `delivery_fee` fica em `EPIC-ORDER-ALIGNMENT`; compatibilidade de `PaymentStatus.REFUNDED` fica em `EPIC-REFUND`.
- `TD-002` permanece dívida transversal e deve ser considerada por qualquer Epic que altere contratos HTTP; não justifica sozinho um Epic de produto.
- `TD-003` permanece dívida de tooling; não cria Epic e exige inspeção SQL direta.
- Validação jurídica, contratual, contábil e oficial de provider é dependência externa/release gate, não um Epic de engenharia autônomo.
- Reporting não recebe Epic: não há requisito nem boundary aprovado para um módulo autônomo.

## Release Blocker Mapping

| Gate | Primary Epics | Blocking condition preserved |
|---|---|---|
| Development / reliable feedback | EPIC-QUALITY-GATE | Gate backend integral verde no SHA testado da Sprint 3: 595 testes, 0 failures/errors/skips; novas mudanças exigem sua própria validação. |
| Identity public exposure | EPIC-IDENTITY-HARDENING; EPIC-INFRASTRUCTURE-READINESS; EPIC-OPERATIONS-READINESS; EPIC-SECURITY-VALIDATION | Limite por IP + limite por identidade, multi-instance, observabilidade e evidência ausentes |
| Password recovery | EPIC-PASSWORD-RECOVERY; EPIC-NOTIFICATION; EPIC-IDENTITY-HARDENING; EPIC-SECURITY-VALIDATION | SEC-IDENT-001 e PEND-TECH-001–003 abertos |
| Financial flow | EPIC-ORDER-ALIGNMENT; EPIC-CANCELLATION; EPIC-RETURN; EPIC-REFUND; EPIC-STOCK-COMPENSATION; EPIC-COMPLETION; EPIC-MESSAGING-RELIABILITY; EPIC-SECURITY-VALIDATION | SEC-WO-001/PEND-SEC-001, implementação e evidência ausentes |
| Staging | EPIC-INFRASTRUCTURE-READINESS; EPIC-QUALITY-GATE | PEND-INFRA-001 e nenhum ambiente provisionado/validado |
| Checkout Mercado Pago real | EPIC-PAYMENT-CHECKOUT; EPIC-INFRASTRUCTURE-READINESS; EPIC-OPERATIONS-READINESS | Admissão local explícita do provider real concluída em PAYMENT-CHECKOUT-001; faltam configuração autorizada, sandbox/staging e jornada SPACE-FIT em 002/003. Refund mantém gates separados. |
| Production operations | EPIC-INFRASTRUCTURE-READINESS; EPIC-OPERATIONS-READINESS; EPIC-SECURITY-VALIDATION | Backup/restore, alertas, deploy security e drills não validados |
| Legal/external | Order/Cancellation/Return/Exchange/Refund e Infrastructure/Operations conforme afetados | PEND-LEGAL-001/002, PEND-DATA-001 e PEND-TECH-005 permanecem externos |

## Pending Decision Mapping

Na reentrada de 2026-09-25, `PEND-SEC-002` foi acrescentado para a fronteira suporte/admin de Password Recovery (`IDENT-A12`). `PEND-INFRA-001` afeta também a validação do `EPIC-PAYMENT-CHECKOUT`; `PEND-TECH-005` permanece limitado ao contrato de Refund e não bloqueia a cobrança original.

| PEND | Epic associations | Impact on the Epic |
|---|---|---|
| PEND-TECH-001 | Password Recovery; Security Validation | BLOCKS TASK DESIGN for numeric/security parameters; BLOCKS VALIDATION/RELEASE |
| PEND-TECH-002 | Password Recovery; Identity Hardening; Security Validation | BLOCKS TASK DESIGN for reset/session atomicity; BLOCKS RELEASE |
| PEND-TECH-003 | Notification; Password Recovery | BLOCKS provider/durable-delivery implementation detail and production validation |
| PEND-TECH-004 | Refund; Cancellation; Return | BLOCKS detailed model/API/worker design, not Epic definition |
| PEND-TECH-005 | Refund; Security Validation; Operations | EXTERNAL DEPENDENCY; BLOCKS provider adapter implementation and financial release |
| PEND-TECH-006 | Refund; Completion; Security Validation | BLOCKS detailed concurrency/recovery design and release |
| PEND-TECH-007 | Return; Exchange; Stock Compensation | BLOCKS detailed state/API/resolution design, not Epic definition |
| PEND-TECH-008 | Completion; Cancellation; Return | BLOCKS detailed completion checklist and release |
| PEND-TECH-009 | Completion; Cancellation; Return; Refund; Stock Compensation | BLOCKS multi-aggregate transaction design and concurrency validation |
| PEND-TECH-010 | Messaging Reliability; Notification; Cancellation; Return; Refund; Completion | DECIDED em 2026-09-29: [matriz por publicação](../../03-architecture/event-publication-decisions.md); implementação/recovery/testes ainda bloqueiam entrega confiável e release. |
| PEND-OPS-001 | Operations; Messaging; Notification; Identity Hardening | DOES NOT BLOCK current Task decomposition; BLOCKS final thresholds/production validation |
| PEND-OPS-002 | Infrastructure; Operations | BLOCKS backup/restore commitment and production validation; resolves CONF-012 |
| PEND-DATA-001 | Operations; Security Validation; data-bearing capability Epics | EXTERNAL DEPENDENCY; BLOCKS final retention/privacy enforcement and production |
| PEND-LEGAL-001 | Order Alignment; Cancellation; Return; Exchange; Refund | EXTERNAL / RELEASE DEPENDENCY; does not block safe technical planning |
| PEND-LEGAL-002 | Order Alignment; Refund; Operations | EXTERNAL / RELEASE DEPENDENCY; does not block safe technical planning |
| PEND-INFRA-001 | Infrastructure Readiness; Security Validation | BLOCKS concrete staging task design/provisioning and staging validation |
| PEND-SEC-001 | Refund; Cancellation; Return; Completion; Security Validation | DOES NOT BLOCK implementation planning; BLOCKS financial production release |
| PEND-SEC-002 | Password Recovery; Security Validation | BLOCKS suporte/admin recovery Task 007 até decisão do owner; não autoriza bypass administrativo |

## Phase 18 blocker disposition — reentrada focal 2026-09-25

| Gap comprovado | Ownership canônico / resultado da reentrada | Condição ainda aberta |
|---|---|---|
| Checkout real Mercado Pago | Novo `EPIC-PAYMENT-CHECKOUT` e Tasks 001–003; `INFRASTRUCTURE-READINESS-004/005` continuam para configuração e staging genérico | Ativação não implementada; PEND-INFRA-001, ambiente e evidência ausentes; sem cobrança real |
| Catalog 403 × 400 e candidatura QG-003 | `QUALITY-GATE-003` agora READY para revisão/aceite formal da correção focal já persistida, sem execução nem Sprint | 9 testes dirigidos não são gate integral |
| Failure cookie CSRF | Nova `QUALITY-GATE-005` READY para investigação/correção própria | Causa ainda não demonstrada; não executar aqui |
| Backend gate integral | `QUALITY-GATE-004` BLOCKED, dependente de QG-003/005; QG-001/002 DONE | Sem suíte integral verde sobre o HEAD atual |
| `SEC-WO-001` | Epics de Cancellation, Return, Refund, Completion, Messaging, Stock e `SECURITY-VALIDATION-004–007` já cobrem implementação/validação | `PEND-SEC-001` e `RISK-FIN-001–006` OPEN; Refund continua independente do checkout original |
| `SEC-IDENT-001` | Password Recovery 001–006, Identity Hardening e Security Validation 002/003/007 existentes; nova `PASSWORD-RECOVERY-007` cobre `IDENT-A12` | `PEND-TECH-001–003`, novo `PEND-SEC-002` e `RISK-SEC-001` abertos |
| Staging, secrets, integrações | `INFRASTRUCTURE-READINESS-001–005` existentes; 004/005 explicitamente separados da validação Payment Checkout | `PEND-INFRA-001`; provisionamento/configuração e acesso autorizados ausentes |
| Observabilidade e incidentes | `OPERATIONS-READINESS-001/002/005` existentes | `PEND-OPS-001`, owners/thresholds e exercício ausentes |
| Backup/restore e retenção | `OPERATIONS-READINESS-003/004` existentes | `PEND-OPS-002`, `PEND-DATA-001`, `RISK-DATA-001`; sem restore/reconciliação exercitados |
| MVP não implementado/conflitante | Epics/Tasks existentes de Order, Cancellation, Return, Exchange, Refund, Notification, Completion, Password Recovery e Stock | FR-001–013 e conflitos canônicos mantidos; não converter tudo em Sprint próxima |
| Jurídico/operacional e candidato de release | `PEND-LEGAL-001/002`, `PEND-DATA-001`, `RISK-LEGAL-001`, `OPERATIONS-READINESS-005` e futuro registro de candidato na Phase 18 | Validações externas e evidência de release ausentes; não criar Task de implementação fictícia nem aprovar compra real |

## Security Work Order Mapping

| Work order | Capability Epics | Validation Epic | State preserved |
|---|---|---|---|
| SEC-WO-001 | Order Alignment, Cancellation, Return, Refund, Stock Compensation, Completion, Messaging Reliability, Notification | Security Validation | OPEN / RELEASE BLOCKER until controls, tests, execution evidence and residual risk exist |
| SEC-IDENT-001 | Identity Hardening, Password Recovery, Notification, Infrastructure, Operations | Security Validation | OPEN / required before recovery or public Identity exposure is production-ready |

## Risk Mapping

| Risk | Primary Epics |
|---|---|
| RISK-FIN-001 | Refund; Completion; Security Validation |
| RISK-FIN-002 | Refund; Messaging Reliability; Operations; Security Validation |
| RISK-FIN-003 | Refund; Security Validation |
| RISK-FIN-004 | Refund; Cancellation; Return; Security Validation |
| RISK-FIN-005 | Refund; Messaging Reliability; Infrastructure; Security Validation |
| RISK-FIN-006 | Refund; Operations; Security Validation |
| RISK-OPS-001 | Messaging Reliability; Notification; Operations; Infrastructure |
| RISK-DATA-001 | Infrastructure; Operations; Refund |
| RISK-SEC-001 | Password Recovery; Identity Hardening; Notification; Security Validation |
| RISK-SEC-002 | Identity Hardening; Password Recovery; Security Validation |
| RISK-SEC-003 | Identity Hardening; Infrastructure; Operations; Security Validation |
| RISK-SEC-004 | Identity Hardening; Infrastructure; Security Validation |
| RISK-SEC-005 | Infrastructure; Security Validation |
| RISK-SEC-006 | Identity Hardening; Infrastructure; Security Validation |
| RISK-SEC-007 | Identity Hardening; Quality Gate; Security Validation |
| RISK-SEC-008 | Identity Hardening; Notification; Infrastructure; Operations; Security Validation |
| RISK-ARCH-001 | Messaging Reliability; Notification; Refund; Security Validation |
| RISK-LEGAL-001 | Order Alignment; Cancellation; Return; Exchange; Refund; Infrastructure; Operations |

## Suggested Planning Priority

| Priority | Epics | Reason |
|---|---|---|
| CRITICAL | Quality Gate; Identity Hardening; Order Alignment; Messaging Reliability; Stock Compensation; Refund; Cancellation; Return; Completion; Security Validation; Infrastructure Readiness; Operations Readiness | Removem blockers, estabelecem foundations ou carregam invariantes financeiras/segurança/operação de alta dependência |
| HIGH | Password Recovery; Notification; Exchange | Capacidades decididas e release-relevant, dependentes de foundations e decisões ainda abertas |

Prioridade não define Sprint, data, esforço ou ordem absoluta.

## Phase 13 Input and Result

Esta tabela preserva o snapshot de entrada da Phase 13. Os estados correntes após as Sprints 1–3 estão no inventário acima, nos overviews dos Epics e no task-index; em particular, a divergência Catalog foi resolvida e EPIC-QUALITY-GATE foi concluído no seu escopo.

| Epic | Task Breakdown Readiness | Open dependencies to preserve |
|---|---|---|
| EPIC-QUALITY-GATE | READY FOR TASK BREAKDOWN | Causa do `403 × 400` permanece UNVERIFIED; não escolher comportamento correto sem evidência |
| EPIC-IDENTITY-HARDENING | READY WITH OPEN DEPENDENCIES | Edge depende de Infrastructure/PEND-INFRA-001; thresholds não podem ser inventados |
| EPIC-PASSWORD-RECOVERY | READY WITH OPEN DEPENDENCIES | PEND-TECH-001–003; SEC-IDENT-001 |
| EPIC-ORDER-ALIGNMENT | READY FOR TASK BREAKDOWN | Legal é release dependency; migração/compatibilidade devem preservar dados existentes |
| EPIC-MESSAGING-RELIABILITY | READY WITH OPEN DEPENDENCIES | PEND-TECH-010/OPS-001 |
| EPIC-NOTIFICATION | READY WITH OPEN DEPENDENCIES | PEND-TECH-003/010 e provider externo |
| EPIC-STOCK-COMPENSATION | READY WITH OPEN DEPENDENCIES | PEND-TECH-007/009/010 |
| EPIC-REFUND | READY WITH OPEN DEPENDENCIES | PEND-TECH-004–006/009/010; provider; PEND-SEC-001 |
| EPIC-CANCELLATION | READY WITH OPEN DEPENDENCIES | Order/Refund/Stock/Messaging e PEND-TECH-008/009 |
| EPIC-RETURN | READY WITH OPEN DEPENDENCIES | Order/Refund/Stock; PEND-TECH-007–010; legal release gate |
| EPIC-EXCHANGE | READY WITH OPEN DEPENDENCIES | Return/Stock; PEND-TECH-007/009/010; legal release gate |
| EPIC-COMPLETION | READY WITH OPEN DEPENDENCIES | Capability outcomes e PEND-TECH-008/009/010 |
| EPIC-SECURITY-VALIDATION | READY WITH OPEN DEPENDENCIES | Só conclui após controles; ambientes autorizados e SEC work orders abertos |
| EPIC-INFRASTRUCTURE-READINESS | READY WITH OPEN DEPENDENCIES | PEND-INFRA-001 impede desenho concreto integral de staging; PEND-OPS-002 |
| EPIC-OPERATIONS-READINESS | READY WITH OPEN DEPENDENCIES | Infraestrutura provisionada; PEND-OPS-001/002 e PEND-DATA-001 |

Nenhum Epic está `DONE`. Após a reentrada focal das Phases 12–13, os 16 Epics agrupam 79 Tasks canônicas: 5 `DONE` históricos da Sprint 1, 5 `READY`, 16 `READY WITH OPEN DEPENDENCIES` e 53 `BLOCKED`. O inventário global, os status e os links para cada especificação estão em [`task-index.md`](task-index.md). A reconciliação focal da Phase 14 publicou o delta no [GitHub Project](https://github.com/users/Victorgabrielcruz/projects/5), sem executar Tasks ou alterar a Sprint 1.
